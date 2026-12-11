package com.example.ui.components

import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ui.theme.LocalThemeExtras
import com.example.utils.DateUtils

internal class FullScreenModalEntry(
    val renderer: @Composable () -> Unit
)

class FullScreenModalHostState {
    internal val entries = mutableStateListOf<FullScreenModalEntry>()

    internal fun add(entry: FullScreenModalEntry) {
        if (!entries.contains(entry)) {
            entries.add(entry)
        }
    }

    internal fun remove(entry: FullScreenModalEntry) {
        entries.remove(entry)
    }
}

val LocalFullScreenModalHost = staticCompositionLocalOf<FullScreenModalHostState?> { null }

/**
 * Root overlay host rendered inside MainActivity's edge-to-edge Window so full-screen modals
 * always receive accurate status-bar, navigation-bar, and IME insets without Compose Dialog
 * window-clipping bugs.
 */
@Composable
fun FullScreenModalHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val hostState = remember { FullScreenModalHostState() }
    CompositionLocalProvider(LocalFullScreenModalHost provides hostState) {
        Box(modifier = modifier.fillMaxSize()) {
            content()
            hostState.entries.forEach { entry ->
                key(entry) {
                    entry.renderer()
                }
            }
        }
    }
}

/**
 * Native Edge-to-Edge Full-Screen Page Modal (replaces cramped floating 95% dialogs).
 * Renders inside MainActivity's FullScreenModalHost when available so top bar, scrollable body,
 * and pinned bottom action buttons are always 100% visible and clickable above system navigation
 * bars and keyboard IME.
 */
@Composable
fun ModernFullScreenModal(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    navigationIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    navigationContentDescription: String = "بازگشت",
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit
) {
    val host = LocalFullScreenModalHost.current
    if (host != null) {
        val latestDismiss by rememberUpdatedState(onDismissRequest)
        val latestTitle by rememberUpdatedState(title)
        val latestSubtitle by rememberUpdatedState(subtitle)
        val latestNavIcon by rememberUpdatedState(navigationIcon)
        val latestNavDesc by rememberUpdatedState(navigationContentDescription)
        val latestActions by rememberUpdatedState(actions)
        val latestBottomBar by rememberUpdatedState(bottomBar)
        val latestModifier by rememberUpdatedState(modifier)
        val latestContent by rememberUpdatedState(content)

        val entry = remember {
            FullScreenModalEntry {
                BackHandler(onBack = latestDismiss)
                ModernFullScreenModalBody(
                    onDismissRequest = latestDismiss,
                    title = latestTitle,
                    subtitle = latestSubtitle,
                    navigationIcon = latestNavIcon,
                    navigationContentDescription = latestNavDesc,
                    actions = latestActions,
                    bottomBar = latestBottomBar,
                    modifier = latestModifier,
                    content = latestContent
                )
            }
        }

        DisposableEffect(host, entry) {
            host.add(entry)
            onDispose { host.remove(entry) }
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = true
            )
        ) {
            val view = LocalView.current
            SideEffect {
                val window = (view.parent as? DialogWindowProvider)?.window
                window?.decorView?.layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            ModernFullScreenModalBody(
                onDismissRequest = onDismissRequest,
                title = title,
                subtitle = subtitle,
                navigationIcon = navigationIcon,
                navigationContentDescription = navigationContentDescription,
                actions = actions,
                bottomBar = bottomBar,
                modifier = modifier,
                content = content
            )
        }
    }
}

@Composable
private fun ModernFullScreenModalBody(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String?,
    navigationIcon: ImageVector,
    navigationContentDescription: String,
    actions: @Composable RowScope.() -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier,
    content: @Composable (PaddingValues) -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onDismissRequest,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("fullscreen_modal_back_btn")
                            ) {
                                Icon(
                                    imageVector = navigationIcon,
                                    contentDescription = navigationContentDescription,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                content = actions
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content(PaddingValues(0.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    bottomBar()
                }
            }
        }
    }
}

/**
 * RTL-aware Material 3 ModalBottomSheet with clean drag handle and thumb-friendly spacing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernBottomSheet(
    onDismissRequest: () -> Unit,
    title: String? = null,
    subtitle: String? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                if (!title.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (headerAction != null) {
                            headerAction()
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                }
                content()
            }
        }
    }
}

/**
 * Crisp borderless card in Light Mode (soft subtle shadow, zero harsh outline) and
 * elevated obsidian-slate card with subtle luminous hairline rim in Dark Mode.
 */
@Composable
fun ModernCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val extras = LocalThemeExtras.current
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBorder = when {
        borderColor != null -> BorderStroke(0.75.dp, borderColor)
        extras.isDark -> BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
        else -> null
    }
    val elevation = if (extras.isDark) 0.dp else 1.dp

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = resolvedBorder,
            shadowElevation = elevation,
            tonalElevation = 0.dp
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = resolvedBorder,
            shadowElevation = elevation,
            tonalElevation = 0.dp
        ) {
            Column(content = content)
        }
    }
}

/**
 * Compact pill search bar (44dp) with embedded QR scanner, filter counter button, and overflow slot.
 */
@Composable
fun ModernSearchBarRow(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    searchTestTag: String = "modern_search_input",
    onScanClick: (() -> Unit)? = null,
    scanTestTag: String = "modern_search_scan_btn",
    activeFilterCount: Int = 0,
    onFilterClick: (() -> Unit)? = null,
    filterTestTag: String = "modern_filter_btn",
    overflowContent: (@Composable () -> Unit)? = null
) {
    val extras = LocalThemeExtras.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(searchTestTag)
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "پاک کردن جستجو",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                if (onScanClick != null) {
                    IconButton(
                        onClick = onScanClick,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag(scanTestTag)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "اسکن با دوربین",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        if (onFilterClick != null) {
            Box {
                val hasActive = activeFilterCount > 0
                Surface(
                    onClick = onFilterClick,
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag(filterTestTag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "فیلترها",
                            tint = if (hasActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (hasActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-2).dp, y = 2.dp)
                            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                            .clip(CircleShape)
                            .background(extras.warning)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = DateUtils.formatNumber(activeFilterCount),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (overflowContent != null) {
            overflowContent()
        }
    }
}

/**
 * Clean Material 3 pill segmented switcher (2–3 options) with zero truncation or harsh borders.
 */
@Composable
fun ModernSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "seg"
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val isSelected = idx == selectedIndex
                Surface(
                    onClick = { onSelect(idx) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .testTag("${testTagPrefix}_$idx")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
 * Clean, welcoming empty state with tonal circular badge.
 */
@Composable
fun ModernEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTestTag: String = "empty_state_action"
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(34.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(actionTestTag)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Reusable Bottom Sheet action row (52dp touch target, tinted circular icon, ripple feedback).
 */
@Composable
fun ModernSheetActionRow(
    label: String,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    subtitle: String? = null,
    isDestructive: Boolean = false,
    testTagName: String? = null,
    onClick: () -> Unit
) {
    val extras = LocalThemeExtras.current
    val resolvedTint = if (isDestructive) extras.error else tint
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(resolvedTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = resolvedTint,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isDestructive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isDestructive) extras.error else MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Segment entry for [CompactStackedStatusBar].
 */
data class StackedSegment(
    val label: String,
    val count: Int,
    val color: Color
)

/**
 * Horizontal multi-segment stacked status bar with crisp rounded caps and optional inline legend.
 */
@Composable
fun CompactStackedStatusBar(
    segments: List<StackedSegment>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 8.dp,
    trackColor: Color = Color.White.copy(alpha = 0.14f),
    legendTextColor: Color = Color.White.copy(alpha = 0.86f),
    showLegend: Boolean = true
) {
    val total = segments.sumOf { it.count.coerceAtLeast(0) }
    val nonZero = segments.filter { it.count > 0 }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(barHeight / 2))
                .background(trackColor)
        ) {
            if (total > 0 && nonZero.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    nonZero.forEach { seg ->
                        val weight = (seg.count.toFloat() / total.toFloat()).coerceAtLeast(0.03f)
                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(seg.color)
                        )
                    }
                }
            }
        }

        if (showLegend) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                segments.forEach { seg ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(seg.color)
                        )
                        Text(
                            text = "${seg.label} ${DateUtils.formatNumber(seg.count)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = legendTextColor,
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
 * Compact animated circular progress ring gauge (UniFi / Linear style) placed beside KPI metrics.
 */
@Composable
fun MiniRingGauge(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    strokeWidth: Dp = 4.5.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    centerContent: (@Composable BoxScope.() -> Unit)? = null
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 520),
        label = "miniRingSweep"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animated > 0.005f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        if (centerContent != null) {
            centerContent()
        }
    }
}

/**
 * Clean minimal circular status indicator dot (replaces noisy boxed status chips on dense rows).
 */
@Composable
fun StatusDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * Borderless grouped card container for dense multi-row lists with clean subtle inset hairlines.
 */
@Composable
fun GroupedListCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    ModernCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = cornerRadius,
        containerColor = containerColor,
        content = content
    )
}

