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
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.components.ConfirmActionDialog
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
    val allLocations by viewModel.allLocations.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var employeeToDelete by remember { mutableStateOf<EmployeeEntity?>(null) }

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

    val assetsByEmployee = remember(allAssets) {
        allAssets.filter { it.currentEmployeeId != null }.groupBy { it.currentEmployeeId!! }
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

                    // Bulk Excel Import & Template Strip (#24)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 44.dp)
                                .testTag("import_employees_excel_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ورود گروهی از اکسل", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportEmployeeImportTemplate() },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .heightIn(min = 44.dp)
                                .testTag("download_employees_template_btn")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("فایل نمونه", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            tint = LightOutline,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = if (allEmployees.isEmpty()) "هنوز پرسنلی برای این شعبه ثبت نشده است" else "همکاری با این مشخصات یافت نشد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "برای ثبت سریع ۲۰۰ همکار، می‌توانید فایل نمونه اکسل را دریافت کرده و لیست پرسنل (نام، کد پرسنلی، کد ملی، موبایل) را یکجا وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LightOnSurfaceVariant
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
                        EmployeeItemCard(
                            employee = emp,
                            assignedAssets = assetsByEmployee[emp.id].orEmpty(),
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
                        EmployeeItemCard(
                            employee = emp,
                            assignedAssets = assetsByEmployee[emp.id].orEmpty(),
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
                            },
                            onOpenAsset = { asset -> viewModel.showAssetDetailDialog.value = asset }
                        )
                    }
                }
            }
        }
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
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onExportReceipt: () -> Unit,
    onAssignNewAsset: () -> Unit,
    onOpenAsset: (AssetEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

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

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (assignedAssets.isNotEmpty()) StatusSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${DateUtils.formatNumber(assignedAssets.size)} تجهیز",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (assignedAssets.isNotEmpty()) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded && assignedAssets.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "اموال در اختیار:",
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onAssignNewAsset,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.AddBox, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تخصیص تجهیز", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onExportReceipt,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = BrandTealSecondary)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("صورتجلسه اکسل", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش همکار", tint = BrandNavyPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف همکار", tint = StatusError, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
