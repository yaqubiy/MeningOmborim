package uz.meningomborim.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        EmployeeEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        IndividualAssetEntity::class,
        TransactionEntity::class,
        TransactionItemEntity::class,
        StockMovementEntity::class,
        AuditLogEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class WarehouseDatabase : RoomDatabase() {
    abstract fun dashboardDao(): DashboardDao
    abstract fun productDao(): ProductDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun assetDao(): IndividualAssetDao
    abstract fun categoryDao(): CategoryDao
    abstract fun auditDao(): AuditDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        fun create(context: Context): WarehouseDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                WarehouseDatabase::class.java,
                "mening_omborim.db"
            ).addMigrations(MIGRATION_1_2).build()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN itemPhotoPath TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN facePhotoPath TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN signaturePath TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN facePhotoConsent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN previousHash TEXT")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN entryHash TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
