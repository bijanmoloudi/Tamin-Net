package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.ConsumableEntity
import com.example.data.local.entities.ConsumableIssueEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EllipsizedTooltipText
import com.example.ui.components.ModernBottomSheet
import com.example.ui.components.ModernCard
import com.example.ui.components.ModernEmptyState
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.ModernSearchBarRow
import com.example.ui.components.ModernSheetActionRow
import com.example.ui.components.PersianActionItem
import com.example.ui.components.PersianActionMenuButton
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val extras = LocalThemeExtras.current
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allEmployees by viewModel.allEmployees.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allConsumables by viewModel.allConsumables.collectAsState()
    val allConsumableIssues by viewModel.allConsumableIssues.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()

    val searchQuery by viewModel.employeeSearchQuery.collectAsState()
    var selectedUnitFilter by remember { mutableStateOf("همه واحدها") }
    var showToolsSheet by remember { mutableStateOf(false) }
    var employeeToDelete by remember { mutableStateOf<EmployeeEntity?>(null) }
    var employeeForProfile by remember { mutableStateOf<EmployeeEntity?>(null) }

    val personnelUnitFilterOptions = remember(allLocations, allEmployees) {
        val unitsWithEmployees = allEmployees.map { it.defaultLocation.trim() }.filter { it.isNotBlank() }.toSet()
        val personnelUnits = allLocations
            .filter { !BranchPresets.isNonPersonnelLocation(it) || it.name.trim() in unitsWithEmployees }
            .map { it.name.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        listOf("همه واحدها") + personnelUnits
    }

    val importExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importEmployeesFromExcelUri(uri)
        }
    }

    val filteredEmployees = remember(allEmployees, searchQuery, selectedUnitFilter) {
        val q = DateUtils.toEnglishDigits(searchQuery).trim()
        allEmployees.filter { emp ->
            val unitOk = selectedUnitFilter == "همه واحدها" ||
                emp.defaultLocation.trim().equals(selectedUnitFilter.trim(), ignoreCase = true)
            val queryOk = q.isEmpty() ||
                emp.fullName.contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(emp.personnelNumber).contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(emp.nationalCode).contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(emp.phoneNumber).contains(q, ignoreCase = true) ||
                emp.defaultLocation.contains(q, ignoreCase = true) ||
                emp.roleTitle.contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(emp.extensionNumber).contains(q, ignoreCase = true)
            unitOk && queryOk
        }
    }

    val assetsByEmployee = remember(allEmployees, allAssets) {
        allEmployees.associate { emp ->
            val normName = emp.fullName.trim()
            emp.id to allAssets.filter { asset ->
                asset.currentEmployeeId == emp.id ||
                    (asset.currentEmployeeId == null && normName.isNotEmpty() && asset.currentEmployeeName.trim().equals(normName, ignoreCase = true))
            }
        }
    }

    val consumablesByEmployee = remember(allEmployees, allConsumables) {
        allEmployees.associate { emp ->
            val normName = emp.fullName.trim()
            emp.id to allConsumables.filter { c ->
                c.status == "تحویل به همکار" && (
                    c.currentEmployeeId == emp.id ||
                        (c.currentEmployeeId == null && normName.isNotEmpty() && c.currentEmployeeName.trim().equals(normName, ignoreCase = true))
                    )
            }
        }
    }

    val issuesByEmployee = remember(allEmployees, allConsumableIssues) {
        allEmployees.associate { emp ->
            val normName = emp.fullName.trim()
            emp.id to allConsumableIssues.filter { issue ->
                issue.employeeId == emp.id ||
                    (issue.employeeId == null && normName.isNotEmpty() && issue.employeeName.trim().equals(normName, ignoreCase = true))
            }
        }
    }

    val hasEmployeeFilter = searchQuery.isNotBlank() || selectedUnitFilter != "همه واحدها"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val defaultLoc = allLocations.firstOrNull { !BranchPresets.isNonPersonnelLocation(it) }?.name ?: "اداری و دبیرخانه"
                    viewModel.showAddEmployeeDialog.value = EmployeeEntity(
                        branchId = activeBranch?.id ?: 0L,
                        fullName = "",
                        personnelNumber = "",
                        defaultLocation = defaultLoc
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .size(54.dp)
                    .testTag("fab_add_employee")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = "افزودن همکار", modifier = Modifier.size(24.dp))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("employees_screen")
        ) {
            // Slim canvas-integrated controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTablet) 24.dp else 14.dp)
                    .padding(top = 6.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModernSearchBarRow(
                    query = searchQuery,
                    onQueryChange = { viewModel.setEmployeeSearchQuery(it) },
                    placeholder = "جستجو نام، کد پرسنلی، کد ملی یا واحد...",
                    searchTestTag = "employees_search_input",
                    overflowContent = {
                        Surface(
                            onClick = { showToolsSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("employees_tools_overflow_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "ورود و خروجی گروهی اکسل",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )

                if (personnelUnitFilterOptions.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("employee_unit_filter_row")
                    ) {
                        items(personnelUnitFilterOptions) { unitName ->
                            val isSelected = selectedUnitFilter == unitName
                            Surface(
                                onClick = { selectedUnitFilter = unitName },
                                shape = RoundedCornerShape(11.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                shadowElevation = if (!extras.isDark && !isSelected) 0.5.dp else 0.dp
                            ) {
                                Text(
                                    text = if (unitName == "همه واحدها") {
                                        "همه (${DateUtils.formatNumber(allEmployees.size)})"
                                    } else unitName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (filteredEmployees.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ModernEmptyState(
                        icon = Icons.Rounded.Groups,
                        title = if (allEmployees.isEmpty()) "هنوز پرسنلی ثبت نشده است" else "همکاری با این مشخصات یافت نشد",
                        subtitle = if (allEmployees.isEmpty()) {
                            "همکاران شعبه را به صورت دستی ثبت کنید یا از منوی ابزار بالا (⋮) فایل Excel / CSV را یکجا وارد نمایید."
                        } else {
                            "عبارت جستجو یا فیلتر واحد را تغییر دهید."
                        },
                        iconTint = MaterialTheme.colorScheme.primary
                    )
                }
            } else if (isTablet) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 350.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredEmployees, key = { it.id }) { emp ->
                        val empIssues = issuesByEmployee[emp.id].orEmpty()
                        EmployeeItemCard(
                            employee = emp,
                            assignedAssets = assetsByEmployee[emp.id].orEmpty(),
                            assignedConsumables = consumablesByEmployee[emp.id].orEmpty(),
                            consumableIssues = empIssues,
                            onOpenProfile = { employeeForProfile = emp },
                            onEdit = { viewModel.showAddEmployeeDialog.value = emp },
                            onDelete = { employeeToDelete = emp },
                            onExportReceipt = { viewModel.exportEmployeeAssets(emp) },
                            onAssignNewAsset = {
                                viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft().copy(
                                    status = "فعال - تحویل",
                                    currentEmployeeId = emp.id,
                                    currentEmployeeName = emp.fullName,
                                    currentLocationName = emp.defaultLocation
                                )
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filteredEmployees, key = { it.id }) { emp ->
                        val empIssues = issuesByEmployee[emp.id].orEmpty()
                        EmployeeItemCard(
                            employee = emp,
                            assignedAssets = assetsByEmployee[emp.id].orEmpty(),
                            assignedConsumables = consumablesByEmployee[emp.id].orEmpty(),
                            consumableIssues = empIssues,
                            onOpenProfile = { employeeForProfile = emp },
                            onEdit = { viewModel.showAddEmployeeDialog.value = emp },
                            onDelete = { employeeToDelete = emp },
                            onExportReceipt = { viewModel.exportEmployeeAssets(emp) },
                            onAssignNewAsset = {
                                viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft().copy(
                                    status = "فعال - تحویل",
                                    currentEmployeeId = emp.id,
                                    currentEmployeeName = emp.fullName,
                                    currentLocationName = emp.defaultLocation
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Bulk Excel / CSV Import & Export Tools BottomSheet
    if (showToolsSheet) {
        ModernBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            title = "ورود و خروجی گروهی پرسنل",
            subtitle = "پشتیبانی از فایل‌های Excel (.xlsx) و CSV"
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                ModernSheetActionRow(
                    label = "ورود گروهی پرسنل (Excel / CSV)",
                    subtitle = "ثبت و به‌روزرسانی یکجای همکاران از فایل",
                    icon = Icons.Rounded.UploadFile,
                    tint = MaterialTheme.colorScheme.secondary,
                    testTagName = "import_employees_excel_btn",
                    onClick = {
                        showToolsSheet = false
                        importExcelLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "text/csv",
                                "text/comma-separated-values",
                                "text/plain",
                                "application/xml",
                                "text/xml",
                                "*/*"
                            )
                        )
                    }
                )
                ModernSheetActionRow(
                    label = if (hasEmployeeFilter) {
                        "خروجی اکسل فیلترشده (${DateUtils.formatNumber(filteredEmployees.size)} نفر)"
                    } else {
                        "خروجی اکسل لیست پرسنل"
                    },
                    subtitle = "دریافت لیست کامل پرسنل شعبه (.xlsx)",
                    icon = Icons.Rounded.FileDownload,
                    tint = extras.success,
                    testTagName = "export_employees_excel_btn",
                    onClick = {
                        showToolsSheet = false
                        viewModel.exportEmployeesList(
                            subset = if (hasEmployeeFilter) filteredEmployees else null
                        )
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                ModernSheetActionRow(
                    label = "دانلود فایل نمونه Excel (.xlsx)",
                    subtitle = "شامل ستون‌های استاندارد و فهرست واحدها و سمت‌ها",
                    icon = Icons.Rounded.FileDownload,
                    tint = MaterialTheme.colorScheme.primary,
                    testTagName = "download_employees_template_btn",
                    onClick = {
                        showToolsSheet = false
                        viewModel.exportEmployeeImportTemplate()
                    }
                )
                ModernSheetActionRow(
                    label = "دانلود فایل نمونه CSV",
                    subtitle = "قالب سبک متنی با کدگذاری UTF-8",
                    icon = Icons.Rounded.Description,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    testTagName = "download_employees_csv_template_btn",
                    onClick = {
                        showToolsSheet = false
                        viewModel.exportEmployeeCsvTemplate()
                    }
                )
            }
        }
    }

    employeeForProfile?.let { emp ->
        val empAssets = assetsByEmployee[emp.id].orEmpty()
        val empConsumables = consumablesByEmployee[emp.id].orEmpty()
        val empIssues = issuesByEmployee[emp.id].orEmpty()
        EmployeeProfileModal(
            employee = emp,
            assignedAssets = empAssets,
            assignedConsumables = empConsumables,
            consumableIssues = empIssues,
            onDismiss = { employeeForProfile = null },
            onEdit = {
                employeeForProfile = null
                viewModel.showAddEmployeeDialog.value = emp
            },
            onOpenAsset = { asset ->
                employeeForProfile = null
                viewModel.showAssetDetailDialog.value = asset
            },
            onExportAssetsReceipt = { viewModel.exportEmployeeAssets(emp) },
            onExportConsumablesHistory = {
                viewModel.exportConsumableIssuesReport(
                    subset = empIssues,
                    reportTitle = "سوابق قطعات مصرفی ${emp.fullName}"
                )
            }
        )
    }

    employeeToDelete?.let { emp ->
        ConfirmActionDialog(
            title = "حذف همکار از شعبه",
            message = "آیا از حذف «${emp.fullName}» اطمینان دارید؟ تجهیزات در اختیار این همکار به صورت خودکار به وضعیت «موجود در انبار» برگردانده می‌شوند.",
            confirmText = "بله، حذف همکار",
            isDestructive = true,
            onConfirm = { viewModel.deleteEmployee(emp) },
            onDismiss = { employeeToDelete = null }
        )
    }
}

@Composable
private fun EmployeeItemCard(
    employee: EmployeeEntity,
    assignedAssets: List<AssetEntity>,
    assignedConsumables: List<ConsumableEntity>,
    consumableIssues: List<ConsumableIssueEntity>,
    onOpenProfile: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onExportReceipt: () -> Unit,
    onAssignNewAsset: () -> Unit
) {
    val extras = LocalThemeExtras.current
    ModernCard(
        onClick = onOpenProfile,
        cornerRadius = 15.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("emp_card_${employee.id}")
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
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = employee.fullName.take(1).ifBlank { "ه" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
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
                        text = employee.fullName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (assignedAssets.isNotEmpty()) extras.successContainer else MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = "${DateUtils.formatNumber(assignedAssets.size)} مال",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (assignedAssets.isNotEmpty()) extras.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    if (assignedConsumables.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = extras.purpleContainer
                        ) {
                            Text(
                                text = "${DateUtils.formatNumber(assignedConsumables.size)} مصرفی",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extras.purple,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                val metaLine = buildList {
                    if (employee.roleTitle.isNotBlank()) add(employee.roleTitle)
                    if (employee.defaultLocation.isNotBlank()) add(employee.defaultLocation)
                    if (employee.personnelNumber.isNotBlank()) add("کد ${DateUtils.toPersianDigits(employee.personnelNumber)}")
                    if (employee.extensionNumber.isNotBlank()) add("داخلی ${DateUtils.toPersianDigits(employee.extensionNumber)}")
                }.joinToString(" | ")
                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            PersianActionMenuButton(
                compactIconOnly = true,
                actions = listOf(
                    PersianActionItem(
                        label = "مشاهده پرونده و اموال",
                        icon = Icons.Rounded.Badge,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenProfile
                    ),
                    PersianActionItem(
                        label = "تخصیص تجهیز جدید",
                        icon = Icons.Rounded.AddBox,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onAssignNewAsset
                    ),
                    PersianActionItem(
                        label = "صورتجلسه اکسل اموال",
                        icon = Icons.Rounded.Description,
                        tint = extras.success,
                        onClick = onExportReceipt
                    ),
                    PersianActionItem(
                        label = "ویرایش مشخصات همکار",
                        icon = Icons.Rounded.Edit,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onEdit
                    ),
                    PersianActionItem(
                        label = "حذف همکار",
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        onClick = onDelete
                    )
                ),
                testTagName = "emp_actions_menu_${employee.id}"
            )
        }
    }
}

@Composable
private fun EmployeeProfileModal(
    employee: EmployeeEntity,
    assignedAssets: List<AssetEntity>,
    assignedConsumables: List<ConsumableEntity>,
    consumableIssues: List<ConsumableIssueEntity>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onOpenAsset: (AssetEntity) -> Unit,
    onExportAssetsReceipt: () -> Unit,
    onExportConsumablesHistory: () -> Unit
) {
    val extras = LocalThemeExtras.current
    var showConsumableHistory by remember(employee.id) { mutableStateOf(false) }

    ModernFullScreenModal(
        onDismissRequest = onDismiss,
        title = employee.fullName,
        subtitle = buildList {
            if (employee.roleTitle.isNotBlank()) add(employee.roleTitle)
            if (employee.defaultLocation.isNotBlank()) add(employee.defaultLocation)
        }.joinToString(" | ").ifBlank { "پرسنل شعبه" },
        actions = {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "ویرایش همکار",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        modifier = Modifier.testTag("employee_profile_dialog"),
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportAssetsReceipt,
                            enabled = assignedAssets.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("صورتجلسه اموال", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Button(
                            onClick = onExportConsumablesHistory,
                            enabled = consumableIssues.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("modal_export_emp_consumables_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اکسل مصرفی", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Identity 2x2 Grid
            item {
                val metaPairs = listOf(
                    "کد پرسنلی" to employee.personnelNumber.ifBlank { "---" },
                    "کد ملی" to employee.nationalCode.ifBlank { "---" },
                    "تلفن همراه" to employee.phoneNumber.ifBlank { "---" },
                    "داخلی تلفن" to employee.extensionNumber.ifBlank { "---" }
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    metaPairs.chunked(2).forEach { pairRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pairRow.forEach { (label, value) ->
                                ModernCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 14.dp,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = DateUtils.toPersianDigits(value),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Assigned Assets
            item {
                Text(
                    text = "تجهیزات تحویلی (${DateUtils.formatNumber(assignedAssets.size)})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (assignedAssets.isEmpty()) {
                item {
                    Text(
                        text = "تجهیزی در اختیار این همکار ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(assignedAssets, key = { "asset_${it.id}" }) { asset ->
                    ModernCard(
                        onClick = { onOpenAsset(asset) },
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${asset.category} ${asset.brand} ${asset.model}".trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = buildList {
                                        add(asset.assetCode)
                                        if (asset.hostName.isNotBlank()) add(asset.hostName)
                                        val fIp = BranchPresets.formatIpDisplay(asset.ipAddress, asset.ipMode)
                                        if (fIp.isNotBlank()) add(fIp)
                                        if (asset.secondaryIpAddress.isNotBlank()) add(asset.secondaryIpAddress)
                                    }.joinToString(" | "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Active Assigned Consumables
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "قطعات مصرفی در اختیار فعلی (${DateUtils.formatNumber(assignedConsumables.size)})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = extras.purple
                )
            }
            if (assignedConsumables.isEmpty()) {
                item {
                    Text(
                        text = "قطعه مصرفی فعالی در حال حاضر در اختیار این همکار نیست.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(assignedConsumables, key = { "cons_${it.id}" }) { item ->
                    ModernCard(
                        cornerRadius = 14.dp,
                        containerColor = extras.purpleContainer.copy(alpha = 0.65f),
                        borderColor = extras.purple.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = listOf(item.category, item.brand, item.model).filter { it.isNotBlank() }.joinToString(" | "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.serialNumber.isNotBlank()) {
                                Text(
                                    text = item.serialNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = extras.purple,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Consumable History
            item {
                Spacer(modifier = Modifier.height(4.dp))
                ModernCard(
                    onClick = { showConsumableHistory = !showConsumableHistory },
                    cornerRadius = 14.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_profile_toggle_history_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "تاریخچه گردش اقلام مصرفی (${DateUtils.formatNumber(consumableIssues.size)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Icon(
                            imageVector = if (showConsumableHistory) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showConsumableHistory) "بستن تاریخچه" else "نمایش تاریخچه",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
            item {
                AnimatedVisibility(visible = showConsumableHistory) {
                    if (consumableIssues.isEmpty()) {
                        Text(
                            text = "سابقه تحویل قطعه مصرفی برای این همکار ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            consumableIssues.forEach { issue ->
                                ModernCard(
                                    cornerRadius = 12.dp,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${issue.consumableName} (${DateUtils.formatNumber(issue.quantity)})",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = DateUtils.formatShamsiDate(issue.issuedAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = buildList {
                                                add(issue.actionType)
                                                if (issue.serialNumber.isNotBlank()) add("سریال: ${issue.serialNumber}")
                                                if (issue.assetTitle.isNotBlank()) add("دستگاه: ${issue.assetTitle}")
                                            }.joinToString(" | "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
