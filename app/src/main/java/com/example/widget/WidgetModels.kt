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

data class WidgetSupplierDueItem(
    val supplier: String,
    val purchaseTotal: Double,
    val paidTotal: Double,
    val due: Double,
    val receiptCount: Int
)

data class WidgetDealerRiskItem(
    val retailerId: String,
    val name: String,
    val phone: String?,
    val salesmanName: String?,
    val totalDue: Double,
    val overdueAmount: Double,
    val ageDays: Int,
    val blocked: Boolean,
    val riskScore: Int?,
    val reasonBn: String?,
    val reasonEn: String?
)

data class WidgetImeiPreview(
    val imei: String,
    val productName: String,
    val status: String,
    val holderName: String?
)

data class WidgetImeiLookupDetail(
    val imei: String,
    val productId: String,
    val productName: String,
    val productModel: String?,
    val sellingPrice: Double,
    val unitCost: Double?,
    val status: String,
    val salesmanId: String?,
    val salesmanName: String?,
    val retailerId: String?,
    val retailerName: String?,
    val supplier: String?,
    val receivedOn: String?
)

data class WidgetSnapshot(
    val signedIn: Boolean,
    val userName: String,
    val isAdmin: Boolean,
    val canSell: Boolean,
    val canCollectPayment: Boolean,
    val canReturn: Boolean,
    val lang: AppLang,
    val businessName: String,
    val todaySales: Double,
    val monthSales: Double,
    val todayCollected: Double,
    val totalCollected: Double,
    val cashInHand: Double,
    val totalRetailerDue: Double,
    val overdueTotal: Double,
    val overdueCount: Int,
    val warehouseQty: Int,
    val heldQty: Int,
    val lowStockCount: Int,
    val todayGrossProfit: Double,
    val knownGrossProfit: Double,
    val returnedQty: Int,
    val damagedQty: Int,
    val totalSupplierPurchase: Double,
    val totalSupplierPaid: Double,
    val totalSupplierDue: Double,
    val imeiInStockCount: Int,
    val imeiWithSalesmanCount: Int,
    val imeiSoldCount: Int,
    val imeiDamagedCount: Int,
    val recentImeis: List<WidgetImeiPreview>,
    val dueRetailers: List<WidgetRetailerDueItem>,
    val overdueRetailers: List<WidgetRetailerDueItem>,
    val stockItems: List<WidgetLowStockItem>,
    val lowStockItems: List<WidgetLowStockItem>,
    val salesmenCash: List<WidgetSalesmanCashItem>,
    val supplierDues: List<WidgetSupplierDueItem>,
    val dealerRisks: List<WidgetDealerRiskItem>,
    val updatedAtMillis: Long
)

object WidgetOverlayOps {
    const val EXTRA_OP = "widget_op"
    const val EXTRA_RETAILER_ID = "widget_op_retailer_id"
    const val EXTRA_SALESMAN_ID = "widget_op_salesman_id"
    const val EXTRA_PRODUCT_ID = "widget_op_product_id"
    const val EXTRA_SUPPLIER = "widget_op_supplier"
    const val EXTRA_IMEI = "widget_op_imei"
    const val EXTRA_AUTO_SCAN = "widget_op_auto_scan"

    const val OP_QUICK_SALE = "quick_sale"
    const val OP_COLLECT_PAYMENT = "collect_payment"
    const val OP_DEPOSIT = "deposit"
    const val OP_STOCK_ISSUE = "stock_issue"
    const val OP_RETURN_DAMAGE = "return_damage"
    const val OP_RECEIVE_STOCK = "receive_stock"
    const val OP_PAY_SUPPLIER = "pay_supplier"
    const val OP_IMEI_LOOKUP = "imei_lookup"
    const val OP_DEALER_BLOCK = "dealer_block"

    fun overlayIntent(
        context: Context,
        op: String,
        retailerId: String? = null,
        salesmanId: String? = null,
        productId: String? = null,
        supplier: String? = null,
        imei: String? = null,
        autoScan: Boolean = false
    ): Intent {
        return Intent(context, WidgetQuickActionActivity::class.java).apply {
            action = "com.example.WIDGET_OP_${op}_${System.nanoTime()}"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            putExtra(EXTRA_OP, op)
            if (retailerId != null) putExtra(EXTRA_RETAILER_ID, retailerId)
            if (salesmanId != null) putExtra(EXTRA_SALESMAN_ID, salesmanId)
            if (productId != null) putExtra(EXTRA_PRODUCT_ID, productId)
            if (supplier != null) putExtra(EXTRA_SUPPLIER, supplier)
            if (imei != null) putExtra(EXTRA_IMEI, imei)
            putExtra(EXTRA_AUTO_SCAN, autoScan)
        }
    }
}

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

