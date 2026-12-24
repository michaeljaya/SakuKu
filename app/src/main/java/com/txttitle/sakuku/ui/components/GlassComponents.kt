package com.txttitle.sakuku.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PineMid
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

data class NavDockItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isAccentCenter: Boolean = false,
)

// Glass dose cap: frosted blur strictly on floating functional chrome
// (bottom capsule dock and period filter pill). Content cards remain solid with subtle 3D elevation.
@Composable
fun GlassSlidingNavBar(
    items: List<NavDockItem>,
    selectedIndex: Int,
    hazeState: HazeState?,
    onSelect: (NavDockItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSakuKuColors.current
    val capsuleShape = RoundedCornerShape(9999.dp)
    val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null
    val containerColor = when {
        useBlur -> if (ext.isDark) Color(0xBA101814) else Color(0xCCFFFFFF)
        ext.isDark -> Color(0xF6131C18)
        else -> Color(0xFAFFFFFF)
    }
    val borderBrush = if (ext.isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.08f)),
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.90f), PineDeep.copy(alpha = 0.04f), Color.White.copy(alpha = 0.65f)),
        )
    }
    val indicatorColor = if (ext.isDark) {
        Color.White.copy(alpha = 0.13f)
    } else {
        PinePrimary.copy(alpha = 0.09f)
    }
    val blurStyle = remember {
        HazeBlurStyle {
            blurRadius(22.dp)
        }
    }

    val centerIndex = items.indexOfFirst { it.isAccentCenter }.takeIf { it >= 0 } ?: 2
    val isCenterActive = selectedIndex == centerIndex
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (isCenterActive) 0f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "navIndicatorAlpha",
    )
    val lastOuterSlot = remember(selectedIndex) {
        if (selectedIndex in items.indices && selectedIndex != centerIndex) selectedIndex else 0
    }
    val targetSlot = if (selectedIndex in items.indices && selectedIndex != centerIndex) selectedIndex else lastOuterSlot

    // Outer box (76.dp tall) gives breathing space for the elevated 54.dp center '+' FAB without clipping
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Glass capsule bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.shadow(
                            elevation = 16.dp,
                            shape = capsuleShape,
                            ambientColor = PineDeep.copy(alpha = if (ext.isDark) 0.45f else 0.14f),
                            spotColor = PineDeep.copy(alpha = if (ext.isDark) 0.45f else 0.14f),
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(capsuleShape)
                .then(
                    if (useBlur) {
                        Modifier.hazeBlur(
                            input = HazeInput.Sources(hazeState),
                            style = blurStyle,
                        )
                    } else {
                        Modifier
                    },
                )
                .background(containerColor)
                .border(width = 0.75.dp, brush = borderBrush, shape = capsuleShape)
                .padding(horizontal = 6.dp, vertical = 5.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val slotWidth = maxWidth / items.size.coerceAtLeast(1)
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * targetSlot,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "navSlideOffset",
                )

                // Clean sliding capsule strictly for outer tabs (never hugs/clips the center '+' FAB)
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                        .graphicsLayer { alpha = indicatorAlpha }
                        .clip(capsuleShape)
                        .background(indicatorColor),
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { idx, item ->
                        if (item.isAccentCenter) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val isSelected = idx == selectedIndex
                            val activeTint = if (ext.isDark) LimeAccent else PinePrimary
                            val idleTint = if (ext.isDark) Color.White.copy(alpha = 0.62f) else ext.textMuted
                            val tint by animateColorAsState(
                                targetValue = if (isSelected) activeTint else idleTint,
                                animationSpec = tween(durationMillis = 170),
                                label = "navTint",
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.12f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                                label = "navIconScale",
                            )
                            val interactionSource = remember { MutableInteractionSource() }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(capsuleShape)
                                    .pressScale(interactionSource, pressedScale = 0.92f)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = { onSelect(item) },
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = tint,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Raised, larger iconic center '+' FAB with soft 3D depth (zero ripple overlay)
        val centerItem = items.getOrNull(centerIndex)
        if (centerItem != null) {
            val centerInteraction = remember { MutableInteractionSource() }
            val fabFg by animateColorAsState(
                targetValue = if (isCenterActive) LimeAccent else PineDeep,
                animationSpec = tween(durationMillis = 180),
                label = "fabFg",
            )
            val fabRotation by animateFloatAsState(
                targetValue = if (isCenterActive) 45f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "fabRotation",
            )
            val fabBrush = if (isCenterActive) {
                Brush.verticalGradient(listOf(PineMid, PineDeep))
            } else {
                Brush.verticalGradient(listOf(Color(0xFFCCF878), LimeAccent))
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(56.dp)
                    .pressScale(centerInteraction, pressedScale = 0.90f)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = if (isCenterActive) PineDeep.copy(alpha = 0.35f) else LimeAccent.copy(alpha = 0.40f),
                        spotColor = if (isCenterActive) PineDeep.copy(alpha = 0.35f) else LimeAccent.copy(alpha = 0.40f),
                    )
                    .clip(CircleShape)
                    .background(fabBrush)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                        ),
                        shape = CircleShape,
                    )
                    .clickable(
                        interactionSource = centerInteraction,
                        indication = null,
                        onClick = { onSelect(centerItem) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = centerItem.icon,
                    contentDescription = centerItem.label,
                    tint = fabFg,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { rotationZ = fabRotation },
                )
            }
        }
    }
}

@Composable
fun GlassPillSurface(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val shape = RoundedCornerShape(9999.dp)
    val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null
    val fill = if (useBlur) ext.glassPillFill.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surface
    val blurStyle = remember {
        HazeBlurStyle {
            blurRadius(14.dp)
        }
    }

    Surface(
        modifier = modifier
            .then(
                if (useBlur) {
                    Modifier
                        .clip(shape)
                        .hazeBlur(
                            input = HazeInput.Sources(hazeState),
                            style = blurStyle,
                        )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = fill,
        border = BorderStroke(
            width = 0.6.dp,
            color = if (ext.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.05f),
        ),
        shadowElevation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 4.dp else 2.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Composable
fun PineHeroCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val brush = if (dark) {
        Brush.linearGradient(listOf(Color(0xFF0A3226), PinePrimary, Color(0xFF176A51)))
    } else {
        Brush.linearGradient(listOf(PineDeep, PinePrimary, Color(0xFF176E54)))
    }
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = shape,
                        ambientColor = PineDeep.copy(alpha = 0.28f),
                        spotColor = PineDeep.copy(alpha = 0.28f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(brush)
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                ),
                shape = shape,
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
        content = content,
    )
}

@Composable
fun RupiahAmountText(
    prefix: String,
    digits: String,
    color: Color,
    modifier: Modifier = Modifier,
    prefixColor: Color = color.copy(alpha = 0.8f),
    digitSize: TextUnit = 30.sp,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = prefix,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = (digitSize.value * 0.62f).sp,
                fontWeight = FontWeight.SemiBold,
                color = prefixColor,
            ),
            modifier = Modifier.padding(bottom = 3.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = digits,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = digitSize,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = TABULAR_NUMS,
                color = color,
            ),
        )
    }
}
