package com.txttitle.sakuku.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.txttitle.sakuku.data.local.PreferencesManager
import com.txttitle.sakuku.data.local.SakuKuDatabase
import com.txttitle.sakuku.data.local.SyncState
import com.txttitle.sakuku.data.local.TransactionEntity
import com.txttitle.sakuku.data.local.TransactionItemEntity
import com.txttitle.sakuku.data.local.TransactionWithItems
import com.txttitle.sakuku.data.local.TxSource
import com.txttitle.sakuku.data.local.UserPrefs
import com.txttitle.sakuku.data.parser.ReceiptTextParser
import com.txttitle.sakuku.data.parser.VoiceTextParser
import com.txttitle.sakuku.data.remote.ParseReceiptRequest
import com.txttitle.sakuku.data.remote.ParseReceiptResponse
import com.txttitle.sakuku.data.remote.ParseVoiceRequest
import com.txttitle.sakuku.data.remote.ParseVoiceResponse
import com.txttitle.sakuku.data.remote.ParsedReceiptDto
import com.txttitle.sakuku.data.remote.ParsedVoiceTxDto
import com.txttitle.sakuku.data.remote.RemoteProfileDto
import com.txttitle.sakuku.data.remote.RemoteTransactionDto
import com.txttitle.sakuku.data.remote.RemoteTransactionItemDto
import com.txttitle.sakuku.data.remote.SupabaseProvider
import com.txttitle.sakuku.sync.SyncWorker
import com.txttitle.sakuku.widget.WidgetUpdater
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Headers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.util.UUID
import kotlin.time.Duration.Companion.hours

data class ReceiptParseOutcome(
    val mode: String,
    val warning: String?,
    val receipt: ParsedReceiptDto,
    val savedLocalPath: String?,
)

data class VoiceParseOutcome(
    val mode: String,
    val warning: String?,
    val transactions: List<ParsedVoiceTxDto>,
)

class SakuKuRepository(
    private val context: Context,
    private val db: SakuKuDatabase,
    val prefs: PreferencesManager,
) {
    private val dao = db.transactionDao()
    private val supabase = SupabaseProvider.client
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    val transactionsFlow: Flow<List<TransactionEntity>> = dao.observeAll()
    val pendingSyncCountFlow: Flow<Int> = dao.observePendingCount()
    val prefsFlow: Flow<UserPrefs> = prefs.prefsFlow
    val sessionStatusFlow = supabase.auth.sessionStatus

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id
    fun currentUserEmail(): String? = supabase.auth.currentUserOrNull()?.email

    fun observeTransaction(id: String): Flow<TransactionWithItems?> = dao.observeByIdWithItems(id)

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        prefs.setGuestMode(false)
        syncAll()
    }

    suspend fun signUp(displayName: String, email: String, password: String): Result<String> = runCatching {
        supabase.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject { put("display_name", displayName.trim()) }
        }
        prefs.updateDisplayName(displayName.trim())
        prefs.setGuestMode(false)
        if (currentUserId() != null) {
            syncAll()
            "Akun berhasil dibuat."
        } else {
            "Akun dibuat. Cek email Anda untuk verifikasi sebelum masuk."
        }
    }

    suspend fun continueAsGuest() {
        prefs.setGuestMode(true)
    }

    suspend fun signOut() {
        runCatching { supabase.auth.signOut() }
        prefs.setGuestMode(false)
        WidgetUpdater.refresh(context)
    }

    suspend fun saveDisplayName(name: String) {
        val clean = name.trim()
        prefs.updateDisplayName(clean)
        pushProfileIfLoggedIn()
        WidgetUpdater.refresh(context)
    }

    suspend fun saveBudgetPreferences(defaultKantong: String, batasPengeluaran: Long) {
        prefs.updatePreferences(defaultKantong, batasPengeluaran)
        pushProfileIfLoggedIn()
        WidgetUpdater.refresh(context)
    }

    suspend fun setDarkMode(enabled: Boolean) {
        prefs.setDarkMode(enabled)
        pushProfileIfLoggedIn()
    }

    suspend fun setHideBalance(hidden: Boolean) {
        prefs.setHideBalance(hidden)
        pushProfileIfLoggedIn()
    }

    suspend fun setNotifReaderEnabled(enabled: Boolean) {
        prefs.setNotifReader(enabled)
        pushProfileIfLoggedIn()
    }

    suspend fun saveTransaction(
        id: String = UUID.randomUUID().toString(),
        judul: String,
        nominal: Long,
        tipe: String,
        kategori: String,
        kantong: String,
        tanggalEpochMs: Long = System.currentTimeMillis(),
        catatan: String? = null,
        isPrioritas: Boolean = false,
        source: String = TxSource.MANUAL,
        receiptLocalPath: String? = null,
        receiptRemotePath: String? = null,
        notificationHash: String? = null,
        items: List<ParsedReceiptItemDtoToSave> = emptyList(),
    ): String {
        val uid = currentUserId()
        val entity = TransactionEntity(
            id = id,
            userId = uid,
            judul = judul.trim().take(120),
            nominal = nominal.coerceAtLeast(1L),
            tipe = if (tipe == "PEMASUKAN") "PEMASUKAN" else "PENGELUARAN",
            kategori = kategori,
            kantong = kantong,
            tanggalEpochMs = tanggalEpochMs,
            catatan = catatan?.trim()?.takeIf { it.isNotEmpty() },
            isPrioritas = if (tipe == "PEMASUKAN") false else isPrioritas,
            source = source,
            receiptLocalPath = receiptLocalPath,
            receiptRemotePath = receiptRemotePath,
            notificationHash = notificationHash,
            syncState = SyncState.PENDING_UPSERT,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        val itemEntities = items.map {
            TransactionItemEntity(
                id = UUID.randomUUID().toString(),
                transactionId = id,
                nama = it.nama.trim().take(80),
                qty = it.qty.coerceAtLeast(0.01),
                harga = it.harga.coerceAtLeast(0L),
                subtotal = it.subtotal.coerceAtLeast(0L),
            )
        }
        dao.replaceTransactionWithItems(entity, itemEntities)
        WidgetUpdater.refresh(context)
        SyncWorker.enqueue(context)
        return id
    }

    data class ParsedReceiptItemDtoToSave(
        val nama: String,
        val qty: Double,
        val harga: Long,
        val subtotal: Long,
    )

    suspend fun deleteTransaction(id: String) {
        val uid = currentUserId()
        if (uid == null) {
            dao.deleteHard(id)
        } else {
            dao.updateSyncState(id, SyncState.PENDING_DELETE)
            SyncWorker.enqueue(context)
        }
        WidgetUpdater.refresh(context)
    }

    suspend fun existsNotificationHash(hash: String): Boolean = dao.countByNotificationHash(hash) > 0

    suspend fun getReceiptSignedUrl(remotePath: String): String? = runCatching {
        supabase.storage.from("receipts").createSignedUrl(remotePath, expiresIn = 1.hours)
    }.getOrNull()

    suspend fun syncAll(): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = currentUserId() ?: return@withContext Result.success(Unit)
        runCatching {
            // 1. Push pending local transactions & deletions
            val pending = dao.getPendingSync()
            for (tx in pending) {
                if (tx.syncState == SyncState.PENDING_DELETE) {
                    supabase.from("transactions").delete {
                        filter {
                            eq("id", tx.id)
                            eq("user_id", uid)
                        }
                    }
                    tx.receiptRemotePath?.let { path ->
                        runCatching { supabase.storage.from("receipts").delete(path) }
                    }
                    dao.deleteHard(tx.id)
                } else {
                    var remoteReceipt = tx.receiptRemotePath
                    if (remoteReceipt == null && tx.receiptLocalPath != null) {
                        val file = File(tx.receiptLocalPath)
                        if (file.exists()) {
                            val storagePath = "$uid/${tx.id}.jpg"
                            runCatching {
                                supabase.storage.from("receipts").upload(
                                    path = storagePath,
                                    data = file.readBytes(),
                                ) { upsert = true }
                                remoteReceipt = storagePath
                            }
                        }
                    }

                    val dto = RemoteTransactionDto(
                        id = tx.id,
                        userId = uid,
                        judul = tx.judul,
                        nominal = tx.nominal,
                        tipe = tx.tipe,
                        kategori = tx.kategori,
                        kantong = tx.kantong,
                        tanggal = Instant.ofEpochMilli(tx.tanggalEpochMs).toString(),
                        catatan = tx.catatan,
                        isPrioritas = tx.isPrioritas,
                        source = tx.source,
                        receiptPath = remoteReceipt,
                        notificationHash = tx.notificationHash,
                    )
                    supabase.from("transactions").upsert(dto)

                    val localItems = dao.getItemsFor(tx.id)
                    if (localItems.isNotEmpty()) {
                        supabase.from("transaction_items").delete {
                            filter { eq("transaction_id", tx.id) }
                        }
                        val remoteItems = localItems.map { item ->
                            RemoteTransactionItemDto(
                                id = item.id,
                                transactionId = tx.id,
                                userId = uid,
                                nama = item.nama,
                                qty = item.qty,
                                harga = item.harga,
                                subtotal = item.subtotal,
                            )
                        }
                        supabase.from("transaction_items").upsert(remoteItems)
                    }

                    dao.upsert(
                        tx.copy(
                            userId = uid,
                            receiptRemotePath = remoteReceipt,
                            syncState = SyncState.SYNCED,
                            updatedAtEpochMs = System.currentTimeMillis(),
                        ),
                    )
                }
            }

            // 2. Pull remote profile
            val remoteProfiles = runCatching {
                supabase.from("profiles").select {
                    filter { eq("id", uid) }
                }.decodeList<RemoteProfileDto>()
            }.getOrDefault(emptyList())
            val rp = remoteProfiles.firstOrNull()
            if (rp != null) {
                prefs.applyRemoteProfile(
                    displayName = rp.displayName,
                    defaultKantong = rp.defaultKantong,
                    batasPengeluaran = rp.batasPengeluaran,
                    darkMode = rp.darkMode,
                    hideBalance = rp.hideBalance,
                    notifReaderEnabled = rp.notifReaderEnabled,
                )
            } else {
                pushProfileIfLoggedIn()
            }

            // 3. Pull remote transactions & items
            val remoteTxs = supabase.from("transactions").select {
                filter { eq("user_id", uid) }
            }.decodeList<RemoteTransactionDto>()

            val keepIds = remoteTxs.map { it.id }
            val existingLocal = dao.getAllVisible().associateBy { it.id }

            val entities = remoteTxs.map { r ->
                val epoch = runCatching { Instant.parse(r.tanggal).toEpochMilli() }
                    .getOrDefault(System.currentTimeMillis())
                val oldLocal = existingLocal[r.id]
                TransactionEntity(
                    id = r.id,
                    userId = r.userId,
                    judul = r.judul,
                    nominal = r.nominal,
                    tipe = r.tipe,
                    kategori = r.kategori,
                    kantong = r.kantong,
                    tanggalEpochMs = epoch,
                    catatan = r.catatan,
                    isPrioritas = r.isPrioritas,
                    source = r.source,
                    receiptLocalPath = oldLocal?.receiptLocalPath,
                    receiptRemotePath = r.receiptPath,
                    notificationHash = r.notificationHash,
                    syncState = SyncState.SYNCED,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            }

            if (keepIds.isEmpty()) {
                dao.deleteAllSynced()
            } else {
                dao.upsertAll(entities)
                dao.deleteSyncedNotIn(keepIds)
            }

            val remoteItems = runCatching {
                supabase.from("transaction_items").select {
                    filter { eq("user_id", uid) }
                }.decodeList<RemoteTransactionItemDto>()
            }.getOrDefault(emptyList())

            remoteItems.groupBy { it.transactionId }.forEach { (txId, items) ->
                if (existingLocal.containsKey(txId) || txId in keepIds) {
                    dao.deleteItemsFor(txId)
                    dao.insertItems(
                        items.map {
                            TransactionItemEntity(
                                id = it.id,
                                transactionId = it.transactionId,
                                nama = it.nama,
                                qty = it.qty,
                                harga = it.harga,
                                subtotal = it.subtotal,
                            )
                        },
                    )
                }
            }

            prefs.setLastSyncMs(System.currentTimeMillis())
            WidgetUpdater.refresh(context)
        }
    }

    private suspend fun pushProfileIfLoggedIn() {
        val uid = currentUserId() ?: return
        val p = prefs.getCurrent()
        runCatching {
            supabase.from("profiles").upsert(
                RemoteProfileDto(
                    id = uid,
                    displayName = p.displayName,
                    defaultKantong = p.defaultKantong,
                    batasPengeluaran = p.batasPengeluaran,
                    darkMode = p.darkMode,
                    hideBalance = p.hideBalance,
                    notifReaderEnabled = p.notifReaderEnabled,
                ),
            )
        }
    }

    suspend fun compressAndCacheReceipt(sourceUri: Uri): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val outFile = File(dir, "rcpt_${System.currentTimeMillis()}.jpg")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(sourceUri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val maxDim = 1280
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(sourceUri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: error("Gagal membaca gambar struk.")

        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 78, baos)
        FileOutputStream(outFile).use { it.write(baos.toByteArray()) }
        bitmap.recycle()
        outFile
    }

    suspend fun parseReceiptSmart(
        imageFile: File?,
        ocrText: String,
    ): ReceiptParseOutcome = withContext(Dispatchers.IO) {
        val defaultKantong = prefs.getCurrent().defaultKantong
        val localFallback = ReceiptTextParser.parse(ocrText, defaultKantong)

        if (currentUserId() == null) {
            return@withContext ReceiptParseOutcome(
                mode = "local",
                warning = null,
                receipt = localFallback,
                savedLocalPath = imageFile?.absolutePath,
            )
        }

        val remoteResult = runCatching {
            val base64 = imageFile?.takeIf { it.exists() && it.length() <= 3_500_000L }?.let {
                Base64.encodeToString(it.readBytes(), Base64.NO_WRAP)
            } ?: ""
            val req = ParseReceiptRequest(
                imageBase64 = base64,
                mimeType = "image/jpeg",
                ocrText = ocrText,
                defaultKantong = defaultKantong,
            )
            val response = supabase.functions.invoke(
                function = "parse-receipt",
                body = json.encodeToString(ParseReceiptRequest.serializer(), req),
                headers = Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                },
            )
            json.decodeFromString(ParseReceiptResponse.serializer(), response.bodyAsText())
        }.getOrNull()

        val parsed = remoteResult?.receipt
        if (parsed != null && (parsed.nominal > 0L || localFallback.nominal == 0L)) {
            ReceiptParseOutcome(
                mode = remoteResult.mode,
                warning = remoteResult.warning,
                receipt = parsed,
                savedLocalPath = imageFile?.absolutePath,
            )
        } else {
            ReceiptParseOutcome(
                mode = "fallback",
                warning = null,
                receipt = localFallback,
                savedLocalPath = imageFile?.absolutePath,
            )
        }
    }

    suspend fun parseVoiceSmart(transcript: String): VoiceParseOutcome = withContext(Dispatchers.IO) {
        val defaultKantong = prefs.getCurrent().defaultKantong
        val localFallback = VoiceTextParser.parse(transcript, defaultKantong)

        if (currentUserId() == null) {
            return@withContext VoiceParseOutcome(
                mode = "local",
                warning = null,
                transactions = localFallback,
            )
        }

        val remoteResult = runCatching {
            val req = ParseVoiceRequest(transcript = transcript, defaultKantong = defaultKantong)
            val response = supabase.functions.invoke(
                function = "parse-voice",
                body = json.encodeToString(ParseVoiceRequest.serializer(), req),
                headers = Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                },
            )
            json.decodeFromString(ParseVoiceResponse.serializer(), response.bodyAsText())
        }.getOrNull()

        val txs = remoteResult?.transactions
        if (!txs.isNullOrEmpty()) {
            VoiceParseOutcome(
                mode = remoteResult.mode,
                warning = remoteResult.warning,
                transactions = txs,
            )
        } else {
            VoiceParseOutcome(
                mode = "fallback",
                warning = null,
                transactions = localFallback,
            )
        }
    }

    companion object {
        fun friendlyErrorMessage(
            error: Throwable,
            fallback: String = "Terjadi kendala. Silakan coba beberapa saat lagi.",
        ): String {
            val raw = error.message.orEmpty().lowercase()
            return when {
                raw.contains("over_email_send_rate_limit") || raw.contains("rate limit") || raw.contains("too many requests") ->
                    "Terlalu banyak percobaan. Coba lagi beberapa menit lagi."
                raw.contains("invalid login credentials") || raw.contains("invalid_credentials") ->
                    "Email atau password salah. Periksa kembali lalu coba lagi."
                raw.contains("email not confirmed") || raw.contains("email_not_confirmed") ->
                    "Email belum diverifikasi. Cek kotak masuk atau folder spam Anda."
                raw.contains("already registered") || raw.contains("user_already_exists") || raw.contains("email_exists") ->
                    "Email ini sudah terdaftar. Silakan masuk dengan akun Anda."
                raw.contains("weak_password") || (raw.contains("password") && (raw.contains("least 6") || raw.contains("short"))) ->
                    "Password minimal 6 karakter."
                raw.contains("invalid email") || raw.contains("unable to validate email") ->
                    "Format email belum valid. Periksa kembali."
                raw.contains("unknownhost") || raw.contains("failed to connect") || raw.contains("timeout") || raw.contains("network") || raw.contains("unable to resolve") ->
                    "Koneksi internet bermasalah. Periksa jaringan lalu coba lagi."
                else -> fallback
            }
        }
    }
}
