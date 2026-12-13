package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        ProductEntity::class,
        StockReceiptEntity::class,
        ImeiUnitEntity::class,
        RetailerEntity::class,
        SaleEntity::class,
        StockMovementEntity::class,
        RetailerPaymentEntity::class,
        SupplierPaymentEntity::class,
        DepositEntity::class,
        DealerBlockEntity::class,
        DealerRiskAssessmentEntity::class,
        BusinessAuditEntity::class,
        BusinessExportEntity::class,
        ExpenseEntity::class,
        SalesReturnEntity::class,
        PurchaseReturnEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FirozaDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun stockReceiptDao(): StockReceiptDao
    abstract fun imeiUnitDao(): ImeiUnitDao
    abstract fun retailerDao(): RetailerDao
    abstract fun saleDao(): SaleDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun retailerPaymentDao(): RetailerPaymentDao
    abstract fun supplierPaymentDao(): SupplierPaymentDao
    abstract fun depositDao(): DepositDao
    abstract fun dealerRiskDao(): DealerRiskDao
    abstract fun auditAndExportDao(): AuditAndExportDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun salesReturnDao(): SalesReturnDao
    abstract fun purchaseReturnDao(): PurchaseReturnDao

    companion object {
        @Volatile
        private var INSTANCE: FirozaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN monthlyTarget REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE users ADD COLUMN commissionRate REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE retailers ADD COLUMN creditLimit REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sales ADD COLUMN subtotal REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sales ADD COLUMN discount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sales ADD COLUMN deliveryCharge REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE imei_units ADD COLUMN warrantyMonths INTEGER NOT NULL DEFAULT 12")
                db.execSQL("ALTER TABLE imei_units ADD COLUMN soldAt INTEGER")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS expenses (
                        id TEXT NOT NULL PRIMARY KEY,
                        category TEXT NOT NULL,
                        title TEXT NOT NULL,
                        amount REAL NOT NULL,
                        salesmanId TEXT,
                        spentOn TEXT NOT NULL,
                        note TEXT,
                        createdBy TEXT,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_spentOn ON expenses(spentOn)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_salesmanId ON expenses(salesmanId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sales_returns (
                        id TEXT NOT NULL PRIMARY KEY,
                        saleId TEXT NOT NULL,
                        retailerId TEXT NOT NULL,
                        salesmanId TEXT NOT NULL,
                        productId TEXT NOT NULL,
                        imei TEXT,
                        qty INTEGER NOT NULL,
                        refundAmount REAL NOT NULL,
                        resolution TEXT NOT NULL,
                        replacementImei TEXT,
                        note TEXT,
                        createdBy TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sales_returns_saleId ON sales_returns(saleId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sales_returns_retailerId ON sales_returns(retailerId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS purchase_returns (
                        id TEXT NOT NULL PRIMARY KEY,
                        supplier TEXT NOT NULL,
                        productId TEXT NOT NULL,
                        receiptId TEXT,
                        imei TEXT,
                        qty INTEGER NOT NULL,
                        creditAmount REAL NOT NULL,
                        note TEXT,
                        createdBy TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_purchase_returns_supplier ON purchase_returns(supplier)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_purchase_returns_productId ON purchase_returns(productId)")
            }
        }

        fun getInstance(context: Context): FirozaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FirozaDatabase::class.java,
                    "firoza_enterprise.db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
