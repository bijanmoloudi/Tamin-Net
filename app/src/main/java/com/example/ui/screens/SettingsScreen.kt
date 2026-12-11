package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ModernCard
import com.example.ui.components.ModernSegmentedControl
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    BackHandler {
        viewModel.navigateTo(ScreenTab.MoreMenu)
    }

    val extras = LocalThemeExtras.current
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val currentPalette by viewModel.themePalette.collectAsStateWithLifecycle()
    val currentDarkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val currentFontScale by viewModel.fontScale.collectAsStateWithLifecycle()

    var showClearBranchConfirm by remember { mutableStateOf(false) }
    var showResetPresetsConfirm by remember { mutableStateOf(false) }
    var showFullResetConfirm by remember { mutableStateOf(false) }

    val exportFullBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullAppBackupToUri(uri)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBranchBackupToUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBranchBackupFromUri(uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Appearance: Dark Mode, 5 Palettes & Font Size
        item {
            ModernCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ظاهر و نمایش برنامه",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "نسخه ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Light / Dark / System Segmented Control
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "حالت نمایش (روز / شب)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val modeEntries = AppDarkMode.entries
                        ModernSegmentedControl(
                            options = modeEntries.map { it.label },
                            selectedIndex = modeEntries.indexOf(currentDarkMode).coerceAtLeast(0),
                            onSelect = { idx -> viewModel.setDarkMode(modeEntries[idx]) },
                            testTagPrefix = "dark_mode_seg"
                        )
                    }

                    // 5 Color Palettes
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "تم رنگی",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppThemePalette.entries.forEach { palette ->
                                val selected = currentPalette == palette
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 0.75.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { viewModel.setThemePalette(palette) }
                                        .testTag("theme_palette_${palette.key}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.previewPrimary)
                                                    .border(1.5.dp, Color.White, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.previewSecondary)
                                                    .border(1.5.dp, Color.White, CircleShape)
                                            )
                                        }
                                        Text(
                                            text = palette.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Font Size Scale + Live Preview
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "اندازه فونت",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val fontEntries = AppFontScale.entries
                        ModernSegmentedControl(
                            options = fontEntries.map { it.label },
                            selectedIndex = fontEntries.indexOf(currentFontScale).coerceAtLeast(0),
                            onSelect = { idx -> viewModel.setFontScale(fontEntries[idx]) },
                            testTagPrefix = "font_scale_seg"
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "نمونه نمایش متن با اندازه «${currentFontScale.label}» | سامانه مدیریت اموال تأمین نت",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Backup, Restore & Windows USB Sync (Full-width clean M3 rows, zero button text truncation!)
        item {
            ModernCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "پشتیبان‌گیری و همگام‌سازی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "تهیه فایل پشتیبان JSON سازگار با نسخه ویندوز یا بازیابی و ادغام هوشمند",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsActionRow(
                        title = "پشتیبان کامل (همه شعبات)",
                        subtitle = "خروجی JSON جامع تمام شعب و تعاریف پایه",
                        icon = Icons.Rounded.FileDownload,
                        tint = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        testTag = "settings_full_backup_export_btn",
                        onClick = { exportFullBackupLauncher.launch("TaminNet-Backup-All.json") }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        title = "پشتیبان شعبه فعال (${BranchPresets.formatBranchTitle(activeBranch?.branchName)})",
                        subtitle = "خروجی JSON اختصاصی داده‌های همین شعبه",
                        icon = Icons.Rounded.Backup,
                        tint = MaterialTheme.colorScheme.secondary,
                        bg = MaterialTheme.colorScheme.secondaryContainer,
                        testTag = "settings_backup_export_btn",
                        onClick = {
                            val code = activeBranch?.branchCode?.ifBlank { "branch" } ?: "branch"
                            exportBackupLauncher.launch("TaminNet_Backup_${code}.json")
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        title = "بازیابی و ادغام هوشمند پشتیبان",
                        subtitle = "پشتیبانی از فایل‌های تک‌شعبه‌ای و چندشعبه‌ای JSON",
                        icon = Icons.Rounded.Restore,
                        tint = extras.success,
                        bg = extras.successContainer,
                        testTag = "settings_backup_restore_btn",
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsActionRow(
                        title = "همگام‌سازی USB با نسخه ویندوز",
                        subtitle = "ادغام دوطرفه داده‌های گوشی و رایانه با کابل USB",
                        icon = Icons.Rounded.Usb,
                        tint = extras.info,
                        bg = extras.infoContainer,
                        testTag = "settings_open_usb_sync_btn",
                        onClick = { viewModel.navigateTo(ScreenTab.UsbSync) }
                    )
                }
            }
        }

        // 3. Reset & Data Maintenance
        item {
            ModernCard(
                containerColor = extras.errorContainer.copy(alpha = 0.55f),
                borderColor = extras.error.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = extras.error)
                        Text(
                            text = "بازگردانی به پیش‌فرض و پاکسازی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = extras.error
                        )
                    }
                    OutlinedButton(
                        onClick = { showResetPresetsConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_reset_presets_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.warning),
                        border = BorderStroke(1.dp, extras.warning.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بازگردانی انتخاب‌های سریع به پیش‌فرض", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showClearBranchConfirm = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_clear_branch_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.error),
                            border = BorderStroke(1.dp, extras.error.copy(alpha = 0.5f))
                        ) {
                            Text("پاکسازی شعبه", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        Button(
                            onClick = { showFullResetConfirm = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_full_reset_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extras.error,
                                contentColor = Color.White
                            )
                        ) {
                            Text("بازنشانی کل", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 4. About & App Version Info Card (DB v14 | Schema v9)
        item {
            ModernCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_about_version_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "درباره برنامه و نسخه",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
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

                    Text(
                        text = "سامانه جامع مدیریت اموال، تجهیزات فناوری اطلاعات، نقشه شبکه و انبارداری شعب سازمان تأمین اجتماعی (نسخه اندروید هماهنگ با نسخه ویندوز)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "نسخه نصب‌شده:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} (کد ساخت ${DateUtils.formatNumber(BuildConfig.VERSION_CODE)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ساختار پایگاه‌داده و همگام‌سازی:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "دیتابیس ۱۴  |  پروتکل ۹",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showResetPresetsConfirm) {
        ConfirmActionDialog(
            title = "هشدار بازگردانی تعاریف به پیش‌فرض",
            message = "تمامی برندها، مدل‌ها، مشخصات سخت‌افزاری، سمت‌های سازمانی و رک‌های شبکه به مقادیر استاندارد اولیه برمی‌گردند. ادامه می‌دهید؟",
            confirmText = "بله، بازگردانی پیش‌فرض",
            isDestructive = true,
            onConfirm = { viewModel.resetPresetsToDefault(null) },
            onDismiss = { showResetPresetsConfirm = false }
        )
    }

    if (showClearBranchConfirm) {
        ConfirmActionDialog(
            title = "هشدار پاکسازی داده‌های شعبه",
            message = "کلیه اموال، پرسنل، تیکت‌ها، پچ‌پنل‌ها و قطعات مصرفی ${BranchPresets.formatBranchTitle(activeBranch?.branchName)} حذف می‌شود اما خود شعبه و واحدها باقی می‌مانند. آیا مطمئن هستید؟",
            confirmText = "بله، پاکسازی شعبه",
            isDestructive = true,
            onConfirm = { viewModel.clearActiveBranchData() },
            onDismiss = { showClearBranchConfirm = false }
        )
    }

    if (showFullResetConfirm) {
        ConfirmActionDialog(
            title = "هشدار بازنشانی کامل برنامه",
            message = "تمامی شعب و کل داده‌های ثبت‌شده در دستگاه به صورت کامل حذف شده و برنامه به صفحه راه‌اندازی اولیه برمی‌گردد. پیش از ادامه حتماً فایل پشتیبان تهیه کنید.",
            confirmText = "بله، بازنشانی کامل",
            isDestructive = true,
            onConfirm = { viewModel.resetEntireAppForCommercialDelivery() },
            onDismiss = { showFullResetConfirm = false }
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
