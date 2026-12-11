package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.ModernBottomSheet
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemStatusDialog(
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val openTickets by viewModel.openTickets.collectAsState()
    val ipConflicts by viewModel.ipConflicts.collectAsState()
    val lowStockConsumables by viewModel.lowStockConsumables.collectAsState()
    val totalAssets by viewModel.totalAssetCount.collectAsState()
    val activeNodes by viewModel.activeNodeCount.collectAsState()
    val idleNodes by viewModel.idleNodeCount.collectAsState()
    val themeExtras = LocalThemeExtras.current

    val hasAnyAlerts = openTickets.isNotEmpty() || ipConflicts.isNotEmpty() || lowStockConsumables.isNotEmpty()

    ModernBottomSheet(
        title = "مرکز هشدارها و وضعیت عملیاتی",
        subtitle = activeBranch?.let { BranchPresets.formatBranchTitle(it.branchName) },
        onDismissRequest = onDismiss
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .testTag("system_status_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasAnyAlerts) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = themeExtras.successContainer,
                        border = BorderStroke(1.dp, themeExtras.success.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = themeExtras.success, modifier = Modifier.size(28.dp))
                            Column {
                                Text(
                                    text = "وضعیت شعبه کاملاً پایدار است",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = themeExtras.success
                                )
                                Text(
                                    text = "هیچ تیکت باز، تداخل IP یا کمبود قطعه مصرفی در این شعبه گزارش نشده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (ipConflicts.isNotEmpty()) {
                item {
                    Text(
                        text = "تداخل آدرس IP (${DateUtils.formatNumber(ipConflicts.size)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = themeExtras.error
                    )
                }
                items(ipConflicts) { conflict ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = themeExtras.errorContainer,
                        border = BorderStroke(1.dp, themeExtras.error.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                viewModel.navigateTo(ScreenTab.NetworkAndNodes)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = themeExtras.error)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "IP تکراری: ${conflict.ipAddress}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = themeExtras.error
                                )
                                Text(
                                    text = "تجهیزات: ${conflict.assetCodes.joinToString(" ، ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = themeExtras.error)
                        }
                    }
                }
            }

            if (openTickets.isNotEmpty()) {
                item {
                    Text(
                        text = "تیکت‌های تعمیراتی باز (${DateUtils.formatNumber(openTickets.size)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = themeExtras.warning
                    )
                }
                items(openTickets.take(5), key = { it.id }) { tk ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = themeExtras.warningContainer,
                        border = BorderStroke(1.dp, themeExtras.warning.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                viewModel.showEditTicketDialog.value = tk
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.BuildCircle, contentDescription = null, tint = themeExtras.warning)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tk.assetTitle} (${tk.assetCode}) | ${tk.priority}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${tk.issueDescription} (${tk.status})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = themeExtras.warning)
                        }
                    }
                }
            }

            if (lowStockConsumables.isNotEmpty()) {
                item {
                    Text(
                        text = "کسری انبار قطعات مصرفی (${DateUtils.formatNumber(lowStockConsumables.size)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = themeExtras.purple
                    )
                }
                items(lowStockConsumables.take(5), key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = themeExtras.purpleContainer,
                        border = BorderStroke(1.dp, themeExtras.purple.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                viewModel.navigateTo(ScreenTab.Consumables)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Inventory, contentDescription = null, tint = themeExtras.purple)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "موجودی فعلی: ${DateUtils.formatNumber(item.quantity)} ${item.unit} (حداقل مجاز: ${DateUtils.formatNumber(item.minThreshold)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = themeExtras.purple)
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "خلاصه وضعیت سامانه شعبه",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "کل اموال ثبت‌شده: ${DateUtils.formatNumber(totalAssets)} | نود متصل: ${DateUtils.formatNumber(activeNodes)} | نود آزاد: ${DateUtils.formatNumber(idleNodes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "نسخه برنامه تأمین نت: ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)} (کد ساخت ${DateUtils.formatNumber(BuildConfig.VERSION_CODE)})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("system_status_version_text")
                        )
                    }
                }
            }
        }
    }
}
