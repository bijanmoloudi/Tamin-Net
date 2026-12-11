package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.LocationEntity
import com.example.data.local.entities.NetworkNodes
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactFieldLabel
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactIpModeAndHostNameSection
import com.example.ui.components.CompactPickerField
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.components.SearchablePickerSheet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalThemeExtras
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun EditNodeDialog(
    node: NetworkNodes,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allAssets by viewModel.allAssets.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val allLocations by viewModel.allLocations.collectAsStateWithLifecycle()
    val allOptions by viewModel.allOptions.collectAsStateWithLifecycle()
    val extras = LocalThemeExtras.current

    val rackOptions = remember(allOptions) {
        val dbRacks = allOptions
            .filter { it.category == BranchPresets.OPT_RACK }
            .map { it.optionValue }
            .distinctBy { it.trim().lowercase() }
        if (dbRacks.isNotEmpty()) dbRacks else BranchPresets.commonRacks
    }

    val employeesById = remember(allEmployees) { allEmployees.associateBy { it.id } }

    val initialPassThroughVoip = remember(node.nodeCode, node.connectedAssetId, node.secondaryConnectedAssetId, allAssets) {
        allAssets.firstOrNull {
            (node.secondaryConnectedAssetId != null && it.id == node.secondaryConnectedAssetId) ||
                (BranchPresets.isVoipPhone(it.category, it.computerType) &&
                    it.networkNode.trim().equals(node.nodeCode.trim(), ignoreCase = true) &&
                    it.id != node.connectedAssetId)
        }
    }

    var selectedAssetId by remember { mutableStateOf(node.connectedAssetId) }
    val selectedAsset = remember(selectedAssetId, allAssets) {
        allAssets.find { it.id == selectedAssetId }
    }
    var selectedVoipAssetId by remember { mutableStateOf(initialPassThroughVoip?.id) }
    val selectedVoipAsset = remember(selectedVoipAssetId, allAssets) {
        allAssets.find { it.id == selectedVoipAssetId }
    }

    var selectedEmployeeId by remember {
        mutableStateOf(
            allAssets.find { it.id == node.connectedAssetId }?.currentEmployeeId
                ?: allEmployees.find { node.locationOrUser.contains(it.fullName) }?.id
        )
    }
    val selectedEmployee = remember(selectedEmployeeId, allEmployees) {
        allEmployees.find { it.id == selectedEmployeeId }
    }

    var selectedLocationName by remember {
        mutableStateOf(
            allAssets.find { it.id == node.connectedAssetId }?.currentLocationName
                ?: allLocations.find { node.locationOrUser.contains(it.name) }?.name
                ?: ""
        )
    }

    var showAssetSheet by remember { mutableStateOf(false) }
    var showVoipSheet by remember { mutableStateOf(false) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showStatusSheet by remember { mutableStateOf(false) }

    var isDhcpMode by remember { mutableStateOf(BranchPresets.isDhcpIp(node.ipAddress)) }
    var ipAddress by remember { mutableStateOf(BranchPresets.normalizeIpValue(node.ipAddress)) }
    var secondaryIpAddress by remember { mutableStateOf(node.secondaryIpAddress) }
    var hostName by remember {
        mutableStateOf(
            node.hostName.ifBlank {
                allAssets.find { it.id == node.connectedAssetId }?.hostName.orEmpty()
            }
        )
    }
    var nodeStatus by remember {
        mutableStateOf(
            if (node.status in listOf("active", "idle", "reserved", "faulty")) node.status else "idle"
        )
    }
    var rackLocation by remember {
        mutableStateOf(node.rackLocation.ifBlank { rackOptions.firstOrNull() ?: "رک سوئیچ‌ها" })
    }
    val canNodeDualIp = selectedAsset?.let { BranchPresets.supportsDualIp(it.category, it.computerType) } ?: true
    val canNodeHostName = selectedAsset?.let { BranchPresets.supportsHostName(it.category, it.computerType) } ?: true
    val canPassThroughVoip = selectedAsset != null && BranchPresets.supportsVoipPassThrough(selectedAsset.category)
    val branchSecondarySubnet = activeBranch?.secondarySubnetPrefix.orEmpty().trim()
    val showSecondaryIpField = canNodeDualIp && !isDhcpMode && (branchSecondarySubnet.isNotBlank() || secondaryIpAddress.isNotBlank())

    val voipAssets = remember(allAssets) {
        allAssets.filter { BranchPresets.isVoipPhone(it.category, it.computerType) }
    }
    val hasAttachedAsset = node.connectedAssetId != null ||
        node.secondaryConnectedAssetId != null ||
        selectedAssetId != null ||
        selectedVoipAssetId != null

    fun formatAssetLabel(asset: AssetEntity): String {
        return "${BranchPresets.isolateLtr(asset.assetCode)} | ${BranchPresets.buildAssetDisplayTitle(asset)}"
    }

    ModernFullScreenModal(
        title = "پیکربندی نود شبکه ${node.nodeCode}",
        subtitle = "پچ‌پنل ${node.patchPanel} | پورت ${DateUtils.formatNumber(node.portNumber)}",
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
                                val cleanRack = rackLocation.trim()
                                if (cleanRack.isNotBlank() && rackOptions.none { it.equals(cleanRack, ignoreCase = true) }) {
                                    viewModel.addConfigOption(BranchPresets.OPT_RACK, "ALL", cleanRack)
                                }
                                val computedDeviceTitle = selectedAsset?.let { asset ->
                                    if (asset.category == "کامپیوتر" && asset.computerType == "کیس") {
                                        listOfNotNull(
                                            "کیس",
                                            asset.caseName.takeIf { it.isNotBlank() },
                                            asset.cpuType.takeIf { it.isNotBlank() }
                                        ).joinToString(" ")
                                    } else {
                                        "${asset.category} ${asset.brand} ${asset.model}".trim()
                                    }
                                }.orEmpty()
                                val computedUserLoc = listOfNotNull(
                                    selectedLocationName.takeIf { it.isNotBlank() },
                                    selectedEmployee?.fullName?.takeIf { it.isNotBlank() }
                                ).joinToString(" | ")

                                val finalIp = if (isDhcpMode) {
                                    BranchPresets.composeDhcpIp(BranchPresets.extractDhcpOptionalIp(ipAddress))
                                } else ipAddress.trim()
                                val finalSecondaryIp = if (canNodeDualIp && !isDhcpMode) secondaryIpAddress.trim() else ""
                                val finalHostName = if (canNodeHostName) BranchPresets.normalizeHostName(hostName) else ""

                                val effectiveStatus = if (
                                    (nodeStatus == "idle" || nodeStatus == "reserved") &&
                                    (selectedAssetId != null || selectedVoipAssetId != null)
                                ) "active" else if (
                                    nodeStatus == "idle" &&
                                    (finalIp.isNotBlank() || finalSecondaryIp.isNotBlank() || finalHostName.isNotBlank())
                                ) "active" else nodeStatus

                                viewModel.updateNodeDetails(
                                    node = node,
                                    connectedAssetId = selectedAssetId,
                                    device = computedDeviceTitle,
                                    ip = finalIp,
                                    secondaryIp = finalSecondaryIp,
                                    vlan = node.vlan,
                                    switchPort = node.switchPort,
                                    userLoc = computedUserLoc,
                                    rackLocation = cleanRack,
                                    explicitStatus = effectiveStatus,
                                    voipAssetId = if (canPassThroughVoip) selectedVoipAssetId else null,
                                    hostName = finalHostName,
                                    syncVoipPassThrough = true
                                )
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 46.dp)
                                .testTag("save_node_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ذخیره تنظیمات نود", fontWeight = FontWeight.Bold)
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
                .padding(innerPadding)
                .testTag("edit_node_dialog"),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary banner if Voice+Data Pass-Through is active
            if (selectedVoipAsset != null && canPassThroughVoip) {
                item {
                    val voipExt = BranchPresets.resolveEffectiveVoipExtension(selectedVoipAsset, employeesById)
                    val voipIpDisplay = BranchPresets.formatIpDisplay(selectedVoipAsset.ipAddress).ifBlank { BranchPresets.DHCP_IP_VALUE }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "تلفن VoIP عبوری روی این نود (Pass-Through)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                text = "${selectedVoipAsset.brand} ${selectedVoipAsset.model} (${selectedVoipAsset.assetCode})".trim(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val meta = listOfNotNull(
                                voipExt.takeIf { it.isNotBlank() }?.let { "داخلی: $it" },
                                "IP تلفن: $voipIpDisplay"
                            ).joinToString(" | ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Card 1: Connected Assets (Searchable Sheets instead of clunky ExposedDropdownMenuBox)
            item {
                CompactFormCard(
                    title = "تجهیزات متصل به پورت",
                    icon = Icons.Rounded.Devices
                ) {
                    if (allAssets.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extras.warningContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "هنوز تجهیزی در این شعبه ثبت نشده است. ابتدا تجهیز را در بخش «اموال» ثبت کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        CompactPickerField(
                            value = selectedAsset?.let { formatAssetLabel(it) }.orEmpty(),
                            subtitle = selectedAsset?.let { a ->
                                listOfNotNull(
                                    a.currentLocationName.takeIf { it.isNotBlank() },
                                    a.currentEmployeeName.takeIf { it.isNotBlank() }
                                ).joinToString(" | ").ifBlank { null }
                            },
                            placeholder = "بدون تجهیز (پورت آزاد)",
                            onClick = { showAssetSheet = true },
                            label = "تجهیز اصلی متصل",
                            leadingIcon = Icons.Rounded.Devices,
                            leadingTint = MaterialTheme.colorScheme.secondary,
                            isHighlighted = selectedAsset != null,
                            testTagName = "node_asset_dropdown"
                        )
                    }

                    if (canPassThroughVoip && voipAssets.isNotEmpty()) {
                        val voipLabel = selectedVoipAsset?.let { v ->
                            val ext = BranchPresets.resolveEffectiveVoipExtension(v, employeesById)
                            val extPart = if (ext.isNotBlank()) " | داخلی $ext" else ""
                            "${v.assetCode} | ${v.brand} ${v.model}$extPart".trim()
                        }.orEmpty()
                        CompactPickerField(
                            value = voipLabel,
                            placeholder = "بدون تلفن VoIP عبوری",
                            onClick = { showVoipSheet = true },
                            label = "تلفن VoIP عبوری (Pass-Through)",
                            leadingIcon = Icons.Rounded.Call,
                            leadingTint = MaterialTheme.colorScheme.secondary,
                            isHighlighted = selectedVoipAsset != null,
                            testTagName = "node_voip_dropdown"
                        )
                    }
                }
            }

            // Card 2: Custodian & Location
            item {
                CompactFormCard(
                    title = "همکار و واحد استقرار",
                    icon = Icons.Rounded.Person
                ) {
                    if (allEmployees.isEmpty()) {
                        Text(
                            text = "هنوز پرسنلی در این شعبه ثبت نشده است.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        CompactFieldLabel(text = "همکار / کاربر پورت")
                        SearchableEmployeePicker(
                            employees = allEmployees,
                            selectedEmployeeId = selectedEmployeeId,
                            selectedEmployeeName = selectedEmployee?.fullName.orEmpty(),
                            allowStorageOption = true,
                            storageOptionLabel = "بدون شخص انتخاب‌شده",
                            onEmployeeSelected = { emp ->
                                selectedEmployeeId = emp?.id
                                if (emp != null && selectedLocationName.isBlank()) {
                                    selectedLocationName = emp.defaultLocation
                                }
                            }
                        )
                    }

                    if (allLocations.isEmpty()) {
                        Text(
                            text = "واحدی در شعبه ثبت نشده است.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        CompactPickerField(
                            value = selectedLocationName,
                            placeholder = "انتخاب واحد / اتاق...",
                            onClick = { showLocationSheet = true },
                            label = "واحد / اتاق استقرار",
                            leadingIcon = Icons.Rounded.MeetingRoom,
                            leadingTint = MaterialTheme.colorScheme.secondary,
                            isHighlighted = selectedLocationName.isNotBlank(),
                            testTagName = "node_location_dropdown"
                        )
                    }
                }
            }

            // Card 3: IP Address & Hostname
            item {
                CompactFormCard(
                    title = "آدرس IP و نام سیستم (Hostname)",
                    icon = Icons.Rounded.Lan
                ) {
                    CompactIpModeAndHostNameSection(
                        subnetPrefix = activeBranch?.subnetPrefix ?: "172.31.",
                        ipAddress = ipAddress,
                        onIpAddressChange = { ipAddress = it },
                        isDhcpMode = isDhcpMode,
                        onDhcpModeChange = { isDhcpMode = it },
                        showHostName = canNodeHostName,
                        hostName = hostName,
                        onHostNameChange = { hostName = it },
                        onCopyFeedback = { viewModel.showToast(it) },
                        secondarySubnetPrefix = branchSecondarySubnet,
                        secondaryIpAddress = secondaryIpAddress,
                        onSecondaryIpAddressChange = { secondaryIpAddress = it },
                        showSecondaryIp = showSecondaryIpField,
                        primaryIpTestTag = "node_primary_ip_input",
                        secondaryIpTestTag = "node_secondary_ip_input",
                        hostNameTestTag = "node_hostname_input",
                        onAutoFillHostName = {
                            val emp = selectedEmployee
                            when {
                                emp == null -> viewModel.showToast("ابتدا همکار تحویل‌گیرنده را انتخاب کنید.")
                                DateUtils.toEnglishDigits(emp.nationalCode).filter { it.isDigit() }.isBlank() ->
                                    viewModel.showToast("برای این همکار کد ملی ثبت نشده است.")
                                else -> {
                                    val digits = DateUtils.toEnglishDigits(emp.nationalCode).filter { it.isDigit() }
                                    hostName = "WS-$digits"
                                }
                            }
                        }
                    )
                }
            }

            // Card 4: Port Status & Rack Location
            item {
                CompactFormCard(
                    title = "وضعیت پورت و محل رک",
                    icon = Icons.Rounded.Router
                ) {
                    val statusMeta = when (nodeStatus) {
                        "active" -> Triple("فعال", "پورت متصل و در حال سرویس‌دهی", extras.success)
                        "reserved" -> Triple("رزرو", "پورت رزروشده برای استفاده آتی", extras.warning)
                        "faulty" -> Triple("معیوب", "پورت دارای ایراد سخت‌افزاری یا قطعی", extras.error)
                        else -> Triple("آزاد", "پورت بدون اتصال و آماده تخصیص", MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    CompactPickerField(
                        value = statusMeta.first,
                        subtitle = statusMeta.second,
                        placeholder = "انتخاب وضعیت پورت",
                        onClick = { showStatusSheet = true },
                        label = "وضعیت پورت",
                        statusAccentColor = statusMeta.third,
                        actionBadgeText = "تغییر وضعیت",
                        testTagName = "node_status_picker"
                    )

                    if (hasAttachedAsset) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extras.warningContainer,
                            border = BorderStroke(0.75.dp, extras.warning.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("node_active_lock_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = extras.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "این پورت دارای تجهیز متصل است؛ برای آزاد یا رزرو کردن، ابتدا اتصال تجهیز را جدا کنید.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    CompactAutocompleteField(
                        value = rackLocation,
                        onValueChange = { rackLocation = it },
                        suggestions = rackOptions,
                        label = "محل رک",
                        placeholder = "رک سوئیچ‌ها",
                        sheetTitle = "انتخاب محل رک",
                        allowQuickAddLabel = "افزودن فوری رک",
                        onQuickAddOption = { newRack ->
                            viewModel.addConfigOption(BranchPresets.OPT_RACK, "ALL", newRack)
                        }
                    )
                }
            }
        }
    }

    if (showAssetSheet) {
        SearchablePickerSheet(
            title = "انتخاب تجهیز اصلی متصل",
            subtitle = "${DateUtils.formatNumber(allAssets.size)} تجهیز ثبت‌شده",
            options = allAssets.map { asset ->
                val isEligible = BranchPresets.canAssetConnectToNetworkNode(asset)
                PickerOptionItem(
                    id = asset.id.toString(),
                    title = formatAssetLabel(asset),
                    subtitle = listOfNotNull(
                        asset.currentLocationName.takeIf { it.isNotBlank() },
                        asset.currentEmployeeName.takeIf { it.isNotBlank() },
                        BranchPresets.formatIpDisplay(asset.ipAddress, asset.ipMode).takeIf { it.isNotBlank() }
                    ).joinToString(" | ").ifBlank { null },
                    badge = if (!isEligible) "نیاز به تحویل‌گیرنده" else asset.category,
                    enabled = isEligible
                )
            },
            selectedId = selectedAssetId?.toString(),
            clearOptionLabel = "بدون تجهیز (قطع اتصال پورت)",
            onClearSelect = {
                selectedAssetId = null
                selectedVoipAssetId = null
            },
            onSelect = { opt ->
                val asset = allAssets.find { it.id.toString() == opt.id } ?: return@SearchablePickerSheet
                selectedAssetId = asset.id
                if (!BranchPresets.supportsVoipPassThrough(asset.category)) {
                    selectedVoipAssetId = null
                }
                if (nodeStatus == "idle" || nodeStatus == "reserved") {
                    nodeStatus = "active"
                }
                if (asset.currentEmployeeId != null) {
                    selectedEmployeeId = asset.currentEmployeeId
                }
                if (asset.currentLocationName.isNotBlank()) {
                    selectedLocationName = asset.currentLocationName
                }
                val normIp = BranchPresets.normalizeIpValue(asset.ipAddress)
                isDhcpMode = BranchPresets.isDhcpMode(asset.ipMode, normIp)
                ipAddress = normIp
                hostName = if (BranchPresets.supportsHostName(asset.category, asset.computerType)) {
                    asset.hostName
                } else ""
                secondaryIpAddress = if (BranchPresets.supportsDualIp(asset.category, asset.computerType) && !isDhcpMode) {
                    asset.secondaryIpAddress
                } else ""
            },
            onDismiss = { showAssetSheet = false },
            searchPlaceholder = "جستجو کد اموال، برند، مدل یا همکار..."
        )
    }

    if (showVoipSheet) {
        SearchablePickerSheet(
            title = "انتخاب تلفن VoIP عبوری",
            subtitle = "${DateUtils.formatNumber(voipAssets.size)} تلفن VoIP",
            options = voipAssets.map { voip ->
                val isEligible = BranchPresets.canAssetConnectToNetworkNode(voip)
                val ext = BranchPresets.resolveEffectiveVoipExtension(voip, employeesById)
                val voipIp = BranchPresets.formatIpDisplay(voip.ipAddress).ifBlank { BranchPresets.DHCP_IP_VALUE }
                PickerOptionItem(
                    id = voip.id.toString(),
                    title = "${voip.assetCode} | ${voip.brand} ${voip.model}".trim(),
                    subtitle = listOfNotNull(
                        voip.currentEmployeeName.takeIf { it.isNotBlank() },
                        ext.takeIf { it.isNotBlank() }?.let { "داخلی $it" },
                        voipIp
                    ).joinToString(" | ").ifBlank { null },
                    badge = if (!isEligible) "نیاز به تحویل‌گیرنده" else "VoIP",
                    enabled = isEligible
                )
            },
            selectedId = selectedVoipAssetId?.toString(),
            clearOptionLabel = "بدون تلفن VoIP عبوری",
            onClearSelect = { selectedVoipAssetId = null },
            onSelect = { opt -> selectedVoipAssetId = opt.id.toLongOrNull() },
            onDismiss = { showVoipSheet = false },
            searchPlaceholder = "جستجو کد اموال، مدل یا داخلی..."
        )
    }

    if (showStatusSheet) {
        val statusOptions = listOf(
            PickerOptionItem(
                id = "active",
                title = "فعال",
                subtitle = "پورت متصل و در حال سرویس‌دهی",
                dotColor = extras.success,
                enabled = true
            ),
            PickerOptionItem(
                id = "reserved",
                title = "رزرو",
                subtitle = if (hasAttachedAsset) "ابتدا تجهیز متصل را جدا کنید" else "پورت رزروشده برای استفاده آتی",
                badge = if (hasAttachedAsset) "قفل" else null,
                dotColor = extras.warning,
                enabled = !hasAttachedAsset
            ),
            PickerOptionItem(
                id = "idle",
                title = "آزاد",
                subtitle = if (hasAttachedAsset) "ابتدا تجهیز متصل را جدا کنید" else "پورت بدون اتصال و آماده تخصیص",
                badge = if (hasAttachedAsset) "قفل" else null,
                dotColor = MaterialTheme.colorScheme.onSurfaceVariant,
                enabled = !hasAttachedAsset
            ),
            PickerOptionItem(
                id = "faulty",
                title = "معیوب",
                subtitle = "پورت دارای ایراد سخت‌افزاری یا قطعی",
                dotColor = extras.error,
                enabled = true
            )
        )
        SearchablePickerSheet(
            title = "تغییر وضعیت پورت ${node.nodeCode}",
            subtitle = "وضعیت فعلی پورت را انتخاب کنید",
            options = statusOptions,
            selectedId = nodeStatus,
            onSelect = { opt ->
                val isLocked = hasAttachedAsset && (opt.id == "idle" || opt.id == "reserved")
                if (!isLocked) nodeStatus = opt.id
            },
            onDismiss = { showStatusSheet = false }
        )
    }

    if (showLocationSheet) {
        SearchablePickerSheet(
            title = "انتخاب واحد / اتاق استقرار",
            subtitle = "${DateUtils.formatNumber(allLocations.size)} واحد ثبت‌شده | قابلیت افزودن فوری",
            options = allLocations.map { loc ->
                PickerOptionItem(
                    id = loc.name,
                    title = loc.name,
                    subtitle = listOfNotNull(
                        loc.floor.takeIf { it.isNotBlank() },
                        loc.building.takeIf { it.isNotBlank() }
                    ).joinToString(" | ").ifBlank { null }
                )
            },
            selectedId = selectedLocationName.takeIf { it.isNotBlank() },
            clearOptionLabel = "بدون واحد",
            onClearSelect = { selectedLocationName = "" },
            onSelect = { opt -> selectedLocationName = opt.title },
            onDismiss = { showLocationSheet = false },
            searchPlaceholder = "جستجو یا تایپ نام واحد جدید...",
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
                    selectedLocationName = clean
                }
            }
        )
    }
}
