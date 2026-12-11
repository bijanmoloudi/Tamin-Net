package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun ReportsAndExcelScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allTickets by viewModel.allTickets.collectAsState()
    val allNodes by viewModel.allBranchNodes.collectAsState()
    val allConsumables by viewModel.allConsumables.collectAsState()
    val allConsumableIssues by viewModel.allConsumableIssues.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()

    var selectedExportLocation by remember { mutableStateOf("همه واحدها") }
    var selectedIssueEmployee by remember { mutableStateOf("همه همکاران") }
    val themeExtras = LocalThemeExtras.current

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBranchBackupToUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBranchBackupFromUri(uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("reports_screen"),
        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Branch Header Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(themeExtras.headerGradient))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مرکز گزارش‌گیری ${activeBranch?.branchName ?: ""}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "کلیه خروجی‌ها با فرمت استاندارد اکسل XLSX، چیدمان راست‌به‌چپ، فونت فارسی و تنظیمات کامل چاپ A4 تولید می‌شوند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Excel Reports Section
        item {
            Text(
                text = "خروجی‌های رسمی اکسل شعبه | فرمت XLSX آماده چاپ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Featured 5-sheet Full Branch Workbook Card (Desktop Parity)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.TableView,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "گزارش جامع شعبه (۵ شیت در یک فایل اکسل)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "شامل ۵ کاربرگ مجزا: خلاصه مدیریتی، فهرست اموال، تعمیرات و تیکت‌ها، نقشه شبکه و پچ‌پنل، و انبار مصرفی و تحویل‌ها — همگام با نسخه ویندوز",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = { viewModel.exportFullBranchWorkbook() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("report_full_branch_workbook"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "دریافت گزارش جامع ۵ شیتی (XLSX)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            val cards = listOf(
                ReportActionSpec(
                    title = "فهرست کامل اموال و تجهیزات",
                    subtitle = "${DateUtils.formatNumber(allAssets.size)} تجهیز ثبت‌شده در این شعبه شامل IP، نود، مشخصات فنی و تحویل‌گیرنده",
                    icon = Icons.Rounded.Devices,
                    accent = MaterialTheme.colorScheme.primary,
                    tag = "report_all_assets",
                    onClick = { viewModel.exportAllAssetsToExcel() }
                ),
                ReportActionSpec(
                    title = "گزارش تعمیرات، خرابی‌ها و هزینه‌ها",
                    subtitle = "${DateUtils.formatNumber(allTickets.size)} تیکت ثبت‌شده شامل شرح ایراد، مرکز سرویس و جمع هزینه‌ها",
                    icon = Icons.Rounded.BuildCircle,
                    accent = themeExtras.warning,
                    tag = "report_maintenance",
                    onClick = { viewModel.exportMaintenanceLog() }
                ),
                ReportActionSpec(
                    title = "نقشه شبکه، پچ‌پنل و پورت‌ها",
                    subtitle = "${DateUtils.formatNumber(allNodes.size)} پورت شبکه شامل نام رک، تجهیز متصل، همکار و آدرس IP هر نود",
                    icon = Icons.Rounded.Lan,
                    accent = MaterialTheme.colorScheme.secondary,
                    tag = "report_network",
                    onClick = { viewModel.exportNetworkMap() }
                ),
                ReportActionSpec(
                    title = "انبارداری قطعات مصرفی و سریال‌ها",
                    subtitle = "${DateUtils.formatNumber(allConsumables.size)} قلم سریال‌دار شامل برند، مدل، نوع اتصال، وضعیت و تحویل‌گیرنده فعلی",
                    icon = Icons.Rounded.Inventory,
                    accent = themeExtras.purple,
                    tag = "report_consumables",
                    onClick = { viewModel.exportConsumablesReport() }
                ),
                ReportActionSpec(
                    title = "سوابق تحویل و جابجایی قطعات مصرفی",
                    subtitle = "${DateUtils.formatNumber(allConsumableIssues.size)} نوبت تحویل و جابجایی کارتریج، ماوس، کیبورد و قطعات با تاریخ و سریال",
                    icon = Icons.Rounded.HowToReg,
                    accent = themeExtras.success,
                    tag = "report_consumable_issues",
                    onClick = { viewModel.exportConsumableIssuesReport() }
                )
            )

            if (isTablet) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    cards.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { spec ->
                                ReportActionCard(spec = spec, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    cards.forEach { spec ->
                        ReportActionCard(spec = spec, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Location-Scoped Asset Export Card
        if (allLocations.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "خروجی تفکیکی اموال بر اساس واحد استقرار",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedExportLocation == "همه واحدها",
                                    onClick = { selectedExportLocation = "همه واحدها" },
                                    label = { Text("همه واحدها") }
                                )
                            }
                            items(allLocations) { loc ->
                                FilterChip(
                                    selected = selectedExportLocation == loc.name,
                                    onClick = { selectedExportLocation = loc.name },
                                    label = { Text(loc.name) }
                                )
                            }
                        }
                        val subset = if (selectedExportLocation == "همه واحدها") {
                            allAssets
                        } else {
                            allAssets.filter { it.currentLocationName == selectedExportLocation }
                        }
                        Button(
                            onClick = {
                                viewModel.exportAssetsSubsetToExcel(subset, "اموال $selectedExportLocation")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دریافت اکسل XLSX | $selectedExportLocation | ${DateUtils.formatNumber(subset.size)} تجهیز")
                        }
                    }
                }
            }
        }

        // Employee-Scoped Consumable Issuance Report Card
        val issueRecipients = allConsumableIssues.map { it.employeeName }.filter { it.isNotBlank() }.distinct()
        if (issueRecipients.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "خروجی تفکیکی اقلام مصرفی تحویل‌شده به هر همکار",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedIssueEmployee == "همه همکاران",
                                    onClick = { selectedIssueEmployee = "همه همکاران" },
                                    label = { Text("همه همکاران") }
                                )
                            }
                            items(issueRecipients) { empName ->
                                FilterChip(
                                    selected = selectedIssueEmployee == empName,
                                    onClick = { selectedIssueEmployee = empName },
                                    label = { Text(empName) }
                                )
                            }
                        }
                        val issueSubset = if (selectedIssueEmployee == "همه همکاران") {
                            allConsumableIssues
                        } else {
                            allConsumableIssues.filter { it.employeeName == selectedIssueEmployee }
                        }
                        Button(
                            onClick = {
                                val title = if (selectedIssueEmployee == "همه همکاران") {
                                    "گزارش سوابق تحویل اقلام مصرفی به پرسنل"
                                } else {
                                    "سوابق اقلام مصرفی تحویل‌شده به $selectedIssueEmployee"
                                }
                                viewModel.exportConsumableIssuesReport(issueSubset, title)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("report_consumable_issues_by_employee"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = themeExtras.success,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دریافت اکسل XLSX | $selectedIssueEmployee | ${DateUtils.formatNumber(issueSubset.size)} تحویل")
                        }
                    }
                }
            }
        }

        // JSON Backup & Restore Section (Transfer between devices / archiving)
        item {
            Text(
                text = "پشتیبان‌گیری و انتقال کامل اطلاعات شعبه",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "فایل پشتیبان شامل کلیه اموال، پرسنل، واحدها، تیکت‌های تعمیراتی، نقشه شبکه و قطعات مصرفی همین شعبه است و روی گوشی یا تبلت دیگر به صورت کامل قابل بازیابی است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val code = activeBranch?.branchCode?.ifBlank { "branch" } ?: "branch"
                                exportBackupLauncher.launch("TaminNet_Backup_${code}.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_json_backup_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ذخیره فایل پشتیبان", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_json_backup_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بازیابی پشتیبان", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

private data class ReportActionSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun ReportActionCard(
    spec: ReportActionSpec,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(spec.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(spec.icon, contentDescription = null, tint = spec.accent, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = spec.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FilledTonalButton(
                onClick = spec.onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag(spec.tag),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = spec.accent.copy(alpha = 0.14f),
                    contentColor = spec.accent
                )
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تولید و اشتراک‌گذاری اکسل", fontWeight = FontWeight.Bold)
            }
        }
    }
}
