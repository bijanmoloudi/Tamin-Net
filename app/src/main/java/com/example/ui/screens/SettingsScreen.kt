package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandNavyPrimary
import com.example.ui.theme.BrandTealSecondary
import com.example.ui.theme.CardBorderStroke
import com.example.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val branchName by viewModel.branchName.collectAsState()
    val orgName by viewModel.orgName.collectAsState()
    val branchSubtitle by viewModel.branchSubtitle.collectAsState()
    val itAdminName by viewModel.itAdminName.collectAsState()

    val options by viewModel.allOptions.collectAsState()

    var showEditBranchDialog by remember { mutableStateOf(false) }
    var showAddOptionDialog by remember { mutableStateOf(false) }
    var showConfirmClearDialog by remember { mutableStateOf(false) }
    var showConfirmResetDialog by remember { mutableStateOf(false) }

    var editBranchName by remember { mutableStateOf("") }
    var editOrgName by remember { mutableStateOf("") }
    var editBranchSubtitle by remember { mutableStateOf("") }
    var editItAdminName by remember { mutableStateOf("") }

    var newOptionCategory by remember { mutableStateOf("BRAND") }
    var newOptionValue by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf("MONITOR") }

    val filteredOptions = remember(options, selectedGroupFilter) {
        options.filter { it.itemGroup == selectedGroupFilter || it.itemGroup == "GENERAL" }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Branch Information Card (Fully Editable)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp),
                border = BorderStroke(1.dp, CardBorderStroke),
                modifier = Modifier.testTag("branch_info_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مشخصات سازمانی و شعبه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Button(
                            onClick = {
                                editBranchName = branchName
                                editOrgName = orgName
                                editBranchSubtitle = branchSubtitle
                                editItAdminName = itAdminName
                                showEditBranchDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("edit_branch_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "ویرایش مشخصات", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "نام شعبه / واحد: ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = branchName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandNavyPrimary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "عنوان سازمان: ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(text = orgName, fontSize = 12.sp)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "توضیح زیرعنوان: ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(text = branchSubtitle, fontSize = 12.sp)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "مسئول IT و پشتیبانی: ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(text = itAdminName, fontSize = 12.sp, color = BrandTealSecondary)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "نوع ذخیره‌سازی: ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "دیتابیس محلی پایدار SQLite Room (بدون نیاز به اینترنت و بدون فیک)",
                                    fontSize = 11.sp,
                                    color = BrandTealSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Configuration Options Management (Adding / Deleting dynamic dropdown values)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp),
                border = BorderStroke(1.dp, CardBorderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مدیریت گزینه‌ها و فیلدهای چند گزینه‌ای",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Button(
                            onClick = { showAddOptionDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "گزینه جدید", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text(
                        text = "می‌توانید برندها، مدل‌ها، پردازنده‌ها و اندازه‌های دلخواه را برای استفاده در فرم‌های ثبت دارایی اضافه نمایید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Group Selector Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "MONITOR" to "مانیتور",
                            "COMPUTER_MINI" to "مینی‌پی‌سی",
                            "COMPUTER_CASE" to "کیس",
                            "PRINTER" to "چاپگر",
                            "PHONE" to "تلفن"
                        ).forEach { (groupKey, groupTitle) ->
                            val isSelected = selectedGroupFilter == groupKey
                            Surface(
                                onClick = { selectedGroupFilter = groupKey },
                                color = if (isSelected) BrandNavyPrimary else Color(0xFFF1F5F9),
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = groupTitle,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Options List for current selected group
        items(filteredOptions, key = { it.id }) { opt ->
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = opt.optionValue,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "دسته‌بندی: ${opt.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    IconButton(
                        onClick = { viewModel.deleteConfigOption(opt) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Database Management & Commercial Installation Preparation Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .testTag("database_management_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "مدیریت دیتابیس و آماده‌سازی برای نصب تجاری",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Text(
                        text = "برای استقرار نهایی در شعبه و تحویل نسخه تجاری، دیتابیس باید کاملاً عاری از هرگونه اطلاعات تستی و فیک باشد. عملیات زیر تمام اموال، کارمندان، تیکت‌ها و پورت‌های شبکه را تخلیه می‌کند:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showConfirmClearDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("clear_database_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تخلیه کامل دیتابیس (نصب تجاری)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { showConfirmResetDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("بازنشانی به حالت خام", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    // Dialog to Edit Branch Information
    if (showEditBranchDialog) {
        AlertDialog(
            onDismissRequest = { showEditBranchDialog = false },
            title = {
                Text(
                    text = "ویرایش مشخصات شعبه و سازمان",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = editBranchName,
                        onValueChange = { editBranchName = it },
                        label = { Text("نام یا کد شعبه (مثلاً: شعبه ۱۴)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_branch_name")
                    )

                    OutlinedTextField(
                        value = editOrgName,
                        onValueChange = { editOrgName = it },
                        label = { Text("عنوان سازمان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_org_name")
                    )

                    OutlinedTextField(
                        value = editBranchSubtitle,
                        onValueChange = { editBranchSubtitle = it },
                        label = { Text("عنوان زیرنویس / مرکز پایش") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_branch_subtitle")
                    )

                    OutlinedTextField(
                        value = editItAdminName,
                        onValueChange = { editItAdminName = it },
                        label = { Text("مسئول IT و پشتیبانی شبکه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_it_admin")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editBranchName.isNotBlank()) {
                            viewModel.updateBranchSettings(
                                branch = editBranchName.trim(),
                                org = editOrgName.trim(),
                                subtitle = editBranchSubtitle.trim(),
                                admin = editItAdminName.trim()
                            )
                            showEditBranchDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary),
                    modifier = Modifier.testTag("save_branch_btn")
                ) {
                    Text("ذخیره تغییرات")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditBranchDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    // Dialog to add new dynamic option
    if (showAddOptionDialog) {
        AlertDialog(
            onDismissRequest = { showAddOptionDialog = false },
            title = { Text("افزودن گزینه جدید به سامانه", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("نوع فیلد:", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("BRAND" to "برند", "MODEL" to "مدل", "CPU_SERIES" to "سری پردازنده", "RAM_SIZE" to "رم").forEach { (catKey, catLabel) ->
                            val isSelected = newOptionCategory == catKey
                            Surface(
                                onClick = { newOptionCategory = catKey },
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                    Text(catLabel, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newOptionValue,
                        onValueChange = { newOptionValue = it },
                        label = { Text("مقدار جدید (مثلاً نام برند یا مدل)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newOptionValue.isNotBlank()) {
                            viewModel.addConfigOption(newOptionCategory, selectedGroupFilter, newOptionValue.trim())
                            newOptionValue = ""
                            showAddOptionDialog = false
                        }
                    }
                ) {
                    Text("افزودن")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddOptionDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    // Confirmation dialog for clearing database for commercial release
    if (showConfirmClearDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmClearDialog = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("تأیید تخلیه کامل پایگاه داده", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "آیا اطمینان دارید؟ تمام اموال، پرسنل، تیکت‌های تعمیراتی و انتساب پورت‌های شبکه حذف خواهند شد و سامانه با دیتابیس کاملاً سفید و آماده نصب تجاری تحویل داده می‌شود.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearDatabaseForCommercial()
                        showConfirmClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("بله، تخلیه کامل دیتابیس")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    // Confirmation dialog for resetting to commercial defaults
    if (showConfirmResetDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmResetDialog = false },
            title = { Text("بازنشانی به تنظیمات پیش‌فرض خام", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "دیتابیس پاکسازی شده و ساختار پیش‌فرض مکان‌های اداری و گزینه‌های سخت‌افزاری بازنشانی خواهند شد (بدون هیچ داده تستی یا اموال ساختگی).",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetToCommercialDefaults()
                        showConfirmResetDialog = false
                    }
                ) {
                    Text("بازنشانی")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmResetDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}
