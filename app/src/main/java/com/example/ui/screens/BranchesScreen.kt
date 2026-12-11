package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.BranchEntity
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactTextField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

/**
 * Multi-Branch & Active Branch Profile Management Screen in Compact Modern style.
 */
@Composable
fun BranchesScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    BackHandler {
        viewModel.navigateTo(ScreenTab.MoreMenu)
    }

    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allBranches by viewModel.allBranches.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val resolvedItOfficer = remember(activeBranch?.itOfficerName, allEmployees) {
        BranchPresets.resolveItOfficerName(activeBranch?.itOfficerName, allEmployees)
    }

    var branchName by remember(activeBranch) { mutableStateOf(activeBranch?.branchName.orEmpty()) }
    var branchCode by remember(activeBranch) { mutableStateOf(activeBranch?.branchCode.orEmpty()) }
    var province by remember(activeBranch) {
        mutableStateOf(activeBranch?.province?.ifBlank { BranchPresets.DEFAULT_PROVINCE } ?: BranchPresets.DEFAULT_PROVINCE)
    }
    var city by remember(activeBranch) { mutableStateOf(activeBranch?.city.orEmpty()) }
    var orgTitle by remember(activeBranch) { mutableStateOf(activeBranch?.orgTitle ?: "سازمان تأمین اجتماعی") }
    var itOfficer by remember(activeBranch) { mutableStateOf(activeBranch?.itOfficerName.orEmpty()) }
    var subnetPrefix by remember(activeBranch) { mutableStateOf(activeBranch?.subnetPrefix ?: "172.31.") }
    var hasSecondarySubnet by remember(activeBranch) {
        mutableStateOf(
            !activeBranch?.secondarySubnetPrefix.isNullOrBlank() ||
                !activeBranch?.secondaryBranchCode.isNullOrBlank()
        )
    }
    var secondaryBranchCode by remember(activeBranch) {
        mutableStateOf(activeBranch?.secondaryBranchCode.orEmpty())
    }
    var secondarySubnetPrefix by remember(activeBranch) {
        mutableStateOf(activeBranch?.secondarySubnetPrefix.orEmpty())
    }

    var branchToDelete by remember { mutableStateOf<BranchEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("branches_screen"),
        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Active Branch Profile Editor
        item {
            CompactFormCard(
                title = "مشخصات شعبه فعال",
                icon = Icons.Rounded.AccountBalance
            ) {
                val isCodeInvalid = branchCode.isNotEmpty() && branchCode.length != 4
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
                        isError = isCodeInvalid,
                        supportingText = if (isCodeInvalid) "دقیقاً ۴ رقم" else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        inputTestTag = "branches_code_input",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactTextField(
                        value = province,
                        onValueChange = { province = it },
                        label = "استان",
                        inputTestTag = "branches_province_input",
                        modifier = Modifier.weight(1f)
                    )
                    CompactTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = "شهرستان",
                        placeholder = "اردکان",
                        inputTestTag = "branches_city_input",
                        modifier = Modifier.weight(1f)
                    )
                }

                CompactTextField(
                    value = orgTitle,
                    onValueChange = { orgTitle = it },
                    label = "عنوان سازمانی"
                )

                CompactTextField(
                    value = itOfficer,
                    onValueChange = { itOfficer = it },
                    label = "مسئول فناوری اطلاعات (اختیاری)",
                    placeholder = if (resolvedItOfficer.isNotBlank()) "خودکار: $resolvedItOfficer" else "نام مسئول IT",
                    supportingText = if (itOfficer.isBlank() && resolvedItOfficer.isNotBlank()) {
                        "تشخیص خودکار از پرسنل: $resolvedItOfficer"
                    } else null
                )

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    inputTestTag = "branches_primary_subnet_input"
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "شعبه ادغامی",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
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
                                modifier = Modifier.testTag("branches_secondary_subnet_switch")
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
                                        supportingText = if (isSecCodeError) "۴ رقم" else null,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        inputTestTag = "branches_secondary_code_input",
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
                                        inputTestTag = "branches_secondary_subnet_input",
                                        modifier = Modifier.weight(1.35f)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        when {
                            branchName.isBlank() -> viewModel.showToast("لطفاً نام شعبه را وارد نمایید.")
                            branchCode.length != 4 -> viewModel.showToast("کد شعبه باید دقیقاً ۴ رقم باشد.")
                            hasSecondarySubnet && (secondaryBranchCode.length != 4 || !secondaryBranchCode.all { it.isDigit() }) ->
                                viewModel.showToast("کد شعبه ادغامی باید دقیقاً ۴ رقم عددی باشد.")
                            hasSecondarySubnet && secondarySubnetPrefix.isBlank() ->
                                viewModel.showToast("رنج IP شعبه ادغامی را وارد نمایید.")
                            else -> {
                                viewModel.updateActiveBranch(
                                    branchCode = branchCode,
                                    branchName = branchName,
                                    province = province,
                                    city = city,
                                    orgTitle = orgTitle,
                                    itOfficerName = itOfficer,
                                    subnetPrefix = subnetPrefix,
                                    secondaryBranchCode = if (hasSecondarySubnet) secondaryBranchCode else "",
                                    secondarySubnetPrefix = if (hasSecondarySubnet) secondarySubnetPrefix else ""
                                )
                            }
                        }
                    },
                    enabled = branchName.isNotBlank() && branchCode.length == 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("branches_save_active_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ذخیره مشخصات شعبه", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. All Defined Branches List
        item {
            CompactFormCard(
                title = "فهرست شعب | ${DateUtils.formatNumber(allBranches.size)}",
                trailing = {
                    FilledTonalButton(
                        onClick = { viewModel.showBranchSwitcherDialog.value = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("branches_add_new_btn")
                    ) {
                        Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("شعبه جدید", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            ) {
                allBranches.forEach { b ->
                    val isCurrent = b.id == activeBranch?.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (isCurrent) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = BranchPresets.formatBranchTitle(b.branchName),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (b.branchCode.isNotBlank()) {
                                        val codeDisplay = if (b.secondaryBranchCode.isNotBlank()) {
                                            "کد ${DateUtils.toPersianDigits(b.branchCode)} / ${DateUtils.toPersianDigits(b.secondaryBranchCode)}"
                                        } else {
                                            "کد ${DateUtils.toPersianDigits(b.branchCode)}"
                                        }
                                        Text(
                                            text = codeDisplay,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (b.subnetPrefix.isNotBlank()) {
                                        Text(
                                            text = "|",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = if (b.secondarySubnetPrefix.isNotBlank()) {
                                                    "${BranchPresets.formatIpPrefixDisplay(b.subnetPrefix)} / ${BranchPresets.formatIpPrefixDisplay(b.secondarySubnetPrefix)}"
                                                } else {
                                                    BranchPresets.formatIpPrefixDisplay(b.subnetPrefix)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!isCurrent) {
                                    TextButton(onClick = { viewModel.switchBranch(b) }) {
                                        Text("فعال‌سازی", style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    Surface(shape = RoundedCornerShape(7.dp), color = MaterialTheme.colorScheme.secondary) {
                                        Text(
                                            text = "فعال",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { branchToDelete = b },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف شعبه",
                                        tint = LocalThemeExtras.current.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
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
            message = "آیا از حذف ${BranchPresets.formatBranchTitle(b.branchName)} و تمامی اموال، پرسنل، نقشه شبکه و سوابق تعمیراتی آن اطمینان دارید؟ این عملیات غیرقابل بازگشت است.",
            confirmText = "بله، حذف شعبه",
            isDestructive = true,
            onConfirm = { viewModel.deleteBranch(b) },
            onDismiss = { branchToDelete = null }
        )
    }
}
