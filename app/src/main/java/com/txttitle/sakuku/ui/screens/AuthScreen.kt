package com.txttitle.sakuku.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txttitle.sakuku.R
import com.txttitle.sakuku.ui.components.ModernTextField
import com.txttitle.sakuku.ui.components.pressScale
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.OnPineMuted
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary

@Composable
fun AuthScreen(
    isLoading: Boolean,
    onSignIn: (String, String, (String) -> Unit) -> Unit,
    onSignUp: (String, String, String, (String) -> Unit, (String) -> Unit) -> Unit,
    onContinueGuest: () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    var isRegister by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    val heroBrush = if (ext.isDark) {
        Brush.verticalGradient(listOf(Color(0xFF07231B), PinePrimary, Color(0xFF135C46)))
    } else {
        Brush.verticalGradient(listOf(PineDeep, PinePrimary, Color(0xFF1B775C)))
    }
    val primaryInteraction = remember { MutableInteractionSource() }
    val guestInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(heroBrush),
    ) {
        // Subtle geometric decorative arcs inside hero header (brand identity motif)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),
        ) {
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.92f, size.height * 0.18f),
            )
            drawCircle(
                color = LimeAccent.copy(alpha = 0.09f),
                radius = size.width * 0.24f,
                center = Offset(size.width * 0.10f, size.height * 0.65f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.width * 0.16f,
                center = Offset(size.width * 0.72f, size.height * 0.72f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        ) {
            // Top Brand Hero Header (Asana-inspired split)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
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
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                        ),
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                AnimatedContent(
                    targetState = isRegister,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically { it / 4 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically { -it / 4 })
                    },
                    label = "authHeroCopy",
                ) { registering ->
                    Column {
                        Text(
                            text = if (registering) {
                                "Buat akun dan catat\nkeuangan lebih rapi."
                            } else {
                                "Masuk untuk pantau\nkeuangan setiap hari."
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 27.sp,
                                lineHeight = 34.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Semua catatan dan ringkasanmu tersimpan aman dan siap diakses kapan saja.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnPineMuted,
                        )
                    }
                }
            }

            // Elevated Rounded-Top Form Sheet (fills cleanly to bottom edge on all screen sizes)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (isRegister) "Daftar Akun" else "Masuk",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isRegister) "Sudah punya akun? " else "Belum punya akun? ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.textMuted,
                        )
                        Text(
                            text = if (isRegister) "Masuk" else "Daftar",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (ext.isDark) LimeAccent else PinePrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    isRegister = !isRegister
                                    errorMsg = null
                                    infoMsg = null
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    AnimatedVisibility(visible = isRegister) {
                        Column {
                            ModernTextField(
                                value = displayName,
                                onValueChange = {
                                    displayName = it.take(40)
                                    errorMsg = null
                                },
                                placeholder = "Nama lengkap Anda",
                                leadingIcon = Icons.Rounded.Person,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    ModernTextField(
                        value = email,
                        onValueChange = {
                            email = it.trim().take(100)
                            errorMsg = null
                        },
                        placeholder = "Alamat email",
                        leadingIcon = Icons.Rounded.Email,
                        keyboardType = KeyboardType.Email,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ModernTextField(
                        value = password,
                        onValueChange = {
                            password = it.take(64)
                            errorMsg = null
                        },
                        placeholder = "Password (minimal 6 karakter)",
                        leadingIcon = Icons.Rounded.Lock,
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                    )

                    AnimatedVisibility(visible = errorMsg != null) {
                        errorMsg?.let { msg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp)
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
                                    .padding(top = 14.dp)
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

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            errorMsg = null
                            infoMsg = null
                            val emailOk = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
                            when {
                                isRegister && displayName.isBlank() ->
                                    errorMsg = "Nama lengkap wajib diisi."
                                !emailOk ->
                                    errorMsg = "Format email belum valid. Periksa kembali."
                                password.length < 6 ->
                                    errorMsg = "Password minimal 6 karakter."
                                isRegister ->
                                    onSignUp(displayName, email, password, { msg -> infoMsg = msg }, { err -> errorMsg = err })
                                else ->
                                    onSignIn(email, password) { err -> errorMsg = err }
                            }
                        },
                        enabled = !isLoading,
                        interactionSource = primaryInteraction,
                        shape = RoundedCornerShape(9999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ext.isDark) LimeAccent else PinePrimary,
                            contentColor = if (ext.isDark) PineDeep else Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .pressScale(primaryInteraction),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = if (ext.isDark) PineDeep else Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text(
                                text = if (isRegister) "Buat Akun" else "Masuk",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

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

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        onClick = onContinueGuest,
                        interactionSource = guestInteraction,
                        shape = RoundedCornerShape(9999.dp),
                        color = if (ext.isDark) Color(0xFF1A2520) else Color(0xFFF0F3F1),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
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

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Dikembangkan oleh txtTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
