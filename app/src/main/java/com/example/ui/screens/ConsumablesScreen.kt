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
import com.example.data.local.entities.ConsumableEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun ConsumablesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val consumables by viewModel.allConsumables.collectAsState()
    val lowStockList by viewModel.lowStockConsumables.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()

    val consumableCategories = remember(allOptions) {
        val db = allOptions.filter { it.category == BranchPresets.OPT_CONSUMABLE_CAT }.map { it.optionValue }
        if (db.isNotEmpty()) db else BranchPresets.consumableCategories
    }
    val consumableUnits = remember(allOptions) {
        val db = allOptions.filter { it.category == BranchPresets.OPT_CONSUMABLE_UNIT }.map { it.optionValue }
        if (db.isNotEmpty()) db else BranchPresets.consumableUnits
    }

    var selectedCategory by remember { mutableStateOf("همه") }
    var editingConsumable by remember { mutableStateOf<ConsumableEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<ConsumableEntity?>(null) }

    val filtered = remember(consumables, selectedCategory) {
        when (selectedCategory) {
            "همه" -> consumables
            "کمبود موجودی" -> consumables.filter { it.quantity <= it.minThreshold }
            else -> consumables.filter { it.category == selectedCategory }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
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
                containerColor = BrandNavyPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_consumable")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("consumables_screen")
        ) {
            // Top Summary & Quick Preset Strip
            Surface(color = Color.White, shadowElevation = 2.dp) {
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
                        Column {
                            Text(
                                text = "انبار قطعات مصرفی و تونر",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandNavyPrimary
                            )
                            Text(
                                text = "${DateUtils.formatNumber(consumables.size)} قلم ثبت‌شده | ${DateUtils.formatNumber(lowStockList.size)} قلم زیر حداقل موجودی",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (lowStockList.isNotEmpty()) StatusWarning else LightOnSurfaceVariant
                            )
                        }
                        if (consumables.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = { viewModel.exportConsumablesReport() },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اکسل", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // 1-Tap Quick Add Presets for Minimal Typing
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "افزودن سریع اقلام پرمصرف شعبه:",
                            style = MaterialTheme.typography.labelSmall,
                            color = LightOnSurfaceVariant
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
                                    selectedContainerColor = if (cat == "کمبود موجودی") StatusWarning else BrandNavyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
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
                            tint = LightOutline,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "انبار قطعات مصرفی خالی است",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "از نوار «افزودن سریع» بالا برای ثبت کارتریج، پچ‌کورد، باتری UPS و رم بدون نیاز به تایپ استفاده کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LightOnSurfaceVariant
                        )
                    }
                }
            } else if (isTablet) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 88.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        ConsumableCard(
                            item = item,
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
                    items(filtered, key = { it.id }) { item ->
                        ConsumableCard(
                            item = item,
                            onIncrement = { viewModel.adjustConsumableStock(item, +1) },
                            onDecrement = { viewModel.adjustConsumableStock(item, -1) },
                            onEdit = { editingConsumable = item },
                            onDelete = { itemToDelete = item }
                        )
                    }
                }
            }
        }
    }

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
}

@Composable
private fun ConsumableCard(
    item: ConsumableEntity,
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
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, if (isLow) statusColor.copy(alpha = 0.45f) else CardBorderStroke)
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
                        color = LightOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(item.category)
                            if (item.compatibleModel.isNotBlank()) append(" | ${item.compatibleModel}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LightOnSurfaceVariant,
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

            // Instant 1-Tap Stock Stepper Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LightSurfaceContainerLow)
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
                        text = "حداقل مجاز: ${DateUtils.formatNumber(item.minThreshold)} ${item.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LightOnSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = onDecrement,
                        enabled = item.quantity > 0,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "کاهش موجودی")
                    }
                    FilledIconButton(
                        onClick = onIncrement,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = BrandTealSecondary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "افزایش موجودی")
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش", tint = BrandNavyPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = StatusError, modifier = Modifier.size(18.dp))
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
            colors = CardDefaults.cardColors(containerColor = Color.White)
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
                        color = BrandNavyPrimary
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
                            label = { Text("نقطه هشدار") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                item {
                    // Fixed Screenshot 4 bug: LazyRow prevents vertical letter wrapping on "کارتریج"!
                    Text("واحد شمارش:", style = MaterialTheme.typography.labelMedium, color = LightOnSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(units) { u ->
                            FilterChip(
                                selected = unit == u,
                                onClick = { unit = u },
                                label = { Text(u, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandNavyPrimary,
                                    selectedLabelColor = Color.White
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
                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
                        ) {
                            Text("ذخیره", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
