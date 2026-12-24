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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallet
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
import dev.chrisbanes.haze.HazeState

fun categoryIcon(kategori: String): ImageVector = when (kategori) {
    "Makan & Minum" -> Icons.Rounded.Restaurant
    "Transportasi" -> Icons.Rounded.DirectionsCar
    "Tagihan" -> Icons.AutoMirrored.Rounded.ReceiptLong
    "Belanja" -> Icons.Rounded.ShoppingBag
    "Kesehatan" -> Icons.Rounded.MedicalServices
    "Gaji" -> Icons.Rounded.Payments
    "Bonus" -> Icons.Rounded.CardGiftcard
    else -> Icons.Rounded.Category
}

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
    val bg = if (ext.isDark) PineSubtleDark else PineSubtleLight
    val tint = if (ext.isDark) MaterialTheme.colorScheme.primary else PinePrimary
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(SakuKuRadius.Lg))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = categoryIcon(kategori),
            contentDescription = kategori,
            tint = tint,
            modifier = Modifier.size(22.dp),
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
    val shape = RoundedCornerShape(cornerRadius)
    val cardColor = if (ext.isDark) Color(0xFF141F1A) else Color.White
    val borderBrush = if (ext.isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.24f)),
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.025f), Color.Black.copy(alpha = 0.055f)),
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (ext.isDark) 6.dp else 5.dp,
                shape = shape,
                ambientColor = if (ext.isDark) Color.Black.copy(alpha = 0.50f) else PineDeep.copy(alpha = 0.07f),
                spotColor = if (ext.isDark) Color.Black.copy(alpha = 0.50f) else PineDeep.copy(alpha = 0.08f),
            )
            .clip(shape)
            .background(cardColor)
            .border(width = 0.6.dp, brush = borderBrush, shape = shape),
    ) {
        content()
    }
}

/**
 * Spring-animated sliding segmented control with centered typography and zero touch overlay.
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
    val ext = LocalSakuKuColors.current
    val resolvedBg: (Int) -> Color = activeBgColor ?: { if (ext.isDark) PinePrimary else Color.White }
    val resolvedText: (Int) -> Color = activeTextColor ?: { if (ext.isDark) LimeAccent else PinePrimary }
    val trackShape = RoundedCornerShape(14.dp)
    val pillShape = RoundedCornerShape(11.dp)
    val trackBg = if (ext.isDark) Color(0xFF19241F) else Color(0xFFEDF1EE)
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(trackShape)
            .background(trackBg)
            .padding(4.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            val slotWidth = maxWidth / options.size.coerceAtLeast(1)
            val offsetX by animateDpAsState(
                targetValue = slotWidth * safeIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "segmentSlideX",
            )
            val pillBg by animateColorAsState(
                targetValue = resolvedBg(safeIndex),
                animationSpec = tween(durationMillis = 180),
                label = "segmentBgColor",
            )

            // Sliding elevated 3D pill
            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 3.dp,
                        shape = pillShape,
                        ambientColor = Color.Black.copy(alpha = if (ext.isDark) 0.35f else 0.08f),
                        spotColor = Color.Black.copy(alpha = if (ext.isDark) 0.35f else 0.08f),
                    )
                    .clip(pillShape)
                    .background(pillBg),
            )

            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                options.forEachIndexed { idx, label ->
                    val isSelected = idx == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) resolvedText(idx) else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 160),
                        label = "segmentText",
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pressScale(interactionSource, pressedScale = 0.96f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelect(idx) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                lineHeight = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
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
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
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
    hazeState: HazeState? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassPillSurface(
        hazeState = hazeState,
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
    onDarkSurface: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val ext = LocalSakuKuColors.current
    var isFocused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val bgColor = when {
        onDarkSurface -> Color.White.copy(alpha = 0.14f)
        ext.isDark -> Color(0xFF1A2520)
        else -> Color(0xFFF0F3F1)
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused && onDarkSurface -> LimeAccent
            isFocused -> if (ext.isDark) LimeAccent else PinePrimary
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 160),
        label = "inputFocusBorder",
    )
    val textColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val hintColor = if (onDarkSurface) Color.White.copy(alpha = 0.65f) else ext.textMuted
    val iconColor by animateColorAsState(
        targetValue = when {
            isFocused && onDarkSurface -> LimeAccent
            isFocused -> if (ext.isDark) LimeAccent else PinePrimary
            else -> hintColor
        },
        animationSpec = tween(durationMillis = 160),
        label = "inputIconTint",
    )
    val shape = RoundedCornerShape(16.dp)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (onDarkSurface) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (minLines > 1) 84.dp else 54.dp)
                .clip(shape)
                .background(bgColor)
                .border(width = 1.5.dp, color = borderColor, shape = shape)
                .padding(horizontal = 16.dp, vertical = if (minLines > 1) 14.dp else 10.dp),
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
                    ),
                    cursorBrush = SolidColor(if (onDarkSurface || ext.isDark) LimeAccent else PinePrimary),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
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
                        modifier = Modifier.size(32.dp),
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
) {
    val ext = LocalSakuKuColors.current
    var expanded by remember { mutableStateOf(false) }
    val bgColor = if (ext.isDark) Color(0xFF1A2520) else Color(0xFFF0F3F1)
    val borderColor by animateColorAsState(
        targetValue = if (expanded) (if (ext.isDark) LimeAccent else PinePrimary) else Color.Transparent,
        animationSpec = tween(durationMillis = 160),
        label = "dropdownBorder",
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "dropdownArrow",
    )
    val shape = RoundedCornerShape(16.dp)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(shape)
                    .background(bgColor)
                    .border(width = 1.5.dp, color = borderColor, shape = shape)
                    .clickable { expanded = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selected,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Buka pilihan $label",
                    tint = ext.textMuted,
                    modifier = Modifier.graphicsLayer { rotationZ = arrowRotation },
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
                                color = if (option == selected) {
                                    if (ext.isDark) LimeAccent else PinePrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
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
                        containerColor = PinePrimary,
                        contentColor = Color.White,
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
    title: String = "Gagal sinkronisasi",
    message: String,
    onRetry: () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ext.expenseBg,
        border = BorderStroke(1.dp, ext.expense.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = ext.expense,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ext.expense,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.expense,
                    contentColor = Color.White,
                ),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text("Coba Lagi", style = MaterialTheme.typography.labelMedium)
            }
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
) {
    val ext = LocalSakuKuColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Hapus transaksi ini?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Text(
                text = "Catatan \"$judul ($formattedAmount)\" akan dihapus dari riwayat dan saldo akan dihitung ulang.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ext.borderControl),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text("Batal", color = MaterialTheme.colorScheme.onSurface)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.expense,
                    contentColor = Color.White,
                ),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text("Ya, Hapus")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodPickerSheet(
    options: List<PeriodOption>,
    selected: PeriodOption,
    onSelect: (PeriodOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalSakuKuColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ModalSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Pilih Periode Laporan",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            options.forEach { option ->
                val isSelected = option.key == selected.key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) PinePrimary.copy(alpha = 0.25f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable {
                            onSelect(option)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 44.dp),
            ) {
                Text("Tutup", color = ext.textMuted)
            }
        }
    }
}
