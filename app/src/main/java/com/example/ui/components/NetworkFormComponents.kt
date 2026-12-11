package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils

/**
 * Compact responsive section combining IP addressing mode (Static / DHCP) + optional manual Hostname
 * ("نام سیستم در شبکه / دامنه") in a single clean container without wasting vertical space.
 *
 * Strictly manual & optional — never performs network scanning, DNS lookup, Ping, or AD queries.
 */
@Composable
fun CompactIpModeAndHostNameSection(
    subnetPrefix: String,
    ipAddress: String,
    onIpAddressChange: (String) -> Unit,
    isDhcpMode: Boolean,
    onDhcpModeChange: (Boolean) -> Unit,
    showHostName: Boolean,
    hostName: String,
    onHostNameChange: (String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
    secondarySubnetPrefix: String = "",
    secondaryIpAddress: String = "",
    onSecondaryIpAddressChange: ((String) -> Unit)? = null,
    showSecondaryIp: Boolean = false,
    primaryIpTestTag: String = "ip_last_octet_input",
    secondaryIpTestTag: String = "secondary_ip_last_octet_input",
    hostNameTestTag: String = "asset_hostname_input",
    onAutoFillHostName: (() -> Unit)? = null
) {
    val clipboard = LocalClipboardManager.current
    val editableIp = remember(ipAddress, isDhcpMode) {
        if (isDhcpMode) BranchPresets.extractDhcpOptionalIp(ipAddress) else ipAddress
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // IP Addressing Mode (Static vs DHCP) via sleek 38dp segmented toggle
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            CompactFieldLabel(text = "نحوه دریافت IP")
            CompactSegmentedToggle(
                options = listOf(
                    "static" to "دستی (Static)",
                    "dhcp" to "خودکار (DHCP)"
                ),
                selectedKey = if (isDhcpMode) "dhcp" else "static",
                onSelect = { key ->
                    if (key == "static" && isDhcpMode) {
                        onDhcpModeChange(false)
                        onIpAddressChange(BranchPresets.extractDhcpOptionalIp(ipAddress))
                    } else if (key == "dhcp" && !isDhcpMode) {
                        onDhcpModeChange(true)
                        onIpAddressChange(BranchPresets.composeDhcpIp(ipAddress))
                        onSecondaryIpAddressChange?.invoke("")
                    }
                },
                selectedColors = mapOf(
                    "static" to MaterialTheme.colorScheme.primary,
                    "dhcp" to MaterialTheme.colorScheme.secondary
                ),
                testTagPrefix = "ip_mode_chip_"
            )
        }

        // Domain Hostname — strictly single-line LTR monospace (fixes broken WS-کدملی wrap)
        if (showHostName) {
            CompactTextField(
                value = hostName,
                onValueChange = { raw ->
                    onHostNameChange(DateUtils.toEnglishDigits(raw).uppercase())
                },
                label = "نام کامپیوتر در دامنه",
                labelTrailing = if (onAutoFillHostName != null) {
                    {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(onClick = onAutoFillHostName)
                                .testTag("autofill_hostname_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "تکمیل با کد ملی",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                } else null,
                placeholder = "WS-4430000001",
                isLtr = true,
                isMonospace = true,
                inputTestTag = hostNameTestTag,
                trailingContent = if (hostName.isNotBlank()) {
                    {
                        IconButton(
                            onClick = {
                                val clean = BranchPresets.normalizeHostName(hostName)
                                clipboard.setText(AnnotatedString(clean))
                                onCopyFeedback("نام سیستم ($clean) کپی شد.")
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("copy_hostname_btn")
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "کپی نام سیستم",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else null
            )
        }

        // Primary IP Input (active in BOTH Static and DHCP modes)
        BranchIpLastOctetInput(
            subnetPrefix = subnetPrefix,
            ipAddress = editableIp,
            onIpAddressChange = { nextRaw ->
                if (isDhcpMode) {
                    onIpAddressChange(BranchPresets.composeDhcpIp(nextRaw))
                } else {
                    onIpAddressChange(nextRaw)
                }
            },
            titleLabel = if (isDhcpMode) {
                "آخرین IP فعلی / رزرو DHCP (اختیاری)"
            } else {
                "آدرس IP شعبه اصلی"
            },
            fullIpTitleLabel = if (isDhcpMode) {
                "آخرین IP فعلی / رزرو DHCP (اختیاری)"
            } else {
                "آدرس IP شعبه اصلی"
            },
            inputTestTag = primaryIpTestTag
        )

        if (isDhcpMode) {
            Text(
                text = "اختیاری — برای دسترسی از راه دور می‌توانید آخرین IP یا IP رزروشده را ثبت کنید.",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (showSecondaryIp && onSecondaryIpAddressChange != null) {
            BranchIpLastOctetInput(
                subnetPrefix = secondarySubnetPrefix.ifBlank { subnetPrefix },
                ipAddress = secondaryIpAddress,
                onIpAddressChange = onSecondaryIpAddressChange,
                titleLabel = "آدرس IP شعبه ادغامی",
                fullIpTitleLabel = "آدرس IP شعبه ادغامی",
                isSecondary = true,
                inputTestTag = secondaryIpTestTag
            )
        }
    }
}

data class PersianActionItem(
    val label: String,
    val icon: ImageVector,
    val tint: Color? = null,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Modern Material 3 thumb-friendly action trigger that opens a native BottomSheet instead of
 * a desktop-style floating DropdownMenu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersianActionMenuButton(
    actions: List<PersianActionItem>,
    modifier: Modifier = Modifier,
    buttonLabel: String = "عملیات",
    sheetTitle: String = "عملیات",
    compactIconOnly: Boolean = true,
    testTagName: String = "persian_actions_menu_btn"
) {
    var showSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        if (compactIconOnly) {
            IconButton(
                onClick = { showSheet = true },
                modifier = Modifier
                    .size(40.dp)
                    .testTag(testTagName)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = buttonLabel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        } else {
            FilledTonalButton(
                onClick = { showSheet = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag(testTagName)
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "باز کردن منوی عملیات",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    if (showSheet) {
        ModernBottomSheet(
            onDismissRequest = { showSheet = false },
            title = sheetTitle
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            actions.forEachIndexed { idx, item ->
                if (item.isDestructive && idx > 0 && !actions[idx - 1].isDestructive) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                }
                ModernSheetActionRow(
                    label = item.label,
                    icon = item.icon,
                    tint = item.tint ?: MaterialTheme.colorScheme.primary,
                    isDestructive = item.isDestructive,
                    onClick = {
                        showSheet = false
                        item.onClick()
                    }
                )
            }
        }
    }
}
