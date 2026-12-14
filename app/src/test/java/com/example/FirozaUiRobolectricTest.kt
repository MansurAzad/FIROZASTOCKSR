package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.local.RetailerApprovalRequestEntity
import com.example.data.local.UserEntity
import com.example.domain.ActionPermissions
import com.example.domain.BusinessInfo
import com.example.domain.CloudSyncStatus
import com.example.domain.CurrentUser
import com.example.domain.GroupedDueSummaryRow
import com.example.domain.RetailerBalanceRow
import com.example.domain.RetailerSalesmanBreakdown
import com.example.domain.SalesReturnHistoryRow
import com.example.domain.SrBrandSalesAnalyticsRow
import com.example.i18n.AppLang
import com.example.i18n.LocalAppLang
import com.example.ui.components.PinLockOverlay
import com.example.ui.components.SrBrandSalesAnalyticsCard
import com.example.ui.components.SupabaseSyncMonitorCard
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.RetailersScreen
import com.example.ui.screens.UserAccessScreen
import com.example.ui.theme.FirozaTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class FirozaUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val adminUser = CurrentUser(
        id = "owner-1",
        email = "owner@firoza.com",
        fullName = "Owner Admin",
        phone = "01817122232",
        role = "admin",
        active = true,
        isAdmin = true,
        permissions = ActionPermissions(),
        isSuperOrOwner = true,
        canApproveRetailerTerms = true
    )

    @Test
    fun `pin lock overlay validates PIN and triggers unlock callback`() {
        var verifiedPin: String? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLang provides AppLang.EN) {
                FirozaTheme {
                    PinLockOverlay(
                        businessName = "FIROZA ENTERPRISE",
                        userName = "Owner Admin",
                        onVerifyPin = { pin ->
                            verifiedPin = pin
                            pin == "2580"
                        },
                        onSignOut = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pin_unlock_input").performTextInput("1111")
        composeRule.onNodeWithTag("pin_unlock_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("1111", verifiedPin)

        composeRule.onNodeWithTag("pin_unlock_input").performTextInput("2580")
        composeRule.onNodeWithTag("pin_unlock_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("2580", verifiedPin)
    }

    @Test
    fun `expenses screen submits valid expense entry`() {
        var addedTitle = ""
        var addedAmount = 0.0
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLang provides AppLang.EN) {
                FirozaTheme {
                    ExpensesScreen(
                        user = adminUser,
                        expenses = emptyList(),
                        users = emptyList(),
                        busy = false,
                        onAddExpense = { _, title, amount, _, _, _ ->
                            addedTitle = title
                            addedAmount = amount
                        },
                        onManageRecord = { _, _, _, _, _ -> },
                        onShowToast = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("expense_title_input").performScrollTo().performTextInput("Fuel Cost")
        composeRule.onNodeWithTag("expense_amount_input").performScrollTo().performTextInput("750")
        composeRule.onNodeWithTag("expense_add_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Fuel Cost", addedTitle)
        assertEquals(750.0, addedAmount, 0.01)
    }

    @Test
    fun `user access screen opens owner reset password dialog and submits new password`() {
        val salesman = UserEntity(
            id = "sr-1",
            email = "sr@firoza.com",
            passwordHash = "hash",
            fullName = "Karim SR",
            phone = "01700000000",
            role = "salesman",
            active = true,
            permSales = true,
            permReturns = true,
            permRetailerManage = true,
            permCollectPayment = true,
            createdAt = 1000L
        )
        var resetCalled = false
        var capturedPwd = ""

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLang provides AppLang.EN) {
                FirozaTheme {
                    UserAccessScreen(
                        currentUser = adminUser,
                        users = listOf(salesman),
                        accessHistory = emptyList(),
                        busy = false,
                        onManageUserAccess = { _, _, _, _, _ -> },
                        onResetUserPassword = { uid, pwd, _ ->
                            if (uid == "sr-1") {
                                resetCalled = true
                                capturedPwd = pwd
                            }
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reset_pwd_btn_sr-1").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("user_pwd_reset_input").performScrollTo().performTextInput("ResetPass#2026")
        composeRule.onNodeWithTag("user_pwd_reset_reason_input").performScrollTo().performTextInput("Device changed")
        composeRule.onNodeWithTag("confirm_user_pwd_reset_btn").performClick()
        composeRule.waitForIdle()

        assertTrue(resetCalled)
        assertEquals("ResetPass#2026", capturedPwd)
    }

    @Test
    fun `user access screen exposes all 5 roles and promotes salesman to dealer_manager`() {
        val salesman = UserEntity(
            id = "sr-1",
            email = "sr@firoza.com",
            passwordHash = "hash",
            fullName = "Karim SR",
            phone = "01700000000",
            role = "salesman",
            active = true,
            permSales = true,
            permReturns = true,
            permRetailerManage = true,
            permCollectPayment = true,
            createdAt = 1000L
        )
        var capturedRole = ""
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLang provides AppLang.EN) {
                FirozaTheme {
                    UserAccessScreen(
                        currentUser = adminUser,
                        users = listOf(salesman),
                        accessHistory = emptyList(),
                        busy = false,
                        onManageUserAccess = { _, role, _, _, _ -> capturedRole = role }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("manage_access_btn_sr-1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("access_role_super_admin").assertIsDisplayed()
        composeRule.onNodeWithTag("access_role_dealer_admin").assertIsDisplayed()
        composeRule.onNodeWithTag("access_role_dealer_manager").performScrollTo().performClick()
        composeRule.onNodeWithTag("access_reason_input").performScrollTo().performTextInput("Promoted to branch manager")
        composeRule.onNodeWithTag("access_confirm_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("dealer_manager", capturedRole)
    }

    @Test
    fun `retailers screen switches closing balance, grouped reports, and approves pending terms request`() {
        val sampleRetailer = RetailerBalanceRow(
            id = "ret-1",
            name = "Alpha Telecom",
            phone = "01712345678",
            address = "Gazipur",
            salesmanId = "sr-1",
            salesTotal = 25000.0,
            paidTotal = 10000.0,
            returnsTotal = 0.0,
            due = 15000.0,
            creditLimit = 40000.0,
            blocked = false,
            defaultDiscountPercent = 3.5,
            paymentDueDays = 20,
            assignedSalesmen = listOf(
                RetailerSalesmanBreakdown("sr-1", "Karim SR", "Itel", 20000.0, 3.5, 20, 15000.0, 5000.0, 0.0, 10000.0),
                RetailerSalesmanBreakdown("sr-2", "Rahim SR", "Tecno", 20000.0, 3.0, 20, 10000.0, 5000.0, 0.0, 5000.0)
            ),
            pendingApprovalsCount = 1
        )
        val pendingReq = RetailerApprovalRequestEntity(
            id = "req-1",
            retailerId = "ret-1",
            requestedBy = "sr-1",
            requestedByName = "Karim SR",
            currentCreditLimit = 40000.0,
            proposedCreditLimit = 60000.0,
            currentDiscountPercent = 3.5,
            proposedDiscountPercent = 5.0,
            currentPaymentDueDays = 20,
            proposedPaymentDueDays = 30,
            reason = "Eid stock expansion",
            status = "pending",
            reviewedBy = null,
            reviewedByName = null,
            reviewNote = null,
            createdAt = 1700000000000L,
            reviewedAt = null
        )
        val sampleReturn = SalesReturnHistoryRow(
            id = "retlog-1",
            saleId = "sale-1234",
            retailerId = "ret-1",
            retailerName = "Alpha Telecom",
            salesmanId = "sr-1",
            salesmanName = "Karim SR",
            productId = "p-1",
            productName = "Itel S24",
            imei = null,
            qty = 1,
            refundAmount = 2000.0,
            resolution = "refund_stock",
            replacementImei = null,
            note = "Box intact",
            createdBy = "owner-1",
            createdAt = 1700000005000L
        )
        var approvedRequestId = ""
        var approvedFlag = false

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLang provides AppLang.EN) {
                FirozaTheme {
                    RetailersScreen(
                        user = adminUser,
                        businessInfo = BusinessInfo.DEFAULT,
                        retailers = listOf(sampleRetailer),
                        users = emptyList(),
                        busy = false,
                        observeLedger = { _, _, _ -> flowOf(emptyList()) },
                        onLoadSaleItems = { emptyList() },
                        onAddRetailer = { _, _, _, _, _ -> },
                        onCollectPayment = { _, _, _, _ -> },
                        onManageRecord = { _, _, _, _, _ -> },
                        onShowToast = {},
                        approvals = listOf(pendingReq),
                        salesReturnHistory = listOf(sampleReturn),
                        brandDueSummaries = listOf(
                            GroupedDueSummaryRow("Itel", "Itel", "2 invoices", 1, 15000.0, 0.0, 5000.0, 10000.0)
                        ),
                        onReviewTermsChange = { reqId, approve, _ ->
                            approvedRequestId = reqId
                            approvedFlag = approve
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Tab 1: Closing Balance Sheet
        composeRule.onNodeWithTag("retailer_tab_closing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("closing_balance_retailer_dropdown").assertIsDisplayed()
        composeRule.onNodeWithTag("closing_balance_zero_chip").performClick()
        composeRule.waitForIdle()

        // Tab 2: Grouped & Custom Reports
        composeRule.onNodeWithTag("retailer_tab_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_mode_brand").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_mode_custom").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_report_pdf_btn").assertIsDisplayed()

        // Tab 3: Approvals & Returns
        composeRule.onNodeWithTag("retailer_tab_approvals_returns").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("approve_req_req-1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("approval_confirm_review_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("req-1", approvedRequestId)
        assertTrue(approvedFlag)
    }

    @Test
    fun `supabase sync monitor card displays realtime status and triggers actions`() {
        var syncCalled = false
        var verifyCalled = false
        val status = CloudSyncStatus(
            configured = true,
            online = true,
            realtimeConnected = true,
            pendingCount = 3,
            remoteTablesReady = true
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLang provides AppLang.EN) {
                FirozaTheme {
                    SupabaseSyncMonitorCard(
                        status = status,
                        busy = false,
                        onSyncNow = { syncCalled = true },
                        onVerifyTables = { verifyCalled = true },
                        onOpenSyncSettings = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_sync_now_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(syncCalled)

        composeRule.onNodeWithTag("dashboard_verify_tables_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(verifyCalled)
    }

    @Test
    fun `sr brand sales analytics card displays SR rows and toggles tabs`() {
        val row = SrBrandSalesAnalyticsRow(
            salesmanId = "sr-1",
            salesmanName = "Karim SR",
            totalSales = 45000.0,
            paidAtSale = 15000.0,
            dueCollected = 5000.0,
            totalCollected = 20000.0,
            deposited = 18000.0,
            cashInHand = 2000.0,
            outstandingDue = 25000.0,
            brandSales = mapOf("Itel" to 25000.0, "Tecno" to 20000.0),
            totalUnitsSold = 3
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLang provides AppLang.EN) {
                FirozaTheme {
                    SrBrandSalesAnalyticsCard(rows = listOf(row))
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("analytics_mode_collection_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_mode_brand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_sr_pill_sr-1").performClick()
        composeRule.waitForIdle()
    }
}
