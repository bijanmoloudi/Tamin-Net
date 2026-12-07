package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.ConfigOptionEntity
import com.example.data.local.entities.LocationEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@Composable
fun LocationsScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()

    // #1: Segmented tab between Units/Rooms and Organizational Job Roles
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = واحدها و اتاق‌ها | 1 = سمت‌های سازمانی

    var locationToDelete by remember { mutableStateOf<LocationEntity?>(null) }
    var showSeedUnitsConfirm by remember { mutableStateOf(false) }

    // Job roles CRUD state
    var showAddRoleDialog by remember { mutableStateOf(false) }
    var roleToEdit by remember { mutableStateOf<ConfigOptionEntity?>(null) }
    var roleToDelete by remember { mutableStateOf<ConfigOptionEntity?>(null) }
    var showResetRolesConfirm by remember { mutableStateOf(false) }

    val jobRoles = remember(allOptions) {
        allOptions
            .filter { it.category == BranchPresets.OPT_JOB_ROLE }
            .distinctBy { it.optionValue.trim().lowercase() }
    }

    val assetCountByLocation = remember(allAssets) {
        allAssets.groupingBy { it.currentLocationName }.eachCount()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (activeSubTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = {
                        viewModel.showAddLocationDialog.value = LocationEntity(
                            branchId = activeBranch?.id ?: 0L,
                            name = "",
                            floor = "همکف"
                        )
                    },
                    icon = { Icon(Icons.Rounded.AddBusiness, contentDescription = "افزودن واحد") },
                    text = { Text("واحد جدید") },
                    containerColor = BrandNavyPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_location")
                )
            } else {
                ExtendedFloatingActionButton(
                    onClick = { showAddRoleDialog = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = "افزودن سمت سازمانی") },
                    text = { Text("سمت جدید") },
                    containerColor = BrandTealSecondary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_job_role")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("locations_screen")
        ) {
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
                                text = if (activeSubTab == 0) {
                                    "واحدها و اتاق‌های ${BranchPresets.formatBranchTitle(activeBranch?.branchName)}"
                                } else {
                                    "سمت‌های سازمانی پرسنل"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activeSubTab == 0) {
                                    "${DateUtils.formatNumber(allLocations.size)} واحد ثبت‌شده | پیش‌فرض طبقه همکف"
                                } else {
                                    "${DateUtils.formatNumber(jobRoles.size)} سمت سازمانی قابل انتخاب در فرم پرسنل"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (activeSubTab == 0) {
                            FilledTonalButton(
                                onClick = { showSeedUnitsConfirm = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("seed_standard_units_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("واحدهای استاندارد", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = { showResetRolesConfirm = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = StatusWarning.copy(alpha = 0.16f),
                                    contentColor = StatusWarning
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("reset_job_roles_btn")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بازگردانی دیفالت", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // 2-Tab Selector (#1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            "واحدها و اتاق‌ها (${DateUtils.formatNumber(allLocations.size)})",
                            "سمت‌های سازمانی (${DateUtils.formatNumber(jobRoles.size)})"
                        )
                        tabs.forEachIndexed { idx, label ->
                            val selected = activeSubTab == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeSubTab = idx }
                                    .testTag(if (idx == 0) "tab_units_rooms" else "tab_job_roles")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeSubTab == 0) {
                if (allLocations.isEmpty()) {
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
                                imageVector = Icons.Rounded.MeetingRoom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "هنوز واحدی برای این شعبه ثبت نشده است",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "می‌توانید با یک لمس ۱۶ واحد استاندارد شعب تأمین اجتماعی را با طبقه پیش‌فرض همکف اضافه کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showSeedUnitsConfirm = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("افزودن خودکار ۱۶ واحد استاندارد تأمین اجتماعی")
                            }
                        }
                    }
                } else if (isTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 310.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(allLocations, key = { it.id }) { loc ->
                            LocationCard(
                                location = loc,
                                assetCount = assetCountByLocation[loc.name] ?: 0,
                                onViewAssets = {
                                    viewModel.setLocationFilter(loc.name)
                                    viewModel.setStatusFilter("همه")
                                    viewModel.setCategoryFilter("همه")
                                    viewModel.navigateTo(ScreenTab.AssetCatalog)
                                },
                                onEdit = { viewModel.showAddLocationDialog.value = loc },
                                onDelete = { locationToDelete = loc }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(allLocations, key = { it.id }) { loc ->
                            LocationCard(
                                location = loc,
                                assetCount = assetCountByLocation[loc.name] ?: 0,
                                onViewAssets = {
                                    viewModel.setLocationFilter(loc.name)
                                    viewModel.setStatusFilter("همه")
                                    viewModel.setCategoryFilter("همه")
                                    viewModel.navigateTo(ScreenTab.AssetCatalog)
                                },
                                onEdit = { viewModel.showAddLocationDialog.value = loc },
                                onDelete = { locationToDelete = loc }
                            )
                        }
                    }
                }
            } else {
                // Job Roles Tab grouped by itemGroup category (with title-matching fallback for legacy "ALL")
                val groupedRoles = remember(jobRoles) {
                    val byCategory = jobRoles.groupBy { opt ->
                        BranchPresets.resolveJobRoleCategory(opt.itemGroup, opt.optionValue)
                    }
                    val ordered = mutableListOf<Pair<String, List<ConfigOptionEntity>>>()
                    BranchPresets.jobRoleCategories.forEach { cat ->
                        val itemsInCat = byCategory[cat]
                        if (!itemsInCat.isNullOrEmpty()) {
                            ordered.add(cat to itemsInCat)
                        }
                    }
                    byCategory.forEach { (cat, itemsInCat) ->
                        if (cat !in BranchPresets.jobRoleCategories && itemsInCat.isNotEmpty()) {
                            ordered.add(cat to itemsInCat)
                        }
                    }
                    ordered
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isTablet) 24.dp else 16.dp,
                        end = if (isTablet) 24.dp else 16.dp,
                        top = 14.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groupedRoles.forEach { (groupTitle, rolesInGroup) ->
                        item(key = "header_$groupTitle") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = groupTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = "${DateUtils.formatNumber(rolesInGroup.size)} سمت",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        items(rolesInGroup, key = { it.id }) { role ->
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
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Badge,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = role.optionValue,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { roleToEdit = role }, modifier = Modifier.size(38.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش سمت", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { roleToDelete = role }, modifier = Modifier.size(38.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف سمت", tint = StatusError, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmations (#3)
    locationToDelete?.let { loc ->
        ConfirmActionDialog(
            title = "حذف واحد / اتاق",
            message = "آیا از حذف واحد «${loc.name}» از فهرست اتاق‌های این شعبه اطمینان دارید؟",
            confirmText = "بله، حذف واحد",
            isDestructive = true,
            onConfirm = { viewModel.deleteLocation(loc) },
            onDismiss = { locationToDelete = null }
        )
    }

    if (showSeedUnitsConfirm) {
        ConfirmActionDialog(
            title = "افزودن واحدهای استاندارد تأمین اجتماعی",
            message = "۱۶ واحد استاندارد شعب تأمین اجتماعی با طبقه پیش‌فرض همکف به فهرست این شعبه اضافه خواهد شد. واحدهای تکراری مجدد ساخته نمی‌شوند. ادامه می‌دهید؟",
            confirmText = "تأیید و افزودن",
            isDestructive = false,
            onConfirm = { viewModel.seedStandardUnitsForActiveBranch() },
            onDismiss = { showSeedUnitsConfirm = false }
        )
    }

    if (showAddRoleDialog) {
        JobRoleInputDialog(
            title = "افزودن سمت سازمانی جدید",
            initialTitle = "",
            initialCategory = BranchPresets.jobRoleCategories.first(),
            onDismiss = { showAddRoleDialog = false },
            onSave = { roleTitle, roleCategory ->
                viewModel.addConfigOption(BranchPresets.OPT_JOB_ROLE, roleCategory, roleTitle)
                showAddRoleDialog = false
            }
        )
    }

    roleToEdit?.let { role ->
        JobRoleInputDialog(
            title = "ویرایش سمت سازمانی",
            initialTitle = role.optionValue,
            initialCategory = BranchPresets.resolveJobRoleCategory(role.itemGroup, role.optionValue),
            onDismiss = { roleToEdit = null },
            onSave = { roleTitle, roleCategory ->
                viewModel.updateConfigOption(role, roleTitle, newGroup = roleCategory)
                roleToEdit = null
            }
        )
    }

    roleToDelete?.let { role ->
        ConfirmActionDialog(
            title = "حذف سمت سازمانی",
            message = "آیا از حذف سمت «${role.optionValue}» از لیست انتخاب سریع پرسنل اطمینان دارید؟",
            confirmText = "بله، حذف سمت",
            isDestructive = true,
            onConfirm = { viewModel.deleteConfigOption(role) },
            onDismiss = { roleToDelete = null }
        )
    }

    if (showResetRolesConfirm) {
        ConfirmActionDialog(
            title = "بازگردانی سمت‌های سازمانی به حالت استاندارد",
            message = "لیست سمت‌های سازمانی به مقادیر پیش‌فرض تأمین اجتماعی بازگردانده می‌شود. آیا مطمئن هستید؟",
            confirmText = "بازگردانی دیفالت",
            isDestructive = true,
            onConfirm = { viewModel.resetPresetsToDefault(BranchPresets.OPT_JOB_ROLE) },
            onDismiss = { showResetRolesConfirm = false }
        )
    }
}

@Composable
private fun LocationCard(
    location: LocationEntity,
    assetCount: Int,
    onViewAssets: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onViewAssets),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (location.isStorage) StatusInfo.copy(alpha = 0.14f) else StatusSuccess.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (location.isStorage) Icons.Rounded.Warehouse else Icons.Rounded.MeetingRoom,
                    contentDescription = null,
                    tint = if (location.isStorage) StatusInfo else BrandTealSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = location.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildList {
                        add(location.floor)
                        add(location.building)
                        if (location.roomCode.isNotBlank()) add("اتاق ${DateUtils.toPersianDigits(location.roomCode)}")
                    }.joinToString(" | "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Text(
                    text = "${DateUtils.formatNumber(assetCount)} تجهیز",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "ویرایش واحد", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف واحد", tint = StatusError, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JobRoleInputDialog(
    title: String,
    initialTitle: String,
    initialCategory: String,
    onDismiss: () -> Unit,
    onSave: (roleTitle: String, roleCategory: String) -> Unit
) {
    var roleTitle by remember(initialTitle) { mutableStateOf(initialTitle) }
    var selectedCategory by remember(initialCategory) {
        mutableStateOf(
            if (initialCategory in BranchPresets.jobRoleCategories) initialCategory
            else BranchPresets.jobRoleCategories.last()
        )
    }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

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

                ExposedDropdownMenuBox(
                    expanded = categoryDropdownExpanded,
                    onExpandedChange = { categoryDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("دسته سمت") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("job_role_category_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false }
                    ) {
                        BranchPresets.jobRoleCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    label = { RequiredFieldLabel("عنوان سمت سازمانی") },
                    placeholder = { Text("مثلاً: کارشناس فناوری اطلاعات") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_option_input")
                )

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
                            if (roleTitle.isNotBlank()) {
                                onSave(roleTitle.trim(), selectedCategory)
                            }
                        },
                        enabled = roleTitle.isNotBlank(),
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
