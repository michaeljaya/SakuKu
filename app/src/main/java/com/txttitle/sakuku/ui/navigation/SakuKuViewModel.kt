package com.txttitle.sakuku.ui.navigation

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.txttitle.sakuku.SakuKuApplication
import com.txttitle.sakuku.data.local.TransactionEntity
import com.txttitle.sakuku.data.local.TransactionWithItems
import com.txttitle.sakuku.data.local.TxSource
import com.txttitle.sakuku.data.local.UserPrefs
import com.txttitle.sakuku.data.repository.ReceiptParseOutcome
import com.txttitle.sakuku.data.repository.SakuKuRepository
import com.txttitle.sakuku.data.repository.VoiceParseOutcome
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.PeriodOption
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

data class MainUiState(
    val allTransactions: List<TransactionEntity> = emptyList(),
    val periodTransactions: List<TransactionEntity> = emptyList(),
    val selectedPeriod: PeriodOption = FormatUtils.currentMonthPeriod(),
    val periodOptions: List<PeriodOption> = listOf(FormatUtils.currentMonthPeriod()),
    val prefs: UserPrefs = UserPrefs(),
    val pendingSyncCount: Int = 0,
    val isSyncing: Boolean = false,
    val isAuthLoading: Boolean = false,
    val isInitialLoading: Boolean = true,
    val syncError: String? = null,
    val userEmail: String? = null,
    val isLoggedIn: Boolean = false,
    val isAuthInitializing: Boolean = true,
    val hasSavedSession: Boolean = false,
) {
    val totalMasuk: Long get() = periodTransactions.filter { it.tipe == "PEMASUKAN" }.sumOf { it.nominal }
    val totalKeluar: Long get() = periodTransactions.filter { it.tipe == "PENGELUARAN" }.sumOf { it.nominal }
    val totalSaldo: Long get() = totalMasuk - totalKeluar
    val rataKeluar: Long
        get() {
            val out = periodTransactions.filter { it.tipe == "PENGELUARAN" }
            return if (out.isNotEmpty()) totalKeluar / out.size else 0L
        }
}

class SakuKuViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as SakuKuApplication).repository

    private val _selectedPeriod = MutableStateFlow(FormatUtils.currentMonthPeriod())
    private val _isSyncing = MutableStateFlow(false)
    private val _isAuthLoading = MutableStateFlow(false)
    private val _isInitialLoading = MutableStateFlow(true)
    private val _syncError = MutableStateFlow<String?>(null)
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _pendingSharedImageUri = MutableStateFlow<Uri?>(null)
    val pendingSharedImageUri = _pendingSharedImageUri.asStateFlow()

    var hasShownSplash: Boolean = false
        private set

    fun markSplashShown() {
        hasShownSplash = true
    }

    private val authInfoFlow = repo.sessionStatusFlow.combine(repo.prefsFlow) { status, prefs ->
        val initializing = status is SessionStatus.Initializing
        val loggedIn = status is SessionStatus.Authenticated
        // Keep user inside the app when offline if a real account session is saved locally (signOut clears username)
        val hasSaved = loggedIn || (prefs.username.isNotBlank() && status !is SessionStatus.NotAuthenticated)
        Triple(loggedIn, Pair(initializing, hasSaved), prefs)
    }

    private data class SyncUiMeta(
        val syncing: Boolean,
        val authLoading: Boolean,
        val initialLoading: Boolean,
        val syncErr: String?,
    )

    private val syncStateFlow = combine(_isSyncing, _isAuthLoading, _isInitialLoading, _syncError) { syncing, authLoading, initialLoading, syncErr ->
        SyncUiMeta(syncing, authLoading, initialLoading, syncErr)
    }

    val uiState: StateFlow<MainUiState> = combine(
        repo.transactionsFlow,
        _selectedPeriod,
        authInfoFlow,
        repo.pendingSyncCountFlow,
        syncStateFlow,
    ) { allTx, period, authTriple, pendingCount, syncMeta ->
        val (loggedIn, initAndSaved, prefs) = authTriple
        val (initializing, hasSaved) = initAndSaved
        val dynamicOptions = FormatUtils.periodsForTransactions(allTx)
        val effectivePeriod = dynamicOptions.firstOrNull { it.key == period.key } ?: dynamicOptions.first()
        MainUiState(
            allTransactions = allTx,
            periodTransactions = FormatUtils.filterByPeriod(allTx, effectivePeriod),
            selectedPeriod = effectivePeriod,
            periodOptions = dynamicOptions,
            prefs = prefs,
            pendingSyncCount = pendingCount,
            isSyncing = syncMeta.syncing,
            isAuthLoading = syncMeta.authLoading,
            isInitialLoading = syncMeta.initialLoading,
            syncError = syncMeta.syncErr,
            userEmail = if (loggedIn) repo.currentUserEmail() else null,
            isLoggedIn = loggedIn,
            isAuthInitializing = initializing,
            hasSavedSession = hasSaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    suspend fun awaitSessionDecision(timeoutMs: Long = 2_500L) {
        withTimeoutOrNull(timeoutMs) {
            repo.sessionStatusFlow.first { it !is SessionStatus.Initializing }
        }
    }

    init {
        viewModelScope.launch {
            _isInitialLoading.value = false
            var syncedOnceOnRestore = false
            repo.sessionStatusFlow.collect { status ->
                if (status is SessionStatus.Authenticated && !syncedOnceOnRestore) {
                    syncedOnceOnRestore = true
                    syncNow(silent = true)
                }
            }
        }
    }

    fun selectPeriod(period: PeriodOption) {
        _selectedPeriod.value = period
    }

    fun setSharedImageUri(uri: Uri?) {
        _pendingSharedImageUri.value = uri
    }

    fun observeTransaction(id: String): Flow<TransactionWithItems?> = repo.observeTransaction(id)

    suspend fun getReceiptSignedUrl(remotePath: String): String? = repo.getReceiptSignedUrl(remotePath)

    suspend fun getAvatarSignedUrl(remotePath: String): String? = repo.getAvatarSignedUrl(remotePath)

    fun saveAvatar(uri: Uri) {
        viewModelScope.launch {
            val res = repo.saveAvatarFromUri(uri)
            res.onSuccess {
                _events.tryEmit("Foto profil diperbarui.")
            }.onFailure {
                _events.tryEmit("Gagal menyimpan foto profil.")
            }
        }
    }

    fun resetAvatar() {
        viewModelScope.launch {
            repo.resetAvatar()
            _events.tryEmit("Foto profil dikembalikan ke logo SakuKu.")
        }
    }

    fun syncNow(silent: Boolean = false) {
        if (repo.currentUserId() == null) {
            if (!silent) _events.tryEmit("Masuk ke akun di tab Akun untuk sinkronisasi otomatis.")
            return
        }
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            val res = repo.syncAll()
            _isSyncing.value = false
            res.onSuccess {
                if (!silent) _events.tryEmit("Data sudah tersinkronisasi.")
            }.onFailure { err ->
                val msg = SakuKuRepository.friendlyErrorMessage(
                    err,
                    "Tidak dapat menyinkronkan data saat ini. Coba lagi sebentar.",
                )
                _syncError.value = msg
                if (!silent) _events.tryEmit(msg)
            }
        }
    }

    fun signInWithUsername(username: String, password: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            val res = repo.signInWithUsername(username, password)
            _isAuthLoading.value = false
            res.onSuccess {
                _events.tryEmit("Berhasil masuk.")
                onSuccess()
            }.onFailure { err ->
                onError(
                    SakuKuRepository.friendlyErrorMessage(
                        err,
                        "Tidak dapat masuk saat ini. Periksa kembali data Anda.",
                    ),
                )
            }
        }
    }

    fun signUpWithUsername(
        displayName: String,
        username: String,
        password: String,
        onSuccess: (String, String?) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            val res = repo.signUpWithUsername(displayName, username, password)
            _isAuthLoading.value = false
            res.onSuccess { outcome ->
                _events.tryEmit(outcome.message)
                onSuccess(outcome.message, outcome.recoveryCode)
            }.onFailure { err ->
                onError(
                    SakuKuRepository.friendlyErrorMessage(
                        err,
                        "Pendaftaran belum berhasil. Silakan coba lagi sebentar.",
                    ),
                )
            }
        }
    }

    fun changePasswordWithOld(
        username: String,
        oldPassword: String,
        newPassword: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            val res = repo.changePasswordWithOld(username, oldPassword, newPassword)
            _isAuthLoading.value = false
            res.onSuccess { msg ->
                _events.tryEmit(msg)
                onSuccess(msg)
            }.onFailure { err ->
                onError(
                    SakuKuRepository.friendlyErrorMessage(
                        err,
                        "Gagal mengganti password. Periksa username dan password lama Anda.",
                    ),
                )
            }
        }
    }

    fun changePasswordLoggedIn(
        currentPassword: String,
        newPassword: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            val res = repo.changePasswordLoggedIn(currentPassword, newPassword)
            _isAuthLoading.value = false
            res.onSuccess { msg ->
                _events.tryEmit(msg)
                onSuccess(msg)
            }.onFailure { err ->
                onError(
                    SakuKuRepository.friendlyErrorMessage(
                        err,
                        "Gagal memperbarui password. Periksa kembali password saat ini.",
                    ),
                )
            }
        }
    }

    fun resetPasswordWithRecoveryCode(
        username: String,
        recoveryCode: String,
        newPassword: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            val res = repo.resetPasswordWithRecoveryCode(username, recoveryCode, newPassword)
            _isAuthLoading.value = false
            res.onSuccess { msg ->
                _events.tryEmit(msg)
                onSuccess(msg)
            }.onFailure { err ->
                onError(
                    SakuKuRepository.friendlyErrorMessage(
                        err,
                        "Username atau kode pemulihan tidak valid.",
                    ),
                )
            }
        }
    }

    suspend fun hasRecoveryCode(): Boolean = repo.hasRecoveryCode()

    fun generateRecoveryCode(onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val res = repo.generateAndSaveRecoveryCode()
            res.onSuccess { code ->
                onSuccess(code)
            }.onFailure { err ->
                val msg = SakuKuRepository.friendlyErrorMessage(
                    err,
                    "Tidak dapat membuat kode pemulihan saat ini.",
                )
                _events.tryEmit(msg)
                onError(msg)
            }
        }
    }

    fun continueAsGuest(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.continueAsGuest()
            onDone()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repo.signOut()
            _events.tryEmit("Anda telah keluar dari akun.")
        }
    }

    fun toggleHideBalance() {
        viewModelScope.launch {
            repo.setHideBalance(!uiState.value.prefs.hideBalance)
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.setDarkMode(enabled)
        }
    }

    fun toggleDarkMode() {
        toggleDarkMode(!uiState.value.prefs.darkMode)
    }

    fun setNotifReaderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setNotifReaderEnabled(enabled)
        }
    }

    fun setNotifAutoSave(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setNotifAutoSave(enabled)
        }
    }

    fun toggleAllowedNotifApp(pkg: String, checked: Boolean) {
        viewModelScope.launch {
            val current = uiState.value.prefs.allowedNotifApps.toMutableSet()
            if (checked) current.add(pkg) else current.remove(pkg)
            repo.prefs.setAllowedNotifApps(current)
        }
    }

    fun saveDisplayName(name: String) {
        if (name.trim().isEmpty()) {
            _events.tryEmit("Nama tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            repo.saveDisplayName(name)
            _events.tryEmit("Nama profil disimpan.")
        }
    }

    fun saveBudgetPreferences(defaultKantong: String, batas: Long) {
        viewModelScope.launch {
            repo.saveBudgetPreferences(defaultKantong, batas)
            _events.tryEmit("Preferensi pencatatan disimpan.")
        }
    }

    fun saveTransactionsBatch(
        items: List<com.txttitle.sakuku.data.remote.ParsedVoiceTxDto>,
        source: String,
        onDone: () -> Unit = {},
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            items.forEachIndexed { idx, dto ->
                repo.saveTransaction(
                    judul = dto.judul,
                    nominal = dto.nominal,
                    tipe = dto.tipe,
                    kategori = dto.kategori,
                    kantong = dto.kantong,
                    tanggalEpochMs = now + idx,
                    catatan = dto.catatan,
                    isPrioritas = dto.isPrioritas,
                    source = source,
                )
            }
            val msg = if (items.size == 1) "Transaksi berhasil dicatat." else "${items.size} transaksi berhasil dicatat."
            _events.tryEmit(msg)
            onDone()
        }
    }

    fun saveTransaction(
        judul: String,
        nominal: Long,
        tipe: String,
        kategori: String,
        kantong: String,
        catatan: String?,
        isPrioritas: Boolean,
        source: String = TxSource.MANUAL,
        receiptLocalPath: String? = null,
        items: List<SakuKuRepository.ParsedReceiptItemDtoToSave> = emptyList(),
        tanggalEpochMs: Long = System.currentTimeMillis(),
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repo.saveTransaction(
                judul = judul,
                nominal = nominal,
                tipe = tipe,
                kategori = kategori,
                kantong = kantong,
                tanggalEpochMs = tanggalEpochMs,
                catatan = catatan,
                isPrioritas = isPrioritas,
                source = source,
                receiptLocalPath = receiptLocalPath,
                items = items,
            )
            _events.tryEmit("Transaksi berhasil dicatat.")
            onDone()
        }
    }

    fun updateTransaction(
        existing: TransactionEntity,
        judul: String,
        nominal: Long,
        tipe: String,
        kategori: String,
        kantong: String,
        catatan: String?,
        isPrioritas: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repo.saveTransaction(
                id = existing.id,
                judul = judul,
                nominal = nominal,
                tipe = tipe,
                kategori = kategori,
                kantong = kantong,
                tanggalEpochMs = existing.tanggalEpochMs,
                catatan = catatan,
                isPrioritas = isPrioritas,
                source = existing.source,
                receiptLocalPath = existing.receiptLocalPath,
                receiptRemotePath = existing.receiptRemotePath,
                notificationHash = existing.notificationHash,
                preserveItems = true,
            )
            _events.tryEmit("Perubahan transaksi disimpan.")
            onDone()
        }
    }

    fun deleteTransaction(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteTransaction(id)
            _events.tryEmit("Transaksi dihapus.")
            onDone()
        }
    }

    suspend fun compressReceipt(uri: Uri): File = repo.compressAndCacheReceipt(uri)

    suspend fun parseReceiptSmart(file: File?, ocrText: String): ReceiptParseOutcome =
        repo.parseReceiptSmart(file, ocrText)

    suspend fun parseVoiceSmart(transcript: String): VoiceParseOutcome =
        repo.parseVoiceSmart(transcript)
}
