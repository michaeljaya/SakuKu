package com.txttitle.sakuku.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.txttitle.sakuku.data.local.TxSource
import com.txttitle.sakuku.materialglass.glass.GlassOverlayLayer
import com.txttitle.sakuku.materialglass.glass.LiquidItem
import com.txttitle.sakuku.materialglass.glass.LiquidTabBar
import com.txttitle.sakuku.materialglass.glass.LiquidToast
import com.txttitle.sakuku.materialglass.glass.LocalGlassOpacity
import com.txttitle.sakuku.materialglass.glass.LocalOverlayHost
import com.txttitle.sakuku.materialglass.glass.OverlayHost
import com.txttitle.sakuku.materialglass.glass.ProgressiveBlurEdge
import com.txttitle.sakuku.materialglass.glass.glassBackdrop
import com.txttitle.sakuku.materialglass.glass.rememberGlassBackdrop
import com.txttitle.sakuku.ui.components.PeriodPickerSheet
import com.txttitle.sakuku.ui.theme.LimeAccent
import com.txttitle.sakuku.ui.theme.PineDeep
import com.txttitle.sakuku.ui.theme.PinePrimary
import androidx.compose.ui.graphics.Color
import com.txttitle.sakuku.ui.screens.AkunScreen
import com.txttitle.sakuku.ui.screens.AnalisisScreen
import com.txttitle.sakuku.ui.screens.AuthScreen
import com.txttitle.sakuku.ui.screens.BerandaScreen
import com.txttitle.sakuku.ui.screens.CatatScreen
import com.txttitle.sakuku.ui.screens.DetailScreen
import com.txttitle.sakuku.ui.screens.EditTransaksiScreen
import com.txttitle.sakuku.ui.screens.RiwayatScreen
import com.txttitle.sakuku.ui.screens.ScanReceiptScreen
import com.txttitle.sakuku.ui.screens.SplashScreen
import com.txttitle.sakuku.ui.screens.VoiceInputSheet

object SakuKuRoutes {
    const val SPLASH = "splash"
    const val AUTH = "auth"
    const val BERANDA = "beranda"
    const val RIWAYAT = "riwayat"
    const val CATAT = "catat"
    const val ANALISIS = "analisis"
    const val AKUN = "akun"
    const val DETAIL = "detail/{id}"
    const val EDIT = "edit/{id}"
    const val SCAN = "scan"

    fun detail(id: String) = "detail/${Uri.encode(id)}"
    fun edit(id: String) = "edit/${Uri.encode(id)}"

    fun tabOrder(route: String?): Int = when (route) {
        BERANDA -> 0
        RIWAYAT -> 1
        CATAT -> 2
        ANALISIS -> 3
        AKUN -> 4
        else -> -1
    }
}

@Composable
fun SakuKuApp(
    viewModel: SakuKuViewModel,
    deepLinkRoute: String?,
    deepLinkTxId: String?,
    onClearDeepLinks: () -> Unit,
    onDarkStatusBarChanged: (Boolean) -> Unit = {},
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sharedImageUri by viewModel.pendingSharedImageUri.collectAsStateWithLifecycle()
    val rootBackdrop = rememberGlassBackdrop()
    val overlays = remember { OverlayHost() }
    var toastMessage by remember { mutableStateOf("") }
    var showToast by remember { mutableStateOf(false) }

    var showPeriodPicker by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    val skipSplash = remember { viewModel.hasShownSplash }
    var splashDone by remember { mutableStateOf(skipSplash) }
    var authOpenedManually by remember { mutableStateOf(false) }
    var pendingTabIndex by remember { mutableStateOf<Int?>(null) }
    val startRoute = remember {
        if (!skipSplash) {
            SakuKuRoutes.SPLASH
        } else if (state.isLoggedIn || state.hasSavedSession || state.prefs.guestMode) {
            SakuKuRoutes.BERANDA
        } else {
            SakuKuRoutes.AUTH
        }
    }

    val tabRoutes = remember {
        listOf(
            SakuKuRoutes.BERANDA,
            SakuKuRoutes.RIWAYAT,
            SakuKuRoutes.CATAT,
            SakuKuRoutes.ANALISIS,
            SakuKuRoutes.AKUN,
        )
    }
    val navItems = remember {
        listOf(
            LiquidItem("Beranda", Icons.Rounded.Home),
            LiquidItem("Riwayat", Icons.AutoMirrored.Rounded.ReceiptLong),
            LiquidItem("Catat", Icons.Rounded.Add),
            LiquidItem("Analisis", Icons.Rounded.BarChart),
            LiquidItem("Akun", Icons.Rounded.Person),
        )
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            toastMessage = msg
            showToast = true
        }
    }

    val canAccessApp = state.isLoggedIn || state.hasSavedSession || state.prefs.guestMode

    LaunchedEffect(splashDone, canAccessApp, deepLinkRoute, deepLinkTxId, sharedImageUri) {
        if (!splashDone || !canAccessApp) return@LaunchedEffect
        when {
            sharedImageUri != null -> {
                navController.navigate(SakuKuRoutes.SCAN) { launchSingleTop = true }
            }
            !deepLinkTxId.isNullOrBlank() -> {
                navController.navigate(SakuKuRoutes.detail(deepLinkTxId)) { launchSingleTop = true }
                onClearDeepLinks()
            }
            !deepLinkRoute.isNullOrBlank() -> {
                when (deepLinkRoute) {
                    "scan" -> navController.navigate(SakuKuRoutes.SCAN) { launchSingleTop = true }
                    "catat" -> navController.navigate(SakuKuRoutes.CATAT) { launchSingleTop = true }
                    "voice" -> showVoiceSheet = true
                }
                onClearDeepLinks()
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomDock = SakuKuRoutes.tabOrder(currentRoute) >= 0

    LaunchedEffect(currentRoute) {
        pendingTabIndex = null
    }

    LaunchedEffect(currentRoute, state.isLoggedIn, authOpenedManually) {
        if (currentRoute == SakuKuRoutes.AUTH && state.isLoggedIn && !authOpenedManually) {
            navController.navigate(SakuKuRoutes.BERANDA) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    LaunchedEffect(currentRoute, state.prefs.darkMode) {
        onDarkStatusBarChanged(state.prefs.darkMode || currentRoute == SakuKuRoutes.AUTH)
    }

    val systemNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val systemStatusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomDockClearance = systemNavBottom + 108.dp
    val screenBackground = MaterialTheme.colorScheme.background

    CompositionLocalProvider(
        LocalOverlayHost provides overlays,
        LocalGlassOpacity provides 0.68f,
    ) {
        Scaffold(
            containerColor = screenBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glassBackdrop(rootBackdrop, screenBackground),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = startRoute,
                        modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    val from = SakuKuRoutes.tabOrder(initialState.destination.route)
                    val to = SakuKuRoutes.tabOrder(targetState.destination.route)
                    when {
                        initialState.destination.route == SakuKuRoutes.SPLASH -> fadeIn(tween(180))
                        from >= 0 && to >= 0 && from != to -> {
                            val dir = if (to > from) 1 else -1
                            slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 10 * dir } +
                                fadeIn(tween(160))
                        }
                        else -> slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it }
                    }
                },
                exitTransition = {
                    val from = SakuKuRoutes.tabOrder(initialState.destination.route)
                    val to = SakuKuRoutes.tabOrder(targetState.destination.route)
                    when {
                        initialState.destination.route == SakuKuRoutes.SPLASH -> fadeOut(tween(140))
                        from >= 0 && to >= 0 && from != to -> {
                            val dir = if (to > from) -1 else 1
                            slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { it / 10 * dir } +
                                fadeOut(tween(120))
                        }
                        else -> slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 4 } +
                            fadeOut(tween(180))
                    }
                },
                popEnterTransition = {
                    slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(180))
                },
                popExitTransition = {
                    slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it }
                },
            ) {
                composable(SakuKuRoutes.SPLASH) {
                    SplashScreen(
                        awaitSessionReady = { viewModel.awaitSessionDecision() },
                        onFinished = {
                            viewModel.markSplashShown()
                            splashDone = true
                            val latest = viewModel.uiState.value
                            val target = if (latest.isLoggedIn || latest.hasSavedSession || latest.prefs.guestMode) {
                                SakuKuRoutes.BERANDA
                            } else {
                                SakuKuRoutes.AUTH
                            }
                            navController.navigate(target) {
                                popUpTo(SakuKuRoutes.SPLASH) { inclusive = true }
                            }
                        },
                    )
                }

                composable(SakuKuRoutes.AUTH) {
                    AuthScreen(
                        isLoading = state.isAuthLoading,
                        onSignIn = { username, password, onErr ->
                            viewModel.signInWithUsername(
                                username = username,
                                password = password,
                                onSuccess = {
                                    authOpenedManually = false
                                    navController.navigate(SakuKuRoutes.BERANDA) {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                    }
                                },
                                onError = onErr,
                            )
                        },
                        onSignUp = { name, username, password, onOk, onErr ->
                            authOpenedManually = true
                            viewModel.signUpWithUsername(
                                displayName = name,
                                username = username,
                                password = password,
                                onSuccess = { msg, recoveryCode ->
                                    if (viewModel.uiState.value.isLoggedIn && recoveryCode == null) {
                                        authOpenedManually = false
                                        navController.navigate(SakuKuRoutes.BERANDA) {
                                            popUpTo(navController.graph.id) { inclusive = true }
                                        }
                                    } else {
                                        onOk(msg, recoveryCode)
                                    }
                                },
                                onError = onErr,
                            )
                        },
                        onEnterApp = {
                            authOpenedManually = false
                            navController.navigate(SakuKuRoutes.BERANDA) {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                        },
                        onChangePassword = { username, oldPass, newPass, onOk, onErr ->
                            viewModel.changePasswordWithOld(
                                username = username,
                                oldPassword = oldPass,
                                newPassword = newPass,
                                onSuccess = onOk,
                                onError = onErr,
                            )
                        },
                        onResetPassword = { username, code, newPass, onOk, onErr ->
                            viewModel.resetPasswordWithRecoveryCode(
                                username = username,
                                recoveryCode = code,
                                newPassword = newPass,
                                onSuccess = onOk,
                                onError = onErr,
                            )
                        },
                        onContinueGuest = {
                            viewModel.continueAsGuest {
                                authOpenedManually = false
                                navController.navigate(SakuKuRoutes.BERANDA) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                }
                            }
                        },
                    )
                }

                composable(SakuKuRoutes.BERANDA) {
                    BerandaScreen(
                        state = state,
                        bottomContentPadding = bottomDockClearance,
                        loadAvatarSignedUrl = viewModel::getAvatarSignedUrl,
                        onToggleHideBalance = viewModel::toggleHideBalance,
                        onToggleDarkMode = viewModel::toggleDarkMode,
                        onOpenPeriodPicker = { showPeriodPicker = true },
                        onSyncNow = { viewModel.syncNow(silent = false) },
                        onNavigateRiwayat = { navigateTab(navController, SakuKuRoutes.RIWAYAT) },
                        onNavigateCatat = { navigateTab(navController, SakuKuRoutes.CATAT) },
                        onOpenScan = { navController.navigate(SakuKuRoutes.SCAN) },
                        onOpenVoice = { showVoiceSheet = true },
                        onOpenDetail = { id -> navController.navigate(SakuKuRoutes.detail(id)) },
                    )
                }

                composable(SakuKuRoutes.RIWAYAT) {
                    RiwayatScreen(
                        state = state,
                        bottomContentPadding = bottomDockClearance,
                        onOpenPeriodPicker = { showPeriodPicker = true },
                        onNavigateCatat = { navigateTab(navController, SakuKuRoutes.CATAT) },
                        onOpenDetail = { id -> navController.navigate(SakuKuRoutes.detail(id)) },
                    )
                }

                composable(SakuKuRoutes.CATAT) {
                    CatatScreen(
                        defaultKantong = state.prefs.defaultKantong,
                        bottomContentPadding = bottomDockClearance,
                        onOpenScan = { navController.navigate(SakuKuRoutes.SCAN) },
                        onOpenVoice = { showVoiceSheet = true },
                        onSave = { judul, nominal, tipe, kategori, kantong, catatan, isPrioritas, onCommitted ->
                            viewModel.saveTransaction(
                                judul = judul,
                                nominal = nominal,
                                tipe = tipe,
                                kategori = kategori,
                                kantong = kantong,
                                catatan = catatan,
                                isPrioritas = isPrioritas,
                                source = TxSource.MANUAL,
                                onDone = {
                                    onCommitted()
                                    navigateTab(navController, SakuKuRoutes.BERANDA)
                                },
                            )
                        },
                    )
                }

                composable(SakuKuRoutes.ANALISIS) {
                    AnalisisScreen(
                        state = state,
                        bottomContentPadding = bottomDockClearance,
                        onOpenPeriodPicker = { showPeriodPicker = true },
                        onOpenDetail = { id -> navController.navigate(SakuKuRoutes.detail(id)) },
                        onNavigateCatat = { navigateTab(navController, SakuKuRoutes.CATAT) },
                    )
                }

                composable(SakuKuRoutes.AKUN) {
                    AkunScreen(
                        state = state,
                        bottomContentPadding = bottomDockClearance,
                        loadAvatarSignedUrl = viewModel::getAvatarSignedUrl,
                        checkHasRecoveryCode = viewModel::hasRecoveryCode,
                        onGenerateRecoveryCode = viewModel::generateRecoveryCode,
                        onChangePassword = viewModel::changePasswordLoggedIn,
                        onPickAvatar = viewModel::saveAvatar,
                        onResetAvatar = viewModel::resetAvatar,
                        onSaveDisplayName = viewModel::saveDisplayName,
                        onSaveBudgetPreferences = viewModel::saveBudgetPreferences,
                        onToggleHideBalance = viewModel::toggleHideBalance,
                        onToggleNotifReader = viewModel::setNotifReaderEnabled,
                        onToggleNotifAutoSave = viewModel::setNotifAutoSave,
                        onToggleAllowedApp = viewModel::toggleAllowedNotifApp,
                        onSyncNow = { viewModel.syncNow(silent = false) },
                        onOpenAuth = {
                            authOpenedManually = true
                            navController.navigate(SakuKuRoutes.AUTH)
                        },
                        onSignOut = {
                            authOpenedManually = true
                            viewModel.signOut()
                            navController.navigate(SakuKuRoutes.AUTH) {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                        },
                    )
                }

                composable(
                    route = SakuKuRoutes.DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    val txFlow = remember(id) { viewModel.observeTransaction(id) }
                    val txWithItems by txFlow.collectAsStateWithLifecycle(initialValue = null)
                    var hasLoaded by remember(id) { mutableStateOf(false) }
                    LaunchedEffect(txFlow) {
                        txFlow.collect { hasLoaded = true }
                    }
                    DetailScreen(
                        data = txWithItems,
                        isLoading = !hasLoaded && txWithItems == null,
                        loadReceiptSignedUrl = viewModel::getReceiptSignedUrl,
                        onBack = { navController.popBackStack() },
                        onEdit = { editId -> navController.navigate(SakuKuRoutes.edit(editId)) },
                        onDelete = { deleteId ->
                            viewModel.deleteTransaction(deleteId) {
                                navController.popBackStack()
                            }
                        },
                    )
                }

                composable(
                    route = SakuKuRoutes.EDIT,
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    val txFlow = remember(id) { viewModel.observeTransaction(id) }
                    val txWithItems by txFlow.collectAsStateWithLifecycle(initialValue = null)
                    var hasLoaded by remember(id) { mutableStateOf(false) }
                    LaunchedEffect(txFlow) {
                        txFlow.collect { hasLoaded = true }
                    }
                    EditTransaksiScreen(
                        existing = txWithItems?.transaction,
                        isLoading = !hasLoaded && txWithItems == null,
                        onBack = { navController.popBackStack() },
                        onSave = { existing, judul, nominal, tipe, kategori, kantong, catatan, isPrioritas ->
                            viewModel.updateTransaction(
                                existing = existing,
                                judul = judul,
                                nominal = nominal,
                                tipe = tipe,
                                kategori = kategori,
                                kantong = kantong,
                                catatan = catatan,
                                isPrioritas = isPrioritas,
                                onDone = { navController.popBackStack() },
                            )
                        },
                    )
                }

                composable(SakuKuRoutes.SCAN) {
                    ScanReceiptScreen(
                        sharedImageUri = sharedImageUri,
                        onClearSharedImage = { viewModel.setSharedImageUri(null) },
                        defaultKantong = state.prefs.defaultKantong,
                        compressReceipt = viewModel::compressReceipt,
                        parseReceiptSmart = viewModel::parseReceiptSmart,
                        onSaveParsed = { judul, nominal, tipe, kategori, kantong, catatan, isPrioritas, localPath, items ->
                            viewModel.saveTransaction(
                                judul = judul,
                                nominal = nominal,
                                tipe = tipe,
                                kategori = kategori,
                                kantong = kantong,
                                catatan = catatan,
                                isPrioritas = isPrioritas,
                                source = TxSource.OCR,
                                receiptLocalPath = localPath,
                                items = items,
                                onDone = {
                                    navController.popBackStack()
                                    navigateTab(navController, SakuKuRoutes.BERANDA)
                                },
                            )
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
                }

                AnimatedVisibility(
                    visible = showBottomDock,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ProgressiveBlurEdge(
                            backdrop = rootBackdrop,
                            tint = screenBackground,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(systemStatusTop + 16.dp),
                            fromTop = true,
                        )
                        ProgressiveBlurEdge(
                            backdrop = rootBackdrop,
                            tint = screenBackground,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(systemNavBottom + 54.dp),
                            fromTop = false,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showBottomDock,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 2 },
                    exit = fadeOut(tween(120)) + slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    val selectedTabIndex = pendingTabIndex ?: tabRoutes.indexOf(currentRoute).coerceAtLeast(0)
                    LiquidTabBar(
                        items = navItems,
                        selected = selectedTabIndex,
                        onSelect = { idx ->
                            val targetRoute = tabRoutes.getOrNull(idx) ?: return@LiquidTabBar
                            pendingTabIndex = idx
                            if (targetRoute != currentRoute) {
                                navigateTab(navController, targetRoute)
                            }
                        },
                        backdrop = rootBackdrop,
                        activePillColor = if (state.prefs.darkMode) LimeAccent else PinePrimary,
                        activeInkColor = if (state.prefs.darkMode) PineDeep else Color.White,
                        heldInkColor = if (state.prefs.darkMode) LimeAccent else PinePrimary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // material-glass frosted LiquidSheet for period selection (replaces ModalBottomSheet)
                PeriodPickerSheet(
                    visible = showPeriodPicker,
                    backdrop = rootBackdrop,
                    options = state.periodOptions,
                    selected = state.selectedPeriod,
                    onSelect = viewModel::selectPeriod,
                    onDismiss = { showPeriodPicker = false },
                )

                // Dynamic-Island frosted banner toast with icon and tap-to-dismiss
                LiquidToast(
                    visible = showToast,
                    message = toastMessage,
                    onDismiss = { showToast = false },
                )

                // Hosting layer for LiquidAlert, LiquidMenu, LiquidToast (must be last sibling of backdrop)
                GlassOverlayLayer(overlays, rootBackdrop)
            }
        }
    }

    if (showVoiceSheet) {
        VoiceInputSheet(
            parseVoiceSmart = viewModel::parseVoiceSmart,
            onSaveAll = { items ->
                viewModel.saveTransactionsBatch(items, TxSource.VOICE) {
                    showVoiceSheet = false
                    if (currentRoute != SakuKuRoutes.BERANDA) {
                        navigateTab(navController, SakuKuRoutes.BERANDA)
                    }
                }
            },
            onDismiss = { showVoiceSheet = false },
        )
    }
}

private fun navigateTab(navController: NavController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
