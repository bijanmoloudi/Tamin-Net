package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalThemeExtras
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.ScreenTab

/**
 * Slim, high-efficiency Compact Modern Top Bar (UniFi / Linear aesthetic).
 * Uses `|` as metadata separator and keeps height minimal (~50dp) so data screens get maximum space.
 */
@Composable
fun AppHeader(
    currentTab: ScreenTab,
    branchName: String,
    branchCode: String = "",
    alertCount: Int = 0,
    isDarkMode: Boolean = false,
    onToggleDarkMode: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onBranchClick: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationClick: () -> Unit
) {
    val extras = LocalThemeExtras.current
    val formattedBranch = if (branchName == "انتخاب شعبه" || branchName.isBlank()) {
        "انتخاب شعبه"
    } else {
        BranchPresets.formatBranchTitle(branchName)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    when {
                        onBackClick != null -> {
                            Surface(
                                onClick = onBackClick,
                                shape = RoundedCornerShape(11.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = if (extras.isDark) BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                shadowElevation = if (extras.isDark) 0.dp else 1.dp,
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("header_back_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "بازگشت",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = currentTab.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (branchName.isNotBlank()) {
                                    Text(
                                        text = if (branchCode.isNotBlank()) {
                                            "$formattedBranch | ${DateUtils.toPersianDigits(branchCode)}"
                                        } else {
                                            formattedBranch
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clickable { onBranchClick() }
                                            .testTag("header_branch_pill")
                                    )
                                }
                            }
                        }

                        currentTab == ScreenTab.Dashboard -> {
                            Surface(
                                onClick = onBranchClick,
                                shape = RoundedCornerShape(13.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = if (extras.isDark) BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                shadowElevation = if (extras.isDark) 0.dp else 1.dp,
                                modifier = Modifier.testTag("header_branch_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = formattedBranch,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "تغییر شعبه",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = currentTab.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onBranchClick() }
                                        .testTag("header_branch_pill")
                                ) {
                                    Text(
                                        text = if (branchCode.isNotBlank()) {
                                            "$formattedBranch | ${DateUtils.toPersianDigits(branchCode)}"
                                        } else {
                                            formattedBranch
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "تغییر شعبه",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact minimalist trailing controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onToggleDarkMode != null) {
                        Surface(
                            onClick = onToggleDarkMode,
                            shape = RoundedCornerShape(11.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = if (extras.isDark) BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                            shadowElevation = if (extras.isDark) 0.dp else 1.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("header_dark_mode_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkMode) "تغییر به حالت روز" else "تغییر به حالت شب",
                                    tint = if (isDarkMode) extras.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onSearchClick,
                        shape = RoundedCornerShape(11.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = if (extras.isDark) BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        shadowElevation = if (extras.isDark) 0.dp else 1.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("header_search_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "اسکن و جستجوی سریع اموال",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            onClick = onNotificationClick,
                            shape = RoundedCornerShape(11.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = if (extras.isDark) BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                            shadowElevation = if (extras.isDark) 0.dp else 1.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("header_notif_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "مرکز پایش و هشدارهای شعبه",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (alertCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-1).dp, y = 1.dp)
                                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                    .clip(CircleShape)
                                    .background(extras.error)
                                    .padding(horizontal = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = DateUtils.formatNumber(if (alertCount > 99) 99 else alertCount),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
