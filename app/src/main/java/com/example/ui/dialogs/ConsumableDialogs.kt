package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.ConfigOptionEntity
import com.example.data.local.entities.ConsumableEntity
import com.example.data.local.entities.ConsumableIssueEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils

/**
 * Add/Edit Serial-Tracked Consumable Dialog:
 * - Mouse / Keyboard: brand, connectionType (wired/wireless), serialNumber + camera barcode scanner.
 * - Cartridge: model, serialNumber + camera barcode scanner, multi-select compatible printers from defined options & assets.
 * - Custom user-added categories: name, serialNumber + camera barcode scanner.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsumableEditDialog(
    initialItem: ConsumableEntity,
    categories: List<String>,
    allOptions: List<ConfigOptionEntity>,
    allAssets: List<AssetEntity>,
    onSave: (ConsumableEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val isNew = initialItem.id == 0L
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
    var showCustomCategoryField by remember { mutableStateOf(false) }
    var customCategoryInput by remember { mutableStateOf("") }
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

    // Multi-select compatible printer & fax models for Cartridges (includes Canon MF4870dn)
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
    var printerFilterQuery by remember { mutableStateOf("") }
    var showSerialScanner by remember { mutableStateOf(false) }

    val effectiveCategory = remember(showCustomCategoryField, customCategoryInput, category) {
        if (showCustomCategoryField && customCategoryInput.trim().isNotBlank()) {
            customCategoryInput.trim()
        } else {
            category.trim()
        }
    }
    val isPeripheral = effectiveCategory == "ماوس" || effectiveCategory == "کیبورد"
    val isCartridge = effectiveCategory == "کارتریج"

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

    val filteredPrinterModels = remember(availablePrinterModels, printerFilterQuery) {
        val q = printerFilterQuery.trim()
        if (q.isEmpty()) availablePrinterModels
        else availablePrinterModels.filter { it.contains(q, ignoreCase = true) }
    }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.9f),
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
                    Text(
                        text = if (isNew) "ثبت کالای مصرفی سریال‌دار" else "ویرایش کالای مصرفی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "بستن",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Category selector + inline custom category option
                    item {
                        Text(
                            text = "نوع کالا:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(dedupedCategories) { cat ->
                                FilterChip(
                                    selected = !showCustomCategoryField && category == cat,
                                    onClick = {
                                        showCustomCategoryField = false
                                        category = cat
                                    },
                                    label = { Text(cat) },
                                    modifier = Modifier.testTag("consumable_cat_$cat"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = showCustomCategoryField,
                                    onClick = { showCustomCategoryField = !showCustomCategoryField },
                                    label = { Text("+ دسته جدید") },
                                    modifier = Modifier.testTag("consumable_cat_custom_btn"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandTealSecondary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        if (showCustomCategoryField) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customCategoryInput,
                                onValueChange = { customCategoryInput = it },
                                label = { RequiredFieldLabel("نام دسته جدید کالا") },
                                placeholder = { Text("مثلاً باتری UPS، کابل شبکه، پچ‌کورد...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("consumable_custom_cat_input")
                            )
                        }
                    }

                    // 2. Serial Number + Camera Barcode Scanner (Mandatory for tracking)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = serialNumber,
                                        onValueChange = {
                                            serialNumber = DateUtils.toEnglishDigits(it).trim().uppercase()
                                        },
                                        label = {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                RequiredFieldLabel("شماره سریال")
                                            }
                                        },
                                        textStyle = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Left
                                        ),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("consumable_serial_input")
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = { showSerialScanner = true },
                                    modifier = Modifier
                                        .size(54.dp)
                                        .testTag("consumable_scan_serial_btn"),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = BrandTealSecondary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCodeScanner,
                                        contentDescription = "اسکن بارکد سریال با دوربین"
                                    )
                                }
                            }
                        }
                    }

                    // 3. Category-specific fields
                    if (isPeripheral) {
                        item {
                            Text(
                                text = "برند:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(BranchPresets.peripheralBrands) { b ->
                                    FilterChip(
                                        selected = brand.equals(b, ignoreCase = true),
                                        onClick = { brand = b },
                                        label = { Text(b, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = brand,
                                onValueChange = { brand = it },
                                label = { RequiredFieldLabel("نام برند") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("consumable_brand_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = model,
                                onValueChange = { model = it },
                                label = { Text("مدل (اختیاری)") },
                                placeholder = { Text("مثلاً M185، K120، FK11...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("consumable_peripheral_model_input")
                            )
                        }

                        item {
                            Text(
                                text = "نوع اتصال:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BranchPresets.connectionTypes.forEach { conn ->
                                    val selected = connectionType == conn
                                    FilterChip(
                                        selected = selected,
                                        onClick = { connectionType = conn },
                                        label = { Text(conn, fontWeight = FontWeight.SemiBold) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (conn == "بی‌سیم") Icons.Rounded.Wifi else Icons.Rounded.Usb,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("consumable_conn_$conn"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }
                    } else if (isCartridge) {
                        item {
                            Text(
                                text = "مدل‌های پرتکرار کارتریج:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(cartridgeModelSuggestions) { suggested ->
                                    FilterChip(
                                        selected = model.equals(suggested, ignoreCase = true),
                                        onClick = {
                                            model = suggested
                                            val autoCompat = BranchPresets.compatiblePrintersForCartridge(suggested)
                                            if (autoCompat.isNotEmpty()) {
                                                selectedCompatiblePrinters = autoCompat.toSet()
                                            }
                                        },
                                        label = { Text(suggested, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = model,
                                onValueChange = { typed ->
                                    model = typed
                                    val autoCompat = BranchPresets.compatiblePrintersForCartridge(typed)
                                    if (autoCompat.isNotEmpty()) {
                                        selectedCompatiblePrinters = autoCompat.toSet()
                                    }
                                },
                                label = { RequiredFieldLabel("مدل کارتریج") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("consumable_model_input")
                            )
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "چاپگرهای سازگار:",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (selectedCompatiblePrinters.isNotEmpty()) {
                                        Text(
                                            text = "${DateUtils.formatNumber(selectedCompatiblePrinters.size)} مورد انتخاب‌شده",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BrandTealSecondary
                                        )
                                    }
                                }

                                if (availablePrinterModels.size > 6) {
                                    OutlinedTextField(
                                        value = printerFilterQuery,
                                        onValueChange = { printerFilterQuery = it },
                                        placeholder = { Text("فیلتر مدل چاپگر...") },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        trailingIcon = {
                                            if (printerFilterQuery.isNotEmpty()) {
                                                IconButton(onClick = { printerFilterQuery = "" }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (filteredPrinterModels.isEmpty()) {
                                    Text(
                                        text = "مدل چاپگری در تعاریف پایه یا اموال شعبه یافت نشد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        filteredPrinterModels.forEach { printerModel ->
                                            val isSelected = selectedCompatiblePrinters.any {
                                                it.equals(printerModel, ignoreCase = true)
                                            }
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedCompatiblePrinters = if (isSelected) {
                                                        selectedCompatiblePrinters.filterNot {
                                                            it.equals(printerModel, ignoreCase = true)
                                                        }.toSet()
                                                    } else {
                                                        selectedCompatiblePrinters + printerModel
                                                    }
                                                },
                                                leadingIcon = if (isSelected) {
                                                    {
                                                        Icon(
                                                            Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                label = {
                                                    Text(
                                                        text = printerModel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = BrandTealSecondary,
                                                    selectedLabelColor = Color.White,
                                                    selectedLeadingIconColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            OutlinedTextField(
                                value = customName,
                                onValueChange = { customName = it },
                                label = { RequiredFieldLabel("نام کالا") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("consumable_name_input")
                            )
                        }
                    }

                    // 4. Unit selector
                    item {
                        Text(
                            text = "واحد شمارش:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(unitOptions) { unit ->
                                FilterChip(
                                    selected = selectedUnit == unit,
                                    onClick = {
                                        selectedUnit = unit
                                        userEditedUnit = true
                                    },
                                    label = { Text(unit) },
                                    modifier = Modifier.testTag("consumable_unit_$unit"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }

                    // 5. Status selector (when not assigned — available on creation & edit)
                    if (initialItem.currentEmployeeName.isBlank()) {
                        item {
                            Text(
                                text = "وضعیت فعلی:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("موجود در انبار", "خراب / اسقاط").forEach { st ->
                                    FilterChip(
                                        selected = status == st,
                                        onClick = { status = st },
                                        label = { Text(st) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (st.contains("خراب")) StatusError else StatusSuccess,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 6. Notes
                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("توضیحات") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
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
                                        brand = if (isPeripheral) brand.trim() else "",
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
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("save_consumable_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(if (isNew) "ثبت کالا" else "ذخیره تغییرات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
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

/**
 * Strictly non-manual Colleague Issuance / Transfer Dialog for Serial-Tracked Consumables.
 * Recipient colleague MUST be selected from defined branch employees via SearchableEmployeePicker.
 */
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
    var selectedEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }
    var selectedAssetId by remember { mutableStateOf<Long?>(null) }
    var daysOffset by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf("") }

    val issuedAt = remember(daysOffset) {
        System.currentTimeMillis() - (daysOffset * 24L * 60L * 60L * 1000L)
    }

    // Prioritize printers & fax for cartridges, otherwise all active assets of selected employee first
    val suggestedAssets = remember(assets, consumable.category, selectedEmployee) {
        val base = if (consumable.category == "کارتریج") {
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
        base.take(25)
    }

    val selectedAsset = remember(selectedAssetId, assets) {
        assets.find { it.id == selectedAssetId }
    }

    // Prior delivery check for the selected colleague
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

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isTransfer) BrandTealSecondary else MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTransfer) "جابجایی قطعه به همکار دیگر" else "تحویل قطعه مصرفی به همکار",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${consumable.name} | ${consumable.serialNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.White)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (isTransfer) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusInfoContainer,
                                border = BorderStroke(1.dp, StatusInfo.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = StatusInfo)
                                    Text(
                                        text = "تحویل‌گیرنده فعلی: ${consumable.currentEmployeeName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusInfo
                                    )
                                }
                            }
                        }
                    }

                    // 1. Strict Employee Picker (NO manual input!)
                    item {
                        RequiredFieldLabel("انتخاب همکار تحویل‌گیرنده")
                        Spacer(modifier = Modifier.height(6.dp))
                        if (employees.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusWarningContainer,
                                border = BorderStroke(1.dp, StatusWarning),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "هیچ همکاری در این شعبه ثبت نشده است. لطفاً ابتدا از بخش پرسنل، همکاران شعبه را تعریف کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarning,
                                    modifier = Modifier.padding(12.dp)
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
                    }

                    if (isSameHolder) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusWarningContainer,
                                border = BorderStroke(1.dp, StatusWarning),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "این سریال هم‌اکنون در اختیار همین همکار است. برای جابجایی، همکار دیگری را انتخاب کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarning,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    // Prior history insight for the chosen colleague
                    if (lastIssueForEmployee != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusWarningContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = StatusWarning)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "آخرین دریافت ${lastIssueForEmployee.category} توسط این همکار:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusWarning
                                        )
                                        Text(
                                            text = "${lastIssueForEmployee.consumableName} در تاریخ ${DateUtils.formatShamsiDate(lastIssueForEmployee.issuedAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Linked Printer / Asset selector
                    if (suggestedAssets.isNotEmpty()) {
                        item {
                            Text(
                                text = if (consumable.category == "کارتریج") "چاپگر مرتبط:" else "تجهیز مرتبط:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedAssetId == null,
                                        onClick = { selectedAssetId = null },
                                        label = { Text("بدون اتصال") }
                                    )
                                }
                                items(suggestedAssets, key = { it.id }) { asset ->
                                    val title = listOf(asset.brand, asset.model)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" ")
                                        .ifBlank { asset.category }
                                    FilterChip(
                                        selected = selectedAssetId == asset.id,
                                        onClick = { selectedAssetId = asset.id },
                                        label = {
                                            Text(
                                                text = "$title | ${asset.assetCode}",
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

                    // 3. Shamsi Date selector
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تاریخ تحویل:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = DateUtils.formatShamsiDate(issuedAt),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(dateOptions) { (offset, label) ->
                                FilterChip(
                                    selected = daysOffset == offset,
                                    onClick = { daysOffset = offset },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }

                    // 4. Notes
                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("توضیحات تحویل") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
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
                            val emp = selectedEmployee ?: return@Button
                            onConfirm(emp, selectedAsset, issuedAt, notes.trim())
                        },
                        enabled = selectedEmployee != null && !isSameHolder,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_issue_consumable_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTransfer) BrandTealSecondary else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = if (isTransfer) "ثبت جابجایی" else "ثبت تحویل",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
