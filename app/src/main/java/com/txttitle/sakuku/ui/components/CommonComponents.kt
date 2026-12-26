package com.txttitle.sakuku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Cottage
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallet
import com.txttitle.sakuku.materialglass.glass.GlassBackdrop
import com.txttitle.sakuku.materialglass.glass.LiquidAlert
import com.txttitle.sakuku.materialglass.glass.LiquidSheet
import com.txttitle.sakuku.materialglass.ui.GlassSegmented
import com.txttitle.sakuku.materialglass.ui.SmoothShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateDpAsState
import com.txttitle.sakuku.data.local.SyncState
import com.txttitle.sakuku.data.local.TransactionEntity
import com.txttitle.sakuku.data.local.TxSource
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.ModalSheetShape
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.PineSubtleDark
import com.txttitle.sakuku.ui.theme.PineSubtleLight
import com.txttitle.sakuku.ui.theme.SakuKuRadius
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import com.txttitle.sakuku.ui.theme.ThemeTransitionSpec

data class CategoryVisual(
    val icon: ImageVector,
    val bgLight: Color,
    val fgLight: Color,
    val bgDark: Color,
    val fgDark: Color,
)

fun categoryVisual(kategori: String): CategoryVisual = when (kategori) {
    "Makan & Minum" -> CategoryVisual(Icons.Rounded.LunchDining, Color(0xFFFFF1E6), Color(0xFFC2410C), Color(0xFF2B1A11), Color(0xFFFDBA74))
    "Transportasi" -> CategoryVisual(Icons.Rounded.DirectionsCar, Color(0xFFE0F2FE), Color(0xFF0369A1), Color(0xFF0E2332), Color(0xFF7DD3FC))
    "Tagihan" -> CategoryVisual(Icons.Rounded.Bolt, Color(0xFFFEF3C7), Color(0xFFB45309), Color(0xFF29200F), Color(0xFFFCD34D))
    "Belanja" -> CategoryVisual(Icons.Rounded.ShoppingBag, Color(0xFFEDE9FE), Color(0xFF6D28D9), Color(0xFF211932), Color(0xFFC4B5FD))
    "Kesehatan" -> CategoryVisual(Icons.Rounded.HealthAndSafety, Color(0xFFFFE4E6), Color(0xFFBE123C), Color(0xFF2B141B), Color(0xFFFDA4AF))
    "Pendidikan" -> CategoryVisual(Icons.AutoMirrored.Rounded.MenuBook, Color(0xFFDBEAFE), Color(0xFF1D4ED8), Color(0xFF111F36), Color(0xFF93C5FD))
    "Hiburan" -> CategoryVisual(Icons.Rounded.ConfirmationNumber, Color(0xFFFCE7F3), Color(0xFFBE185D), Color(0xFF2B1322), Color(0xFFF9A8D4))
    "Donasi & Sosial" -> CategoryVisual(Icons.Rounded.Favorite, Color(0xFFFFE4E6), Color(0xFFBE123C), Color(0xFF2B141A), Color(0xFFFDA4AF))
    "Cicilan & Utang" -> CategoryVisual(Icons.Rounded.CreditCard, Color(0xFFFEF3C7), Color(0xFF92400E), Color(0xFF261E0F), Color(0xFFFCD34D))
    "Perawatan" -> CategoryVisual(Icons.Rounded.Spa, Color(0xFFCCFBF1), Color(0xFF0F766E), Color(0xFF102826), Color(0xFF5EEAD4))
    "Rumah Tangga" -> CategoryVisual(Icons.Rounded.Cottage, Color(0xFFE6F0EB), Color(0xFF0B4635), Color(0xFF132620), Color(0xFF6EE7B7))
    "Transfer" -> CategoryVisual(Icons.Rounded.SyncAlt, Color(0xFFE0F2FE), Color(0xFF0369A1), Color(0xFF0E2332), Color(0xFF7DD3FC))
    "Gaji" -> CategoryVisual(Icons.Rounded.AccountBalanceWallet, Color(0xFFDCFCE7), Color(0xFF15803D), Color(0xFF10261A), Color(0xFF86EFAC))
    "Bonus" -> CategoryVisual(Icons.Rounded.CardGiftcard, Color(0xFFD1FAE5), Color(0xFF047857), Color(0xFF102620), Color(0xFF6EE7B7))
    "Bisnis & Usaha" -> CategoryVisual(Icons.Rounded.Storefront, Color(0xFFE6F0EB), Color(0xFF0B4635), Color(0xFF132620), Color(0xFF6EE7B7))
    "Freelance" -> CategoryVisual(Icons.Rounded.LaptopMac, Color(0xFFCFFAFE), Color(0xFF0E7490), Color(0xFF0E252C), Color(0xFF67E8F9))
    "Investasi" -> CategoryVisual(Icons.AutoMirrored.Rounded.TrendingUp, Color(0xFFDCFCE7), Color(0xFF15803D), Color(0xFF10261A), Color(0xFF86EFAC))
    "Hadiah & Transfer" -> CategoryVisual(Icons.Rounded.Savings, Color(0xFFCCFBF1), Color(0xFF0F766E), Color(0xFF102826), Color(0xFF5EEAD4))
    "Refund & Cashback" -> CategoryVisual(Icons.Rounded.CurrencyExchange, Color(0xFFCFFAFE), Color(0xFF0E7490), Color(0xFF0E252C), Color(0xFF67E8F9))
    else -> CategoryVisual(Icons.Rounded.GridView, Color(0xFFEEF2F0), Color(0xFF3F4D46), Color(0xFF1E2522), Color(0xFFCBD5CF))
}

fun categoryIcon(kategori: String): ImageVector = categoryVisual(kategori).icon

fun sourceLabel(source: String): String? = when (source) {
    TxSource.OCR -> "Struk"
    TxSource.VOICE -> "Suara"
    TxSource.WIDGET -> "Widget"
    TxSource.NOTIFICATION -> "Notif"
    else -> null
}

fun sourceIcon(source: String): ImageVector = when (source) {
    TxSource.OCR -> Icons.Rounded.DocumentScanner
    TxSource.VOICE -> Icons.Rounded.Mic
    TxSource.WIDGET -> Icons.Rounded.TouchApp
    TxSource.NOTIFICATION -> Icons.Rounded.NotificationsActive
    else -> Icons.Rounded.Wallet
}

@Composable
fun CategoryIconBox(
    kategori: String,
    size: Dp = 44.dp,
) {
    val ext = LocalSakuKuColors.current
    val vis = categoryVisual(kategori)
    val bg by animateColorAsState(
        targetValue = if (ext.isDark) vis.bgDark else vis.bgLight,
        animationSpec = ThemeTransitionSpec,
        label = "catIconBg",
    )
    val tint by animateColorAsState(
        targetValue = if (ext.isDark) vis.fgDark else vis.fgLight,
        animationSpec = ThemeTransitionSpec,
        label = "catIconTint",
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(0.6.dp, tint.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vis.icon,
            contentDescription = kategori,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
fun SakuKuCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    content: @Composable () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val shape = SmoothShape(cornerRadius)
    val cardColor = MaterialTheme.colorScheme.surface
    val borderBrush = Brush.verticalGradient(
        listOf(ext.cardBorderTop, ext.cardBorderBottom),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 5.dp,
                shape = shape,
                ambientColor = ext.shadowColor,
                spotColor = ext.shadowColor,
            )
            .clip(shape)
            .background(cardColor)
            .border(width = 0.85.dp, brush = borderBrush, shape = shape),
    ) {
        content()
    }
}

/**
 * Powered by material-glass GlassSegmented: lifting press-lens droplet on hold/drag
 * while keeping SakuKu's Pine, Lime, Income, and Expense semantic colors.
 */
@Composable
fun SlidingSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    activeBgColor: ((Int) -> Color)? = null,
    activeTextColor: ((Int) -> Color)? = null,
    height: Dp = 44.dp,
) {
    GlassSegmented(
        options = options,
        selected = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        height = height,
        activeBgColor = activeBgColor,
        activeTextColor = activeTextColor,
    )
}

@Composable
fun StatusBadge(
    label: String,
    bgColor: Color,
    textColor: Color,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(SakuKuRadius.Pill))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = textColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun TransactionRowCard(
    item: TransactionEntity,
    hideBalance: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSakuKuColors.current
    val isIncome = item.tipe == "PEMASUKAN"
    val amountColor = if (isIncome) ext.income else ext.expense
    val amountText = if (hideBalance) {
        if (isIncome) "+Rp ••••••" else "-Rp ••••••"
    } else {
        FormatUtils.formatSignedRp(item.nominal, item.tipe)
    }
    val srcTag = sourceLabel(item.source)

    val interactionSource = remember { MutableInteractionSource() }
    SakuKuCard(
        modifier = modifier
            .pressScale(interactionSource, pressedScale = 0.98f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        cornerRadius = 14.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIconBox(kategori = item.kategori)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.judul,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${item.kategori} • ${item.kantong}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (srcTag != null) {
                        StatusBadge(
                            label = srcTag,
                            bgColor = ext.infoBg,
                            textColor = ext.info,
                            icon = sourceIcon(item.source),
                        )
                    }
                    if (item.syncState == SyncState.PENDING_UPSERT) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(ext.amber),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = amountColor,
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = FormatUtils.formatDateShort(item.tanggalEpochMs),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = ext.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun PeriodFilterPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassPillSurface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(9999.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = "Pilih periode",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    prefix: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    isCurrency: Boolean = false,
    onDarkSurface: Boolean = false,
    compact: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val ext = LocalSakuKuColors.current
    var isFocused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val bgColor = if (onDarkSurface) Color.White.copy(alpha = 0.14f) else ext.inputBg
    val restingBorder = if (onDarkSurface) Color.White.copy(alpha = 0.18f) else ext.inputBorder
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused && onDarkSurface -> LimeAccent
            isFocused -> ext.accent
            else -> restingBorder
        },
        animationSpec = tween(durationMillis = 160),
        label = "inputFocusBorder",
    )
    val textColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val hintColor = if (onDarkSurface) Color.White.copy(alpha = 0.78f) else ext.textMuted
    val iconColor by animateColorAsState(
        targetValue = when {
            isFocused && onDarkSurface -> LimeAccent
            isFocused -> ext.accent
            else -> hintColor
        },
        animationSpec = tween(durationMillis = 160),
        label = "inputIconTint",
    )
    val shape = RoundedCornerShape(if (compact) 14.dp else 16.dp)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (onDarkSurface) Color.White.copy(alpha = 0.90f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(
                    min = when {
                        minLines > 1 -> 84.dp
                        compact -> 46.dp
                        else -> 54.dp
                    },
                )
                .clip(shape)
                .background(bgColor)
                .border(width = if (isFocused) 1.5.dp else 0.9.dp, color = borderColor, shape = shape)
                .padding(
                    horizontal = if (compact) 13.dp else 16.dp,
                    vertical = if (minLines > 1) 14.dp else if (compact) 8.dp else 10.dp,
                ),
            verticalAlignment = if (minLines > 1) Alignment.Top else Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            if (!prefix.isNullOrEmpty()) {
                Text(
                    text = prefix,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = hintColor,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = hintColor,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = textColor,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = if (isCurrency) TABULAR_NUMS else null,
                    ),
                    cursorBrush = SolidColor(if (onDarkSurface) LimeAccent else ext.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = when {
                        isPassword && !passwordVisible -> PasswordVisualTransformation()
                        isCurrency -> remember { RupiahVisualTransformation() }
                        else -> VisualTransformation.None
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused },
                )
            }
            when {
                isPassword -> {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Sembunyikan password" else "Tampilkan password",
                            tint = hintColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                trailingContent != null -> trailingContent()
            }
        }
    }
}

@Composable
fun ModernDropdownField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val ext = LocalSakuKuColors.current
    var expanded by remember { mutableStateOf(false) }
    val bgColor = ext.inputBg
    val restingBorder = ext.inputBorder
    val borderColor by animateColorAsState(
        targetValue = if (expanded) ext.accent else restingBorder,
        animationSpec = tween(durationMillis = 160),
        label = "dropdownBorder",
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "dropdownArrow",
    )
    val shape = RoundedCornerShape(if (compact) 14.dp else 16.dp)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (compact) 46.dp else 54.dp)
                    .clip(shape)
                    .background(bgColor)
                    .border(width = if (expanded) 1.5.dp else 0.9.dp, color = borderColor, shape = shape)
                    .clickable { expanded = true }
                    .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 10.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selected,
                    style = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge).copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Buka pilihan $label",
                    tint = ext.textMuted,
                    modifier = Modifier
                        .size(if (compact) 18.dp else 22.dp)
                        .graphicsLayer { rotationZ = arrowRotation },
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (option == selected) ext.accent else MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "budgetProgress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(9999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(height)
                .clip(RoundedCornerShape(9999.dp))
                .background(color),
        )
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
) {
    val ext = LocalSakuKuColors.current
    SakuKuCard(cornerRadius = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = ext.textMuted,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(SakuKuRadius.Lg),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun ErrorBannerCard(
    title: String = "Sinkronisasi tertunda",
    message: String,
    onRetry: () -> Unit,
    pendingCount: Int = 0,
) {
    val ext = LocalSakuKuColors.current
    val compactLabel = when {
        pendingCount > 0 -> "$pendingCount catatan belum tersinkron"
        message.isNotBlank() -> message
        else -> title
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ext.expenseBg)
            .border(0.8.dp, ext.expense.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = ext.expense,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = compactLabel,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(9999.dp))
                .background(if (ext.isDark) Color(0xFFBE123C) else ext.expense)
                .clickable(onClick = onRetry)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Ulangi",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LoadingSkeletonCard() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(3) {
            SakuKuCard(cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.35f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
        }
    }
}

@Composable
fun DeleteConfirmDialog(
    judul: String,
    formattedAmount: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    visible: Boolean = true,
) {
    LiquidAlert(
        visible = visible,
        title = "Hapus transaksi ini?",
        message = "Catatan \"$judul ($formattedAmount)\" akan dihapus dari riwayat dan saldo akan dihitung ulang.",
        confirm = "Ya, Hapus",
        cancel = "Batal",
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
fun PeriodPickerSheet(
    visible: Boolean,
    backdrop: GlassBackdrop,
    options: List<PeriodOption>,
    selected: PeriodOption,
    onSelect: (PeriodOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val sheetDetent = (0.20f + options.size * 0.068f).coerceIn(0.27f, 0.72f)
    LiquidSheet(
        visible = visible,
        onDismiss = onDismiss,
        backdrop = backdrop,
        title = "Pilih Periode Laporan",
        initialDetent = sheetDetent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            options.forEach { option ->
                val isSelected = option.key == selected.key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(SmoothShape(14.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) ext.accent.copy(alpha = 0.45f) else Color.Transparent,
                            shape = SmoothShape(14.dp),
                        )
                        .clickable {
                            onSelect(option)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Terpilih",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}
