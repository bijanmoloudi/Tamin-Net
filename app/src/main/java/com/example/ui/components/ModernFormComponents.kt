package com.example.ui.components

import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.data.local.entities.EmployeeEntity
import com.example.ui.theme.*
import com.example.utils.DateUtils

/**
 * #4 & #20: Modern RTL Dialog Wrapper.
 * - Immediately sets Android window decorView layoutDirection = LAYOUT_DIRECTION_RTL
 *   AND CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl)
 *   so forms NEVER flash LTR and jump right on open!
 * - Applies a smooth modern spring scale + fade entrance animation.
 */
@Composable
fun ModernRtlDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.decorView?.layoutDirection = View.LAYOUT_DIRECTION_RTL
            window?.setDimAmount(0.52f)
        }

        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }

        val scale by animateFloatAsState(
            targetValue = if (visible) 1f else 0.92f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "dialogScale"
        )
        val alpha by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(durationMillis = 190),
            label = "dialogAlpha"
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = modifier
                    .scale(scale)
                    .alpha(alpha),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

/**
 * #17: Required Form Field Label with vibrant RED asterisk (*).
 */
@Composable
fun RequiredFieldLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            append(text)
            append(" ")
            withStyle(SpanStyle(color = StatusError, fontWeight = FontWeight.ExtraBold)) {
                append("*")
            }
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * #3: Standardized Modern Confirmation Warning Dialog for resets, seeding defaults, or deletions.
 */
@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String = "تأیید و ادامه",
    dismissText: String = "انصراف",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isDestructive) StatusError.copy(alpha = 0.16f) else StatusWarning.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (isDestructive) StatusError else StatusWarning,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDestructive) StatusError else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(dismissText)
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onConfirm()
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDestructive) StatusError else StatusWarning
                        )
                    ) {
                        Text(confirmText, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * #16: Prominent Branch IP Prefix + Compact Last-Octet Numeric Input.
 * Clearly shows the large teal/green-blue LTR IP prefix (e.g. "172.31.11.") next to a small
 * dedicated numeric box where the user ONLY enters the last octet (1–254).
 * Also supports switching to full IP edit mode for non-standard subnets.
 */
@Composable
fun BranchIpLastOctetInput(
    subnetPrefix: String,
    ipAddress: String,
    onIpAddressChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    titleLabel: String = "آدرس IP شعبه اصلی",
    fullIpTitleLabel: String = "آدرس IP شعبه اصلی",
    isSecondary: Boolean = false,
    inputTestTag: String = "ip_last_octet_input"
) {
    val normalizedPrefix = remember(subnetPrefix) {
        val clean = DateUtils.toEnglishDigits(subnetPrefix).trim()
        when {
            clean.isBlank() -> "172.31."
            clean.endsWith(".") -> clean
            else -> "$clean."
        }
    }
    // Check if prefix has 3 octets (e.g. 172.31.11.) so user only enters last octet
    val prefixDotCount = remember(normalizedPrefix) { normalizedPrefix.count { it == '.' } }
    val initialCustom = remember(ipAddress, normalizedPrefix) {
        ipAddress.isNotBlank() && !ipAddress.startsWith(normalizedPrefix)
    }
    var useFullIpMode by remember { mutableStateOf(initialCustom) }

    val lastOctet = remember(ipAddress, normalizedPrefix) {
        if (ipAddress.startsWith(normalizedPrefix)) {
            ipAddress.removePrefix(normalizedPrefix)
        } else ""
    }

    val badgeContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val badgeBorderColor = MaterialTheme.colorScheme.primary
    val badgeTextColor = MaterialTheme.colorScheme.primary
    val accentTextColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (!useFullIpMode) titleLabel else fullIpTitleLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(
                onClick = { useFullIpMode = !useFullIpMode },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Text(
                    text = if (useFullIpMode) "حالت پیشوند" else "تغییر کل IP",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentTextColor
                )
            }
        }

        if (!useFullIpMode) {
            // Force LTR so IP reads naturally: [ 172.31.11. ] [ 45 ]
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = badgeContainerColor,
                        border = BorderStroke(1.5.dp, badgeBorderColor),
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 58.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = normalizedPrefix,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = badgeTextColor,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedTextField(
                        value = lastOctet,
                        onValueChange = { raw ->
                            val clean = DateUtils.toEnglishDigits(raw)
                                .filter { it.isDigit() || (prefixDotCount < 3 && it == '.') }
                                .take(if (prefixDotCount >= 3) 3 else 7)
                            onIpAddressChange(if (clean.isBlank()) "" else "$normalizedPrefix$clean")
                        },
                        placeholder = {
                            Text(
                                text = if (prefixDotCount >= 3) "1..254" else "11.25",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (prefixDotCount >= 3) KeyboardType.Number else KeyboardType.Phone
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(116.dp)
                            .heightIn(min = 58.dp)
                            .testTag(inputTestTag)
                    )
                }
            }
            if (ipAddress.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isSecondary) "آدرس IP شعبه ادغامی:" else "آدرس IP شعبه اصلی:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = ipAddress,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTextColor
                        )
                    }
                }
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = ipAddress,
                    onValueChange = { onIpAddressChange(DateUtils.toEnglishDigits(it).replace(" ", "")) },
                    placeholder = { Text("${normalizedPrefix}45", fontFamily = JetBrainsMonoFontFamily) },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Left
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(inputTestTag)
                )
            }
        }
    }
}

/**
 * #12: Searchable Employee Picker built for 200+ branch personnel.
 * Replaces horizontal chip scrolling with a clean selector card + instant searchable modal list.
 */
@Composable
fun SearchableEmployeePicker(
    employees: List<EmployeeEntity>,
    selectedEmployeeId: Long?,
    selectedEmployeeName: String,
    allowStorageOption: Boolean = true,
    storageOptionLabel: String = "انبار | بدون تحویل‌گیرنده",
    onEmployeeSelected: (EmployeeEntity?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPickerDialog by remember { mutableStateOf(false) }

    val selectedEmp = remember(employees, selectedEmployeeId) {
        employees.find { it.id == selectedEmployeeId }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selectedEmployeeId != null) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selectedEmployeeId != null) 1.5.dp else 1.dp,
            color = if (selectedEmployeeId != null) BrandTealSecondary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { showPickerDialog = true }
            .testTag("searchable_employee_picker_btn")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (selectedEmployeeId != null) BrandNavyPrimary else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selectedEmployeeId != null) Icons.Rounded.Person else Icons.Rounded.Warehouse,
                        contentDescription = null,
                        tint = if (selectedEmployeeId != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedEmp?.fullName
                            ?: selectedEmployeeName.ifBlank { storageOptionLabel },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedEmp != null) {
                            listOfNotNull(
                                selectedEmp.defaultLocation.takeIf { it.isNotBlank() },
                                selectedEmp.personnelNumber.takeIf { it.isNotBlank() }?.let { "کد پرسنلی ${DateUtils.toPersianDigits(it)}" }
                            ).joinToString(" | ").ifBlank { "برای تغییر همکار لمس کنید" }
                        } else {
                            "برای جستجو و انتخاب از ${DateUtils.formatNumber(employees.size)} همکار لمس کنید"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "جستجوی همکار",
                tint = BrandTealSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }

    if (showPickerDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val filtered = remember(employees, searchQuery) {
            val q = DateUtils.toEnglishDigits(searchQuery).trim()
            if (q.isEmpty()) employees
            else employees.filter { emp ->
                emp.fullName.contains(q, ignoreCase = true) ||
                    DateUtils.toEnglishDigits(emp.personnelNumber).contains(q, ignoreCase = true) ||
                    DateUtils.toEnglishDigits(emp.nationalCode).contains(q, ignoreCase = true) ||
                    emp.defaultLocation.contains(q, ignoreCase = true) ||
                    emp.roleTitle.contains(q, ignoreCase = true)
            }
        }

        ModernRtlDialog(onDismissRequest = { showPickerDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 520.dp)
                    .fillMaxHeight(0.82f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "انتخاب همکار تحویل‌گیرنده",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "${DateUtils.formatNumber(employees.size)} همکار ثبت‌شده در شعبه",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(onClick = { showPickerDialog = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("جستجو نام، کد پرسنلی، کد ملی، واحد...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("employee_picker_search_input")
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (allowStorageOption) {
                            item {
                                val isStorageSelected = selectedEmployeeId == null
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isStorageSelected) StatusInfo.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        if (isStorageSelected) 1.5.dp else 1.dp,
                                        if (isStorageSelected) StatusInfo else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onEmployeeSelected(null)
                                            showPickerDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Warehouse, contentDescription = null, tint = StatusInfo)
                                        Text(
                                            text = storageOptionLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isStorageSelected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = StatusInfo)
                                        }
                                    }
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                Text(
                                    text = "همکاری با این مشخصات یافت نشد.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { emp ->
                                val isSel = selectedEmployeeId == emp.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        if (isSel) 1.5.dp else 1.dp,
                                        if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onEmployeeSelected(emp)
                                            showPickerDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSel) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = emp.fullName.take(1),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = emp.fullName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val subtitle = listOfNotNull(
                                                emp.defaultLocation.takeIf { it.isNotBlank() },
                                                emp.roleTitle.takeIf { it.isNotBlank() },
                                                emp.personnelNumber.takeIf { it.isNotBlank() }?.let { "پرسنلی: ${DateUtils.toPersianDigits(it)}" }
                                            ).joinToString(" | ")
                                            if (subtitle.isNotBlank()) {
                                                Text(
                                                    text = subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (isSel) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BrandTealSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * #27: Graphical Vertical Timeline Item with connected rail, colored icon badge,
 * Jalali date pill, and rich card body.
 */
@Composable
fun GraphicalTimelineItem(
    title: String,
    subtitle: String,
    dateText: String,
    icon: ImageVector,
    accentColor: Color,
    isFirst: Boolean,
    isLast: Boolean,
    badgeText: String? = null,
    footerText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Vertical Graphical Rail & Milestone Node
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(10.dp)
                    .background(if (isFirst) Color.Transparent else accentColor.copy(alpha = 0.35f))
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else accentColor.copy(alpha = 0.3f))
            )
        }

        // Graphical Event Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
            shadowElevation = 1.dp,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 2.dp else 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!footerText.isNullOrBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Text(
                        text = footerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
