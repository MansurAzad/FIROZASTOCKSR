package com.example.widget

import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.i18n.AppLang

data class WidgetRetailerDueItem(
    val id: String,
    val name: String,
    val phone: String?,
    val due: Double,
    val overdueAmount: Double,
    val ageDays: Int,
    val blocked: Boolean
)

data class WidgetLowStockItem(
    val id: String,
    val name: String,
    val model: String?,
    val qty: Int,
    val threshold: Int,
    val isLow: Boolean
)

data class WidgetSalesmanCashItem(
    val id: String,
    val fullName: String,
    val phone: String?,
    val salesTotal: Double,
    val deposited: Double,
    val cashInHand: Double,
    val heldQty: Int
)

data class WidgetSnapshot(
    val signedIn: Boolean,
    val userName: String,
    val isAdmin: Boolean,
    val canSell: Boolean,
    val canCollectPayment: Boolean,
    val lang: AppLang,
    val businessName: String,
    val todaySales: Double,
    val monthSales: Double,
    val totalCollected: Double,
    val cashInHand: Double,
    val totalRetailerDue: Double,
    val overdueTotal: Double,
    val overdueCount: Int,
    val warehouseQty: Int,
    val heldQty: Int,
    val lowStockCount: Int,
    val dueRetailers: List<WidgetRetailerDueItem>,
    val overdueRetailers: List<WidgetRetailerDueItem>,
    val stockItems: List<WidgetLowStockItem>,
    val lowStockItems: List<WidgetLowStockItem>,
    val salesmenCash: List<WidgetSalesmanCashItem>,
    val updatedAtMillis: Long
)

object WidgetDeepLinks {
    const val EXTRA_ROUTE = "widget_route"
    const val EXTRA_RETAILER_ID = "widget_retailer_id"
    const val EXTRA_DUE_ONLY = "widget_due_only"
    const val EXTRA_LOW_STOCK_ONLY = "widget_low_stock_only"
    const val EXTRA_SALESMAN_ID = "widget_salesman_id"
    const val EXTRA_AUTO_SCAN = "widget_auto_scan"

    fun launchIntent(
        context: Context,
        route: String = "DASHBOARD",
        retailerId: String? = null,
        dueOnly: Boolean = false,
        lowStockOnly: Boolean = false,
        salesmanId: String? = null,
        autoScan: Boolean = false
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            action = "com.example.WIDGET_NAV_${route}_${System.currentTimeMillis()}"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ROUTE, route)
            if (retailerId != null) putExtra(EXTRA_RETAILER_ID, retailerId)
            putExtra(EXTRA_DUE_ONLY, dueOnly)
            putExtra(EXTRA_LOW_STOCK_ONLY, lowStockOnly)
            if (salesmanId != null) putExtra(EXTRA_SALESMAN_ID, salesmanId)
            putExtra(EXTRA_AUTO_SCAN, autoScan)
        }
    }
}
