package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.MaintenanceLogs
import com.example.data.local.entities.MaintenanceTicketEntity
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactPickerField
import com.example.ui.components.CompactTextField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EllipsizedTooltipText
import com.example.ui.components.ModernBottomSheet
import com.example.ui.components.ModernCard
import com.example.ui.components.ModernEmptyState
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.ModernSearchBarRow
import com.example.ui.components.ModernSegmentedControl
import com.example.ui.components.ModernSheetActionRow
import com.example.ui.components.PersianActionItem
import com.example.ui.components.PersianActionMenuButton
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchablePickerSheet
import com.example.ui.components.StatusDot
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val extras = LocalThemeExtras.current
    val allTickets by viewModel.allTickets.collectAsState()
    val allMaintenanceLogs by viewModel.allMaintenanceLogs.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val openCount by viewModel.openTicketCount.collectAsState()
    val resolvedCount by viewModel.resolvedTicketCount.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0 = Tickets, 1 = Maintenance Logs
    var selectedFilter by remember { mutableStateOf("باز") }
    val searchQuery by viewModel.maintenanceSearchQuery.collectAsState()
    var logSearchQuery by remember { mutableStateOf("") }
    var showAddMaintenanceLogDialog by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var logToDelete by remember { mutableStateOf<MaintenanceLogs?>(null) }
    var ticketForDetail by remember { mutableStateOf<MaintenanceTicketEntity?>(null) }

    val displayedTickets = remember(allTickets, selectedFilter, searchQuery) {
        allTickets.filter { ticket ->
            val matchesStatus = when (selectedFilter) {
                "باز" -> ticket.status != "تکمیل شده"
                "انجام شده" -> ticket.status == "تکمیل شده"
                "فوری" -> (ticket.priority == "فوری" || ticket.priority == "حیاتی") && ticket.status != "تکمیل شده"
                else -> true
            }
            val q = searchQuery.trim()
            val matchesSearch = if (q.isEmpty()) true else {
                ticket.ticketNumber.contains(q, ignoreCase = true) ||
                    ticket.assetCode.contains(q, ignoreCase = true) ||
                    ticket.assetTitle.contains(q, ignoreCase = true) ||
                    ticket.issueDescription.contains(q, ignoreCase = true) ||
                    ticket.employeeName.contains(q, ignoreCase = true) ||
                    ticket.locationName.contains(q, ignoreCase = true) ||
                    ticket.vendorOrServiceCenter.contains(q, ignoreCase = true)
            }
            matchesStatus && matchesSearch
        }
    }

    val displayedLogs = remember(allMaintenanceLogs, logSearchQuery) {
        val q = DateUtils.toEnglishDigits(logSearchQuery).trim()
        if (q.isEmpty()) allMaintenanceLogs
        else allMaintenanceLogs.filter { log ->
            log.assetCode.contains(q, ignoreCase = true) ||
                log.actionTitle.contains(q, ignoreCase = true) ||
                log.technicianName.contains(q, ignoreCase = true) ||
                log.partsUsed.contains(q, ignoreCase = true) ||
                log.notes.contains(q, ignoreCase = true) ||
                log.ticketNumber.contains(q, ignoreCase = true)
        }
    }

    val totalRepairCost = remember(allTickets, allMaintenanceLogs) {
        allTickets.sumOf { it.costAmount } + allMaintenanceLogs.filter { it.ticketId == null }.sumOf { it.costAmount }
    }

    val isTicketFiltered = searchQuery.isNotBlank() || selectedFilter != "همه"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (activeTab == 0) {
                FloatingActionButton(
                    onClick = { viewModel.showNewTicketPickerDialog.value = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("fab_add_ticket")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "ثبت تیکت خرابی", modifier = Modifier.size(26.dp))
                }
            } else {
                FloatingActionButton(
                    onClick = { showAddMaintenanceLogDialog = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("fab_add_maintenance_log")
                ) {
                    Icon(Icons.Rounded.Handyman, contentDescription = "ثبت لاگ سرویس دوره‌ای", modifier = Modifier.size(24.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("maintenance_screen")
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
                        "تیکت‌ها (${DateUtils.formatNumber(allTickets.size)})",
                        "لاگ سرویس (${DateUtils.formatNumber(allMaintenanceLogs.size)})"
                    ),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it },
                    testTagPrefix = "maintenance_tab"
                )

                // Compact 3-pill inline stat row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    TicketMiniStat(
                        label = "تیکت باز",
                        value = DateUtils.formatNumber(openCount),
                        color = extras.warning,
                        bg = extras.warningContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TicketMiniStat(
                        label = "تعمیر شده",
                        value = DateUtils.formatNumber(resolvedCount),
                        color = extras.success,
                        bg = extras.successContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TicketMiniStat(
                        label = "هزینه کل",
                        value = if (totalRepairCost > 0) DateUtils.formatCurrency(totalRepairCost) else "۰ تومان",
                        color = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1.35f)
                    )
                }

                if (activeTab == 0) {
                    ModernSearchBarRow(
                        query = searchQuery,
                        onQueryChange = { viewModel.setMaintenanceSearchQuery(it) },
                        placeholder = "جستجو شماره تیکت، کد اموال یا شرح ایراد...",
                        searchTestTag = "maintenance_tickets_search",
                        overflowContent = {
                            Surface(
                                onClick = { showToolsSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("maintenance_tools_overflow_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "ابزارهای تعمیرات",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val filters = listOf(
                            "باز" to openCount,
                            "فوری" to allTickets.count { (it.priority == "فوری" || it.priority == "حیاتی") && it.status != "تکمیل شده" },
                            "انجام شده" to resolvedCount,
                            "همه" to allTickets.size
                        )
                        items(filters) { (label, count) ->
                            val selected = selectedFilter == label
                            Surface(
                                onClick = { selectedFilter = label },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                shadowElevation = if (!extras.isDark && !selected) 0.5.dp else 0.dp
                            ) {
                                Text(
                                    text = "$label (${DateUtils.formatNumber(count)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                } else {
                    ModernSearchBarRow(
                        query = logSearchQuery,
                        onQueryChange = { logSearchQuery = it },
                        placeholder = "جستجو کد اموال، شرح سرویس یا قطعات...",
                        searchTestTag = "maintenance_logs_search",
                        overflowContent = {
                            Surface(
                                onClick = { showToolsSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "ابزارهای تعمیرات",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            if (activeTab == 0) {
                if (displayedTickets.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        ModernEmptyState(
                            icon = Icons.Rounded.Verified,
                            title = if (allTickets.isEmpty()) "هیچ تیکت خرابی ثبت نشده است" else "تیکتی در این فیلتر وجود ندارد",
                            subtitle = "برای ثبت خرابی جدید از دکمه «ثبت خرابی» در پایین صفحه استفاده کنید.",
                            iconTint = extras.success
                        )
                    }
                } else if (isTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 350.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(displayedTickets, key = { it.id }) { ticket ->
                            MaintenanceTicketCard(
                                ticket = ticket,
                                onOpenDetails = { ticketForDetail = ticket },
                                onEdit = { viewModel.showEditTicketDialog.value = ticket },
                                onAdvanceStatus = { nextStatus -> viewModel.updateTicketStatus(ticket, nextStatus) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(displayedTickets, key = { it.id }) { ticket ->
                            MaintenanceTicketCard(
                                ticket = ticket,
                                onOpenDetails = { ticketForDetail = ticket },
                                onEdit = { viewModel.showEditTicketDialog.value = ticket },
                                onAdvanceStatus = { nextStatus -> viewModel.updateTicketStatus(ticket, nextStatus) }
                            )
                        }
                    }
                }
            } else {
                if (displayedLogs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        ModernEmptyState(
                            icon = Icons.Rounded.Handyman,
                            title = if (allMaintenanceLogs.isEmpty()) "هنوز لاگ سرویسی ثبت نشده است" else "لاگی مطابق جستجو یافت نشد",
                            subtitle = "برای ثبت سرویس دوره‌ای (PM)، غبارروبی، ارتقای سخت‌افزار یا اقدام فنی از دکمه «ثبت لاگ سرویس» استفاده کنید.",
                            iconTint = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (isTablet) 24.dp else 16.dp,
                            end = if (isTablet) 24.dp else 16.dp,
                            top = 12.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(displayedLogs, key = { it.id }) { log ->
                            MaintenanceLogCard(
                                log = log,
                                onDelete = { logToDelete = log }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showToolsSheet) {
        ModernBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            title = "خروجی و گزارش تعمیرات"
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                ModernSheetActionRow(
                    label = if (activeTab == 0 && isTicketFiltered) {
                        "خروجی اکسل فیلترشده (${DateUtils.formatNumber(displayedTickets.size)})"
                    } else {
                        "خروجی اکسل تعمیرات و سرویس"
                    },
                    subtitle = "دریافت فایل کامل تیکت‌ها و هزینه‌های تعمیرات (.xlsx)",
                    icon = Icons.Rounded.FileDownload,
                    tint = extras.success,
                    testTagName = "maintenance_export_excel_btn",
                    onClick = {
                        showToolsSheet = false
                        viewModel.exportMaintenanceLog(
                            subset = if (activeTab == 0 && isTicketFiltered) displayedTickets else null
                        )
                    }
                )
            }
        }
    }

    if (showAddMaintenanceLogDialog) {
        AddMaintenanceLogDialog(
            assets = allAssets,
            onDismiss = { showAddMaintenanceLogDialog = false },
            onSave = { asset, actionTitle, partsUsed, costAmount, notes ->
                viewModel.addMaintenanceLog(
                    asset = asset,
                    actionTitle = actionTitle,
                    partsUsed = partsUsed,
                    costAmount = costAmount,
                    notes = notes
                )
                showAddMaintenanceLogDialog = false
            }
        )
    }

    logToDelete?.let { targetLog ->
        ConfirmActionDialog(
            title = "حذف لاگ سرویس",
            message = "آیا از حذف لاگ «${targetLog.actionTitle}» اطمینان دارید؟",
            confirmText = "حذف لاگ",
            isDestructive = true,
            onConfirm = { viewModel.deleteMaintenanceLog(targetLog) },
            onDismiss = { logToDelete = null }
        )
    }

    ticketForDetail?.let { ticket ->
        MaintenanceTicketDetailDialog(
            ticket = ticket,
            onDismiss = { ticketForDetail = null },
            onEdit = {
                ticketForDetail = null
                viewModel.showEditTicketDialog.value = ticket
            },
            onAdvanceStatus = { nextStatus ->
                viewModel.updateTicketStatus(ticket, nextStatus)
                ticketForDetail = null
            }
        )
    }
}

@Composable
private fun MaintenanceLogCard(
    log: MaintenanceLogs,
    onDelete: () -> Unit
) {
    val extras = LocalThemeExtras.current
    ModernCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maintenance_log_card_${log.id}")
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
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = log.assetCode.ifBlank { "عمومی شعبه" },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (log.ticketNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = log.ticketNumber,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = DateUtils.formatShamsiDate(log.loggedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف لاگ",
                            tint = extras.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = log.actionTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (log.notes.isNotBlank()) {
                Text(
                    text = log.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val metaParts = listOfNotNull(
                log.technicianName.takeIf { it.isNotBlank() }?.let { "مسئول: $it" },
                log.partsUsed.takeIf { it.isNotBlank() }?.let { "قطعات: $it" },
                log.costAmount.takeIf { it > 0L }?.let { "هزینه: ${DateUtils.formatCurrency(it)}" }
            )
            if (metaParts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = metaParts.joinToString("  |  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMaintenanceLogDialog(
    assets: List<AssetEntity>,
    onDismiss: () -> Unit,
    onSave: (asset: AssetEntity?, actionTitle: String, partsUsed: String, costAmount: Long, notes: String) -> Unit
) {
    var selectedAssetId by remember { mutableStateOf<Long?>(null) }
    val selectedAsset = remember(selectedAssetId, assets) { assets.find { it.id == selectedAssetId } }
    var showAssetPickerSheet by remember { mutableStateOf(false) }
    var actionTitle by remember { mutableStateOf("") }
    var partsUsed by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val quickTitles = listOf(
        "سرویس دوره‌ای (PM) و غبارروبی",
        "نصب و بروزرسانی ویندوز و درایور",
        "تعویض قطعه سخت‌افزاری",
        "بررسی شبکه و پچ‌پنل",
        "سرویس چاپگر و اسکنر"
    )

    ModernFullScreenModal(
        onDismissRequest = onDismiss,
        title = "ثبت لاگ سرویس و نگهداری",
        subtitle = "سرویس دوره‌ای (PM)، غبارروبی یا اقدام فنی",
        modifier = Modifier.testTag("add_maintenance_log_dialog"),
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(
                        thickness = 0.65.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("انصراف", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                if (actionTitle.isNotBlank()) {
                                    onSave(
                                        selectedAsset,
                                        actionTitle.trim(),
                                        partsUsed.trim(),
                                        costText.toLongOrNull() ?: 0L,
                                        notes.trim()
                                    )
                                }
                            },
                            enabled = actionTitle.isNotBlank(),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 46.dp)
                                .testTag("save_maintenance_log_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ثبت لاگ سرویس", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CompactFormCard(
                    title = "تجهیز و عنوان سرویس",
                    icon = Icons.Rounded.Handyman
                ) {
                    CompactPickerField(
                        value = selectedAsset?.let { "${it.assetCode} | ${it.category} ${it.brand} ${it.model}".trim() }.orEmpty(),
                        subtitle = selectedAsset?.let { a ->
                            listOfNotNull(
                                a.currentEmployeeName.takeIf { it.isNotBlank() },
                                a.currentLocationName.takeIf { it.isNotBlank() }
                            ).joinToString(" | ").ifBlank { null }
                        },
                        placeholder = "عمومی شعبه (بدون تجهیز خاص)",
                        onClick = { showAssetPickerSheet = true },
                        label = "تجهیز مرتبط (اختیاری)",
                        leadingIcon = Icons.Rounded.Devices,
                        leadingTint = MaterialTheme.colorScheme.secondary,
                        isHighlighted = selectedAsset != null,
                        onClear = if (selectedAsset != null) { { selectedAssetId = null } } else null,
                        testTagName = "maintenance_log_asset_picker"
                    )

                    CompactAutocompleteField(
                        value = actionTitle,
                        onValueChange = { actionTitle = it },
                        suggestions = quickTitles,
                        label = "عنوان سرویس / اقدام انجام‌شده",
                        required = true,
                        placeholder = "سرویس دوره‌ای (PM) و غبارروبی...",
                        sheetTitle = "عناوین پرتکرار سرویس و نگهداری",
                        allowQuickAddLabel = "استفاده از عنوان",
                        inputTestTag = "maintenance_log_title_input"
                    )
                }
            }

            item {
                CompactFormCard(
                    title = "قطعات، هزینه و جزئیات فنی",
                    icon = Icons.Rounded.Description
                ) {
                    CompactTextField(
                        value = partsUsed,
                        onValueChange = { partsUsed = it },
                        label = "قطعات مصرف‌شده (اختیاری)",
                        placeholder = "خمیر سیلیکون، باتری CMOS، کابل پچ‌کورد..."
                    )

                    CompactTextField(
                        value = costText,
                        onValueChange = { costText = DateUtils.toEnglishDigits(it).filter { ch -> ch.isDigit() } },
                        label = "هزینه (تومان - اختیاری)",
                        placeholder = "0",
                        isLtr = true,
                        isMonospace = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    CompactTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "شرح جزئیات فنی و توضیحات",
                        placeholder = "اقدامات انجام‌شده و وضعیت نهایی دستگاه...",
                        singleLine = false,
                        minLines = 3
                    )
                }
            }
        }
    }

    if (showAssetPickerSheet) {
        SearchablePickerSheet(
            title = "انتخاب تجهیز مرتبط",
            subtitle = "${DateUtils.formatNumber(assets.size)} تجهیز ثبت‌شده در شعبه",
            options = assets.map { asset ->
                PickerOptionItem(
                    id = asset.id.toString(),
                    title = "${asset.assetCode} | ${asset.category} ${asset.brand} ${asset.model}".trim(),
                    subtitle = listOfNotNull(
                        asset.currentEmployeeName.takeIf { it.isNotBlank() },
                        asset.currentLocationName.takeIf { it.isNotBlank() }
                    ).joinToString(" | ").ifBlank { null },
                    badge = asset.category
                )
            },
            selectedId = selectedAssetId?.toString(),
            onSelect = { opt -> selectedAssetId = opt.id.toLongOrNull() },
            onDismiss = { showAssetPickerSheet = false },
            searchPlaceholder = "جستجو کد اموال، برند، مدل یا همکار...",
            clearOptionLabel = "عمومی شعبه (بدون تجهیز خاص)",
            onClearSelect = { selectedAssetId = null }
        )
    }
}

@Composable
private fun TicketMiniStat(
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MaintenanceTicketCard(
    ticket: MaintenanceTicketEntity,
    onOpenDetails: () -> Unit,
    onEdit: () -> Unit,
    onAdvanceStatus: (String) -> Unit
) {
    val extras = LocalThemeExtras.current
    val (statusColor, statusBg) = when (ticket.status) {
        "تکمیل شده" -> extras.success to extras.successContainer
        "در حال تعمیر" -> extras.info to extras.infoContainer
        else -> extras.warning to extras.warningContainer
    }

    val priorityColor = when (ticket.priority) {
        "حیاتی" -> extras.error
        "فوری" -> extras.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ModernCard(
        onClick = onOpenDetails,
        cornerRadius = 15.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ticket_card_${ticket.ticketNumber}")
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusDot(color = statusColor, size = 8.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = ticket.assetTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text("|", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = ticket.ticketNumber,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = ticket.issueDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val menuActions = buildList {
                    add(
                        PersianActionItem(
                            label = "مشاهده جزئیات تیکت",
                            icon = Icons.Rounded.Info,
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenDetails
                        )
                    )
                    add(
                        PersianActionItem(
                            label = "ویرایش تیکت",
                            icon = Icons.Rounded.Edit,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onEdit
                        )
                    )
                    if (ticket.status == "در انتظار تعمیر") {
                        add(
                            PersianActionItem(
                                label = "شروع تعمیر",
                                icon = Icons.Rounded.PlayArrow,
                                tint = extras.info,
                                onClick = { onAdvanceStatus("در حال تعمیر") }
                            )
                        )
                    }
                    if (ticket.status != "تکمیل شده") {
                        add(
                            PersianActionItem(
                                label = "تکمیل و تحویل",
                                icon = Icons.Rounded.CheckCircle,
                                tint = extras.success,
                                onClick = { onAdvanceStatus("تکمیل شده") }
                            )
                        )
                    }
                }
                PersianActionMenuButton(
                    actions = menuActions,
                    compactIconOnly = true,
                    testTagName = "ticket_actions_menu_${ticket.ticketNumber}"
                )
            }

            // Compact inline metadata strip with ` | ` separators
            val metaLine = buildList {
                add(ticket.status)
                if (ticket.priority == "فوری" || ticket.priority == "حیاتی") add(ticket.priority)
                if (ticket.repairLocation == "برون‌سپاری") add("برون‌سپاری")
                if (ticket.locationName.isNotBlank()) add(ticket.locationName)
                if (ticket.assetCode.isNotBlank()) add(BranchPresets.isolateLtr(ticket.assetCode))
                if (ticket.costAmount > 0L) add(DateUtils.formatCurrency(ticket.costAmount))
            }.joinToString(" | ")

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ticket.priority == "حیاتی" || ticket.priority == "فوری") priorityColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = DateUtils.formatShamsiDate(ticket.sentDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MaintenanceTicketDetailDialog(
    ticket: MaintenanceTicketEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAdvanceStatus: (String) -> Unit
) {
    val extras = LocalThemeExtras.current
    ModernFullScreenModal(
        onDismissRequest = onDismiss,
        title = "تیکت ${ticket.ticketNumber}",
        subtitle = "${ticket.status} | اولویت ${ticket.priority}",
        modifier = Modifier.testTag("ticket_detail_dialog"),
        bottomBar = {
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
                        if (ticket.status != "تکمیل شده") {
                            Button(
                                onClick = { onAdvanceStatus("تکمیل شده") },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = extras.success,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تکمیل تعمیر", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Button(
                            onClick = onEdit,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ویرایش تیکت", fontWeight = FontWeight.Bold, maxLines = 1)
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
                        TicketDetailRow("شماره تیکت", ticket.ticketNumber)
                        TicketDetailRow("تجهیز مرتبط", "${ticket.assetTitle} (${ticket.assetCode})")
                        TicketDetailRow("گزارش‌دهنده / همکار", ticket.employeeName.ifBlank { "---" })
                        TicketDetailRow("واحد استقرار", ticket.locationName.ifBlank { "---" })
                        TicketDetailRow("نوع تعمیر", ticket.repairType.ifBlank { "---" })
                        TicketDetailRow("محل تعمیر", ticket.repairLocation.ifBlank { "---" })
                        if (ticket.vendorOrServiceCenter.isNotBlank()) {
                            TicketDetailRow("تعمیرکار / مرکز سرویس", ticket.vendorOrServiceCenter)
                        }
                        TicketDetailRow("تاریخ ثبت / ارسال", DateUtils.formatShamsiDate(ticket.sentDate))
                        ticket.returnDate?.let {
                            TicketDetailRow("تاریخ تکمیل / بازگشت", DateUtils.formatShamsiDate(it))
                        }
                        TicketDetailRow(
                            "هزینه تعمیر",
                            if (ticket.costAmount > 0L) DateUtils.formatCurrency(ticket.costAmount) else "بدون هزینه"
                        )
                    }
                }
            }

            item {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "شرح خرابی و ایراد گزارش‌شده",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = ticket.issueDescription.ifBlank { "---" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (ticket.solutionNotes.isNotBlank()) {
                item {
                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = extras.successContainer.copy(alpha = 0.65f),
                        borderColor = extras.success.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "اقدامات فنی و نتیجه تعمیر",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = extras.success
                            )
                            Text(
                                text = ticket.solutionNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketDetailRow(label: String, value: String) {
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
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
