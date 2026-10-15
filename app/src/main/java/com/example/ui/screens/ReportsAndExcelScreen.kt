package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandTealSecondary
import com.example.utils.DateUtils
import com.example.utils.ExcelExportHelper
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@Composable
fun ReportsAndExcelScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler {
        viewModel.navigateTo(ScreenTab.MoreMenu)
    }

    val allAssets by viewModel.allAssets.collectAsState()
    val allEmployees by viewModel.allEmployees.collectAsState()
    val allTickets by viewModel.allTickets.collectAsState()

    var selectedEmployeeId by remember { mutableStateOf<Long?>(null) }
    var selectedCategory by remember { mutableStateOf("مانیتور") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.CardBorderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.TableView,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "مرکز صدور گزارش‌ها و فایل‌های اکسل",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "فایل‌های اکسل (CSV استاندار) با رمزگذاری UTF-8 BOM جهت پشتیبانی کامل از متون فارسی",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Report 1: All Branch Assets
        item {
            ReportActionCard(
                title = "گزارش جامع تمام اموال و دارایی‌های اداره",
                description = "شامل تمامی رایانه‌ها، مانیتورها، پرینترها، اسکنرها، نودهای متصل و IPهای استاتیک شعبه (${DateUtils.formatNumber(allAssets.size)} قلم)",
                icon = Icons.Default.AllInbox,
                iconColor = MaterialTheme.colorScheme.primary,
                buttonLabel = "خروجی اکسل کل اموال",
                onClick = {
                    viewModel.exportAllAssetsToExcel()
                }
            )
        }

        // Report 2: Employee specific assets
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.CardBorderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = BrandTealSecondary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PersonSearch,
                                    contentDescription = null,
                                    tint = BrandTealSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "گزارش اموال اختصاص‌یافته به یک کارمند مشخص",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "صدور فرم رسمی صورتجلسه تحویل اموال با مشخصات کامل کارمند",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Employee Picker Dropdown
                    var empDropdownExpanded by remember { mutableStateOf(false) }
                    val currentEmployee = allEmployees.find { it.id == selectedEmployeeId } ?: allEmployees.firstOrNull()

                    Box {
                        OutlinedButton(
                            onClick = { empDropdownExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentEmployee?.let { "${it.fullName} (کد پرسنلی: ${it.personnelNumber})" } ?: "انتخاب کارمند...",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }

                        DropdownMenu(
                            expanded = empDropdownExpanded,
                            onDismissRequest = { empDropdownExpanded = false }
                        ) {
                            allEmployees.forEach { emp ->
                                DropdownMenuItem(
                                    text = { Text("${emp.fullName} • ${emp.roleTitle} (${emp.defaultLocation})", fontSize = 12.sp) },
                                    onClick = {
                                        selectedEmployeeId = emp.id
                                        empDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            currentEmployee?.let { viewModel.exportEmployeeAssets(it) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "صدور صورتجلسه اموال کارمند به اکسل", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Report 3: Category filter report (e.g. All monitors, printers, etc.)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.CardBorderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xFF406087).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    tint = Color(0xFF406087),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "گزارش تفکیکی بر اساس نوع تجهیز (مانیتورها، چاپگرها و...)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "خروجی لیست کامل برندها، مدل‌ها، وضعیت‌ها و کاربران یک دسته خاص",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Category Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("مانیتور", "کامپیوتر", "چاپگر", "اسکنر", "تلفن").forEach { cat ->
                            val isSelected = selectedCategory == cat
                            Surface(
                                onClick = { selectedCategory = cat },
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val filtered = allAssets.filter { it.category == selectedCategory }
                            val file = ExcelExportHelper.exportAssetsToExcel(context, filtered, "فهرست تمامی ${selectedCategory}های شعبه")
                            if (file != null) {
                                ExcelExportHelper.shareExportedFile(context, file, "فهرست تمامی ${selectedCategory}های شعبه")
                            } else {
                                viewModel.showToast("خطا در ایجاد خروجی")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "خروجی اکسل تمام ${selectedCategory}ها", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Report 4: Maintenance Log & Tickets Report
        item {
            ReportActionCard(
                title = "گزارش سوابق نگهداری، تعمیرات و سرویس‌های پیشگیرانه (PM)",
                description = "شامل تمامی تیکت‌های خرابی، نوع تعمیر، علل، مراکز طرف قرارداد، تاریخ‌های ارسال و برگشت (${DateUtils.formatNumber(allTickets.size)} تیکت)",
                icon = Icons.Default.BuildCircle,
                iconColor = MaterialTheme.colorScheme.error,
                buttonLabel = "خروجی اکسل سوابق تعمیرات",
                onClick = {
                    viewModel.exportMaintenanceLog()
                }
            )
        }
    }
}

@Composable
fun ReportActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    iconColor: Color,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp, pressedElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.CardBorderStroke)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = iconColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857)),
                shape = RoundedCornerShape(12.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = buttonLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
