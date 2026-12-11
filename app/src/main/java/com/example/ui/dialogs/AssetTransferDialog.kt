package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.LocationEntity
import com.example.ui.components.CompactFieldLabel
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactIpModeAndHostNameSection
import com.example.ui.components.CompactPickerField
import com.example.ui.components.CompactTextField
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.PatchPanelPortPickerField
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.components.SearchablePickerSheet
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun AssetTransferDialog(
    asset: AssetEntity,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allEmployees by viewModel.allEmployees.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val allNodes by viewModel.allBranchNodes.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()

    val reasonOptions = remember(allOptions) {
        val dbReasons = allOptions
            .filter { it.category == BranchPresets.OPT_TRANSFER_REASON }
            .map { it.optionValue }
            .distinct()
        if (dbReasons.isNotEmpty()) dbReasons else BranchPresets.transferReasons
    }

    var selectedEmployeeId by remember { mutableStateOf(asset.currentEmployeeId) }
    var selectedEmployeeName by remember { mutableStateOf(asset.currentEmployeeName) }
    var newLocation by remember { mutableStateOf(asset.currentLocationName) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showReasonSheet by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf(reasonOptions.firstOrNull() ?: "تخصیص به همکار") }
    var docNumber by remember { mutableStateOf("") }
    var newNetworkNode by remember { mutableStateOf(asset.networkNode) }
    var isDhcpMode by remember { mutableStateOf(BranchPresets.isDhcpMode(asset.ipMode, asset.ipAddress)) }
    var newIpAddress by remember { mutableStateOf(BranchPresets.normalizeIpValue(asset.ipAddress)) }
    var newSecondaryIpAddress by remember { mutableStateOf(asset.secondaryIpAddress) }
    val canDualIp = BranchPresets.supportsDualIp(asset.category, asset.computerType)
    val branchSecondarySubnet = activeBranch?.secondarySubnetPrefix.orEmpty().trim()
    val showSecondaryIpField = canDualIp && !isDhcpMode && (branchSecondarySubnet.isNotBlank() || newSecondaryIpAddress.isNotBlank())
    val hasRecipient = selectedEmployeeId != null ||
        selectedEmployeeName.trim().isNotBlank() ||
        BranchPresets.inferLocationType(newLocation, isStorage = false) == "technical"

    val assetsByNodeCode = remember(allAssets, asset.id) {
        allAssets
            .filter { it.id != asset.id && it.networkNode.isNotBlank() }
            .groupBy { it.networkNode.trim().uppercase() }
    }
    val selectableNodes = remember(allNodes, assetsByNodeCode, asset.networkNode, asset.category, asset.computerType) {
        val currentIsVoip = BranchPresets.isVoipPhone(asset.category, asset.computerType)
        val currentSupportsPassThrough = BranchPresets.supportsVoipPassThrough(asset.category)
        allNodes.mapNotNull { node ->
            val code = node.nodeCode.trim().uppercase()
            val others = assetsByNodeCode[code].orEmpty()
            when {
                node.status == "idle" && others.isEmpty() -> node to ""
                code.equals(asset.networkNode.trim(), ignoreCase = true) -> {
                    val tag = when {
                        others.any { BranchPresets.isVoipPhone(it.category, it.computerType) } -> "VoIP"
                        others.any { BranchPresets.supportsVoipPassThrough(it.category) } -> "PC"
                        else -> ""
                    }
                    node to tag
                }
                currentIsVoip && others.size == 1 && BranchPresets.supportsVoipPassThrough(others.first().category) ->
                    node to "PC"
                currentSupportsPassThrough && others.size == 1 && BranchPresets.isVoipPhone(others.first().category, others.first().computerType) ->
                    node to "VoIP"
                else -> null
            }
        }
    }

    val assetDisplayTitle = remember(asset) {
        if (asset.category == "کامپیوتر" && asset.computerType == "کیس") {
            "کیس ${asset.caseName.ifBlank { asset.cpuType }}".trim()
        } else {
            "${asset.brand} ${asset.model}".trim()
        }
    }

    ModernFullScreenModal(
        title = "انتقال و تحویل دارایی",
        subtitle = "${asset.assetCode} | $assetDisplayTitle",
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                val finalIp = if (!hasRecipient) "" else {
                                    if (isDhcpMode) BranchPresets.composeDhcpIp(BranchPresets.extractDhcpOptionalIp(newIpAddress))
                                    else newIpAddress.trim()
                                }
                                viewModel.transferAsset(
                                    asset = asset,
                                    newEmployeeId = selectedEmployeeId,
                                    newEmployeeName = selectedEmployeeName,
                                    newLocation = newLocation.trim().ifBlank { asset.currentLocationName },
                                    reason = reason,
                                    docNum = docNumber.trim(),
                                    newNetworkNode = if (hasRecipient) newNetworkNode.trim() else "",
                                    newIpAddress = finalIp,
                                    newSecondaryIpAddress = if (hasRecipient && canDualIp && !isDhcpMode) newSecondaryIpAddress.trim() else ""
                                )
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ثبت انتقال", fontWeight = FontWeight.Bold)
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
            // Card 1: Transfer Reason & Document
            item {
                CompactFormCard(
                    title = "علت جابجایی و مستندات",
                    icon = Icons.Rounded.SwapHoriz
                ) {
                    CompactPickerField(
                        value = reason,
                        placeholder = "انتخاب علت جابجایی",
                        onClick = { showReasonSheet = true },
                        label = "علت جابجایی",
                        leadingIcon = Icons.Rounded.SwapHoriz,
                        leadingTint = MaterialTheme.colorScheme.primary,
                        isHighlighted = reason.isNotBlank(),
                        testTagName = "transfer_reason_picker"
                    )

                    CompactTextField(
                        value = docNumber,
                        onValueChange = { docNumber = DateUtils.toEnglishDigits(it) },
                        label = "شماره صورتجلسه / نامه",
                        placeholder = "1404/2150",
                        isLtr = true,
                        isMonospace = true
                    )
                }
            }

            // Card 2: New Custodian & Destination Unit
            item {
                CompactFormCard(
                    title = "تحویل‌گیرنده و واحد مقصد",
                    icon = Icons.Rounded.Person
                ) {
                    CompactFieldLabel(text = "تحویل‌گیرنده جدید")
                    SearchableEmployeePicker(
                        employees = allEmployees,
                        selectedEmployeeId = selectedEmployeeId,
                        selectedEmployeeName = selectedEmployeeName,
                        allowStorageOption = true,
                        storageOptionLabel = "عودت به انبار فناوری اطلاعات",
                        onEmployeeSelected = { emp ->
                            if (emp == null) {
                                selectedEmployeeId = null
                                selectedEmployeeName = ""
                                newLocation = allLocations.firstOrNull { it.isStorage }?.name ?: "انبار فناوری اطلاعات"
                                newNetworkNode = ""
                            } else {
                                selectedEmployeeId = emp.id
                                selectedEmployeeName = emp.fullName
                                if (emp.defaultLocation.isNotBlank()) {
                                    newLocation = emp.defaultLocation
                                }
                            }
                        }
                    )

                    CompactPickerField(
                        value = newLocation,
                        placeholder = "انتخاب یا وارد کردن واحد مقصد",
                        onClick = { showLocationSheet = true },
                        label = "واحد مقصد",
                        leadingIcon = Icons.Rounded.MeetingRoom,
                        leadingTint = MaterialTheme.colorScheme.secondary,
                        isHighlighted = newLocation.isNotBlank()
                    )
                }
            }

            // Card 3: Network Update (when asset is networked and has a recipient)
            if ((asset.isNetworkEnabled || asset.networkNode.isNotBlank() || asset.ipAddress.isNotBlank() || asset.secondaryIpAddress.isNotBlank()) && hasRecipient) {
                item {
                    CompactFormCard(
                        title = "به‌روزرسانی نود و IP پس از جابجایی",
                        icon = Icons.Rounded.Lan
                    ) {
                        CompactIpModeAndHostNameSection(
                            subnetPrefix = activeBranch?.subnetPrefix ?: "172.31.",
                            ipAddress = newIpAddress,
                            onIpAddressChange = { newIpAddress = it },
                            isDhcpMode = isDhcpMode,
                            onDhcpModeChange = { isDhcpMode = it },
                            showHostName = false,
                            hostName = "",
                            onHostNameChange = {},
                            onCopyFeedback = { viewModel.showToast(it) },
                            secondarySubnetPrefix = branchSecondarySubnet,
                            secondaryIpAddress = newSecondaryIpAddress,
                            onSecondaryIpAddressChange = { newSecondaryIpAddress = it },
                            showSecondaryIp = showSecondaryIpField,
                            primaryIpTestTag = "transfer_primary_ip_input",
                            secondaryIpTestTag = "transfer_secondary_ip_input"
                        )

                        HorizontalDivider(
                            thickness = 0.65.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )

                        PatchPanelPortPickerField(
                            portCode = newNetworkNode,
                            onPortCodeChange = { newNetworkNode = it },
                            selectableNodes = selectableNodes,
                            label = "نود / پورت شبکه جدید",
                            allowDisconnectOption = true,
                            inputTestTag = "transfer_network_node_input"
                        )
                    }
                }
            }
        }
    }

    if (showReasonSheet) {
        SearchablePickerSheet(
            title = "انتخاب علت جابجایی",
            subtitle = "${DateUtils.formatNumber(reasonOptions.size)} گزینه | قابلیت افزودن فوری",
            options = reasonOptions.map { PickerOptionItem(id = it, title = it) },
            selectedId = reason,
            onSelect = { opt ->
                val r = opt.id
                reason = r
                if (r.contains("انبار")) {
                    selectedEmployeeId = null
                    selectedEmployeeName = ""
                    newLocation = allLocations.firstOrNull { it.isStorage }?.name ?: "انبار فناوری اطلاعات"
                    newNetworkNode = ""
                }
            },
            onDismiss = { showReasonSheet = false },
            searchPlaceholder = "جستجو یا تایپ علت جدید...",
            allowCustomEntryLabel = "افزودن فوری علت جابجایی",
            onCustomEntry = { custom ->
                val clean = custom.trim()
                if (clean.isNotBlank()) {
                    viewModel.addConfigOption(BranchPresets.OPT_TRANSFER_REASON, "ALL", clean)
                    reason = clean
                    if (clean.contains("انبار")) {
                        selectedEmployeeId = null
                        selectedEmployeeName = ""
                        newLocation = allLocations.firstOrNull { it.isStorage }?.name ?: "انبار فناوری اطلاعات"
                        newNetworkNode = ""
                    }
                }
            }
        )
    }

    if (showLocationSheet) {
        SearchablePickerSheet(
            title = "انتخاب واحد مقصد",
            subtitle = "${DateUtils.formatNumber(allLocations.size)} واحد ثبت‌شده | قابلیت افزودن فوری",
            options = allLocations.map { loc ->
                PickerOptionItem(
                    id = loc.name,
                    title = loc.name,
                    subtitle = listOfNotNull(
                        loc.floor.takeIf { it.isNotBlank() },
                        loc.building.takeIf { it.isNotBlank() }
                    ).joinToString(" | ").ifBlank { null },
                    badge = when (loc.locationType) {
                        "technical" -> "فنی"
                        "storage" -> "انبار"
                        else -> null
                    }
                )
            },
            selectedId = newLocation.takeIf { it.isNotBlank() },
            onSelect = { opt -> newLocation = opt.title },
            onDismiss = { showLocationSheet = false },
            searchPlaceholder = "جستجو یا تایپ نام واحد مقصد...",
            allowCustomEntryLabel = "افزودن فوری واحد",
            onCustomEntry = { custom ->
                val clean = custom.trim()
                if (clean.isNotBlank()) {
                    if (allLocations.none { it.name.equals(clean, ignoreCase = true) }) {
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
                    newLocation = clean
                }
            }
        )
    }
}
