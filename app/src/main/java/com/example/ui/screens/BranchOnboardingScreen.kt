package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

/**
 * Commercial First-Launch Screen shown when no branch has been configured yet.
 * - #30: Concise single-line "کد شعبه" label so both side-by-side fields have identical height!
 * - LTR IP chips & field so "172.31.x" never renders backwards!
 * - #17: Red asterisk on required fields.
 * - #19: Updated standard branch units text (16 units, all همکف).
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
    var itOfficerName by remember { mutableStateOf("") }
    var subnetPrefix by remember { mutableStateOf("172.31.") }
    var hasSecondarySubnet by remember { mutableStateOf(false) }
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
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Commercial Header with new TaminNet emblem (#28)
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(themeExtras.headerGradient)
                        )
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_nettamin_icon_art),
                                contentDescription = "تأمین نت",
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "سامانه جامع تأمین نت",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.20f),
                                        modifier = Modifier.testTag("onboarding_version_badge")
                                    ) {
                                        Text(
                                            text = "نسخه ${DateUtils.toPersianDigits(BuildConfig.VERSION_NAME)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "سازمان تأمین اجتماعی | مدیریت IT شعب",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandTealContainer
                                )
                            }
                        }

                        Text(
                            text = "به نسخه تجاری خوش آمدید. برای شروع، مشخصات شعبه خود را ثبت کنید تا فضای کاری اختصاصی و تفکیک‌شده برای شعبه شما ایجاد شود.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            // Form Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "اطلاعات پایه شعبه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // #30: Both fields strictly single-line label & matching height!
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = branchName,
                            onValueChange = { branchName = it },
                            label = { RequiredFieldLabel("نام شعبه") },
                            placeholder = { Text("مثلاً: اردکان") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .testTag("onboarding_branch_name")
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = branchCode,
                                onValueChange = { branchCode = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() }.take(4) },
                                label = {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        RequiredFieldLabel("کد شعبه")
                                    }
                                },
                                placeholder = { Text("6810", fontFamily = JetBrainsMonoFontFamily) },
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Left,
                                    fontSize = 16.sp
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_branch_code")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("شهرستان") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = itOfficerName,
                            onValueChange = { itOfficerName = it },
                            label = { Text("مسئول فناوری اطلاعات") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.25f)
                        )
                    }

                    // Quick Subnet Prefix Chips (Strictly LTR without trailing 'x.')
                    Text(
                        text = "رنج IP شعبه اصلی:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BranchPresets.commonSubnets.forEach { net ->
                                FilterChip(
                                    selected = subnetPrefix == net,
                                    onClick = { subnetPrefix = net },
                                    label = {
                                        Text(
                                            text = BranchPresets.formatIpPrefixDisplay(net),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                )
                            }
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = subnetPrefix,
                            onValueChange = { subnetPrefix = DateUtils.toEnglishDigits(it).replace(" ", "") },
                            label = {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text("رنج IP شعبه اصلی")
                                }
                            },
                            placeholder = { Text("172.31.11.", fontFamily = JetBrainsMonoFontFamily) },
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Left,
                                fontSize = 16.sp
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BranchPresets.commonSubnets.forEach { net ->
                                        FilterChip(
                                            selected = secondarySubnetPrefix == net,
                                            onClick = { secondarySubnetPrefix = net },
                                            label = {
                                                Text(
                                                    text = BranchPresets.formatIpPrefixDisplay(net),
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = secondarySubnetPrefix,
                                    onValueChange = { secondarySubnetPrefix = DateUtils.toEnglishDigits(it).replace(" ", "") },
                                    label = {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text("رنج IP شعبه ادغامی")
                                        }
                                    },
                                    placeholder = { Text("172.31.14.", fontFamily = JetBrainsMonoFontFamily) },
                                    textStyle = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Left,
                                        fontSize = 16.sp
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_secondary_subnet_input")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ایجاد ۱۶ واحد استاندارد شعبه تأمین اجتماعی",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "وصول حق بیمه، مستمری، نام‌نویسی، فنی، مالی، اتاق سرور، اتاق برق و...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = seedLocations,
                            onCheckedChange = { seedLocations = it }
                        )
                    }

                    Button(
                        onClick = {
                            if (branchName.isBlank()) {
                                viewModel.showToast("لطفاً نام شعبه را وارد نمایید.")
                                return@Button
                            }
                            if (branchCode.length != 4) {
                                viewModel.showToast("لطفاً کد ۴ رقمی معتبر شعبه را وارد نمایید (مثلاً 6810).")
                                return@Button
                            }
                            viewModel.createBranch(
                                branchCode = branchCode,
                                branchName = branchName,
                                province = province,
                                city = city.ifBlank { province },
                                itOfficerName = itOfficerName,
                                subnetPrefix = subnetPrefix,
                                secondarySubnetPrefix = if (hasSecondarySubnet) secondarySubnetPrefix else "",
                                seedStandardLocations = seedLocations,
                                seedDefaultPatchPanel = true
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_create_branch_btn")
                    ) {
                        Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "راه‌اندازی شعبه و ورود به سامانه",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Restore from backup option (supports both single-branch and desktop multi-branch JSON)
            OutlinedButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("onboarding_restore_backup_btn")
            ) {
                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("بازیابی اطلاعات از فایل پشتیبان (تک یا چندشعبه‌ای)", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
