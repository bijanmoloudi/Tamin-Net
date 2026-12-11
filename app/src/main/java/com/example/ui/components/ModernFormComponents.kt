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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.focus.onFocusChanged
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
 * Modern RTL Dialog Wrapper with forced RTL window direction and subtle spring entrance.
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
            window?.setDimAmount(0.55f)
        }

        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }

        val scale by animateFloatAsState(
            targetValue = if (visible) 1f else 0.94f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "dialogScale"
        )
        val alpha by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(durationMillis = 170),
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
 * Required Form Field Label with adaptive error asterisk (*).
 */
@Composable
fun RequiredFieldLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    val extras = LocalThemeExtras.current
    Text(
        text = buildAnnotatedString {
            append(text)
            append(" ")
            withStyle(SpanStyle(color = extras.error, fontWeight = FontWeight.ExtraBold)) {
                append("*")
            }
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Displays ellipsized text and reveals the full text in a Material 3 PlainTooltip on long-press
 * ONLY when the text actually has visual overflow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EllipsizedTooltipText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
    maxLines: Int = 1,
    textAlign: TextAlign? = null
) {
    var isOverflowing by remember(text) { mutableStateOf(false) }
    val tooltipState = rememberTooltipState(isPersistent = false)

    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            if (isOverflowing) {
                PlainTooltip(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.widthIn(max = 300.dp)
                    )
                }
            }
        },
        state = tooltipState,
        enableUserInput = isOverflowing,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = style,
            color = color,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            onTextLayout = { layoutResult ->
                if (isOverflowing != layoutResult.hasVisualOverflow) {
                    isOverflowing = layoutResult.hasVisualOverflow
                }
            }
        )
    }
}

/**
 * Standardized Modern Confirmation Warning Dialog (Dark Mode & RTL ready).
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
    val extras = LocalThemeExtras.current
    val accent = if (isDestructive) extras.error else extras.warning
    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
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
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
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
                        shape = RoundedCornerShape(14.dp)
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
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color.White
                        )
                    ) {
                        Text(confirmText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Sleek Compact Branch IP Prefix + Last-Octet Numeric Input (42dp height, Light & Obsidian Dark ready).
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
    val extras = LocalThemeExtras.current
    val normalizedPrefix = remember(subnetPrefix) {
        val clean = DateUtils.toEnglishDigits(subnetPrefix).trim()
        when {
            clean.isBlank() -> "172.31."
            clean.endsWith(".") -> clean
            else -> "$clean."
        }
    }
    val prefixDotCount = remember(normalizedPrefix) { normalizedPrefix.count { it == '.' } }
    val initialCustom = remember(ipAddress, normalizedPrefix) {
        ipAddress.isNotBlank() && !ipAddress.startsWith(normalizedPrefix)
    }
    var useFullIpMode by remember { mutableStateOf(initialCustom) }
    var isFocused by remember { mutableStateOf(false) }

    val lastOctet = remember(ipAddress, normalizedPrefix) {
        if (ipAddress.startsWith(normalizedPrefix)) {
            ipAddress.removePrefix(normalizedPrefix)
        } else ""
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CompactFieldLabel(
            text = if (!useFullIpMode) titleLabel else fullIpTitleLabel,
            trailing = {
                Text(
                    text = if (useFullIpMode) "حالت پیشوند" else "تغییر کل IP",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { useFullIpMode = !useFullIpMode }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        )

        if (!useFullIpMode) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (isFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isFocused) 1.4.dp else 0.85.dp,
                        color = if (isFocused) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (extras.isDark) 0.85f else 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (extras.isDark) 0.45f else 0.55f))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = normalizedPrefix,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(0.85.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (lastOctet.isEmpty()) {
                                Text(
                                    text = if (prefixDotCount >= 3) "1..254" else "11.25",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            androidx.compose.foundation.text.BasicTextField(
                                value = lastOctet,
                                onValueChange = { raw ->
                                    val clean = DateUtils.toEnglishDigits(raw)
                                        .filter { it.isDigit() || (prefixDotCount < 3 && it == '.') }
                                        .take(if (prefixDotCount >= 3) 3 else 7)
                                    onIpAddressChange(if (clean.isBlank()) "" else "$normalizedPrefix$clean")
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (prefixDotCount >= 3) KeyboardType.Number else KeyboardType.Phone
                                ),
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    textAlign = TextAlign.Left,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isFocused = it.isFocused }
                                    .testTag(inputTestTag)
                            )
                        }
                        if (lastOctet.isNotEmpty()) {
                            IconButton(
                                onClick = { onIpAddressChange("") },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "پاک کردن IP",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            CompactTextField(
                value = ipAddress,
                onValueChange = { onIpAddressChange(DateUtils.toEnglishDigits(it).replace(" ", "")) },
                placeholder = "${normalizedPrefix}45",
                isLtr = true,
                isMonospace = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                inputTestTag = inputTestTag
            )
        }
    }
}

/**
 * Searchable Employee Picker built for 200+ branch personnel — compact trigger opening a native BottomSheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var showPickerSheet by remember { mutableStateOf(false) }
    val extras = LocalThemeExtras.current

    val selectedEmp = remember(employees, selectedEmployeeId) {
        employees.find { it.id == selectedEmployeeId }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selectedEmployeeId != null) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selectedEmployeeId != null) 1.dp else 0.85.dp,
            color = if (selectedEmployeeId != null) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (extras.isDark) 0.85f else 0.7f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { showPickerSheet = true }
            .testTag("searchable_employee_picker_btn")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (selectedEmployeeId != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selectedEmployeeId != null) Icons.Rounded.Person else Icons.Rounded.Warehouse,
                        contentDescription = null,
                        tint = if (selectedEmployeeId != null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = selectedEmp?.fullName
                            ?: selectedEmployeeName.ifBlank { storageOptionLabel },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedEmp != null) {
                            listOfNotNull(
                                selectedEmp.defaultLocation.takeIf { it.isNotBlank() },
                                selectedEmp.personnelNumber.takeIf { it.isNotBlank() }?.let { "پرسنلی ${DateUtils.toPersianDigits(it)}" }
                            ).joinToString(" | ").ifBlank { "برای تغییر همکار لمس کنید" }
                        } else {
                            "جستجو و انتخاب از ${DateUtils.formatNumber(employees.size)} همکار"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            CompactListPillBadge(
                label = "فهرست",
                tint = if (selectedEmployeeId != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
        }
    }

    if (showPickerSheet) {
        var searchQuery by remember { mutableStateOf("") }
        val empListState = rememberLazyListState()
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
        val hasMoreEmployees by remember { derivedStateOf { empListState.canScrollForward } }

        ModernBottomSheet(
            onDismissRequest = { showPickerSheet = false },
            title = "انتخاب همکار تحویل‌گیرنده",
            subtitle = "${DateUtils.formatNumber(employees.size)} همکار ثبت‌شده در شعبه"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 520.dp)
            ) {
                ModernSearchBarRow(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "جستجو نام، کد پرسنلی، کد ملی، واحد...",
                    searchTestTag = "employee_picker_search_input",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = empListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = if (hasMoreEmployees) 38.dp else 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    if (allowStorageOption) {
                        item {
                            val isStorageSelected = selectedEmployeeId == null
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isStorageSelected) extras.infoContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (isStorageSelected) 1.25.dp else 0.75.dp,
                                    if (isStorageSelected) extras.info else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onEmployeeSelected(null)
                                        showPickerSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Warehouse, contentDescription = null, tint = extras.info)
                                    Text(
                                        text = storageOptionLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isStorageSelected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = extras.info)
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
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSel) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (isSel) 1.25.dp else 0.75.dp,
                                    if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onEmployeeSelected(emp)
                                        showPickerSheet = false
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
                                                else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = emp.fullName.take(1),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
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
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                    }

                    LazyColumnScrollbarIndicator(
                        listState = empListState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp)
                    )

                    BottomScrollMoreHint(
                        visible = hasMoreEmployees,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

/**
 * Graphical Vertical Timeline Item with connected rail, colored icon badge,
 * Jalali date pill, and clean tonal card body.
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(32.dp)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(10.dp)
                    .background(if (isFirst) Color.Transparent else accentColor.copy(alpha = 0.35f))
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else accentColor.copy(alpha = 0.3f))
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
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
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.14f)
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
                        color = MaterialTheme.colorScheme.surfaceContainerLow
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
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
