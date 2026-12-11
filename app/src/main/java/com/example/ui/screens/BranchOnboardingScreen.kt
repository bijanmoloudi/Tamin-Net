package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactTextField
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

/**
 * First-Launch Branch Setup Screen in Compact Modern High-Density style.
 */
@Composable
fun BranchOnboardingScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    var branchName by remember { mutableStateOf("") }
    var branchCode by remember { mutableStateOf("") }
    val province = BranchPresets.DEFAULT_PROVINCE
    var city by remember { mutableStateOf("") }
    var subnetPrefix by remember { mutableStateOf("172.31.") }
    var hasSecondarySubnet by remember { mutableStateOf(false) }
    var secondaryBranchCode by remember { mutableStateOf("") }
    var secondarySubnetPrefix by remember { mutableStateOf("") }
    var seedLocations by remember { mutableStateOf(true) }
    val themeExtras = LocalThemeExtras.current

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBranchBackupFromUri(uri)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Brand Header Banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                shadowElevation = if (themeExtras.isDark) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(themeExtras.headerGradient))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_nettamin_icon_art),
                            contentDescription = "تأمین نت",
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "سامانه جامع تأمین نت",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color.White.copy(alpha = 0.20f),
                                    modifier = Modifier.testTag("onboarding_version_badge")
                                ) {
                                    Text(
                                        text = "نسخه ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "سازمان تأمین اجتماعی | مدیریت IT شعب",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Card 1: Branch Identity
            CompactFormCard(
                title = "اطلاعات پایه شعبه",
                icon = Icons.Rounded.AccountBalance
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    CompactTextField(
                        value = branchName,
                        onValueChange = { branchName = it },
                        label = "نام شعبه",
                        required = true,
                        placeholder = "اردکان",
                        inputTestTag = "onboarding_branch_name",
                        modifier = Modifier.weight(1.4f)
                    )
                    CompactTextField(
                        value = branchCode,
                        onValueChange = { branchCode = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() }.take(4) },
                        label = "کد شعبه",
                        required = true,
                        placeholder = "6810",
                        isLtr = true,
                        isMonospace = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        inputTestTag = "onboarding_branch_code",
                        modifier = Modifier.weight(1f)
                    )
                }

                CompactTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = "شهرستان",
                    placeholder = "اردکان",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Card 2: Network Subnet & Optional Merged Branch
            CompactFormCard(
                title = "پیکربندی شبکه شعبه",
                icon = Icons.Rounded.Lan
            ) {
                CompactAutocompleteField(
                    value = subnetPrefix,
                    onValueChange = { subnetPrefix = DateUtils.toEnglishDigits(it).replace(" ", "") },
                    suggestions = BranchPresets.commonSubnets,
                    label = "رنج IP شعبه اصلی",
                    placeholder = "172.31.11.",
                    sheetTitle = "رنج IP شعب استان یزد",
                    allowQuickAddLabel = "استفاده از رنج",
                    isLtr = true,
                    isMonospace = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "شعبه ادغامی",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = hasSecondarySubnet,
                        onCheckedChange = { enabled ->
                            hasSecondarySubnet = enabled
                            if (enabled && secondarySubnetPrefix.isBlank()) {
                                secondarySubnetPrefix = "172.31."
                            }
                        },
                        modifier = Modifier.testTag("onboarding_merged_branch_switch")
                    )
                }

                AnimatedVisibility(visible = hasSecondarySubnet) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val isSecCodeError = secondaryBranchCode.isNotEmpty() && secondaryBranchCode.length != 4
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            CompactTextField(
                                value = secondaryBranchCode,
                                onValueChange = {
                                    secondaryBranchCode = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() }.take(4)
                                },
                                label = "کد ادغامی",
                                required = true,
                                placeholder = "6811",
                                isLtr = true,
                                isMonospace = true,
                                isError = isSecCodeError,
                                supportingText = if (isSecCodeError) "دقیقاً ۴ رقم" else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                inputTestTag = "onboarding_secondary_code_input",
                                modifier = Modifier.weight(0.95f)
                            )
                            CompactAutocompleteField(
                                value = secondarySubnetPrefix,
                                onValueChange = { secondarySubnetPrefix = DateUtils.toEnglishDigits(it).replace(" ", "") },
                                suggestions = BranchPresets.commonSubnets,
                                label = "رنج IP ادغامی",
                                required = true,
                                placeholder = "172.31.14.",
                                sheetTitle = "رنج IP شعب استان یزد",
                                allowQuickAddLabel = "استفاده از رنج",
                                isLtr = true,
                                isMonospace = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                inputTestTag = "onboarding_secondary_subnet_input",
                                modifier = Modifier.weight(1.35f)
                            )
                        }
                    }
                }
            }

            // Card 3: Standard Units Toggle
            CompactFormCard(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ایجاد ۱۶ واحد استاندارد شعبه",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "وصول حق بیمه، مستمری، نام‌نویسی، فنی، مالی، اتاق سرور و...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = seedLocations,
                        onCheckedChange = { seedLocations = it }
                    )
                }
            }

            Button(
                onClick = {
                    if (branchName.isBlank()) {
                        viewModel.showToast("لطفاً نام شعبه را وارد نمایید.")
                        return@Button
                    }
                    if (branchCode.length != 4) {
                        viewModel.showToast("لطفاً کد ۴ رقمی معتبر شعبه را وارد نمایید (6810).")
                        return@Button
                    }
                    if (hasSecondarySubnet && (secondaryBranchCode.length != 4 || !secondaryBranchCode.all { it.isDigit() })) {
                        viewModel.showToast("کد شعبه ادغامی باید دقیقاً ۴ رقم عددی باشد.")
                        return@Button
                    }
                    if (hasSecondarySubnet && secondarySubnetPrefix.isBlank()) {
                        viewModel.showToast("رنج IP شعبه ادغامی را وارد نمایید.")
                        return@Button
                    }
                    viewModel.createBranch(
                        branchCode = branchCode,
                        branchName = branchName,
                        province = province,
                        city = city.ifBlank { province },
                        itOfficerName = "",
                        subnetPrefix = subnetPrefix,
                        secondaryBranchCode = if (hasSecondarySubnet) secondaryBranchCode else "",
                        secondarySubnetPrefix = if (hasSecondarySubnet) secondarySubnetPrefix else "",
                        seedStandardLocations = seedLocations,
                        seedDefaultPatchPanel = true
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_create_branch_btn")
            ) {
                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "راه‌اندازی شعبه و ورود به سامانه",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("onboarding_restore_backup_btn")
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "بازیابی از فایل پشتیبان (تک یا چندشعبه‌ای)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
