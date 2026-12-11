package com.example

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AppHeader
import com.example.ui.components.BottomNavBar
import com.example.ui.components.FullScreenModalHost
import com.example.ui.components.SideNavRail
import com.example.ui.dialogs.*
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Force native RTL on the activity window decorView BEFORE rendering to eliminate LTR->RTL jump (#20)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        enableEdgeToEdge()
        setContent {
            val themePalette by viewModel.themePalette.collectAsStateWithLifecycle()
            val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
            val fontScale by viewModel.fontScale.collectAsStateWithLifecycle()

            MyApplicationTheme(
                palette = themePalette,
                darkMode = darkMode,
                fontScale = fontScale
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NetTaminApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun NetTaminApp(viewModel: AppViewModel) {
    val branchesLoaded by viewModel.branchesLoaded.collectAsStateWithLifecycle()
    val allBranches by viewModel.allBranches.collectAsStateWithLifecycle()
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val openTicketCount by viewModel.openTicketCount.collectAsStateWithLifecycle()
    val totalAlertCount by viewModel.totalAlertCount.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    // Dialog states
    val addEditAsset by viewModel.showAddEditAssetDialog.collectAsStateWithLifecycle()
    val detailAsset by viewModel.showAssetDetailDialog.collectAsStateWithLifecycle()
    val transferAsset by viewModel.showTransferDialog.collectAsStateWithLifecycle()
    val addTicketForAsset by viewModel.showAddTicketDialog.collectAsStateWithLifecycle()
    val showNewTicketPicker by viewModel.showNewTicketPickerDialog.collectAsStateWithLifecycle()
    val editTicket by viewModel.showEditTicketDialog.collectAsStateWithLifecycle()
    val addEditEmployee by viewModel.showAddEmployeeDialog.collectAsStateWithLifecycle()
    val showBarcodeModal by viewModel.showBarcodeScanModal.collectAsStateWithLifecycle()
    val editNode by viewModel.showEditNodeDialog.collectAsStateWithLifecycle()
    val addEditLocation by viewModel.showAddLocationDialog.collectAsStateWithLifecycle()
    val showSystemStatus by viewModel.showSystemStatusDialog.collectAsStateWithLifecycle()
    val showBranchSwitcher by viewModel.showBranchSwitcherDialog.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearToast()
        }
    }

    // Wait briefly until initial Room branch query resolves so we never flicker onboarding screen
    if (!branchesLoaded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // Commercial First-Launch Flow: 100% empty database -> Branch Onboarding Screen
    if (allBranches.isEmpty() || activeBranch == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            BranchOnboardingScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    val isSubScreen = currentTab in listOf(
        ScreenTab.Employees,
        ScreenTab.Locations,
        ScreenTab.Consumables,
        ScreenTab.Reports,
        ScreenTab.PresetsManager,
        ScreenTab.UsbSync,
        ScreenTab.Branches,
        ScreenTab.Settings
    )

    // Handle Android system back button cleanly for all secondary screens
    BackHandler(enabled = currentTab != ScreenTab.Dashboard) {
        when {
            isSubScreen -> viewModel.navigateTo(ScreenTab.MoreMenu)
            else -> viewModel.navigateTo(ScreenTab.Dashboard)
        }
    }

    val darkModeSetting by viewModel.darkMode.collectAsStateWithLifecycle()
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val isDarkActive = when (darkModeSetting) {
        com.example.ui.theme.AppDarkMode.DARK -> true
        com.example.ui.theme.AppDarkMode.LIGHT -> false
        com.example.ui.theme.AppDarkMode.SYSTEM -> systemDark
    }
    val onToggleDarkMode: () -> Unit = {
        viewModel.setDarkMode(
            if (isDarkActive) com.example.ui.theme.AppDarkMode.LIGHT
            else com.example.ui.theme.AppDarkMode.DARK
        )
    }

    // Root container: FullScreenModalHost covers Scaffold cleanly with native Activity insets,
    // while SnackbarHost floats on top so feedback toasts remain visible over full-screen modals.
    Box(modifier = Modifier.fillMaxSize()) {
        FullScreenModalHost {
            // Adaptive Layout using BoxWithConstraints (Phone: BottomNavBar | Tablet >= 700.dp: SideNavRail)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 700.dp

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(durationMillis = 180),
                label = "tabTransition",
                modifier = contentModifier
            ) { tab ->
                when (tab) {
                    ScreenTab.Dashboard -> DashboardScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.AssetCatalog -> AssetCatalogScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.NetworkAndNodes -> NetworkAndNodesScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.Maintenance -> MaintenanceScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.MoreMenu -> MoreMenuScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.Employees -> EmployeesScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.Locations -> LocationsScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.Consumables -> ConsumablesScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.Reports -> ReportsAndExcelScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.PresetsManager -> PresetsManagerScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.UsbSync -> UsbSyncScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.Branches -> BranchesScreen(viewModel = viewModel, isTablet = isTablet)
                    ScreenTab.Settings -> SettingsScreen(viewModel = viewModel, isTablet = isTablet)
                }
            }
        }

        if (isTablet) {
            Row(modifier = Modifier.fillMaxSize()) {
                SideNavRail(
                    currentTab = currentTab,
                    openTicketCount = openTicketCount,
                    onTabSelected = { viewModel.navigateTo(it) }
                )
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        AppHeader(
                            currentTab = currentTab,
                            branchName = activeBranch?.branchName ?: "",
                            branchCode = activeBranch?.branchCode ?: "",
                            alertCount = totalAlertCount,
                            isDarkMode = isDarkActive,
                            onToggleDarkMode = onToggleDarkMode,
                            onBackClick = if (isSubScreen) {
                                { viewModel.navigateTo(ScreenTab.MoreMenu) }
                            } else null,
                            onBranchClick = { viewModel.showBranchSwitcherDialog.value = true },
                            onSearchClick = { viewModel.showBarcodeScanModal.value = true },
                            onNotificationClick = { viewModel.showSystemStatusDialog.value = true }
                        )
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    mainContent(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    AppHeader(
                        currentTab = currentTab,
                        branchName = activeBranch?.branchName ?: "",
                        branchCode = activeBranch?.branchCode ?: "",
                        alertCount = totalAlertCount,
                        isDarkMode = isDarkActive,
                        onToggleDarkMode = onToggleDarkMode,
                        onBackClick = if (isSubScreen) {
                            { viewModel.navigateTo(ScreenTab.MoreMenu) }
                        } else null,
                        onBranchClick = { viewModel.showBranchSwitcherDialog.value = true },
                        onSearchClick = { viewModel.showBarcodeScanModal.value = true },
                        onNotificationClick = { viewModel.showSystemStatusDialog.value = true }
                    )
                },
                bottomBar = {
                    BottomNavBar(
                        currentTab = currentTab,
                        openTicketCount = openTicketCount,
                        onTabSelected = { viewModel.navigateTo(it) }
                    )
                },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                mainContent(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }

    // ==================== GLOBAL MODALS & DIALOGS ====================
    addEditAsset?.let { asset ->
        AssetEditDialog(
            initialAsset = asset,
            viewModel = viewModel,
            onDismiss = { viewModel.showAddEditAssetDialog.value = null }
        )
    }

    detailAsset?.let { asset ->
        AssetDetailAndTimelineDialog(
            asset = asset,
            viewModel = viewModel,
            onDismiss = { viewModel.showAssetDetailDialog.value = null }
        )
    }

    transferAsset?.let { asset ->
        AssetTransferDialog(
            asset = asset,
            viewModel = viewModel,
            onDismiss = { viewModel.showTransferDialog.value = null }
        )
    }

    addTicketForAsset?.let { asset ->
        MaintenanceTicketDialog(
            preselectedAsset = asset,
            viewModel = viewModel,
            onDismiss = { viewModel.showAddTicketDialog.value = null }
        )
    }

    if (showNewTicketPicker) {
        MaintenanceTicketDialog(
            preselectedAsset = null,
            viewModel = viewModel,
            onDismiss = { viewModel.showNewTicketPickerDialog.value = false }
        )
    }

    editTicket?.let { tk ->
        MaintenanceTicketDialog(
            existingTicket = tk,
            viewModel = viewModel,
            onDismiss = { viewModel.showEditTicketDialog.value = null }
        )
    }

    addEditEmployee?.let { emp ->
        EmployeeDialog(
            initialEmployee = emp,
            viewModel = viewModel,
            onDismiss = { viewModel.showAddEmployeeDialog.value = null }
        )
    }

    if (showBarcodeModal) {
        BarcodeScannerModal(
            viewModel = viewModel,
            onDismiss = { viewModel.showBarcodeScanModal.value = false }
        )
    }

    editNode?.let { node ->
        EditNodeDialog(
            node = node,
            viewModel = viewModel,
            onDismiss = { viewModel.showEditNodeDialog.value = null }
        )
    }

    addEditLocation?.let { loc ->
        LocationDialog(
            initialLocation = loc,
            viewModel = viewModel,
            onDismiss = { viewModel.showAddLocationDialog.value = null }
        )
    }

    if (showSystemStatus) {
        SystemStatusDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showSystemStatusDialog.value = false }
        )
    }

    if (showBranchSwitcher) {
        BranchSwitcherDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showBranchSwitcherDialog.value = false }
        )
    }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp)
        )
    }
}
