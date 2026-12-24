package com.txttitle.sakuku.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Tactile 60fps spring press feedback without harsh touch ripple overlays.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bounceScale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

/**
 * Spring scale transform tied to an external MutableInteractionSource.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Fast, GPU-only staggered vertical glide + fade entrance for dashboard blocks.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    delayStepMs: Int = 45,
    durationMs: Int = 280,
): Modifier = composed {
    val density = LocalDensity.current
    val slideDistancePx = remember(density) { with(density) { 16.dp.toPx() } }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (index > 0) delay((index * delayStepMs).toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        )
    }

    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * slideDistancePx
    }
}

/**
 * Smoothly animates Rupiah balances when entering or updating.
 */
@Composable
fun rememberAnimatedLong(target: Long, durationMs: Int = 420): Long {
    val anim = remember { Animatable(0f) }
    var current by remember { mutableStateOf(0L) }

    LaunchedEffect(target) {
        val start = anim.value
        val end = target.toFloat()
        if (start == end) {
            current = target
            return@LaunchedEffect
        }
        anim.animateTo(
            targetValue = end,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        ) {
            current = value.toLong()
        }
        current = target
    }
    return current
}

/**
 * Fast smooth typewriter reveal for short greeting text (completes in ~240ms).
 */
@Composable
fun rememberQuickTypeText(fullText: String, totalDurationMs: Int = 240): String {
    var shown by remember(fullText) { mutableStateOf(if (fullText.length <= 2) fullText else fullText.take(2)) }
    LaunchedEffect(fullText) {
        if (fullText.length <= 2) {
            shown = fullText
            return@LaunchedEffect
        }
        val stepMs = (totalDurationMs / fullText.length.coerceAtLeast(1)).coerceIn(10, 26).toLong()
        for (i in 2..fullText.length) {
            shown = fullText.substring(0, i)
            delay(stepMs)
        }
        shown = fullText
    }
    return shown
}
