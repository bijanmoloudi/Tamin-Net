package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.ConsumableEntity
import com.example.data.local.entities.ConsumableIssueEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernRtlDialog
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun EmployeesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allEmployees by viewModel.allEmployees.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allConsumables by viewModel.allConsumables.collectAsState()
    val allConsumableIssues by viewModel.allConsumableIssues.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var employeeToDelete by remember { mutableStateOf<EmployeeEntity?>(null) }
    var employeeForProfile by remember { mutableStateOf<EmployeeEntity?>(null) }

    // #24: Bulk Import Employees from Excel (CSV / XLS)
    val importExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importEmployeesFromExcelUri(uri)
        }
    }

    val filteredEmployees = remember(allEmployees, searchQuery) {
        val q = DateUtils.toEnglishDigits(searchQuery).trim()
        if (q.isEmpty()) allEmployees
        else allEmployees.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(it.personnelNumber).contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(it.nationalCode).contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(it.phoneNumber).contains(q, ignoreCase = true) ||
                it.defaultLocation.contains(q, ignoreCase = true) ||
                it.roleTitle.contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(it.extensionNumber).contains(q, ignoreCase = true)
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val defaultLoc = allLocations.firstOrNull { !it.isStorage }?.name ?: "اداری و دبیرخانه"
                    viewModel.showAddEmployeeDialog.value = EmployeeEntity(
                        branchId = activeBranch?.id ?: 0L,
                        fullName = "",
                        personnelNumber = "",
                        defaultLocation = defaultLoc
                    )
                },
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = "افزودن همکار") },
                text = { Text("ثبت همکار") },
                containerColor = BrandNavyPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_employee")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("employees_screen")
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
                                text = "پرسنل ${activeBranch?.branchName ?: ""} | ${DateUtils.formatNumber(allEmployees.size)} نفر",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ثبت دستی یا ورود/بروزرسانی گروهی از اکسل (.xlsx / CSV)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Bulk Excel/CSV Import & Template Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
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
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 44.dp)
                                .testTag("import_employees_excel_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ورود گروهی", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportEmployeeImportTemplate() },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 44.dp)
                                .testTag("download_employees_template_btn")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("نمونه Excel", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportEmployeeCsvTemplate() },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .heightIn(min = 44.dp)
                                .testTag("download_employees_csv_template_btn")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("نمونه CSV", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("جستجو نام، کد پرسنلی، کد ملی، موبایل، واحد...", style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            if (filteredEmployees.isEmpty()) {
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
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = if (allEmployees.isEmpty()) "هنوز پرسنلی برای این شعبه ثبت نشده است" else "همکاری با این مشخصات یافت نشد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "برای ثبت سریع همکاران، فایل نمونه اکسل (شامل ستون‌های مجزای نام و نام خانوادگی و منوی انتخاب واحدها و سمت‌های شعبه) یا CSV را دریافت و یکجا وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (isTablet) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 350.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 88.dp),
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
                            onExportConsumableIssues = {
                                viewModel.exportConsumableIssuesReport(
                                    subset = empIssues,
                                    reportTitle = "سوابق قطعات مصرفی ${emp.fullName}"
                                )
                            },
                            onAssignNewAsset = {
                                viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft().copy(
                                    status = "فعال - تحویل",
                                    currentEmployeeId = emp.id,
                                    currentEmployeeName = emp.fullName,
                                    currentLocationName = emp.defaultLocation
                                )
                            },
                            onOpenAsset = { asset -> viewModel.showAssetDetailDialog.value = asset }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            onExportConsumableIssues = {
                                viewModel.exportConsumableIssuesReport(
                                    subset = empIssues,
                                    reportTitle = "سوابق قطعات مصرفی ${emp.fullName}"
                                )
                            },
                            onAssignNewAsset = {
                                viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft().copy(
                                    status = "فعال - تحویل",
                                    currentEmployeeId = emp.id,
                                    currentEmployeeName = emp.fullName,
                                    currentLocationName = emp.defaultLocation
                                )
                            },
                            onOpenAsset = { asset -> viewModel.showAssetDetailDialog.value = asset }
                        )
                    }
                }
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
    onExportConsumableIssues: () -> Unit,
    onAssignNewAsset: () -> Unit,
    onOpenAsset: (AssetEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val hasExpandableItems = assignedAssets.isNotEmpty() || assignedConsumables.isNotEmpty() || consumableIssues.isNotEmpty()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = employee.fullName.take(1).ifBlank { "ه" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = employee.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildList {
                            if (employee.roleTitle.isNotBlank()) add(employee.roleTitle)
                            if (employee.defaultLocation.isNotBlank()) add(employee.defaultLocation)
                            if (employee.extensionNumber.isNotBlank()) add("داخلی ${DateUtils.toPersianDigits(employee.extensionNumber)}")
                        }.joinToString(" | "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val idMeta = buildList {
                        if (employee.personnelNumber.isNotBlank()) add("کد پرسنلی: ${DateUtils.toPersianDigits(employee.personnelNumber)}")
                        if (employee.nationalCode.isNotBlank()) add("کد ملی: ${DateUtils.toPersianDigits(employee.nationalCode)}")
                        if (employee.phoneNumber.isNotBlank()) add(DateUtils.toPersianDigits(employee.phoneNumber))
                    }.joinToString(" | ")
                    if (idMeta.isNotBlank()) {
                        Text(
                            text = idMeta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (assignedAssets.isNotEmpty()) StatusSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${DateUtils.formatNumber(assignedAssets.size)} تجهیز",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (assignedAssets.isNotEmpty()) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (assignedConsumables.isNotEmpty() || consumableIssues.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AccentPurple.copy(alpha = 0.14f)
                        ) {
                            val badgeText = if (assignedConsumables.isNotEmpty()) {
                                "${DateUtils.formatNumber(assignedConsumables.size)} مصرفی"
                            } else {
                                "${DateUtils.formatNumber(consumableIssues.size)} تحویل"
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AccentPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded && hasExpandableItems) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (assignedAssets.isNotEmpty()) {
                        Text(
                            text = "تجهیزات در اختیار (${DateUtils.formatNumber(assignedAssets.size)}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        assignedAssets.forEach { asset ->
                            val titleStr = if (asset.category == "کامپیوتر" && asset.computerType == "کیس") {
                                "کیس ${asset.caseName.ifBlank { asset.cpuType }}".trim()
                            } else {
                                "${asset.category} ${asset.brand} ${asset.model}".trim()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenAsset(asset) }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = titleStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = buildString {
                                        append(asset.assetCode)
                                        val ips = listOf(asset.ipAddress, asset.secondaryIpAddress).filter { it.isNotBlank() }
                                        if (ips.isNotEmpty()) append(" (${ips.joinToString(" / ")})")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = BrandTealSecondary
                                )
                            }
                        }
                    }

                    if (assignedConsumables.isNotEmpty()) {
                        if (assignedAssets.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Text(
                            text = "قطعات مصرفی در اختیار (${DateUtils.formatNumber(assignedConsumables.size)}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AccentPurple
                        )
                        assignedConsumables.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = listOf(item.name, item.brand, item.model).filter { it.isNotBlank() }.joinToString(" "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.serialNumber.isNotBlank()) {
                                    Text(
                                        text = "SN: ${item.serialNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = AccentPurple
                                    )
                                }
                            }
                        }
                    }

                    if (consumableIssues.isNotEmpty()) {
                        if (assignedAssets.isNotEmpty() || assignedConsumables.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سوابق دریافت قطعات مصرفی (${DateUtils.formatNumber(consumableIssues.size)}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandTealSecondary
                            )
                            TextButton(
                                onClick = onExportConsumableIssues,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("export_emp_consumables_${employee.id}")
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("اکسل مصرفی", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        consumableIssues.take(4).forEach { issue ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${issue.consumableName} (${DateUtils.formatNumber(issue.quantity)}) | ${issue.actionType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = DateUtils.formatShamsiDate(issue.issuedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(
                        onClick = onOpenProfile,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("emp_profile_btn_${employee.id}")
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("پروفایل", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onAssignNewAsset,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.AddBox, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("تخصیص", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onExportReceipt,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = BrandTealSecondary)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("صورتجلسه", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش همکار", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف همکار", tint = StatusError, modifier = Modifier.size(18.dp))
                    }
                }
            }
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
    onOpenAsset: (AssetEntity) -> Unit,
    onExportAssetsReceipt: () -> Unit,
    onExportConsumablesHistory: () -> Unit
) {
    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .fillMaxHeight(0.86f)
                .testTag("employee_profile_dialog"),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = employee.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildList {
                                if (employee.roleTitle.isNotBlank()) add(employee.roleTitle)
                                if (employee.defaultLocation.isNotBlank()) add(employee.defaultLocation)
                                if (employee.personnelNumber.isNotBlank()) add("کد پرسنلی ${DateUtils.toPersianDigits(employee.personnelNumber)}")
                            }.joinToString(" | "),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandTealContainer,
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
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenAsset(asset) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${asset.category} ${asset.brand} ${asset.model}".trim(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = buildList {
                                                add(asset.assetCode)
                                                if (asset.ipAddress.isNotBlank()) add(asset.ipAddress)
                                                if (asset.secondaryIpAddress.isNotBlank()) add(asset.secondaryIpAddress)
                                            }.joinToString(" | "),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = BrandTealSecondary
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    // Active Assigned Consumables
                    item {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "قطعات مصرفی در اختیار (${DateUtils.formatNumber(assignedConsumables.size)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AccentPurple
                        )
                    }
                    if (assignedConsumables.isEmpty()) {
                        item {
                            Text(
                                text = "قطعه مصرفی فعالی به نام این همکار ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(assignedConsumables, key = { "cons_${it.id}" }) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AccentPurple.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, AccentPurple.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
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
                                            color = AccentPurple,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Consumable Issue History
                    item {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "تاریخچه دریافت اقلام مصرفی (${DateUtils.formatNumber(consumableIssues.size)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealSecondary
                        )
                    }
                    if (consumableIssues.isEmpty()) {
                        item {
                            Text(
                                text = "سابقه تحویل قطعه مصرفی برای این همکار ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(consumableIssues, key = { "issue_${it.id}" }) { issue ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportAssetsReceipt,
                        enabled = assignedAssets.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("صورتجلسه اموال", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    Button(
                        onClick = onExportConsumablesHistory,
                        enabled = consumableIssues.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .testTag("modal_export_emp_consumables_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("اکسل سوابق مصرفی", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}
