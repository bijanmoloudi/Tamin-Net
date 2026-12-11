package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.ConfigOptionEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernBottomSheet
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.ModernSearchBarRow
import com.example.ui.components.ModernSheetActionRow
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

private enum class PresetsMainTab(val title: String, val tag: String) {
    CATEGORIES("دسته‌بندی و زیرگروه", "presets_tab_categories"),
    CONSUMABLES("کالاهای مصرفی سریال‌دار", "presets_tab_consumables"),
    BRANDS_AND_MODELS("برند و مدل تجهیزات", "presets_tab_brands_models"),
    HARDWARE_AND_RACKS("سخت‌افزار و رک‌ها", "presets_tab_hardware_racks"),
    REPAIRS_AND_TRANSFER("تعمیرات و انتقال", "presets_tab_repairs_transfer"),
    COUNTING_UNITS("واحدهای شمارش", "presets_tab_counting_units")
}

private data class DeviceTypeSpec(
    val id: String,
    val label: String,
    val brandItemGroup: String,
    val modelPrefix: String,
    val isCaseMode: Boolean = false
)

private val deviceTypeSpecs = listOf(
    DeviceTypeSpec("thin_client", "تین‌کلاینت", "کامپیوتر", "کامپیوتر"),
    DeviceTypeSpec("mini_pc", "مینی‌کیس", "کامپیوتر | مینی‌کیس", "کامپیوتر"),
    DeviceTypeSpec("aio", "آل‌این‌وان", "کامپیوتر | آل‌این‌وان", "کامپیوتر"),
    DeviceTypeSpec("laptop", "لپ‌تاپ", "کامپیوتر | لپ‌تاپ", "کامپیوتر"),
    DeviceTypeSpec("server", "سرور", "کامپیوتر | سرور", "سرور"),
    DeviceTypeSpec("case", "کیس", "کامپیوتر | کیس", BranchPresets.HW_CASE_NAME, isCaseMode = true),
    DeviceTypeSpec("monitor", "مانیتور", "مانیتور", "مانیتور"),
    DeviceTypeSpec("printer", "چاپگر", "چاپگر", "چاپگر"),
    DeviceTypeSpec("scanner", "اسکنر", "اسکنر", "اسکنر"),
    DeviceTypeSpec("fax", "فکس", "فکس", "فکس"),
    DeviceTypeSpec("phone", "تلفن", "تلفن", "تلفن"),
    DeviceTypeSpec("mobile_tablet", "موبایل و تبلت", "موبایل و تبلت", "موبایل و تبلت"),
    DeviceTypeSpec("storage", "ذخیره‌ساز", "ذخیره‌ساز", "ذخیره‌ساز"),
    DeviceTypeSpec("surveillance", "نظارتی", "نظارتی", "نظارتی"),
    DeviceTypeSpec("network", "شبکه", "شبکه", "شبکه"),
    DeviceTypeSpec("ups", "یو‌پی‌اس", "یو‌پی‌اس", "یو‌پی‌اس")
)

private val networkPresetSubTypes = listOf("همه") + BranchPresets.subTypesForCategory("شبکه")

private data class SubGroupSpec(
    val id: String,
    val label: String,
    val categoryKey: String,
    val itemGroup: String,
    val isEnglishInput: Boolean
)

private val baseConsumableCategoryOrder = listOf("کارتریج", "ماوس", "کیبورد")

// Exact 10 unified Persian hardware & rack lists (Server presets merged into unified hardware)
private val hardwareAndRackSubGroups = listOf(
    SubGroupSpec("cpu", "پردازنده", BranchPresets.OPT_HARDWARE, BranchPresets.HW_CPU_TYPE, isEnglishInput = true),
    SubGroupSpec("cpu_series", "نسل پردازنده", BranchPresets.OPT_HARDWARE, BranchPresets.HW_CPU_SERIES, isEnglishInput = true),
    SubGroupSpec("ram", "حافظه رم", BranchPresets.OPT_HARDWARE, BranchPresets.HW_RAM_SIZE, isEnglishInput = true),
    SubGroupSpec("storage", "حافظه ذخیره‌سازی", BranchPresets.OPT_HARDWARE, BranchPresets.HW_STORAGE, isEnglishInput = true),
    SubGroupSpec("mb", "مادربورد", BranchPresets.OPT_HARDWARE, BranchPresets.HW_MOTHERBOARD, isEnglishInput = true),
    SubGroupSpec("monitor_size", "سایز نمایشگر", BranchPresets.OPT_HARDWARE, BranchPresets.HW_MONITOR_SIZE, isEnglishInput = true),
    SubGroupSpec("tv_size", "سایز تلویزیون", BranchPresets.OPT_HARDWARE, BranchPresets.HW_TV_SIZE, isEnglishInput = true),
    SubGroupSpec("ext_capacity", "ظرفیت ذخیره‌ساز", BranchPresets.OPT_HARDWARE, BranchPresets.HW_EXTERNAL_CAPACITY, isEnglishInput = true),
    SubGroupSpec("ups_rating", "توان یو‌پی‌اس", BranchPresets.OPT_HARDWARE, BranchPresets.HW_UPS_RATING, isEnglishInput = true),
    SubGroupSpec("racks", "رک‌های شبکه", BranchPresets.OPT_RACK, "ALL", isEnglishInput = false)
)

private val repairAndTransferSubGroups = listOf(
    SubGroupSpec("repair_type", "انواع تعمیرات", BranchPresets.OPT_REPAIR_TYPE, "ALL", isEnglishInput = false),
    SubGroupSpec("repair_vendor", "مراکز تعمیرات", BranchPresets.OPT_REPAIR_VENDOR, "ALL", isEnglishInput = false),
    SubGroupSpec("transfer_reason", "علل انتقال اموال", BranchPresets.OPT_TRANSFER_REASON, "ALL", isEnglishInput = false)
)

private val countingUnitsSubGroup = SubGroupSpec(
    id = "consumable_unit",
    label = "واحدهای شمارش",
    categoryKey = BranchPresets.OPT_CONSUMABLE_UNIT,
    itemGroup = "ALL",
    isEnglishInput = false
)

private data class AddOptionTarget(
    val title: String,
    val helperHint: String,
    val categoryKey: String,
    val itemGroup: String,
    val isEnglish: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetsManagerScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val allOptions by viewModel.allOptions.collectAsState()

    var selectedTab by remember { mutableStateOf(PresetsMainTab.CATEGORIES) }
    var selectedSubTypeCategory by remember { mutableStateOf(BranchPresets.assetCategories.first()) }
    var selectedDeviceId by remember { mutableStateOf(deviceTypeSpecs.first().id) }
    var selectedNetworkSubType by remember { mutableStateOf("همه") }
    var selectedBrandName by remember { mutableStateOf("") }
    var selectedConsumableCategory by remember { mutableStateOf("کارتریج") }
    var newConsumableCategoryName by remember { mutableStateOf("") }
    var selectedHardwareSubId by remember { mutableStateOf(hardwareAndRackSubGroups.first().id) }
    var selectedRepairSubId by remember { mutableStateOf(repairAndTransferSubGroups.first().id) }
    var searchQuery by remember { mutableStateOf("") }

    var addTarget by remember { mutableStateOf<AddOptionTarget?>(null) }
    var optionToEdit by remember { mutableStateOf<Pair<ConfigOptionEntity, Boolean>?>(null) }
    var optionToDelete by remember { mutableStateOf<ConfigOptionEntity?>(null) }
    var showResetSectionConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var showResetSheet by remember { mutableStateOf(false) }
    val themeExtras = LocalThemeExtras.current

    // Tab 2: Ordered consumable categories (3 protected defaults first, then custom categories)
    val consumableCategoryOptions = remember(allOptions) {
        val dbCats = allOptions
            .filter { it.category == BranchPresets.OPT_CONSUMABLE_CAT && it.optionValue.isNotBlank() }
            .distinctBy { it.optionValue.trim().lowercase() }
        val baseList = baseConsumableCategoryOrder.map { baseName ->
            dbCats.firstOrNull { it.optionValue.trim() == baseName }
                ?: ConfigOptionEntity(
                    id = 0L,
                    category = BranchPresets.OPT_CONSUMABLE_CAT,
                    itemGroup = "ALL",
                    optionValue = baseName
                )
        }
        val customList = dbCats.filter { !BranchPresets.isProtectedConsumableCategory(it.optionValue) }
        baseList + customList
    }

    LaunchedEffect(consumableCategoryOptions) {
        if (consumableCategoryOptions.none { it.optionValue.equals(selectedConsumableCategory, ignoreCase = true) }) {
            selectedConsumableCategory = consumableCategoryOptions.firstOrNull()?.optionValue ?: "کارتریج"
        }
    }

    val isCartridgeSelected = selectedConsumableCategory.trim() == "کارتریج"

    val consumableChildOptions = remember(allOptions, selectedConsumableCategory, isCartridgeSelected, searchQuery) {
        val q = searchQuery.trim()
        if (isCartridgeSelected) {
            allOptions
                .filter { opt ->
                    opt.category == BranchPresets.OPT_MODEL &&
                        opt.itemGroup.equals("کارتریج", ignoreCase = true)
                }
                .distinctBy { it.optionValue.trim().lowercase() }
                .filter { q.isEmpty() || it.optionValue.contains(q, ignoreCase = true) }
        } else {
            allOptions
                .filter { opt ->
                    opt.category == BranchPresets.OPT_BRAND &&
                        opt.itemGroup.equals(selectedConsumableCategory.trim(), ignoreCase = true) &&
                        !opt.optionValue.equals("Other", ignoreCase = true)
                }
                .distinctBy { it.optionValue.trim().lowercase() }
                .filter { q.isEmpty() || it.optionValue.contains(q, ignoreCase = true) }
        }
    }

    val activeDevice = remember(selectedDeviceId) {
        deviceTypeSpecs.first { it.id == selectedDeviceId }
    }

    val isNetworkWithSubType = activeDevice.id == "network" && selectedNetworkSubType != "همه"
    val effectiveBrandGroup = remember(activeDevice, selectedNetworkSubType) {
        if (activeDevice.id == "network" && selectedNetworkSubType != "همه") {
            "شبکه | $selectedNetworkSubType"
        } else {
            activeDevice.brandItemGroup
        }
    }
    val effectiveModelPrefix = remember(activeDevice, selectedNetworkSubType) {
        if (activeDevice.id == "network" && selectedNetworkSubType != "همه") {
            selectedNetworkSubType
        } else {
            activeDevice.modelPrefix
        }
    }
    val effectiveDeviceTitle = remember(activeDevice, selectedNetworkSubType) {
        if (activeDevice.id == "network" && selectedNetworkSubType != "همه") {
            "شبکه ($selectedNetworkSubType)"
        } else {
            activeDevice.label
        }
    }

    // Tab 3: Brands & Models for activeDevice (and active network subtype)
    val deviceBrandOptions = remember(allOptions, activeDevice, effectiveBrandGroup, searchQuery) {
        val q = searchQuery.trim()
        allOptions
            .filter { opt ->
                opt.category == BranchPresets.OPT_BRAND &&
                    opt.itemGroup.equals(effectiveBrandGroup, ignoreCase = true) &&
                    !opt.optionValue.equals("Other", ignoreCase = true)
            }
            .distinctBy { it.optionValue.trim().lowercase() }
            .filter { q.isEmpty() || it.optionValue.contains(q, ignoreCase = true) }
    }

    LaunchedEffect(activeDevice.id, selectedNetworkSubType, deviceBrandOptions) {
        if (!activeDevice.isCaseMode) {
            if (selectedBrandName.isBlank() || deviceBrandOptions.none { it.optionValue.equals(selectedBrandName, ignoreCase = true) }) {
                selectedBrandName = deviceBrandOptions.firstOrNull()?.optionValue.orEmpty()
            }
        }
    }

    val deviceModelOptions = remember(allOptions, activeDevice, effectiveModelPrefix, selectedBrandName, searchQuery) {
        val q = searchQuery.trim()
        if (activeDevice.isCaseMode) {
            allOptions
                .filter { opt ->
                    opt.category == BranchPresets.OPT_HARDWARE &&
                        opt.itemGroup == BranchPresets.HW_CASE_NAME
                }
                .distinctBy { it.optionValue.trim().lowercase() }
                .filter { q.isEmpty() || it.optionValue.contains(q, ignoreCase = true) }
        } else if (selectedBrandName.isBlank()) {
            emptyList()
        } else {
            val spaced = "$effectiveModelPrefix | ${selectedBrandName.trim()}"
            val legacy = "$effectiveModelPrefix|${selectedBrandName.trim()}"
            allOptions
                .filter { opt ->
                    opt.category == BranchPresets.OPT_MODEL &&
                        (opt.itemGroup.equals(spaced, ignoreCase = true) ||
                            opt.itemGroup.equals(legacy, ignoreCase = true))
                }
                .distinctBy { it.optionValue.trim().lowercase() }
                .filter { q.isEmpty() || it.optionValue.contains(q, ignoreCase = true) }
        }
    }

    // Active flat-list sub-group for Tabs 1, 4, 5, 6
    val activeSimpleSubGroup: SubGroupSpec? = remember(
        selectedTab,
        selectedSubTypeCategory,
        selectedHardwareSubId,
        selectedRepairSubId
    ) {
        when (selectedTab) {
            PresetsMainTab.CATEGORIES -> SubGroupSpec(
                id = "subtype_$selectedSubTypeCategory",
                label = "زیرگروه‌های $selectedSubTypeCategory",
                categoryKey = BranchPresets.OPT_ASSET_SUBTYPE,
                itemGroup = selectedSubTypeCategory,
                isEnglishInput = false
            )
            PresetsMainTab.CONSUMABLES -> null
            PresetsMainTab.BRANDS_AND_MODELS -> null
            PresetsMainTab.HARDWARE_AND_RACKS -> hardwareAndRackSubGroups.first { it.id == selectedHardwareSubId }
            PresetsMainTab.REPAIRS_AND_TRANSFER -> repairAndTransferSubGroups.first { it.id == selectedRepairSubId }
            PresetsMainTab.COUNTING_UNITS -> countingUnitsSubGroup
        }
    }

    val simpleDisplayedOptions = remember(allOptions, activeSimpleSubGroup, searchQuery) {
        val sub = activeSimpleSubGroup ?: return@remember emptyList()
        val q = searchQuery.trim()
        allOptions
            .filter { opt ->
                val groupMatches = if (sub.itemGroup == "ALL") {
                    opt.itemGroup == "ALL" || opt.itemGroup == "GENERAL" || opt.itemGroup == "عمومی" || opt.itemGroup.isBlank()
                } else {
                    opt.itemGroup.equals(sub.itemGroup, ignoreCase = true)
                }
                opt.category == sub.categoryKey &&
                    groupMatches &&
                    (q.isEmpty() || opt.optionValue.contains(q, ignoreCase = true))
            }
            .distinctBy { it.optionValue.trim().lowercase() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (selectedTab != PresetsMainTab.BRANDS_AND_MODELS &&
                selectedTab != PresetsMainTab.CONSUMABLES &&
                activeSimpleSubGroup != null
            ) {
                ExtendedFloatingActionButton(
                    onClick = {
                        addTarget = AddOptionTarget(
                            title = "افزودن به ${activeSimpleSubGroup.label}",
                            helperHint = if (activeSimpleSubGroup.isEnglishInput) {
                                "عنوان جدید را به انگلیسی برای «${activeSimpleSubGroup.label}» وارد کنید"
                            } else {
                                "عنوان گزینه جدید را برای «${activeSimpleSubGroup.label}» وارد کنید"
                            },
                            categoryKey = activeSimpleSubGroup.categoryKey,
                            itemGroup = activeSimpleSubGroup.itemGroup,
                            isEnglish = activeSimpleSubGroup.isEnglishInput
                        )
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = "افزودن گزینه جدید") },
                    text = { Text("افزودن گزینه", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("fab_add_preset_option")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("presets_manager_screen")
        ) {
            // Flat modern header + Search + 6 Main Tabs
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModernSearchBarRow(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "جستجو در ${selectedTab.title}...",
                        overflowContent = {
                            FilledTonalIconButton(
                                onClick = { showResetSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("reset_all_presets_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "ابزارهای بازنشانی تعاریف پایه",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )

                    // 6 Main Tabs
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PresetsMainTab.entries) { tab ->
                            val isSelected = selectedTab == tab
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTab = tab
                                    searchQuery = ""
                                },
                                label = {
                                    Text(
                                        tab.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }

                    // Sub-selectors for active tab
                    when (selectedTab) {
                        PresetsMainTab.CATEGORIES -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(BranchPresets.assetCategories) { cat ->
                                    FilterChip(
                                        selected = selectedSubTypeCategory == cat,
                                        onClick = { selectedSubTypeCategory = cat },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        modifier = Modifier.testTag("preset_cat_sub_$cat")
                                    )
                                }
                            }
                        }

                        PresetsMainTab.CONSUMABLES -> Unit

                        PresetsMainTab.BRANDS_AND_MODELS -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(deviceTypeSpecs) { spec ->
                                    FilterChip(
                                        selected = selectedDeviceId == spec.id,
                                        onClick = {
                                            selectedDeviceId = spec.id
                                            selectedBrandName = ""
                                            if (spec.id != "network") {
                                                selectedNetworkSubType = "همه"
                                            }
                                        },
                                        label = { Text(spec.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        modifier = Modifier.testTag("preset_device_${spec.id}")
                                    )
                                }
                            }
                            if (activeDevice.id == "network") {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(networkPresetSubTypes) { netSub ->
                                        FilterChip(
                                            selected = selectedNetworkSubType == netSub,
                                            onClick = {
                                                selectedNetworkSubType = netSub
                                                selectedBrandName = ""
                                            },
                                            label = {
                                                Text(
                                                    if (netSub == "همه") "همه زیرگروه‌های شبکه" else netSub,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.testTag("preset_net_subtype_$netSub")
                                        )
                                    }
                                }
                            }
                        }

                        PresetsMainTab.HARDWARE_AND_RACKS -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(hardwareAndRackSubGroups) { sub ->
                                    FilterChip(
                                        selected = selectedHardwareSubId == sub.id,
                                        onClick = { selectedHardwareSubId = sub.id },
                                        label = { Text(sub.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    )
                                }
                            }
                        }

                        PresetsMainTab.REPAIRS_AND_TRANSFER -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(repairAndTransferSubGroups) { sub ->
                                    FilterChip(
                                        selected = selectedRepairSubId == sub.id,
                                        onClick = { selectedRepairSubId = sub.id },
                                        label = { Text(sub.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    )
                                }
                            }
                        }

                        PresetsMainTab.COUNTING_UNITS -> Unit
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Tab Body
            if (selectedTab == PresetsMainTab.CONSUMABLES) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isTablet) 24.dp else 16.dp,
                        end = if (isTablet) 24.dp else 16.dp,
                        top = 12.dp,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section 1: Consumable Categories list (3 protected base categories + custom categories)
                    item {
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
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "انواع کالاهای مصرفی (${DateUtils.formatNumber(consumableCategoryOptions.size)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "یک دسته را انتخاب کنید تا مدل‌ها یا برندهای آن در پایین نمایش داده شوند",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Quick inline "+ افزودن دسته جدید" box
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newConsumableCategoryName,
                                        onValueChange = { newConsumableCategoryName = it },
                                        placeholder = {
                                            Text(
                                                "نام دسته جدید (مثلاً کابل شبکه یا هدست)",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("new_consumable_category_input")
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            val clean = newConsumableCategoryName.trim()
                                            if (clean.isNotBlank()) {
                                                viewModel.addConfigOption(BranchPresets.OPT_CONSUMABLE_CAT, "ALL", clean)
                                                selectedConsumableCategory = clean
                                                newConsumableCategoryName = ""
                                            }
                                        },
                                        enabled = newConsumableCategoryName.isNotBlank(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 52.dp)
                                            .testTag("add_consumable_category_btn"),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("افزودن دسته جدید", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    consumableCategoryOptions.forEach { catOpt ->
                                        val catName = catOpt.optionValue.trim()
                                        val isProtected = BranchPresets.isProtectedConsumableCategory(catName)
                                        val isSelectedCat = selectedConsumableCategory.equals(catName, ignoreCase = true)
                                        val isCartridgeCat = catName == "کارتریج"
                                        val itemCount = remember(allOptions, catName, isCartridgeCat) {
                                            if (isCartridgeCat) {
                                                allOptions
                                                    .filter { it.category == BranchPresets.OPT_MODEL && it.itemGroup.equals("کارتریج", ignoreCase = true) }
                                                    .distinctBy { it.optionValue.trim().lowercase() }
                                                    .size
                                            } else {
                                                allOptions
                                                    .filter {
                                                        it.category == BranchPresets.OPT_BRAND &&
                                                            it.itemGroup.equals(catName, ignoreCase = true) &&
                                                            !it.optionValue.equals("Other", ignoreCase = true)
                                                    }
                                                    .distinctBy { it.optionValue.trim().lowercase() }
                                                    .size
                                            }
                                        }
                                        val countLabel = if (isCartridgeCat) {
                                            "${DateUtils.formatNumber(itemCount)} مدل"
                                        } else {
                                            "${DateUtils.formatNumber(itemCount)} برند"
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelectedCat) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                width = if (isSelectedCat) 1.5.dp else 1.dp,
                                                color = if (isSelectedCat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { selectedConsumableCategory = catName }
                                                .testTag("consumable_cat_row_$catName")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    if (isSelectedCat) {
                                                        Icon(
                                                            Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = catName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = if (isSelectedCat) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (isProtected) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.secondaryContainer
                                                        ) {
                                                            Text(
                                                                text = "استاندارد",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant
                                                    ) {
                                                        Text(
                                                            text = countLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                    if (!isProtected && catOpt.id > 0L) {
                                                        IconButton(
                                                            onClick = { optionToEdit = catOpt to false },
                                                            modifier = Modifier.size(36.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.Edit,
                                                                contentDescription = "ویرایش دسته",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = { optionToDelete = catOpt },
                                                            modifier = Modifier.size(36.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.DeleteOutline,
                                                                contentDescription = "حذف دسته",
                                                                tint = themeExtras.error,
                                                                modifier = Modifier.size(18.dp)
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
                    }

                    // Section 2: Models (for کارتریج) or Brands (for ماوس, کیبورد, or custom categories)
                    item {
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
                                val sectionTitle = if (isCartridgeSelected) {
                                    "مدل‌های کارتریج (${DateUtils.formatNumber(consumableChildOptions.size)})"
                                } else {
                                    "برندهای $selectedConsumableCategory (${DateUtils.formatNumber(consumableChildOptions.size)})"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = sectionTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            if (isCartridgeSelected) {
                                                addTarget = AddOptionTarget(
                                                    title = "افزودن مدل کارتریج",
                                                    helperHint = "مدل کارتریج را به انگلیسی وارد کنید (مثلاً HP 85A)",
                                                    categoryKey = BranchPresets.OPT_MODEL,
                                                    itemGroup = "کارتریج",
                                                    isEnglish = true
                                                )
                                            } else {
                                                addTarget = AddOptionTarget(
                                                    title = "افزودن برند برای $selectedConsumableCategory",
                                                    helperHint = "نام برند را به انگلیسی برای «$selectedConsumableCategory» وارد کنید",
                                                    categoryKey = BranchPresets.OPT_BRAND,
                                                    itemGroup = selectedConsumableCategory.trim(),
                                                    isEnglish = true
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("add_consumable_child_preset_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isCartridgeSelected) "افزودن مدل" else "افزودن برند",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                if (consumableChildOptions.isEmpty()) {
                                    Text(
                                        text = if (isCartridgeSelected) {
                                            "مدلی برای کارتریج ثبت نشده است."
                                        } else {
                                            "هنوز برندی برای «$selectedConsumableCategory» ثبت نشده است. با دکمه «افزودن برند» اضافه کنید."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        consumableChildOptions.forEach { childOpt ->
                                            PresetOptionRowCard(
                                                opt = childOpt,
                                                onEdit = { optionToEdit = childOpt to true },
                                                onDelete = { optionToDelete = childOpt }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == PresetsMainTab.BRANDS_AND_MODELS) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isTablet) 24.dp else 16.dp,
                        end = if (isTablet) 24.dp else 16.dp,
                        top = 12.dp,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!activeDevice.isCaseMode) {
                        item {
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "برندهای $effectiveDeviceTitle (${DateUtils.formatNumber(deviceBrandOptions.size)})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "یک برند را لمس کنید تا مدل‌های آن در پایین نمایش داده شوند",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                addTarget = AddOptionTarget(
                                                    title = "افزودن برند برای $effectiveDeviceTitle",
                                                    helperHint = "نام برند را به انگلیسی وارد کنید",
                                                    categoryKey = BranchPresets.OPT_BRAND,
                                                    itemGroup = effectiveBrandGroup,
                                                    isEnglish = true
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("add_brand_preset_btn")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("افزودن برند", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    if (deviceBrandOptions.isEmpty()) {
                                        Text(
                                            text = "برندی برای «$effectiveDeviceTitle» ثبت نشده است.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            deviceBrandOptions.forEach { brandOpt ->
                                                val isSelectedBrand = !activeDevice.isCaseMode &&
                                                    selectedBrandName.equals(brandOpt.optionValue, ignoreCase = true)
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isSelectedBrand) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                    },
                                                    border = BorderStroke(
                                                        width = if (isSelectedBrand) 1.5.dp else 1.dp,
                                                        color = if (isSelectedBrand) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            if (!activeDevice.isCaseMode) {
                                                                selectedBrandName = brandOpt.optionValue
                                                            }
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            if (isSelectedBrand) {
                                                                Icon(
                                                                    Icons.Rounded.CheckCircle,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            Text(
                                                                text = brandOpt.optionValue,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = if (isSelectedBrand) FontWeight.Bold else FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            IconButton(
                                                                onClick = { optionToEdit = brandOpt to true },
                                                                modifier = Modifier.size(36.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.Edit,
                                                                    contentDescription = "ویرایش برند",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = { optionToDelete = brandOpt },
                                                                modifier = Modifier.size(36.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.DeleteOutline,
                                                                    contentDescription = "حذف برند",
                                                                    tint = themeExtras.error,
                                                                    modifier = Modifier.size(18.dp)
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
                        }
                    } else {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = themeExtras.info, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "برای کیس‌های اسمبل‌شده، در فرم ثبت تجهیز «برند کیس» و «مادربورد» ثبت می‌شود. برندها و مدل‌های کیس را در بخش زیر مدیریت کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Models of selected brand (or Case brands)
                    item {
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
                                val modelsTitle = if (activeDevice.isCaseMode) {
                                    "برندها و مدل‌های کیس (${DateUtils.formatNumber(deviceModelOptions.size)})"
                                } else if (selectedBrandName.isNotBlank()) {
                                    "مدل‌های برند $selectedBrandName (${DateUtils.formatNumber(deviceModelOptions.size)})"
                                } else {
                                    "مدل‌های تجهیز"
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = modelsTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val canAddModel = activeDevice.isCaseMode || selectedBrandName.isNotBlank()
                                    FilledTonalButton(
                                        onClick = {
                                            if (activeDevice.isCaseMode) {
                                                addTarget = AddOptionTarget(
                                                    title = "افزودن برند / مدل کیس",
                                                    helperHint = "برند و مدل کیس را به انگلیسی وارد کنید (Green Ava Plus)",
                                                    categoryKey = BranchPresets.OPT_HARDWARE,
                                                    itemGroup = BranchPresets.HW_CASE_NAME,
                                                    isEnglish = true
                                                )
                                            } else if (selectedBrandName.isNotBlank()) {
                                                addTarget = AddOptionTarget(
                                                    title = "افزودن مدل برای $selectedBrandName",
                                                    helperHint = "نام مدل را به انگلیسی برای «$effectiveModelPrefix | $selectedBrandName» وارد کنید",
                                                    categoryKey = BranchPresets.OPT_MODEL,
                                                    itemGroup = "$effectiveModelPrefix | $selectedBrandName",
                                                    isEnglish = true
                                                )
                                            }
                                        },
                                        enabled = canAddModel,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("add_model_preset_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("افزودن مدل", style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                if (deviceModelOptions.isEmpty()) {
                                    Text(
                                        text = if (activeDevice.isCaseMode) {
                                            "مدل کیسی ثبت نشده است."
                                        } else if (selectedBrandName.isBlank()) {
                                            "ابتدا یک برند را از بالا انتخاب یا اضافه کنید."
                                        } else {
                                            "هنوز مدلی برای برند «$selectedBrandName» ثبت نشده است."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        deviceModelOptions.forEach { modelOpt ->
                                            PresetOptionRowCard(
                                                opt = modelOpt,
                                                onEdit = { optionToEdit = modelOpt to true },
                                                onDelete = { optionToDelete = modelOpt }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Tabs 1, 2, 4, 5, 6: Flat list for the selected sub-group
                val currentSub = activeSimpleSubGroup
                if (simpleDisplayedOptions.isEmpty()) {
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
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                text = "گزینه‌ای در این بخش ثبت نشده است",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "با دکمه «افزودن گزینه» مقادیر دلخواه را اضافه کنید یا با دکمه «دیفالت» مقادیر استاندارد را بازیابی نمایید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (isTablet) 24.dp else 16.dp,
                            end = if (isTablet) 24.dp else 16.dp,
                            top = 12.dp,
                            bottom = 104.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text(
                                text = "${currentSub?.label ?: selectedTab.title} | ${DateUtils.formatNumber(simpleDisplayedOptions.size)} مورد ثبت‌شده",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(simpleDisplayedOptions, key = { it.id }) { opt ->
                            PresetOptionRowCard(
                                opt = opt,
                                onEdit = { optionToEdit = opt to (currentSub?.isEnglishInput ?: false) },
                                onDelete = { optionToDelete = opt }
                            )
                        }
                    }
                }
            }
        }
    }

    // Add New Option Dialog
    addTarget?.let { target ->
        PresetOptionInputDialog(
            title = target.title,
            initialValue = "",
            isEnglish = target.isEnglish,
            helperHint = target.helperHint,
            onDismiss = { addTarget = null },
            onSave = { newVal ->
                viewModel.addConfigOption(target.categoryKey, target.itemGroup, newVal)
                if (target.categoryKey == BranchPresets.OPT_BRAND && !activeDevice.isCaseMode) {
                    selectedBrandName = newVal
                }
                addTarget = null
            }
        )
    }

    // Edit Existing Option Dialog
    optionToEdit?.let { (opt, isEng) ->
        PresetOptionInputDialog(
            title = "ویرایش گزینه",
            initialValue = opt.optionValue,
            isEnglish = isEng,
            helperHint = "مقدار جدید را وارد و ذخیره کنید",
            onDismiss = { optionToEdit = null },
            onSave = { newVal ->
                viewModel.updateConfigOption(opt, newVal)
                if (opt.category == BranchPresets.OPT_BRAND && selectedBrandName.equals(opt.optionValue, ignoreCase = true)) {
                    selectedBrandName = newVal
                }
                if (opt.category == BranchPresets.OPT_CONSUMABLE_CAT && selectedConsumableCategory.equals(opt.optionValue, ignoreCase = true)) {
                    selectedConsumableCategory = newVal
                }
                optionToEdit = null
            }
        )
    }

    // Delete Option Confirmation
    optionToDelete?.let { opt ->
        ConfirmActionDialog(
            title = "حذف گزینه از تعاریف پایه",
            message = "آیا از حذف «${opt.optionValue}» از لیست تعاریف پایه مطمئن هستید؟",
            confirmText = "بله، حذف شود",
            isDestructive = true,
            onConfirm = { viewModel.deleteConfigOption(opt) },
            onDismiss = { optionToDelete = null }
        )
    }

    // Reset Current Section Confirmation
    if (showResetSectionConfirm) {
        val scopedSectionTitle = when (selectedTab) {
            PresetsMainTab.BRANDS_AND_MODELS -> effectiveDeviceTitle
            PresetsMainTab.CONSUMABLES -> if (isCartridgeSelected) "مدل‌های کارتریج" else "برندهای $selectedConsumableCategory"
            else -> activeSimpleSubGroup?.label ?: selectedTab.title
        }
        ConfirmActionDialog(
            title = "بازگردانی «$scopedSectionTitle» به پیش‌فرض",
            message = "فقط گزینه‌های بخش «$scopedSectionTitle» به مقادیر استاندارد بازگردانده می‌شوند و سایر بخش‌ها دست‌نخورده باقی می‌مانند. ادامه می‌دهید؟",
            confirmText = "بازگردانی این بخش",
            isDestructive = true,
            onConfirm = {
                when (selectedTab) {
                    PresetsMainTab.BRANDS_AND_MODELS -> {
                        if (activeDevice.isCaseMode) {
                            viewModel.resetPresetsToDefault(
                                categoryFilter = BranchPresets.OPT_HARDWARE,
                                itemGroupFilter = BranchPresets.HW_CASE_NAME
                            )
                        } else if (activeDevice.id == "network" && !isNetworkWithSubType) {
                            val allNetBrandGroups = listOf("شبکه") +
                                BranchPresets.subTypesForCategory("شبکه").map { "شبکه | $it" }
                            val allNetModelPrefixes = listOf("شبکه") +
                                BranchPresets.subTypesForCategory("شبکه")
                            viewModel.resetDeviceTypePresetsToDefault(
                                brandGroups = allNetBrandGroups,
                                modelGroupPrefixes = allNetModelPrefixes
                            )
                        } else {
                            viewModel.resetDeviceTypePresetsToDefault(
                                brandGroups = listOf(effectiveBrandGroup),
                                modelGroupPrefixes = listOf(effectiveModelPrefix)
                            )
                        }
                    }
                    PresetsMainTab.CONSUMABLES -> {
                        if (isCartridgeSelected) {
                            viewModel.resetPresetsToDefault(
                                categoryFilter = BranchPresets.OPT_MODEL,
                                itemGroupFilter = "کارتریج"
                            )
                        } else {
                            viewModel.resetPresetsToDefault(
                                categoryFilter = BranchPresets.OPT_BRAND,
                                itemGroupFilter = selectedConsumableCategory.trim()
                            )
                        }
                    }
                    else -> {
                        activeSimpleSubGroup?.let { sub ->
                            viewModel.resetPresetsToDefault(
                                categoryFilter = sub.categoryKey,
                                itemGroupFilter = sub.itemGroup
                            )
                        }
                    }
                }
            },
            onDismiss = { showResetSectionConfirm = false }
        )
    }

    // Reset Options BottomSheet
    if (showResetSheet) {
        val scopedSectionTitle = when (selectedTab) {
            PresetsMainTab.BRANDS_AND_MODELS -> effectiveDeviceTitle
            PresetsMainTab.CONSUMABLES -> if (isCartridgeSelected) "مدل‌های کارتریج" else "برندهای $selectedConsumableCategory"
            else -> activeSimpleSubGroup?.label ?: selectedTab.title
        }
        ModernBottomSheet(
            title = "ابزارهای بازنشانی تعاریف پایه",
            subtitle = "بازگردانی این دسته یا کل تعاریف به مقادیر استاندارد",
            onDismissRequest = { showResetSheet = false }
        ) {
            ModernSheetActionRow(
                icon = Icons.Rounded.RestartAlt,
                label = "بازگردانی بخش «$scopedSectionTitle» به پیش‌فرض",
                subtitle = "فقط گزینه‌های همین بخش بازگردانی می‌شوند",
                tint = themeExtras.warning,
                onClick = {
                    showResetSheet = false
                    showResetSectionConfirm = true
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ModernSheetActionRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "بازنشانی کامل همه تعاریف پایه",
                subtitle = "بازگشت تمامی دسته‌ها، برندها و مدل‌ها به مقادیر استاندارد",
                tint = themeExtras.error,
                isDestructive = true,
                onClick = {
                    showResetSheet = false
                    showResetAllConfirm = true
                }
            )
        }
    }

    // Reset ALL Presets Confirmation
    if (showResetAllConfirm) {
        ConfirmActionDialog(
            title = "هشدار بازنشانی کلی تعاریف پایه",
            message = "تمامی دسته‌بندی‌ها، برندها، مدل‌ها، سخت‌افزارها، سمت‌های سازمانی، رک‌ها و گزینه‌های شخصی‌سازی‌شده پاک و به مقادیر استاندارد اولیه برمی‌گردند. به اموال و پرسنل ثبت‌شده آسیبی نمی‌رسد. آیا مطمئن هستید؟",
            confirmText = "بله، بازنشانی کامل",
            isDestructive = true,
            onConfirm = { viewModel.resetPresetsToDefault(null) },
            onDismiss = { showResetAllConfirm = false }
        )
    }
}

@Composable
private fun PresetOptionRowCard(
    opt: ConfigOptionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val themeExtras = LocalThemeExtras.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = opt.optionValue,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "ویرایش گزینه",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف گزینه",
                        tint = themeExtras.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PresetOptionInputDialog(
    title: String,
    initialValue: String,
    isEnglish: Boolean,
    helperHint: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = helperHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isEnglish) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { value = it },
                            label = {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    RequiredFieldLabel("عنوان انگلیسی")
                                }
                            },
                            textStyle = TextStyle(textAlign = TextAlign.Left),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("preset_option_input")
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { RequiredFieldLabel("عنوان گزینه") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_option_input")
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
                        onClick = { if (value.isNotBlank()) onSave(value.trim()) },
                        enabled = value.isNotBlank(),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("save_preset_option_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
