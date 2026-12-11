package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactTextField
import com.example.ui.components.ModernBottomSheet
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BranchSwitcherDialog(
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val branches by viewModel.allBranches.collectAsState()
    val activeBranch by viewModel.activeBranch.collectAsState()

    var showCreateForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newCode by remember { mutableStateOf("") }
    val newProvince = BranchPresets.DEFAULT_PROVINCE
    var newOfficer by remember { mutableStateOf(activeBranch?.itOfficerName ?: "") }
    var newSubnet by remember { mutableStateOf("172.31.") }
    var newHasSecondarySubnet by remember { mutableStateOf(false) }
    var newSecondaryCode by remember { mutableStateOf("") }
    var newSecondarySubnet by remember { mutableStateOf("") }
    var seedUnits by remember { mutableStateOf(true) }

    ModernBottomSheet(
        onDismissRequest = onDismiss,
        title = if (showCreateForm) "تعریف شعبه جدید" else "انتخاب و جابجایی شعبه",
        subtitle = "داده‌های هر شعبه کاملاً مستقل و ایزوله است"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!showCreateForm) {
                branches.forEach { branch ->
                    val isCurrent = branch.id == activeBranch?.id
                    Surface(
                        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = if (isCurrent) BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.switchBranch(branch)
                                onDismiss()
                            }
                            .testTag("switch_branch_${branch.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isCurrent) Icons.Rounded.Check else Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = BranchPresets.formatBranchTitle(branch.branchName),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        val codeLabel = if (branch.secondaryBranchCode.isNotBlank()) {
                                            "کد ${DateUtils.toPersianDigits(branch.branchCode)} / ${DateUtils.toPersianDigits(branch.secondaryBranchCode)} |"
                                        } else {
                                            "کد ${DateUtils.toPersianDigits(branch.branchCode)} |"
                                        }
                                        Text(
                                            text = codeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            val displayIp = if (branch.secondarySubnetPrefix.isNotBlank()) {
                                                "${BranchPresets.formatIpPrefixDisplay(branch.subnetPrefix)} / ${BranchPresets.formatIpPrefixDisplay(branch.secondarySubnetPrefix)}"
                                            } else {
                                                BranchPresets.formatIpPrefixDisplay(branch.subnetPrefix)
                                            }
                                            Text(
                                                text = displayIp,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (isCurrent) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondary,
                                    shape = RoundedCornerShape(7.dp)
                                ) {
                                    Text(
                                        text = "فعال",
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = { showCreateForm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("add_new_branch_btn")
                ) {
                    Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تعریف شعبه جدید", fontWeight = FontWeight.Bold)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    CompactTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = "نام شعبه",
                        required = true,
                        placeholder = "اردکان",
                        inputTestTag = "dialog_branch_name_input",
                        modifier = Modifier.weight(1.4f)
                    )
                    CompactTextField(
                        value = newCode,
                        onValueChange = { newCode = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() }.take(4) },
                        label = "کد شعبه",
                        required = true,
                        placeholder = "6810",
                        isLtr = true,
                        isMonospace = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                CompactTextField(
                    value = newOfficer,
                    onValueChange = { newOfficer = it },
                    label = "مسئول فناوری اطلاعات",
                    placeholder = "اختیاری"
                )

                CompactAutocompleteField(
                    value = newSubnet,
                    onValueChange = { newSubnet = DateUtils.toEnglishDigits(it).replace(" ", "") },
                    suggestions = BranchPresets.commonSubnets,
                    label = "رنج IP شعبه اصلی",
                    placeholder = "172.31.11.",
                    sheetTitle = "رنج IP شعب استان یزد",
                    allowQuickAddLabel = "استفاده از رنج",
                    isLtr = true,
                    isMonospace = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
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
                        checked = newHasSecondarySubnet,
                        onCheckedChange = { enabled ->
                            newHasSecondarySubnet = enabled
                            if (enabled && newSecondarySubnet.isBlank()) {
                                newSecondarySubnet = "172.31."
                            }
                        }
                    )
                }

                AnimatedVisibility(visible = newHasSecondarySubnet) {
                    val isSecCodeError = newSecondaryCode.isNotEmpty() && newSecondaryCode.length != 4
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        CompactTextField(
                            value = newSecondaryCode,
                            onValueChange = {
                                newSecondaryCode = DateUtils.toEnglishDigits(it).filter { c -> c.isDigit() }.take(4)
                            },
                            label = "کد ادغامی",
                            required = true,
                            placeholder = "6811",
                            isLtr = true,
                            isMonospace = true,
                            isError = isSecCodeError,
                            supportingText = if (isSecCodeError) "۴ رقم" else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            inputTestTag = "dialog_branch_secondary_code_input",
                            modifier = Modifier.weight(0.95f)
                        )
                        CompactAutocompleteField(
                            value = newSecondarySubnet,
                            onValueChange = { newSecondarySubnet = DateUtils.toEnglishDigits(it).replace(" ", "") },
                            suggestions = BranchPresets.commonSubnets,
                            label = "رنج IP ادغامی",
                            required = true,
                            placeholder = "172.31.14.",
                            sheetTitle = "رنج IP شعب استان یزد",
                            allowQuickAddLabel = "استفاده از رنج",
                            isLtr = true,
                            isMonospace = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "ایجاد ۱۶ واحد استاندارد شعبه",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(checked = seedUnits, onCheckedChange = { seedUnits = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCreateForm = false },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("بازگشت")
                    }
                    Button(
                        onClick = {
                            if (newName.isBlank()) {
                                viewModel.showToast("نام شعبه الزامی است.")
                                return@Button
                            }
                            if (newCode.length != 4) {
                                viewModel.showToast("لطفاً کد ۴ رقمی معتبر شعبه را وارد نمایید.")
                                return@Button
                            }
                            if (newHasSecondarySubnet && (newSecondaryCode.length != 4 || !newSecondaryCode.all { it.isDigit() })) {
                                viewModel.showToast("کد شعبه ادغامی باید دقیقاً ۴ رقم عددی باشد.")
                                return@Button
                            }
                            if (newHasSecondarySubnet && newSecondarySubnet.isBlank()) {
                                viewModel.showToast("رنج IP شعبه ادغامی را وارد نمایید.")
                                return@Button
                            }
                            viewModel.createBranch(
                                branchCode = newCode,
                                branchName = newName,
                                province = newProvince,
                                city = newProvince,
                                itOfficerName = newOfficer,
                                subnetPrefix = newSubnet,
                                secondaryBranchCode = if (newHasSecondarySubnet) newSecondaryCode else "",
                                secondarySubnetPrefix = if (newHasSecondarySubnet) newSecondarySubnet else "",
                                seedStandardLocations = seedUnits,
                                seedDefaultPatchPanel = true
                            ) {
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(46.dp)
                            .testTag("dialog_save_branch_btn")
                    ) {
                        Text("ایجاد و فعال‌سازی", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
