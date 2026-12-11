package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.LocationEntity
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactPickerField
import com.example.ui.components.CompactSegmentedToggle
import com.example.ui.components.CompactTextField
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchablePickerSheet
import com.example.ui.theme.LocalThemeExtras
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun LocationDialog(
    initialLocation: LocationEntity,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val isNew = initialLocation.id == 0L
    val extras = LocalThemeExtras.current

    var name by remember { mutableStateOf(initialLocation.name) }
    var floor by remember { mutableStateOf(initialLocation.floor.ifBlank { "همکف" }) }
    var building by remember { mutableStateOf(initialLocation.building.ifBlank { "ساختمان مرکزی" }) }
    var roomCode by remember { mutableStateOf(initialLocation.roomCode) }
    var locationType by remember {
        mutableStateOf(
            initialLocation.locationType.ifBlank {
                BranchPresets.inferLocationType(initialLocation.name, initialLocation.isStorage)
            }
        )
    }

    var showFloorSheet by remember { mutableStateOf(false) }
    var showBuildingSheet by remember { mutableStateOf(false) }

    val floorOptions = remember(allLocations, floor) {
        (BranchPresets.commonFloors +
            allLocations.mapNotNull { it.floor.trim().takeIf { f -> f.isNotBlank() } } +
            listOf(floor.trim()).filter { it.isNotBlank() }).distinct()
    }
    val buildingOptions = remember(allLocations, building) {
        (BranchPresets.commonBuildings +
            allLocations.mapNotNull { it.building.trim().takeIf { b -> b.isNotBlank() } } +
            listOf(building.trim()).filter { it.isNotBlank() }).distinct()
    }

    ModernFullScreenModal(
        title = if (isNew) "ثبت واحد / اتاق جدید" else "ویرایش مشخصات واحد",
        subtitle = activeBranch?.let { BranchPresets.formatBranchTitle(it.branchName) },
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
                                if (name.isNotBlank()) {
                                    viewModel.saveLocation(
                                        initialLocation.copy(
                                            branchId = activeBranch?.id ?: initialLocation.branchId,
                                            name = name.trim(),
                                            floor = floor.trim().ifBlank { "همکف" },
                                            building = building.trim().ifBlank { "ساختمان مرکزی" },
                                            roomCode = roomCode.trim(),
                                            isStorage = locationType == "storage",
                                            locationType = locationType
                                        )
                                    )
                                }
                            },
                            enabled = name.isNotBlank(),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 46.dp)
                                .testTag("save_location_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isNew) "ثبت واحد" else "ذخیره تغییرات", fontWeight = FontWeight.Bold)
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
            item {
                CompactFormCard(
                    title = "مشخصات واحد و موقعیت",
                    icon = Icons.Rounded.MeetingRoom
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = "نام واحد یا اتاق",
                            required = true,
                            placeholder = "وصول حق بیمه، اتاق سرور...",
                            inputTestTag = "location_name_input",
                            modifier = Modifier.weight(1.7f)
                        )
                        CompactTextField(
                            value = roomCode,
                            onValueChange = { roomCode = DateUtils.toEnglishDigits(it) },
                            label = "شماره اتاق",
                            placeholder = "102",
                            isLtr = true,
                            isMonospace = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    CompactPickerField(
                        value = floor,
                        placeholder = "انتخاب طبقه",
                        onClick = { showFloorSheet = true },
                        label = "طبقه",
                        leadingIcon = Icons.Rounded.MeetingRoom,
                        leadingTint = MaterialTheme.colorScheme.primary,
                        isHighlighted = floor.isNotBlank(),
                        testTagName = "location_floor_picker"
                    )

                    CompactPickerField(
                        value = building,
                        placeholder = "انتخاب ساختمان",
                        onClick = { showBuildingSheet = true },
                        label = "ساختمان",
                        leadingIcon = Icons.Rounded.AccountBalance,
                        leadingTint = MaterialTheme.colorScheme.secondary,
                        isHighlighted = building.isNotBlank(),
                        testTagName = "location_building_picker"
                    )
                }
            }

            item {
                CompactFormCard(
                    title = "نوع کاربری مکان",
                    icon = Icons.Rounded.Warehouse
                ) {
                    CompactSegmentedToggle(
                        options = listOf(
                            "personnel" to "واحد پرسنلی",
                            "technical" to "اتاق فنی",
                            "storage" to "انبار"
                        ),
                        selectedKey = locationType,
                        onSelect = { locationType = it },
                        selectedColors = mapOf(
                            "personnel" to MaterialTheme.colorScheme.secondary,
                            "technical" to extras.warning,
                            "storage" to extras.info
                        ),
                        testTagPrefix = "location_type_"
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.65.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (locationType) {
                                "storage" -> "تجهیزات مستقر در انبار به‌عنوان موجودی آماده تحویل محاسبه شده و به نود شبکه متصل نمی‌شوند."
                                "technical" -> "اتاق فنی (مانند اتاق سرور یا رک) در لیست واحد پرسنل نمایش داده نمی‌شود ولی برای تجهیزات زیرساختی و نود شبکه قابل انتخاب است."
                                else -> "واحد اداری و پرسنلی شعبه؛ در فرم ثبت پرسنل، اکسل نمونه و استقرار اموال در دسترس است."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showFloorSheet) {
        SearchablePickerSheet(
            title = "انتخاب طبقه",
            subtitle = "${DateUtils.formatNumber(floorOptions.size)} گزینه | قابلیت افزودن فوری",
            options = floorOptions.map { PickerOptionItem(id = it, title = it) },
            selectedId = floor,
            onSelect = { floor = it.id },
            onDismiss = { showFloorSheet = false },
            searchPlaceholder = "جستجو یا تایپ نام طبقه جدید...",
            allowCustomEntryLabel = "افزودن فوری طبقه",
            onCustomEntry = { newFloor -> floor = newFloor.trim() }
        )
    }

    if (showBuildingSheet) {
        SearchablePickerSheet(
            title = "انتخاب ساختمان",
            subtitle = "${DateUtils.formatNumber(buildingOptions.size)} گزینه | قابلیت افزودن فوری",
            options = buildingOptions.map { PickerOptionItem(id = it, title = it) },
            selectedId = building,
            onSelect = { building = it.id },
            onDismiss = { showBuildingSheet = false },
            searchPlaceholder = "جستجو یا تایپ نام ساختمان جدید...",
            allowCustomEntryLabel = "افزودن فوری ساختمان",
            onCustomEntry = { newBuilding -> building = newBuilding.trim() }
        )
    }
}
