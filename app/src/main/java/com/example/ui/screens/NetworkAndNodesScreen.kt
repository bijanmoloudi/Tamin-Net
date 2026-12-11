package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.data.local.entities.NetworkNodeEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NetworkAndNodesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val extras = LocalThemeExtras.current
    val activeBranch by viewModel.activeBranch.collectAsState()
    val availablePanels by viewModel.availablePanels.collectAsState()
    val selectedPanel by viewModel.selectedPatchPanel.collectAsState()
    val panelNodes by viewModel.currentPanelNodes.collectAsState()
    val allBranchNodes by viewModel.allBranchNodes.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allEmployees by viewModel.allEmployees.collectAsState()
    val selectedNode by viewModel.selectedNode.collectAsState()
    val activeNodeCount by viewModel.activeNodeCount.collectAsState()
    val idleNodeCount by viewModel.idleNodeCount.collectAsState()
    val reservedNodeCount by viewModel.reservedNodeCount.collectAsState()
    val faultyNodeCount by viewModel.faultyNodeCount.collectAsState()
    val ipConflicts by viewModel.ipConflicts.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()

    val assetsByNodeCode = remember(allAssets) {
        allAssets
            .filter { it.networkNode.isNotBlank() }
            .groupBy { it.networkNode.trim().uppercase() }
    }
    val employeesById = remember(allEmployees) {
        allEmployees.associateBy { it.id }
    }

    val rackOptions = remember(allOptions) {
        val dbRacks = allOptions
            .filter { it.category == BranchPresets.OPT_RACK }
            .map { it.optionValue.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        if (dbRacks.isNotEmpty()) dbRacks else BranchPresets.commonRacks
    }

    val distinctNodeRacks = remember(allBranchNodes) {
        allBranchNodes
            .map { it.rackLocation.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    val searchQuery by viewModel.networkSearchQuery.collectAsState()
    var rackFilter by remember { mutableStateOf("همه") }
    var statusFilter by remember { mutableStateOf("همه") }
    var showOnlyOccupiedList by remember { mutableStateOf(true) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showPhoneInspectorSheet by remember { mutableStateOf(false) }
    var showCreatePanelDialog by remember { mutableStateOf(false) }
    var panelToRename by remember { mutableStateOf<String?>(null) }
    var panelToDelete by remember { mutableStateOf<String?>(null) }
    var nodeToReset by remember { mutableStateOf<NetworkNodeEntity?>(null) }

    val activeFilterCount = (if (rackFilter != "همه") 1 else 0) + (if (statusFilter != "همه") 1 else 0)
    val isGlobalFilterActive = searchQuery.isNotBlank() || activeFilterCount > 0
    val conflictingIps = remember(ipConflicts) {
        ipConflicts.map { it.ipAddress.trim() }.filter { it.isNotBlank() }.toSet()
    }

    val filteredGlobalNodes = remember(allBranchNodes, assetsByNodeCode, searchQuery, rackFilter, statusFilter) {
        val q = DateUtils.toEnglishDigits(searchQuery).trim()
        allBranchNodes.filter { node ->
            val linkedAssets = assetsByNodeCode[node.nodeCode.trim().uppercase()].orEmpty()
            val matchesQuery = if (q.isEmpty()) true else {
                node.nodeCode.contains(q, ignoreCase = true) ||
                    node.patchPanel.contains(q, ignoreCase = true) ||
                    node.connectedDeviceTitle.contains(q, ignoreCase = true) ||
                    node.secondaryConnectedDeviceTitle.contains(q, ignoreCase = true) ||
                    node.secondaryAssetIpAddress.contains(q, ignoreCase = true) ||
                    node.hostName.contains(q, ignoreCase = true) ||
                    node.ipAddress.contains(q, ignoreCase = true) ||
                    BranchPresets.formatIpDisplay(node.ipAddress).contains(q, ignoreCase = true) ||
                    node.secondaryIpAddress.contains(q, ignoreCase = true) ||
                    node.locationOrUser.contains(q, ignoreCase = true) ||
                    node.rackLocation.contains(q, ignoreCase = true) ||
                    linkedAssets.any {
                        it.assetCode.contains(q, ignoreCase = true) ||
                            it.hostName.contains(q, ignoreCase = true) ||
                            it.ipAddress.contains(q, ignoreCase = true) ||
                            it.brand.contains(q, ignoreCase = true) ||
                            it.model.contains(q, ignoreCase = true)
                    }
            }
            val matchesRack = rackFilter == "همه" || node.rackLocation.trim() == rackFilter
            val matchesStatus = when (statusFilter) {
                "فعال" -> node.status == "active"
                "آزاد" -> node.status == "idle"
                "رزرو" -> node.status == "reserved"
                "معیوب", "خراب" -> node.status == "faulty"
                else -> true
            }
            matchesQuery && matchesRack && matchesStatus
        }
    }

    val displayedNodes = if (isGlobalFilterActive) filteredGlobalNodes else panelNodes
    val directoryNodes = remember(displayedNodes, showOnlyOccupiedList, isGlobalFilterActive) {
        if (isGlobalFilterActive || !showOnlyOccupiedList) {
            displayedNodes
        } else {
            displayedNodes.filter { it.status != "idle" }
        }
    }

    LaunchedEffect(selectedNode) {
        if (selectedNode == null) {
            showPhoneInspectorSheet = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("network_nodes_screen")
    ) {
        // Slim Canvas-Integrated Controls Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isTablet) 24.dp else 14.dp)
                .padding(top = 6.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Subnet Range + 4-dot LED Summary Strip
            val primaryIpRange = BranchPresets.formatIpPrefixDisplay(activeBranch?.subnetPrefix)
            val secondaryIpRange = BranchPresets.formatIpPrefixOrEmpty(activeBranch?.secondarySubnetPrefix)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lan,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "رنج IP:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = listOfNotNull(
                                primaryIpRange.ifBlank { "---" },
                                secondaryIpRange.takeIf { it.isNotBlank() }
                            ).joinToString(" | "),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("network_legend_grid_card")
                ) {
                    NetworkMiniLegend(count = activeNodeCount, color = extras.success)
                    NetworkMiniLegend(count = idleNodeCount, color = MaterialTheme.colorScheme.outline)
                    if (reservedNodeCount > 0) {
                        NetworkMiniLegend(count = reservedNodeCount, color = extras.warning)
                    }
                    if (faultyNodeCount > 0) {
                        NetworkMiniLegend(count = faultyNodeCount, color = extras.error)
                    }
                }
            }

            // IP Conflict Alert Strip
            if (ipConflicts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extras.errorContainer,
                    border = BorderStroke(0.75.dp, extras.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("network_ip_conflict_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = extras.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "تداخل IP: " + ipConflicts.joinToString(" | ") { "${it.ipAddress} (${it.assetCodes.joinToString("، ")})" },
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.error,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (availablePanels.isNotEmpty()) {
                ModernSearchBarRow(
                    query = searchQuery,
                    onQueryChange = { viewModel.setNetworkSearchQuery(it) },
                    placeholder = "جستجو نود، IP، Hostname یا کاربر...",
                    searchTestTag = "network_search_input",
                    activeFilterCount = activeFilterCount,
                    onFilterClick = { showFilterSheet = true },
                    filterTestTag = "network_filter_btn",
                    overflowContent = {
                        Surface(
                            onClick = { showToolsSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("network_tools_overflow_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "ابزارهای نقشه شبکه",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )

                // Sleek Patch Panel Capsule Tabs + Inline "+ پنل جدید"
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(availablePanels) { panel ->
                        val isSelected = !isGlobalFilterActive && panel == selectedPanel
                        Surface(
                            onClick = {
                                viewModel.setNetworkSearchQuery("")
                                rackFilter = "همه"
                                statusFilter = "همه"
                                viewModel.selectPatchPanel(panel)
                            },
                            shape = RoundedCornerShape(11.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            shadowElevation = if (!extras.isDark && !isSelected) 0.5.dp else 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Dns,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "پنل $panel",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = { showCreatePanelDialog = true },
                            shape = RoundedCornerShape(11.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.testTag("fab_add_patch_panel")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "افزودن پچ‌پنل",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "پنل جدید",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Body Content
        if (availablePanels.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ModernEmptyState(
                    icon = Icons.Rounded.Lan,
                    title = "هنوز پچ‌پنلی تعریف نشده است",
                    subtitle = "با یک لمس پچ‌پنل ۲۴ یا ۴۸ پورت رک شعبه را بسازید و پورت‌ها را به تجهیزات و پرسنل متصل کنید.",
                    iconTint = MaterialTheme.colorScheme.secondary,
                    actionLabel = "ایجاد سریع پچ‌پنل A (۲۴ پورت)",
                    onAction = {
                        viewModel.createPatchPanel("A", 24, rackOptions.firstOrNull() ?: "رک سوئیچ‌ها")
                    },
                    actionTestTag = "quick_seed_panel_a_btn"
                )
            }
        } else if (isTablet) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1.4f),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        PatchPanelLedMatrixCard(
                            titleOverride = if (isGlobalFilterActive) "نتایج فیلتر (${DateUtils.formatNumber(filteredGlobalNodes.size)} پورت)" else null,
                            panelName = selectedPanel ?: "",
                            nodes = displayedNodes,
                            selectedNode = selectedNode,
                            assetsByNodeCode = assetsByNodeCode,
                            conflictingIps = conflictingIps,
                            columns = 8,
                            onNodeClick = { viewModel.selectNode(it) },
                            onClearFilters = if (isGlobalFilterActive) {
                                {
                                    viewModel.setNetworkSearchQuery("")
                                    rackFilter = "همه"
                                    statusFilter = "همه"
                                }
                            } else null
                        )
                    }
                    item {
                        ConnectedNodesDirectoryCard(
                            nodes = directoryNodes,
                            totalPanelCount = displayedNodes.size,
                            selectedNode = selectedNode,
                            assetsByNodeCode = assetsByNodeCode,
                            conflictingIps = conflictingIps,
                            showOnlyOccupied = showOnlyOccupiedList,
                            isGlobalFilterActive = isGlobalFilterActive,
                            onToggleFilter = { showOnlyOccupiedList = it },
                            onNodeClick = { viewModel.selectNode(it) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(0.95f),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        ModernCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("node_inspector_card")
                        ) {
                            NodeInspectorContent(
                                node = selectedNode,
                                linkedAssets = selectedNode?.let { assetsByNodeCode[it.nodeCode.trim().uppercase()] }.orEmpty(),
                                employeesById = employeesById,
                                conflictingIps = conflictingIps,
                                onEdit = { viewModel.showEditNodeDialog.value = it },
                                onToggleStatus = { viewModel.togglePortStatus(it) },
                                onResetIdle = { nodeToReset = it },
                                onCopyFeedback = { viewModel.showToast(it) }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    PatchPanelLedMatrixCard(
                        titleOverride = if (isGlobalFilterActive) "نتایج فیلتر (${DateUtils.formatNumber(filteredGlobalNodes.size)} پورت)" else null,
                        panelName = selectedPanel ?: "",
                        nodes = displayedNodes,
                        selectedNode = selectedNode,
                        assetsByNodeCode = assetsByNodeCode,
                        conflictingIps = conflictingIps,
                        columns = 6,
                        onNodeClick = {
                            viewModel.selectNode(it)
                            showPhoneInspectorSheet = true
                        },
                        onClearFilters = if (isGlobalFilterActive) {
                            {
                                viewModel.setNetworkSearchQuery("")
                                rackFilter = "همه"
                                statusFilter = "همه"
                            }
                        } else null
                    )
                }
                item {
                    ConnectedNodesDirectoryCard(
                        nodes = directoryNodes,
                        totalPanelCount = displayedNodes.size,
                        selectedNode = selectedNode,
                        assetsByNodeCode = assetsByNodeCode,
                        conflictingIps = conflictingIps,
                        showOnlyOccupied = showOnlyOccupiedList,
                        isGlobalFilterActive = isGlobalFilterActive,
                        onToggleFilter = { showOnlyOccupiedList = it },
                        onNodeClick = {
                            viewModel.selectNode(it)
                            showPhoneInspectorSheet = true
                        }
                    )
                }
            }
        }
    }

    // Phone Port Inspector BottomSheet
    if (!isTablet && showPhoneInspectorSheet && selectedNode != null) {
        val currentNode = selectedNode!!
        ModernBottomSheet(
            onDismissRequest = { showPhoneInspectorSheet = false },
            title = "جزئیات پورت ${currentNode.nodeCode}",
            subtitle = currentNode.rackLocation.ifBlank { "رک سوئیچ‌ها" }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("node_inspector_card")
            ) {
                NodeInspectorContent(
                    node = currentNode,
                    linkedAssets = assetsByNodeCode[currentNode.nodeCode.trim().uppercase()].orEmpty(),
                    employeesById = employeesById,
                    conflictingIps = conflictingIps,
                    hideHeader = true,
                    onEdit = {
                        showPhoneInspectorSheet = false
                        viewModel.showEditNodeDialog.value = it
                    },
                    onToggleStatus = { viewModel.togglePortStatus(it) },
                    onResetIdle = {
                        showPhoneInspectorSheet = false
                        nodeToReset = it
                    },
                    onCopyFeedback = { viewModel.showToast(it) }
                )
            }
        }
    }

    // Filter BottomSheet
    if (showFilterSheet) {
        ModernBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            title = "فیلتر پورت‌های شبکه",
            headerAction = if (activeFilterCount > 0) {
                {
                    TextButton(onClick = {
                        statusFilter = "همه"
                        rackFilter = "همه"
                    }) {
                        Text("پاک کردن", fontWeight = FontWeight.Bold)
                    }
                }
            } else null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "وضعیت پورت",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val statuses = listOf(
                            "همه" to allBranchNodes.size,
                            "فعال" to activeNodeCount,
                            "آزاد" to idleNodeCount,
                            "رزرو" to reservedNodeCount,
                            "معیوب" to faultyNodeCount
                        )
                        statuses.forEach { (st, count) ->
                            val selected = statusFilter == st
                            val accent = when (st) {
                                "فعال" -> extras.success
                                "رزرو" -> extras.warning
                                "معیوب" -> extras.error
                                else -> MaterialTheme.colorScheme.primary
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { statusFilter = st },
                                label = { Text("$st (${DateUtils.formatNumber(count)})") },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("network_status_filter_$st")
                            )
                        }
                    }
                }

                if (distinctNodeRacks.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "رک محل نصب",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (listOf("همه") + distinctNodeRacks).forEach { rack ->
                                FilterChip(
                                    selected = rackFilter == rack,
                                    onClick = { rackFilter = rack },
                                    label = { Text(if (rack == "همه") "همه رک‌ها" else rack) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { showFilterSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (isGlobalFilterActive) {
                            "نمایش ${DateUtils.formatNumber(filteredGlobalNodes.size)} پورت"
                        } else {
                            "بستن"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Overflow Tools BottomSheet
    if (showToolsSheet) {
        ModernBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            title = "ابزارهای نقشه شبکه"
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                ModernSheetActionRow(
                    label = if (isGlobalFilterActive) {
                        "خروجی اکسل فیلترشده (${DateUtils.formatNumber(filteredGlobalNodes.size)})"
                    } else {
                        "خروجی اکسل نقشه شبکه"
                    },
                    subtitle = "فایل کامل پورت‌ها، IP و تجهیزات متصل (.xlsx)",
                    icon = Icons.Rounded.FileDownload,
                    tint = extras.success,
                    testTagName = "network_export_excel_btn",
                    onClick = {
                        showToolsSheet = false
                        if (isGlobalFilterActive) {
                            viewModel.exportNetworkMap(filteredGlobalNodes)
                        } else {
                            viewModel.exportNetworkMap()
                        }
                    }
                )
                ModernSheetActionRow(
                    label = "افزودن پچ‌پنل جدید",
                    subtitle = "ساخت پنل ۱۲، ۱۶، ۲۴ یا ۴۸ پورت در رک",
                    icon = Icons.Rounded.AddBox,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        showToolsSheet = false
                        showCreatePanelDialog = true
                    }
                )
                selectedPanel?.let { curPanel ->
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    ModernSheetActionRow(
                        label = "تغییر نام پچ‌پنل $curPanel",
                        subtitle = "به‌روزرسانی خودکار کد نود در تمام اموال متصل",
                        icon = Icons.Rounded.Edit,
                        tint = MaterialTheme.colorScheme.secondary,
                        testTagName = "rename_patch_panel_btn",
                        onClick = {
                            showToolsSheet = false
                            panelToRename = curPanel
                        }
                    )
                    ModernSheetActionRow(
                        label = "حذف پچ‌پنل $curPanel",
                        subtitle = "حذف تمامی پورت‌های این پنل از شعبه",
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        testTagName = "delete_patch_panel_btn",
                        onClick = {
                            showToolsSheet = false
                            panelToDelete = curPanel
                        }
                    )
                }
            }
        }
    }

    if (showCreatePanelDialog) {
        CreatePatchPanelDialog(
            existingPanels = availablePanels,
            rackOptions = rackOptions,
            onAddNewRack = { newRack ->
                viewModel.addConfigOption(BranchPresets.OPT_RACK, "ALL", newRack)
            },
            onDismiss = { showCreatePanelDialog = false },
            onConfirm = { name, count, rack ->
                if (rack.isNotBlank() && rack !in rackOptions) {
                    viewModel.addConfigOption(BranchPresets.OPT_RACK, "ALL", rack)
                }
                viewModel.createPatchPanel(name, count, rack)
                showCreatePanelDialog = false
            }
        )
    }

    panelToRename?.let { oldPanel ->
        RenamePatchPanelDialog(
            currentName = oldPanel,
            existingPanels = availablePanels,
            onDismiss = { panelToRename = null },
            onConfirm = { newName ->
                viewModel.renamePatchPanel(oldPanel, newName)
                panelToRename = null
            }
        )
    }

    panelToDelete?.let { panelName ->
        ConfirmActionDialog(
            title = "حذف پچ‌پنل $panelName",
            message = "آیا مطمئن هستید که می‌خواهید تمامی پورت‌های پچ‌پنل $panelName را از این شعبه حذف کنید؟ اتصال نود در اموال مرتبط نیز پاک خواهد شد.",
            confirmText = "بله، حذف پچ‌پنل",
            isDestructive = true,
            onConfirm = { viewModel.deletePatchPanel(panelName) },
            onDismiss = { panelToDelete = null }
        )
    }

    nodeToReset?.let { node ->
        ConfirmActionDialog(
            title = "آزادسازی پورت ${node.nodeCode}",
            message = "اتصال تجهیز و IP ثبت‌شده روی پورت ${node.nodeCode} پاک و وضعیت آن به «آزاد» بازگردانده می‌شود. آیا مطمئن هستید؟",
            confirmText = "بله، آزادسازی پورت",
            isDestructive = true,
            onConfirm = { viewModel.resetNodeToIdle(node) },
            onDismiss = { nodeToReset = null }
        )
    }
}

@Composable
private fun NetworkMiniLegend(
    count: Int,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StatusDot(color = color, size = 7.dp)
        Text(
            text = DateUtils.formatNumber(count),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Hardware-inspired Ubiquiti UniFi LED Switch / Patch-Panel Grid (6 cols on phone, 8 on tablet).
 * Shows all 24 ports at a single glance with crisp LED bars, VoIP badges, and IP-conflict flags.
 */
@Composable
private fun PatchPanelLedMatrixCard(
    panelName: String,
    nodes: List<NetworkNodeEntity>,
    selectedNode: NetworkNodeEntity?,
    assetsByNodeCode: Map<String, List<AssetEntity>> = emptyMap(),
    conflictingIps: Set<String> = emptySet(),
    columns: Int,
    onNodeClick: (NetworkNodeEntity) -> Unit,
    titleOverride: String? = null,
    onClearFilters: (() -> Unit)? = null
) {
    val extras = LocalThemeExtras.current
    val rackTitle = nodes.firstOrNull()?.rackLocation?.ifBlank { "رک سوئیچ‌ها" } ?: "رک سوئیچ‌ها"
    val activeInPanel = remember(nodes) { nodes.count { it.status == "active" } }
    val reservedInPanel = remember(nodes) { nodes.count { it.status == "reserved" } }
    val faultyInPanel = remember(nodes) { nodes.count { it.status == "faulty" } }
    val idleInPanel = remember(nodes) { (nodes.size - activeInPanel - reservedInPanel - faultyInPanel).coerceAtLeast(0) }

    val chassisBg = if (extras.isDark) Color(0xFF0C1220) else MaterialTheme.colorScheme.surfaceContainerLow

    ModernCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Panel Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = titleOverride ?: "پچ‌پنل $panelName",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "$rackTitle | ${DateUtils.formatNumber(activeInPanel)}/${DateUtils.formatNumber(nodes.size)} متصل",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onClearFilters != null) {
                    TextButton(
                        onClick = onClearFilters,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("پاک کردن فیلتر", style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = "${DateUtils.formatNumber(nodes.size)} پورت",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (nodes.isEmpty()) {
                Text(
                    text = "هیچ پورتی مطابق با جستجو یا فیلتر انتخابی یافت نشد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                // Hardware Rack Plate enclosing the LED RJ45 Port Matrix (LTR port order A01..A24)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(chassisBg)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val rows = remember(nodes, columns) { nodes.chunked(columns) }
                        rows.forEach { rowNodes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowNodes.forEach { node ->
                                    val isSelected = selectedNode?.id == node.id
                                    val nodeAssets = assetsByNodeCode[node.nodeCode.trim().uppercase()].orEmpty()
                                    val primaryAsset = nodeAssets.firstOrNull { !BranchPresets.isVoipPhone(it.category, it.computerType) }
                                        ?: nodeAssets.firstOrNull { it.id == node.connectedAssetId }
                                    val secondaryVoipAsset = nodeAssets.firstOrNull {
                                        BranchPresets.isVoipPhone(it.category, it.computerType) && it.id != primaryAsset?.id
                                    }
                                    val hasVoipPassThrough = secondaryVoipAsset != null || node.secondaryConnectedDeviceTitle.isNotBlank()
                                    val isStandaloneVoip = primaryAsset != null && BranchPresets.isVoipPhone(primaryAsset.category, primaryAsset.computerType)
                                    val primaryIpPlain = BranchPresets.extractPlainIpForCopy(node.ipAddress)
                                    val hasIpConflict = (primaryIpPlain.isNotBlank() && primaryIpPlain in conflictingIps) ||
                                        (node.secondaryIpAddress.isNotBlank() && node.secondaryIpAddress.trim() in conflictingIps)

                                    val ledColor = when {
                                        hasIpConflict -> extras.error
                                        node.status == "active" && (hasVoipPassThrough || isStandaloneVoip) -> extras.info
                                        node.status == "active" -> extras.success
                                        node.status == "reserved" -> extras.warning
                                        node.status == "faulty" -> extras.error
                                        else -> if (extras.isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                                    }

                                    val tileBg = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        hasIpConflict -> extras.errorContainer
                                        node.status == "active" -> if (extras.isDark) ledColor.copy(alpha = 0.14f) else ledColor.copy(alpha = 0.12f)
                                        node.status == "reserved" -> extras.warningContainer.copy(alpha = 0.72f)
                                        node.status == "faulty" -> extras.errorContainer.copy(alpha = 0.72f)
                                        else -> MaterialTheme.colorScheme.surface
                                    }

                                    val tileBorder = when {
                                        hasIpConflict -> extras.error
                                        isSelected -> MaterialTheme.colorScheme.secondary
                                        node.status != "idle" -> ledColor.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    }

                                    val codeColor = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        hasIpConflict -> extras.error
                                        node.status != "idle" -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(tileBg)
                                            .border(
                                                width = if (isSelected || hasIpConflict) 1.5.dp else 0.75.dp,
                                                color = tileBorder,
                                                shape = RoundedCornerShape(9.dp)
                                            )
                                            .clickable { onNodeClick(node) }
                                            .padding(horizontal = 4.dp, vertical = 5.dp)
                                            .testTag("port_cell_${node.nodeCode}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Top glowing LED strip
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.68f)
                                                .height(3.5.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else ledColor)
                                        )

                                        // Port Code (A01..A24)
                                        Text(
                                            text = node.nodeCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = codeColor,
                                            maxLines = 1
                                        )

                                        // Bottom micro indicator (Conflict / VoIP / Active dot)
                                        when {
                                            hasIpConflict -> Text(
                                                text = "IP!",
                                                fontSize = 7.5.sp,
                                                lineHeight = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSelected) Color.White else extras.error,
                                                modifier = Modifier.testTag("port_conflict_badge_${node.nodeCode}")
                                            )
                                            hasVoipPassThrough || isStandaloneVoip -> Text(
                                                text = "VoIP",
                                                fontSize = 7.5.sp,
                                                lineHeight = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else extras.info
                                            )
                                            node.status == "active" -> Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else extras.success)
                                            )
                                            else -> Spacer(modifier = Modifier.height(4.dp))
                                        }
                                    }
                                }
                                repeat(columns - rowNodes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Compact Stacked Capacity Bar + Inline Legend
                CompactStackedStatusBar(
                    segments = listOf(
                        StackedSegment("متصل", activeInPanel, extras.success),
                        StackedSegment("رزرو", reservedInPanel, extras.warning),
                        StackedSegment("آزاد", idleInPanel, MaterialTheme.colorScheme.outline),
                        StackedSegment("معیوب", faultyInPanel, extras.error)
                    ),
                    barHeight = 6.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    legendTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    showLegend = true
                )
            }
        }
    }
}

/**
 * High-density Connected Devices & IP Directory Card placed directly beneath the LED patch panel.
 * Displays 2-line rows with monospace port badge, device/custodian, and LTR IP/HostName.
 */
@Composable
private fun ConnectedNodesDirectoryCard(
    nodes: List<NetworkNodeEntity>,
    totalPanelCount: Int,
    selectedNode: NetworkNodeEntity?,
    assetsByNodeCode: Map<String, List<AssetEntity>>,
    conflictingIps: Set<String>,
    showOnlyOccupied: Boolean,
    isGlobalFilterActive: Boolean,
    onToggleFilter: (Boolean) -> Unit,
    onNodeClick: (NetworkNodeEntity) -> Unit
) {
    val extras = LocalThemeExtras.current

    GroupedListCard {
        // Directory Header with quick filter pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isGlobalFilterActive) "پورت‌های مطابق با فیلتر" else "فهرست نودها و آدرس‌های IP",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${DateUtils.formatNumber(nodes.size)} از ${DateUtils.formatNumber(totalPanelCount)} پورت",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isGlobalFilterActive) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(true to "متصل‌ها", false to "همه").forEach { (onlyOcc, label) ->
                        val active = showOnlyOccupied == onlyOcc
                        Surface(
                            onClick = { onToggleFilter(onlyOcc) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shadowElevation = if (active && !extras.isDark) 0.5.dp else 0.dp
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        if (nodes.isEmpty()) {
            Text(
                text = if (showOnlyOccupied && !isGlobalFilterActive) {
                    "هنوز تجهیزی به پورت‌های این پنل متصل نشده است. روی هر پورت در ماتریس بالا بزنید."
                } else {
                    "پورتی برای نمایش وجود ندارد."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
            )
        } else {
            nodes.forEachIndexed { idx, node ->
                val isSelected = selectedNode?.id == node.id
                val nodeAssets = assetsByNodeCode[node.nodeCode.trim().uppercase()].orEmpty()
                val primaryAsset = nodeAssets.firstOrNull { !BranchPresets.isVoipPhone(it.category, it.computerType) }
                    ?: nodeAssets.firstOrNull { it.id == node.connectedAssetId }
                val secondaryVoipAsset = nodeAssets.firstOrNull {
                    BranchPresets.isVoipPhone(it.category, it.computerType) && it.id != primaryAsset?.id
                }
                val hasSecondaryVoip = secondaryVoipAsset != null || node.secondaryConnectedDeviceTitle.isNotBlank()
                val primaryIpPlain = BranchPresets.extractPlainIpForCopy(node.ipAddress)
                val hasIpConflict = (primaryIpPlain.isNotBlank() && primaryIpPlain in conflictingIps) ||
                    (node.secondaryIpAddress.isNotBlank() && node.secondaryIpAddress.trim() in conflictingIps)

                val accent = when {
                    hasIpConflict -> extras.error
                    node.status == "active" && hasSecondaryVoip -> extras.info
                    node.status == "active" -> extras.success
                    node.status == "reserved" -> extras.warning
                    node.status == "faulty" -> extras.error
                    else -> MaterialTheme.colorScheme.outline
                }

                val deviceTitle = node.connectedDeviceTitle.ifBlank {
                    primaryAsset?.let { BranchPresets.buildAssetDisplayTitle(it) }.orEmpty()
                }.ifBlank {
                    when (node.status) {
                        "reserved" -> "پورت رزرو شده"
                        "faulty" -> "پورت معیوب / قطع"
                        "active" -> "تجهیز متصل"
                        else -> "پورت آزاد"
                    }
                }

                val ipDisplay = BranchPresets.formatIpDisplay(
                    node.ipAddress,
                    primaryAsset?.ipMode ?: BranchPresets.IP_MODE_STATIC
                )
                val hostDisplay = node.hostName.ifBlank { primaryAsset?.hostName.orEmpty() }
                val subtitleLine = buildList {
                    if (node.locationOrUser.isNotBlank()) add(node.locationOrUser)
                    if (hasSecondaryVoip) add("مشترک VoIP")
                    if (hasIpConflict) add("تداخل IP")
                }.joinToString(" | ").ifBlank { node.rackLocation.ifBlank { "رک سوئیچ‌ها" } }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else Color.Transparent
                        )
                        .clickable { onNodeClick(node) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact monospace port badge
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(accent.copy(alpha = if (extras.isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = node.nodeCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1
                        )
                    }

                    // Device & custodian/unit
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = deviceTitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleLine,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (hasIpConflict) extras.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Left-aligned monospace IP + Hostname
                    if (ipDisplay.isNotBlank() || hostDisplay.isNotBlank()) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            if (ipDisplay.isNotBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = ipDisplay,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasIpConflict) extras.error else MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (hostDisplay.isNotBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = hostDisplay,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.5.sp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        StatusDot(color = accent, size = 7.dp)
                    }
                }

                if (idx < nodes.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NodeInspectorContent(
    node: NetworkNodeEntity?,
    linkedAssets: List<AssetEntity> = emptyList(),
    employeesById: Map<Long, EmployeeEntity> = emptyMap(),
    conflictingIps: Set<String> = emptySet(),
    hideHeader: Boolean = false,
    onEdit: (NetworkNodeEntity) -> Unit,
    onToggleStatus: (NetworkNodeEntity) -> Unit,
    onResetIdle: (NetworkNodeEntity) -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    val extras = LocalThemeExtras.current
    val clipboard = LocalClipboardManager.current

    if (node == null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = "یک پورت را از ماتریس انتخاب کنید",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "مشخصات رک، آدرس IP، نام سیستم (Hostname)، تجهیز اصلی و تلفن VoIP عبوری در این بخش نمایش داده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val voipAsset = remember(linkedAssets) {
        linkedAssets.firstOrNull { BranchPresets.isVoipPhone(it.category, it.computerType) }
    }
    val dataAsset = remember(linkedAssets, node.connectedAssetId) {
        linkedAssets.firstOrNull { !BranchPresets.isVoipPhone(it.category, it.computerType) }
            ?: linkedAssets.firstOrNull { it.id == node.connectedAssetId && !BranchPresets.isVoipPhone(it.category, it.computerType) }
    }
    val isSharedVoiceData = dataAsset != null && voipAsset != null
    val hasProtectedAttachment = node.connectedAssetId != null || node.secondaryConnectedAssetId != null || linkedAssets.isNotEmpty()

    val statusText = when (node.status) {
        "active" -> "متصل"
        "reserved" -> "رزرو"
        "faulty" -> "خراب / قطع"
        else -> "آزاد"
    }
    val (statusFg, statusBg) = when (node.status) {
        "active" -> extras.success to extras.successContainer
        "reserved" -> extras.warning to extras.warningContainer
        "faulty" -> extras.error to extras.errorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainer
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hideHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (node.status == "faulty") extras.error else MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = node.nodeCode,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (node.status == "faulty") Color.White else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "نود شبکه ${node.nodeCode}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = buildList {
                                add(node.rackLocation.ifBlank { "رک سوئیچ‌ها" })
                                if (isSharedVoiceData) add("مشترک صوت و دیتا")
                            }.joinToString(" | "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = statusBg) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = statusBg) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (isSharedVoiceData) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "مشترک صوت و دیتا",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        val inspectorHasConflict = (!BranchPresets.isDhcpIp(node.ipAddress) && node.ipAddress.isNotBlank() && node.ipAddress.trim() in conflictingIps) ||
            (node.secondaryIpAddress.isNotBlank() && node.secondaryIpAddress.trim() in conflictingIps)
        if (inspectorHasConflict) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = extras.errorContainer,
                border = BorderStroke(0.75.dp, extras.error.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = extras.error, modifier = Modifier.size(18.dp))
                    Text(
                        text = "تداخل IP روی این پورت شناسایی شده است؛ لطفاً آدرس IP را بررسی کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Primary Data / Device Section
        if (dataAsset != null || voipAsset == null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = if (isSharedVoiceData) "بخش دیتا (تجهیز اصلی)" else "مشخصات تجهیز متصل",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    NodeDetailLine("تجهیز متصل", node.connectedDeviceTitle.ifBlank { "بدون تجهیز" })
                    val effectiveHostName = node.hostName.ifBlank { dataAsset?.hostName.orEmpty() }
                    if (effectiveHostName.isNotBlank()) {
                        NodeDetailLine(
                            label = "نام سیستم (Hostname)",
                            value = effectiveHostName,
                            isMono = true,
                            onCopy = {
                                clipboard.setText(AnnotatedString(effectiveHostName))
                                onCopyFeedback("نام سیستم ($effectiveHostName) کپی شد.")
                            }
                        )
                    }
                    val formattedPrimaryIp = BranchPresets.formatIpDisplay(node.ipAddress).ifBlank { "---" }
                    val copyPrimaryIp = BranchPresets.extractPlainIpForCopy(node.ipAddress)
                    NodeDetailLine(
                        label = if (node.secondaryIpAddress.isNotBlank()) "آدرس IP شعبه اصلی" else "آدرس IP",
                        value = formattedPrimaryIp,
                        isMono = true,
                        onCopy = if (copyPrimaryIp.isNotBlank()) {
                            {
                                clipboard.setText(AnnotatedString(copyPrimaryIp))
                                onCopyFeedback("آدرس IP ($copyPrimaryIp) کپی شد.")
                            }
                        } else null
                    )
                    if (node.secondaryIpAddress.isNotBlank()) {
                        NodeDetailLine(
                            label = "آدرس IP شعبه ادغامی",
                            value = node.secondaryIpAddress,
                            isMono = true,
                            onCopy = {
                                clipboard.setText(AnnotatedString(node.secondaryIpAddress))
                                onCopyFeedback("آدرس IP ادغامی (${node.secondaryIpAddress}) کپی شد.")
                            }
                        )
                    }
                    NodeDetailLine("محل رک", node.rackLocation.ifBlank { "رک سوئیچ‌ها" })
                    NodeDetailLine("واحد / کاربر", node.locationOrUser.ifBlank { "---" })
                }
            }
        }

        // Voice (VoIP Pass-Through or standalone VoIP) Section
        if (voipAsset != null) {
            val voipExt = BranchPresets.resolveEffectiveVoipExtension(voipAsset, employeesById)
            val voipIpDisplay = BranchPresets.formatIpDisplay(voipAsset.ipAddress).ifBlank { "DHCP" }
            val voipCopyIp = BranchPresets.extractPlainIpForCopy(voipAsset.ipAddress)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("node_inspector_voip_section")
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Call,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = if (isSharedVoiceData) {
                                "بخش صوت (تلفن VoIP عبوری)"
                            } else {
                                "بخش صوت (تلفن VoIP)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    NodeDetailLine(
                        label = "کد و مدل تلفن",
                        value = listOfNotNull(
                            voipAsset.assetCode.takeIf { it.isNotBlank() },
                            "${voipAsset.brand} ${voipAsset.model}".trim().ifBlank { voipAsset.category }
                        ).joinToString(" | ")
                    )
                    NodeDetailLine(
                        label = "شماره داخلی",
                        value = if (voipExt.isNotBlank()) DateUtils.toPersianDigits(voipExt) else "---"
                    )
                    NodeDetailLine(
                        label = "آدرس IP تلفن VoIP",
                        value = voipIpDisplay,
                        isMono = true,
                        onCopy = if (voipCopyIp.isNotBlank()) {
                            {
                                clipboard.setText(AnnotatedString(voipCopyIp))
                                onCopyFeedback("آدرس IP تلفن VoIP ($voipCopyIp) کپی شد.")
                            }
                        } else null
                    )
                    if (!isSharedVoiceData) {
                        NodeDetailLine("محل رک", node.rackLocation.ifBlank { "رک سوئیچ‌ها" })
                        NodeDetailLine("واحد / کاربر", node.locationOrUser.ifBlank { "---" })
                    }
                }
            }
        }

        // Actions Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onEdit(node) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("node_edit_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ویرایش تنظیمات پورت", fontWeight = FontWeight.Bold)
            }

            if (!hasProtectedAttachment) {
                val nodeMenuActions = buildList {
                    add(
                        PersianActionItem(
                            label = "تغییر وضعیت پورت",
                            icon = Icons.Rounded.Sync,
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = { onToggleStatus(node) }
                        )
                    )
                    if (node.status != "idle") {
                        add(
                            PersianActionItem(
                                label = "آزادسازی کامل پورت",
                                icon = Icons.Rounded.LinkOff,
                                isDestructive = true,
                                onClick = { onResetIdle(node) }
                            )
                        )
                    }
                }
                PersianActionMenuButton(
                    actions = nodeMenuActions,
                    testTagName = "node_actions_menu_btn"
                )
            }
        }
    }
}

@Composable
private fun NodeDetailLine(
    label: String,
    value: String,
    isMono: Boolean = false,
    onCopy: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isMono) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = IranSansFontFamily,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (onCopy != null) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "کپی $label",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RenamePatchPanelDialog(
    currentName: String,
    existingPanels: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (newName: String) -> Unit
) {
    val extras = LocalThemeExtras.current
    var newName by remember { mutableStateOf(currentName) }
    val normalizedNew = newName.trim().uppercase()
    val isDuplicate = normalizedNew != currentName && normalizedNew in existingPanels
    val canConfirm = normalizedNew.isNotBlank() && normalizedNew != currentName && !isDuplicate

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "تغییر نام پچ‌پنل $currentName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "تمامی کدهای نود این پنل و نودهای ثبت‌شده روی تجهیزات متصل به صورت خودکار به‌روزرسانی می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { if (it.length <= 4) newName = it.uppercase() },
                        label = { RequiredFieldLabel("شناسه جدید پچ‌پنل") },
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, textAlign = TextAlign.Left),
                        singleLine = true,
                        isError = isDuplicate,
                        supportingText = if (isDuplicate) {
                            { Text("این نام پچ‌پنل قبلاً در شعبه وجود دارد.", color = extras.error) }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_panel_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("انصراف")
                    }
                    Button(
                        onClick = { onConfirm(normalizedNew) },
                        enabled = canConfirm,
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_rename_panel_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("تغییر نام", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatePatchPanelDialog(
    existingPanels: List<String>,
    rackOptions: List<String>,
    onAddNewRack: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (panelName: String, portCount: Int, rackLocation: String) -> Unit
) {
    val suggestedName = remember(existingPanels) {
        ('A'..'Z').map { it.toString() }.firstOrNull { it !in existingPanels } ?: "P${existingPanels.size + 1}"
    }
    var panelName by remember { mutableStateOf(suggestedName) }
    var portCount by remember { mutableStateOf(24) }
    var rackLocation by remember { mutableStateOf(rackOptions.firstOrNull() ?: "رک سوئیچ‌ها") }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "ایجاد پچ‌پنل جدید",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = panelName,
                        onValueChange = { if (it.length <= 4) panelName = it.uppercase() },
                        label = { RequiredFieldLabel("شناسه پچ‌پنل") },
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, textAlign = TextAlign.Left),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "تعداد پورت:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(12, 16, 24, 48)) { count ->
                            FilterChip(
                                selected = portCount == count,
                                onClick = { portCount = count },
                                label = { Text("${DateUtils.formatNumber(count)} پورت") },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "انتخاب یا تعریف رک محل نصب:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(rackOptions) { rack ->
                            FilterChip(
                                selected = rackLocation == rack,
                                onClick = { rackLocation = rack },
                                label = { Text(rack, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = rackLocation,
                            onValueChange = { rackLocation = it },
                            label = { RequiredFieldLabel("نام رک") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        if (rackLocation.isNotBlank() && rackLocation !in rackOptions) {
                            FilledTonalButton(
                                onClick = { onAddNewRack(rackLocation.trim()) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("ذخیره رک", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("انصراف")
                    }
                    Button(
                        onClick = {
                            if (panelName.isNotBlank()) {
                                onConfirm(panelName, portCount, rackLocation.ifBlank { rackOptions.firstOrNull() ?: "رک سوئیچ‌ها" })
                            }
                        },
                        enabled = panelName.isNotBlank(),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("ساخت پچ‌پنل", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
