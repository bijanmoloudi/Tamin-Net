package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.EmployeeEntity
import com.example.data.local.entities.LocationEntity
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactPickerField
import com.example.ui.components.CompactTextField
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchablePickerSheet
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun EmployeeDialog(
    initialEmployee: EmployeeEntity,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()

    val jobRoles = remember(allOptions) {
        val dbRoles = allOptions
            .filter { it.category == BranchPresets.OPT_JOB_ROLE }
            .map { it.optionValue }
            .distinctBy { it.trim().lowercase() }
        if (dbRoles.isNotEmpty()) dbRoles else BranchPresets.commonJobRoles
    }

    val isNew = initialEmployee.id == 0L

    var fullName by remember { mutableStateOf(initialEmployee.fullName) }
    var personnelNumber by remember { mutableStateOf(initialEmployee.personnelNumber) }
    var nationalCode by remember { mutableStateOf(initialEmployee.nationalCode) }
    val personnelLocations = remember(allLocations, initialEmployee.defaultLocation) {
        val currentUnit = initialEmployee.defaultLocation.trim()
        allLocations.filter { loc ->
            !BranchPresets.isNonPersonnelLocation(loc) ||
                (currentUnit.isNotBlank() && loc.name.trim().equals(currentUnit, ignoreCase = true))
        }
    }

    var defaultLocation by remember {
        mutableStateOf(
            initialEmployee.defaultLocation.ifBlank {
                personnelLocations.firstOrNull()?.name ?: "اداری و دبیرخانه"
            }
        )
    }
    var showUnitSheet by remember { mutableStateOf(false) }

    var roleTitle by remember {
        mutableStateOf(initialEmployee.roleTitle.ifBlank { jobRoles.firstOrNull() ?: "کارشناس اداری" })
    }
    var extensionNumber by remember { mutableStateOf(initialEmployee.extensionNumber) }
    var phoneNumber by remember { mutableStateOf(initialEmployee.phoneNumber) }

    val unitSuggestedRoles = remember(defaultLocation, allOptions) {
        BranchPresets.suggestedRolesForUnit(defaultLocation, allOptions)
    }
    val prioritizedRoles = remember(unitSuggestedRoles, jobRoles) {
        val rest = jobRoles.filter { r -> unitSuggestedRoles.none { it.equals(r, ignoreCase = true) } }
        (unitSuggestedRoles + rest).distinctBy { it.trim().lowercase() }
    }

    ModernFullScreenModal(
        title = if (isNew) "ثبت همکار جدید" else "ویرایش مشخصات همکار",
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
                                if (fullName.isNotBlank()) {
                                    val cleanRole = roleTitle.trim().ifBlank { "کارشناس اداری" }
                                    val cleanUnit = defaultLocation.trim().ifBlank { "اداری و دبیرخانه" }
                                    val branchId = activeBranch?.id ?: initialEmployee.branchId
                                    if (allLocations.none { it.name.trim().equals(cleanUnit, ignoreCase = true) } && branchId > 0L) {
                                        viewModel.saveLocation(
                                            LocationEntity(
                                                branchId = branchId,
                                                name = cleanUnit,
                                                floor = "همکف",
                                                building = "ساختمان مرکزی"
                                            )
                                        )
                                    }
                                    if (jobRoles.none { it.equals(cleanRole, ignoreCase = true) }) {
                                        val inferredCategory = BranchPresets.inferJobRoleCategoryFromTitle(cleanRole)
                                        viewModel.addConfigOption(BranchPresets.OPT_JOB_ROLE, inferredCategory, cleanRole)
                                    }
                                    viewModel.saveEmployee(
                                        initialEmployee.copy(
                                            branchId = branchId,
                                            fullName = fullName.trim(),
                                            personnelNumber = personnelNumber.trim(),
                                            nationalCode = nationalCode.trim(),
                                            defaultLocation = cleanUnit,
                                            roleTitle = cleanRole,
                                            extensionNumber = extensionNumber.trim(),
                                            phoneNumber = phoneNumber.trim()
                                        )
                                    )
                                }
                            },
                            enabled = fullName.isNotBlank(),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 46.dp)
                                .testTag("save_employee_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isNew) "ثبت همکار" else "ذخیره تغییرات", fontWeight = FontWeight.Bold)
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
            // Card 1: Personal Identity & Contact
            item {
                CompactFormCard(
                    title = "مشخصات فردی و تماس",
                    icon = Icons.Rounded.Person
                ) {
                    CompactTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = "نام و نام خانوادگی",
                        required = true,
                        placeholder = "علی رضایی",
                        inputTestTag = "employee_name_input"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactTextField(
                            value = personnelNumber,
                            onValueChange = { personnelNumber = DateUtils.toEnglishDigits(it) },
                            label = "کد پرسنلی",
                            placeholder = "365123",
                            isLtr = true,
                            isMonospace = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        CompactTextField(
                            value = extensionNumber,
                            onValueChange = { extensionNumber = DateUtils.toEnglishDigits(it) },
                            label = "داخلی تلفن",
                            placeholder = "104",
                            isLtr = true,
                            isMonospace = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = DateUtils.toEnglishDigits(it) },
                            label = "تلفن همراه",
                            placeholder = "09131510000",
                            isLtr = true,
                            isMonospace = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f)
                        )
                        CompactTextField(
                            value = nationalCode,
                            onValueChange = { nationalCode = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() }.take(10) },
                            label = "کد ملی",
                            placeholder = "4430000001",
                            isLtr = true,
                            isMonospace = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Card 2: Unit & Organizational Role (Unified Searchable Lists with Instant Quick-Add)
            item {
                val suggestedBadges = remember(unitSuggestedRoles) {
                    unitSuggestedRoles.associateWith { "پیشنهادی" }
                }
                CompactFormCard(
                    title = "واحد محل خدمت و سمت",
                    icon = Icons.Rounded.MeetingRoom
                ) {
                    CompactPickerField(
                        value = defaultLocation,
                        placeholder = "انتخاب یا ایجاد واحد محل خدمت",
                        onClick = { showUnitSheet = true },
                        label = "واحد محل خدمت",
                        required = true,
                        leadingIcon = Icons.Rounded.MeetingRoom,
                        leadingTint = MaterialTheme.colorScheme.secondary,
                        isHighlighted = defaultLocation.isNotBlank(),
                        testTagName = "employee_unit_input"
                    )

                    CompactAutocompleteField(
                        value = roleTitle,
                        onValueChange = { roleTitle = it },
                        suggestions = prioritizedRoles,
                        badgeBySuggestion = suggestedBadges,
                        label = "سمت سازمانی",
                        placeholder = "کارشناس اداری",
                        sheetTitle = "انتخاب سمت سازمانی",
                        allowQuickAddLabel = "افزودن فوری سمت",
                        onQuickAddOption = { newRole ->
                            if (jobRoles.none { it.equals(newRole, ignoreCase = true) }) {
                                val inferredCategory = BranchPresets.inferJobRoleCategoryFromTitle(newRole)
                                viewModel.addConfigOption(BranchPresets.OPT_JOB_ROLE, inferredCategory, newRole)
                            }
                        },
                        inputTestTag = "employee_role_input"
                    )
                }
            }
        }
    }

    if (showUnitSheet) {
        SearchablePickerSheet(
            title = "انتخاب واحد محل خدمت",
            subtitle = "${DateUtils.formatNumber(personnelLocations.size)} واحد پرسنلی",
            options = personnelLocations.map { loc ->
                PickerOptionItem(
                    id = loc.name,
                    title = loc.name,
                    subtitle = listOfNotNull(
                        loc.floor.takeIf { it.isNotBlank() },
                        loc.building.takeIf { it.isNotBlank() }
                    ).joinToString(" | ").ifBlank { null }
                )
            },
            selectedId = defaultLocation.takeIf { it.isNotBlank() },
            onSelect = { opt -> defaultLocation = opt.title },
            onDismiss = { showUnitSheet = false },
            searchPlaceholder = "جستجو یا تایپ نام واحد جدید...",
            allowCustomEntryLabel = "ایجاد سریع واحد",
            onCustomEntry = { newUnitName ->
                defaultLocation = newUnitName
                val branchId = activeBranch?.id ?: initialEmployee.branchId
                if (branchId > 0L && allLocations.none { it.name.trim().equals(newUnitName, ignoreCase = true) }) {
                    viewModel.saveLocation(
                        LocationEntity(
                            branchId = branchId,
                            name = newUnitName,
                            floor = "همکف",
                            building = "ساختمان مرکزی"
                        )
                    )
                }
            }
        )
    }
}
