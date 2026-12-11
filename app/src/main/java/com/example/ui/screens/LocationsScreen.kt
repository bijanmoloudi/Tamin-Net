package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.ConfigOptionEntity
import com.example.data.local.entities.LocationEntity
import com.example.ui.components.CompactPickerField
import com.example.ui.components.CompactTextField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernBottomSheet
import com.example.ui.components.ModernCard
import com.example.ui.components.ModernEmptyState
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.ModernSegmentedControl
import com.example.ui.components.ModernSheetActionRow
import com.example.ui.components.PersianActionItem
import com.example.ui.components.PersianActionMenuButton
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchablePickerSheet
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationsScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val extras = LocalThemeExtras.current
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()

    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = واحدها و اتاق‌ها | 1 = سمت‌های سازمانی
    var showToolsSheet by remember { mutableStateOf(false) }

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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (activeSubTab == 0) {
                FloatingActionButton(
                    onClick = {
                        viewModel.showAddLocationDialog.value = LocationEntity(
                            branchId = activeBranch?.id ?: 0L,
                            name = "",
                            floor = "همکف"
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("fab_add_location")
                ) {
                    Icon(Icons.Rounded.AddBusiness, contentDescription = "افزودن واحد", modifier = Modifier.size(24.dp))
                }
            } else {
                FloatingActionButton(
                    onClick = { showAddRoleDialog = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("fab_add_job_role")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "افزودن سمت سازمانی", modifier = Modifier.size(26.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("locations_screen")
        ) {
            // Slim canvas-integrated controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTablet) 24.dp else 14.dp)
                    .padding(top = 6.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModernSegmentedControl(
                    options = listOf(
                        "واحدها (${DateUtils.formatNumber(allLocations.size)})",
                        "سمت‌ها (${DateUtils.formatNumber(jobRoles.size)})"
                    ),
                    selectedIndex = activeSubTab,
                    onSelect = { activeSubTab = it },
                    testTagPrefix = "locations_tab",
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    onClick = { showToolsSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("locations_tools_overflow_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "ابزارهای واحدها و سمت‌ها",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (activeSubTab == 0) {
                if (allLocations.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        ModernEmptyState(
                            icon = Icons.Rounded.MeetingRoom,
                            title = "هنوز واحدی ثبت نشده است",
                            subtitle = "با یک لمس ۱۶ واحد استاندارد شعب تأمین اجتماعی را با طبقه پیش‌فرض همکف اضافه کنید.",
                            iconTint = MaterialTheme.colorScheme.secondary,
                            actionLabel = "افزودن ۱۶ واحد استاندارد",
                            onAction = { showSeedUnitsConfirm = true },
                            actionTestTag = "seed_standard_units_empty_btn"
                        )
                    }
                } else if (isTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 310.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 104.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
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
                // Job Roles Tab grouped by itemGroup category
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
                        top = 12.dp,
                        bottom = 104.dp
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
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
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
                            ModernCard(
                                cornerRadius = 16.dp,
                                modifier = Modifier.fillMaxWidth()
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
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Badge,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Text(
                                        text = role.optionValue,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PersianActionMenuButton(
                                        actions = listOf(
                                            PersianActionItem(
                                                label = "ویرایش سمت",
                                                icon = Icons.Rounded.Edit,
                                                tint = MaterialTheme.colorScheme.primary,
                                                onClick = { roleToEdit = role }
                                            ),
                                            PersianActionItem(
                                                label = "حذف سمت",
                                                icon = Icons.Rounded.DeleteOutline,
                                                isDestructive = true,
                                                onClick = { roleToDelete = role }
                                            )
                                        ),
                                        testTagName = "role_actions_${role.id}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showToolsSheet) {
        ModernBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            title = if (activeSubTab == 0) "ابزارهای واحدها و اتاق‌ها" else "ابزارهای سمت‌های سازمانی"
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                if (activeSubTab == 0) {
                    ModernSheetActionRow(
                        label = "افزودن ۱۶ واحد استاندارد تأمین اجتماعی",
                        subtitle = "ثبت خودکار واحدهای اداری، فنی و انبار بدون تکرار",
                        icon = Icons.Rounded.AutoAwesome,
                        tint = MaterialTheme.colorScheme.secondary,
                        testTagName = "seed_standard_units_btn",
                        onClick = {
                            showToolsSheet = false
                            showSeedUnitsConfirm = true
                        }
                    )
                } else {
                    ModernSheetActionRow(
                        label = "بازگردانی سمت‌ها به حالت دیفالت",
                        subtitle = "بازنشانی لیست سمت‌های سازمانی به مقادیر استاندارد",
                        icon = Icons.Rounded.RestartAlt,
                        tint = extras.warning,
                        testTagName = "reset_job_roles_btn",
                        onClick = {
                            showToolsSheet = false
                            showResetRolesConfirm = true
                        }
                    )
                }
            }
        }
    }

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
    val extras = LocalThemeExtras.current
    val resolvedType = location.locationType.ifBlank {
        BranchPresets.inferLocationType(location.name, location.isStorage)
    }
    val (typeLabel, typeTint, typeBg, typeIcon) = when (resolvedType) {
        "storage" -> Quad("انبار", extras.info, extras.infoContainer, Icons.Rounded.Warehouse)
        "technical" -> Quad("اتاق فنی", extras.warning, extras.warningContainer, Icons.Rounded.Memory)
        else -> Quad("واحد پرسنلی", MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, Icons.Rounded.MeetingRoom)
    }

    ModernCard(
        onClick = onViewAssets,
        cornerRadius = 15.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 11.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(typeTint.copy(alpha = if (extras.isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = null,
                    tint = typeTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = "${DateUtils.formatNumber(assetCount)} تجهیز",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                val floorMeta = buildList {
                    add(typeLabel)
                    if (location.floor.isNotBlank()) add(location.floor)
                    if (location.building.isNotBlank()) add(location.building)
                    if (location.roomCode.isNotBlank()) add("اتاق ${DateUtils.toPersianDigits(location.roomCode)}")
                }.joinToString(" | ")
                Text(
                    text = floorMeta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            PersianActionMenuButton(
                compactIconOnly = true,
                actions = listOf(
                    PersianActionItem(
                        label = "مشاهده تجهیزات این واحد",
                        icon = Icons.Rounded.Inventory2,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onViewAssets
                    ),
                    PersianActionItem(
                        label = "ویرایش مشخصات واحد",
                        icon = Icons.Rounded.Edit,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onEdit
                    ),
                    PersianActionItem(
                        label = "حذف واحد",
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        onClick = onDelete
                    )
                ),
                testTagName = "location_actions_${location.id}"
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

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
    var showCategorySheet by remember { mutableStateOf(false) }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                CompactPickerField(
                    value = selectedCategory,
                    placeholder = "انتخاب دسته سمت",
                    onClick = { showCategorySheet = true },
                    label = "دسته سمت",
                    leadingIcon = Icons.Rounded.Category,
                    leadingTint = MaterialTheme.colorScheme.secondary,
                    isHighlighted = selectedCategory.isNotBlank(),
                    testTagName = "job_role_category_dropdown"
                )

                CompactTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    label = "عنوان سمت سازمانی",
                    required = true,
                    placeholder = "مثلاً: کارشناس فناوری اطلاعات",
                    inputTestTag = "preset_option_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            if (roleTitle.isNotBlank()) {
                                onSave(roleTitle.trim(), selectedCategory)
                            }
                        },
                        enabled = roleTitle.isNotBlank(),
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 46.dp)
                            .testTag("save_preset_option_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCategorySheet) {
        SearchablePickerSheet(
            title = "انتخاب دسته سمت سازمانی",
            subtitle = "${DateUtils.formatNumber(BranchPresets.jobRoleCategories.size)} دسته استاندارد",
            options = BranchPresets.jobRoleCategories.map { cat ->
                PickerOptionItem(id = cat, title = cat)
            },
            selectedId = selectedCategory,
            onSelect = { selectedCategory = it.id },
            onDismiss = { showCategorySheet = false },
            searchPlaceholder = "جستجو دسته سمت..."
        )
    }
}
