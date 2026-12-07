package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.NetworkNodeEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun NetworkAndNodesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val availablePanels by viewModel.availablePanels.collectAsState()
    val selectedPanel by viewModel.selectedPatchPanel.collectAsState()
    val panelNodes by viewModel.currentPanelNodes.collectAsState()
    val allBranchNodes by viewModel.allBranchNodes.collectAsState()
    val selectedNode by viewModel.selectedNode.collectAsState()
    val activeNodeCount by viewModel.activeNodeCount.collectAsState()
    val idleNodeCount by viewModel.idleNodeCount.collectAsState()
    val reservedNodeCount by viewModel.reservedNodeCount.collectAsState()
    val faultyNodeCount by viewModel.faultyNodeCount.collectAsState()
    val ipConflicts by viewModel.ipConflicts.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()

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

    var searchQuery by remember { mutableStateOf("") }
    var rackFilter by remember { mutableStateOf("همه") }
    var statusFilter by remember { mutableStateOf("همه") }
    var showCreatePanelDialog by remember { mutableStateOf(false) }
    var panelToRename by remember { mutableStateOf<String?>(null) }
    var panelToDelete by remember { mutableStateOf<String?>(null) }
    var nodeToReset by remember { mutableStateOf<NetworkNodeEntity?>(null) }

    val isGlobalFilterActive = searchQuery.isNotBlank() || rackFilter != "همه" || statusFilter != "همه"
    val conflictingIps = remember(ipConflicts) {
        ipConflicts.map { it.ipAddress.trim() }.filter { it.isNotBlank() }.toSet()
    }

    val filteredGlobalNodes = remember(allBranchNodes, searchQuery, rackFilter, statusFilter) {
        val q = DateUtils.toEnglishDigits(searchQuery).trim()
        allBranchNodes.filter { node ->
            val matchesQuery = if (q.isEmpty()) true else {
                node.nodeCode.contains(q, ignoreCase = true) ||
                    node.patchPanel.contains(q, ignoreCase = true) ||
                    node.connectedDeviceTitle.contains(q, ignoreCase = true) ||
                    node.ipAddress.contains(q, ignoreCase = true) ||
                    node.secondaryIpAddress.contains(q, ignoreCase = true) ||
                    node.locationOrUser.contains(q, ignoreCase = true) ||
                    node.rackLocation.contains(q, ignoreCase = true)
            }
            val matchesRack = rackFilter == "همه" || node.rackLocation.trim() == rackFilter
            val matchesStatus = when (statusFilter) {
                "فعال" -> node.status == "active"
                "آزاد" -> node.status == "idle"
                "رزرو" -> node.status == "reserved"
                "خراب" -> node.status == "faulty"
                else -> true
            }
            matchesQuery && matchesRack && matchesStatus
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreatePanelDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "افزودن پچ‌پنل") },
                text = { Text("پچ‌پنل جدید") },
                containerColor = BrandNavyPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_patch_panel")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("network_nodes_screen")
        ) {
            // Top Branch Network Summary & Patch Panel Selector
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نقشه شبکه ${BranchPresets.formatBranchTitle(activeBranch?.branchName)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val primaryIpRange = BranchPresets.formatIpPrefixDisplay(activeBranch?.subnetPrefix)
                            val secondaryIpRange = BranchPresets.formatIpPrefixOrEmpty(activeBranch?.secondarySubnetPrefix)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "رنج IP شعبه اصلی:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = primaryIpRange.ifBlank { "---" },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (secondaryIpRange.isNotBlank()) {
                                    Text(
                                        text = "| شعبه ادغامی:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = secondaryIpRange,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { viewModel.exportNetworkMap() },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("network_export_excel_btn")
                        ) {
                            Icon(
                                Icons.Rounded.FileDownload,
                                contentDescription = "خروجی اکسل نقشه شبکه",
                                tint = BrandTealSecondary
                            )
                        }
                    }

                    // 4-State Legend Row
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { NetworkLegendDot("متصل (${DateUtils.formatNumber(activeNodeCount)})", StatusSuccess) }
                        item { NetworkLegendDot("آزاد (${DateUtils.formatNumber(idleNodeCount)})", MaterialTheme.colorScheme.outline) }
                        item { NetworkLegendDot("رزرو (${DateUtils.formatNumber(reservedNodeCount)})", StatusWarning) }
                        item { NetworkLegendDot("خراب (${DateUtils.formatNumber(faultyNodeCount)})", StatusError) }
                    }

                    // IP Conflict Alert Strip
                    if (ipConflicts.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusError.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("network_ip_conflict_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "تداخل IP شناسایی شد: " + ipConflicts.joinToString(" | ") { "${it.ipAddress} (${it.assetCodes.joinToString("، ")})" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusError,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Global Search & Filters
                    if (availablePanels.isNotEmpty()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text("جستجو کد نود (A01)، IP، نام تجهیز یا کاربر در کل پنل‌ها...", style = MaterialTheme.typography.bodySmall)
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جستجو")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("network_search_input")
                        )

                        // Status Filter Chips + Rack Filter Chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("همه", "فعال", "آزاد", "رزرو", "خراب")) { st ->
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = st },
                                    label = { Text(st, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = when (st) {
                                            "فعال" -> StatusSuccess
                                            "رزرو" -> StatusWarning
                                            "خراب" -> StatusError
                                            else -> BrandNavyPrimary
                                        },
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("network_status_filter_$st")
                                )
                            }
                            if (distinctNodeRacks.size > 1) {
                                item {
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                items(listOf("همه") + distinctNodeRacks) { rack ->
                                    val label = if (rack == "همه") "همه رک‌ها" else rack
                                    FilterChip(
                                        selected = rackFilter == rack,
                                        onClick = { rackFilter = rack },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(14.dp))
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White,
                                            selectedLeadingIconColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        // Patch Panel Tabs + Rename + Delete
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(availablePanels) { panel ->
                                    val isSelected = !isGlobalFilterActive && panel == selectedPanel
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            searchQuery = ""
                                            rackFilter = "همه"
                                            statusFilter = "همه"
                                            viewModel.selectPatchPanel(panel)
                                        },
                                        label = {
                                            Text(
                                                "پچ‌پنل $panel",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Dns,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandNavyPrimary,
                                            selectedLabelColor = Color.White,
                                            selectedLeadingIconColor = BrandTealContainer
                                        )
                                    )
                                }
                            }
                            selectedPanel?.let { curPanel ->
                                IconButton(
                                    onClick = { panelToRename = curPanel },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("rename_patch_panel_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "تغییر نام پچ‌پنل فعلی",
                                        tint = BrandNavyPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { panelToDelete = curPanel },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("delete_patch_panel_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف پچ‌پنل فعلی",
                                        tint = StatusError
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty State if no Patch Panels exist in this branch
            if (availablePanels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lan,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(60.dp)
                        )
                        Text(
                            text = "هنوز پچ‌پنل یا رک شبکه‌ای تعریف نشده است",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "با یک لمس پچ‌پنل ۲۴ یا ۴۸ پورت رک شعبه را بسازید و پورت‌ها را به تجهیزات و پرسنل متصل کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { viewModel.createPatchPanel("A", 24, rackOptions.firstOrNull() ?: "رک سوئیچ‌ها") },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quick_seed_panel_a_btn")
                        ) {
                            Icon(Icons.Rounded.FlashOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ایجاد سریع پچ‌پنل A")
                        }
                    }
                }
            } else if (isTablet) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(1.3f),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            if (isGlobalFilterActive) {
                                PatchPanelMatrixCard(
                                    titleOverride = "نتایج جستجو و فیلتر (${DateUtils.formatNumber(filteredGlobalNodes.size)} پورت)",
                                    panelName = "",
                                    nodes = filteredGlobalNodes,
                                    selectedNode = selectedNode,
                                    conflictingIps = conflictingIps,
                                    columns = 6,
                                    onNodeClick = { viewModel.selectNode(it) },
                                    onClearFilters = {
                                        searchQuery = ""
                                        rackFilter = "همه"
                                        statusFilter = "همه"
                                    }
                                )
                            } else {
                                PatchPanelMatrixCard(
                                    panelName = selectedPanel ?: "",
                                    nodes = panelNodes,
                                    selectedNode = selectedNode,
                                    conflictingIps = conflictingIps,
                                    columns = 6,
                                    onNodeClick = { viewModel.selectNode(it) }
                                )
                            }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        item {
                            NodeInspectorCard(
                                node = selectedNode,
                                conflictingIps = conflictingIps,
                                onEdit = { viewModel.showEditNodeDialog.value = it },
                                onToggleStatus = { viewModel.togglePortStatus(it) },
                                onResetIdle = { nodeToReset = it }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        if (isGlobalFilterActive) {
                            PatchPanelMatrixCard(
                                titleOverride = "نتایج جستجو و فیلتر (${DateUtils.formatNumber(filteredGlobalNodes.size)} پورت)",
                                panelName = "",
                                nodes = filteredGlobalNodes,
                                selectedNode = selectedNode,
                                conflictingIps = conflictingIps,
                                columns = 4,
                                onNodeClick = { viewModel.selectNode(it) },
                                onClearFilters = {
                                    searchQuery = ""
                                    rackFilter = "همه"
                                    statusFilter = "همه"
                                }
                            )
                        } else {
                            PatchPanelMatrixCard(
                                panelName = selectedPanel ?: "",
                                nodes = panelNodes,
                                selectedNode = selectedNode,
                                conflictingIps = conflictingIps,
                                columns = 4,
                                onNodeClick = { viewModel.selectNode(it) }
                            )
                        }
                    }
                    item {
                        NodeInspectorCard(
                            node = selectedNode,
                            conflictingIps = conflictingIps,
                            onEdit = { viewModel.showEditNodeDialog.value = it },
                            onToggleStatus = { viewModel.togglePortStatus(it) },
                            onResetIdle = { nodeToReset = it }
                        )
                    }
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
private fun NetworkLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PatchPanelMatrixCard(
    panelName: String,
    nodes: List<NetworkNodeEntity>,
    selectedNode: NetworkNodeEntity?,
    conflictingIps: Set<String> = emptySet(),
    columns: Int,
    onNodeClick: (NetworkNodeEntity) -> Unit,
    titleOverride: String? = null,
    onClearFilters: (() -> Unit)? = null
) {
    val rackTitle = nodes.firstOrNull()?.rackLocation?.ifBlank { "رک سوئیچ‌ها" } ?: "رک سوئیچ‌ها"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titleOverride ?: "ماتریس پورت‌های پچ‌پنل $panelName",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (onClearFilters != null) {
                    TextButton(
                        onClick = onClearFilters,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("پاک کردن فیلتر", style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = rackTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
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
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val rows = remember(nodes, columns) { nodes.chunked(columns) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowNodes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowNodes.forEach { node ->
                                val isSelected = selectedNode?.id == node.id
                                val hasIpConflict = (node.ipAddress.isNotBlank() && node.ipAddress.trim() in conflictingIps) ||
                                    (node.secondaryIpAddress.isNotBlank() && node.secondaryIpAddress.trim() in conflictingIps)
                                val (bg, borderCol, textCol) = when {
                                    hasIpConflict -> Triple(StatusError.copy(alpha = 0.16f), StatusError, StatusError)
                                    node.status == "active" -> Triple(StatusSuccess.copy(alpha = 0.14f), StatusSuccess, StatusSuccess)
                                    node.status == "reserved" -> Triple(StatusWarning.copy(alpha = 0.14f), StatusWarning, StatusWarning)
                                    node.status == "faulty" -> Triple(StatusError.copy(alpha = 0.14f), StatusError, StatusError)
                                    else -> Triple(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        MaterialTheme.colorScheme.outlineVariant,
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else bg)
                                        .border(
                                            width = if (isSelected || hasIpConflict) 2.dp else 1.dp,
                                            color = when {
                                                hasIpConflict -> StatusError
                                                isSelected -> MaterialTheme.colorScheme.secondary
                                                else -> borderCol
                                            },
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onNodeClick(node) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("port_cell_${node.nodeCode}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = node.nodeCode,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else textCol
                                    )
                                    if (hasIpConflict) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = StatusError,
                                            modifier = Modifier.testTag("port_conflict_badge_${node.nodeCode}")
                                        ) {
                                            Text(
                                                text = "تداخل IP",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = when (node.status) {
                                                "active" -> {
                                                    val oct1 = node.ipAddress.substringAfterLast(".").trim()
                                                    val oct2 = node.secondaryIpAddress.substringAfterLast(".").trim()
                                                    when {
                                                        oct1.isNotBlank() && oct2.isNotBlank() -> "$oct1/$oct2"
                                                        oct1.isNotBlank() -> oct1
                                                        oct2.isNotBlank() -> oct2
                                                        else -> "متصل"
                                                    }
                                                }
                                                "reserved" -> "رزرو"
                                                "faulty" -> "خراب"
                                                else -> "آزاد"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
        }
    }
}

@Composable
private fun NodeInspectorCard(
    node: NetworkNodeEntity?,
    conflictingIps: Set<String> = emptySet(),
    onEdit: (NetworkNodeEntity) -> Unit,
    onToggleStatus: (NetworkNodeEntity) -> Unit,
    onResetIdle: (NetworkNodeEntity) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (node == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                Text(
                    text = "یک پورت را از ماتریس انتخاب کنید",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "مشخصات رک، آدرس IP، تجهیز متصل و واحد/همکار در این بخش نمایش داده می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (node.status == "faulty") StatusError else MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = node.nodeCode,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "نود شبکه ${node.nodeCode}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = node.rackLocation.ifBlank { "رک سوئیچ‌ها" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val statusText = when (node.status) {
                        "active" -> "متصل"
                        "reserved" -> "رزرو"
                        "faulty" -> "خراب / قطع"
                        else -> "آزاد"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when (node.status) {
                            "active" -> StatusSuccess.copy(alpha = 0.14f)
                            "reserved" -> StatusWarning.copy(alpha = 0.14f)
                            "faulty" -> StatusError.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = when (node.status) {
                                "active" -> StatusSuccess
                                "reserved" -> StatusWarning
                                "faulty" -> StatusError
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                val inspectorHasConflict = (node.ipAddress.isNotBlank() && node.ipAddress.trim() in conflictingIps) ||
                    (node.secondaryIpAddress.isNotBlank() && node.secondaryIpAddress.trim() in conflictingIps)
                if (inspectorHasConflict) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusError.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                            Text(
                                text = "تداخل IP روی این پورت شناسایی شده است؛ لطفاً آدرس IP را بررسی کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusError,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                NodeDetailLine("تجهیز متصل", node.connectedDeviceTitle.ifBlank { "بدون تجهیز" })
                NodeDetailLine(
                    if (node.secondaryIpAddress.isNotBlank()) "آدرس IP شعبه اصلی" else "آدرس IP",
                    node.ipAddress.ifBlank { "---" },
                    isMono = true
                )
                if (node.secondaryIpAddress.isNotBlank()) {
                    NodeDetailLine("آدرس IP شعبه ادغامی", node.secondaryIpAddress, isMono = true)
                }
                NodeDetailLine("محل رک", node.rackLocation.ifBlank { "رک سوئیچ‌ها" })
                NodeDetailLine("واحد / کاربر", node.locationOrUser.ifBlank { "---" })

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onEdit(node) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("node_edit_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ویرایش / اتصال")
                    }
                    OutlinedButton(
                        onClick = { onToggleStatus(node) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("تغییر وضعیت")
                    }
                }

                if (node.status != "idle") {
                    TextButton(
                        onClick = { onResetIdle(node) },
                        modifier = Modifier.align(Alignment.End),
                        colors = ButtonDefaults.textButtonColors(contentColor = StatusError)
                    ) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("آزادسازی کامل پورت")
                    }
                }
            }
        }
    }
}

@Composable
private fun NodeDetailLine(label: String, value: String, isMono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    }
}

@Composable
private fun RenamePatchPanelDialog(
    currentName: String,
    existingPanels: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (newName: String) -> Unit
) {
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
                    color = MaterialTheme.colorScheme.primary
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
                            { Text("این نام پچ‌پنل قبلاً در شعبه وجود دارد.", color = StatusError) }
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
                        shape = RoundedCornerShape(12.dp)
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
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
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
                    color = MaterialTheme.colorScheme.primary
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
                    Text("تعداد پورت:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(12, 16, 24, 48)) { count ->
                            FilterChip(
                                selected = portCount == count,
                                onClick = { portCount = count },
                                label = { Text("${DateUtils.formatNumber(count)} پورت") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandNavyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("انتخاب یا تعریف رک محل نصب:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(rackOptions) { rack ->
                            FilterChip(
                                selected = rackLocation == rack,
                                onClick = { rackLocation = rack },
                                label = { Text(rack, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandTealSecondary,
                                    selectedLabelColor = Color.White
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
                        shape = RoundedCornerShape(12.dp)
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
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
                    ) {
                        Text("ساخت پچ‌پنل", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
