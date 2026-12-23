package uz.meningomborim.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class DashboardStats(
    val productCount: Int,
    val assetCount: Int,
    val availableAssetCount: Int,
    val assignedAssetCount: Int,
    val materialQuantityMilli: Long,
    val activeEmployees: Int,
    val overdueItems: Int
)

@Dao
interface DashboardDao {
    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM products) AS productCount,
            (SELECT COUNT(*) FROM individual_assets) AS assetCount,
            (SELECT COUNT(*) FROM individual_assets WHERE status = 'AVAILABLE') AS availableAssetCount,
            (SELECT COUNT(*) FROM individual_assets WHERE status = 'ASSIGNED') AS assignedAssetCount,
            (SELECT COALESCE(SUM(stockQuantityMilli), 0) FROM products WHERE trackingType = 'QUANTITY') AS materialQuantityMilli,
            (SELECT COUNT(*) FROM employees WHERE isArchived = 0) AS activeEmployees,
            (SELECT COUNT(*) FROM transaction_items WHERE status = 'OPEN' AND dueAt < :now) AS overdueItems
        """
    )
    fun observeStats(now: Long): Flow<DashboardStats>

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC LIMIT 5")
    fun observeRecentTransactions(): Flow<List<TransactionEntity>>
}

@Dao
interface AuditDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: AuditLogEntity)

    @Query("SELECT * FROM audit_logs ORDER BY rowid DESC LIMIT 1")
    suspend fun latest(): AuditLogEntity?

    @Query("SELECT * FROM audit_logs ORDER BY rowid")
    suspend fun all(): List<AuditLogEntity>

    @Query("SELECT * FROM audit_logs ORDER BY rowid DESC")
    fun observeAll(): Flow<List<AuditLogEntity>>
}
