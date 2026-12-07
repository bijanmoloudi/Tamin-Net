package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.BranchEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

/**
 * Dedicated Multi-Branch & Active Branch Profile Management Screen.
 * Separated cleanly from Application Settings so users can manage branch profiles,
 * switch branches, create new branches, or remove obsolete branches without clutter.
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

    var branchName by remember(activeBranch?.id) { mutableStateOf(activeBranch?.branchName.orEmpty()) }
    var branchCode by remember(activeBranch?.id) { mutableStateOf(activeBranch?.branchCode.orEmpty()) }
    var province by remember(activeBranch?.id) {
        mutableStateOf(activeBranch?.province?.ifBlank { BranchPresets.DEFAULT_PROVINCE } ?: BranchPresets.DEFAULT_PROVINCE)
    }
    var city by remember(activeBranch?.id) { mutableStateOf(activeBranch?.city.orEmpty()) }
    var orgTitle by remember(activeBranch?.id) { mutableStateOf(activeBranch?.orgTitle ?: "سازمان تأمین اجتماعی") }
    var itOfficer by remember(activeBranch?.id) { mutableStateOf(activeBranch?.itOfficerName.orEmpty()) }
    var subnetPrefix by remember(activeBranch?.id) { mutableStateOf(activeBranch?.subnetPrefix ?: "172.31.") }
    var hasSecondarySubnet by remember(activeBranch?.id, activeBranch?.secondarySubnetPrefix) {
        mutableStateOf(!activeBranch?.secondarySubnetPrefix.isNullOrBlank())
    }
    var secondarySubnetPrefix by remember(activeBranch?.id, activeBranch?.secondarySubnetPrefix) {
        mutableStateOf(activeBranch?.secondarySubnetPrefix.orEmpty())
    }

    var branchToDelete by remember { mutableStateOf<BranchEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("branches_screen"),
        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Active Branch Profile Editor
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
                        Icon(
                            Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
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
                            placeholder = { Text("مثلاً: اردکان") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            val isCodeInvalid = branchCode.isNotEmpty() && branchCode.length != 4
                            OutlinedTextField(
                                value = branchCode,
                                onValueChange = { branchCode = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() }.take(4) },
                                label = {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        RequiredFieldLabel("کد شعبه")
                                    }
                                },
                                placeholder = { Text("4120", fontFamily = JetBrainsMonoFontFamily) },
                                isError = isCodeInvalid,
                                supportingText = if (isCodeInvalid) {
                                    {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text("دقیقاً ۴ رقم")
                                        }
                                    }
                                } else null,
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Left
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("branches_code_input"),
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
                            modifier = Modifier
                                .weight(1f)
                                .testTag("branches_province_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("شهر") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("branches_city_input"),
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

                    OutlinedTextField(
                        value = itOfficer,
                        onValueChange = { itOfficer = it },
                        label = { Text("مسئول فناوری اطلاعات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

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
                                textAlign = TextAlign.Left
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("branches_primary_subnet_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (hasSecondarySubnet) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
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
                                                textAlign = TextAlign.Left
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("branches_secondary_subnet_input"),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val isValidBranchForm = branchName.isNotBlank() && branchCode.length == 4
                    Button(
                        onClick = {
                            if (isValidBranchForm) {
                                viewModel.updateActiveBranch(
                                    branchCode = branchCode,
                                    branchName = branchName,
                                    province = province,
                                    city = city,
                                    orgTitle = orgTitle,
                                    itOfficerName = itOfficer,
                                    subnetPrefix = subnetPrefix,
                                    secondarySubnetPrefix = if (hasSecondarySubnet) secondarySubnetPrefix else ""
                                )
                            } else if (branchCode.length != 4) {
                                viewModel.showToast("کد شعبه باید دقیقاً ۴ رقم باشد.")
                            }
                        },
                        enabled = isValidBranchForm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("branches_save_active_btn"),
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

        // 2. All Defined Branches List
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
                            text = "فهرست شعب تعریف‌شده | ${DateUtils.formatNumber(allBranches.size)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FilledTonalButton(
                            onClick = { viewModel.showBranchSwitcherDialog.value = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("branches_add_new_btn")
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
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                            )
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
                                            Text(
                                                text = "کد ${DateUtils.toPersianDigits(b.branchCode)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (b.subnetPrefix.isNotBlank()) {
                                            Text(
                                                text = "|",
                                                style = MaterialTheme.typography.bodySmall,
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
