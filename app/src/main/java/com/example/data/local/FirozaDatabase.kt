package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
        BusinessExportEntity::class
    ],
    version = 1,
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

    companion object {
        @Volatile
        private var INSTANCE: FirozaDatabase? = null

        fun getInstance(context: Context): FirozaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FirozaDatabase::class.java,
                    "firoza_enterprise.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
