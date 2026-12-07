package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.Assets
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.GraphicalTimelineItem
import com.example.ui.components.ModernRtlDialog
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun AssetDetailAndTimelineDialog(
    asset: Assets,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val logs by remember(asset.id) { viewModel.getAssetLogs(asset.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val tickets by remember(asset.id) { viewModel.getAssetTickets(asset.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val maintenanceLogs by remember(asset.id) { viewModel.getAssetMaintenanceLogs(asset.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var confirmDelete by remember { mutableStateOf(false) }
    var showQuickLogField by remember { mutableStateOf(false) }
    var quickLogNote by remember { mutableStateOf("") }

    val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
    val isServer = (asset.category == "کامپیوتر" || asset.category == "تجهیزات شبکه") && asset.computerType == "سرور"
    val isComputerFamily = asset.category == "کامپیوتر" || asset.category == "تبلت و لپ‌تاپ" || isServer

    val headerTitle = if (isPcCase) {
        listOfNotNull("کیس کامپیوتر", asset.caseName.takeIf { it.isNotBlank() }).joinToString(" | ")
    } else {
        "${asset.category} ${asset.brand} ${asset.model}".trim()
    }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 600.dp)
                .fillMaxHeight(0.91f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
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
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (asset.hasAssetTag) {
                                "کد اموال: ${asset.assetCode} | ${asset.status}"
                            } else {
                                "فاقد برچسب اموال (${asset.assetCode}) | ${asset.status}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Technical Identity Card (#14, #18: strictly category-gated specs!)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "شناسنامه فنی و استقرار",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                DetailPair(
                                    "وضعیت برچسب اموال",
                                    if (asset.hasAssetTag) "دارای برچسب اموال" else "فاقد برچسب اموال"
                                )
                                DetailPair(
                                    if (asset.hasAssetTag) "کد اموال" else "شناسه پیگیری داخلی",
                                    asset.assetCode,
                                    mono = true
                                )
                                DetailPair("شماره سریال", asset.serialNumber.ifBlank { "---" }, mono = true)
                                DetailPair("تحویل‌گیرنده", asset.currentEmployeeName.ifBlank { "موجود در انبار" })
                                DetailPair("واحد استقرار", asset.currentLocationName)
                                if (asset.computerType.isNotBlank()) DetailPair("زیرگروه", asset.computerType)

                                // Category-gated technical specs
                                if (isPcCase && asset.caseName.isNotBlank()) {
                                    DetailPair("نام کیس", asset.caseName)
                                }
                                if ((asset.category == "کامپیوتر" || isServer) && asset.motherboard.isNotBlank()) {
                                    DetailPair("مادربورد", asset.motherboard)
                                }
                                if (isComputerFamily) {
                                    if (asset.cpuType.isNotBlank()) DetailPair("پردازنده", "${asset.cpuType} ${asset.cpuSeries}".trim())
                                    if (asset.ramSize.isNotBlank()) DetailPair("حافظه RAM", asset.ramSize)
                                    if (asset.storageDetails.isNotBlank()) DetailPair("ذخیره‌سازی", asset.storageDetails)
                                }
                                if (asset.category == "مانیتور" && asset.screenSize.isNotBlank()) {
                                    DetailPair("ابعاد نمایشگر", asset.screenSize)
                                }
                                if (asset.category == "UPS" && asset.powerRating.isNotBlank()) {
                                    DetailPair("توان برق / UPS", asset.powerRating)
                                }
                                if (asset.category == "تلفن VoIP" && asset.voipExtension.isNotBlank()) {
                                    DetailPair("داخلی VoIP", DateUtils.toPersianDigits(asset.voipExtension))
                                }

                                if (asset.networkNode.isNotBlank()) DetailPair("نود شبکه", asset.networkNode, mono = true)
                                if (asset.ipAddress.isNotBlank()) {
                                    DetailPair(if (asset.secondaryIpAddress.isNotBlank()) "آدرس IP شعبه اصلی" else "آدرس IP", asset.ipAddress, mono = true)
                                }
                                if (asset.secondaryIpAddress.isNotBlank()) DetailPair("آدرس IP شعبه ادغامی", asset.secondaryIpAddress, mono = true)
                                if (asset.macAddress.isNotBlank()) DetailPair("آدرس MAC", asset.macAddress, mono = true)
                                if (asset.notes.isNotBlank()) DetailPair("یادداشت", asset.notes)
                            }
                        }
                    }

                    // Quick Action Strip
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    viewModel.showTransferDialog.value = asset
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("انتقال", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    viewModel.showAddTicketDialog.value = asset
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusWarning),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ثبت خرابی", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    viewModel.showAddEditAssetDialog.value = asset
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ویرایش", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { viewModel.exportAssetHandoverReceipt(asset) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("asset_detail_handover_excel_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = BrandTealSecondary.copy(alpha = 0.14f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = BrandTealSecondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("صدور صورتجلسه اکسل تحویل اموال (.xlsx)", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // 1. Graphical Timeline: Maintenance Tickets (#27)
                    item {
                        Text(
                            text = "تایم‌لاین تعمیرات و خرابی (${DateUtils.formatNumber(tickets.size)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (tickets.isEmpty()) {
                        item {
                            Text(
                                text = "هیچ تیکت خرابی برای این تجهیز ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        itemsIndexed(tickets, key = { _, tk -> "tk_${tk.id}" }) { idx, tk ->
                            val accent = if (tk.status == "تکمیل شده") StatusSuccess else StatusWarning
                            GraphicalTimelineItem(
                                title = "${tk.ticketNumber} | ${tk.status}",
                                subtitle = tk.issueDescription,
                                dateText = DateUtils.formatShamsiDate(tk.sentDate),
                                icon = if (tk.status == "تکمیل شده") Icons.Rounded.Check else Icons.Rounded.Build,
                                accentColor = accent,
                                isFirst = idx == 0,
                                isLast = idx == tickets.lastIndex,
                                badgeText = "${tk.repairType} | اولویت ${tk.priority}",
                                footerText = tk.solutionNotes.takeIf { it.isNotBlank() }?.let { "اقدام انجام‌شده: $it" }
                            )
                        }
                    }

                    // 2. Graphical Timeline: Granular MaintenanceLogs (#27)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تایم‌لاین سرویس و نگهداری (${DateUtils.formatNumber(maintenanceLogs.size)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = { showQuickLogField = !showQuickLogField },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ثبت لاگ سرویس", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (showQuickLogField) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = quickLogNote,
                                    onValueChange = { quickLogNote = it },
                                    placeholder = { Text("شرح سرویس دوره‌ای / اقدام فنی...", style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Button(
                                    onClick = {
                                        if (quickLogNote.isNotBlank()) {
                                            viewModel.addMaintenanceLog(
                                                asset = asset,
                                                actionTitle = "سرویس و نگهداری ثبت‌شده",
                                                notes = quickLogNote
                                            )
                                            quickLogNote = ""
                                            showQuickLogField = false
                                        }
                                    },
                                    enabled = quickLogNote.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary)
                                ) {
                                    Text("ثبت")
                                }
                            }
                        }
                    }
                    if (maintenanceLogs.isEmpty()) {
                        item {
                            Text(
                                text = "هنوز لاگ سرویس یا تعمیراتی ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        itemsIndexed(maintenanceLogs, key = { _, mLog -> "ml_${mLog.id}" }) { idx, mLog ->
                            val metaFooter = listOfNotNull(
                                mLog.technicianName.takeIf { it.isNotBlank() }?.let { "تکنسین: $it" },
                                mLog.partsUsed.takeIf { it.isNotBlank() }?.let { "قطعات: $it" }
                            ).joinToString(" | ").takeIf { it.isNotBlank() }

                            GraphicalTimelineItem(
                                title = mLog.actionTitle,
                                subtitle = mLog.notes,
                                dateText = DateUtils.formatShamsiDate(mLog.loggedAt),
                                icon = Icons.Rounded.Handyman,
                                accentColor = BrandNavyPrimary,
                                isFirst = idx == 0,
                                isLast = idx == maintenanceLogs.lastIndex,
                                footerText = metaFooter
                            )
                        }
                    }

                    // 3. Graphical Timeline: Transfer History (#27)
                    item {
                        Text(
                            text = "تایم‌لاین نقل‌وانتقال و تحویل (${DateUtils.formatNumber(logs.size)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (logs.isEmpty()) {
                        item {
                            Text(
                                text = "سابقه‌ای برای انتقال ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        itemsIndexed(logs, key = { _, lg -> "lg_${lg.id}" }) { idx, log ->
                            GraphicalTimelineItem(
                                title = log.transferReason,
                                subtitle = "از: ${log.fromLocation} (${log.fromEmployeeName ?: "انبار"})  ←  به: ${log.toLocation} (${log.toEmployeeName ?: "انبار"})",
                                dateText = DateUtils.formatShamsiDate(log.transferDate),
                                icon = Icons.Rounded.SwapHoriz,
                                accentColor = BrandTealSecondary,
                                isFirst = idx == 0,
                                isLast = idx == logs.lastIndex,
                                footerText = log.documentNumber.takeIf { it.isNotBlank() }?.let { "شماره سند: ${DateUtils.toPersianDigits(it)}" }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = StatusError)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف دارایی", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
                    ) {
                        Text("بستن")
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmActionDialog(
            title = "حذف دارایی ${asset.assetCode}",
            message = "آیا از حذف کامل این تجهیز از اموال شعبه اطمینان دارید؟ در صورت اتصال به پچ‌پنل، پورت شبکه آن آزاد می‌شود و این عملیات قابل بازگشت نیست.",
            confirmText = "حذف قطعی",
            onConfirm = { viewModel.deleteAsset(asset) },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun DetailPair(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (mono) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                fontFamily = IranSansFontFamily,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
