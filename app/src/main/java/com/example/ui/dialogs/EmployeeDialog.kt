package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.EmployeeEntity
import com.example.data.local.entities.LocationEntity
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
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
    var defaultLocation by remember {
        mutableStateOf(
            initialEmployee.defaultLocation.ifBlank {
                allLocations.firstOrNull { !it.isStorage }?.name ?: "اداری و دبیرخانه"
            }
        )
    }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    var roleTitle by remember {
        mutableStateOf(initialEmployee.roleTitle.ifBlank { jobRoles.firstOrNull() ?: "کارشناس اداری" })
    }
    var extensionNumber by remember { mutableStateOf(initialEmployee.extensionNumber) }
    var phoneNumber by remember { mutableStateOf(initialEmployee.phoneNumber) }

    val nonStorageLocations = remember(allLocations) {
        allLocations.filter { !it.isStorage }
    }
    val filteredLocations = remember(allLocations, defaultLocation) {
        val q = defaultLocation.trim()
        if (q.isBlank()) allLocations
        else allLocations.filter { it.name.contains(q, ignoreCase = true) }
    }
    val canQuickCreateUnit = remember(allLocations, defaultLocation) {
        val q = defaultLocation.trim()
        q.isNotBlank() && allLocations.none { it.name.trim().equals(q, ignoreCase = true) }
    }

    val unitSuggestedRoles = remember(defaultLocation, allOptions) {
        BranchPresets.suggestedRolesForUnit(defaultLocation, allOptions)
    }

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
                        .background(BrandNavyPrimary)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isNew) "ثبت همکار جدید در شعبه" else "ویرایش مشخصات همکار",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = activeBranch?.let { BranchPresets.formatBranchTitle(it.branchName) } ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandTealContainer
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { RequiredFieldLabel("نام و نام خانوادگی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employee_name_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = personnelNumber,
                                onValueChange = { personnelNumber = DateUtils.toEnglishDigits(it) },
                                label = { Text("کد پرسنلی") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = extensionNumber,
                                onValueChange = { extensionNumber = DateUtils.toEnglishDigits(it) },
                                label = { Text("داخلی تلفن") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    // Searchable Unit ComboBox with 1-Tap Quick-Create
                    item {
                        Text(
                            text = "واحد محل خدمت:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ExposedDropdownMenuBox(
                            expanded = unitDropdownExpanded,
                            onExpandedChange = { unitDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = defaultLocation,
                                onValueChange = {
                                    defaultLocation = it
                                    unitDropdownExpanded = true
                                },
                                label = { Text("جستجو یا تایپ نام واحد") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.MeetingRoom,
                                        contentDescription = null,
                                        tint = BrandTealSecondary
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitDropdownExpanded)
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryEditable)
                                    .fillMaxWidth()
                                    .testTag("employee_unit_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = unitDropdownExpanded && (filteredLocations.isNotEmpty() || canQuickCreateUnit),
                                onDismissRequest = { unitDropdownExpanded = false }
                            ) {
                                filteredLocations.take(12).forEach { loc ->
                                    DropdownMenuItem(
                                        text = { Text(loc.name) },
                                        onClick = {
                                            defaultLocation = loc.name
                                            unitDropdownExpanded = false
                                        }
                                    )
                                }
                                if (canQuickCreateUnit) {
                                    val newUnitName = defaultLocation.trim()
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = BrandTealSecondary
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = "ایجاد سریع واحد «$newUnitName»",
                                                color = BrandTealSecondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        onClick = {
                                            val branchId = activeBranch?.id ?: initialEmployee.branchId
                                            if (branchId > 0L) {
                                                viewModel.saveLocation(
                                                    LocationEntity(
                                                        branchId = branchId,
                                                        name = newUnitName,
                                                        floor = "همکف",
                                                        building = "ساختمان مرکزی"
                                                    )
                                                )
                                            }
                                            unitDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (canQuickCreateUnit) {
                            Spacer(modifier = Modifier.height(6.dp))
                            FilledTonalButton(
                                onClick = {
                                    val newUnitName = defaultLocation.trim()
                                    val branchId = activeBranch?.id ?: initialEmployee.branchId
                                    if (newUnitName.isNotBlank() && branchId > 0L) {
                                        viewModel.saveLocation(
                                            LocationEntity(
                                                branchId = branchId,
                                                name = newUnitName,
                                                floor = "همکف",
                                                building = "ساختمان مرکزی"
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("employee_quick_create_unit_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "افزودن سریع واحد «${defaultLocation.trim()}» به شعبه",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        if (nonStorageLocations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(nonStorageLocations) { loc ->
                                    FilterChip(
                                        selected = defaultLocation == loc.name,
                                        onClick = {
                                            defaultLocation = loc.name
                                            unitDropdownExpanded = false
                                        },
                                        label = { Text(loc.name, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Job Role with 1-Tap Unit-Based Suggestions
                    item {
                        Text(
                            text = "سمت سازمانی:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = roleTitle,
                            onValueChange = { roleTitle = it },
                            label = { Text("عنوان سمت") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employee_role_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (unitSuggestedRoles.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "پیشنهاد سریع برای «${defaultLocation.trim()}»:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandTealSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(unitSuggestedRoles) { suggestedRole ->
                                    FilterChip(
                                        selected = roleTitle == suggestedRole,
                                        onClick = { roleTitle = suggestedRole },
                                        label = { Text(suggestedRole, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("suggested_role_chip_$suggestedRole")
                                    )
                                }
                            }
                        }

                        val remainingRoles = remember(jobRoles, unitSuggestedRoles) {
                            jobRoles.filter { r -> unitSuggestedRoles.none { it.equals(r, ignoreCase = true) } }
                        }
                        if (remainingRoles.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(remainingRoles) { role ->
                                    FilterChip(
                                        selected = roleTitle == role,
                                        onClick = { roleTitle = role },
                                        label = { Text(role, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandNavyPrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = { phoneNumber = DateUtils.toEnglishDigits(it) },
                                label = { Text("تلفن همراه") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = nationalCode,
                                onValueChange = { nationalCode = DateUtils.toEnglishDigits(it) },
                                label = { Text("کد ملی") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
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
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("save_employee_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
                    ) {
                        Text(if (isNew) "ثبت همکار" else "ذخیره تغییرات")
                    }
                }
            }
        }
    }
}
