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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

/**
 * Tactile 60fps press scale feedback without touch ripple overlays.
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
            dampingRatio = Spring.DampingRatioNoBouncy,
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
 * Critically damped GPU scale transform tied to an external MutableInteractionSource.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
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
 * Runs once per composable identity using GPU translateY + alpha only; never re-triggers while scrolling back.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    delayStepMs: Int = 36,
    durationMs: Int = 240,
): Modifier = composed {
    val density = LocalDensity.current
    val slideDistancePx = remember(density) { with(density) { 12.dp.toPx() } }
    var hasAnimated by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (hasAnimated) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!hasAnimated) {
            if (index > 0) delay((index.coerceAtMost(6) * delayStepMs).toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            )
            hasAnimated = true
        }
    }

    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * slideDistancePx
    }
}

/**
 * Smooth, precision-safe rolling number interpolator using Double fraction.
 * Rolls up smoothly from 0 when entering a screen/tab, and smoothly interpolates
 * from the previous displayed value when data updates on the same screen.
 */
@Composable
fun rememberAnimatedLong(target: Long, durationMs: Int = 580): Long {
    var displayed by remember { mutableLongStateOf(0L) }
    var startValue by remember { mutableLongStateOf(0L) }
    val fraction = remember { Animatable(0f) }

    LaunchedEffect(target) {
        val from = displayed
        if (from == target) {
            fraction.snapTo(1f)
            return@LaunchedEffect
        }
        startValue = from
        fraction.snapTo(0f)
        fraction.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        ) {
            val f = value.toDouble()
            displayed = (startValue + ((target - startValue) * f)).roundToLong()
        }
        displayed = target
    }
    return displayed
}

data class TypewriterTextState(
    val text: String,
    val showCursor: Boolean,
)

/**
 * Types out text character by character with an active cursor flag.
 * Keeps the cursor visible briefly once complete, then turns it off cleanly.
 */
@Composable
fun rememberTypewriterName(name: String, totalDurationMs: Int = 650): TypewriterTextState {
    var hasFinished by rememberSaveable(name) { mutableStateOf(false) }
    var shown by remember(name) { mutableStateOf(if (hasFinished) name else "") }
    var showCursor by remember(name) { mutableStateOf(!hasFinished) }

    LaunchedEffect(name) {
        if (hasFinished) {
            shown = name
            showCursor = false
            return@LaunchedEffect
        }
        if (name.isEmpty()) {
            shown = ""
            showCursor = false
            hasFinished = true
            return@LaunchedEffect
        }
        showCursor = true
        val stepMs = (totalDurationMs / name.length.coerceAtLeast(1)).coerceIn(38, 95).toLong()
        for (i in 1..name.length) {
            shown = name.substring(0, i)
            delay(stepMs)
        }
        delay(360)
        showCursor = false
        hasFinished = true
    }

    return TypewriterTextState(text = shown, showCursor = showCursor)
}

/**
 * Fast, lightweight greeting reveal (completes in ~220ms).
 */
@Composable
fun rememberQuickTypeText(fullText: String, totalDurationMs: Int = 220): String {
    var shown by rememberSaveable(fullText) { mutableStateOf(if (fullText.length <= 2) fullText else fullText.take(2)) }
    LaunchedEffect(fullText) {
        if (shown == fullText) return@LaunchedEffect
        if (fullText.length <= 2) {
            shown = fullText
            return@LaunchedEffect
        }
        val stepMs = (totalDurationMs / fullText.length.coerceAtLeast(1)).coerceIn(10, 22).toLong()
        for (i in 2..fullText.length) {
            shown = fullText.substring(0, i)
            delay(stepMs)
        }
        shown = fullText
    }
    return shown
}
