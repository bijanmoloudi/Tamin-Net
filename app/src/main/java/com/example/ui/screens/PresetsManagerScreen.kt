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

private data class PresetSection(
    val categoryKey: String,
    val title: String,
    val subtitle: String,
    val isEnglishInput: Boolean = false
)

private val presetSections = listOf(
    PresetSection(BranchPresets.OPT_BRAND, "برندها", "برند تجهیزات به تفکیک دسته", isEnglishInput = true),
    PresetSection(BranchPresets.OPT_MODEL, "مدل‌ها", "مدل‌های اختصاصی هر برند", isEnglishInput = true),
    PresetSection(BranchPresets.OPT_HARDWARE, "مشخصات سخت‌افزاری", "پردازنده، رم، هارد، مادربورد و کیس", isEnglishInput = true),
    PresetSection(BranchPresets.OPT_RACK, "رک‌های شبکه", "نام رک‌ها و محل نصب پچ‌پنل"),
    PresetSection(BranchPresets.OPT_REPAIR_TYPE, "انواع تعمیرات", "دسته‌بندی نوع خرابی و سرویس"),
    PresetSection(BranchPresets.OPT_REPAIR_VENDOR, "مراکز تعمیرات", "واحدهای مجری یا پیمانکاران تعمیر"),
    PresetSection(BranchPresets.OPT_TRANSFER_REASON, "دلایل انتقال اموال", "دلایل نقل‌وانتقال و عودت"),
    PresetSection(BranchPresets.OPT_CONSUMABLE_CAT, "گروه قطعات مصرفی", "دسته‌بندی اقلام انبار مصرفی"),
    PresetSection(BranchPresets.OPT_CONSUMABLE_UNIT, "واحد شمارش مصرفی", "عدد، بسته، کارتریج و...")
)

private val hardwareGroupLabels = listOf(
    BranchPresets.HW_CPU_TYPE to "نوع پردازنده",
    BranchPresets.HW_CPU_SERIES to "نسل پردازنده",
    BranchPresets.HW_RAM_SIZE to "حافظه RAM",
    BranchPresets.HW_STORAGE to "هارد / SSD",
    BranchPresets.HW_MOTHERBOARD to "مادربورد",
    BranchPresets.HW_CASE_NAME to "نام کیس",
    BranchPresets.HW_MONITOR_SIZE to "سایز مانیتور",
    BranchPresets.HW_UPS_RATING to "توان UPS"
)

@Composable
fun PresetsManagerScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val allOptions by viewModel.allOptions.collectAsState()

    var selectedSectionKey by remember { mutableStateOf(BranchPresets.OPT_BRAND) }
    var selectedAssetCat by remember { mutableStateOf(BranchPresets.assetCategories.first()) }
    var selectedBrandForModels by remember { mutableStateOf("") }
    var selectedHardwareGroup by remember { mutableStateOf(BranchPresets.HW_CPU_TYPE) }
    var searchQuery by remember { mutableStateOf("") }

    var showAddDialog by remember { mutableStateOf(false) }
    var optionToEdit by remember { mutableStateOf<ConfigOptionEntity?>(null) }
    var optionToDelete by remember { mutableStateOf<ConfigOptionEntity?>(null) }
    var showResetSectionConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }

    val activeSection = remember(selectedSectionKey) {
        presetSections.first { it.categoryKey == selectedSectionKey }
    }

    // Available brands for selectedAssetCat when managing Models
    val availableBrandsForCat = remember(allOptions, selectedAssetCat) {
        val fromDb = allOptions
            .filter { it.category == BranchPresets.OPT_BRAND && it.itemGroup == selectedAssetCat }
            .map { it.optionValue }
        (fromDb.ifEmpty { BranchPresets.brandsForCategory(selectedAssetCat) })
            .filter { it != "Other" }
            .distinct()
    }

    LaunchedEffect(selectedAssetCat, availableBrandsForCat) {
        if (selectedBrandForModels.isBlank() || selectedBrandForModels !in availableBrandsForCat) {
            selectedBrandForModels = availableBrandsForCat.firstOrNull().orEmpty()
        }
    }

    val activeItemGroup = remember(selectedSectionKey, selectedAssetCat, selectedBrandForModels, selectedHardwareGroup) {
        when (selectedSectionKey) {
            BranchPresets.OPT_BRAND -> selectedAssetCat
            BranchPresets.OPT_MODEL -> "$selectedAssetCat | $selectedBrandForModels"
            BranchPresets.OPT_HARDWARE -> selectedHardwareGroup
            else -> "ALL"
        }
    }

    val displayedOptions = remember(allOptions, selectedSectionKey, activeItemGroup, selectedAssetCat, selectedBrandForModels, searchQuery) {
        val q = searchQuery.trim()
        val legacyModelGroup = "$selectedAssetCat|$selectedBrandForModels"
        allOptions.filter { opt ->
            val groupMatch = when (selectedSectionKey) {
                BranchPresets.OPT_MODEL ->
                    opt.itemGroup.equals(activeItemGroup, ignoreCase = true) ||
                        opt.itemGroup.equals(legacyModelGroup, ignoreCase = true)
                BranchPresets.OPT_BRAND, BranchPresets.OPT_HARDWARE ->
                    opt.itemGroup == activeItemGroup
                else ->
                    opt.itemGroup == "ALL" || opt.itemGroup == "GENERAL" || opt.itemGroup == "عمومی" || opt.itemGroup.isBlank()
            }
            opt.category == selectedSectionKey &&
                groupMatch &&
                (q.isEmpty() || opt.optionValue.contains(q, ignoreCase = true))
        }.distinctBy { it.optionValue.trim().lowercase() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "افزودن گزینه جدید") },
                text = { Text("افزودن گزینه") },
                containerColor = BrandNavyPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_preset_option")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("presets_manager_screen")
        ) {
            // Header & Category Tabs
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
                                text = "مدیریت تمامی انتخاب‌های سریع",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ویرایش، افزودن و حذف کل گزینه‌های پیش‌فرض فرم‌های سامانه",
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

                    // Main Section Selector Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presetSections) { sec ->
                            val isSelected = selectedSectionKey == sec.categoryKey
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedSectionKey = sec.categoryKey
                                    searchQuery = ""
                                },
                                label = {
                                    Text(
                                        sec.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandNavyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    // Sub-selectors depending on section
                    when (selectedSectionKey) {
                        BranchPresets.OPT_BRAND -> {
                            Text("انتخاب نوع تجهیز:", style = MaterialTheme.typography.labelSmall, color = LightOnSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(BranchPresets.assetCategories) { cat ->
                                    FilterChip(
                                        selected = selectedAssetCat == cat,
                                        onClick = { selectedAssetCat = cat },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        BranchPresets.OPT_MODEL -> {
                            Text("۱. نوع تجهیز:", style = MaterialTheme.typography.labelSmall, color = LightOnSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(BranchPresets.assetCategories) { cat ->
                                    FilterChip(
                                        selected = selectedAssetCat == cat,
                                        onClick = { selectedAssetCat = cat },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Text("۲. برند:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(availableBrandsForCat) { brand ->
                                    FilterChip(
                                        selected = selectedBrandForModels == brand,
                                        onClick = { selectedBrandForModels = brand },
                                        label = { Text(brand, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandNavyPrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        BranchPresets.OPT_HARDWARE -> {
                            Text("گروه سخت‌افزاری:", style = MaterialTheme.typography.labelSmall, color = LightOnSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(hardwareGroupLabels) { (key, label) ->
                                    FilterChip(
                                        selected = selectedHardwareGroup == key,
                                        onClick = { selectedHardwareGroup = key },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Search + Section Reset Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("جستجو در ${activeSection.title}...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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

            // Options List
            if (displayedOptions.isEmpty()) {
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
                            tint = LightOutline,
                            modifier = Modifier.size(52.dp)
                        )
                        Text(
                            text = "گزینه‌ای در این بخش ثبت نشده است",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "با دکمه «افزودن گزینه» می‌توانید مقادیر دلخواه را اضافه کنید یا با دکمه «دیفالت» مقادیر استاندارد را بازیابی نمایید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LightOnSurfaceVariant,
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
                            text = "${activeSection.title} | ${DateUtils.formatNumber(displayedOptions.size)} مورد ثبت‌شده",
                            style = MaterialTheme.typography.labelMedium,
                            color = LightOnSurfaceVariant
                        )
                    }
                    items(displayedOptions, key = { it.id }) { opt ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                        onClick = { optionToEdit = opt },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "ویرایش گزینه",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { optionToDelete = opt },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف گزینه",
                                            tint = StatusError,
                                            modifier = Modifier.size(20.dp)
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

    // Add New Option Dialog
    if (showAddDialog) {
        PresetOptionInputDialog(
            title = "افزودن به ${activeSection.title}",
            initialValue = "",
            isEnglish = activeSection.isEnglishInput,
            helperHint = when (selectedSectionKey) {
                BranchPresets.OPT_BRAND -> "نام برند را به انگلیسی وارد کنید"
                BranchPresets.OPT_MODEL -> "نام مدل را به انگلیسی برای برند «$selectedBrandForModels» وارد کنید"
                BranchPresets.OPT_HARDWARE -> "مقدار سخت‌افزاری را وارد کنید"
                else -> "عنوان گزینه جدید را وارد نمایید"
            },
            onDismiss = { showAddDialog = false },
            onSave = { newVal ->
                if (selectedSectionKey == BranchPresets.OPT_MODEL && selectedBrandForModels.isBlank()) {
                    viewModel.showToast("ابتدا یک برند برای این دسته تعریف یا انتخاب کنید.")
                } else {
                    viewModel.addConfigOption(selectedSectionKey, activeItemGroup, newVal)
                }
                showAddDialog = false
            }
        )
    }

    // Edit Existing Option Dialog
    optionToEdit?.let { opt ->
        PresetOptionInputDialog(
            title = "ویرایش گزینه",
            initialValue = opt.optionValue,
            isEnglish = activeSection.isEnglishInput,
            helperHint = "مقدار جدید را وارد و ذخیره کنید",
            onDismiss = { optionToEdit = null },
            onSave = { newVal ->
                viewModel.updateConfigOption(opt, newVal)
                optionToEdit = null
            }
        )
    }

    // Delete Option Confirmation (#3)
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

    // Reset Current Category Confirmation (#3)
    if (showResetSectionConfirm) {
        ConfirmActionDialog(
            title = "بازگردانی به حالت استاندارد",
            message = "تمامی گزینه‌های دسته «${activeSection.title}» حذف و مقادیر پیش‌فرض و استاندارد سامانه جایگزین خواهند شد. آیا ادامه می‌دهید؟",
            confirmText = "بازگردانی به دیفالت",
            isDestructive = true,
            onConfirm = { viewModel.resetPresetsToDefault(selectedSectionKey) },
            onDismiss = { showResetSectionConfirm = false }
        )
    }

    // Reset ALL Presets Confirmation (#3)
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
