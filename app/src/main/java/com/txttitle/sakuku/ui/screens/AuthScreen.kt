package com.txttitle.sakuku.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txttitle.sakuku.R
import com.txttitle.sakuku.data.repository.SakuKuRepository
import com.txttitle.sakuku.data.security.SecurityUtils
import com.txttitle.sakuku.ui.components.ModernTextField
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.OnPineMuted
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary

private enum class AuthMode {
    LOGIN,
    REGISTER,
    CHANGE_PASSWORD,
    FORGOT_PASSWORD,
}

@Composable
fun AuthScreen(
    isLoading: Boolean,
    onSignIn: (String, String, (String) -> Unit) -> Unit,
    onSignUp: (String, String, String, (String, String?) -> Unit, (String) -> Unit) -> Unit,
    onEnterApp: () -> Unit,
    onChangePassword: (String, String, String, (String) -> Unit, (String) -> Unit) -> Unit,
    onResetPassword: (String, String, String, (String) -> Unit, (String) -> Unit) -> Unit,
    onContinueGuest: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalSakuKuColors.current
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var recoveryCode by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var issuedRecoveryCode by rememberSaveable { mutableStateOf<String?>(null) }

    val heroBrush = if (ext.isDark) {
        Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF07231A), PineDeep))
    } else {
        Brush.verticalGradient(listOf(PineDeep, PinePrimary, Color(0xFF1B775C)))
    }
    val primaryInteraction = remember { MutableInteractionSource() }
    val guestInteraction = remember { MutableInteractionSource() }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val heroPadV by animateDpAsState(
        targetValue = if (imeVisible) 10.dp else 22.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "authHeroPadV",
    )
    val sheetPadV by animateDpAsState(
        targetValue = if (imeVisible) 16.dp else 24.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "authSheetPadV",
    )
    val fieldGap by animateDpAsState(
        targetValue = if (imeVisible) 10.dp else 12.dp,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "authFieldGap",
    )

    fun switchMode(next: AuthMode, keepInfo: Boolean = false) {
        mode = next
        errorMsg = null
        if (!keepInfo) infoMsg = null
        password = ""
        newPassword = ""
        confirmPassword = ""
        recoveryCode = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(heroBrush),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
        ) {
            drawCircle(
                color = Color.White.copy(alpha = if (ext.isDark) 0.04f else 0.06f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.92f, size.height * 0.18f),
            )
            drawCircle(
                color = LimeAccent.copy(alpha = if (ext.isDark) 0.06f else 0.09f),
                radius = size.width * 0.24f,
                center = Offset(size.width * 0.10f, size.height * 0.65f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = heroPadV),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(if (imeVisible) 34.dp else 42.dp)
                            .clip(RoundedCornerShape(if (imeVisible) 10.dp else 13.dp))
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.sakuku_launcher_fg),
                            contentDescription = "Logo SakuKu",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 1.62f
                                    scaleY = 1.62f
                                },
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "SakuKu",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (imeVisible) 19.sp else 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                        ),
                        color = Color.White,
                    )
                }

                AnimatedVisibility(
                    visible = !imeVisible,
                    enter = fadeIn(tween(200)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(200, easing = FastOutSlowInEasing)),
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(18.dp))

                        AnimatedContent(
                            targetState = mode,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInVertically { it / 4 }) togetherWith
                                    (fadeOut(tween(130)) + slideOutVertically { -it / 4 })
                            },
                            label = "authHeroCopy",
                        ) { m ->
                            Column {
                                Text(
                                    text = when (m) {
                                        AuthMode.REGISTER -> "Buat akun dengan\nusername dan password."
                                        AuthMode.CHANGE_PASSWORD -> "Perbarui password\nakun SakuKu Anda."
                                        AuthMode.FORGOT_PASSWORD -> "Pulihkan akses\ndengan kode pemulihan."
                                        AuthMode.LOGIN -> "Masuk untuk pantau\nkeuangan setiap hari."
                                    },
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        lineHeight = 31.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when (m) {
                                        AuthMode.FORGOT_PASSWORD -> "Reset password hanya dapat dilakukan dengan kode pemulihan yang pernah disimpan."
                                        AuthMode.CHANGE_PASSWORD -> "Masukkan password lama untuk memastikan kepemilikan akun."
                                        else -> "Cepat, praktis, dan tersinkronisasi aman tanpa perlu konfirmasi email."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnPineMuted,
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(
                    topStart = if (imeVisible) 24.dp else 32.dp,
                    topEnd = if (imeVisible) 24.dp else 32.dp,
                ),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = sheetPadV)
                        .animateContentSize(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = when (mode) {
                            AuthMode.LOGIN -> "Masuk"
                            AuthMode.REGISTER -> "Daftar Akun"
                            AuthMode.CHANGE_PASSWORD -> "Ganti Password"
                            AuthMode.FORGOT_PASSWORD -> "Lupa Password"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (mode) {
                            AuthMode.LOGIN -> {
                                Text("Belum punya akun? ", style = MaterialTheme.typography.bodyMedium, color = ext.textMuted)
                                Text(
                                    text = "Daftar",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ext.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = !isLoading) { switchMode(AuthMode.REGISTER) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                            AuthMode.REGISTER -> {
                                Text("Sudah punya akun? ", style = MaterialTheme.typography.bodyMedium, color = ext.textMuted)
                                Text(
                                    text = "Masuk",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ext.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = !isLoading) { switchMode(AuthMode.LOGIN) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                            AuthMode.CHANGE_PASSWORD, AuthMode.FORGOT_PASSWORD -> {
                                Text(
                                    text = "Kembali ke Masuk",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ext.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = !isLoading) { switchMode(AuthMode.LOGIN) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    if (mode == AuthMode.FORGOT_PASSWORD) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Masukkan kode pemulihan yang tampil saat mendaftar atau dibuat di menu Akun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(modifier = Modifier.height(if (imeVisible) 14.dp else 20.dp))

                    AnimatedVisibility(visible = mode == AuthMode.REGISTER) {
                        Column {
                            ModernTextField(
                                value = displayName,
                                onValueChange = {
                                    displayName = it.take(40)
                                    errorMsg = null
                                },
                                placeholder = "Nama panggilan / tampilan",
                                leadingIcon = Icons.Rounded.Badge,
                                compact = imeVisible,
                            )
                            Spacer(modifier = Modifier.height(fieldGap))
                        }
                    }

                    ModernTextField(
                        value = username,
                        onValueChange = { raw ->
                            username = raw.lowercase(java.util.Locale.ROOT).filter { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '_' }.take(24)
                            errorMsg = null
                        },
                        placeholder = "Username (contoh: budi.santoso)",
                        leadingIcon = Icons.Rounded.AlternateEmail,
                        keyboardType = KeyboardType.Ascii,
                        compact = imeVisible,
                    )

                    Spacer(modifier = Modifier.height(fieldGap))

                    if (mode == AuthMode.FORGOT_PASSWORD) {
                        ModernTextField(
                            value = recoveryCode,
                            onValueChange = { raw ->
                                recoveryCode = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(20)
                                errorMsg = null
                            },
                            placeholder = "Kode pemulihan (SKK-XXXX-XXXX-XXXX)",
                            leadingIcon = Icons.Rounded.Key,
                            keyboardType = KeyboardType.Ascii,
                            compact = imeVisible,
                        )
                        Spacer(modifier = Modifier.height(fieldGap))
                    } else {
                        ModernTextField(
                            value = password,
                            onValueChange = {
                                password = it.take(72)
                                errorMsg = null
                            },
                            placeholder = if (mode == AuthMode.CHANGE_PASSWORD) {
                                "Password lama"
                            } else {
                                "Password (minimal 6 karakter)"
                            },
                            leadingIcon = Icons.Rounded.Lock,
                            keyboardType = KeyboardType.Password,
                            isPassword = true,
                            compact = imeVisible,
                        )
                    }

                    if (mode == AuthMode.LOGIN) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Lupa password?",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ext.textMuted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { switchMode(AuthMode.FORGOT_PASSWORD) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                            Text(
                                text = "Ganti password",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = ext.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { switchMode(AuthMode.CHANGE_PASSWORD) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                        }
                    }

                    if (mode == AuthMode.CHANGE_PASSWORD || mode == AuthMode.FORGOT_PASSWORD) {
                        if (mode == AuthMode.CHANGE_PASSWORD) Spacer(modifier = Modifier.height(fieldGap))
                        ModernTextField(
                            value = newPassword,
                            onValueChange = {
                                newPassword = it.take(72)
                                errorMsg = null
                            },
                            placeholder = "Password baru (minimal 6 karakter)",
                            leadingIcon = Icons.Rounded.Lock,
                            keyboardType = KeyboardType.Password,
                            isPassword = true,
                            compact = imeVisible,
                        )
                        Spacer(modifier = Modifier.height(fieldGap))
                        ModernTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it.take(72)
                                errorMsg = null
                            },
                            placeholder = "Konfirmasi password baru",
                            leadingIcon = Icons.Rounded.Lock,
                            keyboardType = KeyboardType.Password,
                            isPassword = true,
                            compact = imeVisible,
                        )
                    }

                    AnimatedVisibility(visible = errorMsg != null) {
                        errorMsg?.let { msg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.expenseBg)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = ext.expense,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = ext.expense,
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = infoMsg != null) {
                        infoMsg?.let { msg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.incomeBg)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ext.income,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = ext.income,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (imeVisible) 14.dp else 18.dp))

                    Button(
                        onClick = {
                            errorMsg = null
                            infoMsg = null
                            val cleanUser = username.trim().lowercase()
                            when (mode) {
                                AuthMode.LOGIN -> when {
                                    !SakuKuRepository.USERNAME_REGEX.matches(cleanUser) ->
                                        errorMsg = "Username 3 sampai 24 karakter (huruf, angka, titik, atau _)."
                                    password.length < 6 ->
                                        errorMsg = "Password minimal 6 karakter."
                                    else -> onSignIn(cleanUser, password) { err -> errorMsg = err }
                                }
                                AuthMode.REGISTER -> when {
                                    displayName.isBlank() ->
                                        errorMsg = "Nama tampilan wajib diisi."
                                    !SakuKuRepository.USERNAME_REGEX.matches(cleanUser) ->
                                        errorMsg = "Username 3 sampai 24 karakter (huruf, angka, titik, atau _)."
                                    password.length !in 6..72 ->
                                        errorMsg = "Password harus 6 sampai 72 karakter."
                                    else -> onSignUp(
                                        displayName.trim(),
                                        cleanUser,
                                        password,
                                        { msg, recCode ->
                                            if (recCode != null) {
                                                issuedRecoveryCode = recCode
                                            } else {
                                                infoMsg = msg
                                            }
                                        },
                                        { err -> errorMsg = err },
                                    )
                                }
                                AuthMode.CHANGE_PASSWORD -> {
                                    val passErr = SecurityUtils.validateNewPassword(newPassword, confirmPassword)
                                    when {
                                        !SakuKuRepository.USERNAME_REGEX.matches(cleanUser) ->
                                            errorMsg = "Username 3 sampai 24 karakter (huruf, angka, titik, atau _)."
                                        password.isEmpty() ->
                                            errorMsg = "Password lama wajib diisi."
                                        passErr != null -> errorMsg = passErr
                                        password == newPassword ->
                                            errorMsg = "Password baru harus berbeda dari password lama."
                                        else -> onChangePassword(
                                            cleanUser,
                                            password,
                                            newPassword,
                                            { okMsg ->
                                                infoMsg = okMsg
                                                switchMode(AuthMode.LOGIN, keepInfo = true)
                                            },
                                            { err -> errorMsg = err },
                                        )
                                    }
                                }
                                AuthMode.FORGOT_PASSWORD -> {
                                    val passErr = SecurityUtils.validateNewPassword(newPassword, confirmPassword)
                                    when {
                                        !SakuKuRepository.USERNAME_REGEX.matches(cleanUser) ->
                                            errorMsg = "Username 3 sampai 24 karakter (huruf, angka, titik, atau _)."
                                        !SecurityUtils.isValidRecoveryCodeFormat(recoveryCode) ->
                                            errorMsg = "Format kode pemulihan tidak valid (SKK-XXXX-XXXX-XXXX)."
                                        passErr != null -> errorMsg = passErr
                                        else -> onResetPassword(
                                            cleanUser,
                                            recoveryCode,
                                            newPassword,
                                            { okMsg ->
                                                infoMsg = okMsg
                                                switchMode(AuthMode.LOGIN, keepInfo = true)
                                            },
                                            { err -> errorMsg = err },
                                        )
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        interactionSource = primaryInteraction,
                        shape = RoundedCornerShape(9999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.80f),
                            disabledContentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .pressScale(primaryInteraction),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text(
                                text = when (mode) {
                                    AuthMode.LOGIN -> "Masuk"
                                    AuthMode.REGISTER -> "Buat Akun"
                                    AuthMode.CHANGE_PASSWORD -> "Simpan Password Baru"
                                    AuthMode.FORGOT_PASSWORD -> "Atur Ulang Password"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }

                    if (mode == AuthMode.LOGIN || mode == AuthMode.REGISTER) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = ext.border)
                            Text(
                                text = "Atau",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = ext.border)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            onClick = onContinueGuest,
                            enabled = !isLoading,
                            interactionSource = guestInteraction,
                            shape = RoundedCornerShape(9999.dp),
                            color = ext.inputBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .pressScale(guestInteraction),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Lanjutkan Tanpa Akun",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Dikembangkan oleh txtTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    issuedRecoveryCode?.let { code ->
        AlertDialog(
            onDismissRequest = {},
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Simpan Kode Pemulihan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Kode ini hanya tampil sekali. Gunakan untuk mengatur ulang password jika Anda lupa.",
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
                    onClick = {
                        issuedRecoveryCode = null
                        onEnterApp()
                    },
                    shape = RoundedCornerShape(9999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Saya Sudah Simpan", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
