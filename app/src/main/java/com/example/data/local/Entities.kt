package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val passwordHash: String,
    val fullName: String,
    val phone: String?,
    val role: String, // "admin" | "super_admin" | "dealer_admin" | "dealer_manager" | "salesman"
    val active: Boolean,
    val permSales: Boolean = true,
    val permReturns: Boolean = true,
    val permRetailerManage: Boolean = true,
    val permCollectPayment: Boolean = true,
    val monthlyTarget: Double = 0.0,
    val commissionRate: Double = 0.0,
    val createdAt: Long
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val model: String?,
    val sellingPrice: Double,
    val costPrice: Double?,
    val isSmartphone: Boolean,
    val stockQty: Int,
    val lowStockThreshold: Int = 0,
    val createdAt: Long
)

@Entity(
    tableName = "stock_receipts",
    indices = [Index(value = ["productId", "receivedOn", "receiptOrder"])]
)
data class StockReceiptEntity(
    @PrimaryKey val id: String,
    val receiptOrder: Long,
    val productId: String,
    val supplier: String,
    val purchaseReference: String?,
    val batchReference: String?,
    val quantityReceived: Int,
    val quantityRemaining: Int,
    val unitCost: Double?,
    val receivedOn: String,
    val note: String?,
    val createdBy: String?,
    val createdAt: Long
)

@Entity(
    tableName = "imei_units",
    indices = [
        Index(value = ["imei"], unique = true),
        Index(value = ["productId"]),
        Index(value = ["salesmanId"])
    ]
)
data class ImeiUnitEntity(
    @PrimaryKey val id: String,
    val imei: String,
    val productId: String,
    val receiptId: String?,
    val status: String, // "in_stock" | "with_salesman" | "sold" | "damaged" | "returned_supplier"
    val salesmanId: String?,
    val retailerId: String?,
    val warrantyMonths: Int = 12,
    val soldAt: Long? = null,
    val createdAt: Long
)

@Entity(
    tableName = "retailers",
    indices = [Index(value = ["salesmanId"])]
)
data class RetailerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String?,
    val address: String?,
    val salesmanId: String,
    val creditLimit: Double = 0.0,
    val defaultDiscountPercent: Double = 0.0,
    val paymentDueDays: Int = 30,
    val createdAt: Long
)

@Entity(
    tableName = "retailer_salesman_assignments",
    indices = [
        Index(value = ["retailerId"]),
        Index(value = ["salesmanId"]),
        Index(value = ["retailerId", "salesmanId"], unique = true)
    ]
)
data class RetailerSalesmanAssignmentEntity(
    @PrimaryKey val id: String,
    val retailerId: String,
    val salesmanId: String,
    val brandScope: String = "",
    val creditLimit: Double = 0.0,
    val discountPercent: Double = 0.0,
    val paymentDueDays: Int = 30,
    val active: Boolean = true,
    val assignedBy: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "retailer_approval_requests",
    indices = [
        Index(value = ["retailerId"]),
        Index(value = ["status"])
    ]
)
data class RetailerApprovalRequestEntity(
    @PrimaryKey val id: String,
    val retailerId: String,
    val requestedBy: String,
    val requestedByName: String,
    val currentCreditLimit: Double,
    val proposedCreditLimit: Double,
    val currentDiscountPercent: Double,
    val proposedDiscountPercent: Double,
    val currentPaymentDueDays: Int,
    val proposedPaymentDueDays: Int,
    val reason: String,
    val status: String, // "pending" | "approved" | "rejected"
    val reviewedBy: String?,
    val reviewedByName: String?,
    val reviewNote: String?,
    val createdAt: Long,
    val reviewedAt: Long?
)

@Entity(
    tableName = "sales",
    indices = [Index(value = ["retailerId"]), Index(value = ["salesmanId"])]
)
data class SaleEntity(
    @PrimaryKey val id: String,
    val salesmanId: String,
    val retailerId: String,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val deliveryCharge: Double = 0.0,
    val total: Double,
    val paid: Double,
    val createdAt: Long
)

@Entity(
    tableName = "stock_movements",
    indices = [
        Index(value = ["salesmanId", "productId"]),
        Index(value = ["saleId"]),
        Index(value = ["retailerId"]),
        Index(value = ["receiptId"])
    ]
)
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val salesmanId: String,
    val productId: String,
    val kind: String, // "issue" | "sale" | "return" | "damage"
    val qty: Int,
    val unitPrice: Double,
    val unitCost: Double?,
    val receiptId: String?,
    val imei: String?,
    val saleId: String?,
    val retailerId: String?,
    val createdAt: Long
)

@Entity(
    tableName = "retailer_payments",
    indices = [Index(value = ["retailerId"]), Index(value = ["salesmanId"])]
)
data class RetailerPaymentEntity(
    @PrimaryKey val id: String,
    val retailerId: String,
    val salesmanId: String,
    val amount: Double,
    val note: String?,
    val createdAt: Long
)

@Entity(
    tableName = "supplier_payments",
    indices = [Index(value = ["supplier"])]
)
data class SupplierPaymentEntity(
    @PrimaryKey val id: String,
    val supplier: String,
    val amount: Double,
    val note: String?,
    val receivedBy: String?,
    val createdAt: Long
)

@Entity(
    tableName = "deposits",
    indices = [Index(value = ["salesmanId"])]
)
data class DepositEntity(
    @PrimaryKey val id: String,
    val salesmanId: String,
    val amount: Double,
    val note: String?,
    val receivedBy: String?,
    val createdAt: Long
)

@Entity(tableName = "dealer_blocks")
data class DealerBlockEntity(
    @PrimaryKey val retailerId: String,
    val blocked: Boolean,
    val confirmedBy: String,
    val confirmedAt: Long
)

@Entity(tableName = "dealer_risk_assessments")
data class DealerRiskAssessmentEntity(
    @PrimaryKey val retailerId: String,
    val score: Int,
    val reasonBn: String,
    val reasonEn: String,
    val actionBn: String,
    val actionEn: String,
    val assessedAt: Long,
    val assessedBy: String,
    val model: String,
    val factsJson: String
)

@Entity(tableName = "business_audit")
data class BusinessAuditEntity(
    @PrimaryKey val id: String,
    val actor: String,
    val action: String,
    val entity: String?,
    val entityId: String?,
    val reason: String?,
    val beforeData: String?,
    val afterData: String?,
    val createdAt: Long
)

@Entity(tableName = "business_exports")
data class BusinessExportEntity(
    @PrimaryKey val id: String,
    val actor: String,
    val snapshotJson: String,
    val createdAt: Long
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["spentOn"]), Index(value = ["salesmanId"])]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val category: String,
    val title: String,
    val amount: Double,
    val salesmanId: String?,
    val spentOn: String,
    val note: String?,
    val createdBy: String?,
    val createdAt: Long
)

@Entity(
    tableName = "sales_returns",
    indices = [Index(value = ["saleId"]), Index(value = ["retailerId"])]
)
data class SalesReturnEntity(
    @PrimaryKey val id: String,
    val saleId: String,
    val retailerId: String,
    val salesmanId: String,
    val productId: String,
    val imei: String?,
    val qty: Int,
    val refundAmount: Double,
    val resolution: String, // "refund_stock" | "damaged_rma" | "replaced"
    val replacementImei: String?,
    val note: String?,
    val createdBy: String,
    val createdAt: Long
)

@Entity(
    tableName = "purchase_returns",
    indices = [Index(value = ["supplier"]), Index(value = ["productId"])]
)
data class PurchaseReturnEntity(
    @PrimaryKey val id: String,
    val supplier: String,
    val productId: String,
    val receiptId: String?,
    val imei: String?,
    val qty: Int,
    val creditAmount: Double,
    val note: String?,
    val createdBy: String,
    val createdAt: Long
)

@Entity(
    tableName = "sync_outbox",
    indices = [
        Index(value = ["tableName", "recordId"], unique = true),
        Index(value = ["createdAt"])
    ]
)
data class SyncOutboxEntity(
    @PrimaryKey val id: String,
    val tableName: String,
    val recordId: String,
    val operation: String, // "upsert" | "delete"
    val payloadJson: String = "",
    val createdAt: Long,
    val retryCount: Int = 0,
    val lastError: String? = null
)

