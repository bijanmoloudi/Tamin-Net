package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

private enum class PresetsMainTab(val title: String, val tag: String) {
    BRANDS_AND_MODELS("برند و مدل تجهیزات", "presets_tab_brands_models"),
    CONSUMABLES("کارتریج و مصرفی", "presets_tab_consumables"),
    HARDWARE_AND_RACKS("سخت‌افزار و رک‌ها", "presets_tab_hardware_racks"),
    REPAIRS_AND_TRANSFER("تعمیرات و انتقال", "presets_tab_repairs_transfer")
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
    DeviceTypeSpec("server", "سرور", "کامپیوتر | سرور", "سرور"),
    DeviceTypeSpec("case", "کیس", "کامپیوتر | کیس", BranchPresets.HW_CASE_NAME, isCaseMode = true),
    DeviceTypeSpec("monitor", "مانیتور", "مانیتور", "مانیتور"),
    DeviceTypeSpec("printer", "چاپگر", "چاپگر", "چاپگر"),
    DeviceTypeSpec("scanner", "اسکنر", "اسکنر", "اسکنر"),
    DeviceTypeSpec("voip", "تلفن VoIP", "تلفن VoIP", "تلفن VoIP"),
    DeviceTypeSpec("laptop", "تبلت و لپ‌تاپ", "تبلت و لپ‌تاپ", "تبلت و لپ‌تاپ"),
    DeviceTypeSpec("fax", "فکس", "فکس", "فکس"),
    DeviceTypeSpec("ups", "UPS", "UPS", "UPS"),
    DeviceTypeSpec("network", "تجهیزات شبکه", "تجهیزات شبکه", "تجهیزات شبکه"),
    DeviceTypeSpec("other", "سایر", "سایر", "سایر")
)

private val networkPresetSubTypes = listOf("همه") + BranchPresets.subTypesForCategory("تجهیزات شبکه")

private data class SubGroupSpec(
    val id: String,
    val label: String,
    val categoryKey: String,
    val itemGroup: String,
    val isEnglishInput: Boolean
)

private val consumableSubGroups = listOf(
    SubGroupSpec("cartridge", "مدل کارتریج", BranchPresets.OPT_MODEL, "کارتریج", isEnglishInput = true),
    SubGroupSpec("mouse_brand", "برند ماوس", BranchPresets.OPT_BRAND, "ماوس", isEnglishInput = true),
    SubGroupSpec("keyboard_brand", "برند کیبورد", BranchPresets.OPT_BRAND, "کیبورد", isEnglishInput = true),
    SubGroupSpec("consumable_cat", "دسته‌های مصرفی", BranchPresets.OPT_CONSUMABLE_CAT, "ALL", isEnglishInput = false),
    SubGroupSpec("consumable_unit", "واحدهای شمارش", BranchPresets.OPT_CONSUMABLE_UNIT, "ALL", isEnglishInput = false)
)

private val hardwareAndRackSubGroups = listOf(
    SubGroupSpec("cpu", "پردازنده کاربری", BranchPresets.OPT_HARDWARE, BranchPresets.HW_CPU_TYPE, isEnglishInput = true),
    SubGroupSpec("cpu_series", "نسل پردازنده کاربری", BranchPresets.OPT_HARDWARE, BranchPresets.HW_CPU_SERIES, isEnglishInput = true),
    SubGroupSpec("ram", "حافظه RAM کاربری", BranchPresets.OPT_HARDWARE, BranchPresets.HW_RAM_SIZE, isEnglishInput = true),
    SubGroupSpec("storage", "هارد / SSD کاربری", BranchPresets.OPT_HARDWARE, BranchPresets.HW_STORAGE, isEnglishInput = true),
    SubGroupSpec("mb", "مادربورد کاربری", BranchPresets.OPT_HARDWARE, BranchPresets.HW_MOTHERBOARD, isEnglishInput = true),
    SubGroupSpec("srv_cpu", "پردازنده سرور", BranchPresets.OPT_HARDWARE, BranchPresets.HW_SERVER_CPU_TYPE, isEnglishInput = true),
    SubGroupSpec("srv_cpu_series", "نسل پردازنده سرور", BranchPresets.OPT_HARDWARE, BranchPresets.HW_SERVER_CPU_SERIES, isEnglishInput = true),
    SubGroupSpec("srv_ram", "رم سرور (ECC)", BranchPresets.OPT_HARDWARE, BranchPresets.HW_SERVER_RAM_SIZE, isEnglishInput = true),
    SubGroupSpec("srv_storage", "ذخیره‌ساز سرور", BranchPresets.OPT_HARDWARE, BranchPresets.HW_SERVER_STORAGE, isEnglishInput = true),
    SubGroupSpec("srv_mb", "مادربورد سرور", BranchPresets.OPT_HARDWARE, BranchPresets.HW_SERVER_MOTHERBOARD, isEnglishInput = true),
    SubGroupSpec("monitor_size", "سایز نمایشگر", BranchPresets.OPT_HARDWARE, BranchPresets.HW_MONITOR_SIZE, isEnglishInput = true),
    SubGroupSpec("ups_rating", "توان UPS", BranchPresets.OPT_HARDWARE, BranchPresets.HW_UPS_RATING, isEnglishInput = true),
    SubGroupSpec("racks", "رک‌های شبکه", BranchPresets.OPT_RACK, "ALL", isEnglishInput = false)
)

private val repairAndTransferSubGroups = listOf(
    SubGroupSpec("repair_type", "انواع تعمیرات", BranchPresets.OPT_REPAIR_TYPE, "ALL", isEnglishInput = false),
    SubGroupSpec("repair_vendor", "مراکز تعمیرات", BranchPresets.OPT_REPAIR_VENDOR, "ALL", isEnglishInput = false),
    SubGroupSpec("transfer_reason", "علل انتقال اموال", BranchPresets.OPT_TRANSFER_REASON, "ALL", isEnglishInput = false)
)

private data class AddOptionTarget(
    val title: String,
    val helperHint: String,
    val categoryKey: String,
    val itemGroup: String,
    val isEnglish: Boolean
)

@Composable
fun PresetsManagerScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val allOptions by viewModel.allOptions.collectAsState()

    var selectedTab by remember { mutableStateOf(PresetsMainTab.BRANDS_AND_MODELS) }
    var selectedDeviceId by remember { mutableStateOf(deviceTypeSpecs.first().id) }
    var selectedNetworkSubType by remember { mutableStateOf("همه") }
    var selectedBrandName by remember { mutableStateOf("") }
    var selectedConsumableSubId by remember { mutableStateOf(consumableSubGroups.first().id) }
    var selectedHardwareSubId by remember { mutableStateOf(hardwareAndRackSubGroups.first().id) }
    var selectedRepairSubId by remember { mutableStateOf(repairAndTransferSubGroups.first().id) }
    var searchQuery by remember { mutableStateOf("") }

    var addTarget by remember { mutableStateOf<AddOptionTarget?>(null) }
    var optionToEdit by remember { mutableStateOf<Pair<ConfigOptionEntity, Boolean>?>(null) }
    var optionToDelete by remember { mutableStateOf<ConfigOptionEntity?>(null) }
    var showResetSectionConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }

    val activeDevice = remember(selectedDeviceId) {
        deviceTypeSpecs.first { it.id == selectedDeviceId }
    }

    val isNetworkWithSubType = activeDevice.id == "network" && selectedNetworkSubType != "همه"
    val effectiveBrandGroup = remember(activeDevice, selectedNetworkSubType) {
        if (activeDevice.id == "network" && selectedNetworkSubType != "همه") {
            "تجهیزات شبکه | $selectedNetworkSubType"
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
            "تجهیزات شبکه ($selectedNetworkSubType)"
        } else {
            activeDevice.label
        }
    }

    // Tab 1: Brands & Models for activeDevice (and active network subtype)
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

    // Tabs 2, 3, 4 active sub-group
    val activeSimpleSubGroup: SubGroupSpec? = remember(selectedTab, selectedConsumableSubId, selectedHardwareSubId, selectedRepairSubId) {
        when (selectedTab) {
            PresetsMainTab.BRANDS_AND_MODELS -> null
            PresetsMainTab.CONSUMABLES -> consumableSubGroups.first { it.id == selectedConsumableSubId }
            PresetsMainTab.HARDWARE_AND_RACKS -> hardwareAndRackSubGroups.first { it.id == selectedHardwareSubId }
            PresetsMainTab.REPAIRS_AND_TRANSFER -> repairAndTransferSubGroups.first { it.id == selectedRepairSubId }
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
        floatingActionButton = {
            if (selectedTab != PresetsMainTab.BRANDS_AND_MODELS && activeSimpleSubGroup != null) {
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
                    text = { Text("افزودن گزینه") },
                    containerColor = BrandNavyPrimary,
                    contentColor = Color.White,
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
            // Header & 4 Simplified Main Tabs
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
                                text = "تعاریف و انتخاب‌های سریع",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "مدیریت یکپارچه برندها، مدل‌ها، کارتریج، سخت‌افزار و رک‌ها",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { showResetAllConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = StatusWarningContainer,
                                contentColor = StatusWarning
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("reset_all_presets_btn")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("بازنشانی کل", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    // 4 Main Tabs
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
                                    selectedContainerColor = BrandNavyPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }

                    // Sub-selectors for active tab
                    when (selectedTab) {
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
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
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
                                                selectedContainerColor = BrandNavyPrimary,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("preset_net_subtype_$netSub")
                                        )
                                    }
                                }
                            }
                        }

                        PresetsMainTab.CONSUMABLES -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(consumableSubGroups) { sub ->
                                    FilterChip(
                                        selected = selectedConsumableSubId == sub.id,
                                        onClick = { selectedConsumableSubId = sub.id },
                                        label = { Text(sub.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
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
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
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
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Search + Reset Current Section Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "جستجو در ${selectedTab.title}...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedButton(
                            onClick = { showResetSectionConfirm = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 52.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "بازگردانی این دسته", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("دیفالت", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Tab Body
            if (selectedTab == PresetsMainTab.BRANDS_AND_MODELS) {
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
                    // Section 1: Brands of selected device type (Hidden/read-only notice for PC Case mode)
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
                                                                tint = StatusError,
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
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = StatusInfo, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "برای کیس‌های اسمبل‌شده، در فرم ثبت تجهیز به جای برند، «نام کیس» و «مادربورد» ثبت می‌شود. نام‌های کیس را در بخش زیر مدیریت کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Section 2: Models of selected brand (or Case names when Case is active)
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
                                    "مدل‌ها و نام‌های کیس (${DateUtils.formatNumber(deviceModelOptions.size)})"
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
                                                    title = "افزودن نام / مدل کیس",
                                                    helperHint = "نام مدل کیس را به انگلیسی وارد کنید (مثلاً Green Ava Plus)",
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
                // Tabs 2, 3, 4: Flat list for the selected sub-group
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
                            bottom = 88.dp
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
                optionToEdit = null
            }
        )
    }

    // Delete Option Confirmation
    optionToDelete?.let { opt ->
        ConfirmActionDialog(
            title = "حذف گزینه از انتخاب سریع",
            message = "آیا از حذف «${opt.optionValue}» از لیست انتخاب‌های سریع مطمئن هستید؟",
            confirmText = "بله، حذف شود",
            isDestructive = true,
            onConfirm = { viewModel.deleteConfigOption(opt) },
            onDismiss = { optionToDelete = null }
        )
    }

    // Reset Current Section Confirmation (Strictly scoped to active sub-group or device type!)
    if (showResetSectionConfirm) {
        val scopedSectionTitle = if (selectedTab == PresetsMainTab.BRANDS_AND_MODELS) {
            effectiveDeviceTitle
        } else {
            activeSimpleSubGroup?.label ?: selectedTab.title
        }
        ConfirmActionDialog(
            title = "بازگردانی «$scopedSectionTitle» به پیش‌فرض",
            message = "فقط گزینه‌های بخش «$scopedSectionTitle» به مقادیر استاندارد بازگردانده می‌شوند و سایر بخش‌ها دست‌نخورده باقی می‌مانند. ادامه می‌دهید؟",
            confirmText = "بازگردانی این بخش",
            isDestructive = true,
            onConfirm = {
                if (selectedTab == PresetsMainTab.BRANDS_AND_MODELS) {
                    if (activeDevice.isCaseMode) {
                        viewModel.resetPresetsToDefault(
                            categoryFilter = BranchPresets.OPT_HARDWARE,
                            itemGroupFilter = BranchPresets.HW_CASE_NAME
                        )
                    } else if (activeDevice.id == "network" && !isNetworkWithSubType) {
                        val allNetBrandGroups = listOf("تجهیزات شبکه") +
                            BranchPresets.subTypesForCategory("تجهیزات شبکه").map { "تجهیزات شبکه | $it" }
                        val allNetModelPrefixes = listOf("تجهیزات شبکه") +
                            BranchPresets.subTypesForCategory("تجهیزات شبکه")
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
                } else {
                    activeSimpleSubGroup?.let { sub ->
                        viewModel.resetPresetsToDefault(
                            categoryFilter = sub.categoryKey,
                            itemGroupFilter = sub.itemGroup
                        )
                    }
                }
            },
            onDismiss = { showResetSectionConfirm = false }
        )
    }

    // Reset ALL Presets Confirmation
    if (showResetAllConfirm) {
        ConfirmActionDialog(
            title = "هشدار بازنشانی کلی تعاریف",
            message = "تمامی برندها، مدل‌ها، سخت‌افزارها، سمت‌های سازمانی، رک‌ها و گزینه‌های انتخاب سریع شخصی‌سازی‌شده پاک و به مقادیر استاندارد اولیه برمی‌گردند. به اموال و پرسنل ثبت‌شده آسیبی نمی‌رسد. آیا مطمئن هستید؟",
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                        tint = StatusError,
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
                            label = { RequiredFieldLabel("عنوان انگلیسی") },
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
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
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
