package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.example.BuildConfig
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@Composable
fun MoreMenuScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allBranches by viewModel.allBranches.collectAsState()
    val employees by viewModel.allEmployees.collectAsState()
    val locations by viewModel.allLocations.collectAsState()
    val consumables by viewModel.allConsumables.collectAsState()
    val lowStock by viewModel.lowStockConsumables.collectAsState()
    val totalAssets by viewModel.totalAssetCount.collectAsState()

    val allOptions by viewModel.allOptions.collectAsState()

    val themeExtras = LocalThemeExtras.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer

    val menuItems = remember(employees.size, locations.size, consumables.size, lowStock.size, totalAssets, allBranches.size, allOptions.size, primaryColor, secondaryColor) {
        listOf(
            MoreMenuItem(
                title = "انبارداری قطعات مصرفی",
                subtitle = "ثبت سریال‌دار، تحویل به همکاران و تایم‌لاین گردش ماوس، کیبورد و کارتریج",
                badge = "${DateUtils.formatNumber(consumables.size)} قلم",
                badgeAlert = false,
                icon = Icons.Rounded.Inventory,
                tint = AccentPurple,
                bg = AccentPurple.copy(alpha = 0.14f),
                tag = "menu_consumables",
                onClick = { viewModel.navigateTo(ScreenTab.Consumables) }
            ),
            MoreMenuItem(
                title = "گزارش‌های اکسل",
                subtitle = "خروجی اکسل راست‌چین و آماده چاپ اموال، تعمیرات، شبکه و انبار",
                badge = "${DateUtils.formatNumber(totalAssets)} دارایی",
                icon = Icons.Rounded.Assessment,
                tint = StatusSuccess,
                bg = StatusSuccess.copy(alpha = 0.14f),
                tag = "menu_reports",
                onClick = { viewModel.navigateTo(ScreenTab.Reports) }
            ),
            MoreMenuItem(
                title = "همگام‌سازی USB با ویندوز",
                subtitle = "انتقال و ادغام دوطرفه اطلاعات گوشی و رایانه با کابل USB",
                badge = "کابل USB",
                icon = Icons.Rounded.Usb,
                tint = primaryColor,
                bg = primaryContainer,
                tag = "menu_usb_sync",
                onClick = { viewModel.navigateTo(ScreenTab.UsbSync) }
            ),
            MoreMenuItem(
                title = "تعاریف و انتخاب‌های سریع",
                subtitle = "ویرایش برندها، مدل‌های هر برند، سخت‌افزار و رک‌های شبکه",
                badge = "${DateUtils.formatNumber(allOptions.size)} مورد",
                icon = Icons.Rounded.Tune,
                tint = secondaryColor,
                bg = secondaryContainer,
                tag = "menu_presets_manager",
                onClick = { viewModel.navigateTo(ScreenTab.PresetsManager) }
            ),
            MoreMenuItem(
                title = "پرسنل و تحویل‌گیرندگان",
                subtitle = "مدیریت همکاران شعبه، ورود گروهی اکسل و صدور صورتجلسه راست‌چین",
                badge = "${DateUtils.formatNumber(employees.size)} نفر",
                icon = Icons.Rounded.Groups,
                tint = primaryColor,
                bg = primaryContainer,
                tag = "menu_employees",
                onClick = { viewModel.navigateTo(ScreenTab.Employees) }
            ),
            MoreMenuItem(
                title = "واحدها، اتاق‌ها و سمت‌های سازمانی",
                subtitle = "ساختار اداری، اتاق‌ها، انبارها و مدیریت سمت‌های سازمانی شعبه",
                badge = "${DateUtils.formatNumber(locations.size)} واحد",
                icon = Icons.Rounded.MeetingRoom,
                tint = secondaryColor,
                bg = secondaryContainer,
                tag = "menu_locations",
                onClick = { viewModel.navigateTo(ScreenTab.Locations) }
            ),
            MoreMenuItem(
                title = "مدیریت شعبات",
                subtitle = "ویرایش مشخصات شعبه فعال، تعریف شعبه جدید و تعویض یا حذف شعبه",
                badge = "${DateUtils.formatNumber(allBranches.size)} شعبه",
                icon = Icons.Rounded.AccountBalance,
                tint = primaryColor,
                bg = primaryContainer,
                tag = "menu_branches",
                onClick = { viewModel.navigateTo(ScreenTab.Branches) }
            ),
            MoreMenuItem(
                title = "تنظیمات اپلیکیشن و پشتیبان‌گیری",
                subtitle = "تم رنگی، حالت شب، اندازه فونت، بکاپ و بازیابی و بازنشانی",
                badge = "نسخه ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)}",
                icon = Icons.Rounded.Settings,
                tint = StatusWarning,
                bg = StatusWarning.copy(alpha = 0.16f),
                tag = "menu_settings",
                onClick = { viewModel.navigateTo(ScreenTab.Settings) }
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("more_menu_screen"),
        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Branch Identity Card — clean top-aligned layout matching Dashboard
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(themeExtras.headerGradient))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.showBranchSwitcherDialog.value = true }
                                .testTag("more_switch_branch_btn")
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

                    val metaParts = buildList {
                        activeBranch?.branchCode?.takeIf { it.isNotBlank() }?.let { add("کد شعبه: ${DateUtils.toPersianDigits(it)}") }
                        activeBranch?.itOfficerName?.takeIf { it.isNotBlank() }?.let { add("مسئول IT: $it") }
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(
                            text = metaParts.joinToString("  |  "),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Menu items: 2 columns on tablet, vertical cards on phone
        if (isTablet) {
            item {
                val rows = menuItems.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                MoreMenuCard(item = item, modifier = Modifier.weight(1f))
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            items(menuItems.size) { index ->
                MoreMenuCard(item = menuItems[index], modifier = Modifier.fillMaxWidth())
            }
        }

        // App Version Footer Badge
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("more_menu_version_footer")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "سامانه مدیریت اموال و شبکه تأمین نت",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "نسخه ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

private data class MoreMenuItem(
    val title: String,
    val subtitle: String,
    val badge: String,
    val badgeAlert: Boolean = false,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun MoreMenuCard(
    item: MoreMenuItem,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.tag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(item.bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.tint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (item.badgeAlert) StatusWarning.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = item.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.badgeAlert) StatusWarning else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}
