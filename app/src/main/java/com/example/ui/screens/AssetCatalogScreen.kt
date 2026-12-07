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
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.AssetSortOption

@Composable
fun AssetCatalogScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val allAssets by viewModel.allAssets.collectAsState()
    val filteredAssets by viewModel.filteredAssets.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsState()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsState()
    val selectedLocation by viewModel.selectedLocationFilter.collectAsState()
    val selectedTag by viewModel.selectedTagFilter.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    var showSortMenu by remember { mutableStateOf(false) }
    var showLocationMenu by remember { mutableStateOf(false) }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft() },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "ثبت تجهیز جدید") },
                text = { Text("ثبت تجهیز") },
                containerColor = BrandNavyPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_asset")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("asset_catalog_screen")
        ) {
            // Search & Quick Controls Bar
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("asset_search_input"),
                            placeholder = {
                                Text(
                                    "جستجو کد اموال، سریال، IP، همکار یا واحد...",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جستجو")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        // Location Filter Dropdown Button
                        Box {
                            FilledTonalIconButton(
                                onClick = { showLocationMenu = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("asset_location_filter_btn"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (selectedLocation != "همه") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MeetingRoom,
                                    contentDescription = "فیلتر واحد استقرار",
                                    tint = if (selectedLocation != "همه") MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary
                                )
                            }
                            DropdownMenu(
                                expanded = showLocationMenu,
                                onDismissRequest = { showLocationMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("همه واحدها") },
                                    onClick = {
                                        viewModel.setLocationFilter("همه")
                                        showLocationMenu = false
                                    }
                                )
                                allLocations.forEach { loc ->
                                    DropdownMenuItem(
                                        text = { Text(loc.name) },
                                        onClick = {
                                            viewModel.setLocationFilter(loc.name)
                                            showLocationMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // Sort Menu Button (Real working sort!)
                        Box {
                            FilledTonalIconButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("asset_sort_btn"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sort,
                                    contentDescription = "مرتب‌سازی",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                AssetSortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (option == sortOption) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = BrandTealSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Text(option.label)
                                            }
                                        },
                                        onClick = {
                                            viewModel.setSortOption(option)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Status filter chips with accurate branch totals
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(statusFilters) { (label, count) ->
                            val selected = selectedStatus == label
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setStatusFilter(label) },
                                label = {
                                    Text(
                                        "$label (${DateUtils.formatNumber(count)})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandNavyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    // Category chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            val selected = selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setCategoryFilter(cat) },
                                label = {
                                    Text(
                                        cat,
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

                    // Asset Tag Filter Chips (دارای برچسب / فاقد برچسب)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedTag == "دارای برچسب",
                            onClick = {
                                viewModel.setTagFilter(if (selectedTag == "دارای برچسب") "همه" else "دارای برچسب")
                            },
                            label = {
                                Text(
                                    "دارای برچسب (${DateUtils.formatNumber(labeledCount)})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandNavyPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_tag_labeled")
                        )
                        FilterChip(
                            selected = selectedTag == "فاقد برچسب",
                            onClick = {
                                viewModel.setTagFilter(if (selectedTag == "فاقد برچسب") "همه" else "فاقد برچسب")
                            },
                            label = {
                                Text(
                                    "فاقد برچسب (${DateUtils.formatNumber(unlabeledCount)})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StatusWarning,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_tag_unlabeled")
                        )
                    }

                    // Active filter summary strip
                    if (selectedLocation != "همه" || selectedTag != "همه" || sortOption != AssetSortOption.NEWEST) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildString {
                                    append("نمایش ${DateUtils.formatNumber(filteredAssets.size)} تجهیز")
                                    if (selectedTag != "همه") append(" | $selectedTag")
                                    if (selectedLocation != "همه") append(" | واحد: $selectedLocation")
                                    append(" | مرتب‌سازی: ${sortOption.label}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedLocation != "همه" || selectedCategory != "همه" || selectedStatus != "همه" || selectedTag != "همه" || searchQuery.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        viewModel.setSearchQuery("")
                                        viewModel.setCategoryFilter("همه")
                                        viewModel.setStatusFilter("همه")
                                        viewModel.setLocationFilter("همه")
                                        viewModel.setTagFilter("همه")
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text("حذف فیلترها", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Asset List / Tablet Grid or Empty State
            if (filteredAssets.isEmpty()) {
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
                            imageVector = if (allAssets.isEmpty()) Icons.Rounded.Devices else Icons.Rounded.FilterAltOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = if (allAssets.isEmpty()) "هنوز تجهیزی در این شعبه ثبت نشده است" else "تجهیزی با این فیلتر یافت نشد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (allAssets.isEmpty()) {
                                "با دکمه «ثبت تجهیز» می‌توانید کامپیوتر، چاپگر، اسکنر، UPS و سایر اموال این شعبه را ثبت کنید."
                            } else {
                                "عبارت جستجو یا فیلترهای انتخابی را تغییر دهید."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (isTablet) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 24.dp,
                        end = 24.dp,
                        top = 16.dp,
                        bottom = 88.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredAssets, key = { it.id }) { asset ->
                        AssetCatalogCard(
                            asset = asset,
                            onOpenDetails = { viewModel.showAssetDetailDialog.value = asset },
                            onEdit = { viewModel.showAddEditAssetDialog.value = asset },
                            onTransfer = { viewModel.showTransferDialog.value = asset },
                            onRepair = { viewModel.showAddTicketDialog.value = asset },
                            onDuplicate = {
                                viewModel.showAddEditAssetDialog.value = asset.copy(
                                    id = 0L,
                                    assetCode = if (asset.hasAssetTag) viewModel.createEmptyAssetDraft(category = asset.category).assetCode else "",
                                    hasAssetTag = asset.hasAssetTag,
                                    serialNumber = "",
                                    networkNode = "",
                                    ipAddress = "",
                                    secondaryIpAddress = "",
                                    macAddress = "",
                                    voipExtension = "",
                                    isNetworkEnabled = asset.category in listOf("کامپیوتر", "چاپگر", "تلفن VoIP", "تجهیزات شبکه", "تبلت و لپ‌تاپ"),
                                    status = "موجود در انبار",
                                    currentEmployeeId = null,
                                    currentEmployeeName = ""
                                )
                            },
                            onDelete = { assetToDelete = asset }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredAssets, key = { it.id }) { asset ->
                        AssetCatalogCard(
                            asset = asset,
                            onOpenDetails = { viewModel.showAssetDetailDialog.value = asset },
                            onEdit = { viewModel.showAddEditAssetDialog.value = asset },
                            onTransfer = { viewModel.showTransferDialog.value = asset },
                            onRepair = { viewModel.showAddTicketDialog.value = asset },
                            onDuplicate = {
                                viewModel.showAddEditAssetDialog.value = asset.copy(
                                    id = 0L,
                                    assetCode = if (asset.hasAssetTag) viewModel.createEmptyAssetDraft(category = asset.category).assetCode else "",
                                    hasAssetTag = asset.hasAssetTag,
                                    serialNumber = "",
                                    networkNode = "",
                                    ipAddress = "",
                                    secondaryIpAddress = "",
                                    macAddress = "",
                                    voipExtension = "",
                                    isNetworkEnabled = asset.category in listOf("کامپیوتر", "چاپگر", "تلفن VoIP", "تجهیزات شبکه", "تبلت و لپ‌تاپ"),
                                    status = "موجود در انبار",
                                    currentEmployeeId = null,
                                    currentEmployeeName = ""
                                )
                            },
                            onDelete = { assetToDelete = asset }
                        )
                    }
                }
            }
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

@Composable
private fun AssetCatalogCard(
    asset: AssetEntity,
    onOpenDetails: () -> Unit,
    onEdit: () -> Unit,
    onTransfer: () -> Unit,
    onRepair: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusColor, statusBg) = when {
        asset.status.startsWith("فعال") -> StatusSuccess to StatusSuccess.copy(alpha = 0.14f)
        asset.status.contains("انبار") -> StatusInfo to StatusInfo.copy(alpha = 0.14f)
        asset.status.contains("تعمیر") -> StatusWarning to StatusWarning.copy(alpha = 0.14f)
        else -> StatusError to StatusError.copy(alpha = 0.14f)
    }

    val categoryIcon: ImageVector = when (asset.category) {
        "کامپیوتر" -> Icons.Rounded.Computer
        "مانیتور" -> Icons.Rounded.Monitor
        "چاپگر" -> Icons.Rounded.Print
        "اسکنر" -> Icons.Rounded.DocumentScanner
        "تلفن VoIP" -> Icons.Rounded.Call
        "فکس" -> Icons.Rounded.Print
        "UPS" -> Icons.Rounded.BatteryChargingFull
        "تجهیزات شبکه" -> Icons.Rounded.Router
        "تبلت و لپ‌تاپ" -> Icons.Rounded.LaptopMac
        else -> Icons.Rounded.DevicesOther
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDetails)
            .testTag("asset_card_${asset.assetCode}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Icon + Code + Title + Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = asset.category,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!asset.hasAssetTag) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = StatusWarning.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "فاقد برچسب",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusWarning,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = asset.assetCode,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (asset.hasAssetTag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "| ${asset.category}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
                    val displayTitle = if (isPcCase) {
                        buildString {
                            append("کیس")
                            if (asset.caseName.isNotBlank()) append(" ${asset.caseName}")
                            if (asset.motherboard.isNotBlank()) append(" | ${asset.motherboard}")
                        }
                    } else {
                        buildString {
                            append(asset.brand)
                            if (asset.model.isNotBlank()) append(" ${asset.model}")
                            if (asset.computerType.isNotBlank()) append(" | ${asset.computerType}")
                        }.ifBlank { asset.category }
                    }
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg
                ) {
                    Text(
                        text = asset.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Strictly category-gated hardware/network spec chips
            val isServer = (asset.category == "کامپیوتر" || asset.category == "تجهیزات شبکه") && asset.computerType == "سرور"
            val isComputeCategory = asset.category == "کامپیوتر" || asset.category == "تبلت و لپ‌تاپ" || isServer
            val specChips = buildList {
                if (isComputeCategory) {
                    if ((asset.category == "کامپیوتر" || isServer) && asset.motherboard.isNotBlank()) {
                        add("MB: ${asset.motherboard}")
                    }
                    if (asset.cpuType.isNotBlank()) add("${asset.cpuType} ${asset.cpuSeries}".trim())
                    if (asset.ramSize.isNotBlank()) add("RAM ${asset.ramSize}")
                    if (asset.storageDetails.isNotBlank()) add(asset.storageDetails)
                }
                if (asset.category == "مانیتور" && asset.screenSize.isNotBlank()) {
                    add(asset.screenSize)
                }
                if (asset.category == "UPS" && asset.powerRating.isNotBlank()) {
                    add(asset.powerRating)
                }
                if (asset.category == "تلفن VoIP" && asset.voipExtension.isNotBlank()) {
                    add("داخلی ${DateUtils.toPersianDigits(asset.voipExtension)}")
                }
                if (asset.networkNode.isNotBlank()) add("نود ${asset.networkNode}")
                if (asset.ipAddress.isNotBlank()) add(asset.ipAddress)
                if (asset.secondaryIpAddress.isNotBlank()) add("ادغامی: ${asset.secondaryIpAddress}")
            }
            if (specChips.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(specChips) { spec ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = spec,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Custodian & Location Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = asset.currentEmployeeName.ifBlank { "انبار فناوری اطلاعات" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = asset.currentLocationName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onTransfer,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("انتقال", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onRepair,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = StatusWarning)
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("خرابی", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenDetails,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = BrandTealSecondary)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("سوابق", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "تکثیر سریع تجهیز (ثبت نمونه مشابه)",
                            tint = BrandTealSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "ویرایش تجهیز",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("delete_asset_${asset.assetCode}")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف تجهیز",
                            tint = StatusError,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
