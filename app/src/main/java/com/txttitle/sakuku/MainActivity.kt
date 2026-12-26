package com.txttitle.sakuku

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import com.txttitle.sakuku.ui.navigation.SakuKuApp
import com.txttitle.sakuku.ui.navigation.SakuKuViewModel
import com.txttitle.sakuku.ui.theme.SakuKuTheme
import com.txttitle.sakuku.widget.WidgetUpdater

class MainActivity : ComponentActivity() {
    private val viewModel: SakuKuViewModel by viewModels()

    private var deepLinkRoute by mutableStateOf<String?>(null)
    private var deepLinkTxId by mutableStateOf<String?>(null)

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Graceful no-op: app works without posting auto-record notifications */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }
        requestNotificationPermissionIfNeeded()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = state.prefs.darkMode
            var barDark by remember { mutableStateOf(isDark) }
            var useDarkStatusBar by remember { mutableStateOf(false) }
            val view = LocalView.current
            LaunchedEffect(isDark) {
                if (barDark != isDark) {
                    delay(180)
                    barDark = isDark
                }
            }
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                val lightIconsOnDarkBg = barDark || useDarkStatusBar
                controller.isAppearanceLightStatusBars = !lightIconsOnDarkBg
                controller.isAppearanceLightNavigationBars = !barDark
            }
            LaunchedEffect(barDark, useDarkStatusBar) {
                enableEdgeToEdge(
                    statusBarStyle = if (barDark || useDarkStatusBar) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (barDark) {
                        SystemBarStyle.dark(android.graphics.Color.parseColor("#000000"))
                    } else {
                        SystemBarStyle.light(android.graphics.Color.parseColor("#F4F6F5"), android.graphics.Color.parseColor("#F4F6F5"))
                    },
                )
            }
            SakuKuTheme(darkTheme = isDark) {
                SakuKuApp(
                    viewModel = viewModel,
                    deepLinkRoute = deepLinkRoute,
                    deepLinkTxId = deepLinkTxId,
                    onClearDeepLinks = {
                        deepLinkRoute = null
                        deepLinkTxId = null
                    },
                    onDarkStatusBarChanged = { useDarkStatusBar = it },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WidgetUpdater.refresh(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (uri != null && uri.scheme.equals("content", ignoreCase = true)) {
                viewModel.setSharedImageUri(uri)
            }
            intent.removeExtra(Intent.EXTRA_STREAM)
            intent.action = Intent.ACTION_MAIN
            return
        }
        intent.getStringExtra("OPEN_TX_ID")?.let { id ->
            deepLinkTxId = id
            intent.removeExtra("OPEN_TX_ID")
        }
        intent.getStringExtra("OPEN_ROUTE")?.let { route ->
            deepLinkRoute = route
            intent.removeExtra("OPEN_ROUTE")
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
