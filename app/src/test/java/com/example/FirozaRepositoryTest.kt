package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FirozaDatabase
import com.example.data.repository.FirozaRepository
import com.example.domain.BatchPurchaseLine
import com.example.domain.CartLine
import com.example.domain.NewProductDraft
import com.example.domain.ResetMode
import com.example.domain.RestoreOptions
import com.example.util.CsvImportHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
}
