package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.theme.BrandTealSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@Composable
fun EmployeesScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(ScreenTab.MoreMenu)
    }

    val employees by viewModel.allEmployees.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var expandedEmployeeId by remember { mutableStateOf<Long?>(null) }

    val filteredEmployees = remember(employees, searchQuery) {
        if (searchQuery.isBlank()) employees else {
            employees.filter {
                it.fullName.contains(searchQuery, ignoreCase = true) ||
                        it.personnelNumber.contains(searchQuery) ||
                        it.nationalCode.contains(searchQuery) ||
                        it.defaultLocation.contains(searchQuery)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search & Add Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "جستجوی نام، کد پرسنلی یا کد ملی...",
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = {
                            viewModel.showAddEmployeeDialog.value = EmployeeEntity(
                                fullName = "",
                                personnelNumber = "",
                                nationalCode = "",
                                defaultLocation = "اداری"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("add_employee_btn")
                    ) {
                        Icon(imageVector = Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "کارمند جدید", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Summary Info
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${DateUtils.formatNumber(filteredEmployees.size)} کارمند تعریف‌شده در سیستم",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "برای مشاهده اموال کلیک کنید",
                        fontSize = 11.sp,
                        color = BrandTealSecondary
                    )
                }
            }

            // Employees List
            items(filteredEmployees, key = { it.id }) { emp ->
                val assignedAssets = allAssets.filter { it.currentEmployeeId == emp.id }
                val isExpanded = expandedEmployeeId == emp.id

                EmployeeCard(
                    employee = emp,
                    assignedAssets = assignedAssets,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedEmployeeId = if (isExpanded) null else emp.id
                    },
                    onExportReport = {
                        viewModel.exportEmployeeAssets(emp)
                    },
                    onEditEmployee = {
                        viewModel.showAddEmployeeDialog.value = emp
                    },
                    onDeleteEmployee = {
                        viewModel.deleteEmployee(emp)
                    }
                )
            }
        }
    }
}

@Composable
fun EmployeeCard(
    employee: EmployeeEntity,
    assignedAssets: List<AssetEntity>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onExportReport: () -> Unit,
    onEditEmployee: () -> Unit,
    onDeleteEmployee: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp, pressedElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.CardBorderStroke),
        modifier = Modifier.fillMaxWidth().testTag("employee_card_${employee.personnelNumber}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = employee.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${employee.roleTitle} • واحد ${employee.defaultLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = if (assignedAssets.isNotEmpty()) BrandTealSecondary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${DateUtils.formatNumber(assignedAssets.size)} قلم اموال",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (assignedAssets.isNotEmpty()) BrandTealSecondary else MaterialTheme.colorScheme.outline
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = if (assignedAssets.isNotEmpty()) BrandTealSecondary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Identification details (Personnel No & National Code)
            Surface(
                color = androidx.compose.ui.graphics.Color(0xFFF8FAFC),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "کد پرسنلی:", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = DateUtils.toPersianDigits(employee.personnelNumber),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "کد ملی:", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = DateUtils.toPersianDigits(employee.nationalCode),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Expanded Section: List of Assigned Electronic Assets
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "تجهیزات الکترونیکی تحویل‌شده به ${employee.fullName}:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (assignedAssets.isEmpty()) {
                        Text(
                            text = "در حال حاضر هیچ تجهیزاتی به این کارمند تحویل داده نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        assignedAssets.forEach { asset ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${asset.category}: ${asset.brand} ${asset.model}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val specs = "${asset.cpuType} ${asset.cpuSeries} ${asset.ramSize} ${asset.screenSize}".trim()
                                        if (specs.isNotBlank()) {
                                            Text(text = specs, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                                        }
                                        if (asset.networkNode.isNotBlank() || asset.ipBranch1.isNotBlank()) {
                                            Text(
                                                text = "نود شبکه: ${asset.networkNode} | IP: ${asset.ipBranch1}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                color = BrandTealSecondary
                                            )
                                        }
                                    }

                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = asset.assetCode,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Action buttons: Export Delivery Receipt & Edit Employee
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onExportReport,
                            enabled = assignedAssets.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "صورتجلسه اکسل", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onEditEmployee,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "ویرایش مشخصات", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
