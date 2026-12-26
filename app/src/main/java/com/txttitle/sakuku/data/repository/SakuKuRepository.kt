package com.txttitle.sakuku.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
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
import com.txttitle.sakuku.data.remote.AuthUsernameRequest
import com.txttitle.sakuku.data.remote.AuthUsernameResponse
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
import com.txttitle.sakuku.data.security.SecurityUtils
import com.txttitle.sakuku.sync.SyncWorker
import com.txttitle.sakuku.widget.WidgetUpdater
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.hours

data class ReceiptParseOutcome(
    val mode: String,
    val warning: String?,
    val receipt: ParsedReceiptDto,
    val savedLocalPath: String?,
    val isLikelyReceipt: Boolean = true,
)

data class VoiceParseOutcome(
    val mode: String,
    val warning: String?,
    val transactions: List<ParsedVoiceTxDto>,
)

data class SignUpOutcome(
    val message: String,
    val recoveryCode: String? = null,
)

class SakuKuRepository(
    private val context: Context,
    private val db: SakuKuDatabase,
    val prefs: PreferencesManager,
) {
    private val dao = db.transactionDao()
    private val supabase = SupabaseProvider.client
    private val syncMutex = Mutex()
    private val avatarSignedUrlCache = ConcurrentHashMap<String, Pair<String, Long>>()
    @Volatile
    private var lastLocalThemeWriteMs: Long = 0L
    @Volatile
    private var lastLocalPrivacyWriteMs: Long = 0L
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

    private fun usernameToSyntheticEmail(username: String): String {
        val clean = username.trim().lowercase().replace(Regex("[^a-z0-9._]"), "")
        return "$clean@users.sakuku.app"
    }

    fun observeTransaction(id: String): Flow<TransactionWithItems?> = dao.observeByIdWithItems(id)

    private fun parseServerEpochMs(iso: String): Long {
        return runCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }
            .recoverCatching { Instant.parse(iso).toEpochMilli() }
            .getOrDefault(System.currentTimeMillis())
    }

    private suspend fun wipeLocalUserData() {
        avatarSignedUrlCache.clear()
        dao.clearAll()
        runCatching {
            File(context.filesDir, "avatars").listFiles()?.forEach { it.delete() }
        }
        runCatching {
            File(context.filesDir, "receipts").listFiles()?.forEach { it.delete() }
        }
        prefs.clearAccountSession()
    }

    private suspend fun prepareSessionForUser(newUid: String?, cleanUsername: String) {
        val prevUid = prefs.getCurrent().lastUserId
        if (prevUid != null && newUid != null && prevUid != newUid) {
            wipeLocalUserData()
        } else {
            avatarSignedUrlCache.clear()
            prefs.updateAvatar(localPath = null, remotePath = null)
            deleteLegacyAvatarFile()
        }
        prefs.setLastUserId(newUid)
        prefs.updateUsername(cleanUsername)
        prefs.setGuestMode(false)
    }

    suspend fun signInWithUsername(username: String, password: String): Result<Unit> = runCatching {
        val clean = username.trim().lowercase()
        require(USERNAME_REGEX.matches(clean)) {
            "Username hanya boleh huruf, angka, titik, atau garis bawah (3 sampai 24 karakter)."
        }
        val email = usernameToSyntheticEmail(clean)
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        prepareSessionForUser(currentUserId(), clean)
        syncAll()
    }

    suspend fun signUpWithUsername(displayName: String, username: String, password: String): Result<SignUpOutcome> = runCatching {
        val clean = username.trim().lowercase()
        val cleanName = displayName.trim().ifBlank { clean }.take(40)
        require(USERNAME_REGEX.matches(clean)) {
            "Username hanya boleh huruf, angka, titik, atau garis bawah (3 sampai 24 karakter)."
        }
        require(password.length in 6..72) {
            "Password harus 6 sampai 72 karakter."
        }

        val recoveryCode = SecurityUtils.generateRecoveryCode()
        val recoveryHash = SecurityUtils.sha256Hex(SecurityUtils.normalizeRecoveryCode(recoveryCode))

        // Pass a JsonObject directly so supabase-kt sends a JSON object instead of double-encoding a String.
        val payload = buildJsonObject {
            put("action", "signup")
            put("username", clean)
            put("password", password)
            put("display_name", cleanName)
            put("recovery_code_hash", recoveryHash)
        }
        val edgeRes = try {
            val response = supabase.functions.invoke(
                function = "auth-username",
                body = payload,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                },
            )
            json.decodeFromString(AuthUsernameResponse.serializer(), response.bodyAsText())
        } catch (err: RestException) {
            val parsedError = runCatching {
                json.decodeFromString(AuthUsernameResponse.serializer(), err.error).error
            }.getOrNull() ?: runCatching {
                val rawBody = err.response.bodyAsText()
                json.decodeFromString(AuthUsernameResponse.serializer(), rawBody).error
            }.getOrNull()
            if (!parsedError.isNullOrBlank()) {
                error(parsedError)
            }
            if (err.statusCode == 404) {
                null
            } else {
                throw err
            }
        } catch (err: HttpRequestException) {
            throw err
        }

        if (edgeRes != null) {
            if (!edgeRes.ok) {
                error(edgeRes.error ?: "Gagal membuat akun. Coba username lain.")
            }
            supabase.auth.signInWith(Email) {
                this.email = usernameToSyntheticEmail(clean)
                this.password = password
            }
            prepareSessionForUser(currentUserId(), clean)
            prefs.updateDisplayName(cleanName)
            syncAll()
            SignUpOutcome(
                message = "Akun berhasil dibuat.",
                recoveryCode = if (edgeRes.recoveryStored) recoveryCode else null,
            )
        } else {
            // Fallback only if auth-username Edge Function is not deployed (HTTP 404).
            val syntheticEmail = usernameToSyntheticEmail(clean)
            supabase.auth.signUpWith(Email) {
                this.email = syntheticEmail
                this.password = password
                data = buildJsonObject {
                    put("display_name", cleanName)
                    put("username", clean)
                }
            }
            prepareSessionForUser(currentUserId(), clean)
            prefs.updateDisplayName(cleanName)
            if (currentUserId() != null) {
                syncAll()
                SignUpOutcome(message = "Akun berhasil dibuat.")
            } else {
                SignUpOutcome(message = "Akun terdaftar. Silakan masuk setelah admin menonaktifkan verifikasi email.")
            }
        }
    }

    suspend fun changePasswordWithOld(
        username: String,
        oldPassword: String,
        newPassword: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = username.trim().lowercase()
            require(USERNAME_REGEX.matches(clean)) {
                "Username hanya boleh huruf, angka, titik, atau garis bawah (3 sampai 24 karakter)."
            }
            require(oldPassword.isNotEmpty()) { "Password lama wajib diisi." }
            require(newPassword.length in 6..72) { "Password baru harus 6 sampai 72 karakter." }
            require(oldPassword != newPassword) { "Password baru harus berbeda dari password lama." }

            val email = usernameToSyntheticEmail(clean)
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = oldPassword
            }
            supabase.auth.updateUser {
                this.password = newPassword
            }
            runCatching { supabase.auth.signOut() }
            "Password berhasil diubah. Silakan masuk dengan password baru."
        }
    }

    suspend fun changePasswordLoggedIn(
        currentPassword: String,
        newPassword: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val email = currentUserEmail() ?: error("Sesi akun tidak ditemukan.")
            require(currentPassword.isNotEmpty()) { "Password saat ini wajib diisi." }
            require(newPassword.length in 6..72) { "Password baru harus 6 sampai 72 karakter." }
            require(currentPassword != newPassword) { "Password baru harus berbeda dari password saat ini." }

            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = currentPassword
            }
            supabase.auth.updateUser {
                this.password = newPassword
            }
            "Password berhasil diperbarui."
        }
    }

    suspend fun resetPasswordWithRecoveryCode(
        username: String,
        recoveryCode: String,
        newPassword: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = username.trim().lowercase()
            val normalizedCode = SecurityUtils.normalizeRecoveryCode(recoveryCode)
            require(USERNAME_REGEX.matches(clean)) {
                "Username hanya boleh huruf, angka, titik, atau garis bawah (3 sampai 24 karakter)."
            }
            require(SecurityUtils.isValidRecoveryCodeFormat(normalizedCode)) {
                "Format kode pemulihan tidak valid (contoh: SKK-XXXX-XXXX-XXXX)."
            }
            require(newPassword.length in 6..72) { "Password baru harus 6 sampai 72 karakter." }

            val payload = buildJsonObject {
                put("action", "reset_password")
                put("username", clean)
                put("recovery_code", normalizedCode)
                put("new_password", newPassword)
            }
            val edgeRes = try {
                val response = supabase.functions.invoke(
                    function = "auth-username",
                    body = payload,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    },
                )
                json.decodeFromString(AuthUsernameResponse.serializer(), response.bodyAsText())
            } catch (err: RestException) {
                val parsedError = runCatching {
                    json.decodeFromString(AuthUsernameResponse.serializer(), err.error).error
                }.getOrNull() ?: runCatching {
                    val rawBody = err.response.bodyAsText()
                    json.decodeFromString(AuthUsernameResponse.serializer(), rawBody).error
                }.getOrNull()
                if (!parsedError.isNullOrBlank()) {
                    error(parsedError)
                }
                error("Fitur reset password belum aktif di server.")
            }
            if (!edgeRes.ok) {
                error(edgeRes.error ?: "Username atau kode pemulihan tidak valid.")
            }
            edgeRes.message ?: "Password berhasil diatur ulang. Silakan masuk dengan password baru."
        }
    }

    suspend fun hasRecoveryCode(): Boolean = withContext(Dispatchers.IO) {
        if (currentUserId() == null) return@withContext false
        runCatching {
            supabase.postgrest.rpc("has_my_recovery_code").decodeAs<Boolean>()
        }.getOrDefault(false)
    }

    suspend fun generateAndSaveRecoveryCode(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (currentUserId() == null) error("Masuk ke akun terlebih dahulu.")
            val code = SecurityUtils.generateRecoveryCode()
            val hash = SecurityUtils.sha256Hex(SecurityUtils.normalizeRecoveryCode(code))
            try {
                supabase.postgrest.rpc(
                    function = "set_my_recovery_code",
                    parameters = buildJsonObject { put("p_hash", hash) },
                )
            } catch (err: RestException) {
                val msg = err.message.orEmpty().lowercase()
                if (err.statusCode == 404 || msg.contains("could not find")) {
                    error("Pembaruan server belum diterapkan. Fitur kode pemulihan belum aktif.")
                }
                throw err
            }
            code
        }
    }

    private fun deleteLegacyAvatarFile() {
        runCatching {
            val legacy = File(File(context.filesDir, "avatars"), "avatar_user.jpg")
            if (legacy.exists()) legacy.delete()
        }
    }

    suspend fun saveAvatarFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val uid = currentUserId()
            val currentPrefs = prefs.getCurrent()
            val fileKey = uid ?: "guest"
            val outFile = File(dir, "avatar_$fileKey.jpg")
            val tmpFile = File(dir, "avatar_${fileKey}.tmp")
            deleteLegacyAvatarFile()

            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxDim = 512
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: error("Gagal membaca gambar profil.")
            val bitmap = applyExifOrientation(decoded, orientation)

            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
            val bytes = baos.toByteArray()
            FileOutputStream(tmpFile).use { it.write(bytes) }
            if (tmpFile.exists()) {
                if (outFile.exists()) outFile.delete()
                tmpFile.renameTo(outFile)
            }
            if (bitmap !== decoded) decoded.recycle()
            bitmap.recycle()

            var remotePath: String? = currentPrefs.avatarRemotePath
            if (uid != null) {
                val path = "$uid/avatar.jpg"
                val uploaded = runCatching {
                    supabase.storage.from("avatars").upload(path = path, data = bytes) { upsert = true }
                    path
                }.getOrNull()
                if (uploaded != null) {
                    remotePath = uploaded
                    pushProfileIfLoggedIn(overrideAvatarPath = uploaded)
                }
            }
            avatarSignedUrlCache.clear()
            prefs.updateAvatar(localPath = outFile.absolutePath, remotePath = remotePath)
            outFile.absolutePath
        }
    }

    suspend fun resetAvatar() = withContext(Dispatchers.IO) {
        val current = prefs.getCurrent()
        current.avatarLocalPath?.let { path ->
            runCatching { File(path).takeIf { it.exists() }?.delete() }
        }
        val uid = currentUserId()
        if (uid != null && current.avatarRemotePath != null) {
            runCatching { supabase.storage.from("avatars").delete(current.avatarRemotePath) }
        }
        avatarSignedUrlCache.clear()
        prefs.updateAvatar(localPath = null, remotePath = null)
        pushProfileIfLoggedIn(overrideAvatarPath = "")
    }

    suspend fun getAvatarSignedUrl(remotePath: String): String? {
        val now = System.currentTimeMillis()
        avatarSignedUrlCache[remotePath]?.let { (url, expiresAt) ->
            if (now < expiresAt) return url
        }
        val signed = runCatching {
            supabase.storage.from("avatars").createSignedUrl(remotePath, expiresIn = 1.hours)
        }.getOrNull() ?: return null
        avatarSignedUrlCache[remotePath] = signed to (now + AVATAR_CACHE_TTL_MS)
        return signed
    }

    suspend fun continueAsGuest() {
        prefs.setGuestMode(true)
    }

    suspend fun signOut() {
        runCatching { supabase.auth.signOut() }
        withContext(Dispatchers.IO) {
            wipeLocalUserData()
        }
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
        lastLocalThemeWriteMs = System.currentTimeMillis()
        prefs.setDarkMode(enabled)
        withContext(Dispatchers.IO) {
            val uid = currentUserId() ?: return@withContext
            val ok = runCatching {
                supabase.from("profiles").update({
                    set("dark_mode", enabled)
                }) {
                    filter { eq("id", uid) }
                }
            }.onFailure {
                Log.w("SakuKuProfile", "Failed to update dark_mode on server", it)
            }.isSuccess
            if (!ok) pushProfileIfLoggedIn()
        }
    }

    suspend fun setHideBalance(hidden: Boolean) {
        lastLocalPrivacyWriteMs = System.currentTimeMillis()
        prefs.setHideBalance(hidden)
        withContext(Dispatchers.IO) {
            val uid = currentUserId() ?: return@withContext
            val ok = runCatching {
                supabase.from("profiles").update({
                    set("hide_balance", hidden)
                }) {
                    filter { eq("id", uid) }
                }
            }.onFailure {
                Log.w("SakuKuProfile", "Failed to update hide_balance on server", it)
            }.isSuccess
            if (!ok) pushProfileIfLoggedIn()
        }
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
        preserveItems: Boolean = false,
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
        dao.replaceTransactionWithItems(entity, itemEntities, replaceItems = !preserveItems)
        WidgetUpdater.refresh(context)
        SyncWorker.enqueue(context)
        return id
    }

    suspend fun trySaveNotificationTransaction(
        judul: String,
        nominal: Long,
        tipe: String,
        kategori: String,
        kantong: String,
        tanggalEpochMs: Long,
        catatan: String?,
        isPrioritas: Boolean,
        notificationHash: String,
    ): String? {
        val id = UUID.randomUUID().toString()
        val entity = TransactionEntity(
            id = id,
            userId = currentUserId(),
            judul = judul.trim().take(120),
            nominal = nominal.coerceAtLeast(1L),
            tipe = if (tipe == "PEMASUKAN") "PEMASUKAN" else "PENGELUARAN",
            kategori = kategori,
            kantong = kantong,
            tanggalEpochMs = tanggalEpochMs,
            catatan = catatan?.trim()?.takeIf { it.isNotEmpty() },
            isPrioritas = if (tipe == "PEMASUKAN") false else isPrioritas,
            source = TxSource.NOTIFICATION,
            notificationHash = notificationHash,
            syncState = SyncState.PENDING_UPSERT,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        val rowId = dao.insertIgnore(entity)
        if (rowId == -1L) return null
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
            val local = dao.getByIdWithItems(id)?.transaction
            dao.deleteHard(id)
            local?.receiptLocalPath?.let { path ->
                runCatching { File(path).takeIf { it.exists() }?.delete() }
            }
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
        syncMutex.withLock {
            runCatching {
                // Ensure rows tagged with another account can never leak into this account's sync.
                dao.deleteOtherUsers(uid)

                // 1. Push pending local transactions & deletions
                val pending = dao.getPendingSync()
                for (tx in pending) {
                    if (tx.userId != null && tx.userId != uid) continue
                    if (tx.syncState == SyncState.PENDING_DELETE) {
                        supabase.from("transactions").delete {
                            filter {
                                eq("id", tx.id)
                                eq("user_id", uid)
                            }
                        }
                        tx.receiptRemotePath?.let { path ->
                            runCatching { supabase.storage.from("receipts").delete(path) }
                                .onFailure { Log.w("SakuKuSync", "Receipt delete failed path=$path", it) }
                        }
                        tx.receiptLocalPath?.let { path ->
                            runCatching { File(path).takeIf { it.exists() }?.delete() }
                        }
                        dao.deleteHard(tx.id)
                    } else {
                        var remoteReceipt = tx.receiptRemotePath
                        var receiptUploadOk = true
                        if (remoteReceipt == null && tx.receiptLocalPath != null) {
                            val file = File(tx.receiptLocalPath)
                            if (file.exists()) {
                                val storagePath = "$uid/${tx.id}.jpg"
                                val uploaded = runCatching {
                                    supabase.storage.from("receipts").upload(
                                        path = storagePath,
                                        data = file.readBytes(),
                                    ) { upsert = true }
                                    storagePath
                                }.onFailure {
                                    Log.w("SakuKuSync", "Receipt upload failed tx=${tx.id}", it)
                                }.getOrNull()
                                if (uploaded != null) {
                                    remoteReceipt = uploaded
                                    dao.setReceiptRemotePathIfMissing(tx.id, uploaded)
                                } else {
                                    receiptUploadOk = false
                                }
                            }
                        }

                        // Explicit JsonObject ensures default/null values (catatan=null, is_prioritas=false, etc.)
                        // always overwrite stale values on Supabase regardless of encodeDefaults config.
                        val txPayload = buildJsonObject {
                            put("id", tx.id)
                            put("user_id", uid)
                            put("judul", tx.judul)
                            put("nominal", tx.nominal)
                            put("tipe", tx.tipe)
                            put("kategori", tx.kategori)
                            put("kantong", tx.kantong)
                            put("tanggal", Instant.ofEpochMilli(tx.tanggalEpochMs).toString())
                            if (tx.catatan != null) put("catatan", tx.catatan) else put("catatan", JsonNull)
                            put("is_prioritas", tx.isPrioritas)
                            put("source", tx.source)
                            if (remoteReceipt != null) put("receipt_path", remoteReceipt) else put("receipt_path", JsonNull)
                            if (tx.notificationHash != null) put("notification_hash", tx.notificationHash) else put("notification_hash", JsonNull)
                        }
                        supabase.from("transactions").upsert(txPayload)

                        val localItems = dao.getItemsFor(tx.id)
                        var itemsSyncOk = true
                        if (localItems.isNotEmpty()) {
                            val cleared = runCatching {
                                supabase.from("transaction_items").delete {
                                    filter {
                                        eq("transaction_id", tx.id)
                                        eq("user_id", uid)
                                    }
                                }
                            }.onFailure {
                                Log.w("SakuKuSync", "Clear old remote items failed tx=${tx.id}", it)
                            }.isSuccess
                            val remoteItemsPayload = buildJsonArray {
                                localItems.forEach { item ->
                                    add(
                                        buildJsonObject {
                                            put("id", item.id)
                                            put("transaction_id", tx.id)
                                            put("user_id", uid)
                                            put("nama", item.nama.take(80))
                                            put("qty", if (item.qty.isFinite() && item.qty > 0.0) item.qty else 1.0)
                                            put("harga", item.harga.coerceAtLeast(0L))
                                            put("subtotal", item.subtotal.coerceAtLeast(0L))
                                        },
                                    )
                                }
                            }
                            val upserted = runCatching {
                                supabase.from("transaction_items").upsert(remoteItemsPayload)
                            }.onFailure {
                                Log.w("SakuKuSync", "Remote items upsert failed tx=${tx.id}", it)
                            }.isSuccess
                            itemsSyncOk = cleared && upserted
                        }

                        // Only mark SYNCED when upload + items succeeded AND the local row wasn't edited concurrently.
                        if (receiptUploadOk && itemsSyncOk) {
                            dao.markSyncedIfUnchanged(
                                id = tx.id,
                                uid = uid,
                                remoteReceipt = remoteReceipt,
                                now = System.currentTimeMillis(),
                                expectedUpdatedAt = tx.updatedAtEpochMs,
                            )
                        }
                    }
                }

                // 2. Pull remote profile (distinguish network failure from empty row list!)
                val remoteProfiles = runCatching {
                    supabase.from("profiles").select {
                        filter { eq("id", uid) }
                    }.decodeList<RemoteProfileDto>()
                }.onFailure {
                    Log.w("SakuKuSync", "Profile pull failed", it)
                }.getOrNull()
                if (remoteProfiles != null) {
                    val rp = remoteProfiles.firstOrNull()
                    if (rp != null) {
                        val localPrefs = prefs.getCurrent()
                        val now = System.currentTimeMillis()
                        val keepLocalDark = (now - lastLocalThemeWriteMs) < 8_000L
                        val keepLocalHide = (now - lastLocalPrivacyWriteMs) < 8_000L
                        prefs.applyRemoteProfile(
                            displayName = rp.displayName,
                            username = rp.username.orEmpty(),
                            avatarPath = rp.avatarPath,
                            defaultKantong = rp.defaultKantong,
                            batasPengeluaran = rp.batasPengeluaran,
                            darkMode = if (keepLocalDark) localPrefs.darkMode else rp.darkMode,
                            hideBalance = if (keepLocalHide) localPrefs.hideBalance else rp.hideBalance,
                            notifReaderEnabled = rp.notifReaderEnabled,
                        )
                    } else {
                        pushProfileIfLoggedIn()
                    }
                }

                // 3. Pull remote transactions & items without clobbering concurrent local changes
                val remoteTxs = supabase.from("transactions").select {
                    filter { eq("user_id", uid) }
                }.decodeList<RemoteTransactionDto>()

                val keepIdSet = remoteTxs.map { it.id }.toSet()
                val pendingIds = dao.getPendingSync().map { it.id }.toSet()
                val existingLocal = dao.getAllVisible().associateBy { it.id }

                val safeEntities = remoteTxs
                    .filterNot { it.id in pendingIds }
                    .map { r ->
                        val epoch = parseServerEpochMs(r.tanggal)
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

                if (safeEntities.isNotEmpty()) {
                    dao.upsertAll(safeEntities)
                }

                val staleSyncedIds = dao.getSyncedIds().filterNot { it in keepIdSet || it in pendingIds }
                staleSyncedIds.chunked(500).forEach { chunk ->
                    dao.deleteSyncedByIds(chunk)
                }

                val remoteItems = runCatching {
                    supabase.from("transaction_items").select {
                        filter { eq("user_id", uid) }
                    }.decodeList<RemoteTransactionItemDto>()
                }.onFailure {
                    Log.w("SakuKuSync", "Transaction items pull failed", it)
                }.getOrNull()

                if (remoteItems != null) {
                    val remoteItemsByTx = remoteItems.groupBy { it.transactionId }
                    remoteItemsByTx.forEach { (txId, items) ->
                        if (txId !in pendingIds && (existingLocal.containsKey(txId) || txId in keepIdSet)) {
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
                }

                prefs.setLastSyncMs(System.currentTimeMillis())
                WidgetUpdater.refresh(context)
            }.onFailure { err ->
                Log.w("SakuKuSync", "syncAll failed", err)
            }
        }
    }

    private suspend fun pushProfileIfLoggedIn(overrideAvatarPath: String? = null) {
        val uid = currentUserId() ?: return
        val p = prefs.getCurrent()
        val avatarValue = overrideAvatarPath ?: p.avatarRemotePath
        val payload = buildJsonObject {
            put("id", uid)
            put("display_name", p.displayName)
            if (p.username.isNotBlank()) put("username", p.username) else put("username", JsonNull)
            if (!avatarValue.isNullOrBlank()) put("avatar_path", avatarValue) else put("avatar_path", JsonNull)
            put("default_kantong", p.defaultKantong)
            put("batas_pengeluaran", p.batasPengeluaran.coerceAtLeast(0L))
            put("dark_mode", p.darkMode)
            put("hide_balance", p.hideBalance)
            put("notif_reader_enabled", p.notifReaderEnabled)
        }
        runCatching {
            supabase.from("profiles").upsert(payload)
        }.onFailure {
            Log.w("SakuKuProfile", "Failed to upsert profile", it)
        }
    }

    suspend fun compressAndCacheReceipt(sourceUri: Uri): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val outFile = File(dir, "rcpt_${UUID.randomUUID()}.jpg")

        val orientation = runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(sourceUri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        // Keep full crisp width on tall digital receipts (e.g. 1080x3000 Alfamart screenshots)
        val maxWidth = 1440
        val maxHeight = 4096
        var sample = 1
        while (bounds.outWidth / sample > maxWidth || bounds.outHeight / sample > maxHeight) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(sourceUri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: error("Gagal membaca gambar struk.")

        val rotated = applyExifOrientation(decoded, orientation)

        val baos = ByteArrayOutputStream()
        rotated.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        FileOutputStream(outFile).use { it.write(baos.toByteArray()) }
        if (rotated !== decoded) decoded.recycle()
        rotated.recycle()
        outFile
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun sanitizeReceiptNote(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return "Hasil scan struk"
        val low = trimmed.lowercase()
        return if (low.contains("mode fallback") || low.contains("fallback lokal") || low.contains("fallback")) {
            "Hasil scan struk"
        } else {
            trimmed
        }
    }

    private fun sanitizeServerWarning(warning: String?): String? {
        if (warning.isNullOrBlank()) return null
        val low = warning.lowercase()
        val isInternal = low.contains("gemini_api_key") ||
            low.contains("supabase secret") ||
            low.contains("supabase") ||
            low.contains("fallback") ||
            low.contains("http ") ||
            low.contains("exception") ||
            low.contains("parser lokal") ||
            low.contains("api key")
        return if (isInternal) null else warning
    }

    suspend fun parseReceiptSmart(
        imageFile: File?,
        ocrText: String,
    ): ReceiptParseOutcome = withContext(Dispatchers.IO) {
        val defaultKantong = prefs.getCurrent().defaultKantong
        val localFallback = ReceiptTextParser.parse(ocrText, defaultKantong)
        val localLooksLikeReceipt = ReceiptTextParser.isLikelyReceipt(ocrText, localFallback)

        if (currentUserId() == null) {
            return@withContext ReceiptParseOutcome(
                mode = "local",
                warning = null,
                receipt = localFallback,
                savedLocalPath = imageFile?.absolutePath,
                isLikelyReceipt = localLooksLikeReceipt,
            )
        }

        val remoteResult = runCatching {
            val base64 = imageFile?.takeIf { it.exists() && it.length() <= 3_500_000L }?.let {
                Base64.encodeToString(it.readBytes(), Base64.NO_WRAP)
            } ?: ""
            val payload = buildJsonObject {
                put("image_base64", base64)
                put("mime_type", "image/jpeg")
                put("ocr_text", ocrText)
                put("default_kantong", defaultKantong)
            }
            val response = supabase.functions.invoke(
                function = "parse-receipt",
                body = payload,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                },
            )
            json.decodeFromString(ParseReceiptResponse.serializer(), response.bodyAsText())
        }.getOrNull()

        val parsed = remoteResult?.receipt
        val isRealGemini = remoteResult?.mode.equals("gemini", ignoreCase = true)
        if (isRealGemini && parsed != null && parsed.nominal > 0L) {
            ReceiptParseOutcome(
                mode = "gemini",
                warning = sanitizeServerWarning(remoteResult.warning),
                receipt = parsed.copy(
                    judul = parsed.judul.ifBlank { localFallback.judul },
                    kategori = if (parsed.kategori == "Belanja" && localFallback.kategori != "Lainnya") {
                        localFallback.kategori
                    } else {
                        parsed.kategori
                    },
                    catatan = sanitizeReceiptNote(parsed.catatan),
                    items = if (parsed.items.isNotEmpty()) parsed.items else localFallback.items,
                ),
                savedLocalPath = imageFile?.absolutePath,
                isLikelyReceipt = true,
            )
        } else {
            ReceiptParseOutcome(
                mode = "local",
                warning = null,
                receipt = localFallback.copy(catatan = sanitizeReceiptNote(localFallback.catatan)),
                savedLocalPath = imageFile?.absolutePath,
                isLikelyReceipt = localLooksLikeReceipt,
            )
        }
    }

    suspend fun parseVoiceSmart(transcript: String): VoiceParseOutcome = withContext(Dispatchers.IO) {
        val defaultKantong = prefs.getCurrent().defaultKantong
        val localFeedback = VoiceTextParser.parseWithFeedback(transcript, defaultKantong)

        if (currentUserId() == null) {
            return@withContext VoiceParseOutcome(
                mode = "local",
                warning = localFeedback.warning,
                transactions = localFeedback.transactions,
            )
        }

        val remoteResult = runCatching {
            val payload = buildJsonObject {
                put("transcript", transcript)
                put("default_kantong", defaultKantong)
            }
            val response = supabase.functions.invoke(
                function = "parse-voice",
                body = payload,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                },
            )
            json.decodeFromString(ParseVoiceResponse.serializer(), response.bodyAsText())
        }.getOrNull()

        val validRemoteTxs = remoteResult?.transactions?.filter { it.nominal > 0L }.orEmpty()
        if (validRemoteTxs.isNotEmpty()) {
            VoiceParseOutcome(
                mode = remoteResult!!.mode,
                warning = sanitizeServerWarning(remoteResult.warning),
                transactions = validRemoteTxs,
            )
        } else {
            VoiceParseOutcome(
                mode = "fallback",
                warning = localFeedback.warning ?: sanitizeServerWarning(remoteResult?.warning),
                transactions = localFeedback.transactions,
            )
        }
    }

    companion object {
        val USERNAME_REGEX = Regex("^[a-z0-9._]{3,24}$")
        private const val AVATAR_CACHE_TTL_MS = 50L * 60L * 1000L

        fun friendlyErrorMessage(
            error: Throwable,
            fallback: String = "Terjadi kendala. Silakan coba beberapa saat lagi.",
        ): String {
            val raw = error.message.orEmpty().lowercase()
            return when {
                raw.contains("username hanya boleh") ||
                    raw.contains("username sudah dipakai") ||
                    raw.contains("username atau kode pemulihan") ||
                    raw.contains("format kode pemulihan") ||
                    raw.contains("gagal membuat akun") ||
                    raw.contains("gagal memperbarui password") ||
                    raw.contains("fitur reset password belum aktif") ||
                    raw.contains("pembaruan server belum diterapkan") ||
                    raw.contains("password harus") ||
                    raw.contains("password baru harus") ||
                    raw.contains("password lama wajib") ||
                    raw.contains("password saat ini wajib") ||
                    raw.contains("sesi akun tidak ditemukan") ||
                    raw.contains("gangguan pada server") ->
                    error.message.orEmpty()
                raw.contains("new password should be different") ->
                    "Password baru harus berbeda dari password sebelumnya."
                raw.contains("email_address_invalid") ||
                    raw.contains("email is invalid") ||
                    raw.contains("password is invalid") ||
                    raw.contains("token is invalid") ||
                    raw.contains("input is invalid") ->
                    "Pendaftaran username belum terhubung ke server. Coba lagi sebentar."
                raw.contains("over_email_send_rate_limit") || raw.contains("rate limit") || raw.contains("too many requests") ->
                    "Terlalu banyak percobaan. Coba lagi beberapa menit lagi."
                raw.contains("invalid login credentials") || raw.contains("invalid_credentials") ->
                    "Username atau password salah. Periksa kembali lalu coba lagi."
                raw.contains("email not confirmed") || raw.contains("email_not_confirmed") ->
                    "Akun belum aktif. Silakan daftar ulang menggunakan username."
                raw.contains("already registered") || raw.contains("user_already_exists") || raw.contains("email_exists") || raw.contains("already exists") ->
                    "Username ini sudah digunakan. Silakan pilih username lain."
                raw.contains("weak_password") || (raw.contains("password") && (raw.contains("least 6") || raw.contains("short") || raw.contains("6 sampai"))) ->
                    "Password harus 6 sampai 72 karakter."
                raw.contains("unknownhost") || raw.contains("failed to connect") || raw.contains("timeout") || raw.contains("network") || raw.contains("unable to resolve") ->
                    "Koneksi internet bermasalah. Periksa jaringan lalu coba lagi."
                else -> fallback
            }
        }
    }
}
