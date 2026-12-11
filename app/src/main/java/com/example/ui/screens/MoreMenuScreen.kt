package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.ModernCard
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
    val extras = LocalThemeExtras.current
    val activeBranch by viewModel.activeBranch.collectAsState()
    val allBranches by viewModel.allBranches.collectAsState()
    val employees by viewModel.allEmployees.collectAsState()
    val locations by viewModel.allLocations.collectAsState()
    val consumables by viewModel.allConsumables.collectAsState()
    val totalAssets by viewModel.totalAssetCount.collectAsState()
    val allOptions by viewModel.allOptions.collectAsState()
    val darkMode by viewModel.darkMode.collectAsState()

    val isSystemDark = isSystemInDarkTheme()
    val isDarkActive = when (darkMode) {
        AppDarkMode.DARK -> true
        AppDarkMode.LIGHT -> false
        AppDarkMode.SYSTEM -> isSystemDark
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer

    val operationsItems = remember(
        employees.size,
        locations.size,
        consumables.size,
        totalAssets,
        primaryColor,
        secondaryColor,
        extras
    ) {
        listOf(
            MoreMenuItem(
                title = "پرسنل و تحویل‌گیرندگان",
                subtitle = "مدیریت همکاران، ورود گروهی اکسل و صورتجلسه",
                badge = "${DateUtils.formatNumber(employees.size)} نفر",
                icon = Icons.Rounded.Groups,
                tint = primaryColor,
                bg = primaryContainer,
                tag = "menu_employees",
                onClick = { viewModel.navigateTo(ScreenTab.Employees) }
            ),
            MoreMenuItem(
                title = "واحدها، اتاق‌ها و سمت‌ها",
                subtitle = "ساختار اداری، اتاق‌ها، انبارها و سمت‌های سازمانی",
                badge = "${DateUtils.formatNumber(locations.size)} واحد",
                icon = Icons.Rounded.MeetingRoom,
                tint = secondaryColor,
                bg = secondaryContainer,
                tag = "menu_locations",
                onClick = { viewModel.navigateTo(ScreenTab.Locations) }
            ),
            MoreMenuItem(
                title = "انبارداری قطعات مصرفی",
                subtitle = "انبار سریال‌دار، تحویل و تایم‌لاین گردش اقلام",
                badge = "${DateUtils.formatNumber(consumables.size)} قلم",
                icon = Icons.Rounded.Inventory,
                tint = extras.purple,
                bg = extras.purpleContainer,
                tag = "menu_consumables",
                onClick = { viewModel.navigateTo(ScreenTab.Consumables) }
            ),
            MoreMenuItem(
                title = "گزارش‌های اکسل",
                subtitle = "خروجی اکسل راست‌چین اموال، تعمیرات، شبکه و انبار",
                badge = "${DateUtils.formatNumber(totalAssets)} دارایی",
                icon = Icons.Rounded.Assessment,
                tint = extras.success,
                bg = extras.successContainer,
                tag = "menu_reports",
                onClick = { viewModel.navigateTo(ScreenTab.Reports) }
            )
        )
    }

    val uniquePresetsCount = remember(allOptions) {
        allOptions
            .filter { it.category != BranchPresets.OPT_JOB_ROLE }
            .distinctBy { opt ->
                when (opt.category) {
                    BranchPresets.OPT_BRAND, BranchPresets.OPT_MODEL ->
                        "${opt.category}|${opt.optionValue.trim().lowercase()}"
                    else ->
                        "${opt.category}|${opt.itemGroup.trim().lowercase()}|${opt.optionValue.trim().lowercase()}"
                }
            }
            .size
    }

    val systemItems = remember(
        allBranches.size,
        uniquePresetsCount,
        primaryColor,
        secondaryColor,
        extras
    ) {
        listOf(
            MoreMenuItem(
                title = "همگام‌سازی USB با ویندوز",
                subtitle = "انتقال و ادغام دوطرفه داده‌ها با کابل USB",
                badge = "USB",
                icon = Icons.Rounded.Usb,
                tint = primaryColor,
                bg = primaryContainer,
                tag = "menu_usb_sync",
                onClick = { viewModel.navigateTo(ScreenTab.UsbSync) }
            ),
            MoreMenuItem(
                title = "تعاریف پایه و پیش‌فرض‌ها",
                subtitle = "دسته‌بندی‌ها، برندها، مدل‌ها، سخت‌افزار و رک‌ها",
                badge = "${DateUtils.formatNumber(uniquePresetsCount)} مورد",
                icon = Icons.Rounded.Tune,
                tint = secondaryColor,
                bg = secondaryContainer,
                tag = "menu_presets_manager",
                onClick = { viewModel.navigateTo(ScreenTab.PresetsManager) }
            ),
            MoreMenuItem(
                title = "مدیریت شعبات",
                subtitle = "ویرایش مشخصات شعبه فعال، تعریف یا تغییر شعبه",
                badge = "${DateUtils.formatNumber(allBranches.size)} شعبه",
                icon = Icons.Rounded.AccountBalance,
                tint = primaryColor,
                bg = primaryContainer,
                tag = "menu_branches",
                onClick = { viewModel.navigateTo(ScreenTab.Branches) }
            ),
            MoreMenuItem(
                title = "تنظیمات و پشتیبان‌گیری",
                subtitle = "تم رنگی، اندازه فونت، بکاپ JSON و بازنشانی",
                badge = "نسخه ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)}",
                icon = Icons.Rounded.Settings,
                tint = extras.warning,
                bg = extras.warningContainer,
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
        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact Tonal Active Branch Strip
        item {
            ModernCard(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = activeBranch?.let { BranchPresets.formatBranchTitle(it.branchName) } ?: "شعبه فعال",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = buildList {
                                activeBranch?.branchCode?.takeIf { it.isNotBlank() }?.let { add("کد ${DateUtils.toPersianDigits(it)}") }
                                BranchPresets.resolveItOfficerName(activeBranch?.itOfficerName, employees)
                                    .takeIf { it.isNotBlank() }
                                    ?.let { add(it) }
                            }.joinToString(" | ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = { viewModel.showBranchSwitcherDialog.value = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("more_switch_branch_btn")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تغییر", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick 1-Tap Dark Mode Toggle Card
        item {
            ModernCard(
                onClick = {
                    viewModel.setDarkMode(if (isDarkActive) AppDarkMode.LIGHT else AppDarkMode.DARK)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("more_dark_mode_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkActive) extras.warningContainer else MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDarkActive) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = "حالت شب",
                            tint = if (isDarkActive) extras.warning else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حالت شب (Dark Mode)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (darkMode) {
                                AppDarkMode.DARK -> "فعال | نمای تیره و کم‌مصرف"
                                AppDarkMode.LIGHT -> "غیرفعال | نمای روشن روز"
                                AppDarkMode.SYSTEM -> "خودکار مطابق تنظیمات سیستم"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isDarkActive,
                        onCheckedChange = { checked ->
                            viewModel.setDarkMode(if (checked) AppDarkMode.DARK else AppDarkMode.LIGHT)
                        },
                        modifier = Modifier.testTag("more_dark_mode_switch")
                    )
                }
            }
        }

        // Group 1: Operations & Management
        item {
            SectionGroupLabel("مدیریت و عملیات شعبه")
        }
        item {
            GroupedMoreMenuCard(items = operationsItems)
        }

        // Group 2: System & Configuration
        item {
            SectionGroupLabel("سیستم و پیکربندی")
        }
        item {
            GroupedMoreMenuCard(items = systemItems)
        }

        // Clean App Version Footer
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("more_menu_version_footer"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "سامانه اموال و شبکه تأمین نت",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "نسخه ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SectionGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}

private data class MoreMenuItem(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun GroupedMoreMenuCard(items: List<MoreMenuItem>) {
    ModernCard(modifier = Modifier.fillMaxWidth()) {
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = item.onClick)
                    .padding(horizontal = 13.dp, vertical = 11.dp)
                    .testTag(item.tag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(item.bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.tint,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(
                        text = item.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (index != items.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}
