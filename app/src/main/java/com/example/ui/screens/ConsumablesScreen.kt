package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.ConsumableEntity
import com.example.data.local.entities.ConsumableIssueEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun ConsumablesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val consumables by viewModel.allConsumables.collectAsStateWithLifecycle()
    val lowStockList by viewModel.lowStockConsumables.collectAsStateWithLifecycle()
    val allIssues by viewModel.allConsumableIssues.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val allAssets by viewModel.allAssets.collectAsStateWithLifecycle()
    val allOptions by viewModel.allOptions.collectAsStateWithLifecycle()

    val consumableCategories = remember(allOptions) {
        val db = allOptions.filter { it.category == BranchPresets.OPT_CONSUMABLE_CAT }.map { it.optionValue }
        if (db.isNotEmpty()) db else BranchPresets.consumableCategories
    }
    val consumableUnits = remember(allOptions) {
        val db = allOptions.filter { it.category == BranchPresets.OPT_CONSUMABLE_UNIT }.map { it.optionValue }
        if (db.isNotEmpty()) db else BranchPresets.consumableUnits
    }

    // 0 = Warehouse Stock, 1 = Personnel Issuance History
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("همه") }
    var historyQuery by remember { mutableStateOf("") }
    var historyEmployeeFilter by remember { mutableStateOf("همه") }

    var editingConsumable by remember { mutableStateOf<ConsumableEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<ConsumableEntity?>(null) }
    var itemToIssue by remember { mutableStateOf<ConsumableEntity?>(null) }
    var issueToDelete by remember { mutableStateOf<ConsumableIssueEntity?>(null) }

    val filteredStock = remember(consumables, selectedCategory) {
        when (selectedCategory) {
            "همه" -> consumables
            "کمبود موجودی" -> consumables.filter { it.quantity <= it.minThreshold }
            else -> consumables.filter { it.category == selectedCategory }
        }
    }

    val distinctRecipients = remember(allIssues) {
        allIssues.map { it.employeeName }.filter { it.isNotBlank() }.distinct()
    }

    val filteredIssues = remember(allIssues, historyQuery, historyEmployeeFilter) {
        val q = DateUtils.toEnglishDigits(historyQuery).trim()
        allIssues.filter { issue ->
            val matchesEmp = historyEmployeeFilter == "همه" || issue.employeeName == historyEmployeeFilter
            val matchesQ = if (q.isEmpty()) true else {
                issue.consumableName.contains(q, ignoreCase = true) ||
                    issue.employeeName.contains(q, ignoreCase = true) ||
                    issue.locationName.contains(q, ignoreCase = true) ||
                    issue.assetCode.contains(q, ignoreCase = true) ||
                    issue.assetTitle.contains(q, ignoreCase = true) ||
                    issue.category.contains(q, ignoreCase = true) ||
                    issue.notes.contains(q, ignoreCase = true)
            }
            matchesEmp && matchesQ
        }
    }

    // Quick lookup of the most recent delivery per consumable item
    val latestIssueByItem = remember(allIssues) {
        val map = mutableMapOf<String, ConsumableIssueEntity>()
        allIssues.forEach { issue ->
            val idKey = if (issue.consumableId > 0L) "id:${issue.consumableId}" else ""
            val nameKey = "name:${issue.consumableName.trim().lowercase()}"
            if (idKey.isNotEmpty() && idKey !in map) map[idKey] = issue
            if (nameKey !in map) map[nameKey] = issue
        }
        map
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (activeTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingConsumable = ConsumableEntity(
                            branchId = activeBranch?.id ?: 0L,
                            name = "",
                            category = consumableCategories.first(),
                            quantity = 1,
                            minThreshold = 2,
                            unit = consumableUnits.first()
                        )
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = "افزودن کالای مصرفی") },
                    text = { Text("کالای جدید") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_consumable")
                )
            } else if (consumables.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { itemToIssue = consumables.first() },
                    icon = { Icon(Icons.Rounded.HowToReg, contentDescription = "ثبت تحویل به همکار") },
                    text = { Text("ثبت تحویل جدید") },
                    containerColor = BrandTealSecondary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_quick_issue_consumable")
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
            // Top Header + 2-Tab Switcher
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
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
                                text = "اقلام مصرفی و سوابق تحویل",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${DateUtils.formatNumber(consumables.size)} قلم در انبار | ${DateUtils.formatNumber(allIssues.size)} تحویل ثبت‌شده | ${DateUtils.formatNumber(lowStockList.size)} کمبود",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (lowStockList.isNotEmpty()) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (activeTab == 0 && consumables.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = { viewModel.exportConsumablesReport() },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اکسل انبار", style = MaterialTheme.typography.labelMedium)
                            }
                        } else if (activeTab == 1 && filteredIssues.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    val title = if (historyEmployeeFilter != "همه") {
                                        "سوابق تحویل اقلام مصرفی | $historyEmployeeFilter"
                                    } else {
                                        "گزارش سوابق تحویل اقلام مصرفی به پرسنل"
                                    }
                                    viewModel.exportConsumableIssuesReport(filteredIssues, title)
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("export_consumable_issues_btn")
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اکسل سوابق", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // 2-Tab Segmented Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = listOf(
                            Triple(0, "موجودی انبار (${DateUtils.formatNumber(consumables.size)})", Icons.Rounded.Inventory),
                            Triple(1, "سوابق تحویل پرسنل (${DateUtils.formatNumber(allIssues.size)})", Icons.Rounded.HowToReg)
                        )
                        tabs.forEach { (idx, label, icon) ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeTab = idx }
                                    .testTag(if (idx == 0) "tab_consumables_stock" else "tab_consumables_history")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (activeTab == 0) {
                        // 1-Tap Quick Add Presets for Minimal Typing
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "افزودن سریع اقلام پرمصرف شعبه:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(BranchPresets.quickConsumableTemplates) { tpl ->
                                    AssistChip(
                                        onClick = {
                                            editingConsumable = ConsumableEntity(
                                                branchId = activeBranch?.id ?: 0L,
                                                name = tpl.name,
                                                category = tpl.category,
                                                compatibleModel = tpl.compatibleModel,
                                                quantity = tpl.minThreshold + 2,
                                                minThreshold = tpl.minThreshold,
                                                unit = tpl.unit
                                            )
                                        },
                                        label = { Text(tpl.name, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.AddCircleOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = BrandTealSecondary
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // Category filter row
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val cats = listOf("همه", "کمبود موجودی") + consumableCategories
                            items(cats) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (cat == "کمبود موجودی") StatusWarning else MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    } else {
                        // History Search & Employee Filter Bar
                        OutlinedTextField(
                            value = historyQuery,
                            onValueChange = { historyQuery = it },
                            placeholder = { Text("جستجو نام همکار، کالای مصرفی، کد اموال یا پرینتر...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (historyQuery.isNotEmpty()) {
                                    IconButton(onClick = { historyQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("consumable_history_search_input")
                        )

                        if (distinctRecipients.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = historyEmployeeFilter == "همه",
                                        onClick = { historyEmployeeFilter = "همه" },
                                        label = { Text("همه همکاران", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                                items(distinctRecipients) { empName ->
                                    FilterChip(
                                        selected = historyEmployeeFilter == empName,
                                        onClick = { historyEmployeeFilter = empName },
                                        label = { Text(empName, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeTab == 0) {
                // ==================== TAB 0: WAREHOUSE STOCK ====================
                if (filteredStock.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "انبار قطعات مصرفی خالی است",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "از نوار «افزودن سریع» بالا برای ثبت کارتریج، ماوس، کیبورد، پچ‌کورد، باتری UPS و رم استفاده کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (isTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 330.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filteredStock, key = { it.id }) { item ->
                            val lastIssue = latestIssueByItem["id:${item.id}"]
                                ?: latestIssueByItem["name:${item.name.trim().lowercase()}"]
                            ConsumableCard(
                                item = item,
                                lastIssue = lastIssue,
                                onIssue = { itemToIssue = item },
                                onViewHistory = {
                                    historyQuery = item.name
                                    historyEmployeeFilter = "همه"
                                    activeTab = 1
                                },
                                onIncrement = { viewModel.adjustConsumableStock(item, +1) },
                                onDecrement = { viewModel.adjustConsumableStock(item, -1) },
                                onEdit = { editingConsumable = item },
                                onDelete = { itemToDelete = item }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredStock, key = { it.id }) { item ->
                            val lastIssue = latestIssueByItem["id:${item.id}"]
                                ?: latestIssueByItem["name:${item.name.trim().lowercase()}"]
                            ConsumableCard(
                                item = item,
                                lastIssue = lastIssue,
                                onIssue = { itemToIssue = item },
                                onViewHistory = {
                                    historyQuery = item.name
                                    historyEmployeeFilter = "همه"
                                    activeTab = 1
                                },
                                onIncrement = { viewModel.adjustConsumableStock(item, +1) },
                                onDecrement = { viewModel.adjustConsumableStock(item, -1) },
                                onEdit = { editingConsumable = item },
                                onDelete = { itemToDelete = item }
                            )
                        }
                    }
                }
            } else {
                // ==================== TAB 1: PERSONNEL ISSUANCE HISTORY ====================
                if (filteredIssues.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HowToReg,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = if (allIssues.isEmpty()) "هنوز تحویلی به پرسنل ثبت نشده است" else "موردی با این فیلتر یافت نشد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "در تب «موجودی انبار»، روی دکمه «تحویل به همکار» هر کارتریج، ماوس، کیبورد یا قطعه بزنید تا تاریخ، نام همکار و تجهیز مرتبط دقیقاً ثبت شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = if (isTablet) 24.dp else 16.dp, end = if (isTablet) 24.dp else 16.dp, top = 14.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            val totalQty = filteredIssues.sumOf { it.quantity }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "جمع موارد فیلترشده: ${DateUtils.formatNumber(filteredIssues.size)} نوبت تحویل",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "مجموع تعداد: ${DateUtils.formatNumber(totalQty)} قلم",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandTealSecondary
                                    )
                                }
                            }
                        }

                        items(filteredIssues, key = { it.id }) { issue ->
                            ConsumableIssueHistoryCard(
                                issue = issue,
                                onDelete = { issueToDelete = issue }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog 1: Add / Edit Consumable Warehouse Item
    editingConsumable?.let { draft ->
        ConsumableEditDialog(
            initialItem = draft,
            categories = consumableCategories,
            units = consumableUnits,
            onDismiss = { editingConsumable = null },
            onSave = { saved ->
                viewModel.saveConsumable(saved)
                editingConsumable = null
            }
        )
    }

    // Dialog 2: Issue Consumable to Employee (with Device/Printer & Smart History Alert!)
    itemToIssue?.let { initialItem ->
        IssueConsumableDialog(
            initialConsumable = initialItem,
            allConsumables = consumables,
            employees = allEmployees,
            assets = allAssets,
            existingIssues = allIssues,
            onDismiss = { itemToIssue = null },
            onConfirmIssue = { selectedItem, qty, empId, empName, locName, assetId, assetCode, assetTitle, notes ->
                viewModel.issueConsumable(
                    consumable = selectedItem,
                    quantity = qty,
                    employeeId = empId,
                    employeeName = empName,
                    locationName = locName,
                    assetId = assetId,
                    assetCode = assetCode,
                    assetTitle = assetTitle,
                    notes = notes
                )
                itemToIssue = null
            }
        )
    }

    // Dialog 3: Delete Consumable Item Confirmation
    itemToDelete?.let { item ->
        ConfirmActionDialog(
            title = "حذف کالای مصرفی",
            message = "آیا از حذف «${item.name}» از انبار این شعبه اطمینان دارید؟",
            confirmText = "بله، حذف کالا",
            isDestructive = true,
            onConfirm = { viewModel.deleteConsumable(item) },
            onDismiss = { itemToDelete = null }
        )
    }

    // Dialog 4: Delete / Undo Issuance Record Confirmation
    issueToDelete?.let { issue ->
        ConfirmActionDialog(
            title = "حذف سابقه تحویل و بازگشت به انبار",
            message = "آیا سابقه تحویل ${DateUtils.formatNumber(issue.quantity)} ${issue.unit} «${issue.consumableName}» به «${issue.employeeName}» حذف و به موجودی انبار بازگردانده شود؟",
            confirmText = "حذف و برگشت به انبار",
            isDestructive = true,
            onConfirm = { viewModel.deleteConsumableIssue(issue, restoreStock = true) },
            onDismiss = { issueToDelete = null }
        )
    }
}

@Composable
private fun ConsumableCard(
    item: ConsumableEntity,
    lastIssue: ConsumableIssueEntity?,
    onIssue: () -> Unit,
    onViewHistory: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isLow = item.quantity <= item.minThreshold
    val statusColor = when {
        item.quantity == 0 -> StatusError
        isLow -> StatusWarning
        else -> StatusSuccess
    }
    val statusBg = when {
        item.quantity == 0 -> StatusErrorContainer
        isLow -> StatusWarningContainer
        else -> StatusSuccessContainer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isLow) statusColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(item.category)
                            if (item.compatibleModel.isNotBlank()) append(" | ${item.compatibleModel}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg
                ) {
                    Text(
                        text = when {
                            item.quantity == 0 -> "ناموجود"
                            isLow -> "رو به اتمام"
                            else -> "موجود"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Last Issuance Mini Summary (tap to open filtered history!)
            if (lastIssue != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onViewHistory)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HowToReg,
                            contentDescription = null,
                            tint = BrandTealSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "آخرین تحویل: ${lastIssue.employeeName} | ${DateUtils.formatShamsiDate(lastIssue.issuedAt)} | ${DateUtils.formatRelativeTime(lastIssue.issuedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (lastIssue.assetTitle.isNotBlank() || lastIssue.assetCode.isNotBlank()) {
                                val devLabel = listOf(lastIssue.assetTitle, lastIssue.assetCode)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" | ")
                                Text(
                                    text = "دستگاه: $devLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "مشاهده سوابق",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Instant 1-Tap Stock Stepper Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "موجودی: ${DateUtils.formatNumber(item.quantity)} ${item.unit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Text(
                        text = "نقطه سفارش: ${DateUtils.formatNumber(item.minThreshold)} ${item.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = onDecrement,
                        enabled = item.quantity > 0,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "کاهش موجودی")
                    }
                    FilledIconButton(
                        onClick = onIncrement,
                        modifier = Modifier.size(38.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = BrandTealSecondary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "افزایش موجودی")
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = StatusError, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Primary Action: Issue / Deliver to Colleague
            Button(
                onClick = onIssue,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("issue_consumable_btn_${item.id}")
            ) {
                Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تحویل به همکار و ثبت در سابقه", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ConsumableIssueHistoryCard(
    issue: ConsumableIssueEntity,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BrandTealSecondary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HowToReg,
                            contentDescription = null,
                            tint = BrandTealSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = issue.consumableName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${DateUtils.formatShamsiDate(issue.issuedAt)} | ${DateUtils.formatRelativeTime(issue.issuedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${DateUtils.formatNumber(issue.quantity)} ${issue.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف سابقه تحویل",
                            tint = StatusError,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Recipient & Unit Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(
                    text = buildString {
                        append("تحویل‌گیرنده: ${issue.employeeName}")
                        if (issue.locationName.isNotBlank()) append(" | ${issue.locationName}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            // Optional Linked Device / Printer Row
            if (issue.assetCode.isNotBlank() || issue.assetTitle.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Devices, contentDescription = null, tint = BrandTealSecondary, modifier = Modifier.size(15.dp))
                    Text(
                        text = "بابت دستگاه: ${listOf(issue.assetTitle, issue.assetCode).filter { it.isNotBlank() }.joinToString(" | ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (issue.notes.isNotBlank()) {
                Text(
                    text = "یادداشت: ${issue.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun IssueConsumableDialog(
    initialConsumable: ConsumableEntity,
    allConsumables: List<ConsumableEntity>,
    employees: List<EmployeeEntity>,
    assets: List<AssetEntity>,
    existingIssues: List<ConsumableIssueEntity>,
    onDismiss: () -> Unit,
    onConfirmIssue: (
        consumable: ConsumableEntity,
        quantity: Int,
        employeeId: Long?,
        employeeName: String,
        locationName: String,
        assetId: Long?,
        assetCode: String,
        assetTitle: String,
        notes: String
    ) -> Unit
) {
    var selectedConsumable by remember { mutableStateOf(initialConsumable) }
    var selectedEmployeeId by remember { mutableStateOf<Long?>(null) }
    var selectedEmployeeName by remember { mutableStateOf("") }
    var manualRecipientName by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    var selectedAsset by remember { mutableStateOf<AssetEntity?>(null) }
    var assetSearchQuery by remember { mutableStateOf("") }
    var quantity by remember { mutableIntStateOf(1) }
    var notes by remember { mutableStateOf("") }

    val effectiveRecipient = selectedEmployeeName.ifBlank { manualRecipientName.trim() }

    // Smart prior-delivery check for the chosen recipient!
    val previousForThisItem = remember(existingIssues, selectedConsumable.id, selectedConsumable.name, selectedEmployeeId, effectiveRecipient) {
        if (effectiveRecipient.isBlank()) null
        else existingIssues.firstOrNull { issue ->
            val sameEmp = (selectedEmployeeId != null && issue.employeeId == selectedEmployeeId) ||
                issue.employeeName.equals(effectiveRecipient, ignoreCase = true)
            val sameItem = (selectedConsumable.id > 0L && issue.consumableId == selectedConsumable.id) ||
                issue.consumableName.equals(selectedConsumable.name, ignoreCase = true)
            sameEmp && sameItem
        }
    }

    val recipientTotalCount = remember(existingIssues, selectedEmployeeId, effectiveRecipient) {
        if (effectiveRecipient.isBlank()) 0
        else existingIssues.count { issue ->
            (selectedEmployeeId != null && issue.employeeId == selectedEmployeeId) ||
                issue.employeeName.equals(effectiveRecipient, ignoreCase = true)
        }
    }

    // Prioritize assets assigned to the chosen colleague (e.g. their printer or PC), then all branch assets
    val filteredAssets = remember(assets, selectedEmployeeId, assetSearchQuery) {
        val q = DateUtils.toEnglishDigits(assetSearchQuery).trim()
        val matched = if (q.isEmpty()) assets else assets.filter { a ->
            a.assetCode.contains(q, ignoreCase = true) ||
                a.category.contains(q, ignoreCase = true) ||
                a.brand.contains(q, ignoreCase = true) ||
                a.model.contains(q, ignoreCase = true) ||
                a.currentEmployeeName.contains(q, ignoreCase = true) ||
                a.currentLocationName.contains(q, ignoreCase = true)
        }
        if (selectedEmployeeId != null) {
            matched.sortedByDescending { it.currentEmployeeId == selectedEmployeeId }
        } else {
            matched
        }
    }

    fun formatAssetDisplayTitle(asset: AssetEntity): String {
        val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
        val detail = if (isPcCase) {
            asset.caseName.ifBlank { "کیس کامپیوتر" }
        } else {
            "${asset.brand} ${asset.model}".trim()
        }
        return listOf(asset.category, detail).filter { it.isNotBlank() }.joinToString(" ")
    }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.90f)
                .testTag("issue_consumable_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ثبت تحویل کالای مصرفی به همکار",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "تاریخ امروز: ${DateUtils.formatShamsiDate(System.currentTimeMillis())} | موجودی فعلی: ${DateUtils.formatNumber(selectedConsumable.quantity)} ${selectedConsumable.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Select Consumable Item (if opened from History FAB or switching item)
                    if (allConsumables.size > 1) {
                        item {
                            Text(
                                text = "کالای مصرفی:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(allConsumables, key = { it.id }) { item ->
                                    FilterChip(
                                        selected = selectedConsumable.id == item.id,
                                        onClick = { selectedConsumable = item },
                                        label = {
                                            Text(
                                                "${item.name} (${DateUtils.formatNumber(item.quantity)})",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = selectedConsumable.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "موجودی: ${DateUtils.formatNumber(selectedConsumable.quantity)} ${selectedConsumable.unit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrandTealSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // 2. Quantity Stepper
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                RequiredFieldLabel("تعداد تحویلی")
                                if (selectedConsumable.quantity < quantity) {
                                    Text(
                                        text = "موجودی انبار کمتر از تعداد انتخابی است",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusWarning
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { if (quantity > 1) quantity-- },
                                    enabled = quantity > 1,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "کاهش تعداد")
                                }
                                Text(
                                    text = "${DateUtils.formatNumber(quantity)} ${selectedConsumable.unit}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FilledIconButton(
                                    onClick = { quantity++ },
                                    modifier = Modifier.size(38.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = BrandTealSecondary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "افزایش تعداد")
                                }
                            }
                        }
                    }

                    // 3. Recipient Colleague Picker
                    item {
                        RequiredFieldLabel("همکار تحویل‌گیرنده")
                        Spacer(modifier = Modifier.height(6.dp))
                        if (employees.isNotEmpty()) {
                            SearchableEmployeePicker(
                                employees = employees,
                                selectedEmployeeId = selectedEmployeeId,
                                selectedEmployeeName = selectedEmployeeName,
                                allowStorageOption = false,
                                storageOptionLabel = "انتخاب همکار از لیست پرسنل شعبه",
                                onEmployeeSelected = { emp ->
                                    if (emp != null) {
                                        selectedEmployeeId = emp.id
                                        selectedEmployeeName = emp.fullName
                                        manualRecipientName = ""
                                        if (emp.defaultLocation.isNotBlank()) {
                                            locationName = emp.defaultLocation
                                        }
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = if (selectedEmployeeId != null) "" else manualRecipientName,
                            onValueChange = {
                                selectedEmployeeId = null
                                selectedEmployeeName = ""
                                manualRecipientName = it
                            },
                            label = { Text("یا ثبت دستی نام همکار / واحد") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_recipient_input")
                        )
                    }

                    // Smart Prior-Delivery Check Banner!
                    if (effectiveRecipient.isNotBlank()) {
                        item {
                            val hasPrior = previousForThisItem != null
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (hasPrior) StatusWarningContainer else StatusSuccessContainer,
                                border = BorderStroke(1.dp, if (hasPrior) StatusWarning else StatusSuccess),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasPrior) Icons.Rounded.WarningAmber else Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = if (hasPrior) StatusWarning else StatusSuccess,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (previousForThisItem != null) {
                                            Text(
                                                text = "سابقه قبلی برای «${selectedConsumable.name}»:",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusWarning
                                            )
                                            Text(
                                                text = "آخرین بار در تاریخ ${DateUtils.formatShamsiDate(previousForThisItem.issuedAt)} (${DateUtils.formatRelativeTime(previousForThisItem.issuedAt)}) تعداد ${DateUtils.formatNumber(previousForThisItem.quantity)} ${previousForThisItem.unit} تحویل داده شده است.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (previousForThisItem.assetTitle.isNotBlank() || previousForThisItem.assetCode.isNotBlank()) {
                                                Text(
                                                    text = "دستگاه قبلی: ${listOf(previousForThisItem.assetTitle, previousForThisItem.assetCode).filter { it.isNotBlank() }.joinToString(" | ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "اولین تحویل «${selectedConsumable.name}» به این همکار",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusSuccess
                                            )
                                            if (recipientTotalCount > 0) {
                                                Text(
                                                    text = "مجموع سوابق سایر اقلام این همکار: ${DateUtils.formatNumber(recipientTotalCount)} نوبت",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Optional Target Device / Printer Picker
                    if (assets.isNotEmpty()) {
                        item {
                            Text(
                                text = "دستگاه / پرینتر مرتبط:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = assetSearchQuery,
                                onValueChange = { assetSearchQuery = it },
                                placeholder = { Text("جستجو کد اموال، پرینتر، کیس، مدل...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedAsset == null,
                                        onClick = { selectedAsset = null },
                                        label = { Text("بدون دستگاه مشخص", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                                items(filteredAssets.take(16), key = { it.id }) { asset ->
                                    val isSel = selectedAsset?.id == asset.id
                                    val labelTitle = formatAssetDisplayTitle(asset)
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            selectedAsset = asset
                                            if (locationName.isBlank() && asset.currentLocationName.isNotBlank()) {
                                                locationName = asset.currentLocationName
                                            }
                                        },
                                        label = {
                                            Text(
                                                "$labelTitle | ${asset.assetCode}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 5. Location & Notes
                    item {
                        OutlinedTextField(
                            value = locationName,
                            onValueChange = { locationName = it },
                            label = { Text("واحد استقرار") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("توضیحات تحویل") },
                            placeholder = { Text("مثلاً: تعویض کارتریج تمام‌شده یا خرابی ماوس قبلی") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("issue_notes_input")
                        )
                    }
                }

                // Footer Buttons
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
                            if (effectiveRecipient.isNotBlank()) {
                                onConfirmIssue(
                                    selectedConsumable,
                                    quantity,
                                    selectedEmployeeId,
                                    effectiveRecipient,
                                    locationName,
                                    selectedAsset?.id,
                                    selectedAsset?.assetCode.orEmpty(),
                                    selectedAsset?.let { formatAssetDisplayTitle(it) }.orEmpty(),
                                    notes
                                )
                            }
                        },
                        enabled = effectiveRecipient.isNotBlank(),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_issue_consumable_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ثبت تحویل", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsumableEditDialog(
    initialItem: ConsumableEntity,
    categories: List<String>,
    units: List<String>,
    onDismiss: () -> Unit,
    onSave: (ConsumableEntity) -> Unit
) {
    var name by remember { mutableStateOf(initialItem.name) }
    var category by remember { mutableStateOf(initialItem.category) }
    var compatibleModel by remember { mutableStateOf(initialItem.compatibleModel) }
    var quantityStr by remember { mutableStateOf(initialItem.quantity.toString()) }
    var minThresholdStr by remember { mutableStateOf(initialItem.minThreshold.toString()) }
    var unit by remember { mutableStateOf(initialItem.unit) }
    var notes by remember { mutableStateOf(initialItem.notes) }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            LazyColumn(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = if (initialItem.id == 0L) "ثبت کالای مصرفی / یدکی" else "ویرایش کالای مصرفی",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { RequiredFieldLabel("نام کالا / قطعه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandTealSecondary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = compatibleModel,
                        onValueChange = { compatibleModel = it },
                        label = { Text("سازگار با دستگاه / مدل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = quantityStr,
                            onValueChange = { quantityStr = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() } },
                            label = { Text("موجودی فعلی") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = minThresholdStr,
                            onValueChange = { minThresholdStr = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() } },
                            label = { Text("نقطه سفارش") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                item {
                    Text("واحد شمارش:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(units) { u ->
                            FilterChip(
                                selected = unit == u,
                                onClick = { unit = u },
                                label = { Text(u, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("توضیحات") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                item {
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
                                if (name.isNotBlank()) {
                                    onSave(
                                        initialItem.copy(
                                            name = name.trim(),
                                            category = category,
                                            compatibleModel = compatibleModel.trim(),
                                            quantity = quantityStr.toIntOrNull() ?: 0,
                                            minThreshold = minThresholdStr.toIntOrNull() ?: 2,
                                            unit = unit,
                                            notes = notes.trim(),
                                            updatedAt = System.currentTimeMillis()
                                        )
                                    )
                                }
                            },
                            enabled = name.isNotBlank(),
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("ذخیره", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
