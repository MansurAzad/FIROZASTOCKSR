package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FirozaDatabase
import com.example.data.remote.CloudSyncTransport
import com.example.data.remote.RemoteHealthResult
import com.example.data.remote.RemoteTombstone
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseSchema
import com.example.data.repository.FirozaRepository
import com.example.domain.BatchPurchaseLine
import com.example.domain.CartLine
import com.example.domain.NewProductDraft
import com.example.domain.ResetMode
import com.example.domain.RestoreOptions
import com.example.util.CsvImportHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirozaRepositoryTest {

    private lateinit var app: FirozaApplication
    private lateinit var db: FirozaDatabase
    private lateinit var repo: FirozaRepository

    private fun makeImei(prefix14: String): String {
        require(prefix14.length == 14 && prefix14.all { it.isDigit() })
        var sum = 0
        for (i in 0 until 14) {
            var d = prefix14[i] - '0'
            if (i % 2 == 1) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
        }
        val check = (10 - (sum % 10)) % 10
        return prefix14 + check.toString()
    }

    @Before
    fun setup() = runTest {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, FirozaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = FirozaRepository(db, app.preferences)
        repo.ensureSeededAccounts()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `owner password reset updates user login credentials and logs audit`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val users = db.userDao().observeAll().first()
        val salesman = users.first { it.role == "salesman" }

        repo.resetUserPassword(
            actorId = owner.id,
            targetUserId = salesman.id,
            newPassword = "NewStrongPass#2026",
            reason = "Salesman forgot password"
        )

        var oldRejected = false
        try {
            repo.signIn(salesman.email, FirozaRepository.DEMO_SALESMAN_PASS)
        } catch (_: IllegalArgumentException) {
            oldRejected = true
        }
        assertTrue(oldRejected)

        val signedIn = repo.signIn(salesman.email, "NewStrongPass#2026")
        assertEquals(salesman.id, signedIn.id)

        val audits = db.auditAndExportDao().observeAudit().first()
        assertTrue(audits.any { it.action == "password_reset" && it.entityId == salesman.id })
    }

    @Test
    fun `batch purchase mixes smartphones and button phones under one supplier reference`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        repo.addProductsBatch(
            owner.id,
            listOf(
                NewProductDraft("Tecno", "Spark 20", 14500.0, isSmartphone = true, lowStockThreshold = 2),
                NewProductDraft("Itel", "it2173", 1450.0, isSmartphone = false, lowStockThreshold = 5)
            )
        )
        val products = db.productDao().observeAll().first()
        val smart = products.first { it.isSmartphone }
        val button = products.first { !it.isSmartphone }

        val imei1 = makeImei("35693803564380")
        val imei2 = makeImei("35693803564381")

        val count = repo.receiveStockBatch(
            actorId = owner.id,
            lines = listOf(
                BatchPurchaseLine(smart.id, smart.name, true, listOf(imei1, imei2), 2, 12000.0),
                BatchPurchaseLine(button.id, button.name, false, emptyList(), 10, 1100.0)
            ),
            supplier = "Transsion BD",
            purchaseReference = "INV-BATCH-101",
            batchReference = "BATCH-A",
            receivedOn = "2026-12-10",
            note = "Mixed shipment"
        )

        assertEquals(2, count)
        val receipts = db.stockReceiptDao().observeAll().first()
        assertEquals(2, receipts.size)
        assertTrue(receipts.all { it.supplier == "Transsion BD" && it.purchaseReference == "INV-BATCH-101" })

        val imeis = db.imeiUnitDao().observeAll().first()
        assertEquals(2, imeis.size)
        assertTrue(imeis.all { it.status == "in_stock" })

        val updatedButton = db.productDao().getById(button.id)!!
        assertEquals(10, updatedButton.stockQty)
    }

    @Test
    fun `sale honors discount, delivery charge, and retailer credit limit`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val salesman = db.userDao().observeAll().first().first { it.role == "salesman" }
        repo.addProduct(owner.id, "Itel", "it5027", 1500.0, isSmartphone = false)
        val prod = db.productDao().observeAll().first().first()
        repo.receiveStock(owner.id, prod.id, emptyList(), 20, "Itel Hub", "PUR-1", null, 1100.0, "2026-12-01", null)
        repo.issueStock(owner.id, salesman.id, listOf(CartLine(prod.id, prod.name, false, 15, prod.sellingPrice, emptyList())))

        repo.addRetailer(owner.id, "Ma Telecom", "01711112222", "Gazipur", salesman.id, creditLimit = 5000.0)
        val retailer = db.retailerDao().observeAll().first().first()

        // Sale 1: 3 * 1500 = 4500 subtotal - 300 discount + 200 delivery = 4400 total; paid 1000 => due 3400 (under 5000 limit)
        val saleId = repo.recordSale(
            actorId = owner.id,
            retailerId = retailer.id,
            cart = listOf(CartLine(prod.id, prod.name, false, 3, 1500.0, emptyList())),
            paid = 1000.0,
            onBehalfOfSalesmanId = salesman.id,
            discount = 300.0,
            deliveryCharge = 200.0
        )
        val sale = db.saleDao().getById(saleId)!!
        assertEquals(4500.0, sale.subtotal, 0.01)
        assertEquals(300.0, sale.discount, 0.01)
        assertEquals(200.0, sale.deliveryCharge, 0.01)
        assertEquals(4400.0, sale.total, 0.01)

        // Sale 2: tries to add 2000 more due (3400 + 2000 = 5400 > 5000 limit) -> must fail
        var creditBlocked = false
        try {
            repo.recordSale(
                actorId = owner.id,
                retailerId = retailer.id,
                cart = listOf(CartLine(prod.id, prod.name, false, 2, 1500.0, emptyList())),
                paid = 1000.0,
                onBehalfOfSalesmanId = salesman.id
            )
        } catch (_: IllegalStateException) {
            creditBlocked = true
        }
        assertTrue(creditBlocked)
    }

    @Test
    fun `customer returns handle refund_stock, damaged_rma, warranty replacement, and imei lifecycle`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val salesman = db.userDao().observeAll().first().first { it.role == "salesman" }
        repo.addProduct(owner.id, "Infinix", "Hot 50", 16000.0, isSmartphone = true)
        val phone = db.productDao().observeAll().first().first()

        val imeiA = makeImei("35693803564382")
        val imeiB = makeImei("35693803564383")
        val imeiC = makeImei("35693803564384")

        repo.receiveStock(owner.id, phone.id, listOf(imeiA, imeiB, imeiC), 3, "Infinix BD", "PO-88", null, 13000.0, "2026-12-02", null)
        repo.issueStock(owner.id, salesman.id, listOf(CartLine(phone.id, phone.name, true, 3, phone.sellingPrice, listOf(imeiA, imeiB, imeiC))))
        repo.addRetailer(owner.id, "Bhai Bhai Mobile", "01800000001", "Konabari", salesman.id)
        val retailer = db.retailerDao().observeAll().first().first()

        // Sell imeiA and imeiB; leave imeiC with salesman for replacement
        val saleId = repo.recordSale(
            actorId = owner.id,
            retailerId = retailer.id,
            cart = listOf(CartLine(phone.id, phone.name, true, 2, 16000.0, listOf(imeiA, imeiB))),
            paid = 0.0,
            onBehalfOfSalesmanId = salesman.id
        )

        // Check lifecycle right after sale
        val lifecycleA = repo.lookupImeiLifecycle(imeiA)!!
        assertEquals("sold", lifecycleA.status)
        assertEquals("Infinix BD", lifecycleA.supplier)
        assertEquals(retailer.name, lifecycleA.retailerName)
        assertNotNull(lifecycleA.warrantyExpiresAt)

        // 1. Refund to stock on imeiA
        repo.recordSalesReturn(owner.id, saleId, phone.id, imeiA, 1, 16000.0, "refund_stock", null, "Sealed return")
        assertEquals("in_stock", db.imeiUnitDao().getByImei(imeiA)!!.status)

        // 2. Warranty swap imeiB -> imeiC (replaced)
        repo.recordSalesReturn(owner.id, saleId, phone.id, imeiB, 1, 0.0, "replaced", imeiC, "Display warranty swap")
        assertEquals("damaged", db.imeiUnitDao().getByImei(imeiB)!!.status)
        val replUnit = db.imeiUnitDao().getByImei(imeiC)!!
        assertEquals("sold", replUnit.status)
        assertEquals(retailer.id, replUnit.retailerId)

        val lifecycleB = repo.lookupImeiLifecycle(imeiB)!!
        assertEquals("damaged", lifecycleB.status)
        assertTrue(lifecycleB.returnNotes.isNotEmpty())
    }

    @Test
    fun `purchase return credits supplier balance and updates stock`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        repo.addProduct(owner.id, "Vivo", "Y28", 18000.0, isSmartphone = true)
        val prod = db.productDao().observeAll().first().first()
        val imei1 = makeImei("35693803564385")
        val imei2 = makeImei("35693803564386")
        repo.receiveStock(owner.id, prod.id, listOf(imei1, imei2), 2, "Vivo Global", "PO-V1", null, 15000.0, "2026-12-03", null)

        repo.recordPurchaseReturn(owner.id, "Vivo Global", prod.id, null, imei2, 1, 15000.0, "DOA unit")

        assertEquals("returned_supplier", db.imeiUnitDao().getByImei(imei2)!!.status)
        val balances = repo.observeSupplierBalances("", "").first()
        val vivo = balances.first { it.supplier == "Vivo Global" }
        assertEquals(30000.0, vivo.purchaseTotal, 0.01)
        assertEquals(15000.0, vivo.due, 0.01)
    }

    @Test
    fun `expenses deduct from knownGrossProfit in dashboard netProfit`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val salesman = db.userDao().observeAll().first().first { it.role == "salesman" }
        repo.addProduct(owner.id, "Walton", "Olvio", 1200.0, isSmartphone = false)
        val prod = db.productDao().observeAll().first().first()
        repo.receiveStock(owner.id, prod.id, emptyList(), 10, "Walton", "W-1", null, 900.0, "2026-12-04", null)
        repo.issueStock(owner.id, salesman.id, listOf(CartLine(prod.id, prod.name, false, 5, prod.sellingPrice, emptyList())))
        repo.addRetailer(owner.id, "City Store", null, null, salesman.id)
        val retailer = db.retailerDao().observeAll().first().first()

        // 5 units * (1200 - 900) = 1500 gross profit
        repo.recordSale(owner.id, retailer.id, listOf(CartLine(prod.id, prod.name, false, 5, 1200.0, emptyList())), 6000.0, salesman.id)
        repo.addExpense(owner.id, "transport", "Van rent", 400.0, salesman.id, "2026-12-10", null)

        val insights = repo.observeDashboardInsights(owner).first()
        assertEquals(1500.0, insights.knownGrossProfit, 0.01)
        assertEquals(400.0, insights.totalExpenses, 0.01)
        assertEquals(1100.0, insights.netProfit, 0.01)
    }

    @Test
    fun `owner PIN and overdue threshold persist and validate properly`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        repo.setOverdueDaysThreshold(owner.id, 15)
        assertEquals(15, repo.overdueDaysFlow.first())

        repo.setOwnerPin(owner.id, "4826", lockOnLaunch = true)
        assertTrue(repo.verifyOwnerPin("4826"))
        assertFalse(repo.verifyOwnerPin("0000"))

        val sec = repo.securitySettingsFlow.first()
        assertTrue(sec.hasPin)
        assertTrue(sec.lockOnLaunch)

        repo.clearOwnerPin(owner.id)
        assertFalse(repo.securitySettingsFlow.first().hasPin)
    }

    @Test
    fun `csv importer parses catalogs and valid imeis while backup v5 roundtrips expenses and returns`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val csv = """
            name,model,selling_price,type,low_stock_threshold
            Oppo,A3x,13990,smartphone,4
            Walton,L22,1150,button,10
        """.trimIndent()
        val drafts = CsvImportHelper.parseProductCsv(csv)
        assertEquals(2, drafts.size)
        assertTrue(drafts[0].isSmartphone)
        assertFalse(drafts[1].isSmartphone)

        val imeiA = makeImei("35693803564387")
        val imeiResult = CsvImportHelper.parseImeiList("imei\n$imeiA\n12345")
        assertEquals(listOf(imeiA), imeiResult.validImeis)
        assertEquals(1, imeiResult.invalidCount)

        repo.addProductsBatch(owner.id, drafts)
        repo.addExpense(owner.id, "rent", "Shop Rent", 5000.0, null, "2026-12-01", "Dec rent")

        val summary = repo.exportBusinessData(owner.id)
        val preview = repo.inspectBackupJson(summary.json)
        assertEquals(2, preview.counts["products"] ?: 0)
        assertEquals(1, preview.counts["expenses"] ?: 0)

        // Reset then restore
        repo.resetBusinessData(owner.id, FirozaRepository.RESET_PHRASE, summary.backupId, ResetMode.BUSINESS_ONLY)
        assertEquals(0, db.productDao().observeAll().first().size)
        assertEquals(0, db.expenseDao().observeAll().first().size)

        repo.restoreBusinessData(
            actorId = owner.id,
            confirmation = FirozaRepository.RESTORE_PHRASE,
            backupJsonText = summary.json,
            safetyBackupId = summary.backupId,
            options = RestoreOptions(restoreUsersAndAccess = true, restoreBusinessInfoAndLang = true)
        )
        assertEquals(2, db.productDao().observeAll().first().size)
        assertEquals(1, db.expenseDao().observeAll().first().size)
        assertNull(db.imeiUnitDao().getByImei("000000000000000"))
    }

    @Test
    fun `multi-SR retailer assignment isolates SR dues, ledgers, brands, and payment collection`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val sr1 = db.userDao().observeAll().first().first { it.role == "salesman" }
        repo.createSalesman(owner.id, fullName = "SR Two", phone = "01799001122", email = "sr2@firoza.com", password = "StrongPass#2026")
        val sr2 = db.userDao().observeAll().first().first { it.email == "sr2@firoza.com" }

        repo.addProductsBatch(
            owner.id,
            listOf(
                NewProductDraft("Itel", "it2175", 2000.0, isSmartphone = false),
                NewProductDraft("Tecno", "Spark 30", 15000.0, isSmartphone = false)
            )
        )
        val allProds = db.productDao().observeAll().first()
        val itel = allProds.first { it.name == "Itel" }
        val tecno = allProds.first { it.name == "Tecno" }

        repo.receiveStock(owner.id, itel.id, emptyList(), 10, "Transsion", "PO-I1", null, 1500.0, "2026-12-01", null)
        repo.receiveStock(owner.id, tecno.id, emptyList(), 10, "Transsion", "PO-T1", null, 12000.0, "2026-12-01", null)
        repo.issueStock(owner.id, sr1.id, listOf(CartLine(itel.id, itel.name, false, 5, 2000.0, emptyList())))
        repo.issueStock(owner.id, sr2.id, listOf(CartLine(tecno.id, tecno.name, false, 3, 15000.0, emptyList())))

        repo.addRetailer(
            actorId = owner.id,
            name = "Apex Mobile",
            phone = "01888112233",
            address = "Gazipur",
            salesmanId = sr1.id,
            creditLimit = 30000.0,
            defaultDiscountPercent = 5.0,
            paymentDueDays = 10,
            extraAssignments = listOf(
                com.example.domain.RetailerAssignmentInput(sr2.id, "Tecno", creditLimit = 20000.0, discountPercent = 4.0, paymentDueDays = 15)
            )
        )
        val retailer = db.retailerDao().observeAll().first().first()
        repo.setRetailerAssignments(
            actorId = owner.id,
            retailerId = retailer.id,
            primarySalesmanId = sr1.id,
            assignments = listOf(
                com.example.domain.RetailerAssignmentInput(sr1.id, "Itel", creditLimit = 10000.0, discountPercent = 5.0, paymentDueDays = 10),
                com.example.domain.RetailerAssignmentInput(sr2.id, "Tecno", creditLimit = 20000.0, discountPercent = 4.0, paymentDueDays = 15)
            ),
            reason = "Assign brand-specific SRs"
        )

        // SR1 sells Itel: 2 * 2000 = 4000, paid 1000 -> SR1 due = 3000
        repo.recordSale(sr1.id, retailer.id, listOf(CartLine(itel.id, itel.name, false, 2, 2000.0, emptyList())), 1000.0, sr1.id)
        // SR2 sells Tecno: 1 * 15000 = 15000, paid 0 -> SR2 due = 15000
        repo.recordSale(sr2.id, retailer.id, listOf(CartLine(tecno.id, tecno.name, false, 1, 15000.0, emptyList())), 0.0, sr2.id)

        val sr1User = com.example.domain.CurrentUser.fromEntity(sr1)
        val sr2User = com.example.domain.CurrentUser.fromEntity(sr2)

        val sr1Bal = repo.observeRetailerBalances(sr1User).first().single { it.id == retailer.id }
        assertEquals(4000.0, sr1Bal.salesTotal, 0.01)
        assertEquals(3000.0, sr1Bal.due, 0.01)
        assertEquals(1, sr1Bal.assignedSalesmen.size)

        val sr2Bal = repo.observeRetailerBalances(sr2User).first().single { it.id == retailer.id }
        assertEquals(15000.0, sr2Bal.salesTotal, 0.01)
        assertEquals(15000.0, sr2Bal.due, 0.01)

        val ownerBal = repo.observeRetailerBalances(owner).first().single { it.id == retailer.id }
        assertEquals(19000.0, ownerBal.salesTotal, 0.01)
        assertEquals(18000.0, ownerBal.due, 0.01)
        assertEquals(2, ownerBal.assignedSalesmen.size)

        // Strict ledger isolation: SR1 must see only 1 sale entry
        val sr1Ledger = repo.observeRetailerLedgerForUser(sr1User, retailer.id, "", "").first()
        assertEquals(1, sr1Ledger.size)
        assertEquals(sr1.id, sr1Ledger.first().salesmanId)

        // Brand summaries respect SR scope
        val sr1Brands = repo.observeBrandDueSummaries(sr1User).first()
        assertEquals(listOf("Itel"), sr1Brands.map { it.groupKey })
        assertEquals(3000.0, sr1Brands.first().totalDue, 0.01)

        // SR1 cannot collect against SR2's due
        var overSrDueBlocked = false
        try {
            repo.collectRetailerPayment(sr1.id, retailer.id, 5000.0, "Over collection")
        } catch (_: IllegalArgumentException) {
            overSrDueBlocked = true
        }
        assertTrue(overSrDueBlocked)

        // Owner pays down SR2 explicitly without affecting SR1's 3000 due
        repo.collectRetailerPayment(owner.id, retailer.id, 2000.0, "Tecno partial", salesmanId = sr2.id)
        val sr1After = repo.observeRetailerBalances(sr1User).first().single { it.id == retailer.id }
        val sr2After = repo.observeRetailerBalances(sr2User).first().single { it.id == retailer.id }
        assertEquals(3000.0, sr1After.due, 0.01)
        assertEquals(13000.0, sr2After.due, 0.01)
    }

    @Test
    fun `dealer_manager and dealer_admin can review terms approvals while user access stays restricted to super_or_owner`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val sr = db.userDao().observeAll().first().first { it.role == "salesman" }
        repo.createSalesman(owner.id, fullName = "Dealer Mgr", phone = "01711223344", email = "mgr@firoza.com", password = "StrongMgrPass#2026")
        repo.createSalesman(owner.id, fullName = "Dealer Admin", phone = "01711223355", email = "dadmin@firoza.com", password = "StrongAdminPass#26")
        val allUsers = db.userDao().observeAll().first()
        val mgr = allUsers.first { it.email == "mgr@firoza.com" }
        val dAdmin = allUsers.first { it.email == "dadmin@firoza.com" }

        repo.manageUserAccess(owner.id, mgr.id, "dealer_manager", true, com.example.domain.ActionPermissions(), "Promote to manager", confirmed = true)
        repo.manageUserAccess(owner.id, dAdmin.id, "dealer_admin", true, com.example.domain.ActionPermissions(), "Promote to dealer admin", confirmed = true)

        repo.addRetailer(owner.id, "Prime Store", "01911002200", "Tongi", sr.id, creditLimit = 10000.0, defaultDiscountPercent = 2.0, paymentDueDays = 30)
        val retailer = db.retailerDao().observeAll().first().first()

        val req1 = repo.submitRetailerTermsChangeRequest(
            actorId = sr.id,
            retailerId = retailer.id,
            proposedCreditLimit = 50000.0,
            proposedDiscountPercent = 7.5,
            proposedPaymentDueDays = 45,
            reason = "High festive volume"
        )

        // Salesman cannot approve
        var srDenied = false
        try {
            repo.reviewRetailerTermsChangeRequest(sr.id, req1.id, approve = true, reviewNote = "Self approve")
        } catch (_: IllegalStateException) {
            srDenied = true
        }
        assertTrue(srDenied)

        // Dealer Manager cannot manage user access or export full backup
        var mgrAccessDenied = false
        try {
            repo.manageUserAccess(mgr.id, sr.id, "dealer_admin", true, com.example.domain.ActionPermissions(), "Illegal promote", confirmed = true)
        } catch (_: IllegalStateException) {
            mgrAccessDenied = true
        }
        assertTrue(mgrAccessDenied)

        var mgrBackupDenied = false
        try {
            repo.exportBusinessData(mgr.id)
        } catch (_: IllegalStateException) {
            mgrBackupDenied = true
        }
        assertTrue(mgrBackupDenied)

        // Dealer Manager CAN approve retailer commercial terms
        val approved = repo.reviewRetailerTermsChangeRequest(mgr.id, req1.id, approve = true, reviewNote = "Verified credit")
        assertEquals("approved", approved.status)
        val updatedRet = db.retailerDao().getById(retailer.id)!!
        assertEquals(50000.0, updatedRet.creditLimit, 0.01)
        assertEquals(7.5, updatedRet.defaultDiscountPercent, 0.01)
        assertEquals(45, updatedRet.paymentDueDays)

        // Dealer Admin can reject a request without altering existing terms
        val req2 = repo.submitRetailerTermsChangeRequest(sr.id, retailer.id, 90000.0, 15.0, 90, "Too aggressive")
        val rejected = repo.reviewRetailerTermsChangeRequest(dAdmin.id, req2.id, approve = false, reviewNote = "Exceeds policy")
        assertEquals("rejected", rejected.status)
        assertEquals(50000.0, db.retailerDao().getById(retailer.id)!!.creditLimit, 0.01)
    }

    @Test
    fun `backup v6 exports assignments and approvals and FACTORY_FULL reset rolls back via safety snapshot`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val sr1 = db.userDao().observeAll().first().first { it.role == "salesman" }
        repo.createSalesman(owner.id, fullName = "SR Backup", phone = "01733445566", email = "srback@firoza.com", password = "BackupSrPass#2026")
        val sr2 = db.userDao().observeAll().first().first { it.email == "srback@firoza.com" }

        repo.addProduct(owner.id, "Honor", "X9c", 29990.0, isSmartphone = true)
        repo.addRetailer(
            actorId = owner.id,
            name = "Backup Telecom",
            phone = "01611223344",
            address = "Mirpur",
            salesmanId = sr1.id,
            creditLimit = 25000.0,
            defaultDiscountPercent = 4.5,
            paymentDueDays = 21,
            extraAssignments = listOf(com.example.domain.RetailerAssignmentInput(sr2.id, "Honor", 15000.0, 4.5, 21))
        )
        val ret = db.retailerDao().observeAll().first().first()
        repo.submitRetailerTermsChangeRequest(sr1.id, ret.id, 35000.0, 6.0, 28, "Seasonal expansion")

        val export = repo.exportBusinessData(owner.id)
        val preview = repo.inspectBackupJson(export.json)
        assertTrue(preview.valid)
        assertEquals(6, preview.version)
        assertEquals("verified", preview.checksumStatus)
        assertEquals(2, preview.counts["retailer_salesman_assignments"] ?: 0)
        assertEquals(1, preview.counts["retailer_approval_requests"] ?: 0)

        // Factory Full reset clears business tables + other users, keeps safety snapshot
        repo.resetBusinessData(owner.id, FirozaRepository.RESET_PHRASE, export.backupId, ResetMode.FACTORY_FULL)
        assertEquals(0, db.productDao().observeAll().first().size)
        assertEquals(0, db.retailerDao().observeAll().first().size)
        assertEquals(0, db.retailerAssignmentDao().observeAll().first().size)
        assertEquals(0, db.retailerApprovalDao().observeAll().first().size)
        assertEquals(1, db.userDao().observeAll().first().size)
        assertNotNull(repo.safetySnapshotMetaFlow.first())

        // Rollback restores all 19 tables atomically
        repo.rollbackToLastSafetySnapshot(owner.id)
        assertEquals(1, db.productDao().observeAll().first().size)
        val restoredRet = db.retailerDao().observeAll().first().single()
        assertEquals(4.5, restoredRet.defaultDiscountPercent, 0.01)
        assertEquals(21, restoredRet.paymentDueDays)
        assertEquals(2, db.retailerAssignmentDao().observeAll().first().size)
        assertEquals(1, db.retailerApprovalDao().observeAll().first().size)
        assertEquals(3, db.userDao().observeAll().first().size)
    }

    @Test
    fun `approved terms propagate to inheriting SR assignments while preserving custom SR overrides`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val sr1 = db.userDao().observeAll().first().first { it.role == "salesman" }
        repo.createSalesman(owner.id, fullName = "SR Custom", phone = "01744556677", email = "srcustom@firoza.com", password = "CustomSrPass#2026")
        val sr2 = db.userDao().observeAll().first().first { it.email == "srcustom@firoza.com" }

        repo.addProduct(owner.id, "Itel", "A70", 10000.0, isSmartphone = false)
        val prod = db.productDao().observeAll().first().single()
        repo.receiveStock(owner.id, prod.id, emptyList(), 5, "Transsion", "PO-TERM-1", null, 8000.0, "2026-12-01", null)
        repo.issueStock(owner.id, sr1.id, listOf(CartLine(prod.id, prod.name, false, 3, 10000.0, emptyList())))

        repo.addRetailer(
            actorId = owner.id,
            name = "Term Sync Store",
            phone = "01812345678",
            address = "Savar",
            salesmanId = sr1.id,
            creditLimit = 5000.0,
            defaultDiscountPercent = 2.0,
            paymentDueDays = 15,
            extraAssignments = listOf(
                com.example.domain.RetailerAssignmentInput(sr2.id, "Tecno", creditLimit = 25000.0, discountPercent = 6.0, paymentDueDays = 45)
            )
        )
        val retailer = db.retailerDao().observeAll().first().single()

        var blockedBeforeApproval = false
        try {
            repo.recordSale(sr1.id, retailer.id, listOf(CartLine(prod.id, prod.name, false, 1, 10000.0, emptyList())), paid = 0.0, onBehalfOfSalesmanId = sr1.id)
        } catch (_: IllegalStateException) {
            blockedBeforeApproval = true
        }
        assertTrue(blockedBeforeApproval)

        val req = repo.submitRetailerTermsChangeRequest(sr1.id, retailer.id, 20000.0, 8.0, 30, "Approved festive limit")
        repo.reviewRetailerTermsChangeRequest(owner.id, req.id, approve = true, reviewNote = "Approved")

        val assigns = db.retailerAssignmentDao().getForRetailer(retailer.id)
        val sr1Assign = assigns.first { it.salesmanId == sr1.id }
        val sr2Assign = assigns.first { it.salesmanId == sr2.id }
        assertEquals(20000.0, sr1Assign.creditLimit, 0.01)
        assertEquals(8.0, sr1Assign.discountPercent, 0.01)
        assertEquals(30, sr1Assign.paymentDueDays)

        // Custom SR2 overrides stay untouched
        assertEquals(25000.0, sr2Assign.creditLimit, 0.01)
        assertEquals(6.0, sr2Assign.discountPercent, 0.01)
        assertEquals(45, sr2Assign.paymentDueDays)

        // SR1 balance row reflects approved terms and credit sale succeeds now
        val sr1User = com.example.domain.CurrentUser.fromEntity(sr1)
        val sr1Row = repo.observeRetailerBalances(sr1User).first().single { it.id == retailer.id }
        assertEquals(20000.0, sr1Row.creditLimit, 0.01)
        assertEquals(8.0, sr1Row.defaultDiscountPercent, 0.01)
        assertEquals(30, sr1Row.paymentDueDays)

        val saleId = repo.recordSale(sr1.id, retailer.id, listOf(CartLine(prod.id, prod.name, false, 1, 10000.0, emptyList())), paid = 0.0, onBehalfOfSalesmanId = sr1.id)
        assertTrue(saleId.isNotBlank())
    }

    @Test
    fun `widget snapshot gross profit and return counts match dashboard insights after sales returns`() = runTest {
        val owner = repo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        val sr = db.userDao().observeAll().first().first { it.role == "salesman" }

        repo.addProduct(owner.id, "Itel", "it2175", 2000.0, isSmartphone = false)
        val prod = db.productDao().observeAll().first().single()
        repo.receiveStock(owner.id, prod.id, emptyList(), 10, "Transsion", "PO-W1", null, 1500.0, "2026-12-01", null)
        repo.issueStock(owner.id, sr.id, listOf(CartLine(prod.id, prod.name, false, 5, 2000.0, emptyList())))

        repo.addRetailer(owner.id, "Widget Parity Store", "01955667788", "Uttara", sr.id)
        val retailer = db.retailerDao().observeAll().first().single()

        val saleId = repo.recordSale(
            actorId = sr.id,
            retailerId = retailer.id,
            cart = listOf(CartLine(prod.id, prod.name, false, 4, 2000.0, emptyList())),
            paid = 4000.0,
            discount = 200.0,
            onBehalfOfSalesmanId = sr.id
        )

        repo.recordSalesReturn(owner.id, saleId, prod.id, null, 1, 2000.0, "refund_stock", null, "Good condition return")
        repo.recordSalesReturn(owner.id, saleId, prod.id, null, 1, 2000.0, "damaged_rma", null, "Defective speaker")

        val insights = repo.observeDashboardInsights(owner).first()
        val snap = repo.loadWidgetSnapshot()

        assertEquals(insights.knownGrossProfit, snap.knownGrossProfit, 0.01)
        assertEquals(insights.returnedQty, snap.returnedQty)
        assertEquals(insights.damagedQty, snap.damagedQty)
        assertEquals(1, snap.returnedQty)
        assertEquals(1, snap.damagedQty)
    }

    @Test
    fun `cloud sync pushes offline mutations, flushes delete tombstones, and merges remote rows`() = runTest {
        val fakeTransport = FakeCloudSyncTransport()
        val cloudRepo = FirozaRepository(db, app.preferences, fakeTransport)
        cloudRepo.ensureSeededAccounts()

        val owner = cloudRepo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        cloudRepo.addProduct(owner.id, "Honor", "X9c", 29990.0, isSmartphone = true)
        cloudRepo.addExpense(owner.id, "rent", "Showroom Rent", 12000.0, null, "2026-12-10", "Monthly")

        val expense = db.expenseDao().observeAll().first().single()
        cloudRepo.manageBusinessRecord(owner.id, "expenses", expense.id, "delete", null, "Entered by mistake")
        assertTrue(db.syncOutboxDao().getAll().any { it.tableName == "expenses" && it.recordId == expense.id })

        // Inject a remote product coming from another device
        val remoteProdId = "remote-prod-99"
        fakeTransport.putRemoteRow(
            "products",
            JSONObject()
                .put("id", remoteProdId)
                .put("name", "Realme")
                .put("model", "C67")
                .put("selling_price", 17500.0)
                .put("cost_price", JSONObject.NULL)
                .put("is_smartphone", true)
                .put("stock_qty", 0)
                .put("low_stock_threshold", 2)
                .put("created_at", 1733900000000L)
        )

        val result = cloudRepo.syncWithCloudNow(forceFullPush = true)
        assertTrue(result.isSuccess)

        // Outbox should be flushed and remote tombstone recorded
        assertTrue(db.syncOutboxDao().getAll().isEmpty())
        assertTrue(fakeTransport.deletedRecords.any { it.tableName == "expenses" && it.recordId == expense.id })

        // Local Honor pushed to cloud, remote Realme pulled to Room
        val remoteProducts = fakeTransport.fetchTableRows("products")
        val remoteNames = (0 until remoteProducts.length()).map { remoteProducts.getJSONObject(it).getString("name") }
        assertTrue("Honor" in remoteNames)

        val localProducts = db.productDao().observeAll().first()
        assertTrue(localProducts.any { it.id == remoteProdId && it.name == "Realme" })
    }

    @Test
    fun `new device signIn pulls remote user from Supabase when absent locally`() = runTest {
        val fakeTransport = FakeCloudSyncTransport()
        val cloudRepo = FirozaRepository(db, app.preferences, fakeTransport)
        cloudRepo.ensureSeededAccounts()

        val owner = cloudRepo.signIn(FirozaRepository.DEMO_OWNER_EMAIL, FirozaRepository.DEMO_OWNER_PASS)
        cloudRepo.createSalesman(owner.id, "Cloud SR", "01755667788", "cloudsr@firoza.com", "CloudSrPass#2026")
        val sr = db.userDao().observeAll().first().first { it.email == "cloudsr@firoza.com" }

        assertTrue(cloudRepo.pushAllLocalToCloud(owner.id).isSuccess)

        // Simulate fresh device where this SR isn't in local Room DB yet
        cloudRepo.signOut()
        db.userDao().deleteById(sr.id)
        assertNull(db.userDao().getByEmail("cloudsr@firoza.com"))

        val signedIn = cloudRepo.signIn("cloudsr@firoza.com", "CloudSrPass#2026")
        assertEquals(sr.id, signedIn.id)
        assertEquals("Cloud SR", signedIn.fullName)
    }

    @Test
    fun `SupabaseSchema FULL_MIGRATION_SQL provisions all 20 tables and realtime publication`() {
        assertEquals(20, SupabaseSchema.ALL_REMOTE_TABLES.size)
        val sql = SupabaseSchema.FULL_MIGRATION_SQL
        assertTrue(sql.contains("ALTER PUBLICATION supabase_realtime ADD TABLE public.%I"))
        SupabaseSchema.ALL_REMOTE_TABLES.forEach { table ->
            assertTrue("Missing CREATE TABLE for $table", sql.contains("CREATE TABLE IF NOT EXISTS public.$table"))
            assertTrue("Missing realtime array entry for $table", sql.contains("'$table'"))
        }
    }

    private class FakeCloudSyncTransport : CloudSyncTransport {
        override val config = SupabaseConfig(
            url = "https://ahpcqfelthbusxtevitm.supabase.co",
            anonKey = "fake_test_anon_key_for_robolectric"
        )
        private val tables = linkedMapOf<String, LinkedHashMap<String, JSONObject>>()
        private var remoteSettings: JSONObject? = null
        val deletedRecords = mutableListOf<RemoteTombstone>()

        fun putRemoteRow(tableName: String, row: JSONObject) {
            val pk = SupabaseSchema.TABLE_SPECS_BY_NAME[tableName]?.primaryKey ?: "id"
            val id = row.getString(pk)
            tables.getOrPut(tableName) { linkedMapOf() }[id] = JSONObject(row.toString())
        }

        override suspend fun checkTablesReady(): RemoteHealthResult = RemoteHealthResult(ok = true)

        override suspend fun fetchTableRows(tableName: String): JSONArray {
            val arr = JSONArray()
            tables[tableName]?.values?.forEach { arr.put(JSONObject(it.toString())) }
            return arr
        }

        override suspend fun upsertRows(tableName: String, conflictColumns: String, rows: JSONArray) {
            val pk = SupabaseSchema.TABLE_SPECS_BY_NAME[tableName]?.primaryKey ?: "id"
            val map = tables.getOrPut(tableName) { linkedMapOf() }
            for (i in 0 until rows.length()) {
                val obj = rows.getJSONObject(i)
                val key = obj.optString(pk)
                if (key.isNotBlank()) {
                    map[key] = JSONObject(obj.toString())
                }
            }
        }

        override suspend fun deleteRow(tableName: String, primaryKeyColumn: String, recordId: String) {
            tables[tableName]?.remove(recordId)
        }

        override suspend fun fetchSettings(): JSONObject? = remoteSettings?.let { JSONObject(it.toString()) }

        override suspend fun upsertSettings(settingsRow: JSONObject) {
            remoteSettings = JSONObject(settingsRow.toString())
        }

        override suspend fun fetchDeletedRecords(): List<RemoteTombstone> = deletedRecords.toList()

        override suspend fun insertDeletedRecords(tombstones: List<RemoteTombstone>) {
            tombstones.forEach { t ->
                if (deletedRecords.none { it.tableName == t.tableName && it.recordId == t.recordId }) {
                    deletedRecords.add(t)
                }
            }
        }

        override fun observeRealtimeEvents(
            onStateChanged: (Boolean) -> Unit,
            onTableChanged: (String) -> Unit
        ): AutoCloseable {
            onStateChanged(true)
            return AutoCloseable { onStateChanged(false) }
        }
    }
}
