package com.txttitle.sakuku.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS
import kotlin.math.roundToInt

data class NavDockItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isAccentCenter: Boolean = false,
)

/**
 * Curved-Notch Sliding Bottom Navigation Bar:
 * Smooth liquid-wave scoop carved into the bar top edge that glides together with
 * a raised floating circular active bubble across all 5 tabs at 60fps.
 */
@Composable
fun CurvedNotchNavBar(
    items: List<NavDockItem>,
    currentRoute: String?,
    onSelect: (NavDockItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSakuKuColors.current
    val density = LocalDensity.current

    val matchedIdx = items.indexOfFirst { it.route == currentRoute }
    var lastValidIdx by remember { mutableIntStateOf(0) }
    if (matchedIdx >= 0 && lastValidIdx != matchedIdx) lastValidIdx = matchedIdx

    val animatedIndex by animateFloatAsState(
        targetValue = lastValidIdx.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "curvedNavSlide",
    )

    val barHeight = 64.dp
    val totalHeight = 88.dp
    val bubbleOuterSize = 54.dp
    val bubbleInnerSize = 42.dp
    val barTopDp = totalHeight - barHeight // 24.dp
    val innerPadDp = 8.dp

    val barFill = if (ext.isDark) Color(0xF2121614) else Color(0xFAFFFFFF)
    val rimColor = if (ext.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)
    val shadowColor = if (ext.isDark) Color.Black.copy(alpha = 0.55f) else PineDeep.copy(alpha = 0.11f)
    val activeLabelColor = if (ext.isDark) LimeAccent else PinePrimary
    val idleTint = if (ext.isDark) Color.White.copy(alpha = 0.56f) else Color(0xFF5D6B63)

    val count = items.size.coerceAtLeast(1)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight),
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val innerPadPx = with(density) { innerPadDp.toPx() }
        val usableWidthPx = (totalWidthPx - innerPadPx * 2f).coerceAtLeast(1f)
        val slotWidthPx = usableWidthPx / count.toFloat()
        val barTopPx = with(density) { barTopDp.toPx() }
        val totalHeightPx = with(density) { totalHeight.toPx() }
        val cornerPx = with(density) { 24.dp.toPx() }
        val notchHalfPx = with(density) { 40.dp.toPx() }
        val notchDepthPx = with(density) { 31.dp.toPx() }
        val shoulderPx = with(density) { 14.dp.toPx() }
        val bubbleOuterPx = with(density) { bubbleOuterSize.toPx() }

        val activeCenterX = innerPadPx + slotWidthPx * (animatedIndex + 0.5f)
        val clampedCenterX = activeCenterX.coerceIn(
            notchHalfPx + cornerPx * 0.25f,
            (totalWidthPx - notchHalfPx - cornerPx * 0.25f).coerceAtLeast(notchHalfPx),
        )

        // Custom vector bar with animated smooth cubic-Bezier notch cutout
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = activeCenterX
            val leftNotch = (cx - notchHalfPx).coerceAtLeast(cornerPx * 0.2f)
            val rightNotch = (cx + notchHalfPx).coerceAtMost(w - cornerPx * 0.2f)
            val leftCornerR = cornerPx.coerceAtMost(leftNotch).coerceAtLeast(6f)
            val rightCornerR = cornerPx.coerceAtMost(w - rightNotch).coerceAtLeast(6f)

            val barPath = Path().apply {
                // Start at top-left after corner arc
                moveTo(0f, barTopPx + leftCornerR)
                quadraticTo(0f, barTopPx, leftCornerR, barTopPx)

                // Flat segment to left shoulder of wave notch
                val leadInStart = (leftNotch - shoulderPx).coerceAtLeast(leftCornerR)
                lineTo(leadInStart, barTopPx)

                // Left downward concave wave curve cradling the floating circle
                cubicTo(
                    cx - notchHalfPx * 0.68f, barTopPx,
                    cx - notchHalfPx * 0.64f, barTopPx + notchDepthPx,
                    cx, barTopPx + notchDepthPx,
                )

                // Right upward wave curve back up to bar top edge
                val leadOutEnd = (rightNotch + shoulderPx).coerceAtMost(w - rightCornerR)
                cubicTo(
                    cx + notchHalfPx * 0.64f, barTopPx + notchDepthPx,
                    cx + notchHalfPx * 0.68f, barTopPx,
                    leadOutEnd, barTopPx,
                )

                // Top-right corner
                lineTo(w - rightCornerR, barTopPx)
                quadraticTo(w, barTopPx, w, barTopPx + rightCornerR)

                // Right edge + bottom-right corner
                lineTo(w, h - cornerPx)
                quadraticTo(w, h, w - cornerPx, h)

                // Bottom edge + bottom-left corner
                lineTo(cornerPx, h)
                quadraticTo(0f, h, 0f, h - cornerPx)
                close()
            }

            // Soft layered drop shadow beneath the curved wave bar
            val shadowPath = Path().apply {
                addPath(barPath, Offset(0f, with(density) { 4.dp.toPx() }))
            }
            drawPath(
                path = shadowPath,
                color = shadowColor,
            )

            // Main bar fill
            drawPath(path = barPath, color = barFill)

            // Crisp hairline optical rim following the curved wave edge
            drawPath(
                path = barPath,
                color = rimColor,
                style = Stroke(width = with(density) { 0.9.dp.toPx() }),
            )
        }

        // Raised sliding circular active bubble
        val bubbleX = (activeCenterX - bubbleOuterPx / 2f).roundToInt()
        val bubbleY = with(density) { 1.dp.toPx() }.roundToInt()
        val activeItem = items.getOrNull(lastValidIdx)
        val isCatatActive = activeItem?.isAccentCenter == true
        val iconRotation by animateFloatAsState(
            targetValue = if (isCatatActive) 45f else 0f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "bubbleIconRot",
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(bubbleX, bubbleY) }
                .size(bubbleOuterSize)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = if (ext.isDark) Color.Black.copy(alpha = 0.65f) else PineDeep.copy(alpha = 0.16f),
                    spotColor = if (ext.isDark) Color.Black.copy(alpha = 0.65f) else PineDeep.copy(alpha = 0.18f),
                )
                .clip(CircleShape)
                .background(barFill)
                .border(width = 0.8.dp, color = rimColor, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(bubbleInnerSize)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (ext.isDark) {
                                listOf(Color(0xFFCCF878), LimeAccent)
                            } else {
                                listOf(Color(0xFFCCF878), LimeAccent)
                            },
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (activeItem != null) {
                    Icon(
                        imageVector = activeItem.icon,
                        contentDescription = activeItem.label,
                        tint = PineDeep,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                rotationZ = if (activeItem.isAccentCenter) iconRotation else 0f
                            },
                    )
                }
            }
        }

        // Fixed tap slots + icons (hidden on active slot because icon sits inside floating circle) + labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .align(Alignment.BottomCenter)
                .padding(horizontal = innerPadDp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { idx, item ->
                val isSelected = idx == lastValidIdx
                val iconAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 0f else 1f,
                    animationSpec = tween(durationMillis = 150),
                    label = "slotIconAlpha",
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) activeLabelColor else idleTint,
                    animationSpec = tween(durationMillis = 160),
                    label = "slotLabelColor",
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                if (!isSelected) onSelect(item)
                            },
                        ),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.padding(bottom = 10.dp),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = idleTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    alpha = iconAlpha
                                    translationY = if (isSelected) -10f else 0f
                                },
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (isSelected) 10.5.sp else 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = labelColor,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassPillSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val shape = RoundedCornerShape(9999.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 0.8.dp,
            color = ext.pillBorder,
        ),
        shadowElevation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 2.dp else 1.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Composable
fun PineHeroCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val brush = Brush.linearGradient(listOf(ext.heroStart, ext.heroMid, ext.heroEnd))
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = PineDeep.copy(alpha = if (dark) 0.45f else 0.22f),
                        spotColor = PineDeep.copy(alpha = if (dark) 0.45f else 0.22f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(brush)
            .border(
                width = 0.85.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f)),
                ),
                shape = shape,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
    digitSize: TextUnit = 28.sp,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = prefix,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = (digitSize.value * 0.60f).sp,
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
