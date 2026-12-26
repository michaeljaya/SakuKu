package com.txttitle.sakuku.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.txttitle.sakuku.materialglass.glass.LiquidAlert
import com.txttitle.sakuku.materialglass.ui.GlassSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.txttitle.sakuku.R
import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.parser.NotificationParser
import com.txttitle.sakuku.data.security.SecurityUtils
import com.txttitle.sakuku.notification.PaymentNotificationListenerService
import com.txttitle.sakuku.ui.components.FormatUtils
import com.txttitle.sakuku.ui.components.ModernTextField
import com.txttitle.sakuku.ui.components.PineHeroCard
import com.txttitle.sakuku.ui.components.SakuKuCard
import com.txttitle.sakuku.ui.components.StatusBadge
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.components.staggeredEntrance
import com.txttitle.sakuku.ui.navigation.MainUiState
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.OnPineMuted
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import java.io.File

@Composable
fun AkunScreen(
    state: MainUiState,
    bottomContentPadding: Dp = 136.dp,
    loadAvatarSignedUrl: suspend (String) -> String?,
    checkHasRecoveryCode: suspend () -> Boolean = { false },
    onGenerateRecoveryCode: ((String) -> Unit, (String) -> Unit) -> Unit = { _, _ -> },
    onChangePassword: (String, String, (String) -> Unit, (String) -> Unit) -> Unit = { _, _, _, _ -> },
    onPickAvatar: (Uri) -> Unit,
    onResetAvatar: () -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onSaveBudgetPreferences: (String, Long) -> Unit,
    onToggleHideBalance: () -> Unit,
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

    var avatarModel by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(state.prefs.avatarLocalPath, state.prefs.avatarRemotePath) {
        val local = state.prefs.avatarLocalPath
        val remote = state.prefs.avatarRemotePath
        val localFile = local?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        if (localFile != null) {
            avatarModel = localFile
        } else {
            avatarModel = null
            if (!remote.isNullOrBlank()) {
                avatarModel = loadAvatarSignedUrl(remote)
            }
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickAvatar(uri)
    }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var currentPassDraft by remember { mutableStateOf("") }
    var newPassDraft by remember { mutableStateOf("") }
    var confirmPassDraft by remember { mutableStateOf("") }
    var changePassError by remember { mutableStateOf<String?>(null) }
    var hasRecoveryCode by remember { mutableStateOf(false) }
    var isGeneratingCode by remember { mutableStateOf(false) }
    var generatedRecoveryCode by rememberSaveable { mutableStateOf<String?>(null) }
    var nameDraft by remember(state.prefs.displayName) { mutableStateOf(state.prefs.displayName) }

    LaunchedEffect(state.isLoggedIn) {
        hasRecoveryCode = if (state.isLoggedIn) checkHasRecoveryCode() else false
    }

    var kantongDraft by remember { mutableStateOf(state.prefs.defaultKantong) }
    var batasDraft by remember {
        mutableStateOf(
            if (state.prefs.batasPengeluaran > 0L) state.prefs.batasPengeluaran.toString() else "",
        )
    }
    var lastSyncedKantong by remember { mutableStateOf(state.prefs.defaultKantong) }
    var lastSyncedBatas by remember { mutableStateOf(state.prefs.batasPengeluaran) }
    LaunchedEffect(state.prefs.defaultKantong, state.prefs.batasPengeluaran) {
        val localBatas = FormatUtils.parseInputDigits(batasDraft)
        val isDirty = kantongDraft != lastSyncedKantong || localBatas != lastSyncedBatas
        if (!isDirty) {
            kantongDraft = state.prefs.defaultKantong
            batasDraft = if (state.prefs.batasPengeluaran > 0L) state.prefs.batasPengeluaran.toString() else ""
        }
        lastSyncedKantong = state.prefs.defaultKantong
        lastSyncedBatas = state.prefs.batasPengeluaran
    }
    var showAppWhitelist by remember { mutableStateOf(false) }

    val parsedBatasDraft = FormatUtils.parseInputDigits(batasDraft)
    val prefsChanged = kantongDraft != state.prefs.defaultKantong || parsedBatasDraft != state.prefs.batasPengeluaran
    val displayName = state.prefs.displayName.ifBlank { "Pengguna" }
    val subtitleText = when {
        state.isLoggedIn && state.prefs.username.isNotBlank() -> "@${state.prefs.username}"
        state.isLoggedIn -> "Akun Terhubung"
        else -> "Mode Offline"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Akun",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.staggeredEntrance(0),
            )
        }

        // Unified Credit-Card style Profile + Cloud Sync Card
        item {
            val statusLabel = if (state.isLoggedIn) "Terhubung" else "Offline"
            val syncSubtitle = when {
                state.isSyncing -> "Menyinkronkan..."
                state.isLoggedIn && state.pendingSyncCount > 0 -> "${state.pendingSyncCount} belum sinkron"
                state.isLoggedIn -> "Tersinkronisasi"
                else -> "Backup otomatis"
            }
            PineHeroCard(
                dark = ext.isDark,
                cornerRadius = 24.dp,
                modifier = Modifier.staggeredEntrance(1),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle credit-card arc accent in top-right corner
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(116.dp)
                            .graphicsLayer {
                                translationX = 36.dp.toPx()
                                translationY = -36.dp.toPx()
                            }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f)),
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val avatarInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .pressScale(avatarInteraction, pressedScale = 0.94f)
                                    .clickable(
                                        interactionSource = avatarInteraction,
                                        indication = null,
                                        onClick = {
                                            avatarPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                    ),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(PineDeep)
                                        .border(2.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.sakuku_launcher_fg),
                                        contentDescription = "Avatar logo SakuKu",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = 1.62f
                                                scaleY = 1.62f
                                            },
                                    )
                                    if (avatarModel != null) {
                                        AsyncImage(
                                            model = avatarModel,
                                            contentDescription = "Foto profil",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(LimeAccent)
                                        .border(1.5.dp, PineDeep, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = "Ganti foto profil",
                                        tint = PineDeep,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnPineMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    StatusBadge(
                                        label = statusLabel,
                                        bgColor = if (state.isLoggedIn) LimeAccent else Color(0xFF0A261E),
                                        textColor = if (state.isLoggedIn) PineDeep else Color.White,
                                    )
                                }
                                if (avatarModel != null) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable(onClick = onResetAvatar)
                                            .padding(vertical = 2.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = OnPineMuted,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Pakai logo SakuKu",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = OnPineMuted,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                onClick = {
                                    nameDraft = state.prefs.displayName
                                    showEditNameDialog = true
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Ubah nama",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.15f)),
                        )

                        // Credit-card footer strip: Cloud status + compact actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (state.isLoggedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (state.isLoggedIn) LimeAccent else OnPineMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SakuKu Cloud",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.4.sp,
                                    ),
                                    color = Color.White,
                                )
                                Text(
                                    text = syncSubtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = OnPineMuted,
                                    maxLines = 1,
                                )
                            }

                            if (state.isLoggedIn) {
                                val syncInteraction = remember { MutableInteractionSource() }
                                val logoutInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !state.isSyncing,
                                    interactionSource = syncInteraction,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .pressScale(syncInteraction),
                                    shape = RoundedCornerShape(9999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LimeAccent,
                                        contentColor = PineDeep,
                                        disabledContainerColor = LimeAccent.copy(alpha = 0.65f),
                                        disabledContentColor = PineDeep,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (state.isSyncing) "..." else "Sinkron",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                IconButton(
                                    onClick = { showLogoutDialog = true },
                                    interactionSource = logoutInteraction,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .pressScale(logoutInteraction)
                                        .clip(CircleShape)
                                        .background(Color(0xFFBE123C)),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Keluar akun",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            } else {
                                val authInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onOpenAuth,
                                    interactionSource = authInteraction,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .pressScale(authInteraction),
                                    shape = RoundedCornerShape(9999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LimeAccent,
                                        contentColor = PineDeep,
                                    ),
                                ) {
                                    Text(
                                        text = "Masuk / Daftar",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Preferences Card
        item {
            SakuKuCard(
                cornerRadius = 18.dp,
                modifier = Modifier.staggeredEntrance(3),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Preferensi",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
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
                        isCurrency = true,
                        keyboardType = KeyboardType.Number,
                        onValueChange = { batasDraft = FormatUtils.cleanInputDigits(it) },
                    )

                    val savePrefsInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onSaveBudgetPreferences(kantongDraft, parsedBatasDraft) },
                        enabled = prefsChanged,
                        interactionSource = savePrefsInteraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .pressScale(savePrefsInteraction),
                        shape = RoundedCornerShape(9999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = ext.disabledBg,
                            disabledContentColor = ext.disabledFg,
                        ),
                    ) {
                        Text("Simpan Preferensi", style = MaterialTheme.typography.labelLarge)
                    }

                    HorizontalDivider(color = ext.border.copy(alpha = 0.6f))

                    SettingsSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Sembunyikan Saldo",
                        subtitle = "Tutup nominal di dalam aplikasi",
                        checked = state.prefs.hideBalance,
                        onCheckedChange = { onToggleHideBalance() },
                    )
                }
            }
        }

        // Account Security Card (logged-in accounts only)
        if (state.isLoggedIn) {
            item {
                SakuKuCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.staggeredEntrance(3),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Keamanan Akun",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = ext.accent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Password Akun",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Perbarui password masuk Anda",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = ext.textMuted,
                                )
                            }
                            TextButton(
                                onClick = {
                                    currentPassDraft = ""
                                    newPassDraft = ""
                                    confirmPassDraft = ""
                                    changePassError = null
                                    showChangePasswordDialog = true
                                },
                            ) {
                                Text("Ubah", color = ext.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                        HorizontalDivider(color = ext.border.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = ext.accent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Kode Pemulihan",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    StatusBadge(
                                        label = if (hasRecoveryCode) "Aktif" else "Belum Ada",
                                        bgColor = if (hasRecoveryCode) ext.incomeBg else ext.amberBg,
                                        textColor = if (hasRecoveryCode) ext.income else ext.amber,
                                    )
                                }
                                Text(
                                    text = "Untuk reset saat lupa password",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = ext.textMuted,
                                )
                            }
                            TextButton(
                                enabled = !isGeneratingCode,
                                onClick = {
                                    if (isGeneratingCode) return@TextButton
                                    isGeneratingCode = true
                                    onGenerateRecoveryCode(
                                        { code ->
                                            isGeneratingCode = false
                                            hasRecoveryCode = true
                                            generatedRecoveryCode = code
                                        },
                                        { isGeneratingCode = false },
                                    )
                                },
                            ) {
                                Text(
                                    text = if (hasRecoveryCode) "Buat Baru" else "Buat",
                                    color = ext.accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Notification Reader Card
        item {
            SakuKuCard(
                cornerRadius = 18.dp,
                modifier = Modifier.staggeredEntrance(4),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
                                tint = ext.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Pembaca Notifikasi",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        StatusBadge(
                            label = if (hasNotifPermission) "Aktif" else "Belum Diizinkan",
                            bgColor = if (hasNotifPermission) ext.incomeBg else ext.amberBg,
                            textColor = if (hasNotifPermission) ext.income else ext.amber,
                        )
                    }

                    Text(
                        text = "Catat otomatis dari notifikasi m-banking dan e-money. OTP dan promo selalu diabaikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                    )

                    if (!hasNotifPermission) {
                        val permInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                runCatching { context.startActivity(intent) }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "Buka Pengaturan > Akses Notifikasi secara manual di perangkat ini.",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            interactionSource = permInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .pressScale(permInteraction),
                            shape = RoundedCornerShape(9999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text("Buka Izin Akses Notifikasi", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    SettingsSwitchRow(
                        icon = null,
                        title = "Aktifkan Deteksi Otomatis",
                        subtitle = "Baca transaksi yang masuk ke notifikasi.",
                        checked = state.prefs.notifReaderEnabled,
                        onCheckedChange = onToggleNotifReader,
                    )

                    SettingsSwitchRow(
                        icon = null,
                        title = "Simpan Langsung ke Riwayat",
                        subtitle = "Matikan jika hanya ingin pengingat.",
                        checked = state.prefs.notifAutoSave,
                        enabled = state.prefs.notifReaderEnabled,
                        onCheckedChange = onToggleNotifAutoSave,
                    )

                    HorizontalDivider(color = ext.border.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAppWhitelist = !showAppWhitelist }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Aplikasi Dipantau (${state.prefs.allowedNotifApps.size}/${NotificationParser.appLabels.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (showAppWhitelist) "Tutup" else "Atur",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.accent,
                        )
                    }

                    AnimatedVisibility(visible = showAppWhitelist) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            NotificationParser.appLabels.forEach { (pkg, label) ->
                                val checked = pkg in state.prefs.allowedNotifApps
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleAllowedApp(pkg, !checked) }
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleAllowedApp(pkg, it) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = ext.accent,
                                            checkmarkColor = ext.onAccent,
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

        item {
            Text(
                text = "Dikembangkan oleh txtTitle",
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
            )
        }
    }

    LiquidAlert(
        visible = showLogoutDialog,
        title = "Keluar dari akun?",
        message = if (state.prefs.username.isNotBlank()) {
            "Akun @${state.prefs.username} akan keluar dari perangkat ini. Data yang sudah tersinkronisasi tetap aman."
        } else {
            "Anda akan keluar dari akun di perangkat ini. Anda bisa masuk kembali kapan saja."
        },
        confirm = "Ya, Keluar",
        cancel = "Batal",
        destructive = true,
        onConfirm = {
            showLogoutDialog = false
            onSignOut()
        },
        onDismiss = { showLogoutDialog = false },
    )

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Ubah Nama Tampilan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                ModernTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it.take(40) },
                    placeholder = "Nama Anda",
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Batal", color = ext.textMuted)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameDraft.trim().isNotEmpty()) {
                            onSaveDisplayName(nameDraft.trim())
                            showEditNameDialog = false
                        }
                    },
                    shape = RoundedCornerShape(9999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Simpan")
                }
            },
        )
    }

    if (showChangePasswordDialog) {
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Ubah Password",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModernTextField(
                        value = currentPassDraft,
                        onValueChange = {
                            currentPassDraft = it.take(72)
                            changePassError = null
                        },
                        placeholder = "Password saat ini",
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                        compact = true,
                    )
                    ModernTextField(
                        value = newPassDraft,
                        onValueChange = {
                            newPassDraft = it.take(72)
                            changePassError = null
                        },
                        placeholder = "Password baru (6-72 karakter)",
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                        compact = true,
                    )
                    ModernTextField(
                        value = confirmPassDraft,
                        onValueChange = {
                            confirmPassDraft = it.take(72)
                            changePassError = null
                        },
                        placeholder = "Konfirmasi password baru",
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                        compact = true,
                    )
                    if (changePassError != null) {
                        Text(
                            text = changePassError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.expense,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text("Batal", color = ext.textMuted)
                }
            },
            confirmButton = {
                Button(
                    enabled = !state.isSyncing,
                    onClick = {
                        val err = SecurityUtils.validateNewPassword(newPassDraft, confirmPassDraft)
                        when {
                            currentPassDraft.isEmpty() -> changePassError = "Password saat ini wajib diisi."
                            err != null -> changePassError = err
                            currentPassDraft == newPassDraft -> changePassError = "Password baru harus berbeda dari password saat ini."
                            else -> onChangePassword(
                                currentPassDraft,
                                newPassDraft,
                                { showChangePasswordDialog = false },
                                { msg -> changePassError = msg },
                            )
                        }
                    },
                    shape = RoundedCornerShape(9999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    generatedRecoveryCode?.let { code ->
        AlertDialog(
            onDismissRequest = { generatedRecoveryCode = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Kode Pemulihan Baru",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Kode ini hanya tampil sekali. Kode lama otomatis tidak berlaku lagi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ext.inputBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Kode Pemulihan SakuKu", code))
                            Toast.makeText(context, "Kode pemulihan disalin.", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(9999.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salin Kode", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { generatedRecoveryCode = null },
                    shape = RoundedCornerShape(9999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Tutup", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val ext = LocalSakuKuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ext.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = ext.textMuted,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        GlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            label = title,
            enabled = enabled,
        )
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val cn = ComponentName(context, PaymentNotificationListenerService::class.java)
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
    return flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString())
}
