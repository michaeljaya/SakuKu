package com.txttitle.sakuku.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.parser.NotificationParser
import com.txttitle.sakuku.notification.PaymentNotificationListenerService
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.ModernTextField
import com.txttitle.sakuku.ui.components.PineHeroCard
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.StatusBadge
import com.txttitle.sakuku.ui.navigation.MainUiState
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.OnPineMuted
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.SakuKuRadius
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun AkunScreen(
    state: MainUiState,
    hazeState: HazeState,
    bottomContentPadding: Dp = 136.dp,
    onSaveDisplayName: (String) -> Unit,
    onSaveBudgetPreferences: (String, Long) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifReader: (Boolean) -> Unit,
    onToggleNotifAutoSave: (Boolean) -> Unit,
    onToggleAllowedApp: (String, Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalSakuKuColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasNotifPermission by remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = isNotificationListenerEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isEditingName by remember { mutableStateOf(false) }
    var nameDraft by remember(state.prefs.displayName) { mutableStateOf(state.prefs.displayName) }

    var kantongDraft by remember(state.prefs.defaultKantong) { mutableStateOf(state.prefs.defaultKantong) }
    var batasDraft by remember(state.prefs.batasPengeluaran) {
        mutableStateOf(
            if (state.prefs.batasPengeluaran > 0L) FormatUtils.formatDigits(state.prefs.batasPengeluaran) else "",
        )
    }
    var showAppWhitelist by remember { mutableStateOf(false) }

    val parsedBatasDraft = FormatUtils.parseInputDigits(batasDraft)
    val prefsChanged = kantongDraft != state.prefs.defaultKantong || parsedBatasDraft != state.prefs.batasPengeluaran

    LaunchedEffect(state.prefs.displayName) {
        if (!isEditingName) nameDraft = state.prefs.displayName
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .hazeSource(hazeState)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Pengaturan & Profil",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Hero Profile Card
        item {
            val displayName = state.prefs.displayName.ifBlank { "Pengguna" }
            PineHeroCard(dark = ext.isDark) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(PineDeep),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = FormatUtils.initials(displayName),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LimeAccent,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    if (isEditingName) {
                        Column(modifier = Modifier.weight(1f)) {
                            ModernTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it.take(40) },
                                placeholder = "Nama Anda",
                                onDarkSurface = true,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (nameDraft.trim().isNotEmpty()) {
                                    onSaveDisplayName(nameDraft.trim())
                                    isEditingName = false
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Simpan nama", tint = LimeAccent)
                        }
                        IconButton(
                            onClick = {
                                nameDraft = state.prefs.displayName
                                isEditingName = false
                            },
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Batal edit nama", tint = OnPineMuted)
                        }
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = state.userEmail ?: "Mode Offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnPineMuted,
                            )
                        }
                        IconButton(
                            onClick = {
                                nameDraft = state.prefs.displayName
                                isEditingName = true
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PineDeep),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit nama",
                                tint = LimeAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Cloud Account Card
        item {
            SakuKuCard(cornerRadius = 18.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (state.isLoggedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (state.isLoggedIn) (if (ext.isDark) LimeAccent else PinePrimary) else ext.textMuted,
                            )
                            Text(
                                text = "Akun Cloud",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        StatusBadge(
                            label = if (state.isLoggedIn) "Terhubung" else "Offline",
                            bgColor = if (state.isLoggedIn) ext.incomeBg else MaterialTheme.colorScheme.surfaceVariant,
                            textColor = if (state.isLoggedIn) ext.income else ext.textMuted,
                        )
                    }

                    Text(
                        text = when {
                            state.isLoggedIn && state.pendingSyncCount > 0 -> "${state.pendingSyncCount} catatan menunggu disinkronkan."
                            state.isLoggedIn -> "Semua transaksi tersinkronisasi di perangkat dan cloud."
                            else -> "Masuk ke akun untuk backup otomatis dan sinkronisasi antar perangkat."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.isLoggedIn) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !state.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (ext.isDark) LimeAccent else PinePrimary,
                                    contentColor = if (ext.isDark) PineDeep else Color.White,
                                ),
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.isSyncing) "Menyinkron..." else "Sinkron Sekarang")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ext.expense.copy(alpha = 0.5f)),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Keluar", tint = ext.expense, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            Button(
                                onClick = onOpenAuth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (ext.isDark) LimeAccent else PinePrimary,
                                    contentColor = if (ext.isDark) PineDeep else Color.White,
                                ),
                            ) {
                                Text("Masuk / Daftar", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Preferensi Pencatatan & Tampilan
        item {
            SakuKuCard(cornerRadius = 18.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Preferensi Pencatatan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    LabeledDropdownField(
                        label = "Kantong Default",
                        selected = if (kantongDraft in KANTONG_LIST) kantongDraft else KANTONG_LIST.first(),
                        options = KANTONG_LIST,
                        onSelect = { kantongDraft = it },
                    )

                    LabeledFormField(
                        label = "Batas Pengeluaran Bulanan (Rp)",
                        value = batasDraft,
                        placeholder = "0 (pakai total pemasukan)",
                        prefix = "Rp ",
                        keyboardType = KeyboardType.Number,
                        onValueChange = { batasDraft = FormatUtils.formatInputDigits(it) },
                    )

                    Button(
                        onClick = { onSaveBudgetPreferences(kantongDraft, parsedBatasDraft) },
                        enabled = prefsChanged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ext.isDark) LimeAccent else PinePrimary,
                            contentColor = if (ext.isDark) PineDeep else Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = ext.textMuted,
                        ),
                    ) {
                        Text("Simpan Preferensi", style = MaterialTheme.typography.labelLarge)
                    }

                    HorizontalDivider(color = ext.border.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = if (ext.isDark) LimeAccent else PinePrimary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mode Gelap",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (state.prefs.darkMode) "Tema gelap aktif" else "Tema terang aktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted,
                            )
                        }
                        Switch(
                            checked = state.prefs.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            colors = sakukuSwitchColors(),
                        )
                    }
                }
            }
        }

        // Pembaca Notifikasi Transaksi Card
        item {
            SakuKuCard(cornerRadius = 18.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (ext.isDark) LimeAccent else PinePrimary,
                            )
                            Text(
                                text = "Pembaca Notifikasi",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        StatusBadge(
                            label = if (hasNotifPermission) "Izin Aktif" else "Belum Diizinkan",
                            bgColor = if (hasNotifPermission) ext.incomeBg else ext.amberBg,
                            textColor = if (hasNotifPermission) ext.income else ext.amber,
                        )
                    }

                    Text(
                        text = "Deteksi otomatis notifikasi transaksi dari m-banking dan e-money (BCA, Mandiri, BRI, BNI, GoPay, OVO, ShopeePay, DANA, SeaBank, Jago). OTP dan promo diabaikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                    )

                    if (!hasNotifPermission) {
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                context.startActivity(intent)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(9999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ext.isDark) Color(0xFF1E2D26) else Color(0xFFEAF2EE),
                                contentColor = if (ext.isDark) LimeAccent else PinePrimary,
                            ),
                        ) {
                            Text(
                                "Buka Izin Akses Notifikasi",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aktifkan Deteksi Otomatis", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text("Catat transaksi saat notifikasi pembayaran masuk.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                        Switch(
                            checked = state.prefs.notifReaderEnabled,
                            onCheckedChange = onToggleNotifReader,
                            colors = sakukuSwitchColors(),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Simpan Langsung ke Riwayat", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text("Matikan jika hanya ingin notifikasi pengingat.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                        Switch(
                            checked = state.prefs.notifAutoSave,
                            onCheckedChange = onToggleNotifAutoSave,
                            enabled = state.prefs.notifReaderEnabled,
                            colors = sakukuSwitchColors(),
                        )
                    }

                    HorizontalDivider(color = ext.border.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAppWhitelist = !showAppWhitelist }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Daftar Aplikasi Dipantau (${state.prefs.allowedNotifApps.size}/${NotificationParser.appLabels.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (showAppWhitelist) "Tutup" else "Atur",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (ext.isDark) LimeAccent else PinePrimary,
                        )
                    }

                    AnimatedVisibility(visible = showAppWhitelist) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            NotificationParser.appLabels.forEach { (pkg, label) ->
                                val checked = pkg in state.prefs.allowedNotifApps
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleAllowedApp(pkg, !checked) }
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleAllowedApp(pkg, it) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = if (ext.isDark) LimeAccent else PinePrimary,
                                            checkmarkColor = if (ext.isDark) PineDeep else Color.White,
                                        ),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle developer attribution footer only (no member list)
        item {
            Text(
                text = "Dikembangkan oleh txtTitle",
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun sakukuSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = PineDeep,
    checkedTrackColor = LimeAccent,
    checkedBorderColor = LimeAccent,
    uncheckedThumbColor = LocalSakuKuColors.current.borderControl,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = LocalSakuKuColors.current.borderControl,
    disabledCheckedThumbColor = PineDeep.copy(alpha = 0.55f),
    disabledCheckedTrackColor = LimeAccent.copy(alpha = 0.4f),
    disabledCheckedBorderColor = LimeAccent.copy(alpha = 0.4f),
    disabledUncheckedThumbColor = LocalSakuKuColors.current.textMuted.copy(alpha = 0.45f),
    disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    disabledUncheckedBorderColor = LocalSakuKuColors.current.border,
)

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val cn = ComponentName(context, PaymentNotificationListenerService::class.java)
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
    return flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString())
}
