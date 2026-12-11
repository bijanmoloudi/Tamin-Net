package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.ConfigOptionEntity
import com.example.data.local.entities.ConsumableEntity
import com.example.data.local.entities.ConsumableIssueEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactFieldLabel
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactPickerField
import com.example.ui.components.CompactSegmentedToggle
import com.example.ui.components.CompactTextField
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.MultiSelectPickerField
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.components.SearchablePickerSheet
import com.example.ui.theme.LocalThemeExtras
import com.example.utils.BranchPresets
import com.example.utils.DateUtils

@Composable
fun ConsumableEditDialog(
    initialItem: ConsumableEntity,
    categories: List<String>,
    allOptions: List<ConfigOptionEntity>,
    allAssets: List<AssetEntity>,
    onAddCustomCategory: (String) -> Unit = {},
    onAddConfigOption: (category: String, group: String, value: String) -> Unit = { _, _, _ -> },
    onSave: (ConsumableEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val isNew = initialItem.id == 0L
    val extras = LocalThemeExtras.current

    val dedupedCategories = remember(categories, initialItem.category) {
        val base = if (categories.isNotEmpty()) categories else BranchPresets.consumableCategories
        (base + listOfNotNull(initialItem.category.takeIf { it.isNotBlank() }))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }
    val unitOptions = remember(allOptions, initialItem.unit) {
        val fromDb = allOptions
            .filter { it.category == BranchPresets.OPT_CONSUMABLE_UNIT }
            .map { it.optionValue.trim() }
            .filter { it.isNotBlank() }
        val defaults = listOf("عدد", "بسته", "کارتریج")
        (fromDb.ifEmpty { defaults } + listOfNotNull(initialItem.unit.takeIf { it.isNotBlank() }))
            .distinctBy { it.lowercase() }
    }
    val cartridgeModelSuggestions = remember(allOptions) {
        val fromDb = allOptions
            .filter { it.category == BranchPresets.OPT_MODEL && it.itemGroup == "کارتریج" }
            .map { it.optionValue.trim() }
            .filter { it.isNotBlank() }
        (fromDb + BranchPresets.defaultCartridgeModels)
            .distinctBy { it.lowercase() }
    }

    var category by remember {
        mutableStateOf(
            initialItem.category.ifBlank { dedupedCategories.firstOrNull() ?: "ماوس" }
        )
    }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showUnitSheet by remember { mutableStateOf(false) }
    var serialNumber by remember { mutableStateOf(initialItem.serialNumber) }
    var brand by remember { mutableStateOf(initialItem.brand) }
    var model by remember { mutableStateOf(initialItem.model) }
    var connectionType by remember {
        mutableStateOf(initialItem.connectionType.ifBlank { BranchPresets.connectionTypes.first() })
    }
    var selectedUnit by remember {
        mutableStateOf(
            initialItem.unit.ifBlank {
                if (initialItem.category == "کارتریج") "کارتریج" else "عدد"
            }
        )
    }
    var userEditedUnit by remember { mutableStateOf(!isNew && initialItem.unit.isNotBlank()) }
    var customName by remember { mutableStateOf(initialItem.name) }
    var notes by remember { mutableStateOf(initialItem.notes) }
    var status by remember {
        mutableStateOf(
            initialItem.status.ifBlank {
                if (initialItem.currentEmployeeName.isNotBlank()) "تحویل به همکار" else "موجود در انبار"
            }
        )
    }

    val availablePrinterModels = remember(allOptions, allAssets) {
        val fromOptions = allOptions
            .filter {
                it.category == BranchPresets.OPT_MODEL &&
                    (it.itemGroup.startsWith("چاپگر |") || it.itemGroup.startsWith("چاپگر|") ||
                        it.itemGroup.startsWith("فکس |") || it.itemGroup.startsWith("فکس|"))
            }
            .map { opt ->
                val b = opt.itemGroup.substringAfter("|").trim()
                if (b.isNotBlank() && !opt.optionValue.startsWith(b, ignoreCase = true)) {
                    "$b ${opt.optionValue}"
                } else {
                    opt.optionValue
                }
            }
        val fromAssets = allAssets
            .filter { it.category == "چاپگر" || it.category == "فکس" }
            .mapNotNull { asset ->
                val label = listOf(asset.brand, asset.model)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .trim()
                label.takeIf { it.isNotBlank() }
            }
        val fromPresets = listOf("چاپگر", "فکس").flatMap { cat ->
            BranchPresets.brandsForCategory(cat).flatMap { b ->
                BranchPresets.modelsForBrand(cat, b).map { m ->
                    if (m.startsWith(b, ignoreCase = true)) m else "$b $m"
                }
            }
        }
        (fromAssets + fromOptions + fromPresets)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val initialSelectedPrinters = remember(initialItem.compatibleModel) {
        initialItem.compatibleModel
            .split("|", "،", ",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
    }
    var selectedCompatiblePrinters by remember { mutableStateOf(initialSelectedPrinters) }
    var showSerialScanner by remember { mutableStateOf(false) }

    val effectiveCategory = remember(category) { category.trim() }
    val isPeripheral = effectiveCategory == "ماوس" || effectiveCategory == "کیبورد"
    val isCartridge = effectiveCategory == "کارتریج"

    val brandSuggestionsForCategory = remember(allOptions, effectiveCategory, isPeripheral) {
        val fromDb = allOptions
            .filter {
                it.category == BranchPresets.OPT_BRAND &&
                    it.itemGroup.equals(effectiveCategory, ignoreCase = true)
            }
            .map { it.optionValue.trim() }
            .filter { it.isNotBlank() }
        val fallback = if (isPeripheral) BranchPresets.peripheralBrands else emptyList()
        (fromDb + fallback).distinctBy { it.lowercase() }
    }

    LaunchedEffect(effectiveCategory) {
        if (!userEditedUnit) {
            selectedUnit = if (effectiveCategory == "کارتریج") "کارتریج" else "عدد"
        }
    }

    val computedName = remember(effectiveCategory, brand, model, connectionType, customName) {
        when {
            isPeripheral -> listOf(
                effectiveCategory,
                brand.trim(),
                model.trim(),
                connectionType.trim()
            ).filter { it.isNotBlank() }.joinToString(" ")
            isCartridge -> buildList {
                add("کارتریج")
                if (model.isNotBlank()) add(model.trim())
            }.joinToString(" ")
            else -> customName.trim()
        }
    }

    val canSave = remember(effectiveCategory, serialNumber, brand, model, customName) {
        val hasSerial = serialNumber.trim().isNotBlank()
        val hasCategory = effectiveCategory.isNotBlank()
        when {
            !hasCategory || !hasSerial -> false
            isPeripheral -> brand.trim().isNotBlank()
            isCartridge -> model.trim().isNotBlank()
            else -> customName.trim().isNotBlank()
        }
    }

    ModernFullScreenModal(
        title = if (isNew) "ثبت کالای مصرفی سریال‌دار" else "ویرایش کالای مصرفی",
        onDismissRequest = onDismiss,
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
                                if (canSave) {
                                    val resolvedStatus = when {
                                        initialItem.currentEmployeeName.isNotBlank() -> "تحویل به همکار"
                                        status.isNotBlank() -> status
                                        else -> "موجود در انبار"
                                    }
                                    val resolvedQty = if (resolvedStatus == "موجود در انبار") 1 else 0
                                    onSave(
                                        initialItem.copy(
                                            name = computedName.ifBlank { effectiveCategory },
                                            category = effectiveCategory,
                                            unit = selectedUnit.ifBlank { if (isCartridge) "کارتریج" else "عدد" },
                                            quantity = resolvedQty,
                                            minThreshold = 0,
                                            compatibleModel = if (isCartridge) {
                                                selectedCompatiblePrinters.joinToString(" | ")
                                            } else {
                                                ""
                                            },
                                            serialNumber = serialNumber.trim().uppercase(),
                                            brand = if (isPeripheral || (!isCartridge && brand.isNotBlank())) brand.trim() else "",
                                            model = if (isCartridge || isPeripheral) model.trim() else "",
                                            connectionType = if (isPeripheral) connectionType else "",
                                            status = resolvedStatus,
                                            notes = notes.trim()
                                        )
                                    )
                                }
                            },
                            enabled = canSave,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 46.dp)
                                .testTag("save_consumable_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isNew) "ثبت کالا" else "ذخیره تغییرات", fontWeight = FontWeight.Bold)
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
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: Category & Mandatory Serial Number
            item {
                CompactFormCard(
                    title = "نوع کالا و شماره سریال",
                    icon = Icons.Rounded.Inventory2
                ) {
                    CompactPickerField(
                        value = effectiveCategory,
                        placeholder = "انتخاب نوع کالا",
                        onClick = { showCategorySheet = true },
                        label = "نوع کالا",
                        required = true,
                        leadingIcon = Icons.Rounded.Category,
                        leadingTint = MaterialTheme.colorScheme.primary,
                        isHighlighted = effectiveCategory.isNotBlank(),
                        testTagName = "consumable_cat_picker_btn"
                    )

                    // Slim 42dp LTR Monospace Serial Field with inline QR scanner pill
                    CompactTextField(
                        value = serialNumber,
                        onValueChange = { serialNumber = DateUtils.toEnglishDigits(it).trim().uppercase() },
                        label = "شماره سریال",
                        required = true,
                        placeholder = "SN123456",
                        isLtr = true,
                        isMonospace = true,
                        inputTestTag = "consumable_serial_input",
                        trailingContent = {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showSerialScanner = true }
                                    .testTag("consumable_scan_serial_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCodeScanner,
                                        contentDescription = "اسکن بارکد سریال با دوربین",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = "اسکن",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }

            // Card 2: Category-specific Specs
            item {
                CompactFormCard(
                    title = "مشخصات فنی کالا",
                    icon = when {
                        isCartridge -> Icons.Rounded.Print
                        effectiveCategory == "ماوس" -> Icons.Rounded.Mouse
                        effectiveCategory == "کیبورد" -> Icons.Rounded.Keyboard
                        else -> Icons.Rounded.Tune
                    }
                ) {
                    if (isPeripheral) {
                        CompactAutocompleteField(
                            value = brand,
                            onValueChange = { brand = it },
                            suggestions = brandSuggestionsForCategory,
                            label = "نام برند",
                            required = true,
                            placeholder = "Logitech",
                            sheetTitle = "برندهای $effectiveCategory",
                            allowQuickAddLabel = "افزودن فوری برند",
                            onQuickAddOption = { newBrand ->
                                onAddConfigOption(BranchPresets.OPT_BRAND, effectiveCategory, newBrand)
                            },
                            inputTestTag = "consumable_brand_input"
                        )

                        CompactTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = "مدل (اختیاری)",
                            placeholder = "M185, K120, FK11",
                            isLtr = true,
                            inputTestTag = "consumable_peripheral_model_input"
                        )

                        CompactFieldLabel(text = "نوع اتصال")
                        CompactSegmentedToggle(
                            options = BranchPresets.connectionTypes.map { it to it },
                            selectedKey = connectionType,
                            onSelect = { connectionType = it },
                            testTagPrefix = "consumable_conn_"
                        )
                    } else if (isCartridge) {
                        CompactAutocompleteField(
                            value = model,
                            onValueChange = { typed ->
                                model = typed
                                val autoCompat = BranchPresets.compatiblePrintersForCartridge(typed)
                                if (autoCompat.isNotEmpty()) {
                                    selectedCompatiblePrinters = autoCompat.toSet()
                                }
                            },
                            onOptionSelected = { picked ->
                                model = picked
                                val autoCompat = BranchPresets.compatiblePrintersForCartridge(picked)
                                if (autoCompat.isNotEmpty()) {
                                    selectedCompatiblePrinters = autoCompat.toSet()
                                }
                            },
                            suggestions = cartridgeModelSuggestions,
                            label = "مدل کارتریج",
                            required = true,
                            placeholder = "HP 85A / 05A / Canon 728",
                            sheetTitle = "مدل‌های پرتکرار کارتریج",
                            allowQuickAddLabel = "افزودن فوری مدل کارتریج",
                            onQuickAddOption = { newModel ->
                                onAddConfigOption(BranchPresets.OPT_MODEL, "کارتریج", newModel)
                            },
                            inputTestTag = "consumable_model_input"
                        )

                        MultiSelectPickerField(
                            label = "چاپگرهای سازگار",
                            placeholder = "انتخاب چاپگرهای سازگار از فهرست...",
                            options = availablePrinterModels,
                            selectedValues = selectedCompatiblePrinters,
                            onSelectionChange = { selectedCompatiblePrinters = it },
                            sheetTitle = "انتخاب چاپگرهای سازگار",
                            leadingIcon = Icons.Rounded.Print,
                            allowQuickAddLabel = "افزودن فوری مدل چاپگر",
                            onQuickAdd = { newPrinter ->
                                onAddConfigOption(BranchPresets.OPT_MODEL, "چاپگر | عمومی", newPrinter)
                            },
                            testTagName = "consumable_compat_printers_picker"
                        )
                    } else {
                        CompactAutocompleteField(
                            value = brand,
                            onValueChange = { brand = it },
                            onOptionSelected = { b ->
                                brand = b
                                if (customName.isBlank()) {
                                    customName = "$effectiveCategory $b"
                                }
                            },
                            suggestions = brandSuggestionsForCategory,
                            label = "برند (اختیاری)",
                            placeholder = "انتخاب یا تایپ برند...",
                            sheetTitle = "برندهای $effectiveCategory",
                            allowQuickAddLabel = "افزودن فوری برند",
                            onQuickAddOption = { newBrand ->
                                onAddConfigOption(BranchPresets.OPT_BRAND, effectiveCategory, newBrand)
                            }
                        )
                        CompactTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = "نام کالا",
                            required = true,
                            placeholder = "نام کامل کالای مصرفی",
                            inputTestTag = "consumable_name_input"
                        )
                    }
                }
            }

            // Card 3: Unit, Status & Notes
            item {
                CompactFormCard(
                    title = "واحد شمارش و توضیحات",
                    icon = Icons.Rounded.Description
                ) {
                    CompactPickerField(
                        value = selectedUnit,
                        placeholder = "انتخاب واحد شمارش",
                        onClick = { showUnitSheet = true },
                        label = "واحد شمارش",
                        leadingIcon = Icons.Rounded.Inventory2,
                        leadingTint = MaterialTheme.colorScheme.secondary,
                        isHighlighted = selectedUnit.isNotBlank(),
                        testTagName = "consumable_unit_picker"
                    )

                    if (initialItem.currentEmployeeName.isBlank()) {
                        CompactFieldLabel(text = "وضعیت فعلی")
                        CompactSegmentedToggle(
                            options = listOf(
                                "موجود در انبار" to "موجود در انبار",
                                "خراب / اسقاط" to "خراب / اسقاط"
                            ),
                            selectedKey = status,
                            onSelect = { status = it },
                            selectedColors = mapOf(
                                "موجود در انبار" to extras.success,
                                "خراب / اسقاط" to extras.error
                            )
                        )
                    }

                    CompactTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "توضیحات",
                        placeholder = "یادداشت اختیاری...",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3
                    )
                }
            }
        }
    }

    if (showCategorySheet) {
        SearchablePickerSheet(
            title = "انتخاب نوع کالا",
            subtitle = "${DateUtils.formatNumber(dedupedCategories.size)} نوع کالا | قابلیت افزودن فوری",
            options = dedupedCategories.map { PickerOptionItem(id = it, title = it) },
            selectedId = effectiveCategory,
            onSelect = { opt -> category = opt.id },
            onDismiss = { showCategorySheet = false },
            searchPlaceholder = "جستجو یا تایپ نوع کالای جدید...",
            allowCustomEntryLabel = "افزودن فوری نوع کالا",
            onCustomEntry = { newCat ->
                val clean = newCat.trim()
                if (clean.isNotBlank()) {
                    onAddCustomCategory(clean)
                    category = clean
                }
            }
        )
    }

    if (showUnitSheet) {
        SearchablePickerSheet(
            title = "انتخاب واحد شمارش",
            subtitle = "${DateUtils.formatNumber(unitOptions.size)} واحد | قابلیت افزودن فوری",
            options = unitOptions.map { PickerOptionItem(id = it, title = it) },
            selectedId = selectedUnit,
            onSelect = { opt ->
                selectedUnit = opt.id
                userEditedUnit = true
            },
            onDismiss = { showUnitSheet = false },
            searchPlaceholder = "جستجو یا تایپ واحد شمارش جدید...",
            allowCustomEntryLabel = "افزودن فوری واحد شمارش",
            onCustomEntry = { newUnit ->
                val clean = newUnit.trim()
                if (clean.isNotBlank()) {
                    onAddConfigOption(BranchPresets.OPT_CONSUMABLE_UNIT, "ALL", clean)
                    selectedUnit = clean
                    userEditedUnit = true
                }
            }
        )
    }

    if (showSerialScanner) {
        CameraCodeScannerDialog(
            title = "اسکن بارکد شماره سریال",
            scanTarget = CameraScanTarget.SERIAL_NUMBER,
            initialMode = CameraScanMode.BARCODE,
            onCodeScanned = { code ->
                serialNumber = DateUtils.toEnglishDigits(code).trim().uppercase()
                showSerialScanner = false
            },
            onDismiss = { showSerialScanner = false }
        )
    }
}

@Composable
fun IssueConsumableDialog(
    consumable: ConsumableEntity,
    employees: List<EmployeeEntity>,
    assets: List<AssetEntity>,
    priorIssues: List<ConsumableIssueEntity>,
    onConfirm: (
        employee: EmployeeEntity,
        targetAsset: AssetEntity?,
        issuedAt: Long,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val isTransfer = consumable.currentEmployeeName.isNotBlank()
    val extras = LocalThemeExtras.current

    var selectedEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }
    var selectedAssetId by remember { mutableStateOf<Long?>(null) }
    var showAssetSheet by remember { mutableStateOf(false) }
    var showDateSheet by remember { mutableStateOf(false) }
    var daysOffset by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf("") }

    val issuedAt = remember(daysOffset) {
        System.currentTimeMillis() - (daysOffset * 24L * 60L * 60L * 1000L)
    }

    val suggestedAssets = remember(assets, consumable.category, selectedEmployee) {
        if (consumable.category == "کارتریج") {
            val printers = assets.filter { it.category == "چاپگر" || it.category == "فکس" }
            if (printers.isNotEmpty()) printers else assets
        } else {
            val empId = selectedEmployee?.id
            if (empId != null) {
                val empAssets = assets.filter { it.currentEmployeeId == empId }
                if (empAssets.isNotEmpty()) empAssets else assets
            } else {
                assets
            }
        }
    }

    val selectedAsset = remember(selectedAssetId, assets) {
        assets.find { it.id == selectedAssetId }
    }

    val lastIssueForEmployee = remember(selectedEmployee, priorIssues, consumable.category) {
        val emp = selectedEmployee ?: return@remember null
        priorIssues
            .filter {
                (it.employeeId != null && it.employeeId == emp.id) ||
                    it.employeeName.equals(emp.fullName, ignoreCase = true)
            }
            .firstOrNull { it.category == consumable.category || it.consumableId == consumable.id }
    }

    val dateOptions = remember {
        listOf(
            0 to "امروز",
            1 to "دیروز",
            2 to "۲ روز پیش",
            3 to "۳ روز پیش",
            7 to "۱ هفته پیش"
        )
    }

    val isSameHolder = selectedEmployee != null &&
        consumable.currentEmployeeId != null &&
        selectedEmployee?.id == consumable.currentEmployeeId

    ModernFullScreenModal(
        title = if (isTransfer) "جابجایی قطعه به همکار دیگر" else "تحویل قطعه مصرفی به همکار",
        subtitle = "${consumable.name} | ${consumable.serialNumber}",
        onDismissRequest = onDismiss,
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
                                val emp = selectedEmployee ?: return@Button
                                onConfirm(emp, selectedAsset, issuedAt, notes.trim())
                            },
                            enabled = selectedEmployee != null && !isSameHolder,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 46.dp)
                                .testTag("confirm_issue_consumable_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isTransfer) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTransfer) "ثبت جابجایی" else "ثبت تحویل",
                                fontWeight = FontWeight.Bold
                            )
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
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isTransfer) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extras.infoContainer,
                        border = BorderStroke(0.75.dp, extras.info.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = extras.info, modifier = Modifier.size(17.dp))
                            Text(
                                text = "تحویل‌گیرنده فعلی: ${consumable.currentEmployeeName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = extras.info
                            )
                        }
                    }
                }
            }

            // Card 1: Recipient & Linked Asset
            item {
                CompactFormCard(
                    title = "تحویل‌گیرنده و تجهیز مرتبط",
                    icon = Icons.Rounded.Person
                ) {
                    CompactFieldLabel(text = "انتخاب همکار تحویل‌گیرنده", required = true)
                    if (employees.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extras.warningContainer,
                            border = BorderStroke(0.75.dp, extras.warning),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "هیچ همکاری در این شعبه ثبت نشده است. لطفاً ابتدا از بخش پرسنل، همکاران شعبه را تعریف کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.warning,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        SearchableEmployeePicker(
                            employees = employees,
                            selectedEmployeeId = selectedEmployee?.id,
                            selectedEmployeeName = selectedEmployee?.fullName.orEmpty(),
                            allowStorageOption = false,
                            storageOptionLabel = "انتخاب همکار از لیست پرسنل شعبه",
                            onEmployeeSelected = { emp -> selectedEmployee = emp }
                        )
                    }

                    if (isSameHolder) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extras.warningContainer,
                            border = BorderStroke(0.75.dp, extras.warning),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "این سریال هم‌اکنون در اختیار همین همکار است. برای جابجایی، همکار دیگری را انتخاب کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.warning,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (lastIssueForEmployee != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extras.warningContainer,
                            border = BorderStroke(0.75.dp, extras.warning.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = extras.warning, modifier = Modifier.size(17.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "آخرین دریافت ${lastIssueForEmployee.category} توسط این همکار:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = extras.warning
                                    )
                                    Text(
                                        text = "${lastIssueForEmployee.consumableName} در تاریخ ${DateUtils.formatShamsiDate(lastIssueForEmployee.issuedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (suggestedAssets.isNotEmpty()) {
                        val linkedTitle = selectedAsset?.let { a ->
                            val title = listOf(a.brand, a.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { a.category }
                            "$title | ${a.assetCode}"
                        }.orEmpty()
                        CompactPickerField(
                            value = linkedTitle,
                            placeholder = "بدون اتصال به تجهیز (اختیاری)",
                            onClick = { showAssetSheet = true },
                            label = if (consumable.category == "کارتریج") "چاپگر مرتبط" else "تجهیز مرتبط",
                            leadingIcon = if (consumable.category == "کارتریج") Icons.Rounded.Print else Icons.Rounded.Devices,
                            leadingTint = MaterialTheme.colorScheme.secondary,
                            isHighlighted = selectedAsset != null
                        )
                    }
                }
            }

            // Card 2: Shamsi Date & Notes
            item {
                CompactFormCard(
                    title = "تاریخ تحویل و توضیحات",
                    icon = Icons.Rounded.History,
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = DateUtils.formatShamsiDate(issuedAt),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                ) {
                    CompactPickerField(
                        value = "${dateOptions.find { it.first == daysOffset }?.second ?: "امروز"} | ${DateUtils.formatShamsiDate(issuedAt)}",
                        placeholder = "انتخاب تاریخ تحویل",
                        onClick = { showDateSheet = true },
                        label = "تاریخ تحویل",
                        leadingIcon = Icons.Rounded.History,
                        leadingTint = MaterialTheme.colorScheme.primary,
                        isHighlighted = true,
                        testTagName = "issue_consumable_date_picker"
                    )

                    CompactTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "توضیحات تحویل",
                        placeholder = "یادداشت تحویل یا علت تعویض...",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3
                    )
                }
            }
        }
    }

    if (showDateSheet) {
        SearchablePickerSheet(
            title = "انتخاب تاریخ تحویل",
            options = dateOptions.map { (offset, label) ->
                val ts = System.currentTimeMillis() - (offset * 24L * 60L * 60L * 1000L)
                PickerOptionItem(
                    id = offset.toString(),
                    title = label,
                    subtitle = DateUtils.formatShamsiDate(ts)
                )
            },
            selectedId = daysOffset.toString(),
            onSelect = { opt -> daysOffset = opt.id.toIntOrNull() ?: 0 },
            onDismiss = { showDateSheet = false }
        )
    }

    if (showAssetSheet) {
        SearchablePickerSheet(
            title = if (consumable.category == "کارتریج") "انتخاب چاپگر مرتبط" else "انتخاب تجهیز مرتبط",
            subtitle = "${DateUtils.formatNumber(suggestedAssets.size)} تجهیز قابل انتخاب",
            options = suggestedAssets.map { a ->
                val title = listOf(a.brand, a.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { a.category }
                PickerOptionItem(
                    id = a.id.toString(),
                    title = "$title | ${a.assetCode}",
                    subtitle = listOfNotNull(
                        a.currentEmployeeName.takeIf { it.isNotBlank() },
                        a.currentLocationName.takeIf { it.isNotBlank() }
                    ).joinToString(" | ").ifBlank { null },
                    badge = a.category
                )
            },
            selectedId = selectedAssetId?.toString(),
            clearOptionLabel = "بدون اتصال به تجهیز",
            onClearSelect = { selectedAssetId = null },
            onSelect = { opt -> selectedAssetId = opt.id.toLongOrNull() },
            onDismiss = { showAssetSheet = false },
            searchPlaceholder = "جستجو کد اموال، برند یا همکار..."
        )
    }
}
