package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

private data class GlobalSearchHit(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val targetTab: ScreenTab,
    val targetQuery: String
)

/**
 * Global Search + Live Camera Barcode/OCR Scanner Modal.
 * Searches across Assets, Employees, Network Nodes, Maintenance Tickets, and Serial Consumables;
 * tapping any hit navigates directly to the destination screen with its filter auto-set to that record.
 */
@Composable
fun BarcodeScannerModal(
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allAssets by viewModel.allAssets.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val allNodes by viewModel.allBranchNodes.collectAsStateWithLifecycle()
    val allTickets by viewModel.allTickets.collectAsStateWithLifecycle()
    val allConsumables by viewModel.allConsumables.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var showCameraScanner by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    val normalizedQuery = remember(query) { DateUtils.toEnglishDigits(query).trim() }
    val themeExtras = LocalThemeExtras.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val globalHits = remember(allAssets, allEmployees, allNodes, allTickets, allConsumables, normalizedQuery, primaryColor, secondaryColor, themeExtras) {
        if (normalizedQuery.isEmpty()) emptyList()
        else buildList {
            allAssets.filter { asset ->
                asset.assetCode.contains(normalizedQuery, ignoreCase = true) ||
                    asset.serialNumber.contains(normalizedQuery, ignoreCase = true) ||
                    asset.ipAddress.contains(normalizedQuery, ignoreCase = true) ||
                    asset.secondaryIpAddress.contains(normalizedQuery, ignoreCase = true) ||
                    asset.hostName.contains(normalizedQuery, ignoreCase = true) ||
                    asset.networkNode.contains(normalizedQuery, ignoreCase = true) ||
                    asset.currentEmployeeName.contains(normalizedQuery, ignoreCase = true) ||
                    asset.brand.contains(normalizedQuery, ignoreCase = true) ||
                    asset.model.contains(normalizedQuery, ignoreCase = true) ||
                    asset.caseName.contains(normalizedQuery, ignoreCase = true)
            }.take(8).forEach { asset ->
                val title = if (asset.category == "کامپیوتر" && asset.computerType == "کیس") {
                    "کیس ${asset.caseName.ifBlank { asset.cpuType }}".trim()
                } else {
                    "${asset.category} ${asset.brand} ${asset.model}".trim()
                }
                add(
                    GlobalSearchHit(
                        id = "asset_${asset.id}",
                        badge = "تجهیز | ${asset.assetCode}",
                        title = title,
                        subtitle = listOfNotNull(
                            asset.currentEmployeeName.takeIf { it.isNotBlank() },
                            asset.currentLocationName.takeIf { it.isNotBlank() },
                            asset.networkNode.takeIf { it.isNotBlank() }?.let { "نود $it" },
                            asset.hostName.takeIf { it.isNotBlank() }
                        ).joinToString(" | "),
                        icon = Icons.Rounded.Devices,
                        tint = primaryColor,
                        targetTab = ScreenTab.AssetCatalog,
                        targetQuery = asset.assetCode
                    )
                )
            }

            allEmployees.filter { emp ->
                emp.fullName.contains(normalizedQuery, ignoreCase = true) ||
                    emp.personnelNumber.contains(normalizedQuery, ignoreCase = true) ||
                    emp.nationalCode.contains(normalizedQuery, ignoreCase = true) ||
                    emp.extensionNumber.contains(normalizedQuery, ignoreCase = true) ||
                    emp.defaultLocation.contains(normalizedQuery, ignoreCase = true)
            }.take(6).forEach { emp ->
                add(
                    GlobalSearchHit(
                        id = "emp_${emp.id}",
                        badge = "پرسنل | ${emp.personnelNumber.ifBlank { emp.nationalCode }}",
                        title = emp.fullName,
                        subtitle = listOfNotNull(
                            emp.defaultLocation.takeIf { it.isNotBlank() },
                            emp.roleTitle.takeIf { it.isNotBlank() },
                            emp.extensionNumber.takeIf { it.isNotBlank() }?.let { "داخلی $it" }
                        ).joinToString(" | "),
                        icon = Icons.Rounded.Person,
                        tint = secondaryColor,
                        targetTab = ScreenTab.Employees,
                        targetQuery = emp.personnelNumber.ifBlank { emp.fullName }
                    )
                )
            }

            allNodes.filter { node ->
                node.nodeCode.contains(normalizedQuery, ignoreCase = true) ||
                    node.ipAddress.contains(normalizedQuery, ignoreCase = true) ||
                    node.secondaryAssetIpAddress.contains(normalizedQuery, ignoreCase = true) ||
                    node.hostName.contains(normalizedQuery, ignoreCase = true) ||
                    node.connectedDeviceTitle.contains(normalizedQuery, ignoreCase = true) ||
                    node.secondaryConnectedDeviceTitle.contains(normalizedQuery, ignoreCase = true) ||
                    node.locationOrUser.contains(normalizedQuery, ignoreCase = true)
            }.take(6).forEach { node ->
                add(
                    GlobalSearchHit(
                        id = "node_${node.id}",
                        badge = "نود شبکه | ${node.nodeCode}",
                        title = node.connectedDeviceTitle.ifBlank { "پورت ${node.nodeCode} (${node.status})" },
                        subtitle = listOfNotNull(
                            node.locationOrUser.takeIf { it.isNotBlank() },
                            BranchPresets.formatIpDisplay(node.ipAddress).takeIf { it.isNotBlank() },
                            node.rackLocation.takeIf { it.isNotBlank() }
                        ).joinToString(" | "),
                        icon = Icons.Rounded.Lan,
                        tint = themeExtras.info,
                        targetTab = ScreenTab.NetworkAndNodes,
                        targetQuery = node.nodeCode
                    )
                )
            }

            allTickets.filter { tk ->
                tk.ticketNumber.contains(normalizedQuery, ignoreCase = true) ||
                    tk.assetCode.contains(normalizedQuery, ignoreCase = true) ||
                    tk.assetTitle.contains(normalizedQuery, ignoreCase = true) ||
                    tk.employeeName.contains(normalizedQuery, ignoreCase = true) ||
                    tk.issueDescription.contains(normalizedQuery, ignoreCase = true)
            }.take(6).forEach { tk ->
                add(
                    GlobalSearchHit(
                        id = "ticket_${tk.id}",
                        badge = "تعمیر | ${tk.ticketNumber}",
                        title = "${tk.assetTitle} (${tk.assetCode})",
                        subtitle = "${tk.status} | ${tk.issueDescription}",
                        icon = Icons.Rounded.Build,
                        tint = themeExtras.warning,
                        targetTab = ScreenTab.Maintenance,
                        targetQuery = tk.ticketNumber
                    )
                )
            }

            allConsumables.filter { item ->
                item.serialNumber.contains(normalizedQuery, ignoreCase = true) ||
                    item.name.contains(normalizedQuery, ignoreCase = true) ||
                    item.brand.contains(normalizedQuery, ignoreCase = true) ||
                    item.model.contains(normalizedQuery, ignoreCase = true) ||
                    item.currentEmployeeName.contains(normalizedQuery, ignoreCase = true)
            }.take(6).forEach { item ->
                add(
                    GlobalSearchHit(
                        id = "cons_${item.id}",
                        badge = "مصرفی | ${item.serialNumber.ifBlank { item.category }}",
                        title = item.name,
                        subtitle = listOfNotNull(
                            item.status,
                            item.currentEmployeeName.takeIf { it.isNotBlank() }
                        ).joinToString(" | "),
                        icon = Icons.Rounded.Inventory2,
                        tint = themeExtras.purple,
                        targetTab = ScreenTab.Consumables,
                        targetQuery = item.serialNumber.ifBlank { item.name }
                    )
                )
            }
        }
    }

    ModernFullScreenModal(
        title = "جستجوی سراسری و اسکن دوربین",
        subtitle = BranchPresets.formatBranchTitle(activeBranch?.branchName),
        onDismissRequest = onDismiss
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Button(
                onClick = { showCameraScanner = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("open_camera_scanner_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("اسکن کد اموال یا سریال با دوربین", fontWeight = FontWeight.Bold)
            }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("کد اموال، پرسنلی، نود، تیکت، سریال، IP یا Hostname") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (globalHits.size == 1) {
                                    val found = globalHits.first()
                                    onDismiss()
                                    viewModel.navigateToWithSearch(found.targetTab, found.targetQuery)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("barcode_lookup_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (normalizedQuery.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "با کلیک روی هر نتیجه، مستقیماً به صفحه مربوطه رفته و فیلتر روی همان رکورد تنظیم می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (globalHits.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = themeExtras.warningContainer,
                            border = BorderStroke(1.dp, themeExtras.warning.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = themeExtras.warning, modifier = Modifier.size(34.dp))
                                Text(
                                    text = "موردی با شناسه «$normalizedQuery» در این شعبه ثبت نشده است",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Button(
                                    onClick = {
                                        onDismiss()
                                        viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft(
                                            prefilledCode = normalizedQuery.uppercase()
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("create_asset_from_scan_btn")
                                ) {
                                    Icon(Icons.Rounded.AddBox, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ثبت دارایی جدید با کد ${normalizedQuery.uppercase()}")
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "${DateUtils.formatNumber(globalHits.size)} نتیجه منطبق در شعبه:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(globalHits, key = { it.id }) { hit ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onDismiss()
                                            viewModel.navigateToWithSearch(hit.targetTab, hit.targetQuery)
                                        }
                                        .testTag("global_search_hit_${hit.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = hit.tint.copy(alpha = 0.14f),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(hit.icon, contentDescription = null, tint = hit.tint, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = hit.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = hit.tint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = hit.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (hit.subtitle.isNotBlank()) {
                                                Text(
                                                    text = hit.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
        }
    }

    if (showCameraScanner) {
        CameraCodeScannerDialog(
            title = "اسکن بارکد یا کد اموال با دوربین",
            scanTarget = CameraScanTarget.ANY,
            branchCodeHint = activeBranch?.branchCode.orEmpty(),
            initialMode = CameraScanMode.BARCODE,
            onCodeScanned = { scanned ->
                query = scanned
                showCameraScanner = false
            },
            onDismiss = { showCameraScanner = false }
        )
    }
}
