package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.AssetSortOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssetCatalogScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val allAssets by viewModel.allAssets.collectAsState()
    val allEmployees by viewModel.allEmployees.collectAsState()
    val filteredAssets by viewModel.filteredAssets.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsState()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsState()
    val selectedLocation by viewModel.selectedLocationFilter.collectAsState()
    val selectedTag by viewModel.selectedTagFilter.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    val extras = LocalThemeExtras.current
    val employeesById = remember(allEmployees) { allEmployees.associateBy { it.id } }

    var showFilterSheet by remember { mutableStateOf(false) }
    var showOverflowSheet by remember { mutableStateOf(false) }
    var assetToDelete by remember { mutableStateOf<AssetEntity?>(null) }

    val statusFilters = remember(allAssets) {
        listOf(
            "همه" to allAssets.size,
            "تحویل‌شده" to allAssets.count { it.status.startsWith("فعال") },
            "در انبار" to allAssets.count { it.status.contains("انبار") },
            "در تعمیر" to allAssets.count { it.status.contains("تعمیر") },
            "اسقاط" to allAssets.count { it.status.contains("اسقاط") }
        )
    }

    val labeledCount = remember(allAssets) { allAssets.count { it.hasAssetTag } }
    val unlabeledCount = remember(allAssets) { allAssets.count { !it.hasAssetTag } }
    val categories = remember { listOf("همه") + BranchPresets.assetCategories }

    val secondaryFilterCount = listOf(
        selectedCategory != "همه",
        selectedLocation != "همه",
        selectedTag != "همه",
        sortOption != AssetSortOption.NEWEST
    ).count { it }

    val hasActiveAssetFilter = selectedLocation != "همه" ||
        selectedCategory != "همه" ||
        selectedStatus != "همه" ||
        selectedTag != "همه" ||
        searchQuery.isNotBlank()

    fun duplicateAsset(asset: AssetEntity) {
        viewModel.showAddEditAssetDialog.value = asset.copy(
            id = 0L,
            assetCode = if (asset.hasAssetTag) viewModel.createEmptyAssetDraft(category = asset.category).assetCode else "",
            hasAssetTag = asset.hasAssetTag,
            serialNumber = "",
            networkNode = "",
            hostName = "",
            ipMode = BranchPresets.defaultIpModeForAsset(asset.category, asset.computerType),
            ipAddress = if (BranchPresets.defaultIpModeForAsset(asset.category, asset.computerType) == BranchPresets.IP_MODE_DHCP) BranchPresets.DHCP_IP_VALUE else "",
            secondaryIpAddress = "",
            macAddress = "",
            voipExtension = "",
            isNetworkEnabled = BranchPresets.isNetworkDefaultCategory(asset.category, asset.computerType),
            status = "موجود در انبار",
            currentEmployeeId = null,
            currentEmployeeName = ""
        )
    }

    fun assignAndRegister(asset: AssetEntity) {
        if (asset.currentEmployeeId == null && asset.currentEmployeeName.isBlank()) {
            viewModel.showToast("برای این تجهیز همکار تحویل‌گیرنده‌ای ثبت نشده است.")
        } else {
            val resolvedLoc = asset.currentLocationName.ifBlank {
                employeesById[asset.currentEmployeeId]?.defaultLocation.orEmpty()
            }
            viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft().copy(
                currentEmployeeId = asset.currentEmployeeId,
                currentEmployeeName = asset.currentEmployeeName,
                currentLocationName = resolvedLoc,
                status = "فعال - تحویل"
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .size(54.dp)
                    .testTag("fab_add_asset")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "ثبت تجهیز جدید",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("asset_catalog_screen")
        ) {
            // Slim canvas-integrated Search + Capsule Status Strip (~92dp total)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTablet) 24.dp else 14.dp)
                    .padding(top = 6.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModernSearchBarRow(
                    query = searchQuery,
                    onQueryChange = { viewModel.setSearchQuery(it) },
                    placeholder = "جستجو کد اموال، سریال، IP، همکار...",
                    searchTestTag = "asset_search_input",
                    onScanClick = { viewModel.showBarcodeScanModal.value = true },
                    activeFilterCount = secondaryFilterCount,
                    onFilterClick = { showFilterSheet = true },
                    filterTestTag = "asset_location_filter_btn",
                    overflowContent = {
                        Surface(
                            onClick = { showOverflowSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("asset_export_excel_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "گزینه‌ها و خروجی اکسل",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )

                // Sleek capsule status pills
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(statusFilters) { (label, count) ->
                        val selected = selectedStatus == label
                        val dotColor = when (label) {
                            "تحویل‌شده" -> extras.success
                            "در انبار" -> extras.info
                            "در تعمیر" -> extras.warning
                            "اسقاط" -> extras.error
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            onClick = { viewModel.setStatusFilter(label) },
                            shape = RoundedCornerShape(11.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shadowElevation = if (!extras.isDark && !selected) 0.5.dp else 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (label != "همه") {
                                    StatusDot(
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else dotColor,
                                        size = 6.dp
                                    )
                                }
                                Text(
                                    text = "$label (${DateUtils.formatNumber(count)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Compact active filter indicator ONLY when secondary filters are applied
                if (secondaryFilterCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val parts = buildList {
                            add("${DateUtils.formatNumber(filteredAssets.size)} تجهیز")
                            if (selectedCategory != "همه") add(selectedCategory)
                            if (selectedTag != "همه") add(selectedTag)
                            if (selectedLocation != "همه") add(selectedLocation)
                            if (sortOption != AssetSortOption.NEWEST) add(sortOption.label)
                        }
                        Text(
                            text = parts.joinToString(" | "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                viewModel.setCategoryFilter("همه")
                                viewModel.setLocationFilter("همه")
                                viewModel.setTagFilter("همه")
                                viewModel.setSortOption(AssetSortOption.NEWEST)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Text("حذف فیلترها", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Asset List / Tablet Grid / Empty State
            if (filteredAssets.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ModernEmptyState(
                        icon = if (allAssets.isEmpty()) Icons.Rounded.Devices else Icons.Rounded.FilterAltOff,
                        title = if (allAssets.isEmpty()) "هنوز تجهیزی ثبت نشده است" else "تجهیزی با این فیلتر یافت نشد",
                        subtitle = if (allAssets.isEmpty()) {
                            "کامپیوتر، مانیتور، چاپگر، اسکنر، تلفن VoIP و سایر اموال شعبه را ثبت کنید."
                        } else {
                            "عبارت جستجو یا فیلترهای انتخابی را تغییر دهید."
                        },
                        actionLabel = if (hasActiveAssetFilter) "پاک کردن فیلترها" else "ثبت اولین تجهیز",
                        onAction = {
                            if (hasActiveAssetFilter) {
                                viewModel.setSearchQuery("")
                                viewModel.setCategoryFilter("همه")
                                viewModel.setStatusFilter("همه")
                                viewModel.setLocationFilter("همه")
                                viewModel.setTagFilter("همه")
                            } else {
                                viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft()
                            }
                        }
                    )
                }
            } else if (isTablet) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 360.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 24.dp,
                        end = 24.dp,
                        top = 4.dp,
                        bottom = 88.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredAssets, key = { it.id }) { asset ->
                        CompactAssetRowCard(
                            asset = asset,
                            employeesById = employeesById,
                            onOpenDetails = { viewModel.showAssetDetailDialog.value = asset },
                            onEdit = { viewModel.showAddEditAssetDialog.value = asset },
                            onTransfer = { viewModel.showTransferDialog.value = asset },
                            onRepair = { viewModel.showAddTicketDialog.value = asset },
                            onDuplicate = { duplicateAsset(asset) },
                            onAssignAndRegister = { assignAndRegister(asset) },
                            onDelete = { assetToDelete = asset }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 2.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filteredAssets, key = { it.id }) { asset ->
                        CompactAssetRowCard(
                            asset = asset,
                            employeesById = employeesById,
                            onOpenDetails = { viewModel.showAssetDetailDialog.value = asset },
                            onEdit = { viewModel.showAddEditAssetDialog.value = asset },
                            onTransfer = { viewModel.showTransferDialog.value = asset },
                            onRepair = { viewModel.showAddTicketDialog.value = asset },
                            onDuplicate = { duplicateAsset(asset) },
                            onAssignAndRegister = { assignAndRegister(asset) },
                            onDelete = { assetToDelete = asset }
                        )
                    }
                }
            }
        }
    }

    // Native Filter & Sort BottomSheet
    if (showFilterSheet) {
        ModernBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            title = "فیلتر و مرتب‌سازی تجهیزات",
            subtitle = "نمایش ${DateUtils.formatNumber(filteredAssets.size)} از ${DateUtils.formatNumber(allAssets.size)} تجهیز",
            headerAction = if (secondaryFilterCount > 0) {
                {
                    TextButton(
                        onClick = {
                            viewModel.setCategoryFilter("همه")
                            viewModel.setLocationFilter("همه")
                            viewModel.setTagFilter("همه")
                            viewModel.setSortOption(AssetSortOption.NEWEST)
                        }
                    ) {
                        Text("بازنشانی", fontWeight = FontWeight.Bold)
                    }
                }
            } else null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Asset Tag 3-Way Segmented Control
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "وضعیت برچسب اموال",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val tagKeys = listOf("همه", "دارای برچسب", "فاقد برچسب")
                    val tagLabels = listOf(
                        "همه",
                        "با برچسب (${DateUtils.formatNumber(labeledCount)})",
                        "بی‌برچسب (${DateUtils.formatNumber(unlabeledCount)})"
                    )
                    ModernSegmentedControl(
                        options = tagLabels,
                        selectedIndex = tagKeys.indexOf(selectedTag).coerceAtLeast(0),
                        onSelect = { idx -> viewModel.setTagFilter(tagKeys[idx]) },
                        testTagPrefix = "filter_tag"
                    )
                }

                // 2. Category Wrap Chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "دسته‌بندی تجهیزات",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setCategoryFilter(cat) },
                                label = { Text(cat, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }
                }

                // 3. Location Chips
                if (allLocations.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "واحد / اتاق استقرار",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedLocation == "همه",
                                    onClick = { viewModel.setLocationFilter("همه") },
                                    label = { Text("همه واحدها") },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                            items(allLocations, key = { it.id }) { loc ->
                                FilterChip(
                                    selected = selectedLocation == loc.name,
                                    onClick = { viewModel.setLocationFilter(loc.name) },
                                    label = { Text(loc.name) },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Sort Options
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "مرتب‌سازی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssetSortOption.entries.forEach { option ->
                            FilterChip(
                                selected = sortOption == option,
                                onClick = { viewModel.setSortOption(option) },
                                label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = { showFilterSheet = false },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "نمایش ${DateUtils.formatNumber(filteredAssets.size)} تجهیز",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Overflow Tools BottomSheet (Excel export, Barcode scan)
    if (showOverflowSheet) {
        ModernBottomSheet(
            onDismissRequest = { showOverflowSheet = false },
            title = "ابزارهای لیست تجهیزات"
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            ModernSheetActionRow(
                label = if (hasActiveAssetFilter) {
                    "خروجی اکسل فیلترشده (${DateUtils.formatNumber(filteredAssets.size)} تجهیز)"
                } else {
                    "خروجی اکسل کل تجهیزات (${DateUtils.formatNumber(allAssets.size)})"
                },
                subtitle = "ذخیره فایل گزارش استاندارد .xlsx",
                icon = Icons.Rounded.FileDownload,
                tint = extras.success,
                onClick = {
                    showOverflowSheet = false
                    if (filteredAssets.isEmpty()) {
                        viewModel.showToast("تجهیزی برای خروجی وجود ندارد.")
                    } else if (hasActiveAssetFilter) {
                        viewModel.exportAssetsSubsetToExcel(
                            subset = filteredAssets,
                            title = "تجهیزات فیلترشده (${DateUtils.formatNumber(filteredAssets.size)})"
                        )
                    } else {
                        viewModel.exportAllAssetsToExcel()
                    }
                }
            )
            ModernSheetActionRow(
                label = "اسکن بارکد و برچسب اموال",
                subtitle = "یافتن سریع تجهیز با دوربین",
                icon = Icons.Rounded.QrCodeScanner,
                tint = MaterialTheme.colorScheme.secondary,
                onClick = {
                    showOverflowSheet = false
                    viewModel.showBarcodeScanModal.value = true
                }
            )
            ModernSheetActionRow(
                label = "فیلتر و مرتب‌سازی پیشرفته",
                subtitle = "دسته‌بندی | واحد استقرار | وضعیت برچسب",
                icon = Icons.Rounded.Tune,
                tint = MaterialTheme.colorScheme.primary,
                onClick = {
                    showOverflowSheet = false
                    showFilterSheet = true
                }
            )
        }
    }

    assetToDelete?.let { asset ->
        ConfirmActionDialog(
            title = "حذف تجهیز از اموال شعبه",
            message = "آیا از حذف دارایی «${asset.assetCode}» (${asset.category}) اطمینان دارید؟ در صورت ثبت اشتباه، با تأیید این گزینه تجهیز به طور کامل از فهرست اموال حذف می‌شود.",
            confirmText = "بله، حذف دارایی",
            isDestructive = true,
            onConfirm = { viewModel.deleteAsset(asset) },
            onDismiss = { assetToDelete = null }
        )
    }
}

/**
 * High-density 2-line borderless asset row (UniFi / Linear Mobile style) allowing 5-6 items
 * per phone viewport with instant scannability and clean `|` metadata separators.
 */
@Composable
private fun CompactAssetRowCard(
    asset: AssetEntity,
    employeesById: Map<Long, EmployeeEntity> = emptyMap(),
    onOpenDetails: () -> Unit,
    onEdit: () -> Unit,
    onTransfer: () -> Unit,
    onRepair: () -> Unit,
    onDuplicate: () -> Unit,
    onAssignAndRegister: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = LocalThemeExtras.current
    val statusColor = when {
        asset.status.startsWith("فعال") -> extras.success
        asset.status.contains("انبار") -> extras.info
        asset.status.contains("تعمیر") -> extras.warning
        else -> extras.error
    }

    val normCat = BranchPresets.normalizeCategoryKey(asset.category)
    val categoryIcon: ImageVector = when (normCat) {
        "کامپیوتر" -> when (asset.computerType) {
            "لپ‌تاپ" -> Icons.Rounded.LaptopMac
            "سرور" -> Icons.Rounded.Dns
            else -> Icons.Rounded.Computer
        }
        "مانیتور" -> Icons.Rounded.Monitor
        "چاپگر" -> Icons.Rounded.Print
        "اسکنر" -> Icons.Rounded.DocumentScanner
        "فکس" -> Icons.Rounded.Print
        "تلفن" -> Icons.Rounded.Call
        "موبایل و تبلت" -> Icons.Rounded.Devices
        "ذخیره‌ساز" -> Icons.Rounded.Memory
        "نظارتی" -> if (asset.computerType == "تلویزیون") Icons.Rounded.Monitor else Icons.Rounded.CameraAlt
        "شبکه" -> Icons.Rounded.Router
        "یو‌پی‌اس" -> Icons.Rounded.BatteryChargingFull
        else -> Icons.Rounded.DevicesOther
    }

    val displayTitle = remember(asset) { BranchPresets.buildAssetDisplayTitle(asset) }

    // Concise, information-dense second line separated strictly by ` | `
    val metaLine = remember(asset, employeesById) {
        buildList {
            add(asset.currentEmployeeName.ifBlank { "انبار IT" })
            if (asset.currentLocationName.isNotBlank()) {
                add(asset.currentLocationName)
            }
            val formattedIp = BranchPresets.formatIpDisplay(asset.ipAddress, asset.ipMode)
            if (formattedIp.isNotBlank()) {
                add(BranchPresets.isolateLtr(formattedIp))
            } else if (BranchPresets.isVoipPhone(asset.category, asset.computerType) && asset.isNetworkEnabled) {
                add("DHCP")
            }
            if (asset.networkNode.isNotBlank()) {
                add("نود ${BranchPresets.isolateLtr(asset.networkNode)}")
            }
            val effectiveVoipExt = if (BranchPresets.isVoipPhone(asset.category, asset.computerType)) {
                BranchPresets.resolveEffectiveVoipExtension(asset, employeesById)
            } else ""
            if (effectiveVoipExt.isNotBlank()) {
                add("داخلی ${DateUtils.toPersianDigits(effectiveVoipExt)}")
            }
            if ((normCat == "کامپیوتر" || normCat == "موبایل و تبلت") && asset.ramSize.isNotBlank()) {
                add("RAM ${BranchPresets.isolateLtr(asset.ramSize)}")
            }
            if ((normCat == "مانیتور" || (normCat == "نظارتی" && asset.computerType == "تلویزیون")) && asset.screenSize.isNotBlank()) {
                add(BranchPresets.isolateLtr(asset.screenSize))
            }
        }.joinToString(" | ")
    }

    ModernCard(
        onClick = onOpenDetails,
        cornerRadius = 15.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("asset_card_${asset.assetCode}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 11.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact tinted category squircle
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = if (extras.isDark) 0.16f else 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = asset.category,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            // 2-line high-density body
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Line 1: StatusDot + Bold Title + | + Monospace Asset Code
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusDot(color = statusColor, size = 7.dp)
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "|",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    if (!asset.hasAssetTag) {
                        Text(
                            text = "بی‌برچسب",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = extras.warning,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = asset.assetCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }

                // Line 2: Scannable pipe-separated metadata strip
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Compact trailing ⋮ Bottom Sheet action button
            PersianActionMenuButton(
                sheetTitle = "عملیات ${asset.assetCode}",
                compactIconOnly = true,
                testTagName = "asset_actions_${asset.assetCode}",
                actions = listOf(
                    PersianActionItem(
                        label = "مشاهده جزئیات و سوابق",
                        icon = Icons.Rounded.Info,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenDetails
                    ),
                    PersianActionItem(
                        label = "ویرایش مشخصات",
                        icon = Icons.Rounded.Edit,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onEdit
                    ),
                    PersianActionItem(
                        label = "انتقال / تغییر تحویل‌گیرنده",
                        icon = Icons.Rounded.SwapHoriz,
                        tint = extras.info,
                        onClick = onTransfer
                    ),
                    PersianActionItem(
                        label = "ثبت تعمیر / خرابی",
                        icon = Icons.Rounded.Build,
                        tint = extras.warning,
                        onClick = onRepair
                    ),
                    PersianActionItem(
                        label = "کپی و ثبت تجهیز مشابه",
                        icon = Icons.Rounded.ContentCopy,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onDuplicate
                    ),
                    PersianActionItem(
                        label = "تخصیص و ثبت تجهیز جدید به همین همکار",
                        icon = Icons.Rounded.PersonAdd,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onAssignAndRegister
                    ),
                    PersianActionItem(
                        label = "حذف دارایی",
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        onClick = onDelete
                    )
                )
            )
        }
    }
}
