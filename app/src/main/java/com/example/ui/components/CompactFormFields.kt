package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.NetworkNodes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalThemeExtras
import com.example.utils.BranchPresets
import com.example.utils.DateUtils

/**
 * Clean borderless form section card matching the Compact Modern High-Density theme
 * (pure white elevated card in Light Mode, subtle rimmed obsidian card in Dark Mode).
 */
@Composable
fun CompactFormCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: Dp = 14.dp,
    verticalSpacing: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    ModernCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            if (!title.isNullOrBlank() || trailing != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            if (!title.isNullOrBlank()) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (trailing != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        trailing()
                    }
                }
            }
            content()
        }
    }
}

/**
 * Crisp top-aligned field label with optional required red asterisk and inline trailing action.
 */
@Composable
fun CompactFieldLabel(
    text: String,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val extras = LocalThemeExtras.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = buildAnnotatedString {
                append(text)
                if (required) {
                    append(" ")
                    withStyle(SpanStyle(color = extras.error, fontWeight = FontWeight.ExtraBold)) {
                        append("*")
                    }
                }
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Slim, high-density UniFi/Linear-style text input (42dp single-line height) replacing clunky tall
 * Material OutlinedTextFields. Supports crisp focus highlight, LTR/monospace mode, inline icons,
 * and optional top label.
 */
@Composable
fun CompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    required: Boolean = false,
    labelTrailing: (@Composable () -> Unit)? = null,
    placeholder: String = "",
    isLtr: Boolean = false,
    isMonospace: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingContent: (@Composable () -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    textAlign: TextAlign? = null,
    inputTestTag: String? = null,
    fieldHeight: Dp = 42.dp
) {
    val extras = LocalThemeExtras.current
    var isFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        isError -> extras.error
        isFocused -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (extras.isDark) 0.85f else 0.7f)
    }
    val borderWidth = if (isFocused || isError) 1.4.dp else 0.85.dp
    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)
        isFocused -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!label.isNullOrBlank()) {
            CompactFieldLabel(
                text = label,
                required = required,
                trailing = labelTrailing
            )
        }

        val effectiveDirection = if (isLtr) LayoutDirection.Ltr else LocalLayoutDirection.current
        val resolvedAlign = textAlign ?: if (isLtr) TextAlign.Left else TextAlign.Start
        val resolvedFont = if (isMonospace) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily

        Surface(
            shape = RoundedCornerShape(11.dp),
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (singleLine && minLines <= 1) Modifier.height(fieldHeight)
                    else Modifier.heightIn(min = (fieldHeight.value + (minLines - 1) * 20).dp)
                )
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides effectiveDirection) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 11.dp, vertical = if (singleLine) 0.dp else 9.dp),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (isFocused) MaterialTheme.colorScheme.primary else leadingTint,
                            modifier = Modifier
                                .padding(top = if (singleLine) 0.dp else 2.dp)
                                .size(17.dp)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = if (singleLine) {
                            if (resolvedAlign == TextAlign.Center) Alignment.Center else Alignment.CenterStart
                        } else {
                            Alignment.TopStart
                        }
                    ) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = resolvedFont,
                                    fontSize = if (isMonospace) 13.sp else 12.5.sp,
                                    textAlign = resolvedAlign
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                                maxLines = if (singleLine) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            enabled = enabled,
                            readOnly = readOnly,
                            singleLine = singleLine,
                            minLines = minLines,
                            maxLines = maxLines,
                            keyboardOptions = keyboardOptions,
                            textStyle = TextStyle(
                                fontFamily = resolvedFont,
                                fontWeight = if (isMonospace) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = if (isMonospace) 14.sp else 13.5.sp,
                                textAlign = resolvedAlign,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isFocused = it.isFocused }
                                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                                .then(if (!inputTestTag.isNullOrBlank()) Modifier.testTag(inputTestTag) else Modifier)
                        )
                    }

                    if (trailingContent != null) {
                        trailingContent()
                    }
                }
            }
        }

        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isError) extras.error else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }
}

/**
 * Multi-line wrapping compact chip selector (FlowRow) — replaces awkward horizontal scrolling
 * strips for small/medium option lists so all choices are visible at a glance.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> CompactWrapChipGroup(
    items: List<T>,
    selectedItem: T?,
    onSelect: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    isSelected: ((T) -> Boolean)? = null,
    selectedColor: @Composable (T) -> Color = { MaterialTheme.colorScheme.primary },
    selectedContentColor: @Composable (T) -> Color = { MaterialTheme.colorScheme.onPrimary },
    isMonospace: Boolean = false,
    isLtr: Boolean = false,
    enabledProvider: (T) -> Boolean = { true },
    leadingDotColor: ((T) -> Color?)? = null,
    testTagProvider: ((T) -> String?)? = null,
    trailingChip: (@Composable () -> Unit)? = null
) {
    val layoutDir = if (isLtr) LayoutDirection.Ltr else LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                val selected = isSelected?.invoke(item) ?: (item == selectedItem)
                val enabled = enabledProvider(item)
                val accent = selectedColor(item)
                val onAccent = selectedContentColor(item)
                val tag = testTagProvider?.invoke(item)
                val dot = leadingDotColor?.invoke(item)

                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = when {
                        selected -> accent
                        !enabled -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = if (selected) null else BorderStroke(
                        0.75.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 0.75f else 0.35f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(enabled = enabled) { onSelect(item) }
                        .then(if (!tag.isNullOrBlank()) Modifier.testTag(tag) else Modifier)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (dot != null) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) onAccent else dot)
                            )
                        }
                        Text(
                            text = labelProvider(item),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (isMonospace) JetBrainsMonoFontFamily else MaterialTheme.typography.labelSmall.fontFamily
                            ),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                selected -> onAccent
                                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (trailingChip != null) {
                trailingChip()
            }
        }
    }
}

/**
 * Slim modern segmented toggle (38dp) for 2–3 mutually exclusive choices (Static/DHCP, etc.).
 */
@Composable
fun CompactSegmentedToggle(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedColors: Map<String, Color> = emptyMap(),
    testTagPrefix: String? = null
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (key, label) ->
                val isSelected = selectedKey == key
                val activeBg = selectedColors[key] ?: MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) activeBg else Color.Transparent,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(key) }
                        .then(if (!testTagPrefix.isNullOrBlank()) Modifier.testTag("${testTagPrefix}$key") else Modifier)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unified crisp "فهرست ∨" action pill displayed on the trailing edge of every selectable field
 * so list pickers and autocomplete inputs look 100% consistent across the entire app.
 */
@Composable
fun CompactListPillBadge(
    label: String = "فهرست",
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = tint.copy(alpha = 0.11f),
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = containerColor,
            modifier = modifier
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tint,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "باز کردن فهرست",
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Always-visible slim vertical scrollbar overlay for LazyColumn sheets so users immediately
 * see when more options exist below the fold.
 */
@Composable
fun LazyColumnScrollbarIndicator(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thumbColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
) {
    val showScrollbar by remember {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    if (!showScrollbar) return

    Canvas(
        modifier = modifier
            .width(4.dp)
            .fillMaxHeight()
            .padding(vertical = 6.dp)
    ) {
        val layoutInfo = listState.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo
        if (totalItems <= 0 || visibleItems.isEmpty()) return@Canvas

        val visibleCount = visibleItems.size.toFloat()
        val thumbFraction = (visibleCount / totalItems.toFloat()).coerceIn(0.16f, 0.85f)
        val scrollableItems = (totalItems - visibleItems.size).coerceAtLeast(1)
        val firstIndex = listState.firstVisibleItemIndex.toFloat()
        val firstOffsetFraction = visibleItems.firstOrNull()?.let { first ->
            if (first.size > 0) (listState.firstVisibleItemScrollOffset.toFloat() / first.size.toFloat()).coerceIn(0f, 1f)
            else 0f
        } ?: 0f
        val scrollProgress = ((firstIndex + firstOffsetFraction) / scrollableItems.toFloat()).coerceIn(0f, 1f)

        val corner = CornerRadius(size.width / 2f, size.width / 2f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = corner
        )

        val thumbHeight = size.height * thumbFraction
        val thumbTop = (size.height - thumbHeight) * scrollProgress
        drawRoundRect(
            color = thumbColor,
            topLeft = Offset(0f, thumbTop),
            size = Size(size.width, thumbHeight),
            cornerRadius = corner
        )
    }
}

/**
 * Subtle bottom fade + scroll hint pill shown when a picker list has more items below.
 */
@Composable
fun BottomScrollMoreHint(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.surface
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, bgColor.copy(alpha = 0.92f), bgColor)
                    )
                )
                .padding(top = 14.dp, bottom = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.65.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "برای موارد بیشتر اسکرول کنید",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Slim 42dp clickable selector field with unified "فهرست ∨" pill, optional clear button,
 * and optional statusAccentColor for prominent status fields.
 */
@Composable
fun CompactPickerField(
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    required: Boolean = false,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = MaterialTheme.colorScheme.primary,
    trailingIcon: ImageVector = Icons.Rounded.KeyboardArrowDown,
    actionBadgeText: String = "فهرست",
    isHighlighted: Boolean = false,
    isMonospace: Boolean = false,
    isLtr: Boolean = false,
    statusAccentColor: Color? = null,
    onClear: (() -> Unit)? = null,
    testTagName: String? = null
) {
    val extras = LocalThemeExtras.current
    val resolvedBg = when {
        statusAccentColor != null -> statusAccentColor.copy(alpha = if (extras.isDark) 0.16f else 0.09f)
        isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val resolvedBorderColor = when {
        statusAccentColor != null -> statusAccentColor.copy(alpha = 0.58f)
        isHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (extras.isDark) 0.85f else 0.7f)
    }
    val resolvedBorderWidth = if (statusAccentColor != null) 1.2.dp else if (isHighlighted) 1.dp else 0.85.dp
    val pillTint = statusAccentColor ?: MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!label.isNullOrBlank()) {
            CompactFieldLabel(text = label, required = required)
        }
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = resolvedBg,
            border = BorderStroke(width = resolvedBorderWidth, color = resolvedBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (subtitle.isNullOrBlank()) 42.dp else 48.dp)
                .clip(RoundedCornerShape(11.dp))
                .clickable(onClick = onClick)
                .then(if (!testTagName.isNullOrBlank()) Modifier.testTag(testTagName) else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (statusAccentColor != null) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(statusAccentColor)
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (statusAccentColor != null) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusAccentColor)
                        )
                    } else if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = leadingTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        val displayText = value.ifBlank { placeholder }
                        val textContent = if (isLtr && value.isNotBlank()) {
                            BranchPresets.isolateLtr(displayText)
                        } else displayText
                        Text(
                            text = textContent,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = if (isMonospace && value.isNotBlank()) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                fontSize = if (isMonospace && value.isNotBlank()) 13.sp else 13.5.sp
                            ),
                            fontWeight = when {
                                statusAccentColor != null -> FontWeight.Bold
                                value.isNotBlank() -> FontWeight.SemiBold
                                else -> FontWeight.Normal
                            },
                            color = when {
                                statusAccentColor != null && value.isNotBlank() -> MaterialTheme.colorScheme.onSurface
                                value.isNotBlank() -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (onClear != null && value.isNotBlank()) {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "پاک کردن انتخاب",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    CompactListPillBadge(
                        label = actionBadgeText,
                        tint = pillTint,
                        containerColor = pillTint.copy(alpha = if (statusAccentColor != null) 0.16f else 0.10f)
                    )
                }
            }
        }
    }
}

data class PickerOptionItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val badge: String? = null,
    val dotColor: Color? = null,
    val enabled: Boolean = true
)

/**
 * Reusable searchable BottomSheet picker with:
 * - Always-visible vertical scrollbar + bottom scroll hint (never hides scrollable items)
 * - Desktop-style instant quick-add ("+ افزودن «...»") right inside the search box
 * - Optional status color dots, badges, subtitles, and clear/none row
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchablePickerSheet(
    title: String,
    options: List<PickerOptionItem>,
    selectedId: String?,
    onSelect: (PickerOptionItem) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    searchPlaceholder: String = "جستجو...",
    clearOptionLabel: String? = null,
    onClearSelect: (() -> Unit)? = null,
    allowCustomEntryLabel: String? = null,
    quickAddHint: String? = null,
    onCustomEntry: ((String) -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val filtered = remember(options, query) {
        val q = DateUtils.toEnglishDigits(query).trim()
        if (q.isEmpty()) options
        else options.filter { item ->
            DateUtils.toEnglishDigits(item.title).contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(item.subtitle.orEmpty()).contains(q, ignoreCase = true) ||
                DateUtils.toEnglishDigits(item.badge.orEmpty()).contains(q, ignoreCase = true)
        }
    }
    val canCreateCustom = remember(query, options, allowCustomEntryLabel) {
        val q = query.trim()
        !allowCustomEntryLabel.isNullOrBlank() &&
            onCustomEntry != null &&
            q.isNotBlank() &&
            options.none { it.title.trim().equals(q, ignoreCase = true) }
    }
    val hasMoreBelow by remember {
        derivedStateOf { listState.canScrollForward }
    }

    ModernBottomSheet(
        onDismissRequest = onDismiss,
        title = title,
        subtitle = subtitle ?: "${DateUtils.formatNumber(options.size)} گزینه"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 520.dp)
        ) {
            if (options.size > 4 || onCustomEntry != null) {
                ModernSearchBarRow(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = if (onCustomEntry != null && searchPlaceholder == "جستجو...") {
                        "جستجو یا تایپ مقدار جدید..."
                    } else searchPlaceholder,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                if (onCustomEntry != null && query.isBlank()) {
                    Text(
                        text = quickAddHint ?: "برای افزودن سریع مورد جدید، نام آن را بالا تایپ کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = if (hasMoreBelow) 38.dp else 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!clearOptionLabel.isNullOrBlank() && onClearSelect != null) {
                        item {
                            val isCleared = selectedId.isNullOrBlank()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCleared) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onClearSelect()
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = clearOptionLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isCleared) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (canCreateCustom && onCustomEntry != null) {
                        item {
                            val clean = query.trim()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onCustomEntry(clean)
                                        onDismiss()
                                    }
                                    .testTag("picker_quick_add_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = "$allowCustomEntryLabel «$clean»",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "افزودن فوری به فهرست و انتخاب",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = if (onCustomEntry != null && query.isNotBlank()) {
                                    "گزینه مشابهی یافت نشد؛ می‌توانید با دکمه بالا آن را سریع اضافه کنید."
                                } else "موردی یافت نشد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
                            val isSel = selectedId != null && item.id.equals(selectedId, ignoreCase = true)
                            val accent = item.dotColor ?: MaterialTheme.colorScheme.primary
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isSel && item.dotColor != null -> item.dotColor.copy(alpha = 0.14f)
                                    isSel -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    !item.enabled -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = if (isSel) BorderStroke(1.1.dp, accent.copy(alpha = 0.72f)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = item.enabled) {
                                        onSelect(item)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    if (item.dotColor != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(item.dotColor)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (item.enabled) MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (!item.badge.isNullOrBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (item.badge == "پیشنهادی") {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                    }
                                                ) {
                                                    Text(
                                                        text = item.badge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        fontWeight = if (item.badge == "پیشنهادی") FontWeight.Bold else FontWeight.Medium,
                                                        color = if (item.badge == "پیشنهادی") {
                                                            MaterialTheme.colorScheme.secondary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (!item.subtitle.isNullOrBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (isSel) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LazyColumnScrollbarIndicator(
                    listState = listState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                )

                BottomScrollMoreHint(
                    visible = hasMoreBelow,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

/**
 * Clean Smart Autocomplete TextField (Zero clutter below field!):
 * - Slim 42dp CompactTextField for direct typing
 * - Unified "فهرست ∨" pill button inside the input opening SearchablePickerSheet
 * - Live inline typing dropdown (only while actively typing a partial match)
 * - Desktop-style instant quick-add ("+ افزودن «...»") right inside the sheet!
 */
@Composable
fun CompactAutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
    label: String,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    placeholder: String = "",
    sheetTitle: String = label,
    maxQuickPicks: Int = 0, // Kept for signature compatibility; quick-pick chip strips removed per v1.6 redesign
    isLtr: Boolean = false,
    isMonospace: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    accentColor: Color = MaterialTheme.colorScheme.secondary,
    onAccentColor: Color = MaterialTheme.colorScheme.onSecondary,
    inputTestTag: String? = null,
    badgeBySuggestion: Map<String, String> = emptyMap(),
    allowQuickAddLabel: String = "افزودن و انتخاب",
    onQuickAddOption: ((String) -> Unit)? = null,
    onOptionSelected: ((String) -> Unit)? = null
) {
    var showAllSheet by remember { mutableStateOf(false) }
    var isTyping by remember { mutableStateOf(false) }

    val liveMatches = remember(suggestions, value) {
        val q = DateUtils.toEnglishDigits(value).trim()
        if (q.isEmpty()) emptyList()
        else suggestions.filter {
            DateUtils.toEnglishDigits(it).contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true)
        }.take(4)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CompactTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                isTyping = true
            },
            label = label,
            required = required,
            placeholder = placeholder,
            isLtr = isLtr,
            isMonospace = isMonospace,
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = keyboardOptions,
            inputTestTag = inputTestTag,
            trailingContent = if (suggestions.isNotEmpty() || onQuickAddOption != null) {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (value.isNotBlank() && singleLine) {
                            IconButton(
                                onClick = {
                                    onValueChange("")
                                    isTyping = false
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "پاک کردن",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        CompactListPillBadge(
                            label = "فهرست",
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable {
                                    isTyping = false
                                    showAllSheet = true
                                }
                        )
                    }
                }
            } else null
        )

        // Live inline autocomplete suggestions only while actively typing
        if (isTyping && liveMatches.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    liveMatches.forEachIndexed { idx, suggestion ->
                        if (idx > 0) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onValueChange(suggestion)
                                    onOptionSelected?.invoke(suggestion)
                                    isTyping = false
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAllSheet) {
        SearchablePickerSheet(
            title = sheetTitle,
            options = suggestions.map { sug ->
                PickerOptionItem(
                    id = sug,
                    title = sug,
                    badge = badgeBySuggestion[sug]
                )
            },
            selectedId = value.takeIf { it.isNotBlank() },
            onSelect = { opt ->
                onValueChange(opt.title)
                onOptionSelected?.invoke(opt.title)
                isTyping = false
            },
            onDismiss = { showAllSheet = false },
            searchPlaceholder = "جستجو یا تایپ مقدار جدید در $sheetTitle...",
            allowCustomEntryLabel = allowQuickAddLabel,
            onCustomEntry = { custom ->
                onValueChange(custom)
                onQuickAddOption?.invoke(custom)
                onOptionSelected?.invoke(custom)
                isTyping = false
            }
        )
    }
}

/**
 * Visual 2-column grid picker for Asset SubTypes — matches CategoryGridPickerField style
 * with unified "فهرست ∨" trigger pill, search, visible scrollbar, and instant quick-add!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubTypeGridPickerField(
    selectedSubType: String,
    categoryName: String,
    subTypes: List<String>,
    onSubTypeSelected: (String) -> Unit,
    onQuickAddSubType: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showSheet by remember { mutableStateOf(false) }

    CompactPickerField(
        value = selectedSubType,
        placeholder = "انتخاب زیرگروه تجهیز",
        onClick = { showSheet = true },
        label = "زیرگروه تجهیز",
        leadingIcon = Icons.Rounded.Tune,
        leadingTint = MaterialTheme.colorScheme.secondary,
        isHighlighted = selectedSubType.isNotBlank(),
        testTagName = "asset_subtype_picker_btn",
        modifier = modifier
    )

    if (showSheet) {
        var query by remember { mutableStateOf("") }
        val listState = rememberLazyListState()
        val filtered = remember(subTypes, query) {
            val q = DateUtils.toEnglishDigits(query).trim()
            if (q.isEmpty()) subTypes
            else subTypes.filter { DateUtils.toEnglishDigits(it).contains(q, ignoreCase = true) }
        }
        val canQuickAdd = remember(query, subTypes, onQuickAddSubType) {
            val q = query.trim()
            onQuickAddSubType != null && q.isNotBlank() && subTypes.none { it.trim().equals(q, ignoreCase = true) }
        }
        val hasMoreBelow by remember { derivedStateOf { listState.canScrollForward } }

        ModernBottomSheet(
            onDismissRequest = { showSheet = false },
            title = "انتخاب زیرگروه ($categoryName)",
            subtitle = "${DateUtils.formatNumber(subTypes.size)} زیرگروه قابل انتخاب"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 460.dp)
            ) {
                if (subTypes.size > 6 || onQuickAddSubType != null) {
                    ModernSearchBarRow(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "جستجو یا تایپ زیرگروه جدید...",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    if (onQuickAddSubType != null && query.isBlank()) {
                        Text(
                            text = "برای افزودن زیرگروه جدید، نام آن را بالا تایپ کنید.",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 20.dp,
                            top = 6.dp,
                            bottom = if (hasMoreBelow) 38.dp else 14.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canQuickAdd && onQuickAddSubType != null) {
                            item {
                                val clean = query.trim()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onQuickAddSubType(clean)
                                            onSubTypeSelected(clean)
                                            showSheet = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "افزودن فوری زیرگروه «$clean»",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }

                        items(filtered.chunked(2)) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { st ->
                                    val isSel = selectedSubType.equals(st, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = if (isSel) null else BorderStroke(
                                            0.75.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onSubTypeSelected(st)
                                                showSheet = false
                                            }
                                            .testTag("asset_subtype_grid_$st")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 11.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = st,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isSel) MaterialTheme.colorScheme.onSecondary
                                                else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSel) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    LazyColumnScrollbarIndicator(
                        listState = listState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp)
                    )

                    BottomScrollMoreHint(
                        visible = hasMoreBelow,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

/**
 * Multi-select searchable BottomSheet picker with always-visible scrollbar, instant quick-add,
 * and unified "فهرست ∨" field trigger (used for compatible printer models, etc.).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiSelectPickerField(
    label: String,
    placeholder: String,
    options: List<String>,
    selectedValues: Set<String>,
    onSelectionChange: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    sheetTitle: String = label,
    leadingIcon: ImageVector? = Icons.Rounded.Print,
    allowQuickAddLabel: String? = "افزودن فوری مدل",
    onQuickAdd: ((String) -> Unit)? = null,
    testTagName: String? = null
) {
    var showSheet by remember { mutableStateOf(false) }

    val summaryText = remember(selectedValues) {
        when {
            selectedValues.isEmpty() -> ""
            selectedValues.size <= 2 -> selectedValues.joinToString(" | ")
            else -> "${selectedValues.take(2).joinToString(" | ")} (+${DateUtils.formatNumber(selectedValues.size - 2)} مورد)"
        }
    }

    CompactPickerField(
        value = summaryText,
        subtitle = if (selectedValues.isNotEmpty()) "${DateUtils.formatNumber(selectedValues.size)} مورد انتخاب‌شده" else null,
        placeholder = placeholder,
        onClick = { showSheet = true },
        label = label,
        leadingIcon = leadingIcon,
        leadingTint = MaterialTheme.colorScheme.secondary,
        isHighlighted = selectedValues.isNotEmpty(),
        onClear = if (selectedValues.isNotEmpty()) {
            { onSelectionChange(emptySet()) }
        } else null,
        testTagName = testTagName,
        modifier = modifier
    )

    if (showSheet) {
        var query by remember { mutableStateOf("") }
        val listState = rememberLazyListState()
        val combinedOptions = remember(options, selectedValues) {
            (selectedValues.toList() + options).distinctBy { it.trim().lowercase() }
        }
        val filtered = remember(combinedOptions, query) {
            val q = DateUtils.toEnglishDigits(query).trim()
            if (q.isEmpty()) combinedOptions
            else combinedOptions.filter { DateUtils.toEnglishDigits(it).contains(q, ignoreCase = true) }
        }
        val canQuickAdd = remember(query, combinedOptions, allowQuickAddLabel) {
            val q = query.trim()
            !allowQuickAddLabel.isNullOrBlank() &&
                q.isNotBlank() &&
                combinedOptions.none { it.trim().equals(q, ignoreCase = true) }
        }
        val hasMoreBelow by remember { derivedStateOf { listState.canScrollForward } }

        ModernBottomSheet(
            onDismissRequest = { showSheet = false },
            title = sheetTitle,
            subtitle = "${DateUtils.formatNumber(selectedValues.size)} انتخاب‌شده از ${DateUtils.formatNumber(combinedOptions.size)} گزینه"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 520.dp)
            ) {
                ModernSearchBarRow(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "جستجو یا تایپ مورد جدید...",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = if (hasMoreBelow) 38.dp else 10.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (canQuickAdd) {
                            item {
                                val clean = query.trim()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onQuickAdd?.invoke(clean)
                                            onSelectionChange(selectedValues + clean)
                                            query = ""
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "$allowQuickAddLabel «$clean»",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }

                        items(filtered, key = { it.lowercase() }) { item ->
                            val isSel = selectedValues.any { it.equals(item, ignoreCase = true) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = if (isSel) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val next = if (isSel) {
                                            selectedValues.filterNot { it.equals(item, ignoreCase = true) }.toSet()
                                        } else {
                                            selectedValues + item
                                        }
                                        onSelectionChange(next)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSel) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    LazyColumnScrollbarIndicator(
                        listState = listState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp)
                    )

                    BottomScrollMoreHint(
                        visible = hasMoreBelow,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                HorizontalDivider(
                    thickness = 0.65.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedValues.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onSelectionChange(emptySet()) },
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("پاک کردن")
                        }
                    }
                    Button(
                        onClick = { showSheet = false },
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedValues.isEmpty()) "بستن" else "تأیید (${DateUtils.formatNumber(selectedValues.size)} مورد)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Icon mapping for the 11 standard TaminNet asset categories.
 */
fun iconForAssetCategory(category: String): ImageVector = when (category) {
    "کامپیوتر" -> Icons.Rounded.Computer
    "مانیتور" -> Icons.Rounded.Monitor
    "چاپگر" -> Icons.Rounded.Print
    "اسکنر" -> Icons.Rounded.DocumentScanner
    "فکس" -> Icons.Rounded.Description
    "تلفن" -> Icons.Rounded.Call
    "شبکه" -> Icons.Rounded.Router
    "یو‌پی‌اس" -> Icons.Rounded.BatteryChargingFull
    "ذخیره‌ساز" -> Icons.Rounded.Dns
    "نظارتی" -> Icons.Rounded.CameraAlt
    "موبایل و تبلت" -> Icons.Rounded.Devices
    else -> Icons.Rounded.Category
}

/**
 * Visual 3-column icon grid picker for the 11 standard Asset Categories — replaces horizontal scrolling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryGridPickerField(
    selectedCategory: String,
    categories: List<String>,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSheet by remember { mutableStateOf(false) }

    CompactPickerField(
        value = selectedCategory,
        placeholder = "انتخاب دسته‌بندی تجهیز",
        onClick = { showSheet = true },
        label = "دسته‌بندی تجهیز (${DateUtils.formatNumber(categories.size)} دسته استاندارد)",
        required = true,
        leadingIcon = iconForAssetCategory(selectedCategory),
        leadingTint = MaterialTheme.colorScheme.primary,
        isHighlighted = selectedCategory.isNotBlank(),
        testTagName = "asset_category_picker_btn",
        modifier = modifier
    )

    if (showSheet) {
        ModernBottomSheet(
            onDismissRequest = { showSheet = false },
            title = "انتخاب دسته‌بندی تجهیز",
            subtitle = "${DateUtils.formatNumber(categories.size)} دسته استاندارد تأمین اجتماعی"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.chunked(3).forEach { rowCats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowCats.forEach { cat ->
                            val isSel = selectedCategory == cat
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = if (isSel) null else BorderStroke(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 72.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .clickable {
                                        onCategorySelected(cat)
                                        showSheet = false
                                    }
                                    .testTag("asset_category_grid_$cat")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                if (isSel) Color.White.copy(alpha = 0.18f)
                                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconForAssetCategory(cat),
                                            contentDescription = null,
                                            tint = if (isSel) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(3 - rowCats.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Patch-Panel Port Picker Field + Visual 6-column LED Matrix BottomSheet.
 * Eliminates horizontal 24-port chip scrolling while still allowing direct manual typing!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatchPanelPortPickerField(
    portCode: String,
    onPortCodeChange: (String) -> Unit,
    selectableNodes: List<Pair<NetworkNodes, String>>,
    modifier: Modifier = Modifier,
    label: String = "نود پچ‌پنل",
    allowDisconnectOption: Boolean = false,
    inputTestTag: String = "asset_network_node_input"
) {
    var showMatrixSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CompactTextField(
            value = portCode,
            onValueChange = { raw ->
                onPortCodeChange(DateUtils.toEnglishDigits(raw).uppercase())
            },
            label = label,
            labelTrailing = if (selectableNodes.isNotEmpty()) {
                {
                    Text(
                        text = "${DateUtils.formatNumber(selectableNodes.size)} پورت قابل انتخاب",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else null,
            placeholder = "A05",
            isLtr = true,
            isMonospace = true,
            leadingIcon = Icons.Rounded.Lan,
            inputTestTag = inputTestTag,
            trailingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (portCode.isNotBlank()) {
                        IconButton(
                            onClick = { onPortCodeChange("") },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "قطع از پورت",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (selectableNodes.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showMatrixSheet = true }
                                .testTag("open_port_matrix_picker_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.GridView,
                                    contentDescription = "انتخاب پورت از ماتریس",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "انتخاب پورت",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )
    }

    if (showMatrixSheet) {
        var searchQuery by remember { mutableStateOf("") }
        val matrixListState = rememberLazyListState()
        val filteredNodes = remember(selectableNodes, searchQuery) {
            val q = DateUtils.toEnglishDigits(searchQuery).trim().uppercase()
            if (q.isEmpty()) selectableNodes
            else selectableNodes.filter { (node, tag) ->
                node.nodeCode.uppercase().contains(q) ||
                    node.patchPanel.uppercase().contains(q) ||
                    tag.uppercase().contains(q)
            }
        }
        val groupedByPanel = remember(filteredNodes) {
            filteredNodes.groupBy { it.first.patchPanel.ifBlank { it.first.nodeCode.take(1) } }
        }
        val hasMorePorts by remember { derivedStateOf { matrixListState.canScrollForward } }

        ModernBottomSheet(
            onDismissRequest = { showMatrixSheet = false },
            title = "انتخاب پورت پچ‌پنل",
            subtitle = "پورت‌های آزاد و قابل اشتراک Voice+Data"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 520.dp)
            ) {
                ModernSearchBarRow(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "جستجوی کد پورت (A05, B12...)",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = matrixListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = if (hasMorePorts) 38.dp else 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    if (allowDisconnectOption || portCode.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onPortCodeChange("")
                                        showMatrixSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LinkOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "بدون اتصال (قطع از پورت شبکه)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    groupedByPanel.forEach { (panelName, panelNodes) ->
                        item(key = "panel_$panelName") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "پچ‌پنل $panelName",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${DateUtils.formatNumber(panelNodes.size)} پورت",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        panelNodes.chunked(4).forEach { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowItems.forEach { (nodeItem, shareTag) ->
                                                    val isSel = portCode.equals(nodeItem.nodeCode, ignoreCase = true)
                                                    val isShared = shareTag.isNotBlank()
                                                    val accent = if (isShared) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                                    Surface(
                                                        shape = RoundedCornerShape(9.dp),
                                                        color = if (isSel) accent
                                                        else if (isShared) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                                        border = BorderStroke(
                                                            width = if (isSel) 1.5.dp else 0.75.dp,
                                                            color = if (isSel) accent
                                                            else if (isShared) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 44.dp)
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .clickable {
                                                                onPortCodeChange(nodeItem.nodeCode)
                                                                showMatrixSheet = false
                                                            }
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            Text(
                                                                text = nodeItem.nodeCode,
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1
                                                            )
                                                            if (isShared) {
                                                                Text(
                                                                    text = "+$shareTag",
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = if (isSel) Color.White.copy(alpha = 0.88f)
                                                                    else MaterialTheme.colorScheme.secondary,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                repeat(4 - rowItems.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }

                    LazyColumnScrollbarIndicator(
                        listState = matrixListState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp)
                    )

                    BottomScrollMoreHint(
                        visible = hasMorePorts,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}
