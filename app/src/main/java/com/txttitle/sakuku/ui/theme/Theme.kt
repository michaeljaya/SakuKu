package com.txttitle.sakuku.ui.theme

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SakuKuExtendedColors(
    val border: Color,
    val borderControl: Color,
    val textMuted: Color,
    val income: Color,
    val incomeBg: Color,
    val incomeText: Color,
    val expense: Color,
    val expenseBg: Color,
    val expenseText: Color,
    val amber: Color,
    val amberBg: Color,
    val info: Color,
    val infoBg: Color,
    val glassNavFill: Color,
    val glassPillFill: Color,
    val glassStroke: Color,
    val accent: Color,
    val onAccent: Color,
    val inputBg: Color,
    val inputBorder: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorderTop: Color,
    val cardBorderBottom: Color,
    val shadowColor: Color,
    val pillBorder: Color,
    val disabledBg: Color,
    val disabledFg: Color,
    val metricAmber: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val isDark: Boolean,
)

private val LightExtended = SakuKuExtendedColors(
    border = BorderLight,
    borderControl = BorderControlLight,
    textMuted = TextMutedLight,
    income = IncomeLight,
    incomeBg = IncomeBgLight,
    incomeText = IncomeTextLight,
    expense = ExpenseLight,
    expenseBg = ExpenseBgLight,
    expenseText = ExpenseTextLight,
    amber = AmberLight,
    amberBg = AmberBgLight,
    info = InfoLight,
    infoBg = InfoBgLight,
    glassNavFill = GlassNavFillLight,
    glassPillFill = GlassPillFillLight,
    glassStroke = GlassStrokeLight,
    accent = PinePrimary,
    onAccent = Color.White,
    inputBg = Color(0xFFF0F3F1),
    inputBorder = Color(0xFFD5DDD9),
    cardTop = Color.White,
    cardBottom = Color(0xFFF9FBFA),
    cardBorderTop = Color.White.copy(alpha = 0.90f),
    cardBorderBottom = Color.Black.copy(alpha = 0.07f),
    shadowColor = PineDeep.copy(alpha = 0.08f),
    pillBorder = Color.Black.copy(alpha = 0.08f),
    disabledBg = Color(0xFFE6EBE8),
    disabledFg = Color(0xFF546059),
    metricAmber = TextPrimaryLight,
    heroStart = PineDeep,
    heroMid = PinePrimary,
    heroEnd = Color(0xFF115743),
    isDark = false,
)

private val DarkExtended = SakuKuExtendedColors(
    border = BorderDark,
    borderControl = BorderControlDark,
    textMuted = TextMutedDark,
    income = IncomeDark,
    incomeBg = IncomeBgDark,
    incomeText = IncomeDark,
    expense = ExpenseDark,
    expenseBg = ExpenseBgDark,
    expenseText = ExpenseDark,
    amber = AmberDark,
    amberBg = AmberBgDark,
    info = InfoDark,
    infoBg = InfoBgDark,
    glassNavFill = GlassNavFillDark,
    glassPillFill = GlassPillFillDark,
    glassStroke = GlassStrokeDark,
    accent = LimeAccent,
    onAccent = PineDeep,
    inputBg = Color(0xFF1E2320),
    inputBorder = Color(0xFF333D38),
    cardTop = Color(0xFF191F1C),
    cardBottom = Color(0xFF141816),
    cardBorderTop = Color.White.copy(alpha = 0.14f),
    cardBorderBottom = Color.White.copy(alpha = 0.04f),
    shadowColor = Color.Black.copy(alpha = 0.55f),
    pillBorder = Color.White.copy(alpha = 0.14f),
    disabledBg = Color(0xFF232926),
    disabledFg = Color(0xFF8A9690),
    metricAmber = AmberOnPine,
    heroStart = Color(0xFF0A261E),
    heroMid = Color(0xFF0F4032),
    heroEnd = Color(0xFF145441),
    isDark = true,
)

val LocalSakuKuColors = staticCompositionLocalOf { LightExtended }

private val LightColorScheme = lightColorScheme(
    primary = PinePrimary,
    onPrimary = Color.White,
    primaryContainer = PineSubtleLight,
    onPrimaryContainer = PineDeep,
    secondary = LimeAccent,
    onSecondary = PineDeep,
    background = CanvasLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceMutedLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFB),
    surfaceContainer = SurfaceLight,
    surfaceContainerHigh = SurfaceMutedLight,
    surfaceContainerHighest = Color(0xFFE2E8E4),
    outline = BorderControlLight,
    outlineVariant = BorderLight,
    error = ExpenseLight,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = PinePrimaryDarkSurface,
    onPrimary = Color.White,
    primaryContainer = PineSubtleDark,
    onPrimaryContainer = LimeAccent,
    secondary = LimeAccent,
    onSecondary = PineDeep,
    background = CanvasDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceMutedDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF090B0A),
    surfaceContainerLow = Color(0xFF0F1210),
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceMutedDark,
    surfaceContainerHighest = BorderDark,
    outline = BorderControlDark,
    outlineVariant = BorderDark,
    error = ExpenseDark,
    onError = CanvasDark,
)

val ThemeTransitionSpec = tween<Color>(durationMillis = 480, easing = FastOutSlowInEasing)

@Composable
private fun Transition<Boolean>.tweenColor(
    light: Color,
    dark: Color,
    label: String,
): Color {
    if (light == dark) return light
    val color by animateColor(
        transitionSpec = { ThemeTransitionSpec },
        label = label,
    ) { isDark -> if (isDark) dark else light }
    return color
}

@Composable
private fun animatedColorScheme(transition: Transition<Boolean>): ColorScheme {
    val l = LightColorScheme
    val d = DarkColorScheme
    return ColorScheme(
        primary = transition.tweenColor(l.primary, d.primary, "t_primary"),
        onPrimary = l.onPrimary,
        primaryContainer = transition.tweenColor(l.primaryContainer, d.primaryContainer, "t_primaryContainer"),
        onPrimaryContainer = transition.tweenColor(l.onPrimaryContainer, d.onPrimaryContainer, "t_onPrimaryContainer"),
        inversePrimary = d.primary,
        secondary = l.secondary,
        onSecondary = l.onSecondary,
        secondaryContainer = transition.tweenColor(l.secondaryContainer, d.secondaryContainer, "t_secondaryContainer"),
        onSecondaryContainer = transition.tweenColor(l.onSecondaryContainer, d.onSecondaryContainer, "t_onSecondaryContainer"),
        tertiary = transition.tweenColor(l.tertiary, d.tertiary, "t_tertiary"),
        onTertiary = transition.tweenColor(l.onTertiary, d.onTertiary, "t_onTertiary"),
        tertiaryContainer = transition.tweenColor(l.tertiaryContainer, d.tertiaryContainer, "t_tertiaryContainer"),
        onTertiaryContainer = transition.tweenColor(l.onTertiaryContainer, d.onTertiaryContainer, "t_onTertiaryContainer"),
        background = transition.tweenColor(l.background, d.background, "t_background"),
        onBackground = transition.tweenColor(l.onBackground, d.onBackground, "t_onBackground"),
        surface = transition.tweenColor(l.surface, d.surface, "t_surface"),
        onSurface = transition.tweenColor(l.onSurface, d.onSurface, "t_onSurface"),
        surfaceVariant = transition.tweenColor(l.surfaceVariant, d.surfaceVariant, "t_surfaceVariant"),
        onSurfaceVariant = transition.tweenColor(l.onSurfaceVariant, d.onSurfaceVariant, "t_onSurfaceVariant"),
        surfaceTint = transition.tweenColor(l.primary, d.primary, "t_surfaceTint"),
        inverseSurface = transition.tweenColor(l.inverseSurface, d.inverseSurface, "t_invSurface"),
        inverseOnSurface = transition.tweenColor(l.inverseOnSurface, d.inverseOnSurface, "t_invOnSurface"),
        error = transition.tweenColor(l.error, d.error, "t_error"),
        onError = transition.tweenColor(l.onError, d.onError, "t_onError"),
        errorContainer = transition.tweenColor(l.errorContainer, d.errorContainer, "t_errContainer"),
        onErrorContainer = transition.tweenColor(l.onErrorContainer, d.onErrorContainer, "t_onErrContainer"),
        outline = transition.tweenColor(l.outline, d.outline, "t_outline"),
        outlineVariant = transition.tweenColor(l.outlineVariant, d.outlineVariant, "t_outlineVariant"),
        scrim = l.scrim,
        surfaceBright = transition.tweenColor(l.surfaceBright, d.surfaceBright, "t_sBright"),
        surfaceDim = transition.tweenColor(l.surfaceDim, d.surfaceDim, "t_sDim"),
        surfaceContainer = transition.tweenColor(l.surfaceContainer, d.surfaceContainer, "t_sc"),
        surfaceContainerHigh = transition.tweenColor(l.surfaceContainerHigh, d.surfaceContainerHigh, "t_scHigh"),
        surfaceContainerHighest = transition.tweenColor(l.surfaceContainerHighest, d.surfaceContainerHighest, "t_scHighest"),
        surfaceContainerLow = transition.tweenColor(l.surfaceContainerLow, d.surfaceContainerLow, "t_scLow"),
        surfaceContainerLowest = transition.tweenColor(l.surfaceContainerLowest, d.surfaceContainerLowest, "t_scLowest"),
        primaryFixed = l.primaryFixed,
        primaryFixedDim = l.primaryFixedDim,
        onPrimaryFixed = l.onPrimaryFixed,
        onPrimaryFixedVariant = l.onPrimaryFixedVariant,
        secondaryFixed = l.secondaryFixed,
        secondaryFixedDim = l.secondaryFixedDim,
        onSecondaryFixed = l.onSecondaryFixed,
        onSecondaryFixedVariant = l.onSecondaryFixedVariant,
        tertiaryFixed = l.tertiaryFixed,
        tertiaryFixedDim = l.tertiaryFixedDim,
        onTertiaryFixed = l.onTertiaryFixed,
        onTertiaryFixedVariant = l.onTertiaryFixedVariant,
    )
}

@Composable
private fun animatedExtendedColors(transition: Transition<Boolean>, isDark: Boolean): SakuKuExtendedColors {
    val l = LightExtended
    val d = DarkExtended
    val incomeColor = transition.tweenColor(l.income, d.income, "e_income")
    val expenseColor = transition.tweenColor(l.expense, d.expense, "e_expense")
    return SakuKuExtendedColors(
        border = transition.tweenColor(l.border, d.border, "e_border"),
        borderControl = transition.tweenColor(l.borderControl, d.borderControl, "e_borderControl"),
        textMuted = transition.tweenColor(l.textMuted, d.textMuted, "e_textMuted"),
        income = incomeColor,
        incomeBg = transition.tweenColor(l.incomeBg, d.incomeBg, "e_incomeBg"),
        incomeText = transition.tweenColor(l.incomeText, d.incomeText, "e_incomeText"),
        expense = expenseColor,
        expenseBg = transition.tweenColor(l.expenseBg, d.expenseBg, "e_expenseBg"),
        expenseText = transition.tweenColor(l.expenseText, d.expenseText, "e_expenseText"),
        amber = transition.tweenColor(l.amber, d.amber, "e_amber"),
        amberBg = transition.tweenColor(l.amberBg, d.amberBg, "e_amberBg"),
        info = transition.tweenColor(l.info, d.info, "e_info"),
        infoBg = transition.tweenColor(l.infoBg, d.infoBg, "e_infoBg"),
        glassNavFill = transition.tweenColor(l.glassNavFill, d.glassNavFill, "e_glassNavFill"),
        glassPillFill = transition.tweenColor(l.glassPillFill, d.glassPillFill, "e_glassPillFill"),
        glassStroke = transition.tweenColor(l.glassStroke, d.glassStroke, "e_glassStroke"),
        accent = transition.tweenColor(l.accent, d.accent, "e_accent"),
        onAccent = transition.tweenColor(l.onAccent, d.onAccent, "e_onAccent"),
        inputBg = transition.tweenColor(l.inputBg, d.inputBg, "e_inputBg"),
        inputBorder = transition.tweenColor(l.inputBorder, d.inputBorder, "e_inputBorder"),
        cardTop = transition.tweenColor(l.cardTop, d.cardTop, "e_cardTop"),
        cardBottom = transition.tweenColor(l.cardBottom, d.cardBottom, "e_cardBottom"),
        cardBorderTop = transition.tweenColor(l.cardBorderTop, d.cardBorderTop, "e_cardBorderTop"),
        cardBorderBottom = transition.tweenColor(l.cardBorderBottom, d.cardBorderBottom, "e_cardBorderBottom"),
        shadowColor = transition.tweenColor(l.shadowColor, d.shadowColor, "e_shadowColor"),
        pillBorder = transition.tweenColor(l.pillBorder, d.pillBorder, "e_pillBorder"),
        disabledBg = transition.tweenColor(l.disabledBg, d.disabledBg, "e_disabledBg"),
        disabledFg = transition.tweenColor(l.disabledFg, d.disabledFg, "e_disabledFg"),
        metricAmber = transition.tweenColor(l.metricAmber, d.metricAmber, "e_metricAmber"),
        heroStart = transition.tweenColor(l.heroStart, d.heroStart, "e_heroStart"),
        heroMid = transition.tweenColor(l.heroMid, d.heroMid, "e_heroMid"),
        heroEnd = transition.tweenColor(l.heroEnd, d.heroEnd, "e_heroEnd"),
        isDark = isDark,
    )
}

@Composable
fun SakuKuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val transition = updateTransition(targetState = darkTheme, label = "sakukuTheme")
    val scheme = animatedColorScheme(transition)
    val extended = animatedExtendedColors(transition, darkTheme)

    CompositionLocalProvider(LocalSakuKuColors provides extended) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SakuKuTypography,
            shapes = SakuKuShapes,
            content = content,
        )
    }
}
