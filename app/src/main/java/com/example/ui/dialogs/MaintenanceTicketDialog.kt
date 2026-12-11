package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.LocationEntity
import com.example.data.local.entities.MaintenanceTicketEntity
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactFieldLabel
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactPickerField
import com.example.ui.components.CompactSegmentedToggle
import com.example.ui.components.CompactTextField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchablePickerSheet
import com.example.ui.theme.LocalThemeExtras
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
    val extras = LocalThemeExtras.current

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
    var showAssetSheet by remember { mutableStateOf(false) }
    var showRepairTypeSheet by remember { mutableStateOf(false) }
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

    val faultSuggestions = remember(selectedAsset?.category) {
        BranchPresets.commonFaultsForCategory(selectedAsset?.category ?: "سایر")
    }

    fun formatAssetTitle(a: AssetEntity): String =
        if (a.category == "کامپیوتر" && a.computerType == "کیس") {
            "کیس ${a.caseName.ifBlank { a.cpuType }}".trim()
        } else {
            "${a.category} ${a.brand} ${a.model}".trim()
        }

    val canSave = issueDescription.isNotBlank() && (isEdit || isGeneralInfraTicket || selectedAsset != null)

    ModernFullScreenModal(
        title = if (isEdit) "ویرایش تیکت ${existingTicket?.ticketNumber}" else "ثبت گزارش خرابی / سرویس PM",
        subtitle = activeBranch?.let { BranchPresets.formatBranchTitle(it.branchName) },
        onDismissRequest = onDismiss,
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(
                        thickness = 0.65.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isEdit && existingTicket != null) {
                            IconButton(onClick = { confirmDelete = true }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف تیکت", tint = extras.error)
                            }
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("انصراف", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val assetRef = selectedAsset
                                val branchId = activeBranch?.id ?: existingTicket?.branchId ?: 0L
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
                                .heightIn(min = 46.dp)
                                .testTag("save_ticket_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEdit) "ذخیره تغییرات" else "ثبت تیکت", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: Faulty Asset or General Infra
            item {
                if (!isEdit && preselectedAsset == null) {
                    CompactFormCard(
                        title = "تجهیز معیوب / زیرساخت",
                        icon = Icons.Rounded.Devices,
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isGeneralInfraTicket) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = if (isGeneralInfraTicket) null else BorderStroke(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        isGeneralInfraTicket = !isGeneralInfraTicket
                                        if (isGeneralInfraTicket) selectedAsset = null
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 9.dp)
                                ) {
                                    Text(
                                        text = "خرابی عمومی",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isGeneralInfraTicket) MaterialTheme.colorScheme.onSecondary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    ) {
                        if (isGeneralInfraTicket) {
                            CompactTextField(
                                value = generalTitle,
                                onValueChange = { generalTitle = it },
                                label = "عنوان بخش / زیرساخت",
                                placeholder = "زیرساخت شبکه / سرور شعبه"
                            )
                            CompactAutocompleteField(
                                value = generalLocation,
                                onValueChange = { generalLocation = it },
                                suggestions = allLocations.map { it.name }.distinct(),
                                label = "واحد / محل",
                                placeholder = "اتاق سرور",
                                sheetTitle = "واحدها و اتاق‌های شعبه",
                                allowQuickAddLabel = "افزودن فوری واحد",
                                onQuickAddOption = { newLoc ->
                                    val clean = newLoc.trim()
                                    if (clean.isNotBlank() && allLocations.none { it.name.equals(clean, ignoreCase = true) }) {
                                        val inferredType = BranchPresets.inferLocationType(clean, false)
                                        viewModel.saveLocation(
                                            LocationEntity(
                                                branchId = activeBranch?.id ?: 0L,
                                                name = clean,
                                                floor = "همکف",
                                                building = "ساختمان مرکزی",
                                                isStorage = inferredType == "storage",
                                                locationType = inferredType
                                            )
                                        )
                                    }
                                }
                            )
                        } else if (allAssets.isEmpty()) {
                            Text(
                                text = "تجهیزی در شعبه یافت نشد. گزینه «خرابی عمومی» را فعال کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            CompactPickerField(
                                value = selectedAsset?.let { "${it.assetCode} | ${formatAssetTitle(it)}" }.orEmpty(),
                                subtitle = selectedAsset?.let { a ->
                                    listOfNotNull(
                                        a.currentEmployeeName.takeIf { it.isNotBlank() },
                                        a.currentLocationName.takeIf { it.isNotBlank() }
                                    ).joinToString(" | ").ifBlank { null }
                                },
                                placeholder = "انتخاب تجهیز معیوب از فهرست اموال",
                                onClick = { showAssetSheet = true },
                                label = "تجهیز معیوب",
                                required = true,
                                leadingIcon = Icons.Rounded.Devices,
                                leadingTint = MaterialTheme.colorScheme.primary,
                                isHighlighted = selectedAsset != null,
                                testTagName = "ticket_asset_picker_btn"
                            )
                        }
                    }
                } else if (selectedAsset != null || existingTicket != null) {
                    val title = selectedAsset?.let { "${formatAssetTitle(it)} | ${it.assetCode}" }
                        ?: "${existingTicket?.assetTitle} | ${existingTicket?.assetCode}"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Devices, contentDescription = null, tint = extras.info, modifier = Modifier.size(18.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Card 2: Issue Description, Priority & Repair Type
            item {
                CompactFormCard(
                    title = "شرح ایراد و اولویت",
                    icon = Icons.Rounded.BuildCircle
                ) {
                    CompactAutocompleteField(
                        value = issueDescription,
                        onValueChange = { issueDescription = it },
                        suggestions = faultSuggestions,
                        label = "شرح مشکل / خرابی",
                        required = true,
                        placeholder = "شرح مختصر ایراد یا درخواست سرویس...",
                        sheetTitle = "ایرادهای پرتکرار",
                        maxQuickPicks = 3,
                        singleLine = false,
                        minLines = 2,
                        inputTestTag = "ticket_issue_input"
                    )

                    CompactFieldLabel(text = "اولویت رسیدگی")
                    CompactSegmentedToggle(
                        options = BranchPresets.repairPriorities.map { it to it },
                        selectedKey = priority,
                        onSelect = { priority = it },
                        selectedColors = mapOf(
                            "حیاتی" to extras.error,
                            "فوری" to extras.warning,
                            "عادی" to MaterialTheme.colorScheme.primary
                        )
                    )

                    CompactPickerField(
                        value = repairType,
                        placeholder = "انتخاب نوع سرویس",
                        onClick = { showRepairTypeSheet = true },
                        label = "نوع سرویس",
                        leadingIcon = Icons.Rounded.Handyman,
                        leadingTint = MaterialTheme.colorScheme.secondary,
                        isHighlighted = repairType.isNotBlank(),
                        testTagName = "ticket_repair_type_picker"
                    )
                }
            }

            // Card 3: Repair Location & Vendor
            item {
                CompactFormCard(
                    title = "مرکز تعمیر و پیمانکار",
                    icon = Icons.Rounded.Warehouse
                ) {
                    CompactFieldLabel(text = "محل انجام تعمیر")
                    CompactSegmentedToggle(
                        options = BranchPresets.repairLocations.map { it to it },
                        selectedKey = repairLocation,
                        onSelect = { repairLocation = it }
                    )

                    CompactAutocompleteField(
                        value = vendor,
                        onValueChange = { vendor = it },
                        suggestions = vendorOptions,
                        label = "نام تعمیرگاه / پیمانکار",
                        placeholder = "واحد IT شعبه",
                        sheetTitle = "تعمیرگاه‌ها و پیمانکاران",
                        allowQuickAddLabel = "افزودن فوری تعمیرگاه",
                        onQuickAddOption = { newVendor ->
                            viewModel.addConfigOption(BranchPresets.OPT_REPAIR_VENDOR, "ALL", newVendor)
                        }
                    )
                }
            }

            // Card 4: Status, Solution & Cost
            item {
                CompactFormCard(
                    title = "وضعیت تیکت و نتیجه اقدام",
                    icon = Icons.Rounded.Assessment
                ) {
                    CompactFieldLabel(text = "وضعیت فعلی تیکت")
                    CompactSegmentedToggle(
                        options = BranchPresets.maintenanceTicketStatuses.map { it to it },
                        selectedKey = status,
                        onSelect = { status = it },
                        selectedColors = mapOf(
                            "در انتظار تعمیر" to extras.info,
                            "در حال تعمیر" to extras.warning,
                            "تکمیل شده" to extras.success
                        ),
                        testTagPrefix = "ticket_status_"
                    )

                    CompactAutocompleteField(
                        value = solutionNotes,
                        onValueChange = { solutionNotes = it },
                        suggestions = BranchPresets.commonSolutions,
                        label = "شرح اقدام انجام‌شده / راه‌حل",
                        placeholder = "قطعه تعویض یا سرویس انجام‌شده...",
                        sheetTitle = "اقدامات متداول تعمیرات",
                        singleLine = false,
                        minLines = 2
                    )

                    CompactTextField(
                        value = costStr,
                        onValueChange = { costStr = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() } },
                        label = "هزینه تعمیر (تومان)",
                        placeholder = "0",
                        isLtr = true,
                        isMonospace = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }
    }

    if (showAssetSheet) {
        SearchablePickerSheet(
            title = "انتخاب تجهیز معیوب",
            subtitle = "${DateUtils.formatNumber(allAssets.size)} تجهیز ثبت‌شده",
            options = allAssets.map { a ->
                PickerOptionItem(
                    id = a.id.toString(),
                    title = "${a.assetCode} | ${formatAssetTitle(a)}",
                    subtitle = listOfNotNull(
                        a.currentEmployeeName.takeIf { it.isNotBlank() },
                        a.currentLocationName.takeIf { it.isNotBlank() }
                    ).joinToString(" | ").ifBlank { null },
                    badge = a.category
                )
            },
            selectedId = selectedAsset?.id?.toString(),
            onSelect = { opt ->
                selectedAsset = allAssets.find { it.id.toString() == opt.id }
            },
            onDismiss = { showAssetSheet = false },
            searchPlaceholder = "جستجو کد اموال، برند، مدل یا همکار..."
        )
    }

    if (showRepairTypeSheet) {
        SearchablePickerSheet(
            title = "انتخاب نوع سرویس",
            subtitle = "${DateUtils.formatNumber(repairTypeOptions.size)} گزینه | قابلیت افزودن فوری",
            options = repairTypeOptions.map { PickerOptionItem(id = it, title = it) },
            selectedId = repairType,
            onSelect = { repairType = it.id },
            onDismiss = { showRepairTypeSheet = false },
            searchPlaceholder = "جستجو یا تایپ نوع سرویس جدید...",
            allowCustomEntryLabel = "افزودن فوری نوع سرویس",
            onCustomEntry = { newType ->
                val clean = newType.trim()
                if (clean.isNotBlank()) {
                    viewModel.addConfigOption(BranchPresets.OPT_REPAIR_TYPE, "ALL", clean)
                    repairType = clean
                }
            }
        )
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
