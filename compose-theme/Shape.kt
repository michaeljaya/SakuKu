package com.txttitle.sakuku.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object SakuKuRadius {
    val Sm = 4.dp
    val Md = 8.dp
    val Lg = 12.dp
    val Xl = 20.dp
    val Xxl = 24.dp
    val Pill = 9999.dp
}

object SakuKuSpacing {
    val Space1 = 4.dp
    val Space2 = 8.dp
    val Space3 = 12.dp
    val Space4 = 16.dp
    val Space5 = 20.dp
    val Space6 = 24.dp
    val Space8 = 32.dp
    val Space12 = 48.dp
    val Space16 = 64.dp
}

val SakuKuShapes = Shapes(
    extraSmall = RoundedCornerShape(SakuKuRadius.Sm),
    small = RoundedCornerShape(SakuKuRadius.Md),
    medium = RoundedCornerShape(SakuKuRadius.Lg),
    large = RoundedCornerShape(SakuKuRadius.Xl),
    extraLarge = RoundedCornerShape(SakuKuRadius.Xxl),
)

val BottomNavGlassShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
val ModalSheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
