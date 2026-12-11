package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.ConsumableEntity
import com.example.data.local.entities.ConsumableIssueEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EllipsizedTooltipText
import com.example.ui.components.GraphicalTimelineItem
import com.example.ui.components.ModernBottomSheet
import com.example.ui.components.ModernCard
import com.example.ui.components.ModernEmptyState
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.ModernSearchBarRow
import com.example.ui.components.ModernSegmentedControl
import com.example.ui.components.ModernSheetActionRow
import com.example.ui.components.PersianActionItem
import com.example.ui.components.PersianActionMenuButton
import com.example.ui.components.StatusDot
import com.example.ui.dialogs.CameraCodeScannerDialog
import com.example.ui.dialogs.CameraScanMode
import com.example.ui.dialogs.CameraScanTarget
import com.example.ui.dialogs.ConsumableEditDialog
import com.example.ui.dialogs.IssueConsumableDialog
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

private data class SerialMovementGroup(
    val serialNumber: String,
    val itemName: String,
    val category: String,
    val currentStatus: String,
    val currentHolder: String,
    val events: List<ConsumableIssueEntity>,
    val latestTimestamp: Long
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ConsumablesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    BackHandler {
        viewModel.navigateTo(ScreenTab.MoreMenu)
    }

    val extras = LocalThemeExtras.current
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allConsumables by viewModel.allConsumables.collectAsStateWithLifecycle()
    val allConsumableIssues by viewModel.allConsumableIssues.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val allAssets by viewModel.allAssets.collectAsStateWithLifecycle()
    val allOptions by viewModel.allOptions.collectAsStateWithLifecycle()

    // 0 = انبار سریال‌دار | 1 = سوابق و تایم‌لاین
    var activeSubTab by remember { mutableIntStateOf(0) }

    // Inventory tab filters
    val inventorySearch by viewModel.consumableSearchQuery.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf("همه") }
    var selectedStatusFilter by remember { mutableStateOf("همه وضعیت‌ها") }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showInventoryScanner by remember { mutableStateOf(false) }

    // History timeline tab filters
    var historySearch by remember { mutableStateOf("") }
    var showHistoryScanner by remember { mutableStateOf(false) }
    var expandedSerials by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Dialog states
    var itemForDetail by remember { mutableStateOf<ConsumableEntity?>(null) }
    var editingItem by remember { mutableStateOf<ConsumableEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<ConsumableEntity?>(null) }
    var itemToIssue by remember { mutableStateOf<ConsumableEntity?>(null) }
    var itemToReturn by remember { mutableStateOf<ConsumableEntity?>(null) }
    var issueToDelete by remember { mutableStateOf<ConsumableIssueEntity?>(null) }

    val dynamicCategories = remember(allOptions) {
        val fromDb = allOptions
            .filter { it.category == BranchPresets.OPT_CONSUMABLE_CAT }
            .map { it.optionValue }
            .distinctBy { it.trim().lowercase() }
        if (fromDb.isNotEmpty()) fromDb else BranchPresets.consumableCategories
    }

    val activeFilterCount = (if (selectedCategory != "همه") 1 else 0) +
        (if (selectedStatusFilter != "همه وضعیت‌ها") 1 else 0)
    val hasInventoryFilter = inventorySearch.isNotBlank() || activeFilterCount > 0

    val filteredInventory = remember(allConsumables, inventorySearch, selectedCategory, selectedStatusFilter) {
        val q = DateUtils.toEnglishDigits(inventorySearch).trim()
        allConsumables.filter { item ->
            val catOk = selectedCategory == "همه" || item.category == selectedCategory
            val isDefective = item.status.contains("خراب") || item.status.contains("اسقاط")
            val isAssigned = !isDefective && (item.currentEmployeeName.isNotBlank() || item.status == "تحویل به همکار")
            val statusOk = when (selectedStatusFilter) {
                "موجود در انبار" -> !isDefective && !isAssigned
                "تحویل به همکار" -> isAssigned
                "خراب / اسقاط" -> isDefective
                else -> true
            }
            val queryOk = q.isEmpty() ||
                item.name.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.serialNumber.contains(q, ignoreCase = true) ||
                item.brand.contains(q, ignoreCase = true) ||
                item.model.contains(q, ignoreCase = true) ||
                item.compatibleModel.contains(q, ignoreCase = true) ||
                item.currentEmployeeName.contains(q, ignoreCase = true)
            catOk && statusOk && queryOk
        }
    }

    val filteredHistoryIssues = remember(allConsumableIssues, historySearch) {
        val q = DateUtils.toEnglishDigits(historySearch).trim()
        if (q.isEmpty()) allConsumableIssues
        else allConsumableIssues.filter { issue ->
            issue.employeeName.contains(q, ignoreCase = true) ||
                issue.fromEmployeeName.contains(q, ignoreCase = true) ||
                issue.consumableName.contains(q, ignoreCase = true) ||
                issue.category.contains(q, ignoreCase = true) ||
                issue.serialNumber.contains(q, ignoreCase = true) ||
                issue.assetCode.contains(q, ignoreCase = true) ||
                issue.assetTitle.contains(q, ignoreCase = true) ||
                issue.locationName.contains(q, ignoreCase = true)
        }
    }

    val serialGroups = remember(filteredHistoryIssues, allConsumables) {
        val consumablesBySerial = allConsumables
            .filter { it.serialNumber.isNotBlank() }
            .associateBy { it.serialNumber.trim().uppercase() }

        filteredHistoryIssues
            .filter { it.serialNumber.isNotBlank() }
            .groupBy { it.serialNumber.trim().uppercase() }
            .map { (serialKey, issues) ->
                val sortedDesc = issues.sortedByDescending { it.issuedAt }
                val latest = sortedDesc.first()
                val linkedItem = consumablesBySerial[serialKey]
                val isReturned = latest.actionType.startsWith("عودت")
                val derivedFallbackStatus = when {
                    isReturned && (latest.actionType.contains("خراب") || latest.actionType.contains("اسقاط")) -> "خراب / اسقاط"
                    isReturned -> "موجود در انبار"
                    else -> "تحویل به همکار"
                }
                SerialMovementGroup(
                    serialNumber = serialKey,
                    itemName = linkedItem?.name?.ifBlank { latest.consumableName } ?: latest.consumableName,
                    category = linkedItem?.category?.ifBlank { latest.category } ?: latest.category,
                    currentStatus = linkedItem?.status?.ifBlank { derivedFallbackStatus } ?: derivedFallbackStatus,
                    currentHolder = linkedItem?.currentEmployeeName?.ifBlank {
                        if (isReturned) "" else latest.employeeName
                    } ?: if (isReturned) "" else latest.employeeName,
                    events = sortedDesc,
                    latestTimestamp = latest.issuedAt
                )
            }
            .sortedByDescending { it.latestTimestamp }
    }

    val legacyNonSerialIssues = remember(filteredHistoryIssues) {
        filteredHistoryIssues.filter { it.serialNumber.isBlank() }
    }

    val inStockCount = remember(allConsumables) {
        allConsumables.count { it.status == "موجود در انبار" || (it.currentEmployeeName.isBlank() && !it.status.contains("خراب")) }
    }
    val assignedCount = remember(allConsumables) {
        allConsumables.count { it.currentEmployeeName.isNotBlank() || it.status == "تحویل به همکار" }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (activeSubTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingItem = ConsumableEntity(
                            branchId = activeBranch?.id ?: 0L,
                            name = "",
                            category = dynamicCategories.firstOrNull() ?: "ماوس",
                            unit = "عدد",
                            quantity = 1,
                            minThreshold = 0,
                            status = "موجود در انبار"
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("fab_add_consumable")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "ثبت قطعه مصرفی", modifier = Modifier.size(26.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("consumables_screen")
        ) {
            // Slim canvas-integrated controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTablet) 24.dp else 14.dp)
                    .padding(top = 6.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModernSegmentedControl(
                    options = listOf(
                        "انبار سریال‌دار (${DateUtils.formatNumber(allConsumables.size)})",
                        "سوابق و تایم‌لاین (${DateUtils.formatNumber(allConsumableIssues.size)})"
                    ),
                    selectedIndex = activeSubTab,
                    onSelect = { activeSubTab = it },
                    testTagPrefix = "consumables_tab"
                )

                if (activeSubTab == 0) {
                    ModernSearchBarRow(
                        query = inventorySearch,
                        onQueryChange = { viewModel.setConsumableSearchQuery(it) },
                        placeholder = "جستجو نام، برند، مدل یا شماره سریال...",
                        searchTestTag = "consumables_inventory_search",
                        onScanClick = { showInventoryScanner = true },
                        scanTestTag = "inventory_scan_serial_btn",
                        activeFilterCount = activeFilterCount,
                        onFilterClick = { showFilterSheet = true },
                        filterTestTag = "consumables_filter_btn",
                        overflowContent = {
                            Surface(
                                onClick = { showToolsSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("consumables_tools_overflow_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "خروجی اکسل انبار",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    )
                } else {
                    ModernSearchBarRow(
                        query = historySearch,
                        onQueryChange = { historySearch = it },
                        placeholder = "نام همکار، نوع کالا، شماره سریال یا کد اموال...",
                        searchTestTag = "consumables_history_search",
                        onScanClick = { showHistoryScanner = true },
                        scanTestTag = "history_scan_serial_btn",
                        overflowContent = {
                            Surface(
                                onClick = {
                                    viewModel.exportConsumableIssuesReport(
                                        subset = filteredHistoryIssues,
                                        reportTitle = "سوابق تحویل و جابجایی قطعات مصرفی"
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = extras.successContainer,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("export_consumable_history_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.FileDownload,
                                        contentDescription = "خروجی اکسل سوابق",
                                        tint = extras.success,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            if (activeSubTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isTablet) 24.dp else 16.dp,
                        end = if (isTablet) 24.dp else 16.dp,
                        top = 12.dp,
                        bottom = 104.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact Summary KPI Row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InventoryStatPill(
                                label = "کل قطعات",
                                value = DateUtils.formatNumber(allConsumables.size),
                                color = MaterialTheme.colorScheme.primary,
                                bg = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.weight(1f)
                            )
                            InventoryStatPill(
                                label = "موجود در انبار",
                                value = DateUtils.formatNumber(inStockCount),
                                color = extras.success,
                                bg = extras.successContainer,
                                modifier = Modifier.weight(1f)
                            )
                            InventoryStatPill(
                                label = "در اختیار پرسنل",
                                value = DateUtils.formatNumber(assignedCount),
                                color = MaterialTheme.colorScheme.secondary,
                                bg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (filteredInventory.isEmpty()) {
                        item {
                            ModernEmptyState(
                                icon = Icons.Rounded.QrCode2,
                                title = if (allConsumables.isEmpty()) {
                                    "انبار قطعات مصرفی خالی است"
                                } else {
                                    "قطعه‌ای با این فیلتر یافت نشد"
                                },
                                subtitle = if (allConsumables.isEmpty()) {
                                    "برای ثبت ماوس، کیبورد یا کارتریج با اسکن بارکد سریال، دکمه «قطعه جدید» را لمس کنید."
                                } else {
                                    "عبارت جستجو یا فیلترها را تغییر دهید."
                                },
                                iconTint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        items(filteredInventory, key = { it.id }) { item ->
                            val itemHistoryCount = remember(allConsumableIssues, item.id, item.serialNumber) {
                                allConsumableIssues.count { issue ->
                                    (item.serialNumber.isNotBlank() &&
                                        issue.serialNumber.equals(item.serialNumber, ignoreCase = true)) ||
                                        issue.consumableId == item.id
                                }
                            }
                            ConsumableInventoryCard(
                                item = item,
                                historyCount = itemHistoryCount,
                                onOpenDetails = { itemForDetail = item },
                                onIssueOrTransfer = { itemToIssue = item },
                                onReturnToWarehouse = { itemToReturn = item },
                                onViewTimeline = {
                                    if (item.serialNumber.isNotBlank()) {
                                        historySearch = item.serialNumber
                                        expandedSerials = expandedSerials + item.serialNumber.trim().uppercase()
                                        activeSubTab = 1
                                    }
                                },
                                onEdit = { editingItem = item },
                                onDelete = { itemToDelete = item }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isTablet) 24.dp else 16.dp,
                        end = if (isTablet) 24.dp else 16.dp,
                        top = 12.dp,
                        bottom = 36.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (serialGroups.isEmpty() && legacyNonSerialIssues.isEmpty()) {
                        item {
                            ModernEmptyState(
                                icon = Icons.Rounded.Timeline,
                                title = "سابقه تحویلی یافت نشد",
                                subtitle = "پس از تحویل یا جابجایی قطعات مصرفی، تایم‌لاین کامل گردش هر سریال در اینجا نمایش داده می‌شود.",
                                iconTint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else {
                        items(serialGroups, key = { it.serialNumber }) { group ->
                            val autoExpand = historySearch.trim().isNotBlank() &&
                                (group.serialNumber.contains(DateUtils.toEnglishDigits(historySearch).trim(), ignoreCase = true) ||
                                    serialGroups.size == 1)
                            val isExpanded = autoExpand || expandedSerials.contains(group.serialNumber)

                            SerialMovementTimelineCard(
                                group = group,
                                expanded = isExpanded,
                                onToggleExpand = {
                                    expandedSerials = if (expandedSerials.contains(group.serialNumber)) {
                                        expandedSerials - group.serialNumber
                                    } else {
                                        expandedSerials + group.serialNumber
                                    }
                                },
                                onDeleteEvent = { issueToDelete = it }
                            )
                        }

                        if (legacyNonSerialIssues.isNotEmpty()) {
                            item {
                                Text(
                                    text = "سوابق تحویل پیشین بدون سریال",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            items(legacyNonSerialIssues, key = { it.id }) { issue ->
                                LegacyIssueCard(
                                    issue = issue,
                                    onDelete = { issueToDelete = issue }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Filter BottomSheet for Inventory Tab
    if (showFilterSheet) {
        ModernBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            title = "فیلتر قطعات مصرفی",
            headerAction = if (activeFilterCount > 0) {
                {
                    TextButton(
                        onClick = {
                            selectedStatusFilter = "همه وضعیت‌ها"
                            selectedCategory = "همه"
                        },
                        modifier = Modifier.testTag("clear_consumable_filters_btn")
                    ) {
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
                        text = "وضعیت قطعه",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("همه وضعیت‌ها", "موجود در انبار", "تحویل به همکار", "خراب / اسقاط").forEach { st ->
                            FilterChip(
                                selected = selectedStatusFilter == st,
                                onClick = { selectedStatusFilter = st },
                                label = { Text(st) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("consumable_status_filter_$st")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "دسته‌بندی قطعه",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (listOf("همه") + dynamicCategories).forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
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
                        text = "نمایش ${DateUtils.formatNumber(filteredInventory.size)} قطعه",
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
            title = "ابزارهای انبار مصرفی"
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                ModernSheetActionRow(
                    label = if (hasInventoryFilter) {
                        "خروجی اکسل فیلترشده (${DateUtils.formatNumber(filteredInventory.size)})"
                    } else {
                        "خروجی اکسل انبار قطعات مصرفی"
                    },
                    subtitle = "دریافت گزارش کامل موجودی و سریال‌ها (.xlsx)",
                    icon = Icons.Rounded.FileDownload,
                    tint = extras.success,
                    testTagName = "export_consumable_inventory_btn",
                    onClick = {
                        showToolsSheet = false
                        viewModel.exportConsumablesReport(
                            subset = if (hasInventoryFilter) filteredInventory else null
                        )
                    }
                )
                ModernSheetActionRow(
                    label = "اسکن بارکد شماره سریال",
                    subtitle = "جستجوی سریع قطعه با دوربین",
                    icon = Icons.Rounded.QrCodeScanner,
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = {
                        showToolsSheet = false
                        showInventoryScanner = true
                    }
                )
            }
        }
    }

    // Dialogs
    itemForDetail?.let { item ->
        ConsumableDetailDialog(
            item = item,
            onDismiss = { itemForDetail = null },
            onEdit = {
                itemForDetail = null
                editingItem = item
            },
            onIssueOrTransfer = {
                itemForDetail = null
                itemToIssue = item
            },
            onReturnToWarehouse = {
                itemForDetail = null
                itemToReturn = item
            }
        )
    }

    editingItem?.let { item ->
        ConsumableEditDialog(
            initialItem = item,
            categories = dynamicCategories,
            allOptions = allOptions,
            allAssets = allAssets,
            onAddCustomCategory = { newCat ->
                viewModel.addConfigOption(BranchPresets.OPT_CONSUMABLE_CAT, "ALL", newCat)
            },
            onAddConfigOption = { cat, grp, value ->
                viewModel.addConfigOption(cat, grp, value)
            },
            onSave = { updated ->
                viewModel.saveConsumable(updated)
                editingItem = null
            },
            onDismiss = { editingItem = null }
        )
    }

    itemToIssue?.let { item ->
        IssueConsumableDialog(
            consumable = item,
            employees = allEmployees,
            assets = allAssets,
            priorIssues = allConsumableIssues,
            onConfirm = { emp, targetAsset, issuedAt, notes ->
                val targetTitle = targetAsset?.let {
                    listOf(it.brand, it.model).filter { s -> s.isNotBlank() }.joinToString(" ").ifBlank { it.category }
                }.orEmpty()
                viewModel.issueConsumable(
                    consumable = item,
                    quantity = 1,
                    employeeId = emp.id,
                    employeeName = emp.fullName,
                    locationName = emp.defaultLocation,
                    assetId = targetAsset?.id,
                    assetCode = targetAsset?.assetCode.orEmpty(),
                    assetTitle = targetTitle,
                    issuedAt = issuedAt,
                    notes = notes
                )
                itemToIssue = null
            },
            onDismiss = { itemToIssue = null }
        )
    }

    itemToReturn?.let { item ->
        var returnNotes by remember(item.id) { mutableStateOf("") }
        var markFaulty by remember(item.id) { mutableStateOf(false) }
        ModernRtlDialog(onDismissRequest = { itemToReturn = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 460.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "عودت قطعه به انبار",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { itemToReturn = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "بستن")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "قطعه «${item.name}» با سریال ${item.serialNumber} از تحویل «${item.currentEmployeeName}» خارج و به انبار فناوری اطلاعات عودت داده می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (markFaulty) extras.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (markFaulty) extras.error.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { markFaulty = !markFaulty }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "عودت به‌عنوان خراب / اسقاط",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (markFaulty) extras.error else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (markFaulty) {
                                            "قطعه با وضعیت «خراب / اسقاط» ثبت و از موجودی سالم کسر می‌شود."
                                        } else {
                                            "قطعه به‌عنوان سالم با وضعیت «موجود در انبار» ثبت می‌شود."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = markFaulty,
                                    onCheckedChange = { markFaulty = it },
                                    modifier = Modifier.testTag("return_consumable_faulty_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = extras.error
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = returnNotes,
                            onValueChange = { returnNotes = it },
                            label = { Text("توضیحات عودت (اختیاری)") },
                            placeholder = { Text("مثلاً اتمام تونر، خرابی دکمه، تعویض با نمونه نو...") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("return_consumable_notes_input")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { itemToReturn = null },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("انصراف")
                        }
                        Button(
                            onClick = {
                                viewModel.returnConsumableToWarehouse(
                                    consumable = item,
                                    notes = returnNotes.trim(),
                                    markFaulty = markFaulty
                                )
                                itemToReturn = null
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("confirm_return_consumable_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (markFaulty) extras.error else MaterialTheme.colorScheme.primary,
                                contentColor = if (markFaulty) Color.White else MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = if (markFaulty) "عودت (خراب)" else "تأیید عودت",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    itemToDelete?.let { item ->
        ConfirmActionDialog(
            title = "حذف قطعه از انبار",
            message = "آیا از حذف «${item.name}» با سریال ${item.serialNumber} اطمینان دارید؟",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = { viewModel.deleteConsumable(item) },
            onDismiss = { itemToDelete = null }
        )
    }

    issueToDelete?.let { issue ->
        ConfirmActionDialog(
            title = "حذف سابقه تحویل",
            message = "آیا این ردیف از تاریخچه تحویل «${issue.consumableName}» حذف شود؟",
            confirmText = "حذف سابقه",
            isDestructive = true,
            onConfirm = { viewModel.deleteConsumableIssue(issue, restoreStock = false) },
            onDismiss = { issueToDelete = null }
        )
    }

    if (showInventoryScanner) {
        CameraCodeScannerDialog(
            title = "اسکن سریال در انبار",
            scanTarget = CameraScanTarget.SERIAL_NUMBER,
            initialMode = CameraScanMode.BARCODE,
            onCodeScanned = { code ->
                viewModel.setConsumableSearchQuery(DateUtils.toEnglishDigits(code).trim().uppercase())
                showInventoryScanner = false
            },
            onDismiss = { showInventoryScanner = false }
        )
    }

    if (showHistoryScanner) {
        CameraCodeScannerDialog(
            title = "اسکن سریال برای مشاهده تایم‌لاین",
            scanTarget = CameraScanTarget.SERIAL_NUMBER,
            initialMode = CameraScanMode.BARCODE,
            onCodeScanned = { code ->
                val clean = DateUtils.toEnglishDigits(code).trim().uppercase()
                historySearch = clean
                expandedSerials = expandedSerials + clean
                showHistoryScanner = false
            },
            onDismiss = { showHistoryScanner = false }
        )
    }
}

@Composable
private fun InventoryStatPill(
    label: String,
    value: String,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConsumableInventoryCard(
    item: ConsumableEntity,
    historyCount: Int,
    onOpenDetails: () -> Unit,
    onIssueOrTransfer: () -> Unit,
    onReturnToWarehouse: () -> Unit,
    onViewTimeline: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = LocalThemeExtras.current
    val isAssigned = item.currentEmployeeName.isNotBlank()
    val isDefective = item.status.contains("خراب") || item.status.contains("اسقاط")
    val (statusColor, statusBg) = when {
        isDefective -> extras.error to extras.errorContainer
        isAssigned -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
        else -> extras.success to extras.successContainer
    }
    val statusLabel = when {
        isDefective -> "خراب / اسقاط"
        isAssigned -> "تحویل به همکار"
        else -> "موجود در انبار"
    }

    ModernCard(
        onClick = onOpenDetails,
        cornerRadius = 15.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("consumable_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 11.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = if (extras.isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(item.category),
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusDot(color = statusColor, size = 7.dp)
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.serialNumber.isNotBlank()) {
                        Text("|", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outlineVariant)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = item.serialNumber,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                val metaLine = buildList {
                    add(statusLabel)
                    if (isAssigned) add(item.currentEmployeeName)
                    if (item.category.isNotBlank()) add(item.category)
                    if (item.brand.isNotBlank()) add(item.brand)
                    if (item.compatibleModel.isNotBlank()) add(item.compatibleModel)
                }.joinToString(" | ")
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val consumableMenuActions = buildList {
                add(
                    PersianActionItem(
                        label = "مشاهده جزئیات قطعه",
                        icon = Icons.Rounded.Info,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenDetails
                    )
                )
                if (!isDefective) {
                    add(
                        PersianActionItem(
                            label = if (isAssigned) "جابجایی به همکار دیگر" else "تحویل به همکار",
                            icon = if (isAssigned) Icons.Rounded.SwapHoriz else Icons.Rounded.PersonAdd,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onIssueOrTransfer
                        )
                    )
                }
                if (isAssigned) {
                    add(
                        PersianActionItem(
                            label = "عودت به انبار",
                            icon = Icons.Rounded.Warehouse,
                            tint = extras.warning,
                            onClick = onReturnToWarehouse
                        )
                    )
                }
                if (historyCount > 0 && item.serialNumber.isNotBlank()) {
                    add(
                        PersianActionItem(
                            label = "تایم‌لاین گردش سریال",
                            icon = Icons.Rounded.Timeline,
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = onViewTimeline
                        )
                    )
                }
                add(
                    PersianActionItem(
                        label = "ویرایش مشخصات قطعه",
                        icon = Icons.Rounded.Edit,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onEdit
                    )
                )
                add(
                    PersianActionItem(
                        label = "حذف قطعه",
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        onClick = onDelete
                    )
                )
            }
            PersianActionMenuButton(
                actions = consumableMenuActions,
                compactIconOnly = true,
                testTagName = "consumable_actions_menu_${item.id}"
            )
        }
    }
}

@Composable
private fun ConsumableDetailDialog(
    item: ConsumableEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onIssueOrTransfer: () -> Unit,
    onReturnToWarehouse: () -> Unit
) {
    val isAssigned = item.currentEmployeeName.isNotBlank()
    val isDefective = item.status.contains("خراب") || item.status.contains("اسقاط")

    ModernFullScreenModal(
        onDismissRequest = onDismiss,
        title = item.name,
        subtitle = "${item.category} | ${item.status}",
        actions = {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "ویرایش",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        modifier = Modifier.testTag("consumable_detail_dialog"),
        bottomBar = {
            if (!isDefective || isAssigned) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isAssigned) {
                                OutlinedButton(
                                    onClick = onReturnToWarehouse,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("عودت به انبار", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (!isDefective) {
                                Button(
                                    onClick = onIssueOrTransfer,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        if (isAssigned) "جابجایی همکار" else "تحویل به همکار",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ModernCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ConsumableDetailLine("عنوان قطعه", item.name)
                        ConsumableDetailLine("دسته‌بندی", item.category)
                        if (item.serialNumber.isNotBlank()) {
                            ConsumableDetailLine("شماره سریال", item.serialNumber, mono = true)
                        }
                        if (item.brand.isNotBlank()) ConsumableDetailLine("برند", item.brand)
                        if (item.model.isNotBlank()) ConsumableDetailLine("مدل", item.model)
                        if (item.connectionType.isNotBlank()) ConsumableDetailLine("نوع اتصال", item.connectionType)
                        if (item.compatibleModel.isNotBlank()) ConsumableDetailLine("دستگاه سازگار", item.compatibleModel)
                        ConsumableDetailLine(
                            "موجودی / حداقل آستانه",
                            "${DateUtils.formatNumber(item.quantity)} ${item.unit} (حداقل: ${DateUtils.formatNumber(item.minThreshold)})"
                        )
                        ConsumableDetailLine("وضعیت فعلی", item.status)
                        if (isAssigned) {
                            ConsumableDetailLine("تحویل‌گیرنده فعلی", item.currentEmployeeName)
                            if (item.currentLocationName.isNotBlank()) {
                                ConsumableDetailLine("واحد استقرار", item.currentLocationName)
                            }
                            if (item.currentAssetCode.isNotBlank() || item.currentAssetTitle.isNotBlank()) {
                                ConsumableDetailLine(
                                    "تجهیز مرتبط",
                                    listOf(item.currentAssetTitle, item.currentAssetCode).filter { it.isNotBlank() }.joinToString(" | ")
                                )
                            }
                        }
                        if (item.notes.isNotBlank()) {
                            ConsumableDetailLine("توضیحات", item.notes)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsumableDetailLine(label: String, value: String, mono: Boolean = false) {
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
        if (mono) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SerialMovementTimelineCard(
    group: SerialMovementGroup,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onDeleteEvent: (ConsumableIssueEntity) -> Unit
) {
    val extras = LocalThemeExtras.current
    val isInWarehouse = group.currentHolder.isBlank()
    val holderAccent = if (isInWarehouse) extras.success else MaterialTheme.colorScheme.secondary

    ModernCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(holderAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(group.category),
                        contentDescription = null,
                        tint = holderAccent,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EllipsizedTooltipText(
                            text = group.itemName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = group.serialNumber,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    EllipsizedTooltipText(
                        text = buildList {
                            add(if (isInWarehouse) "انبار فناوری اطلاعات" else "در اختیار: ${group.currentHolder}")
                            add("${DateUtils.formatNumber(group.events.size)} گردش")
                            add(DateUtils.formatShamsiDate(group.latestTimestamp))
                        }.joinToString(" | "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "بستن تایم‌لاین" else "نمایش تایم‌لاین",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    group.events.forEachIndexed { index, event ->
                        val isReturn = event.actionType.contains("عودت")
                        val isTransfer = event.actionType.contains("جابجایی") ||
                            (event.fromEmployeeName.isNotBlank() && !event.fromEmployeeName.contains("انبار") && !isReturn)
                        val accent = when {
                            isReturn -> extras.success
                            isTransfer -> extras.info
                            else -> MaterialTheme.colorScheme.secondary
                        }
                        val stepIcon = when {
                            isReturn -> Icons.Rounded.Warehouse
                            isTransfer -> Icons.Rounded.SwapHoriz
                            else -> Icons.Rounded.PersonAdd
                        }
                        val fromLabel = event.fromEmployeeName.ifBlank { "انبار فناوری اطلاعات" }
                        val toLabel = event.employeeName.ifBlank { "انبار فناوری اطلاعات" }
                        val title = "$fromLabel ← $toLabel"
                        val subtitle = buildList {
                            if (event.locationName.isNotBlank()) add("واحد: ${event.locationName}")
                            if (event.assetTitle.isNotBlank() || event.assetCode.isNotBlank()) {
                                val assetDesc = listOf(event.assetTitle, event.assetCode)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" | ")
                                add("دستگاه مرتبط: $assetDesc")
                            }
                        }.joinToString("\n")

                        Column {
                            GraphicalTimelineItem(
                                title = title,
                                subtitle = subtitle,
                                dateText = DateUtils.formatShamsiDate(event.issuedAt),
                                icon = stepIcon,
                                accentColor = accent,
                                isFirst = index == 0,
                                isLast = index == group.events.lastIndex,
                                badgeText = event.actionType.ifBlank { "تحویل" },
                                footerText = event.notes.takeIf { it.isNotBlank() }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (index == group.events.lastIndex) 0.dp else 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { onDeleteEvent(event) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف این ردیف سابقه",
                                        tint = extras.error,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "حذف ردیف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegacyIssueCard(
    issue: ConsumableIssueEntity,
    onDelete: () -> Unit
) {
    val extras = LocalThemeExtras.current
    ModernCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${issue.consumableName} | ${issue.employeeName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildList {
                        add(DateUtils.formatShamsiDate(issue.issuedAt))
                        if (issue.locationName.isNotBlank()) add(issue.locationName)
                        if (issue.assetCode.isNotBlank()) add(issue.assetCode)
                    }.joinToString(" | "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = extras.error)
            }
        }
    }
}

private fun categoryIcon(category: String): ImageVector = when (category) {
    "ماوس" -> Icons.Rounded.Mouse
    "کیبورد" -> Icons.Rounded.Keyboard
    "کارتریج" -> Icons.Rounded.Print
    else -> Icons.Rounded.Inventory2
}
