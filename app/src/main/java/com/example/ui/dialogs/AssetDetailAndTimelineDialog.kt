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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.Assets
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.GraphicalTimelineItem
import com.example.ui.components.ModernCard
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.theme.*
import com.example.utils.BranchPresets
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
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val allAssets by viewModel.allAssets.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val extras = LocalThemeExtras.current

    val employeesById = remember(allEmployees) { allEmployees.associateBy { it.id } }
    val effectiveVoipExtension = remember(asset, employeesById) {
        BranchPresets.resolveEffectiveVoipExtension(asset, employeesById)
    }
    val passThroughPartner = remember(asset, allAssets) {
        if (asset.networkNode.isBlank()) null
        else allAssets.firstOrNull {
            it.id != asset.id &&
                it.networkNode.equals(asset.networkNode.trim(), ignoreCase = true)
        }
    }

    var confirmDelete by remember { mutableStateOf(false) }
    var showQuickLogField by remember { mutableStateOf(false) }
    var quickLogNote by remember { mutableStateOf("") }

    val normCat = BranchPresets.normalizeCategoryKey(asset.category)
    val isPcCase = normCat == "کامپیوتر" && asset.computerType == "کیس"
    val isComputerFamily = normCat == "کامپیوتر" || normCat == "موبایل و تبلت"

    val headerTitle = remember(asset) { BranchPresets.buildAssetDisplayTitle(asset) }
    val (statusColor, statusBg) = when {
        asset.status.startsWith("فعال") -> extras.success to extras.successContainer
        asset.status.contains("انبار") -> extras.info to extras.infoContainer
        asset.status.contains("تعمیر") -> extras.warning to extras.warningContainer
        else -> extras.error to extras.errorContainer
    }

    ModernFullScreenModal(
        onDismissRequest = onDismiss,
        title = headerTitle,
        subtitle = if (asset.hasAssetTag) "کد اموال: ${asset.assetCode}" else "فاقد برچسب (${asset.assetCode})",
        actions = {
            IconButton(
                onClick = {
                    onDismiss()
                    viewModel.showAddEditAssetDialog.value = asset
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "ویرایش",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف دارایی",
                    tint = extras.error
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Status + Primary Quick Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statusBg
                        ) {
                            Text(
                                text = asset.status,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Text(
                            text = asset.category + (asset.computerType.takeIf { it.isNotBlank() }?.let { " | $it" } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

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
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("انتقال", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                onDismiss()
                                viewModel.showAddTicketDialog.value = asset
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extras.warning,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ثبت خرابی", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = {
                                onDismiss()
                                viewModel.showAddEditAssetDialog.value = asset
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ویرایش", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    FilledTonalButton(
                        onClick = { viewModel.exportAssetHandoverReceipt(asset) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("asset_detail_handover_excel_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("صدور صورتجلسه اکسل تحویل اموال (.xlsx)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Technical Identity Card
            item {
                ModernCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        DetailPair("شماره سریال", BranchPresets.isolateLtr(asset.serialNumber).ifBlank { "---" }, mono = true)
                        DetailPair("تحویل‌گیرنده", asset.currentEmployeeName.ifBlank { "موجود در انبار" })
                        DetailPair("واحد استقرار", asset.currentLocationName)
                        if (asset.computerType.isNotBlank()) DetailPair("زیرگروه", asset.computerType)

                        if (isPcCase && asset.caseName.isNotBlank()) {
                            DetailPair("برند کیس", BranchPresets.isolateLtr(asset.caseName))
                        }
                        if (normCat == "کامپیوتر" && asset.motherboard.isNotBlank()) {
                            DetailPair("مادربورد", BranchPresets.isolateLtr(asset.motherboard))
                        }
                        if (isComputerFamily) {
                            if (asset.cpuType.isNotBlank()) DetailPair("پردازنده", BranchPresets.isolateLtr("${asset.cpuType} ${asset.cpuSeries}".trim()))
                            if (asset.ramSize.isNotBlank()) DetailPair("حافظه RAM", BranchPresets.isolateLtr(asset.ramSize))
                            if (asset.storageDetails.isNotBlank()) DetailPair("ذخیره‌سازی", BranchPresets.isolateLtr(asset.storageDetails))
                        }
                        if (normCat == "مانیتور" && asset.screenSize.isNotBlank()) {
                            DetailPair("سایز نمایشگر", BranchPresets.isolateLtr(asset.screenSize))
                        }
                        if (normCat == "نظارتی" && asset.computerType == "تلویزیون" && asset.screenSize.isNotBlank()) {
                            DetailPair("سایز تلویزیون", BranchPresets.isolateLtr(asset.screenSize))
                        }
                        if (normCat == "ذخیره‌ساز" && asset.storageDetails.isNotBlank()) {
                            DetailPair("ظرفیت ذخیره‌ساز", BranchPresets.isolateLtr(asset.storageDetails))
                        }
                        if (normCat == "یو‌پی‌اس" && asset.powerRating.isNotBlank()) {
                            DetailPair("توان یو‌پی‌اس", BranchPresets.isolateLtr(asset.powerRating))
                        }
                        if (BranchPresets.isVoipPhone(asset.category, asset.computerType) && effectiveVoipExtension.isNotBlank()) {
                            DetailPair("داخلی VoIP", DateUtils.toPersianDigits(effectiveVoipExtension))
                        }

                        if (asset.networkNode.isNotBlank()) DetailPair("نود شبکه", asset.networkNode, mono = true)
                        if (asset.hostName.isNotBlank()) {
                            DetailPair(
                                label = "نام سیستم (Hostname)",
                                value = asset.hostName,
                                mono = true,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(asset.hostName))
                                    viewModel.showToast("نام سیستم (${asset.hostName}) کپی شد.")
                                }
                            )
                        }
                        val displayPrimaryIp = BranchPresets.formatIpDisplay(asset.ipAddress, asset.ipMode)
                        if (displayPrimaryIp.isNotBlank()) {
                            val copyableIp = BranchPresets.extractPlainIpForCopy(asset.ipAddress)
                            DetailPair(
                                label = if (asset.secondaryIpAddress.isNotBlank()) "آدرس IP شعبه اصلی" else "آدرس IP",
                                value = displayPrimaryIp,
                                mono = true,
                                onCopy = if (copyableIp.isNotBlank()) {
                                    {
                                        clipboard.setText(AnnotatedString(copyableIp))
                                        viewModel.showToast("آدرس IP ($copyableIp) کپی شد.")
                                    }
                                } else null
                            )
                        }
                        if (asset.secondaryIpAddress.isNotBlank()) {
                            DetailPair(
                                label = "آدرس IP شعبه ادغامی",
                                value = asset.secondaryIpAddress,
                                mono = true,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(asset.secondaryIpAddress))
                                    viewModel.showToast("آدرس IP ادغامی (${asset.secondaryIpAddress}) کپی شد.")
                                }
                            )
                        }
                        if (passThroughPartner != null) {
                            val partnerIsVoip = BranchPresets.isVoipPhone(passThroughPartner.category, passThroughPartner.computerType)
                            val partnerTitle = if (partnerIsVoip) {
                                "تلفن VoIP مشترک روی نود ${asset.networkNode}"
                            } else {
                                "سیستم دیتا عبوری روی نود ${asset.networkNode}"
                            }
                            val partnerIp = BranchPresets.formatIpDisplay(passThroughPartner.ipAddress, passThroughPartner.ipMode)
                                .ifBlank { if (partnerIsVoip) "DHCP" else "" }
                            val partnerExt = if (partnerIsVoip) {
                                BranchPresets.resolveEffectiveVoipExtension(passThroughPartner, employeesById)
                            } else ""
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (partnerIsVoip) Icons.Rounded.Call else Icons.Rounded.Computer,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = partnerTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Text(
                                        text = listOfNotNull(
                                            passThroughPartner.assetCode.takeIf { it.isNotBlank() }?.let { BranchPresets.isolateLtr(it) },
                                            BranchPresets.isolateLtr("${passThroughPartner.brand} ${passThroughPartner.model}".trim()).ifBlank { passThroughPartner.category },
                                            partnerExt.takeIf { it.isNotBlank() }?.let { "داخلی ${DateUtils.toPersianDigits(it)}" },
                                            partnerIp.takeIf { it.isNotBlank() }?.let { "IP: ${BranchPresets.isolateLtr(it)}" }
                                        ).joinToString(" | "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (asset.notes.isNotBlank()) DetailPair("یادداشت", asset.notes)
                    }
                }
            }

            // 1. Maintenance Tickets Timeline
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
                    val accent = if (tk.status == "تکمیل شده") extras.success else extras.warning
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

            // 2. Maintenance Logs Timeline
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
                            shape = RoundedCornerShape(14.dp)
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
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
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
                        accentColor = MaterialTheme.colorScheme.primary,
                        isFirst = idx == 0,
                        isLast = idx == maintenanceLogs.lastIndex,
                        footerText = metaFooter
                    )
                }
            }

            // 3. Transfer History Timeline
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
                        accentColor = MaterialTheme.colorScheme.secondary,
                        isFirst = idx == 0,
                        isLast = idx == logs.lastIndex,
                        footerText = log.documentNumber.takeIf { it.isNotBlank() }?.let { "شماره سند: ${DateUtils.toPersianDigits(it)}" }
                    )
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmActionDialog(
            title = "حذف دارایی ${asset.assetCode}",
            message = "آیا از حذف کامل این تجهیز از اموال شعبه اطمینان دارید؟ در صورت اتصال به پچ‌پنل، پورت شبکه آن آزاد می‌شود و این عملیات قابل بازگشت نیست.",
            confirmText = "حذف قطعی",
            onConfirm = {
                viewModel.deleteAsset(asset)
                onDismiss()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun DetailPair(
    label: String,
    value: String,
    mono: Boolean = false,
    onCopy: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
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
            if (onCopy != null) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "کپی $label",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
