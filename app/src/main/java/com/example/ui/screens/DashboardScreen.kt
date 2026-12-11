package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CompactStackedStatusBar
import com.example.ui.components.GroupedListCard
import com.example.ui.components.MiniRingGauge
import com.example.ui.components.ModernCard
import com.example.ui.components.StackedSegment
import com.example.ui.components.StatusDot
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@Composable
fun DashboardScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val totalAssets by viewModel.totalAssetCount.collectAsState()
    val assignedAssets by viewModel.assignedAssetCount.collectAsState()
    val storageAssets by viewModel.storageAssetCount.collectAsState()
    val repairOrScrapAssets by viewModel.repairOrScrapCount.collectAsState()
    val scrapAssets by viewModel.scrapAssetCount.collectAsState()
    val openTicketCount by viewModel.openTicketCount.collectAsState()
    val activeNodes by viewModel.activeNodeCount.collectAsState()
    val idleNodes by viewModel.idleNodeCount.collectAsState()
    val reservedNodes by viewModel.reservedNodeCount.collectAsState()
    val faultyNodes by viewModel.faultyNodeCount.collectAsState()
    val lowStockConsumables by viewModel.lowStockConsumables.collectAsState()
    val ipConflicts by viewModel.ipConflicts.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val allEmployees by viewModel.allEmployees.collectAsState()
    val allLocations by viewModel.allLocations.collectAsState()
    val recentTransfers by viewModel.recentTransferLogs.collectAsState()

    val extras = LocalThemeExtras.current
    val totalNodes = activeNodes + idleNodes + reservedNodes + faultyNodes
    val repairOnlyAssets = (repairOrScrapAssets - scrapAssets).coerceAtLeast(0)
    val categoryBreakdown = remember(allAssets) {
        allAssets.groupingBy { it.category }.eachCount().entries.sortedByDescending { it.value }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(
            start = if (isTablet) 24.dp else 14.dp,
            end = if (isTablet) 24.dp else 14.dp,
            top = 6.dp,
            bottom = 22.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Slate-Cobalt Command Card (Stacked Asset Status Bar + Inline Branch Metrics)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = if (extras.isDark) BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                shadowElevation = if (extras.isDark) 0.dp else 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(colors = extras.headerGradient))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.navigateToAssetsWithStatus("همه") },
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = DateUtils.formatNumber(totalAssets),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        fontSize = 26.sp
                                    )
                                    Text(
                                        text = "تجهیز و دارایی ثبت‌شده",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                                val metaParts = buildList {
                                    activeBranch?.branchCode?.takeIf { it.isNotBlank() }?.let {
                                        add("کد ${DateUtils.toPersianDigits(it)}")
                                    }
                                    BranchPresets.resolveItOfficerName(activeBranch?.itOfficerName, allEmployees)
                                        .takeIf { it.isNotBlank() }
                                        ?.let { add("مسئول IT: $it") }
                                }
                                if (metaParts.isNotEmpty()) {
                                    Text(
                                        text = metaParts.joinToString(" | "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = { viewModel.showBranchSwitcherDialog.value = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.13f),
                                modifier = Modifier.testTag("dashboard_switch_branch_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = "تغییر شعبه",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "شعبه",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Multi-segment visual status bar (Emerald | Blue | Amber | Rose)
                        CompactStackedStatusBar(
                            segments = listOf(
                                StackedSegment("تحویل", assignedAssets, Color(0xFF34D399)),
                                StackedSegment("انبار", storageAssets, Color(0xFF38BDF8)),
                                StackedSegment("تعمیر", repairOnlyAssets, Color(0xFFFBBF24)),
                                StackedSegment("اسقاط", scrapAssets, Color(0xFFFB7185))
                            ),
                            barHeight = 8.dp,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            legendTextColor = Color.White.copy(alpha = 0.85f),
                            showLegend = true
                        )

                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = Color.White.copy(alpha = 0.12f)
                        )

                        // Single dense clickable footer metric bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CommandFooterStat(
                                label = "پرسنل",
                                value = DateUtils.formatNumber(allEmployees.size),
                                onClick = { viewModel.navigateTo(ScreenTab.Employees) }
                            )
                            Text("|", color = Color.White.copy(alpha = 0.28f), fontSize = 11.sp)
                            CommandFooterStat(
                                label = "واحدها",
                                value = DateUtils.formatNumber(allLocations.size),
                                onClick = { viewModel.navigateTo(ScreenTab.Locations) }
                            )
                            Text("|", color = Color.White.copy(alpha = 0.28f), fontSize = 11.sp)
                            CommandFooterStat(
                                label = "پورت‌ها",
                                value = DateUtils.formatNumber(totalNodes),
                                onClick = { viewModel.navigateTo(ScreenTab.NetworkAndNodes) }
                            )
                            Text("|", color = Color.White.copy(alpha = 0.28f), fontSize = 11.sp)
                            CommandFooterStat(
                                label = "تیکت باز",
                                value = DateUtils.formatNumber(openTicketCount),
                                highlight = openTicketCount > 0,
                                onClick = { viewModel.navigateTo(ScreenTab.Maintenance) }
                            )
                        }
                    }
                }
            }
        }

        // 2. Compact Operational Alerts Strip (only when active alerts exist)
        if (openTicketCount > 0 || lowStockConsumables.isNotEmpty() || ipConflicts.isNotEmpty() || scrapAssets > 0) {
            item {
                ModernCard(
                    onClick = { viewModel.showSystemStatusDialog.value = true },
                    containerColor = extras.warningContainer,
                    borderColor = extras.warning.copy(alpha = 0.35f),
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_alerts_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "هشدارهای عملیاتی",
                            tint = extras.warning,
                            modifier = Modifier.size(19.dp)
                        )
                        val alerts = buildList {
                            if (openTicketCount > 0) add("${DateUtils.formatNumber(openTicketCount)} تیکت باز")
                            if (ipConflicts.isNotEmpty()) add("${DateUtils.formatNumber(ipConflicts.size)} تداخل IP")
                            if (lowStockConsumables.isNotEmpty()) add("${DateUtils.formatNumber(lowStockConsumables.size)} کمبود مصرفی")
                            if (scrapAssets > 0) add("${DateUtils.formatNumber(scrapAssets)} اسقاطی")
                        }
                        Text(
                            text = alerts.joinToString(" | "),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "مشاهده جزئیات",
                            tint = extras.warning,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 3. Slim Borderless 4-Icon Quick-Action Strip (UniFi / Linear Style)
        item {
            val quickTiles = listOf(
                QuickTileSpec(
                    title = "ثبت تجهیز",
                    icon = Icons.Rounded.Add,
                    accent = MaterialTheme.colorScheme.secondary,
                    tag = "quick_add_asset",
                    onClick = { viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft() }
                ),
                QuickTileSpec(
                    title = "پرسنل",
                    icon = Icons.Rounded.Groups,
                    accent = MaterialTheme.colorScheme.primary,
                    tag = "quick_employees",
                    onClick = { viewModel.navigateTo(ScreenTab.Employees) }
                ),
                QuickTileSpec(
                    title = "ثبت خرابی",
                    icon = Icons.Rounded.BuildCircle,
                    accent = extras.warning,
                    tag = "quick_add_ticket",
                    onClick = { viewModel.showNewTicketPickerDialog.value = true }
                ),
                QuickTileSpec(
                    title = "اسکن کد",
                    icon = Icons.Rounded.QrCodeScanner,
                    accent = extras.info,
                    tag = "quick_scan_barcode",
                    onClick = { viewModel.showBarcodeScanModal.value = true }
                )
            )
            val tabletExtras = if (isTablet) {
                listOf(
                    QuickTileSpec(
                        title = "مصرفی",
                        icon = Icons.Rounded.Inventory,
                        accent = extras.purple,
                        tag = "quick_consumables",
                        onClick = { viewModel.navigateTo(ScreenTab.Consumables) }
                    ),
                    QuickTileSpec(
                        title = "گزارش اکسل",
                        icon = Icons.Rounded.TableView,
                        accent = extras.success,
                        tag = "quick_reports",
                        onClick = { viewModel.navigateTo(ScreenTab.Reports) }
                    )
                )
            } else emptyList()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (quickTiles + tabletExtras).forEach { tile ->
                    CompactQuickActionButton(
                        spec = tile,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Compact 2x2 KPI Grid with Mini Circular Progress Rings
        item {
            val safeTotal = totalAssets.coerceAtLeast(1).toFloat()
            val kpiItems = listOf(
                RingKpiItem(
                    title = "تحویل‌شده به پرسنل",
                    value = assignedAssets,
                    ratio = if (totalAssets > 0) assignedAssets / safeTotal else 0f,
                    tint = extras.success,
                    tag = "kpi_assigned",
                    onClick = { viewModel.navigateToAssetsWithStatus("تحویل‌شده") }
                ),
                RingKpiItem(
                    title = "موجود در انبار IT",
                    value = storageAssets,
                    ratio = if (totalAssets > 0) storageAssets / safeTotal else 0f,
                    tint = extras.info,
                    tag = "kpi_storage",
                    onClick = { viewModel.navigateToAssetsWithStatus("در انبار") }
                ),
                RingKpiItem(
                    title = "در تعمیر | اسقاط",
                    value = repairOrScrapAssets,
                    ratio = if (totalAssets > 0) repairOrScrapAssets / safeTotal else 0f,
                    tint = extras.warning,
                    tag = "kpi_repair",
                    onClick = { viewModel.navigateToAssetsWithStatus("تعمیر و اسقاط") }
                ),
                RingKpiItem(
                    title = "تیکت‌های باز",
                    value = openTicketCount,
                    ratio = if (openTicketCount > 0) (openTicketCount / 10f).coerceIn(0.15f, 1f) else 0f,
                    tint = extras.error,
                    tag = "kpi_tickets",
                    onClick = { viewModel.navigateTo(ScreenTab.Maintenance) }
                )
            )

            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    kpiItems.forEach { kpi ->
                        CompactRingKpiCard(kpi = kpi, modifier = Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        CompactRingKpiCard(kpi = kpiItems[0], modifier = Modifier.weight(1f))
                        CompactRingKpiCard(kpi = kpiItems[1], modifier = Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        CompactRingKpiCard(kpi = kpiItems[2], modifier = Modifier.weight(1f))
                        CompactRingKpiCard(kpi = kpiItems[3], modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // 5. Compact Patch-Panel Network Capacity Card (Multi-segment bar)
        item {
            ModernCard(
                onClick = { viewModel.navigateTo(ScreenTab.NetworkAndNodes) },
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lan,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ظرفیت شبکه و پچ‌پنل",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val pct = if (totalNodes > 0) (activeNodes * 100) / totalNodes else 0
                        Text(
                            text = if (totalNodes > 0) {
                                "${DateUtils.formatNumber(activeNodes)} / ${DateUtils.formatNumber(totalNodes)} (${DateUtils.formatNumber(pct)}٪)"
                            } else "تعریف نشده",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    CompactStackedStatusBar(
                        segments = listOf(
                            StackedSegment("متصل", activeNodes, extras.success),
                            StackedSegment("رزرو", reservedNodes, extras.warning),
                            StackedSegment("آزاد", idleNodes, MaterialTheme.colorScheme.outlineVariant),
                            StackedSegment("معیوب", faultyNodes, extras.error)
                        ),
                        barHeight = 7.dp,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        legendTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        showLegend = true
                    )
                }
            }
        }

        // 6. Compact Category Breakdown Strip (only when assets exist)
        if (categoryBreakdown.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ترکیب تجهیزات شعبه",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${DateUtils.formatNumber(categoryBreakdown.size)} گروه",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categoryBreakdown) { (cat, count) ->
                            ModernCard(
                                onClick = {
                                    viewModel.setCategoryFilter(cat)
                                    viewModel.setStatusFilter("همه")
                                    viewModel.navigateTo(ScreenTab.AssetCatalog)
                                },
                                cornerRadius = 11.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = DateUtils.formatNumber(count),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Compact Grouped Recent Activity Card (UniFi / Linear Feed Style)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "فعالیت‌ها و نقل‌وانتقالات اخیر",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (recentTransfers.isNotEmpty()) {
                        Text(
                            text = "${DateUtils.formatNumber(recentTransfers.size)} رویداد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                GroupedListCard(cornerRadius = 16.dp) {
                    if (recentTransfers.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "هنوز هیچ جابجایی یا تحویل اموالی در این شعبه ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val topLogs = recentTransfers.take(5)
                        topLogs.forEachIndexed { idx, log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatusDot(
                                    color = MaterialTheme.colorScheme.secondary,
                                    size = 8.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${log.assetCode} | ${log.transferReason}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val destText = buildList {
                                        add("از ${log.fromLocation} به ${log.toLocation}")
                                        log.toEmployeeName?.takeIf { it.isNotBlank() }?.let { add(it) }
                                    }.joinToString(" | ")
                                    Text(
                                        text = destText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = DateUtils.formatRelativeTime(log.transferDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (idx < topLogs.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QuickTileSpec(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

private data class RingKpiItem(
    val title: String,
    val value: Int,
    val ratio: Float,
    val tint: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun CommandFooterStat(
    label: String,
    value: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (highlight) Color(0xFFFBBF24) else Color.White
        )
    }
}

@Composable
private fun CompactQuickActionButton(
    spec: QuickTileSpec,
    modifier: Modifier = Modifier
) {
    val extras = LocalThemeExtras.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = spec.onClick)
            .padding(vertical = 4.dp)
            .testTag(spec.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (extras.isDark) spec.accent.copy(alpha = 0.16f) else spec.accent.copy(alpha = 0.12f),
            border = if (extras.isDark) BorderStroke(0.75.dp, spec.accent.copy(alpha = 0.3f)) else null,
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.title,
                    tint = spec.accent,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Text(
            text = spec.title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompactRingKpiCard(
    kpi: RingKpiItem,
    modifier: Modifier = Modifier
) {
    ModernCard(
        onClick = kpi.onClick,
        cornerRadius = 16.dp,
        modifier = modifier.testTag(kpi.tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = kpi.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateUtils.formatNumber(kpi.value),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            MiniRingGauge(
                progress = kpi.ratio,
                color = kpi.tint,
                size = 38.dp,
                strokeWidth = 4.5.dp
            )
        }
    }
}
