package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.MaintenanceTicketEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun MaintenanceTicketDialog(
    preselectedAsset: AssetEntity? = null,
    existingTicket: MaintenanceTicketEntity? = null,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()

    val repairTypeOptions = remember(allOptions) {
        val db = allOptions.filter { it.category == BranchPresets.OPT_REPAIR_TYPE }.map { it.optionValue }.distinct()
        if (db.isNotEmpty()) db else BranchPresets.repairTypes
    }
    val vendorOptions = remember(allOptions) {
        val db = allOptions.filter { it.category == BranchPresets.OPT_REPAIR_VENDOR }.map { it.optionValue }.distinct()
        if (db.isNotEmpty()) db else BranchPresets.repairVendors
    }

    val isEdit = existingTicket != null

    var selectedAsset by remember {
        mutableStateOf(
            preselectedAsset ?: existingTicket?.let { tk -> allAssets.find { it.id == tk.assetId } }
        )
    }
    var assetSearch by remember { mutableStateOf("") }
    var isGeneralInfraTicket by remember { mutableStateOf(existingTicket != null && existingTicket.assetId == 0L) }
    var generalTitle by remember { mutableStateOf(existingTicket?.assetTitle ?: "زیرساخت شبکه / سرور شعبه") }
    var generalLocation by remember {
        mutableStateOf(existingTicket?.locationName ?: allLocations.firstOrNull()?.name ?: "اتاق سرور")
    }

    var issueDescription by remember { mutableStateOf(existingTicket?.issueDescription.orEmpty()) }
    var repairType by remember {
        mutableStateOf(existingTicket?.repairType ?: repairTypeOptions.firstOrNull() ?: "سخت‌افزاری")
    }
    var priority by remember { mutableStateOf(existingTicket?.priority ?: "عادی") }
    var repairLocation by remember {
        mutableStateOf(
            when (existingTicket?.repairLocation?.trim()) {
                "ارسال به بیرون", "برون‌سپاری" -> "برون‌سپاری"
                else -> "درون‌سازمانی"
            }
        )
    }
    var vendor by remember {
        mutableStateOf(existingTicket?.vendorOrServiceCenter ?: vendorOptions.firstOrNull() ?: "واحد IT شعبه")
    }
    var status by remember {
        mutableStateOf(
            when (existingTicket?.status?.trim()) {
                "ارسال به بیرون" -> "در حال تعمیر"
                null, "" -> "در انتظار تعمیر"
                else -> existingTicket.status
            }
        )
    }
    var costStr by remember { mutableStateOf(existingTicket?.costAmount?.takeIf { it > 0 }?.toString().orEmpty()) }
    var solutionNotes by remember { mutableStateOf(existingTicket?.solutionNotes.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    val matchingAssets = remember(allAssets, assetSearch) {
        val q = DateUtils.toEnglishDigits(assetSearch).trim()
        if (q.isEmpty()) allAssets.take(12)
        else allAssets.filter {
            it.assetCode.contains(q, ignoreCase = true) ||
                it.brand.contains(q, ignoreCase = true) ||
                it.model.contains(q, ignoreCase = true) ||
                it.caseName.contains(q, ignoreCase = true) ||
                it.currentEmployeeName.contains(q, ignoreCase = true) ||
                it.currentLocationName.contains(q, ignoreCase = true)
        }.take(12)
    }

    val faultSuggestions = remember(selectedAsset?.category) {
        BranchPresets.commonFaultsForCategory(selectedAsset?.category ?: "سایر")
    }

    fun formatAssetTitle(a: AssetEntity): String =
        if (a.category == "کامپیوتر" && a.computerType == "کیس") {
            "کیس ${a.caseName.ifBlank { a.cpuType }}".trim()
        } else {
            "${a.category} ${a.brand} ${a.model}".trim()
        }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isEdit) "ویرایش تیکت ${existingTicket?.ticketNumber}" else "ثبت گزارش خرابی / سرویس PM",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = activeBranch?.branchName ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Asset Picker
                    if (!isEdit && preselectedAsset == null) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("۱. انتخاب تجهیز معیوب", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                FilterChip(
                                    selected = isGeneralInfraTicket,
                                    onClick = {
                                        isGeneralInfraTicket = !isGeneralInfraTicket
                                        if (isGeneralInfraTicket) selectedAsset = null
                                    },
                                    label = { Text("خرابی عمومی شعبه", style = MaterialTheme.typography.labelSmall) }
                                )
                            }

                            if (isGeneralInfraTicket) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = generalTitle,
                                    onValueChange = { generalTitle = it },
                                    label = { Text("عنوان بخش / زیرساخت") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = generalLocation,
                                    onValueChange = { generalLocation = it },
                                    label = { Text("واحد / محل") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = assetSearch,
                                    onValueChange = { assetSearch = it },
                                    placeholder = { Text("جستجو کد اموال، برند، همکار...") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                if (matchingAssets.isEmpty()) {
                                    Text(
                                        text = "تجهیزی در شعبه یافت نشد. گزینه «خرابی عمومی شعبه» را انتخاب کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(matchingAssets, key = { it.id }) { a ->
                                            val isSel = selectedAsset?.id == a.id
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { selectedAsset = a }
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                    Text(
                                                        text = a.assetCode,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = formatAssetTitle(a),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (selectedAsset != null || existingTicket != null) {
                        item {
                            val title = selectedAsset?.let { "${formatAssetTitle(it)} (${it.assetCode})" }
                                ?: "${existingTicket?.assetTitle} (${existingTicket?.assetCode})"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Devices, contentDescription = null, tint = StatusInfo)
                                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }

                    // 2. 1-Tap Category-Specific Common Fault Chips + Description
                    item {
                        Text("۲. شرح ایراد / درخواست", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(faultSuggestions) { fault ->
                                AssistChip(
                                    onClick = { issueDescription = fault },
                                    label = { Text(fault, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = issueDescription,
                            onValueChange = { issueDescription = it },
                            label = { RequiredFieldLabel("شرح مشکل / خرابی") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ticket_issue_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // 3. Priority & Dynamic Repair Type
                    item {
                        Text("اولویت و نوع سرویس:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BranchPresets.repairPriorities.forEach { p ->
                                FilterChip(
                                    selected = priority == p,
                                    onClick = { priority = p },
                                    label = { Text(p) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = when (p) {
                                            "حیاتی" -> StatusError
                                            "فوری" -> StatusWarning
                                            else -> BrandNavyPrimary
                                        },
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(repairTypeOptions) { rt ->
                                FilterChip(
                                    selected = repairType == rt,
                                    onClick = { repairType = rt },
                                    label = { Text(rt, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    // 4. Dynamic Service Center & Repair Location
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BranchPresets.repairLocations.forEach { loc ->
                                FilterChip(
                                    selected = repairLocation == loc,
                                    onClick = { repairLocation = loc },
                                    label = { Text(loc) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(vendorOptions) { v ->
                                FilterChip(
                                    selected = vendor == v,
                                    onClick = { vendor = v },
                                    label = { Text(v, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = vendor,
                            onValueChange = { vendor = it },
                            label = { Text("نام تعمیرگاه / پیمانکار") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // 5. Status, Solution & Cost
                    item {
                        Text("وضعیت فعلی تیکت:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BranchPresets.maintenanceTicketStatuses) { st ->
                                FilterChip(
                                    selected = status == st,
                                    onClick = { status = st },
                                    label = { Text(st, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (st == "تکمیل شده") StatusSuccess else BrandTealSecondary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    item {
                        Text("نتیجه اقدام / راه‌حل:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BranchPresets.commonSolutions) { sol ->
                                AssistChip(
                                    onClick = { solutionNotes = sol },
                                    label = { Text(sol, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = solutionNotes,
                            onValueChange = { solutionNotes = it },
                            label = { Text("شرح اقدام انجام‌شده") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = costStr,
                            onValueChange = { costStr = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() } },
                            label = { Text("هزینه تعمیر به تومان") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEdit && existingTicket != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف تیکت", tint = StatusError)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("انصراف")
                    }
                    val canSave = issueDescription.isNotBlank() && (isEdit || isGeneralInfraTicket || selectedAsset != null)
                    Button(
                        onClick = {
                            val assetRef = selectedAsset
                            val branchId = activeBranch?.id ?: existingTicket?.branchId ?: 0L
                            // Leave blank on create so AssetRepository generates sequential TK-<branchCode>-0001
                            val ticketNumber = existingTicket?.ticketNumber.orEmpty()

                            val payload = MaintenanceTicketEntity(
                                id = existingTicket?.id ?: 0L,
                                branchId = branchId,
                                ticketNumber = ticketNumber,
                                assetId = assetRef?.id ?: existingTicket?.assetId ?: 0L,
                                assetCode = assetRef?.assetCode ?: existingTicket?.assetCode ?: "INFRA",
                                assetTitle = assetRef?.let { formatAssetTitle(it) }
                                    ?: existingTicket?.assetTitle
                                    ?: generalTitle.trim().ifBlank { "زیرساخت شعبه" },
                                employeeName = assetRef?.currentEmployeeName
                                    ?: existingTicket?.employeeName
                                    ?: "واحد فناوری اطلاعات",
                                locationName = assetRef?.currentLocationName
                                    ?: existingTicket?.locationName
                                    ?: generalLocation.trim().ifBlank { "اتاق سرور" },
                                issueDescription = issueDescription.trim(),
                                repairType = repairType,
                                repairLocation = repairLocation,
                                vendorOrServiceCenter = vendor.trim(),
                                priority = priority,
                                status = status,
                                sentDate = existingTicket?.sentDate ?: System.currentTimeMillis(),
                                returnDate = if (status == "تکمیل شده") System.currentTimeMillis() else existingTicket?.returnDate,
                                costAmount = costStr.toLongOrNull() ?: 0L,
                                solutionNotes = solutionNotes.trim()
                            )
                            viewModel.saveTicket(payload)
                        },
                        enabled = canSave,
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("save_ticket_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
                    ) {
                        Text(if (isEdit) "ذخیره تغییرات" else "ثبت تیکت")
                    }
                }
            }
        }
    }

    if (confirmDelete && existingTicket != null) {
        ConfirmActionDialog(
            title = "حذف تیکت ${existingTicket.ticketNumber}",
            message = "آیا از حذف دائمی این تیکت تعمیراتی اطمینان دارید؟",
            confirmText = "بله، حذف تیکت",
            isDestructive = true,
            onConfirm = { viewModel.deleteTicket(existingTicket) },
            onDismiss = { confirmDelete = false }
        )
    }
}
