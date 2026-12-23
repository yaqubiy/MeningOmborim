package uz.meningomborim.app.data

import androidx.room.withTransaction
import uz.meningomborim.app.data.local.AuditLogEntity
import uz.meningomborim.app.data.local.CategoryEntity
import uz.meningomborim.app.data.local.EmployeeEntity
import uz.meningomborim.app.data.local.IndividualAssetEntity
import uz.meningomborim.app.data.local.ProductEntity
import uz.meningomborim.app.data.local.StockMovementEntity
import uz.meningomborim.app.data.local.TransactionEntity
import uz.meningomborim.app.data.local.TransactionItemEntity
import uz.meningomborim.app.data.local.WarehouseDatabase
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.CancellationException

class WarehouseRepository(private val database: WarehouseDatabase) {
    fun observeProducts() = database.productDao().observeAll()
    fun searchProducts(query: String) = database.productDao().search(query)
    fun observeEmployees() = database.employeeDao().observeActive()
    fun searchEmployees(query: String) = database.employeeDao().search(query)
    fun observeCategories() = database.categoryDao().observeAll()
    fun observeAssets() = database.assetDao().observeAll()
    fun searchAssets(query: String) = database.assetDao().search(query)
    fun observeOpenReturns() = database.transactionDao().observeOpenReturns()
    fun observeAuditEntries() = database.auditDao().observeAll()
    suspend fun findAssetByCode(code: String) = database.assetDao().findByCode(code)

    suspend fun saveCategory(name: String): String {
        val id = UUID.randomUUID().toString()
        database.categoryDao().insert(CategoryEntity(id, name.trim(), System.currentTimeMillis()))
        return id
    }

    suspend fun saveProduct(product: ProductEntity) {
        database.withTransaction {
            val existing = database.productDao().findById(product.id)
            if (existing == null) database.productDao().insert(product)
            else database.productDao().update(product)
            appendAudit(
                entityType = "Product",
                entityId = product.id,
                action = if (existing == null) "CREATE" else "UPDATE",
                occurredAt = System.currentTimeMillis(),
                details = "name=${product.name}; trackingType=${product.trackingType}"
            )
        }
    }

    suspend fun deleteProduct(product: ProductEntity): Boolean =
        database.withTransaction {
            if (database.productDao().assetCount(product.id) > 0 ||
                database.productDao().transactionCount(product.id) > 0
            ) {
                false
            } else {
                database.productDao().delete(product)
                appendAudit(
                    entityType = "Product",
                    entityId = product.id,
                    action = "DELETE",
                    occurredAt = System.currentTimeMillis(),
                    details = "name=${product.name}"
                )
                true
            }
        }

    suspend fun saveEmployee(employee: EmployeeEntity) {
        database.withTransaction {
            val existing = database.employeeDao().findById(employee.id)
            if (existing == null) database.employeeDao().insert(employee)
            else database.employeeDao().update(employee)
            appendAudit(
                entityType = "Employee",
                entityId = employee.id,
                action = if (existing == null) "CREATE" else "UPDATE",
                occurredAt = System.currentTimeMillis(),
                details = "fullName=${employee.fullName}"
            )
        }
    }

    suspend fun deleteEmployee(employee: EmployeeEntity): Boolean =
        database.withTransaction {
            if (database.employeeDao().transactionCount(employee.id) > 0) {
                database.employeeDao().update(employee.copy(isArchived = true))
                appendAudit("Employee", employee.id, "ARCHIVE", System.currentTimeMillis(), "fullName=${employee.fullName}")
                false
            } else {
                database.employeeDao().delete(employee)
                appendAudit("Employee", employee.id, "DELETE", System.currentTimeMillis(), "fullName=${employee.fullName}")
                true
            }
        }

    suspend fun saveAsset(asset: IndividualAssetEntity) {
        database.withTransaction {
            val existing = database.assetDao().findById(asset.id)
            if (existing == null) database.assetDao().insert(asset)
            else database.assetDao().update(asset)
            appendAudit(
                entityType = "IndividualAsset",
                entityId = asset.id,
                action = if (existing == null) "CREATE" else "UPDATE",
                occurredAt = System.currentTimeMillis(),
                details = "inventoryCode=${asset.inventoryCode}"
            )
        }
    }

    data class IssueRequest(
        val employeeId: String,
        val productId: String,
        val assetId: String?,
        val quantityMilli: Long,
        val mustReturn: Boolean,
        val dueAt: Long?,
        val condition: String,
        val note: String?,
        val itemPhotoPath: String? = null,
        val facePhotoPath: String? = null,
        val signaturePath: String? = null,
        val facePhotoConsent: Boolean = false
    )

    suspend fun issue(request: IssueRequest): Result<String> = try {
        database.withTransaction {
            val now = System.currentTimeMillis()
            val transactionId = UUID.randomUUID().toString()
            val itemId = UUID.randomUUID().toString()
            val product = database.transactionDao().findProduct(request.productId)
                ?: return@withTransaction Result.failure(IllegalArgumentException("Mahsulot topilmadi"))

            if (request.mustReturn && request.dueAt == null) {
                return@withTransaction Result.failure(IllegalArgumentException("Qaytarish muddati kerak"))
            }
            if (!request.mustReturn && request.dueAt != null) {
                return@withTransaction Result.failure(IllegalArgumentException("Qaytarilmaydigan buyum uchun muddat belgilanmaydi"))
            }
            if (request.facePhotoConsent && request.facePhotoPath.isNullOrBlank()) {
                return@withTransaction Result.failure(IllegalArgumentException("Rozilik berilgan yuz surati saqlanmagan"))
            }
            if (!request.facePhotoConsent && request.facePhotoPath != null) {
                return@withTransaction Result.failure(IllegalArgumentException("Yuz suratiga rozilik qayd etilmagan"))
            }
            if (request.itemPhotoPath.isNullOrBlank() || request.signaturePath.isNullOrBlank() ||
                !request.facePhotoConsent || request.facePhotoPath.isNullOrBlank()
            ) {
                return@withTransaction Result.failure(IllegalArgumentException("Buyum surati, imzo va rozilik bilan yuz surati majburiy"))
            }

            val asset = request.assetId?.let { database.assetDao().findById(it) }
            if (request.assetId != null && (asset == null || asset.productId != request.productId || asset.status != "AVAILABLE")) {
                return@withTransaction Result.failure(IllegalArgumentException("Texnika omborda mavjud emas"))
            }

            if (request.assetId == null) {
                if (product.trackingType != "QUANTITY") {
                    return@withTransaction Result.failure(IllegalArgumentException("Texnika alohida aktiv sifatida tanlanishi kerak"))
                }
                if (request.quantityMilli <= 0 || product.stockQuantityMilli < request.quantityMilli) {
                    return@withTransaction Result.failure(IllegalArgumentException("Yetarli miqdor mavjud emas"))
                }
            }

            database.transactionDao().insertTransaction(
                TransactionEntity(
                    id = transactionId,
                    type = "ISSUE",
                    employeeId = request.employeeId,
                    occurredAt = now,
                    note = request.note,
                    itemPhotoPath = request.itemPhotoPath,
                    facePhotoPath = request.facePhotoPath,
                    signaturePath = request.signaturePath,
                    facePhotoConsent = request.facePhotoConsent,
                    createdAt = now
                )
            )
            database.transactionDao().insertItem(
                TransactionItemEntity(
                    id = itemId,
                    transactionId = transactionId,
                    productId = request.productId,
                    assetId = request.assetId,
                    quantityMilli = if (request.assetId == null) request.quantityMilli else 1000,
                    outstandingQuantityMilli = if (request.assetId == null) {
                        if (request.mustReturn) request.quantityMilli else 0
                    } else {
                        if (request.mustReturn) 1000 else 0
                    },
                    issueType = if (request.mustReturn) "RETURN_REQUIRED" else "NON_RETURNABLE",
                    dueAt = if (request.mustReturn) request.dueAt else null,
                    status = if (request.mustReturn) "OPEN" else "CLOSED",
                    conditionAtIssue = request.condition,
                    note = request.note
                )
            )

            if (request.assetId == null) {
                database.transactionDao().adjustStock(request.productId, -request.quantityMilli)
                database.transactionDao().insertMovement(
                    StockMovementEntity(
                        id = UUID.randomUUID().toString(),
                        productId = request.productId,
                        transactionId = transactionId,
                        quantityDeltaMilli = -request.quantityMilli,
                        occurredAt = now,
                        note = "Ishchiga berildi"
                    )
                )
            } else {
                if (database.transactionDao().assignAsset(request.assetId, request.condition) != 1) {
                    error("Texnika holati o‘zgardi, qayta tanlang")
                }
            }

            appendAudit(
                entityType = "Transaction",
                entityId = transactionId,
                action = if (request.mustReturn) "ISSUE_RETURN_REQUIRED" else "ISSUE_NON_RETURNABLE",
                occurredAt = now,
                details = "employeeId=${request.employeeId}; productId=${request.productId}; assetId=${request.assetId}; dueAt=${request.dueAt}; faceConsent=${request.facePhotoConsent}"
            )
            Result.success(transactionId)
        }
    } catch (error: Exception) {
        if (error is CancellationException) throw error
        Result.failure(error)
    }

    suspend fun returnQuantity(
        itemId: String,
        quantityMilli: Long,
        condition: String,
        note: String?
    ): Result<String> = try {
        database.withTransaction {
            val now = System.currentTimeMillis()
            val item = database.transactionDao().findItem(itemId)
                ?: return@withTransaction Result.failure(IllegalArgumentException("Operatsiya topilmadi"))
            if (item.status != "OPEN" || quantityMilli <= 0 ||
                quantityMilli > item.outstandingQuantityMilli
            ) {
                return@withTransaction Result.failure(IllegalArgumentException("Noto‘g‘ri qaytarish miqdori"))
            }
            if (item.assetId != null && quantityMilli != item.outstandingQuantityMilli) {
                return@withTransaction Result.failure(IllegalArgumentException("Donalab texnikani qisman qaytarib bo‘lmaydi"))
            }

            val remaining = item.outstandingQuantityMilli - quantityMilli
            val originalTransaction = database.transactionDao().findTransaction(item.transactionId)
                ?: return@withTransaction Result.failure(IllegalStateException("Berish operatsiyasi topilmadi"))
            database.transactionDao().updateItem(
                item.copy(
                    outstandingQuantityMilli = remaining,
                    status = if (remaining == 0L) "CLOSED" else "OPEN",
                    note = note ?: item.note
                )
            )

            val transactionId = UUID.randomUUID().toString()
            database.transactionDao().insertTransaction(
                TransactionEntity(
                    id = transactionId,
                    type = "RETURN",
                    employeeId = originalTransaction.employeeId,
                    occurredAt = now,
                    note = note,
                    createdAt = now
                )
            )

            if (item.assetId == null) {
                database.transactionDao().adjustStock(item.productId, quantityMilli)
                database.transactionDao().insertMovement(
                    StockMovementEntity(
                        id = UUID.randomUUID().toString(),
                        productId = item.productId,
                        transactionId = transactionId,
                        quantityDeltaMilli = quantityMilli,
                        occurredAt = now,
                        note = "Qisman/to‘liq qaytarildi"
                    )
                )
            } else {
                if (database.transactionDao().returnAsset(item.assetId, condition) != 1) {
                    error("Texnika ishchida emas")
                }
            }

            appendAudit(
                entityType = "Transaction",
                entityId = transactionId,
                action = "RETURN",
                occurredAt = now,
                details = "itemId=$itemId; quantityMilli=$quantityMilli; condition=$condition; employeeId=${originalTransaction.employeeId}"
            )
            Result.success(transactionId)
        }
    } catch (error: Exception) {
        if (error is CancellationException) throw error
        Result.failure(error)
    }

    suspend fun verifyAuditChain(): Boolean {
        val entries = database.auditDao().all()
        var previousHash: String? = null
        for (entry in entries) {
            if (entry.entryHash.isBlank()) continue
            if (entry.previousHash != previousHash) return false
            val expected = hashAudit(
                entry.id,
                entry.entityType,
                entry.entityId,
                entry.action,
                entry.occurredAt,
                entry.details,
                entry.previousHash
            )
            if (expected != entry.entryHash) return false
            previousHash = entry.entryHash
        }
        return true
    }

    private suspend fun appendAudit(
        entityType: String,
        entityId: String,
        action: String,
        occurredAt: Long,
        details: String?
    ) {
        val id = UUID.randomUUID().toString()
        val previousHash = database.auditDao().latest()?.entryHash?.takeIf { it.isNotBlank() }
        val entryHash = hashAudit(id, entityType, entityId, action, occurredAt, details, previousHash)
        database.auditDao().insert(
            AuditLogEntity(
                id = id,
                entityType = entityType,
                entityId = entityId,
                action = action,
                occurredAt = occurredAt,
                details = details,
                previousHash = previousHash,
                entryHash = entryHash
            )
        )
    }

    private fun hashAudit(
        id: String,
        entityType: String,
        entityId: String,
        action: String,
        occurredAt: Long,
        details: String?,
        previousHash: String?
    ): String {
        val payload = listOf(id, entityType, entityId, action, occurredAt.toString(), details.orEmpty(), previousHash.orEmpty())
            .joinToString("") { "${it.length}:$it;" }
        return MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
