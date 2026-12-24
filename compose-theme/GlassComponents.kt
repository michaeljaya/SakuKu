package com.txttitle.sakuku.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txttitle.sakuku.ui.theme.BottomNavGlassShape
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PineMid
import com.txttitle.sakuku.ui.theme.PinePrimary
import com.txttitle.sakuku.ui.theme.TABULAR_NUMS

// Glass dose cap (R-10 & Apple Liquid Glass HIG): apply frosted chrome only to floating
// functional layers (bottom navigation dock and period filter pill). Content cards stay solid.
// For real backdrop blur on Android 12+ (API 31+), pair this surface with Chris Banes' Haze
// library (`hazeSource` on the scroll container + `hazeEffect` on the bar below); API 26-30
// automatically falls back to the 88%-opaque tinted surface so WCAG AA contrast always holds.
@Composable
fun GlassBottomNavContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val fallbackSolid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ext.glassNavFill
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = BottomNavGlassShape,
                ambientColor = PineDeep.copy(alpha = 0.14f),
                spotColor = PineDeep.copy(alpha = 0.14f),
            )
            .clip(BottomNavGlassShape)
            .border(
                border = BorderStroke(1.dp, ext.glassStroke),
                shape = BottomNavGlassShape,
            ),
        color = fallbackSolid,
        shape = BottomNavGlassShape,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(76.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            content = content,
        )
    }
}

@Composable
fun GlassPillSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = LocalSakuKuColors.current
    val shape = RoundedCornerShape(9999.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = PineDeep.copy(alpha = 0.08f),
                spotColor = PineDeep.copy(alpha = 0.08f),
            )
            .clip(shape)
            .background(ext.glassPillFill)
            .border(1.dp, ext.glassStroke, shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun PineHeroCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val brush = if (dark) {
        Brush.linearGradient(listOf(Color(0xFF092D23), PinePrimary, PineMid))
    } else {
        Brush.linearGradient(listOf(PineDeep, PinePrimary, Color(0xFF16684F)))
    }
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = PineDeep.copy(alpha = 0.24f),
                spotColor = PineDeep.copy(alpha = 0.24f),
            )
            .clip(shape)
            .background(brush)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        content = content,
    )
}

@Composable
fun RupiahAmountText(
    prefix: String,
    digits: String,
    color: Color,
    prefixColor: Color = color.copy(alpha = 0.8f),
    digitSize: TextUnit = 30.sp,
    modifier: Modifier = Modifier,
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
