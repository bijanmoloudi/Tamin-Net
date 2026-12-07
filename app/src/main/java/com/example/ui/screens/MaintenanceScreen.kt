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
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun MaintenanceScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val allTickets by viewModel.allTickets.collectAsState()
    val allMaintenanceLogs by viewModel.allMaintenanceLogs.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val openCount by viewModel.openTicketCount.collectAsState()
    val resolvedCount by viewModel.resolvedTicketCount.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0 = Tickets, 1 = Maintenance Logs
    var selectedFilter by remember { mutableStateOf("باز") }
    var searchQuery by remember { mutableStateOf("") }
    var logSearchQuery by remember { mutableStateOf("") }
    var showAddMaintenanceLogDialog by remember { mutableStateOf(false) }
    var logToDelete by remember { mutableStateOf<MaintenanceLogs?>(null) }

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (activeTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.showNewTicketPickerDialog.value = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = "ثبت تیکت خرابی") },
                    text = { Text("ثبت خرابی") },
                    containerColor = BrandNavyPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_ticket")
                )
            } else {
                ExtendedFloatingActionButton(
                    onClick = { showAddMaintenanceLogDialog = true },
                    icon = { Icon(Icons.Rounded.Handyman, contentDescription = "ثبت لاگ سرویس دوره‌ای") },
                    text = { Text("ثبت لاگ سرویس دوره‌ای") },
                    containerColor = BrandTealSecondary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_maintenance_log")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("maintenance_screen")
        ) {
            // Top Summary, Sub-Tabs & Filters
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
                    // Header bar with Excel export button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "تعمیرات، خرابی و سرویس دوره‌ای",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FilledTonalButton(
                            onClick = { viewModel.exportMaintenanceLog() },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("maintenance_export_excel_btn")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("خروجی اکسل", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // 2 Sub-Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            label = {
                                Text(
                                    "تیکت‌های تعمیراتی (${DateUtils.formatNumber(allTickets.size)})",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.BuildCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandNavyPrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("maintenance_tab_tickets")
                        )
                        FilterChip(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            label = {
                                Text(
                                    "لاگ‌های سرویس و نگهداری (${DateUtils.formatNumber(allMaintenanceLogs.size)})",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Handyman, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandTealSecondary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("maintenance_tab_logs")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TicketMiniStat(
                            label = "تیکت باز",
                            value = DateUtils.formatNumber(openCount),
                            color = StatusWarning,
                            bg = StatusWarning.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        )
                        TicketMiniStat(
                            label = "تعمیر شده",
                            value = DateUtils.formatNumber(resolvedCount),
                            color = StatusSuccess,
                            bg = StatusSuccess.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        )
                        TicketMiniStat(
                            label = "هزینه کل",
                            value = if (totalRepairCost > 0) DateUtils.formatCurrency(totalRepairCost) else "۰ تومان",
                            color = MaterialTheme.colorScheme.primary,
                            bg = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1.3f)
                        )
                    }

                    if (activeTab == 0) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("جستجو شماره تیکت، کد اموال، شرح ایراد...", style = MaterialTheme.typography.bodySmall) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val filters = listOf(
                                "باز" to openCount,
                                "فوری" to allTickets.count { (it.priority == "فوری" || it.priority == "حیاتی") && it.status != "تکمیل شده" },
                                "انجام شده" to resolvedCount,
                                "همه" to allTickets.size
                            )
                            items(filters) { (label, count) ->
                                FilterChip(
                                    selected = selectedFilter == label,
                                    onClick = { selectedFilter = label },
                                    label = { Text("$label (${DateUtils.formatNumber(count)})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandNavyPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = logSearchQuery,
                            onValueChange = { logSearchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("maintenance_logs_search"),
                            placeholder = { Text("جستجو در کد اموال، شرح سرویس، قطعات مصرفی یا تکنسین...", style = MaterialTheme.typography.bodySmall) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (logSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { logSearchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            if (activeTab == 0) {
                if (displayedTickets.isEmpty()) {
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
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = StatusSuccess,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = if (allTickets.isEmpty()) "هیچ تیکت خرابی در این شعبه ثبت نشده است" else "موردی در این بخش وجود ندارد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "برای ثبت خرابی جدید از دکمه «ثبت خرابی» استفاده کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (isTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 350.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(displayedTickets, key = { it.id }) { ticket ->
                            MaintenanceTicketCard(
                                ticket = ticket,
                                onEdit = { viewModel.showEditTicketDialog.value = ticket },
                                onAdvanceStatus = { nextStatus -> viewModel.updateTicketStatus(ticket, nextStatus) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayedTickets, key = { it.id }) { ticket ->
                            MaintenanceTicketCard(
                                ticket = ticket,
                                onEdit = { viewModel.showEditTicketDialog.value = ticket },
                                onAdvanceStatus = { nextStatus -> viewModel.updateTicketStatus(ticket, nextStatus) }
                            )
                        }
                    }
                }
            } else {
                // Tab 1: Maintenance & PM Service Logs
                if (displayedLogs.isEmpty()) {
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
                                imageVector = Icons.Rounded.Handyman,
                                contentDescription = null,
                                tint = BrandTealSecondary,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = if (allMaintenanceLogs.isEmpty()) "هنوز لاگ سرویس و نگهداری ثبت نشده است" else "لاگی مطابق جستجو یافت نشد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "برای ثبت سرویس دوره‌ای (PM)، غبارروبی، ارتقای سخت‌افزار یا اقدام فنی از دکمه «ثبت لاگ سرویس دوره‌ای» استفاده کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = if (isTablet) 24.dp else 16.dp, end = if (isTablet) 24.dp else 16.dp, top = 14.dp, bottom = 88.dp),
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
}

@Composable
private fun MaintenanceLogCard(
    log: MaintenanceLogs,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maintenance_log_card_${log.id}"),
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
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrandTealSecondary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = log.assetCode.ifBlank { "عمومی شعبه" },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (log.ticketNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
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
                            tint = StatusError,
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
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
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
    var assetMenuExpanded by remember { mutableStateOf(false) }
    var assetQuery by remember { mutableStateOf("") }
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

    val filteredAssets = remember(assets, assetQuery) {
        val q = DateUtils.toEnglishDigits(assetQuery).trim()
        if (q.isEmpty()) assets
        else assets.filter {
            it.assetCode.contains(q, ignoreCase = true) ||
                it.brand.contains(q, ignoreCase = true) ||
                it.model.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true) ||
                it.currentEmployeeName.contains(q, ignoreCase = true)
        }
    }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 540.dp)
                .fillMaxHeight(0.86f)
                .testTag("add_maintenance_log_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BrandTealSecondary)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ثبت لاگ سرویس و نگهداری دوره‌ای",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.White)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ExposedDropdownMenuBox(
                            expanded = assetMenuExpanded,
                            onExpandedChange = { assetMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedAsset?.let { "${it.assetCode} | ${it.category} ${it.brand} ${it.model}".trim() }
                                    ?: "عمومی شعبه (بدون تجهیز خاص)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("تجهیز مرتبط (اختیاری)") },
                                leadingIcon = { Icon(Icons.Rounded.Devices, contentDescription = null, tint = BrandTealSecondary) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = assetMenuExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = assetMenuExpanded,
                                onDismissRequest = { assetMenuExpanded = false }
                            ) {
                                if (assets.size > 6) {
                                    OutlinedTextField(
                                        value = assetQuery,
                                        onValueChange = { assetQuery = it },
                                        placeholder = { Text("جستجو کد اموال یا برند...") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("عمومی شعبه (بدون تجهیز خاص)") },
                                    onClick = {
                                        selectedAssetId = null
                                        assetMenuExpanded = false
                                    }
                                )
                                filteredAssets.forEach { asset ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${asset.assetCode} | ${asset.category} ${asset.brand} ${asset.model}".trim(),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = {
                                            selectedAssetId = asset.id
                                            assetMenuExpanded = false
                                            assetQuery = ""
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("انتخاب سریع عنوان سرویس:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickTitles) { preset ->
                                FilterChip(
                                    selected = actionTitle == preset,
                                    onClick = { actionTitle = preset },
                                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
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
                            value = actionTitle,
                            onValueChange = { actionTitle = it },
                            label = { RequiredFieldLabel("عنوان سرویس / اقدام انجام‌شده") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("maintenance_log_title_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = partsUsed,
                            onValueChange = { partsUsed = it },
                            label = { Text("قطعات مصرف‌شده (اختیاری)") },
                            placeholder = { Text("مثلاً: خمیر سیلیکون، باتری CMOS، کابل پچ‌کورد...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = costText,
                            onValueChange = { costText = DateUtils.toEnglishDigits(it).filter { ch -> ch.isDigit() } },
                            label = { Text("هزینه (تومان - اختیاری)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("شرح جزئیات فنی و توضیحات") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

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
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("save_maintenance_log_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary)
                    ) {
                        Text("ثبت لاگ سرویس", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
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
        shape = RoundedCornerShape(12.dp),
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
    onEdit: () -> Unit,
    onAdvanceStatus: (String) -> Unit
) {
    val (statusColor, statusBg) = when (ticket.status) {
        "تکمیل شده" -> StatusSuccess to StatusSuccess.copy(alpha = 0.14f)
        "در حال تعمیر" -> StatusInfo to StatusInfo.copy(alpha = 0.14f)
        else -> StatusWarning to StatusWarning.copy(alpha = 0.14f)
    }

    val priorityColor = when (ticket.priority) {
        "حیاتی" -> StatusError
        "فوری" -> StatusWarning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
            .testTag("ticket_card_${ticket.ticketNumber}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ticket.ticketNumber,
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = priorityColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = ticket.priority,
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (ticket.repairLocation == "برون‌سپاری") {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AccentPurple.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "برون‌سپاری",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentPurple,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg
                ) {
                    Text(
                        text = ticket.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${ticket.assetTitle} | ${ticket.assetCode}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ticket.issueDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${ticket.locationName} | ${ticket.repairType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = DateUtils.formatShamsiDate(ticket.sentDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (ticket.costAmount > 0 || ticket.vendorOrServiceCenter.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (ticket.vendorOrServiceCenter.isNotBlank()) {
                        Text(
                            text = "مرکز سرویس: ${ticket.vendorOrServiceCenter}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ticket.costAmount > 0) {
                        Text(
                            text = DateUtils.formatCurrency(ticket.costAmount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealSecondary
                        )
                    }
                }
            }

            // 1-Tap Quick Status Progression Buttons
            if (ticket.status != "تکمیل شده") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (ticket.status == "در انتظار تعمیر") {
                        OutlinedButton(
                            onClick = { onAdvanceStatus("در حال تعمیر") },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("شروع تعمیر", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = { onAdvanceStatus("تکمیل شده") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تکمیل و تحویل", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
