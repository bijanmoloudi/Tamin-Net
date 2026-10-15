package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.AppHeader
import com.example.ui.components.BottomNavBar
import com.example.ui.dialogs.*
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                MainAppContent(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainAppContent(viewModel: AppViewModel) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    // Show native Toast when triggered
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    val isSubScreen = currentTab in listOf(
        ScreenTab.Employees,
        ScreenTab.Locations,
        ScreenTab.Reports,
        ScreenTab.Settings
    )

    val branchName by viewModel.branchName.collectAsState()

    Scaffold(
        topBar = {
            AppHeader(
                currentTab = currentTab,
                branchName = branchName,
                onBackClick = if (isSubScreen) {
                    { viewModel.navigateTo(ScreenTab.MoreMenu) }
                } else null,
                onSearchClick = {
                    if (currentTab != ScreenTab.AssetCatalog) {
                        viewModel.navigateTo(ScreenTab.AssetCatalog)
                    }
                },
                onNotificationClick = {
                    viewModel.showToast("مرکز پایش تجهیزات فعال است.")
                }
            )
        },
        bottomBar = {
            BottomNavBar(
                currentTab = currentTab,
                onTabSelected = { viewModel.navigateTo(it) }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith
                            fadeOut(animationSpec = tween(180))
                },
                label = "screen_transition"
            ) { targetTab ->
                when (targetTab) {
                    ScreenTab.Dashboard -> DashboardScreen(viewModel = viewModel)
                    ScreenTab.AssetCatalog -> AssetCatalogScreen(viewModel = viewModel)
                    ScreenTab.NetworkAndNodes -> NetworkAndNodesScreen(viewModel = viewModel)
                    ScreenTab.Maintenance -> MaintenanceScreen(viewModel = viewModel)
                    ScreenTab.MoreMenu -> MoreMenuScreen(viewModel = viewModel)
                    ScreenTab.Employees -> EmployeesScreen(viewModel = viewModel)
                    ScreenTab.Locations -> LocationsScreen(viewModel = viewModel)
                    ScreenTab.Reports -> ReportsAndExcelScreen(viewModel = viewModel)
                    ScreenTab.Settings -> SettingsScreen(viewModel = viewModel)
                }
            }
        }
    }

    // Modal Dialogs
    val editAsset by viewModel.showAddEditAssetDialog.collectAsState()
    editAsset?.let { asset ->
        AssetEditDialog(
            initialAsset = asset,
            viewModel = viewModel,
            onDismiss = { viewModel.showAddEditAssetDialog.value = null }
        )
    }

    val detailAsset by viewModel.showAssetDetailDialog.collectAsState()
    detailAsset?.let { asset ->
        AssetDetailAndTimelineDialog(
            asset = asset,
            viewModel = viewModel,
            onDismiss = { viewModel.showAssetDetailDialog.value = null }
        )
    }

    val transferAsset by viewModel.showTransferDialog.collectAsState()
    transferAsset?.let { asset ->
        AssetTransferDialog(
            asset = asset,
            viewModel = viewModel,
            onDismiss = { viewModel.showTransferDialog.value = null }
        )
    }

    val ticketAsset by viewModel.showAddTicketDialog.collectAsState()
    ticketAsset?.let { asset ->
        MaintenanceTicketDialog(
            preselectedAsset = asset,
            viewModel = viewModel,
            onDismiss = { viewModel.showAddTicketDialog.value = null }
        )
    }

    val editTicket by viewModel.showEditTicketDialog.collectAsState()
    editTicket?.let { ticket ->
        MaintenanceTicketDialog(
            existingTicket = ticket,
            viewModel = viewModel,
            onDismiss = { viewModel.showEditTicketDialog.value = null }
        )
    }

    val showScanModal by viewModel.showBarcodeScanModal.collectAsState()
    if (showScanModal) {
        BarcodeScannerModal(
            viewModel = viewModel,
            onDismiss = { viewModel.showBarcodeScanModal.value = false }
        )
    }

    val editEmployee by viewModel.showAddEmployeeDialog.collectAsState()
    editEmployee?.let { emp ->
        EmployeeDialog(
            initialEmployee = emp,
            viewModel = viewModel,
            onDismiss = { viewModel.showAddEmployeeDialog.value = null }
        )
    }

    val showAddLocation by viewModel.showAddLocationDialog.collectAsState()
    if (showAddLocation) {
        LocationDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showAddLocationDialog.value = false }
        )
    }

    val editNode by viewModel.showEditNodeDialog.collectAsState()
    editNode?.let { node ->
        EditNodeDialog(
            node = node,
            viewModel = viewModel,
            onDismiss = { viewModel.showEditNodeDialog.value = null }
        )
    }
}
