package com.txttitle.sakuku.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

object SyncState {
    const val SYNCED = "SYNCED"
    const val PENDING_UPSERT = "PENDING_UPSERT"
    const val PENDING_DELETE = "PENDING_DELETE"
}

object TxSource {
    const val MANUAL = "MANUAL"
    const val OCR = "OCR"
    const val VOICE = "VOICE"
    const val WIDGET = "WIDGET"
    const val NOTIFICATION = "NOTIFICATION"
}

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["tanggalEpochMs"]),
        Index(value = ["notificationHash"], unique = true),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val userId: String? = null,
    val judul: String,
    val nominal: Long,
    val tipe: String, // PENGELUARAN | PEMASUKAN
    val kategori: String,
    val kantong: String,
    val tanggalEpochMs: Long,
    val catatan: String? = null,
    val isPrioritas: Boolean = false,
    val source: String = TxSource.MANUAL,
    val receiptLocalPath: String? = null,
    val receiptRemotePath: String? = null,
    val notificationHash: String? = null,
    val syncState: String = SyncState.PENDING_UPSERT,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["transactionId"])],
)
data class TransactionItemEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val nama: String,
    val qty: Double = 1.0,
    val harga: Long = 0L,
    val subtotal: Long = 0L,
)

data class TransactionWithItems(
    @Embedded val transaction: TransactionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "transactionId",
    )
    val items: List<TransactionItemEntity>,
)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE syncState != 'PENDING_DELETE' ORDER BY tanggalEpochMs DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    fun observeByIdWithItems(id: String): Flow<TransactionWithItems?>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getByIdWithItems(id: String): TransactionWithItems?

    @Query("SELECT * FROM transactions WHERE syncState != 'PENDING_DELETE' ORDER BY tanggalEpochMs DESC")
    suspend fun getAllVisible(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE syncState != 'SYNCED'")
    suspend fun getPendingSync(): List<TransactionEntity>

    @Query("SELECT * FROM transaction_items WHERE transactionId = :txId")
    suspend fun getItemsFor(txId: String): List<TransactionItemEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE notificationHash = :hash")
    suspend fun countByNotificationHash(hash: String): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE syncState != 'SYNCED'")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<TransactionItemEntity>)

    @Query("DELETE FROM transaction_items WHERE transactionId = :txId")
    suspend fun deleteItemsFor(txId: String)

    @Query("UPDATE transactions SET syncState = :state, updatedAtEpochMs = :now WHERE id = :id")
    suspend fun updateSyncState(id: String, state: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteHard(id: String)

    @Query("DELETE FROM transactions WHERE syncState = 'SYNCED' AND id NOT IN (:keepIds)")
    suspend fun deleteSyncedNotIn(keepIds: List<String>)

    @Query("DELETE FROM transactions WHERE syncState = 'SYNCED'")
    suspend fun deleteAllSynced()

    @Transaction
    suspend fun replaceTransactionWithItems(
        entity: TransactionEntity,
        items: List<TransactionItemEntity>,
    ) {
        upsert(entity)
        deleteItemsFor(entity.id)
        if (items.isNotEmpty()) {
            insertItems(items)
        }
    }
}

@Database(
    entities = [TransactionEntity::class, TransactionItemEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SakuKuDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: SakuKuDatabase? = null

        fun getInstance(context: Context): SakuKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SakuKuDatabase::class.java,
                    "sakuku_v2.db",
                ).fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
