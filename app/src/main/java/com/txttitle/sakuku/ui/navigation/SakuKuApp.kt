package com.txttitle.sakuku.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.txttitle.sakuku.ui.components.GlassSlidingNavBar
import com.txttitle.sakuku.ui.components.NavDockItem
import com.txttitle.sakuku.ui.components.PeriodPickerSheet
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
import dev.chrisbanes.haze.HazeState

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

    fun detail(id: String) = "detail/$id"
    fun edit(id: String) = "edit/$id"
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
    val state by viewModel.uiState.collectAsState()
    val sharedImageUri by viewModel.pendingSharedImageUri.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = remember { HazeState() }

    var showPeriodPicker by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var splashDone by remember { mutableStateOf(false) }

    val navItems = remember {
        listOf(
            NavDockItem(SakuKuRoutes.BERANDA, "Beranda", Icons.Rounded.Home),
            NavDockItem(SakuKuRoutes.RIWAYAT, "Riwayat", Icons.AutoMirrored.Rounded.ReceiptLong),
            NavDockItem(SakuKuRoutes.CATAT, "Catat", Icons.Rounded.Add, isAccentCenter = true),
            NavDockItem(SakuKuRoutes.ANALISIS, "Analisis", Icons.Rounded.BarChart),
            NavDockItem(SakuKuRoutes.AKUN, "Akun", Icons.Rounded.Person),
        )
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(splashDone, deepLinkRoute, deepLinkTxId, sharedImageUri) {
        if (!splashDone) return@LaunchedEffect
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
    val selectedTabIndex = navItems.indexOfFirst { it.route == currentRoute }
    val showBottomDock = selectedTabIndex >= 0

    LaunchedEffect(currentRoute, state.prefs.darkMode) {
        onDarkStatusBarChanged(state.prefs.darkMode || currentRoute == SakuKuRoutes.AUTH)
    }

    // Real dynamic scroll clearance so last item on every tab sits cleanly above the raised floating capsule dock
    val systemNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomDockClearance = systemNavBottom + 120.dp

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = if (showBottomDock) 94.dp else 16.dp),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = SakuKuRoutes.SPLASH,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 28 } },
                exitTransition = { fadeOut(tween(140)) },
                popEnterTransition = { fadeIn(tween(180)) },
                popExitTransition = { fadeOut(tween(160)) },
            ) {
                composable(SakuKuRoutes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            splashDone = true
                            val target = if (state.isLoggedIn || state.prefs.guestMode) {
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
                        isLoading = state.isSyncing,
                        onSignIn = { email, password, onErr ->
                            viewModel.signIn(
                                email = email,
                                password = password,
                                onSuccess = {
                                    navController.navigate(SakuKuRoutes.BERANDA) {
                                        popUpTo(SakuKuRoutes.AUTH) { inclusive = true }
                                    }
                                },
                                onError = onErr,
                            )
                        },
                        onSignUp = { name, email, password, onOk, onErr ->
                            viewModel.signUp(
                                displayName = name,
                                email = email,
                                password = password,
                                onSuccess = { msg ->
                                    if (viewModel.uiState.value.isLoggedIn) {
                                        navController.navigate(SakuKuRoutes.BERANDA) {
                                            popUpTo(SakuKuRoutes.AUTH) { inclusive = true }
                                        }
                                    } else {
                                        onOk(msg)
                                    }
                                },
                                onError = onErr,
                            )
                        },
                        onContinueGuest = {
                            viewModel.continueAsGuest {
                                navController.navigate(SakuKuRoutes.BERANDA) {
                                    popUpTo(SakuKuRoutes.AUTH) { inclusive = true }
                                }
                            }
                        },
                    )
                }

                composable(SakuKuRoutes.BERANDA) {
                    BerandaScreen(
                        state = state,
                        hazeState = hazeState,
                        bottomContentPadding = bottomDockClearance,
                        onToggleHideBalance = viewModel::toggleHideBalance,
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
                        hazeState = hazeState,
                        bottomContentPadding = bottomDockClearance,
                        onOpenPeriodPicker = { showPeriodPicker = true },
                        onNavigateCatat = { navigateTab(navController, SakuKuRoutes.CATAT) },
                        onOpenDetail = { id -> navController.navigate(SakuKuRoutes.detail(id)) },
                    )
                }

                composable(SakuKuRoutes.CATAT) {
                    CatatScreen(
                        defaultKantong = state.prefs.defaultKantong,
                        hazeState = hazeState,
                        bottomContentPadding = bottomDockClearance,
                        onOpenScan = { navController.navigate(SakuKuRoutes.SCAN) },
                        onOpenVoice = { showVoiceSheet = true },
                        onSave = { judul, nominal, tipe, kategori, kantong, catatan, isPrioritas ->
                            viewModel.saveTransaction(
                                judul = judul,
                                nominal = nominal,
                                tipe = tipe,
                                kategori = kategori,
                                kantong = kantong,
                                catatan = catatan,
                                isPrioritas = isPrioritas,
                                source = TxSource.MANUAL,
                                onDone = { navigateTab(navController, SakuKuRoutes.BERANDA) },
                            )
                        },
                    )
                }

                composable(SakuKuRoutes.ANALISIS) {
                    AnalisisScreen(
                        state = state,
                        hazeState = hazeState,
                        bottomContentPadding = bottomDockClearance,
                        onOpenPeriodPicker = { showPeriodPicker = true },
                        onOpenDetail = { id -> navController.navigate(SakuKuRoutes.detail(id)) },
                        onNavigateCatat = { navigateTab(navController, SakuKuRoutes.CATAT) },
                    )
                }

                composable(SakuKuRoutes.AKUN) {
                    AkunScreen(
                        state = state,
                        hazeState = hazeState,
                        bottomContentPadding = bottomDockClearance,
                        onSaveDisplayName = viewModel::saveDisplayName,
                        onSaveBudgetPreferences = viewModel::saveBudgetPreferences,
                        onToggleDarkMode = viewModel::toggleDarkMode,
                        onToggleNotifReader = viewModel::setNotifReaderEnabled,
                        onToggleNotifAutoSave = viewModel::setNotifAutoSave,
                        onToggleAllowedApp = viewModel::toggleAllowedNotifApp,
                        onSyncNow = { viewModel.syncNow(silent = false) },
                        onOpenAuth = { navController.navigate(SakuKuRoutes.AUTH) },
                        onSignOut = {
                            viewModel.signOut()
                            navController.navigate(SakuKuRoutes.AUTH) {
                                popUpTo(SakuKuRoutes.BERANDA) { inclusive = true }
                            }
                        },
                    )
                }

                composable(
                    route = SakuKuRoutes.DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    val txWithItems by viewModel.observeTransaction(id).collectAsState(initial = null)
                    DetailScreen(
                        data = txWithItems,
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
                    val txWithItems by viewModel.observeTransaction(id).collectAsState(initial = null)
                    EditTransaksiScreen(
                        existing = txWithItems?.transaction,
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

            if (showBottomDock) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    GlassSlidingNavBar(
                        items = navItems,
                        selectedIndex = selectedTabIndex,
                        hazeState = hazeState,
                        onSelect = { item -> navigateTab(navController, item.route) },
                    )
                }
            }
        }
    }

    if (showPeriodPicker) {
        PeriodPickerSheet(
            options = state.periodOptions,
            selected = state.selectedPeriod,
            onSelect = viewModel::selectPeriod,
            onDismiss = { showPeriodPicker = false },
        )
    }

    if (showVoiceSheet) {
        VoiceInputSheet(
            parseVoiceSmart = viewModel::parseVoiceSmart,
            onSaveAll = { items ->
                items.forEach { dto ->
                    viewModel.saveTransaction(
                        judul = dto.judul,
                        nominal = dto.nominal,
                        tipe = dto.tipe,
                        kategori = dto.kategori,
                        kantong = dto.kantong,
                        catatan = dto.catatan,
                        isPrioritas = dto.isPrioritas,
                        source = TxSource.VOICE,
                    )
                }
                showVoiceSheet = false
                if (currentRoute != SakuKuRoutes.BERANDA) {
                    navigateTab(navController, SakuKuRoutes.BERANDA)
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
