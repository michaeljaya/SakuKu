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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.txttitle.sakuku.ui.navigation.SakuKuApp
import com.txttitle.sakuku.ui.navigation.SakuKuViewModel
import com.txttitle.sakuku.ui.theme.SakuKuTheme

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

        handleIncomingIntent(intent)
        requestNotificationPermissionIfNeeded()

        setContent {
            val state by viewModel.uiState.collectAsState()
            val isDark = state.prefs.darkMode
            var useDarkStatusBar by remember { mutableStateOf(false) }
            LaunchedEffect(isDark, useDarkStatusBar) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark || useDarkStatusBar) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.parseColor("#0B110E"))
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
            if (uri != null) {
                viewModel.setSharedImageUri(uri)
            }
            return
        }
        intent.getStringExtra("OPEN_TX_ID")?.let { id ->
            deepLinkTxId = id
        }
        intent.getStringExtra("OPEN_ROUTE")?.let { route ->
            deepLinkRoute = route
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
