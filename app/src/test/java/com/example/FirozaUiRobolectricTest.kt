package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.local.UserEntity
import com.example.domain.ActionPermissions
import com.example.domain.CurrentUser
import com.example.i18n.AppLang
import com.example.i18n.LocalAppLang
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.UserAccessScreen
import com.example.ui.theme.FirozaTheme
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
        permissions = ActionPermissions()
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
}
