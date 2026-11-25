package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.local.entities.BranchEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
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

    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allBranches by viewModel.allBranches.collectAsStateWithLifecycle()
    val allOptions by viewModel.allOptions.collectAsStateWithLifecycle()
    val currentPalette by viewModel.themePalette.collectAsStateWithLifecycle()
    val currentDarkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val currentFontScale by viewModel.fontScale.collectAsStateWithLifecycle()

    var branchName by remember(activeBranch?.id) { mutableStateOf(activeBranch?.branchName.orEmpty()) }
    var branchCode by remember(activeBranch?.id) { mutableStateOf(activeBranch?.branchCode.orEmpty()) }
    var province by remember(activeBranch?.id) { mutableStateOf(activeBranch?.province.orEmpty()) }
    var city by remember(activeBranch?.id) { mutableStateOf(activeBranch?.city.orEmpty()) }
    var orgTitle by remember(activeBranch?.id) { mutableStateOf(activeBranch?.orgTitle ?: "سازمان تأمین اجتماعی") }
    var itOfficer by remember(activeBranch?.id) { mutableStateOf(activeBranch?.itOfficerName.orEmpty()) }
    var subnetPrefix by remember(activeBranch?.id) { mutableStateOf(activeBranch?.subnetPrefix ?: "172.31.") }

    var branchToDelete by remember { mutableStateOf<BranchEntity?>(null) }
    var showClearBranchConfirm by remember { mutableStateOf(false) }
    var showResetPresetsConfirm by remember { mutableStateOf(false) }
    var showFullResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. App Settings Section: Font Size, Color Theme & Dark Mode
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                text = "تنظیمات اپلیکیشن",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "نسخه ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Dark / Light / System Mode Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "حالت نمایش",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppDarkMode.entries.forEach { mode ->
                                val selected = currentDarkMode == mode
                                val icon = when (mode) {
                                    AppDarkMode.LIGHT -> Icons.Rounded.LightMode
                                    AppDarkMode.DARK -> Icons.Rounded.DarkMode
                                    AppDarkMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setDarkMode(mode) },
                                    leadingIcon = {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = {
                                        Text(mode.label, style = MaterialTheme.typography.labelMedium)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dark_mode_${mode.key}")
                                )
                            }
                        }
                    }

                    // Color Palette Swatches
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "تم رنگی برنامه",
                            style = MaterialTheme.typography.labelLarge,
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
                                        width = if (selected) 2.dp else 1.dp,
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

                    // Font Size Scale Selector + Live Preview
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "اندازه فونت برنامه",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppFontScale.entries.forEach { scale ->
                                val selected = currentFontScale == scale
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setFontScale(scale) },
                                    label = {
                                        Text(
                                            text = scale.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("font_scale_${scale.key}")
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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

        // 2. USB Sync with Windows Entry Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { viewModel.navigateTo(ScreenTab.UsbSync) }
                    .testTag("settings_open_usb_sync_btn"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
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
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Usb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "همگام‌سازی USB با نسخه ویندوز",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "اتصال دوطرفه از طریق کابل USB و ادغام هوشمند داده‌های گوشی و رایانه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // 3. Active Branch Profile Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "مشخصات شعبه فعال",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = branchName,
                            onValueChange = { branchName = it },
                            label = { RequiredFieldLabel("نام شعبه") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = branchCode,
                                onValueChange = { branchCode = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() }.take(6) },
                                label = {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text("کد شعبه")
                                    }
                                },
                                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, textAlign = TextAlign.Left),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = province,
                            onValueChange = { province = it },
                            label = { Text("استان") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("شهر") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    OutlinedTextField(
                        value = orgTitle,
                        onValueChange = { orgTitle = it },
                        label = { Text("عنوان سازمانی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = itOfficer,
                            onValueChange = { itOfficer = it },
                            label = { Text("مسئول فناوری اطلاعات") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = subnetPrefix,
                                onValueChange = { subnetPrefix = DateUtils.toEnglishDigits(it) },
                                label = {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text("پیشوند IP")
                                    }
                                },
                                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Left),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (branchName.isNotBlank()) {
                                viewModel.updateActiveBranch(
                                    branchCode = branchCode,
                                    branchName = branchName,
                                    province = province,
                                    city = city,
                                    orgTitle = orgTitle,
                                    itOfficerName = itOfficer,
                                    subnetPrefix = subnetPrefix
                                )
                            }
                        },
                        enabled = branchName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_save_branch_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره مشخصات شعبه", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. Unified Quick-Select Definitions Manager Entry Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { viewModel.navigateTo(ScreenTab.PresetsManager) }
                    .testTag("settings_open_presets_manager_btn"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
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
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "مدیریت تمامی تعاریف و انتخاب‌های سریع",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "برندها، مدل‌های هر برند، سخت‌افزار، سمت‌های سازمانی و رک‌های شبکه | ${DateUtils.formatNumber(allOptions.size)} گزینه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // 5. Multi-Branch Directory & Management
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                        Text(
                            text = "شعب تعریف‌شده | ${DateUtils.formatNumber(allBranches.size)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FilledTonalButton(
                            onClick = { viewModel.showBranchSwitcherDialog.value = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("شعبه جدید")
                        }
                    }

                    allBranches.forEach { b ->
                        val isCurrent = b.id == activeBranch?.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = b.branchName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = buildList {
                                            if (b.branchCode.isNotBlank()) add("کد ${DateUtils.toPersianDigits(b.branchCode)}")
                                            if (b.province.isNotBlank()) add(b.province)
                                        }.joinToString(" | "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isCurrent) {
                                        TextButton(onClick = { viewModel.switchBranch(b) }) {
                                            Text("فعال‌سازی")
                                        }
                                    } else {
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondary) {
                                            Text(
                                                text = "فعال",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { branchToDelete = b }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف شعبه", tint = StatusError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Data Maintenance & Standards Reset
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = "بازگردانی به استاندارد و پاکسازی داده‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OutlinedButton(
                        onClick = { showResetPresetsConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWarning),
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بازگردانی تمام انتخاب‌های سریع به دیفالت", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showClearBranchConfirm = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                        ) {
                            Text("پاکسازی این شعبه", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = { showFullResetConfirm = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                        ) {
                            Text("بازنشانی کامل برنامه", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    branchToDelete?.let { b ->
        ConfirmActionDialog(
            title = "هشدار حذف کامل شعبه",
            message = "آیا از حذف شعبه «${b.branchName}» و تمامی اموال، پرسنل، نقشه شبکه و سوابق تعمیراتی آن اطمینان دارید؟ این عملیات غیرقابل بازگشت است.",
            confirmText = "بله، حذف شعبه",
            isDestructive = true,
            onConfirm = { viewModel.deleteBranch(b) },
            onDismiss = { branchToDelete = null }
        )
    }

    if (showResetPresetsConfirm) {
        ConfirmActionDialog(
            title = "هشدار بازگردانی تعاریف به دیفالت",
            message = "تمامی برندها، مدل‌ها، مشخصات سخت‌افزاری، سمت‌های سازمانی و رک‌های شبکه به مقادیر استاندارد اولیه برمی‌گردند. ادامه می‌دهید؟",
            confirmText = "بله، بازگردانی دیفالت",
            isDestructive = true,
            onConfirm = { viewModel.resetPresetsToDefault(null) },
            onDismiss = { showResetPresetsConfirm = false }
        )
    }

    if (showClearBranchConfirm) {
        ConfirmActionDialog(
            title = "هشدار پاکسازی داده‌های عملیاتی شعبه",
            message = "کلیه اموال، پرسنل، تیکت‌ها، پچ‌پنل‌ها و قطعات مصرفی شعبه «${activeBranch?.branchName ?: ""}» حذف می‌شود اما خود شعبه و واحدها باقی می‌مانند. آیا مطمئن هستید؟",
            confirmText = "بله، پاکسازی شعبه",
            isDestructive = true,
            onConfirm = { viewModel.clearActiveBranchData() },
            onDismiss = { showClearBranchConfirm = false }
        )
    }

    if (showFullResetConfirm) {
        ConfirmActionDialog(
            title = "هشدار بازنشانی کامل به حالت خام تجاری",
            message = "تمامی شعب و کلیه اطلاعات ذخیره‌شده پاک شده و سامانه به صفحه راه‌اندازی اولیه شعبه بازمی‌گردد. آیا کاملاً مطمئن هستید؟",
            confirmText = "بازنشانی کامل سامانه",
            isDestructive = true,
            onConfirm = { viewModel.resetEntireAppForCommercialDelivery() },
            onDismiss = { showFullResetConfirm = false }
        )
    }
}
