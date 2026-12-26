package com.txttitle.sakuku.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sakuKuDataStore: DataStore<Preferences> by preferencesDataStore(name = "sakuku_v2_prefs")

data class UserPrefs(
    val lastUserId: String? = null,
    val displayName: String = "",
    val username: String = "",
    val avatarLocalPath: String? = null,
    val avatarRemotePath: String? = null,
    val defaultKantong: String = "Tunai",
    val batasPengeluaran: Long = 0L,
    val darkMode: Boolean = false,
    val hideBalance: Boolean = false,
    val widgetHideBalance: Boolean = false,
    val notifReaderEnabled: Boolean = false,
    val notifAutoSave: Boolean = true,
    val allowedNotifApps: Set<String> = DEFAULT_PAYMENT_PACKAGES,
    val lastSyncEpochMs: Long = 0L,
    val guestMode: Boolean = false,
)

val DEFAULT_PAYMENT_PACKAGES: Set<String> = setOf(
    "com.bca",
    "com.bca.mybca.omni.android",
    "id.bmri.livin",
    "id.co.bri.brimo",
    "src.com.bni",
    "id.co.bni.wondr",
    "com.gojek.app",
    "com.gojek.gopay",
    "ovo.id",
    "com.shopee.id",
    "com.shopeepay.id",
    "id.dana",
    "id.co.bankbkemobile.digitalbank",
    "com.jago.digitalBanking",
)

val KANTONG_LIST = listOf("Tunai", "Bank BCA", "Mandiri", "BRI", "BNI", "GoPay", "OVO", "ShopeePay", "DANA", "SeaBank", "Jago")

val KATEGORI_PENGELUARAN = listOf(
    "Makan & Minum",
    "Transportasi",
    "Belanja",
    "Tagihan",
    "Kesehatan",
    "Pendidikan",
    "Hiburan",
    "Donasi & Sosial",
    "Cicilan & Utang",
    "Perawatan",
    "Rumah Tangga",
    "Transfer",
    "Lainnya",
)

val KATEGORI_PEMASUKAN = listOf(
    "Gaji",
    "Bonus",
    "Bisnis & Usaha",
    "Freelance",
    "Investasi",
    "Hadiah & Transfer",
    "Refund & Cashback",
    "Lainnya",
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LAST_USER_ID = stringPreferencesKey("last_user_id")
        val DISPLAY_NAME = stringPreferencesKey("user_display_name")
        val USERNAME = stringPreferencesKey("user_username")
        val AVATAR_LOCAL_PATH = stringPreferencesKey("avatar_local_path")
        val AVATAR_REMOTE_PATH = stringPreferencesKey("avatar_remote_path")
        val DEFAULT_KANTONG = stringPreferencesKey("default_kantong")
        val BATAS_PENGELUARAN = longPreferencesKey("batas_pengeluaran")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val HIDE_BALANCE = booleanPreferencesKey("hide_balance")
        val WIDGET_HIDE_BALANCE = booleanPreferencesKey("widget_hide_balance")
        val NOTIF_READER_ENABLED = booleanPreferencesKey("notif_reader_enabled")
        val NOTIF_AUTO_SAVE = booleanPreferencesKey("notif_auto_save")
        val ALLOWED_NOTIF_APPS = stringSetPreferencesKey("allowed_notif_apps")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val GUEST_MODE = booleanPreferencesKey("guest_mode")
    }

    val prefsFlow: Flow<UserPrefs> = context.sakuKuDataStore.data
        .catch { err ->
            if (err is java.io.IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw err
        }
        .map { p ->
        UserPrefs(
            lastUserId = p[Keys.LAST_USER_ID]?.takeIf { it.isNotBlank() },
            displayName = p[Keys.DISPLAY_NAME] ?: "",
            username = p[Keys.USERNAME] ?: "",
            avatarLocalPath = p[Keys.AVATAR_LOCAL_PATH]?.takeIf { it.isNotBlank() },
            avatarRemotePath = p[Keys.AVATAR_REMOTE_PATH]?.takeIf { it.isNotBlank() },
            defaultKantong = p[Keys.DEFAULT_KANTONG] ?: "Tunai",
            batasPengeluaran = p[Keys.BATAS_PENGELUARAN] ?: 0L,
            darkMode = p[Keys.DARK_MODE] ?: false,
            hideBalance = p[Keys.HIDE_BALANCE] ?: false,
            widgetHideBalance = p[Keys.WIDGET_HIDE_BALANCE] ?: false,
            notifReaderEnabled = p[Keys.NOTIF_READER_ENABLED] ?: false,
            notifAutoSave = p[Keys.NOTIF_AUTO_SAVE] ?: true,
            allowedNotifApps = p[Keys.ALLOWED_NOTIF_APPS] ?: DEFAULT_PAYMENT_PACKAGES,
            lastSyncEpochMs = p[Keys.LAST_SYNC_MS] ?: 0L,
            guestMode = p[Keys.GUEST_MODE] ?: false,
        )
    }

    suspend fun getCurrent(): UserPrefs = prefsFlow.first()

    suspend fun updateDisplayName(name: String) {
        context.sakuKuDataStore.edit { it[Keys.DISPLAY_NAME] = name.trim() }
    }

    suspend fun updateUsername(username: String) {
        context.sakuKuDataStore.edit { it[Keys.USERNAME] = username.trim().lowercase() }
    }

    suspend fun updateAvatar(localPath: String?, remotePath: String?) {
        context.sakuKuDataStore.edit {
            if (localPath != null) it[Keys.AVATAR_LOCAL_PATH] = localPath else it.remove(Keys.AVATAR_LOCAL_PATH)
            if (remotePath != null) it[Keys.AVATAR_REMOTE_PATH] = remotePath else it.remove(Keys.AVATAR_REMOTE_PATH)
        }
    }

    suspend fun updatePreferences(defaultKantong: String, batasPengeluaran: Long) {
        context.sakuKuDataStore.edit {
            it[Keys.DEFAULT_KANTONG] = if (defaultKantong in KANTONG_LIST) defaultKantong else "Tunai"
            it[Keys.BATAS_PENGELUARAN] = batasPengeluaran.coerceAtLeast(0L).coerceAtLeast(0L)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.sakuKuDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setHideBalance(hidden: Boolean) {
        context.sakuKuDataStore.edit { it[Keys.HIDE_BALANCE] = hidden }
    }

    suspend fun setWidgetHideBalance(hidden: Boolean) {
        context.sakuKuDataStore.edit { it[Keys.WIDGET_HIDE_BALANCE] = hidden }
    }

    suspend fun setNotifReader(enabled: Boolean) {
        context.sakuKuDataStore.edit { it[Keys.NOTIF_READER_ENABLED] = enabled }
    }

    suspend fun setNotifAutoSave(autoSave: Boolean) {
        context.sakuKuDataStore.edit { it[Keys.NOTIF_AUTO_SAVE] = autoSave }
    }

    suspend fun setAllowedNotifApps(packages: Set<String>) {
        context.sakuKuDataStore.edit { it[Keys.ALLOWED_NOTIF_APPS] = packages }
    }

    suspend fun setLastSyncMs(epochMs: Long) {
        context.sakuKuDataStore.edit { it[Keys.LAST_SYNC_MS] = epochMs }
    }

    suspend fun setGuestMode(guest: Boolean) {
        context.sakuKuDataStore.edit { it[Keys.GUEST_MODE] = guest }
    }

    suspend fun setLastUserId(uid: String?) {
        context.sakuKuDataStore.edit {
            if (!uid.isNullOrBlank()) it[Keys.LAST_USER_ID] = uid else it.remove(Keys.LAST_USER_ID)
        }
    }

    suspend fun clearAccountSession() {
        context.sakuKuDataStore.edit {
            it.remove(Keys.LAST_USER_ID)
            it.remove(Keys.DISPLAY_NAME)
            it.remove(Keys.USERNAME)
            it.remove(Keys.AVATAR_LOCAL_PATH)
            it.remove(Keys.AVATAR_REMOTE_PATH)
            it.remove(Keys.DEFAULT_KANTONG)
            it.remove(Keys.BATAS_PENGELUARAN)
            it.remove(Keys.HIDE_BALANCE)
            it.remove(Keys.WIDGET_HIDE_BALANCE)
            it.remove(Keys.NOTIF_READER_ENABLED)
            it.remove(Keys.NOTIF_AUTO_SAVE)
            it.remove(Keys.ALLOWED_NOTIF_APPS)
            it.remove(Keys.LAST_SYNC_MS)
            it[Keys.GUEST_MODE] = false
        }
    }

    suspend fun applyRemoteProfile(
        displayName: String,
        username: String,
        avatarPath: String?,
        defaultKantong: String,
        batasPengeluaran: Long,
        darkMode: Boolean,
        hideBalance: Boolean,
        notifReaderEnabled: Boolean,
    ) {
        context.sakuKuDataStore.edit {
            val prevRemoteAvatar = it[Keys.AVATAR_REMOTE_PATH]
            if (displayName.isNotBlank()) it[Keys.DISPLAY_NAME] = displayName
            if (username.isNotBlank()) it[Keys.USERNAME] = username
            if (!avatarPath.isNullOrBlank()) {
                it[Keys.AVATAR_REMOTE_PATH] = avatarPath
                // Drop stale local avatar cache when switching to a different remote avatar.
                if (prevRemoteAvatar != null && prevRemoteAvatar != avatarPath) {
                    it.remove(Keys.AVATAR_LOCAL_PATH)
                }
            } else {
                it.remove(Keys.AVATAR_REMOTE_PATH)
                it.remove(Keys.AVATAR_LOCAL_PATH)
            }
            it[Keys.DEFAULT_KANTONG] = if (defaultKantong in KANTONG_LIST) defaultKantong else "Tunai"
            it[Keys.BATAS_PENGELUARAN] = batasPengeluaran.coerceAtLeast(0L)
            it[Keys.DARK_MODE] = darkMode
            it[Keys.HIDE_BALANCE] = hideBalance
            it[Keys.NOTIF_READER_ENABLED] = notifReaderEnabled
        }
    }
}
