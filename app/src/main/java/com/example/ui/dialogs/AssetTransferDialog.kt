package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.AssetEntity
import com.example.ui.components.BranchIpLastOctetInput
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.theme.*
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
    var reason by remember { mutableStateOf(reasonOptions.firstOrNull() ?: "تخصیص به همکار") }
    var docNumber by remember { mutableStateOf("") }
    var newNetworkNode by remember { mutableStateOf(asset.networkNode) }
    var newIpAddress by remember { mutableStateOf(asset.ipAddress) }
    var newSecondaryIpAddress by remember { mutableStateOf(asset.secondaryIpAddress) }
    val canDualIp = BranchPresets.supportsDualIp(asset.category, asset.computerType)
    val branchSecondarySubnet = activeBranch?.secondarySubnetPrefix.orEmpty().trim()
    val showSecondaryIpField = canDualIp && (branchSecondarySubnet.isNotBlank() || newSecondaryIpAddress.isNotBlank())

    val freeNodes = remember(allNodes, asset.networkNode) {
        allNodes.filter { it.status == "idle" || it.nodeCode == asset.networkNode }
    }

    val assetDisplayTitle = remember(asset) {
        if (asset.category == "کامپیوتر" && asset.computerType == "کیس") {
            "کیس ${asset.caseName.ifBlank { asset.cpuType }}".trim()
        } else {
            "${asset.brand} ${asset.model}".trim()
        }
    }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.88f),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "انتقال و تحویل دارایی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "${asset.assetCode} | $assetDisplayTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    item {
                        Text("علت جابجایی:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(reasonOptions) { r ->
                                FilterChip(
                                    selected = reason == r,
                                    onClick = {
                                        reason = r
                                        if (r.contains("انبار")) {
                                            selectedEmployeeId = null
                                            selectedEmployeeName = ""
                                            newLocation = allLocations.firstOrNull { it.isStorage }?.name ?: "انبار فناوری اطلاعات"
                                            newNetworkNode = ""
                                        }
                                    },
                                    label = { Text(r, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }

                    // #12: Searchable Employee Picker (replaces horizontal scroll for 200+ staff)
                    item {
                        Text("تحویل‌گیرنده جدید:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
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
                    }

                    item {
                        Text("واحد مقصد:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        if (allLocations.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(allLocations) { loc ->
                                    FilterChip(
                                        selected = newLocation == loc.name,
                                        onClick = { newLocation = loc.name },
                                        label = { Text(loc.name, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        OutlinedTextField(
                            value = newLocation,
                            onValueChange = { newLocation = it },
                            label = { Text("نام واحد مقصد") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    if (asset.isNetworkEnabled || asset.networkNode.isNotBlank() || asset.ipAddress.isNotBlank() || asset.secondaryIpAddress.isNotBlank()) {
                        item {
                            Text("به‌روزرسانی نود و IP پس از جابجایی:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BrandNavyPrimary)
                            Spacer(modifier = Modifier.height(8.dp))
                            BranchIpLastOctetInput(
                                subnetPrefix = activeBranch?.subnetPrefix ?: "172.31.",
                                ipAddress = newIpAddress,
                                onIpAddressChange = { newIpAddress = it },
                                titleLabel = if (showSecondaryIpField) "آدرس IP اول شعبه | عدد آخر را وارد کنید:" else "آدرس IP شعبه | عدد آخر را وارد کنید:"
                            )
                            if (showSecondaryIpField) {
                                Spacer(modifier = Modifier.height(8.dp))
                                BranchIpLastOctetInput(
                                    subnetPrefix = branchSecondarySubnet.ifBlank { activeBranch?.subnetPrefix ?: "172.31." },
                                    ipAddress = newSecondaryIpAddress,
                                    onIpAddressChange = { newSecondaryIpAddress = it },
                                    titleLabel = "آدرس IP دوم ویندوز | عدد آخر را وارد کنید:",
                                    fullIpTitleLabel = "آدرس کامل IP دوم:",
                                    isSecondary = true,
                                    inputTestTag = "transfer_secondary_ip_input"
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = newNetworkNode,
                                onValueChange = { newNetworkNode = DateUtils.toEnglishDigits(it).uppercase() },
                                label = { Text("نود / پورت شبکه جدید") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            if (freeNodes.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        FilterChip(
                                            selected = newNetworkNode.isBlank(),
                                            onClick = { newNetworkNode = "" },
                                            label = { Text("قطع از پورت") }
                                        )
                                    }
                                    items(freeNodes.take(12)) { node ->
                                        FilterChip(
                                            selected = newNetworkNode == node.nodeCode,
                                            onClick = { newNetworkNode = node.nodeCode },
                                            label = { Text(node.nodeCode, fontFamily = JetBrainsMonoFontFamily) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = docNumber,
                            onValueChange = { docNumber = DateUtils.toEnglishDigits(it) },
                            label = { Text("شماره صورتجلسه / نامه") },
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
                            viewModel.transferAsset(
                                asset = asset,
                                newEmployeeId = selectedEmployeeId,
                                newEmployeeName = selectedEmployeeName,
                                newLocation = newLocation.trim().ifBlank { asset.currentLocationName },
                                reason = reason,
                                docNum = docNumber.trim(),
                                newNetworkNode = newNetworkNode.trim(),
                                newIpAddress = newIpAddress.trim(),
                                newSecondaryIpAddress = if (canDualIp) newSecondaryIpAddress.trim() else ""
                            )
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ثبت انتقال")
                    }
                }
            }
        }
    }
}
