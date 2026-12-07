package com.example.ui.dialogs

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.NetworkNodes
import com.example.ui.components.BranchIpLastOctetInput
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

/**
 * Zero-retyping Patch Panel Node configuration dialog.
 * - Uses ModernRtlDialog (#4, #20).
 * - Uses SearchableEmployeePicker for 200+ staff (#12).
 * - Uses BranchIpLastOctetInput (#16).
 * - Removed VLAN & Switch Port completely (#22).
 * - Uses dynamic user-editable Racks from ConfigOptionEntity (#23).
 * - Uses " | " separator instead of bullet dots (#5).
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    val rackOptions = remember(allOptions) {
        val dbRacks = allOptions
            .filter { it.category == BranchPresets.OPT_RACK }
            .map { it.optionValue }
            .distinctBy { it.trim().lowercase() }
        if (dbRacks.isNotEmpty()) dbRacks else BranchPresets.commonRacks
    }

    var selectedAssetId by remember { mutableStateOf(node.connectedAssetId) }
    val selectedAsset = remember(selectedAssetId, allAssets) {
        allAssets.find { it.id == selectedAssetId }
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

    var assetMenuExpanded by remember { mutableStateOf(false) }
    var locationMenuExpanded by remember { mutableStateOf(false) }
    var assetFilterQuery by remember { mutableStateOf("") }

    var ipAddress by remember { mutableStateOf(node.ipAddress) }
    var secondaryIpAddress by remember { mutableStateOf(node.secondaryIpAddress) }
    var nodeStatus by remember {
        mutableStateOf(
            if (node.status in listOf("active", "idle", "reserved", "faulty")) node.status else "idle"
        )
    }
    var rackLocation by remember {
        mutableStateOf(node.rackLocation.ifBlank { rackOptions.firstOrNull() ?: "رک سوئیچ‌ها" })
    }
    val canNodeDualIp = selectedAsset?.let { BranchPresets.supportsDualIp(it.category, it.computerType) } ?: true
    val branchSecondarySubnet = activeBranch?.secondarySubnetPrefix.orEmpty().trim()
    val showSecondaryIpField = canNodeDualIp && (branchSecondarySubnet.isNotBlank() || secondaryIpAddress.isNotBlank())

    val filteredAssets = remember(allAssets, assetFilterQuery) {
        val q = DateUtils.toEnglishDigits(assetFilterQuery).trim()
        if (q.isEmpty()) allAssets
        else allAssets.filter {
            it.assetCode.contains(q, ignoreCase = true) ||
                it.brand.contains(q, ignoreCase = true) ||
                it.model.contains(q, ignoreCase = true) ||
                it.caseName.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true) ||
                it.currentEmployeeName.contains(q, ignoreCase = true)
        }
    }

    fun formatAssetLabel(asset: AssetEntity): String {
        val mainTitle = if (asset.category == "کامپیوتر" && asset.computerType == "کیس") {
            "کیس ${asset.caseName.ifBlank { asset.cpuType }}".trim()
        } else {
            "${asset.category} ${asset.brand} ${asset.model}".trim()
        }
        return "${asset.assetCode} | $mainTitle"
    }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.9f)
                .testTag("edit_node_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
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
                            text = "پیکربندی نود شبکه ${node.nodeCode}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "پچ‌پنل ${node.patchPanel} | پورت ${DateUtils.formatNumber(node.portNumber)} | انتخاب از اطلاعات ثبت‌شده شعبه",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandTealContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Select Connected Asset from Existing Branch Assets
                    item {
                        Text(
                            text = "۱. انتخاب تجهیز متصل (از اموال ثبت‌شده شعبه)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (allAssets.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusWarning.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "هنوز تجهیزی در این شعبه ثبت نشده است. ابتدا تجهیز را در بخش «اموال» ثبت کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            ExposedDropdownMenuBox(
                                expanded = assetMenuExpanded,
                                onExpandedChange = { assetMenuExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedAsset?.let { formatAssetLabel(it) } ?: "بدون تجهیز (پورت آزاد)",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("تجهیز متصل") },
                                    leadingIcon = { Icon(Icons.Rounded.Devices, contentDescription = null, tint = BrandTealSecondary) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = assetMenuExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("node_asset_dropdown"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = assetMenuExpanded,
                                    onDismissRequest = { assetMenuExpanded = false }
                                ) {
                                    if (allAssets.size > 6) {
                                        OutlinedTextField(
                                            value = assetFilterQuery,
                                            onValueChange = { assetFilterQuery = it },
                                            placeholder = { Text("فیلتر سریع کد یا برند...") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("بدون تجهیز (قطع اتصال)", color = StatusError) },
                                        leadingIcon = { Icon(Icons.Rounded.LinkOff, contentDescription = null, tint = StatusError) },
                                        onClick = {
                                            selectedAssetId = null
                                            assetMenuExpanded = false
                                        }
                                    )
                                    filteredAssets.forEach { asset ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = formatAssetLabel(asset),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val meta = listOfNotNull(
                                                        asset.currentLocationName.takeIf { it.isNotBlank() },
                                                        asset.currentEmployeeName.takeIf { it.isNotBlank() },
                                                        asset.ipAddress.takeIf { it.isNotBlank() }
                                                    ).joinToString(" | ")
                                                    if (meta.isNotBlank()) {
                                                        Text(
                                                            text = meta,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                selectedAssetId = asset.id
                                                if (nodeStatus == "idle") {
                                                    nodeStatus = "active"
                                                }
                                                if (asset.currentEmployeeId != null) {
                                                    selectedEmployeeId = asset.currentEmployeeId
                                                }
                                                if (asset.currentLocationName.isNotBlank()) {
                                                    selectedLocationName = asset.currentLocationName
                                                }
                                                if (asset.ipAddress.isNotBlank()) {
                                                    ipAddress = asset.ipAddress
                                                }
                                                secondaryIpAddress = if (BranchPresets.supportsDualIp(asset.category, asset.computerType)) {
                                                    asset.secondaryIpAddress
                                                } else ""
                                                assetMenuExpanded = false
                                                assetFilterQuery = ""
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Searchable Employee Picker (#12 — scales cleanly to 200+ staff)
                    item {
                        Text(
                            text = "۲. انتخاب همکار / کاربر (از پرسنل شعبه)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (allEmployees.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "هنوز پرسنلی در این شعبه ثبت نشده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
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
                    }

                    // 3. Select Location / Unit from Existing Branch Locations
                    item {
                        Text(
                            text = "۳. انتخاب واحد / اتاق استقرار",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (allLocations.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "واحدی در شعبه ثبت نشده است. از بخش «واحدها» واحدهای استاندارد را اضافه کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            ExposedDropdownMenuBox(
                                expanded = locationMenuExpanded,
                                onExpandedChange = { locationMenuExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedLocationName.ifBlank { "انتخاب واحد..." },
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("واحد / اتاق") },
                                    leadingIcon = { Icon(Icons.Rounded.MeetingRoom, contentDescription = null, tint = BrandTealSecondary) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationMenuExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("node_location_dropdown"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = locationMenuExpanded,
                                    onDismissRequest = { locationMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("بدون واحد") },
                                        onClick = {
                                            selectedLocationName = ""
                                            locationMenuExpanded = false
                                        }
                                    )
                                    allLocations.forEach { loc ->
                                        DropdownMenuItem(
                                            text = { Text("${loc.name} (${loc.floor})") },
                                            onClick = {
                                                selectedLocationName = loc.name
                                                locationMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Branch IP Input (#16) & Dynamic User-Defined Rack Location (#23) — NO VLAN/Switch Port (#22)
                    item {
                        Text(
                            text = "۴. تنظیمات آدرس IP و محل رک",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BranchIpLastOctetInput(
                            subnetPrefix = activeBranch?.subnetPrefix ?: "172.31.",
                            ipAddress = ipAddress,
                            onIpAddressChange = { ipAddress = it },
                            titleLabel = "آدرس IP شعبه اصلی | عدد آخر را وارد کنید:"
                        )
                        if (showSecondaryIpField) {
                            Spacer(modifier = Modifier.height(10.dp))
                            BranchIpLastOctetInput(
                                subnetPrefix = branchSecondarySubnet.ifBlank { activeBranch?.subnetPrefix ?: "172.31." },
                                ipAddress = secondaryIpAddress,
                                onIpAddressChange = { secondaryIpAddress = it },
                                titleLabel = "آدرس IP شعبه ادغامی | عدد آخر را وارد کنید:",
                                fullIpTitleLabel = "آدرس IP شعبه ادغامی:",
                                isSecondary = true,
                                inputTestTag = "node_secondary_ip_input"
                            )
                        }
                    }

                    item {
                        Text(
                            text = "۵. وضعیت پورت و محل رک",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val statusChoices = listOf(
                            "active" to ("متصل" to StatusSuccess),
                            "idle" to ("آزاد" to MaterialTheme.colorScheme.onSurfaceVariant),
                            "reserved" to ("رزرو" to StatusWarning),
                            "faulty" to ("خراب / قطع" to StatusError)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(statusChoices) { (key, meta) ->
                                val (label, accent) = meta
                                FilterChip(
                                    selected = nodeStatus == key,
                                    onClick = { nodeStatus = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("node_status_chip_$key")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("محل رک:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(rackOptions) { r ->
                                FilterChip(
                                    selected = rackLocation == r,
                                    onClick = { rackLocation = r },
                                    label = { Text(r, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandTealSecondary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = rackLocation,
                            onValueChange = { rackLocation = it },
                            label = { Text("نام رک") },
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("انصراف")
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

                            val effectiveStatus = if (
                                nodeStatus == "idle" &&
                                (selectedAssetId != null || ipAddress.isNotBlank() || secondaryIpAddress.isNotBlank())
                            ) "active" else nodeStatus

                            viewModel.updateNodeDetails(
                                node = node,
                                connectedAssetId = selectedAssetId,
                                device = computedDeviceTitle,
                                ip = ipAddress.trim(),
                                secondaryIp = if (canNodeDualIp) secondaryIpAddress.trim() else "",
                                vlan = node.vlan,
                                switchPort = node.switchPort,
                                userLoc = computedUserLoc,
                                rackLocation = cleanRack,
                                explicitStatus = effectiveStatus
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("save_node_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
                    ) {
                        Text("ذخیره تنظیمات نود")
                    }
                }
            }
        }
    }
}
