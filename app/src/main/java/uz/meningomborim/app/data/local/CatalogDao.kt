package uz.meningomborim.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class OpenReturnRow(
    val itemId: String,
    val employeeName: String,
    val productName: String,
    val outstandingQuantityMilli: Long,
    val dueAt: Long?,
    val assetId: String?
)

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.ABIGNORE)
    suspend fun insert(category: CategoryEntity): Long

    @Query("SELECT * FROM categories ORDER BY name")
    fun observeAll(): Flow<List<CategoryEntity>>
}

@Dao
interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity)

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("SELECT * FROM products ORDER BY name")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT * FROM products
        WHERE name LIKE '%' || :query || '%'
           OR brand LIKE '%' || :query || '%'
           OR model LIKE '%' || :query || '%'
           OR id LIKE '%' || :query || '%'
        ORDER BY name
        """
    )
    fun search(query: String): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM individual_assets WHERE productId = :productId")
    suspend fun assetCount(productId: String): Int

    @Query("SELECT COUNT(*) FROM transaction_items WHERE productId = :productId")
    suspend fun transactionCount(productId: String): Int

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun findById(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE trackingType = 'QUANTITY' ORDER BY name")
    fun observeQuantityProducts(): Flow<List<ProductEntity>>
}

@Dao
interface EmployeeDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(employee: EmployeeEntity)

    @Update
    suspend fun update(employee: EmployeeEntity)

    @Delete
    suspend fun delete(employee: EmployeeEntity)

    @Query("SELECT * FROM employees WHERE isArchived = 0 ORDER BY fullName")
    fun observeActive(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees WHERE fullName LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR position LIKE '%' || :query || '%' ORDER BY fullName")
    fun search(query: String): Flow<List<EmployeeEntity>>

    @Query("SELECT COUNT(*) FROM transactions WHERE employeeId = :employeeId")
    suspend fun transactionCount(employeeId: String): Int

    @Query("SELECT * FROM employees WHERE id = :id")
    suspend fun findById(id: String): EmployeeEntity?
}

@Dao
interface IndividualAssetDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(asset: IndividualAssetEntity)

    @Update
    suspend fun update(asset: IndividualAssetEntity)

    @Query("SELECT * FROM individual_assets ORDER BY inventoryCode")
    fun observeAll(): Flow<List<IndividualAssetEntity>>

    @Query(
        """
        SELECT * FROM individual_assets
        WHERE inventoryCode = :code
           OR serialNumber = :code
           OR barcodeValue = :code
           OR qrValue = :code
        LIMIT 1
        """
    )
    suspend fun findByCode(code: String): IndividualAssetEntity?

    @Query("SELECT COUNT(*) FROM transaction_items WHERE assetId = :assetId")
    suspend fun transactionCount(assetId: String): Int

    @Query("SELECT * FROM individual_assets WHERE id = :id")
    suspend fun findById(id: String): IndividualAssetEntity?

    @Query("SELECT * FROM individual_assets WHERE inventoryCode LIKE '%' || :query || '%' OR serialNumber LIKE '%' || :query || '%' OR barcodeValue LIKE '%' || :query || '%' OR qrValue LIKE '%' || :query || '%' ORDER BY inventoryCode")
    fun search(query: String): Flow<List<IndividualAssetEntity>>
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItem(item: TransactionItemEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMovement(movement: StockMovementEntity)

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId")
    suspend fun itemsForTransaction(transactionId: String): List<TransactionItemEntity>

    @Query("SELECT * FROM transaction_items WHERE id = :id")
    suspend fun findItem(id: String): TransactionItemEntity?

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun findTransaction(id: String): TransactionEntity?

    @Update
    suspend fun updateItem(item: TransactionItemEntity)

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun findProduct(id: String): ProductEntity?

    @Query("UPDATE products SET stockQuantityMilli = stockQuantityMilli + :delta WHERE id = :productId")
    suspend fun adjustStock(productId: String, delta: Long)

    @Query("UPDATE individual_assets SET status = :status WHERE id = :assetId")
    suspend fun updateAssetStatus(assetId: String, status: String)

    @Query("UPDATE individual_assets SET status = 'ASSIGNED', condition = :condition WHERE id = :assetId AND status = 'AVAILABLE'")
    suspend fun assignAsset(assetId: String, condition: String): Int

    @Query("UPDATE individual_assets SET status = CASE WHEN :condition IN ('DAMAGED', 'BROKEN') THEN 'DAMAGED' ELSE 'AVAILABLE' END, condition = :condition WHERE id = :assetId AND status = 'ASSIGNED'")
    suspend fun returnAsset(assetId: String, condition: String): Int

    @Query(
        """
        SELECT ti.id AS itemId,
               e.fullName AS employeeName,
               p.name AS productName,
               ti.outstandingQuantityMilli AS outstandingQuantityMilli,
               ti.dueAt AS dueAt,
               ti.assetId AS assetId
        FROM transaction_items ti
        JOIN transactions t ON t.id = ti.transactionId
        JOIN employees e ON e.id = t.employeeId
        JOIN products p ON p.id = ti.productId
        WHERE ti.status = 'OPEN' AND ti.outstandingQuantityMilli > 0
        ORDER BY ti.dueAt
        """
    )
    fun observeOpenReturns(): Flow<List<OpenReturnRow>>
}
