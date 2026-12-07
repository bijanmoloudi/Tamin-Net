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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ModernRtlDialog
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

/**
 * Real Instant Lookup + Live Camera Barcode/OCR Scanner Modal.
 * Supports BOTH live device camera (CameraX + ML Kit Barcode & Persian/English OCR) and USB/Bluetooth barcode readers.
 */
@Composable
fun BarcodeScannerModal(
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allAssets by viewModel.allAssets.collectAsStateWithLifecycle()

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

    val matches = remember(allAssets, normalizedQuery) {
        if (normalizedQuery.isEmpty()) emptyList()
        else allAssets.filter { asset ->
            asset.assetCode.contains(normalizedQuery, ignoreCase = true) ||
                asset.serialNumber.contains(normalizedQuery, ignoreCase = true) ||
                asset.ipAddress.contains(normalizedQuery, ignoreCase = true) ||
                asset.secondaryIpAddress.contains(normalizedQuery, ignoreCase = true) ||
                asset.networkNode.contains(normalizedQuery, ignoreCase = true) ||
                asset.currentEmployeeName.contains(normalizedQuery, ignoreCase = true) ||
                asset.brand.contains(normalizedQuery, ignoreCase = true) ||
                asset.model.contains(normalizedQuery, ignoreCase = true) ||
                asset.caseName.contains(normalizedQuery, ignoreCase = true)
        }
    }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BrandNavyPrimary)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = BrandTealContainer)
                        Column {
                            Text(
                                text = "جستجوی سریع و اسکن دوربین",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${BranchPresets.formatBranchTitle(activeBranch?.branchName)} | اسکن با دوربین گوشی یا بارکدخوان",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandTealContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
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
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اسکن کد اموال یا سریال با دوربین", fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("کد اموال، سریال، IP یا نود") },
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
                                if (matches.size == 1) {
                                    val found = matches.first()
                                    onDismiss()
                                    viewModel.showAssetDetailDialog.value = found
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
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = BrandTealSecondary)
                                Text(
                                    text = "دکمه دوربین بالا را بزنید تا بارکد یا عدد فارسی/انگلیسی پلاک اموال (مانند 6810/1234) و شماره سریال دستگاه مستقیماً خوانده شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (matches.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StatusWarning.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(34.dp))
                                Text(
                                    text = "تجهیزی با شناسه «$normalizedQuery» در این شعبه ثبت نشده است",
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
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary),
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
                            text = "${DateUtils.formatNumber(matches.size)} نتیجه منطبق در شعبه:",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandTealSecondary
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(matches.take(15), key = { it.id }) { asset ->
                                val title = if (asset.category == "کامپیوتر" && asset.computerType == "کیس") {
                                    "کیس ${asset.caseName.ifBlank { asset.cpuType }}".trim()
                                } else {
                                    "${asset.category} ${asset.brand} ${asset.model}".trim()
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onDismiss()
                                            viewModel.showAssetDetailDialog.value = asset
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = asset.assetCode,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = asset.status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandTealSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Text(
                                            text = "$title | ${asset.currentLocationName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilledTonalButton(
                                                onClick = {
                                                    onDismiss()
                                                    viewModel.showAssetDetailDialog.value = asset
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("شناسنامه", style = MaterialTheme.typography.labelSmall)
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    onDismiss()
                                                    viewModel.showTransferDialog.value = asset
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("انتقال", style = MaterialTheme.typography.labelSmall)
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    onDismiss()
                                                    viewModel.showAddTicketDialog.value = asset
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("ثبت خرابی", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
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
