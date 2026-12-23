package uz.meningomborim.app.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "employees",
    indices = [Index("isArchived"), Index("fullName")]
)
data class EmployeeEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val phone: String? = null,
    val position: String? = null,
    val photoPath: String? = null,
    val startedAt: Long? = null,
    val note: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long
)

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId"), Index("trackingType"), Index("name")]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val categoryId: String? = null,
    val trackingType: String,
    val brand: String? = null,
    val model: String? = null,
    val photoPath: String? = null,
    val stockQuantityMilli: Long = 0,
    val unit: String = "dona",
    val reorderThresholdMilli: Long = 0,
    val purchasePriceMinor: Long? = null,
    val currencyCode: String? = null,
    val location: String? = null,
    val note: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "individual_assets",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("productId"),
        Index(value = ["inventoryCode"], unique = true),
        Index(value = ["serialNumber"], unique = true),
        Index(value = ["barcodeValue"], unique = true),
        Index(value = ["qrValue"], unique = true),
        Index("status")
    ]
)
data class IndividualAssetEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val inventoryCode: String,
    val serialNumber: String? = null,
    val barcodeValue: String? = null,
    val qrValue: String? = null,
    val status: String = "AVAILABLE",
    val condition: String = "GOOD",
    val purchasedAt: Long? = null,
    val purchasePriceMinor: Long? = null,
    val note: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employeeId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("employeeId"), Index("type"), Index("occurredAt")]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val employeeId: String? = null,
    val occurredAt: Long,
    val note: String? = null,
    val correctsTransactionId: String? = null,
    val itemPhotoPath: String? = null,
    val facePhotoPath: String? = null,
    val signaturePath: String? = null,
    @ColumnInfo(defaultValue = "0") val facePhotoConsent: Boolean = false,
    val createdAt: Long
)

@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = IndividualAssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("transactionId"), Index("productId"), Index("assetId"), Index("status")]
)
data class TransactionItemEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val productId: String,
    val assetId: String? = null,
    val quantityMilli: Long,
    val outstandingQuantityMilli: Long = 0,
    val issueType: String? = null,
    val dueAt: Long? = null,
    val status: String,
    val conditionAtIssue: String? = null,
    val note: String? = null
)

@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("productId"), Index("transactionId"), Index("occurredAt")]
)
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val transactionId: String,
    val quantityDeltaMilli: Long,
    val occurredAt: Long,
    val note: String? = null
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("entityType"), Index("entityId"), Index("occurredAt")]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val action: String,
    val occurredAt: Long,
    val details: String? = null,
    val previousHash: String? = null,
    @ColumnInfo(defaultValue = "''") val entryHash: String = ""
)
