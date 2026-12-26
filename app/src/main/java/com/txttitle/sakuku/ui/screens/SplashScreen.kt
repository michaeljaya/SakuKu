package com.txttitle.sakuku.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txttitle.sakuku.R
import com.txttitle.sakuku.ui.theme.LocalSakuKuColors
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    awaitSessionReady: suspend () -> Unit = {},
    onFinished: () -> Unit,
) {
    val ext = LocalSakuKuColors.current
    var visible by remember { mutableStateOf(false) }
    val currentOnFinished by rememberUpdatedState(onFinished)
    val currentAwaitSession by rememberUpdatedState(awaitSessionReady)

    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "splashLogoScale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "splashAlpha",
    )

    LaunchedEffect(Unit) {
        visible = true
        coroutineScope {
            val minTimer = launch { delay(300) }
            val sessionCheck = launch { currentAwaitSession() }
            minTimer.join()
            sessionCheck.join()
        }
        currentOnFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.graphicsLayer {
                alpha = contentAlpha
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    }
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = PineDeep.copy(alpha = 0.25f),
                        spotColor = PineDeep.copy(alpha = 0.25f),
                    )
                    .clip(RoundedCornerShape(26.dp))
                    .background(PinePrimary),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.sakuku_launcher_fg),
                    contentDescription = "Logo SakuKu",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.62f
                            scaleY = 1.62f
                        },
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "SakuKu",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (ext.isDark) Color.White else PinePrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pencatat Keuangan Mandiri",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = "Dikembangkan oleh txtTitle",
            style = MaterialTheme.typography.labelSmall,
            color = ext.textMuted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
        )
    }
}
