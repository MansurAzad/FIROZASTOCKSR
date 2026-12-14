package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY fullName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY fullName COLLATE NOCASE ASC")
    suspend fun getAll(): List<UserEntity>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE lower(email) = lower(:email) LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(users: List<UserEntity>)

    @Update
    suspend fun update(user: UserEntity)

    @Query("DELETE FROM users WHERE id != :keepUserId")
    suspend fun deleteOtherUsers(keepUserId: String)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM users")
    suspend fun deleteAll()
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface StockReceiptDao {
    @Query("SELECT * FROM stock_receipts ORDER BY receivedOn DESC, receiptOrder DESC")
    fun observeAll(): Flow<List<StockReceiptEntity>>

    @Query("SELECT * FROM stock_receipts WHERE productId = :productId ORDER BY receivedOn DESC, receiptOrder DESC")
    suspend fun getForProduct(productId: String): List<StockReceiptEntity>

    @Query("SELECT * FROM stock_receipts WHERE productId = :productId AND quantityRemaining > 0 ORDER BY receivedOn ASC, receiptOrder ASC")
    suspend fun getAvailableFifo(productId: String): List<StockReceiptEntity>

    @Query("SELECT COALESCE(MAX(receiptOrder), 0) FROM stock_receipts")
    suspend fun maxOrder(): Long

    @Query("SELECT * FROM stock_receipts ORDER BY id ASC")
    suspend fun getAll(): List<StockReceiptEntity>

    @Query("SELECT * FROM stock_receipts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StockReceiptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(receipt: StockReceiptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(receipts: List<StockReceiptEntity>)

    @Update
    suspend fun update(receipt: StockReceiptEntity)

    @Query("DELETE FROM stock_receipts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM stock_receipts")
    suspend fun deleteAll()
}

@Dao
interface ImeiUnitDao {
    @Query("SELECT * FROM imei_units ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ImeiUnitEntity>>

    @Query("SELECT * FROM imei_units ORDER BY id ASC")
    suspend fun getAll(): List<ImeiUnitEntity>

    @Query("SELECT * FROM imei_units WHERE imei = :imei LIMIT 1")
    suspend fun getByImei(imei: String): ImeiUnitEntity?

    @Query("SELECT * FROM imei_units WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ImeiUnitEntity?

    @Query("SELECT * FROM imei_units WHERE salesmanId = :salesmanId AND status = 'with_salesman' ORDER BY imei ASC")
    suspend fun getHeldBySalesman(salesmanId: String): List<ImeiUnitEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(units: List<ImeiUnitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(units: List<ImeiUnitEntity>)

    @Update
    suspend fun update(unit: ImeiUnitEntity)

    @Query("DELETE FROM imei_units WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM imei_units WHERE receiptId = :receiptId")
    suspend fun deleteByReceiptId(receiptId: String)

    @Query("DELETE FROM imei_units")
    suspend fun deleteAll()
}

@Dao
interface RetailerDao {
    @Query("SELECT * FROM retailers ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<RetailerEntity>>

    @Query("SELECT * FROM retailers ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<RetailerEntity>

    @Query("SELECT * FROM retailers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RetailerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(retailer: RetailerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(retailers: List<RetailerEntity>)

    @Update
    suspend fun update(retailer: RetailerEntity)

    @Query("DELETE FROM retailers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM retailers")
    suspend fun deleteAll()
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales ORDER BY id ASC")
    suspend fun getAll(): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SaleEntity?

    @Query("SELECT * FROM sales WHERE retailerId = :retailerId ORDER BY createdAt DESC, id DESC")
    suspend fun getByRetailer(retailerId: String): List<SaleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sales: List<SaleEntity>)

    @Update
    suspend fun update(sale: SaleEntity)

    @Query("DELETE FROM sales WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sales")
    suspend fun deleteAll()
}

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY id ASC")
    suspend fun getAll(): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StockMovementEntity?

    @Query("SELECT * FROM stock_movements WHERE saleId = :saleId")
    suspend fun getBySaleId(saleId: String): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements WHERE salesmanId = :salesmanId AND productId = :productId")
    suspend fun getForSalesmanProduct(salesmanId: String, productId: String): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements WHERE salesmanId = :salesmanId")
    suspend fun getForSalesman(salesmanId: String): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: StockMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movements: List<StockMovementEntity>)

    @Query("DELETE FROM stock_movements WHERE saleId = :saleId")
    suspend fun deleteBySaleId(saleId: String)

    @Query("DELETE FROM stock_movements WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM stock_movements")
    suspend fun deleteAll()
}

@Dao
interface RetailerPaymentDao {
    @Query("SELECT * FROM retailer_payments ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RetailerPaymentEntity>>

    @Query("SELECT * FROM retailer_payments ORDER BY id ASC")
    suspend fun getAll(): List<RetailerPaymentEntity>

    @Query("SELECT * FROM retailer_payments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RetailerPaymentEntity?

    @Query("SELECT * FROM retailer_payments WHERE retailerId = :retailerId ORDER BY createdAt DESC, id DESC")
    suspend fun getByRetailer(retailerId: String): List<RetailerPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: RetailerPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<RetailerPaymentEntity>)

    @Update
    suspend fun update(payment: RetailerPaymentEntity)

    @Query("DELETE FROM retailer_payments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM retailer_payments")
    suspend fun deleteAll()
}

@Dao
interface SupplierPaymentDao {
    @Query("SELECT * FROM supplier_payments ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SupplierPaymentEntity>>

    @Query("SELECT * FROM supplier_payments ORDER BY id ASC")
    suspend fun getAll(): List<SupplierPaymentEntity>

    @Query("SELECT * FROM supplier_payments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SupplierPaymentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: SupplierPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<SupplierPaymentEntity>)

    @Update
    suspend fun update(payment: SupplierPaymentEntity)

    @Query("DELETE FROM supplier_payments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM supplier_payments")
    suspend fun deleteAll()
}

@Dao
interface DepositDao {
    @Query("SELECT * FROM deposits ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DepositEntity>>

    @Query("SELECT * FROM deposits ORDER BY id ASC")
    suspend fun getAll(): List<DepositEntity>

    @Query("SELECT * FROM deposits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DepositEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(deposit: DepositEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(deposits: List<DepositEntity>)

    @Update
    suspend fun update(deposit: DepositEntity)

    @Query("DELETE FROM deposits WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM deposits")
    suspend fun deleteAll()
}

@Dao
interface DealerRiskDao {
    @Query("SELECT * FROM dealer_blocks")
    fun observeBlocks(): Flow<List<DealerBlockEntity>>

    @Query("SELECT * FROM dealer_blocks ORDER BY retailerId ASC")
    suspend fun getBlocks(): List<DealerBlockEntity>

    @Query("SELECT * FROM dealer_blocks WHERE retailerId = :retailerId LIMIT 1")
    suspend fun getBlock(retailerId: String): DealerBlockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlock(block: DealerBlockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllBlocks(blocks: List<DealerBlockEntity>)

    @Query("DELETE FROM dealer_blocks WHERE retailerId = :retailerId")
    suspend fun deleteBlockByRetailer(retailerId: String)

    @Query("DELETE FROM dealer_blocks")
    suspend fun deleteAllBlocks()

    @Query("SELECT * FROM dealer_risk_assessments")
    fun observeAssessments(): Flow<List<DealerRiskAssessmentEntity>>

    @Query("SELECT * FROM dealer_risk_assessments ORDER BY retailerId ASC")
    suspend fun getAssessments(): List<DealerRiskAssessmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssessments(items: List<DealerRiskAssessmentEntity>)

    @Query("DELETE FROM dealer_risk_assessments WHERE retailerId = :retailerId")
    suspend fun deleteAssessmentByRetailer(retailerId: String)

    @Query("DELETE FROM dealer_risk_assessments")
    suspend fun deleteAllAssessments()
}

@Dao
interface AuditAndExportDao {
    @Query("SELECT * FROM business_audit ORDER BY createdAt DESC LIMIT 500")
    fun observeAudit(): Flow<List<BusinessAuditEntity>>

    @Query("SELECT * FROM business_audit WHERE action IN ('access_change', 'password_reset', 'salesman_compensation') ORDER BY createdAt DESC LIMIT 200")
    fun observeAccessHistory(): Flow<List<BusinessAuditEntity>>

    @Query("SELECT * FROM business_audit ORDER BY createdAt ASC, id ASC")
    suspend fun getAllAudit(): List<BusinessAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudit(entry: BusinessAuditEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllAudit(entries: List<BusinessAuditEntity>)

    @Query("DELETE FROM business_audit WHERE id = :id")
    suspend fun deleteAuditById(id: String)

    @Query("DELETE FROM business_audit")
    suspend fun deleteAllAudit()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExport(export: BusinessExportEntity)

    @Query("SELECT * FROM business_exports WHERE id = :id AND actor = :actor LIMIT 1")
    suspend fun getExport(id: String, actor: String): BusinessExportEntity?

    @Query("SELECT * FROM business_exports WHERE id = :id LIMIT 1")
    suspend fun getExportById(id: String): BusinessExportEntity?

    @Query("DELETE FROM business_exports WHERE id != :keepId")
    suspend fun deleteExportsExcept(keepId: String)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY spentOn DESC, createdAt DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY id ASC")
    suspend fun getAll(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface SalesReturnDao {
    @Query("SELECT * FROM sales_returns ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SalesReturnEntity>>

    @Query("SELECT * FROM sales_returns ORDER BY id ASC")
    suspend fun getAll(): List<SalesReturnEntity>

    @Query("SELECT * FROM sales_returns WHERE saleId = :saleId ORDER BY createdAt DESC")
    suspend fun getBySaleId(saleId: String): List<SalesReturnEntity>

    @Query("SELECT * FROM sales_returns WHERE retailerId = :retailerId ORDER BY createdAt DESC")
    suspend fun getByRetailer(retailerId: String): List<SalesReturnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ret: SalesReturnEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rets: List<SalesReturnEntity>)

    @Query("DELETE FROM sales_returns WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sales_returns")
    suspend fun deleteAll()
}

@Dao
interface PurchaseReturnDao {
    @Query("SELECT * FROM purchase_returns ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PurchaseReturnEntity>>

    @Query("SELECT * FROM purchase_returns ORDER BY id ASC")
    suspend fun getAll(): List<PurchaseReturnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ret: PurchaseReturnEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rets: List<PurchaseReturnEntity>)

    @Query("DELETE FROM purchase_returns WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM purchase_returns")
    suspend fun deleteAll()
}

@Dao
interface RetailerAssignmentDao {
    @Query("SELECT * FROM retailer_salesman_assignments ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<RetailerSalesmanAssignmentEntity>>

    @Query("SELECT * FROM retailer_salesman_assignments ORDER BY id ASC")
    suspend fun getAll(): List<RetailerSalesmanAssignmentEntity>

    @Query("SELECT * FROM retailer_salesman_assignments WHERE retailerId = :retailerId ORDER BY createdAt ASC")
    suspend fun getForRetailer(retailerId: String): List<RetailerSalesmanAssignmentEntity>

    @Query("SELECT * FROM retailer_salesman_assignments WHERE salesmanId = :salesmanId AND active = 1")
    suspend fun getActiveForSalesman(salesmanId: String): List<RetailerSalesmanAssignmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RetailerSalesmanAssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RetailerSalesmanAssignmentEntity>)

    @Update
    suspend fun update(item: RetailerSalesmanAssignmentEntity)

    @Query("DELETE FROM retailer_salesman_assignments WHERE retailerId = :retailerId")
    suspend fun deleteByRetailer(retailerId: String)

    @Query("DELETE FROM retailer_salesman_assignments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM retailer_salesman_assignments")
    suspend fun deleteAll()
}

@Dao
interface RetailerApprovalDao {
    @Query("SELECT * FROM retailer_approval_requests ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<RetailerApprovalRequestEntity>>

    @Query("SELECT * FROM retailer_approval_requests ORDER BY id ASC")
    suspend fun getAll(): List<RetailerApprovalRequestEntity>

    @Query("SELECT * FROM retailer_approval_requests WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RetailerApprovalRequestEntity?

    @Query("SELECT * FROM retailer_approval_requests WHERE retailerId = :retailerId AND status = 'pending' ORDER BY createdAt DESC")
    suspend fun getPendingForRetailer(retailerId: String): List<RetailerApprovalRequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RetailerApprovalRequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RetailerApprovalRequestEntity>)

    @Update
    suspend fun update(item: RetailerApprovalRequestEntity)

    @Query("DELETE FROM retailer_approval_requests WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM retailer_approval_requests WHERE retailerId = :retailerId")
    suspend fun deleteByRetailer(retailerId: String)

    @Query("DELETE FROM retailer_approval_requests")
    suspend fun deleteAll()
}

@Dao
interface SyncOutboxDao {
    @Query("SELECT * FROM sync_outbox ORDER BY createdAt ASC")
    suspend fun getAll(): List<SyncOutboxEntity>

    @Query("SELECT COUNT(*) FROM sync_outbox")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_outbox")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SyncOutboxEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SyncOutboxEntity>)

    @Query("DELETE FROM sync_outbox WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM sync_outbox WHERE tableName = :tableName AND recordId = :recordId")
    suspend fun deleteByTableAndRecord(tableName: String, recordId: String)

    @Query("DELETE FROM sync_outbox")
    suspend fun deleteAll()
}
