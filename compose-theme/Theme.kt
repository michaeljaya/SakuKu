package com.txttitle.sakuku.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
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
    outline = BorderControlLight,
    outlineVariant = BorderLight,
    error = ExpenseLight,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = LimeAccent,
    onPrimary = PineDeep,
    primaryContainer = PineSubtleDark,
    onPrimaryContainer = LimeAccent,
    secondary = PinePrimary,
    onSecondary = Color.White,
    background = CanvasDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceMutedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderControlDark,
    outlineVariant = BorderDark,
    error = ExpenseDark,
    onError = CanvasDark,
)

@Composable
fun SakuKuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) DarkExtended else LightExtended

    CompositionLocalProvider(LocalSakuKuColors provides extended) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SakuKuTypography,
            shapes = SakuKuShapes,
            content = content,
        )
    }
}
