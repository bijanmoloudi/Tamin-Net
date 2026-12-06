package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import com.example.ui.components.GraphicalTimelineItem
import com.example.ui.components.ModernRtlDialog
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsumablesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    BackHandler {
        viewModel.navigateTo(ScreenTab.MoreMenu)
    }

    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allConsumables by viewModel.allConsumables.collectAsStateWithLifecycle()
    val allConsumableIssues by viewModel.allConsumableIssues.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val allAssets by viewModel.allAssets.collectAsStateWithLifecycle()
    val allOptions by viewModel.allOptions.collectAsStateWithLifecycle()

    // 0 = انبار و اقلام سریال‌دار | 1 = سوابق تحویل و تایم‌لاین
    var activeSubTab by remember { mutableIntStateOf(0) }

    // Inventory tab filters
    var inventorySearch by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("همه") }
    var showInventoryScanner by remember { mutableStateOf(false) }

    // History timeline tab filters
    var historySearch by remember { mutableStateOf("") }
    var showHistoryScanner by remember { mutableStateOf(false) }
    var expandedSerials by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Dialog states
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

    val filteredInventory = remember(allConsumables, inventorySearch, selectedCategory) {
        val q = DateUtils.toEnglishDigits(inventorySearch).trim()
        allConsumables.filter { item ->
            val catOk = selectedCategory == "همه" || item.category == selectedCategory
            val queryOk = q.isEmpty() ||
                item.name.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.serialNumber.contains(q, ignoreCase = true) ||
                item.brand.contains(q, ignoreCase = true) ||
                item.model.contains(q, ignoreCase = true) ||
                item.compatibleModel.contains(q, ignoreCase = true) ||
                item.currentEmployeeName.contains(q, ignoreCase = true)
            catOk && queryOk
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
        floatingActionButton = {
            if (activeSubTab == 0) {
                ExtendedFloatingActionButton(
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
                    icon = { Icon(Icons.Rounded.Add, contentDescription = "ثبت قطعه مصرفی") },
                    text = { Text("قطعه جدید") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_consumable")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("consumables_screen")
        ) {
            // Top Segmented Tab Switcher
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SubTabPill(
                            title = "انبار سریال‌دار | ${DateUtils.formatNumber(allConsumables.size)}",
                            icon = Icons.Rounded.Inventory2,
                            selected = activeSubTab == 0,
                            onClick = { activeSubTab = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("consumables_tab_inventory")
                        )
                        SubTabPill(
                            title = "سوابق و تایم‌لاین | ${DateUtils.formatNumber(allConsumableIssues.size)}",
                            icon = Icons.Rounded.Timeline,
                            selected = activeSubTab == 1,
                            onClick = { activeSubTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("consumables_tab_history")
                        )
                    }

                    if (activeSubTab == 0) {
                        // Inventory Search + Camera Serial Scanner
                        OutlinedTextField(
                            value = inventorySearch,
                            onValueChange = { inventorySearch = it },
                            placeholder = {
                                Text(
                                    "جستجو نام، برند، مدل یا شماره سریال...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (inventorySearch.isNotEmpty()) {
                                        IconButton(onClick = { inventorySearch = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                        }
                                    }
                                    IconButton(
                                        onClick = { showInventoryScanner = true },
                                        modifier = Modifier.testTag("inventory_scan_serial_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.QrCodeScanner,
                                            contentDescription = "اسکن سریال با دوربین",
                                            tint = BrandTealSecondary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("consumables_inventory_search")
                        )

                        // Category filter row
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == "همه",
                                    onClick = { selectedCategory = "همه" },
                                    label = { Text("همه") }
                                )
                            }
                            items(dynamicCategories) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    } else {
                        // History Search (Employee, Item Type, Serial, Asset Code) + Camera Scanner
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = historySearch,
                                onValueChange = { historySearch = it },
                                placeholder = {
                                    Text(
                                        "نام همکار، نوع کالا، شماره سریال یا کد اموال...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (historySearch.isNotEmpty()) {
                                            IconButton(onClick = { historySearch = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                            }
                                        }
                                        IconButton(
                                            onClick = { showHistoryScanner = true },
                                            modifier = Modifier.testTag("history_scan_serial_btn")
                                        ) {
                                            Icon(
                                                Icons.Rounded.QrCodeScanner,
                                                contentDescription = "اسکن سریال در سوابق",
                                                tint = BrandTealSecondary
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("consumables_history_search")
                            )

                            FilledTonalIconButton(
                                onClick = {
                                    viewModel.exportConsumableIssuesReport(
                                        subset = filteredHistoryIssues,
                                        reportTitle = "سوابق تحویل و جابجایی قطعات مصرفی"
                                    )
                                },
                                modifier = Modifier
                                    .size(50.dp)
                                    .testTag("export_consumable_history_btn"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = StatusSuccessContainer,
                                    contentColor = StatusSuccess
                                )
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = "خروجی اکسل سوابق")
                            }
                        }
                    }
                }
            }

            if (activeSubTab == 0) {
                // TAB 0: SERIAL-TRACKED INVENTORY
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isTablet) 24.dp else 16.dp,
                        end = if (isTablet) 24.dp else 16.dp,
                        top = 14.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Compact Summary KPI Row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InventoryStatPill(
                                label = "کل قطعات",
                                value = DateUtils.formatNumber(allConsumables.size),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            InventoryStatPill(
                                label = "موجود در انبار",
                                value = DateUtils.formatNumber(inStockCount),
                                color = StatusSuccess,
                                modifier = Modifier.weight(1f)
                            )
                            InventoryStatPill(
                                label = "در اختیار پرسنل",
                                value = DateUtils.formatNumber(assignedCount),
                                color = BrandTealSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (filteredInventory.isEmpty()) {
                        item {
                            EmptyConsumableState(
                                icon = Icons.Rounded.QrCode2,
                                title = if (allConsumables.isEmpty()) {
                                    "انبار قطعات مصرفی خالی است"
                                } else {
                                    "قطعه‌ای با این جستجو یافت نشد"
                                },
                                subtitle = if (allConsumables.isEmpty()) {
                                    "برای ثبت ماوس، کیبورد یا کارتریج با اسکن بارکد سریال، دکمه «قطعه جدید» را لمس کنید."
                                } else {
                                    "عبارت جستجو یا دسته‌بندی را تغییر دهید."
                                }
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
                // TAB 1: INLINE EXPANDABLE SERIAL MOVEMENT TIMELINE
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isTablet) 24.dp else 16.dp,
                        end = if (isTablet) 24.dp else 16.dp,
                        top = 14.dp,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (serialGroups.isEmpty() && legacyNonSerialIssues.isEmpty()) {
                        item {
                            EmptyConsumableState(
                                icon = Icons.Rounded.Timeline,
                                title = "سابقه تحویلی یافت نشد",
                                subtitle = "پس از تحویل یا جابجایی قطعات مصرفی، تایم‌لاین کامل گردش هر سریال در اینجا نمایش داده می‌شود."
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

    // Dialogs
    editingItem?.let { item ->
        ConsumableEditDialog(
            initialItem = item,
            categories = dynamicCategories,
            allOptions = allOptions,
            allAssets = allAssets,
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
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (markFaulty) StatusError else MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "عودت قطعه به انبار",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        IconButton(onClick = { itemToReturn = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.White)
                        }
                    }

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
                            color = if (markFaulty) StatusError.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (markFaulty) StatusError.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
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
                                        color = if (markFaulty) StatusError else MaterialTheme.colorScheme.onSurface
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
                                        checkedTrackColor = StatusError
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("return_consumable_notes_input")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                            shape = RoundedCornerShape(12.dp)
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
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (markFaulty) StatusError else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                text = if (markFaulty) "عودت (خراب / اسقاط)" else "تأیید عودت",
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
                inventorySearch = DateUtils.toEnglishDigits(code).trim().uppercase()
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
private fun SubTabPill(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InventoryStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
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
    onIssueOrTransfer: () -> Unit,
    onReturnToWarehouse: () -> Unit,
    onViewTimeline: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isAssigned = item.currentEmployeeName.isNotBlank()
    val isDefective = item.status.contains("خراب") || item.status.contains("اسقاط")
    val statusColor = when {
        isDefective -> StatusError
        isAssigned -> BrandTealSecondary
        else -> StatusSuccess
    }
    val statusLabel = when {
        isDefective -> "خراب / اسقاط"
        isAssigned -> "تحویل به همکار"
        else -> "موجود در انبار"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Icon, Name, Category & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(statusColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(item.category),
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.connectionType.isNotBlank()) {
                            Text(
                                text = "| ${item.connectionType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (item.brand.isNotBlank()) {
                            Text(
                                text = "| ${item.brand}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Serial Badge + History Shortcut
            if (item.serialNumber.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = item.serialNumber,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (historyCount > 0) {
                        TextButton(
                            onClick = onViewTimeline,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.Timeline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "تایم‌لاین | ${DateUtils.formatNumber(historyCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Compatible Printers Chips (for Cartridges)
            if (item.compatibleModel.isNotBlank()) {
                val printers = remember(item.compatibleModel) {
                    item.compatibleModel.split("|", "،", ",").map { it.trim() }.filter { it.isNotBlank() }
                }
                if (printers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        printers.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            ) {
                                Text(
                                    text = p,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Current Holder Banner
            if (isAssigned) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandTealContainer.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, BrandTealSecondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = BrandTealSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildList {
                                    add("تحویل به: ${item.currentEmployeeName}")
                                    if (item.currentLocationName.isNotBlank()) add(item.currentLocationName)
                                }.joinToString(" | "),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (item.currentAssetCode.isNotBlank() || item.currentAssetTitle.isNotBlank()) {
                                Text(
                                    text = listOf(item.currentAssetTitle, item.currentAssetCode)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" | "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isDefective) {
                    Button(
                        onClick = onIssueOrTransfer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAssigned) BrandTealSecondary else MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (isAssigned) Icons.Rounded.SwapHoriz else Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAssigned) "جابجایی همکار" else "تحویل به همکار",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                if (isAssigned) {
                    OutlinedButton(
                        onClick = onReturnToWarehouse,
                        modifier = Modifier.heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Warehouse, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("عودت", style = MaterialTheme.typography.labelMedium)
                    }
                }

                IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "ویرایش قطعه",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف قطعه",
                        tint = StatusError
                    )
                }
            }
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
    val isInWarehouse = group.currentHolder.isBlank()
    val holderAccent = if (isInWarehouse) StatusSuccess else BrandTealSecondary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Clickable Header Row — expands inline without opening another screen!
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
                        Text(
                            text = group.itemName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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

                    Text(
                        text = buildList {
                            add(if (isInWarehouse) "وضعیت فعلی: انبار فناوری اطلاعات" else "در اختیار: ${group.currentHolder}")
                            add("${DateUtils.formatNumber(group.events.size)} گردش")
                            add("آخرین تاریخ: ${DateUtils.formatShamsiDate(group.latestTimestamp)}")
                        }.joinToString(" | "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "بستن تایم‌لاین" else "نمایش تایم‌لاین",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Inline Expandable Vertical Timeline (Newest to Oldest)
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    group.events.forEachIndexed { index, event ->
                        val isReturn = event.actionType.contains("عودت")
                        val isTransfer = event.actionType.contains("جابجایی") ||
                            (event.fromEmployeeName.isNotBlank() && !event.fromEmployeeName.contains("انبار") && !isReturn)
                        val accent = when {
                            isReturn -> StatusSuccess
                            isTransfer -> StatusInfo
                            else -> BrandTealSecondary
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
                                        tint = StatusError,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "حذف ردیف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusError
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${issue.consumableName} | ${issue.employeeName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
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
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = StatusError)
            }
        }
    }
}

@Composable
private fun EmptyConsumableState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun categoryIcon(category: String): ImageVector = when (category) {
    "ماوس" -> Icons.Rounded.Mouse
    "کیبورد" -> Icons.Rounded.Keyboard
    "کارتریج" -> Icons.Rounded.Print
    else -> Icons.Rounded.Inventory2
}
