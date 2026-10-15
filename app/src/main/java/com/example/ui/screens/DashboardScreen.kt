package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AssetEntity
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@Composable
fun DashboardScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val branchName by viewModel.branchName.collectAsState()
    val totalAssets by viewModel.totalAssetCount.collectAsState()
    val assignedAssets by viewModel.assignedAssetCount.collectAsState()
    val storageAssets by viewModel.storageAssetCount.collectAsState()
    val repairAssets by viewModel.repairOrScrapCount.collectAsState()
    val allAssets by viewModel.allAssets.collectAsState()
    val recentTransferLogs by viewModel.recentTransferLogs.collectAsState()
    val openTickets by viewModel.openTickets.collectAsState()
    val openTicketCount by viewModel.openTicketCount.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Executive Hero Overview Card (Completely clean of any offline sync banner)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("executive_hero_banner")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    BrandNavyPrimary,
                                    Color(0xFF0F3663),
                                    Color(0xFF0A2540)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = BrandTealSecondary.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(BrandTealContainer)
                                    )
                                    Text(
                                        text = "سامانه دارایی‌های $branchName",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandTealContainer
                                    )
                                }
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = DateUtils.formatShamsiDate(System.currentTimeMillis()),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = "مرکز پایش و کنترل دارایی‌های سخت‌افزاری",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 16.sp
                        )

                        Text(
                            text = "مدیریت جامع اموال الکترونیکی، تخصیص به پرسنل، پچ‌پنل‌ها و گزارش‌های فنی",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        // 2. 2x2 Elevated Metric Grid with Rich Tactile Depth and Soft Shadows
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "خلاصه وضعیت تجهیزات شعبه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ElevatedMetricCard(
                        title = "کل تجهیزات",
                        value = totalAssets.toString(),
                        unit = "دستگاه",
                        badge = "۱۰۰٪ پلاک‌کوبی فعال",
                        icon = Icons.Default.Devices,
                        iconTint = BrandNavyPrimary,
                        iconBg = Color(0xFFE2EDFC),
                        valueColor = BrandNavyPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    ElevatedMetricCard(
                        title = "تحویل به پرسنل",
                        value = assignedAssets.toString(),
                        unit = "دستگاه",
                        badge = "فعال در واحدهای اداری",
                        icon = Icons.Default.Badge,
                        iconTint = BrandTealSecondary,
                        iconBg = Color(0xFFD4F7F2),
                        valueColor = BrandTealSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ElevatedMetricCard(
                        title = "موجود در انبار",
                        value = storageAssets.toString(),
                        unit = "دستگاه",
                        badge = "آماده تخصیص به همکاران",
                        icon = Icons.Default.Inventory2,
                        iconTint = Color(0xFF2563EB),
                        iconBg = Color(0xFFDBEAFE),
                        valueColor = Color(0xFF1E3A8A),
                        modifier = Modifier.weight(1f)
                    )
                    ElevatedMetricCard(
                        title = "در تعمیر یا اسقاط",
                        value = repairAssets.toString(),
                        unit = "دستگاه",
                        badge = "نیاز به پیگیری انبار",
                        badgeColor = MaterialTheme.colorScheme.error,
                        icon = Icons.Default.BuildCircle,
                        iconTint = MaterialTheme.colorScheme.error,
                        iconBg = Color(0xFFFEE2E2),
                        valueColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Modern Tactile Quick Actions with Shadows
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "دسترسی سریع و عملیات میدانی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileActionButton(
                        icon = Icons.Default.QrCodeScanner,
                        label = "ثبت دارایی",
                        containerColor = BrandNavyPrimary,
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.showAddEditAssetDialog.value = AssetEntity(
                                assetCode = "SSA-PC-${(1000..9999).random()}",
                                category = "کامپیوتر",
                                computerType = "کیس",
                                brand = "Master Tech",
                                model = "MP600",
                                status = "فعال - تحویل",
                                currentLocationName = "فناوری اطلاعات"
                            )
                        }
                    )

                    TactileActionButton(
                        icon = Icons.Default.PersonAdd,
                        label = "تخصیص",
                        containerColor = BrandTealSecondary,
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(ScreenTab.AssetCatalog) }
                    )

                    TactileActionButton(
                        icon = Icons.Default.ReportProblem,
                        label = "گزارش خرابی",
                        containerColor = Color.White,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        iconTint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(ScreenTab.Maintenance) }
                    )

                    TactileActionButton(
                        icon = Icons.Default.TableView,
                        label = "خروجی اکسل",
                        containerColor = Color.White,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        iconTint = Color(0xFF059669),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.exportAllAssetsToExcel() }
                    )
                }
            }
        }

        // 4. Hardware Category Composition Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, CardBorderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFE2EDFC)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PieChart,
                                    contentDescription = null,
                                    tint = BrandNavyPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "ترکیب سبد سخت‌افزاری شعبه",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = "${DateUtils.formatNumber(totalAssets)} کل",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    val pcCount = allAssets.count { it.category == "کامپیوتر" }
                    val monitorCount = allAssets.count { it.category == "مانیتور" }
                    val printerCount = allAssets.count { it.category == "چاپگر" }
                    val otherCount = allAssets.count { it.category !in listOf("کامپیوتر", "مانیتور", "چاپگر") }

                    if (totalAssets > 0) {
                        val pcPct = (pcCount * 100) / totalAssets
                        val mnPct = (monitorCount * 100) / totalAssets
                        val prPct = (printerCount * 100) / totalAssets
                        val otPct = (otherCount * 100) / totalAssets

                        // Segmented color bar with shadow
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            if (pcCount > 0) Box(modifier = Modifier.weight(pcCount.toFloat()).fillMaxHeight().background(BrandNavyPrimary))
                            if (monitorCount > 0) Box(modifier = Modifier.weight(monitorCount.toFloat()).fillMaxHeight().background(BrandTealSecondary))
                            if (printerCount > 0) Box(modifier = Modifier.weight(printerCount.toFloat()).fillMaxHeight().background(Color(0xFF2563EB)))
                            if (otherCount > 0) Box(modifier = Modifier.weight(otherCount.toFloat()).fillMaxHeight().background(Color(0xFFD97706)))
                        }

                        // 2x2 Category badges
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryLegendCard(
                                    title = "رایانه و مینی‌پی‌سی",
                                    percent = "$pcCount دستگاه ($pcPct٪)",
                                    color = BrandNavyPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                CategoryLegendCard(
                                    title = "نمایشگر و مانیتور",
                                    percent = "$monitorCount دستگاه ($mnPct٪)",
                                    color = BrandTealSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryLegendCard(
                                    title = "چاپگر سازمانی",
                                    percent = "$printerCount دستگاه ($prPct٪)",
                                    color = Color(0xFF2563EB),
                                    modifier = Modifier.weight(1f)
                                )
                                CategoryLegendCard(
                                    title = "تجهیزات شبکه و سایر",
                                    percent = "$otherCount دستگاه ($otPct٪)",
                                    color = Color(0xFFD97706),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = "دیتابیس در حالت اولیه تجاری قرار دارد و تجهیزاتی ثبت نشده است. با ثبت تجهیزات جدید، نمودار سبد سخت‌افزاری فعال خواهد شد.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. Maintenance / PM Status Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, CardBorderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFEE2E2)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Dns,
                                    contentDescription = null,
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "تیکت‌ها و سرویس‌های پیشگیرانه (PM)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            color = if (openTicketCount > 0) Color(0xFFFEE2E2) else Color(0xFFDCFCE7),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (openTicketCount > 0) "$openTicketCount تیکت باز" else "وضعیت پایدار",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (openTicketCount > 0) Color(0xFFDC2626) else Color(0xFF16A34A),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (openTickets.isEmpty()) {
                        Surface(
                            color = Color(0xFFF0FDF4),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFBBF7D0))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "کلیه تجهیزات شعبه در وضعیت پایدار هستند و هیچ تیکت خرابی یا تعمیری فعالی ثبت نشده است.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF15803D),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            openTickets.take(3).forEach { ticket ->
                                Surface(
                                    color = Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${ticket.assetTitle} (${ticket.ticketNumber})",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "واحد ${ticket.locationName} • اولویت: ${ticket.priority}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }

                                        Button(
                                            onClick = { viewModel.navigateTo(ScreenTab.Maintenance) },
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("پیگیری", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Latest Field Activities as Individual Elevated Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "آخرین رویدادهای میدانی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = { viewModel.navigateTo(ScreenTab.AssetCatalog) }) {
                        Text(text = "مشاهده همه", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (recentTransferLogs.isEmpty()) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CardBorderStroke),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "هنوز سابقه گردش یا تخصیصی ثبت نشده است.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "با تحویل اولین تجهیز به پرسنل، گزارش‌های میدانی در اینجا به صورت لحظه‌ای درج می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    recentTransferLogs.take(5).forEach { log ->
                        ActivityCardItem(
                            icon = Icons.Default.SwapHoriz,
                            iconTint = BrandTealSecondary,
                            iconBg = Color(0xFFD4F7F2),
                            title = "${log.transferReason} (${log.assetCode})",
                            subtitle = "از ${log.fromLocation} به ${log.toLocation} (${log.toEmployeeName ?: "انبار"})",
                            time = DateUtils.formatShamsiDate(log.transferDate),
                            code = log.documentNumber.ifBlank { log.assetCode }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ElevatedMetricCard(
    title: String,
    value: String,
    unit: String,
    badge: String,
    badgeColor: Color = BrandTealSecondary,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    valueColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, CardBorderStroke),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = DateUtils.formatNumber(value),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.5.dp, Color(0xFFE2E8F0))
            ) {
                Text(
                    text = badge,
                    fontSize = 10.sp,
                    color = badgeColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun TactileActionButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color = contentColor,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp, pressedElevation = 6.dp),
        border = BorderStroke(1.dp, CardBorderStroke),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (containerColor == Color.White) Color(0xFFF1F5F9) else Color.White.copy(alpha = 0.18f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
fun CategoryLegendCard(
    title: String,
    percent: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = DateUtils.toPersianDigits(percent),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
fun ActivityCardItem(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    time: String,
    code: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.5.dp),
        border = BorderStroke(1.dp, CardBorderStroke),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = DateUtils.toPersianDigits(time),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Text(
                        text = code,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandNavyPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
