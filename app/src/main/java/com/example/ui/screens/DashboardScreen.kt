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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AssetTransferLogEntity
import com.example.ui.components.GraphicalTimelineItem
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

    val totalNodes = activeNodes + idleNodes + reservedNodes + faultyNodes
    val categoryBreakdown = remember(allAssets) {
        allAssets.groupingBy { it.category }.eachCount().entries.sortedByDescending { it.value }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(
            horizontal = if (isTablet) 24.dp else 16.dp,
            vertical = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Active Branch Hero Summary Banner
        item {
            val extras = LocalThemeExtras.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(colors = extras.headerGradient)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeBranch?.orgTitle ?: "سازمان تأمین اجتماعی",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandTealContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = activeBranch?.let { BranchPresets.formatBranchTitle(it.branchName) } ?: "شعبه فعال",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val metaParts = buildList {
                                activeBranch?.branchCode?.takeIf { it.isNotBlank() }?.let { add("کد شعبه: ${DateUtils.toPersianDigits(it)}") }
                                activeBranch?.itOfficerName?.takeIf { it.isNotBlank() }?.let { add("مسئول IT: $it") }
                            }
                            if (metaParts.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = metaParts.joinToString("  |  "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.showBranchSwitcherDialog.value = true }
                                .testTag("dashboard_switch_branch_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "تغییر شعبه",
                                    tint = BrandTealContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "تغییر شعبه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Clickable branch quick telemetry row (#11 fast navigation to Employees/Assets/Locations/Network)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMiniPill(
                            label = "کل اموال",
                            value = DateUtils.formatNumber(totalAssets),
                            onClick = { viewModel.navigateToAssetsWithStatus("همه") },
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniPill(
                            label = "پرسنل",
                            value = DateUtils.formatNumber(allEmployees.size),
                            onClick = { viewModel.navigateTo(ScreenTab.Employees) },
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniPill(
                            label = "واحدها",
                            value = DateUtils.formatNumber(allLocations.size),
                            onClick = { viewModel.navigateTo(ScreenTab.Locations) },
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniPill(
                            label = "پورت شبکه",
                            value = DateUtils.formatNumber(totalNodes),
                            onClick = { viewModel.navigateTo(ScreenTab.NetworkAndNodes) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Operational Alert Banner (Only visible if real alerts exist in this branch!)
        if (openTicketCount > 0 || lowStockConsumables.isNotEmpty() || ipConflicts.isNotEmpty() || scrapAssets > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.showSystemStatusDialog.value = true }
                        .testTag("dashboard_alerts_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(StatusWarning.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "هشدارهای عملیاتی",
                                tint = StatusWarning,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "هشدارهای فعال این شعبه",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusWarning
                            )
                            val alerts = buildList {
                                if (openTicketCount > 0) add("${DateUtils.formatNumber(openTicketCount)} تیکت باز")
                                if (ipConflicts.isNotEmpty()) add("${DateUtils.formatNumber(ipConflicts.size)} تداخل IP")
                                if (lowStockConsumables.isNotEmpty()) add("${DateUtils.formatNumber(lowStockConsumables.size)} کمبود قطعه مصرفی")
                                if (scrapAssets > 0) add("${DateUtils.formatNumber(scrapAssets)} تجهیز اسقاطی")
                            }
                            Text(
                                text = alerts.joinToString("  |  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "مشاهده جزئیات",
                            tint = StatusWarning
                        )
                    }
                }
            }
        }

        // 3. Quick 1-Tap IT Actions (Includes direct access to Employees #11)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "عملیات سریع مسئول فناوری",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        QuickActionButton(
                            title = "ثبت تجهیز",
                            icon = Icons.Rounded.AddBox,
                            accent = BrandTealSecondary,
                            tag = "quick_add_asset",
                            onClick = { viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft() }
                        )
                    }
                    item {
                        QuickActionButton(
                            title = "همکاران / پرسنل",
                            icon = Icons.Rounded.Groups,
                            accent = BrandNavyPrimary,
                            tag = "quick_employees",
                            onClick = { viewModel.navigateTo(ScreenTab.Employees) }
                        )
                    }
                    item {
                        QuickActionButton(
                            title = "ثبت خرابی",
                            icon = Icons.Rounded.BuildCircle,
                            accent = StatusWarning,
                            tag = "quick_add_ticket",
                            onClick = { viewModel.showNewTicketPickerDialog.value = true }
                        )
                    }
                    item {
                        QuickActionButton(
                            title = "جستجو / بارکد",
                            icon = Icons.Rounded.QrCodeScanner,
                            accent = StatusInfo,
                            tag = "quick_scan_barcode",
                            onClick = { viewModel.showBarcodeScanModal.value = true }
                        )
                    }
                    item {
                        QuickActionButton(
                            title = "انبارداری مصرفی",
                            icon = Icons.Rounded.Inventory,
                            accent = AccentPurple,
                            tag = "quick_consumables",
                            onClick = { viewModel.navigateTo(ScreenTab.Consumables) }
                        )
                    }
                    item {
                        QuickActionButton(
                            title = "گزارش اکسل",
                            icon = Icons.Rounded.TableView,
                            accent = StatusSuccess,
                            tag = "quick_reports",
                            onClick = { viewModel.navigateTo(ScreenTab.Reports) }
                        )
                    }
                }
            }
        }

        // 4. Interactive KPI Cards (4-col on tablet, 2x2 grid on phone)
        item {
            val kpiItems = listOf(
                KpiItem(
                    title = "تحویل‌شده به پرسنل",
                    value = assignedAssets,
                    icon = Icons.Rounded.HowToReg,
                    tint = StatusSuccess,
                    bg = StatusSuccessContainer,
                    tag = "kpi_assigned",
                    onClick = { viewModel.navigateToAssetsWithStatus("تحویل‌شده") }
                ),
                KpiItem(
                    title = "موجود در انبار IT",
                    value = storageAssets,
                    icon = Icons.Rounded.Inventory2,
                    tint = StatusInfo,
                    bg = StatusInfoContainer,
                    tag = "kpi_storage",
                    onClick = { viewModel.navigateToAssetsWithStatus("در انبار") }
                ),
                KpiItem(
                    title = "در تعمیر / اسقاط",
                    value = repairOrScrapAssets,
                    icon = Icons.Rounded.Handyman,
                    tint = StatusWarning,
                    bg = StatusWarningContainer,
                    tag = "kpi_repair",
                    onClick = { viewModel.navigateToAssetsWithStatus("تعمیر و اسقاط") }
                ),
                KpiItem(
                    title = "تیکت‌های باز",
                    value = openTicketCount,
                    icon = Icons.Rounded.Engineering,
                    tint = StatusError,
                    bg = StatusErrorContainer,
                    tag = "kpi_tickets",
                    onClick = { viewModel.navigateTo(ScreenTab.Maintenance) }
                )
            )

            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    kpiItems.forEach { kpi ->
                        DashboardKpiCard(kpi = kpi, modifier = Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardKpiCard(kpi = kpiItems[0], modifier = Modifier.weight(1f))
                        DashboardKpiCard(kpi = kpiItems[1], modifier = Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardKpiCard(kpi = kpiItems[2], modifier = Modifier.weight(1f))
                        DashboardKpiCard(kpi = kpiItems[3], modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // 5. Empty-Branch Commercial Setup Checklist (when branch has 0 assets)
        if (totalAssets == 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "شروع سریع ثبت اطلاعات شعبه",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "این شعبه به صورت خام و آماده بهره‌برداری تجاری است. می‌توانید با گام‌های زیر در چند دقیقه اموال، شبکه و پرسنل شعبه را ثبت کنید:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.showAddEditAssetDialog.value = viewModel.createEmptyAssetDraft() },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("empty_dash_add_asset"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ثبت تجهیز", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { viewModel.navigateTo(ScreenTab.Employees) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ثبت پرسنل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // 6. Network Capacity + Category Distribution (side by side on tablet)
        item {
            val networkCard: @Composable (Modifier) -> Unit = { mod ->
                Card(
                    modifier = mod.clickable { viewModel.navigateTo(ScreenTab.NetworkAndNodes) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Lan, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "ظرفیت شبکه و پچ‌پنل",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (totalNodes > 0) "${DateUtils.formatNumber(activeNodes)} / ${DateUtils.formatNumber(totalNodes)} متصل" else "تعریف نشده",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        val ratio = if (totalNodes > 0) activeNodes.toFloat() / totalNodes.toFloat() else 0f
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "متصل: ${DateUtils.formatNumber(activeNodes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusSuccess
                            )
                            Text(
                                text = "آزاد: ${DateUtils.formatNumber(idleNodes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "رزرو: ${DateUtils.formatNumber(reservedNodes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusWarning
                            )
                        }
                    }
                }
            }

            val breakdownCard: @Composable (Modifier) -> Unit = { mod ->
                Card(
                    modifier = mod,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "ترکیب تجهیزات شعبه",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${DateUtils.formatNumber(categoryBreakdown.size)} گروه",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (categoryBreakdown.isEmpty()) {
                            Text(
                                text = "هنوز تجهیزی برای این شعبه ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(categoryBreakdown) { (cat, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.clickable {
                                            viewModel.setCategoryFilter(cat)
                                            viewModel.setStatusFilter("همه")
                                            viewModel.navigateTo(ScreenTab.AssetCatalog)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = cat,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = DateUtils.formatNumber(count),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    networkCard(Modifier.weight(1f))
                    breakdownCard(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    networkCard(Modifier.fillMaxWidth())
                    breakdownCard(Modifier.fillMaxWidth())
                }
            }
        }

        // 7. Graphical Recent Transfers Timeline (#27)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تایم‌لاین نقل‌وانتقالات اخیر شعبه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (recentTransfers.isNotEmpty()) {
                    Text(
                        text = "${DateUtils.formatNumber(recentTransfers.size)} رویداد اخیر",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (recentTransfers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "هنوز هیچ جابجایی یا تحویل اموالی در این شعبه ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            val topLogs = recentTransfers.take(8)
            items(topLogs.indices.toList(), key = { idx -> topLogs[idx].id }) { idx ->
                val log = topLogs[idx]
                GraphicalTimelineItem(
                    title = "${log.assetCode}  |  ${log.transferReason}",
                    subtitle = "از: ${log.fromLocation}  ←  به: ${log.toLocation}" +
                        (log.toEmployeeName?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                    dateText = DateUtils.formatRelativeTime(log.transferDate),
                    icon = Icons.Rounded.SwapHoriz,
                    accentColor = BrandTealSecondary,
                    isFirst = idx == 0,
                    isLast = idx == topLogs.lastIndex,
                    footerText = log.documentNumber.takeIf { it.isNotBlank() }?.let { "شماره سند: $it" }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

private data class KpiItem(
    val title: String,
    val value: Int,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun HeroMiniPill(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    title: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun DashboardKpiCard(
    kpi: KpiItem,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = kpi.onClick)
            .testTag(kpi.tag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(kpi.tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = kpi.icon,
                        contentDescription = kpi.title,
                        tint = kpi.tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = DateUtils.formatNumber(kpi.value),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = kpi.tint
                )
            }
            Text(
                text = kpi.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
