package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.NetworkNodeEntity
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun NetworkAndNodesScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val selectedPanel by viewModel.selectedPatchPanel.collectAsState()
    val panelNodes by viewModel.currentPanelNodes.collectAsState()
    val selectedNode by viewModel.selectedNode.collectAsState()
    val activeCount by viewModel.activeNodeCount.collectAsState()
    val idleCount by viewModel.idleNodeCount.collectAsState()
    val reservedCount by viewModel.reservedNodeCount.collectAsState()

    var selectedBranchLocation by remember { mutableStateOf("شعبه ۱ - طبقه همکف (اداری و پذیرش)") }
    var showLocationDropdown by remember { mutableStateOf(false) }

    val panels = listOf("A", "B", "C", "D", "E", "F")

    LaunchedEffect(panelNodes) {
        if (selectedNode == null && panelNodes.isNotEmpty()) {
            val defaultNode = panelNodes.find { it.nodeCode == "B12" } ?: panelNodes.first()
            viewModel.selectNode(defaultNode)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Location / Floor Selector Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp),
                border = BorderStroke(1.dp, CardBorderStroke),
                modifier = Modifier.fillMaxWidth().testTag("location_floor_selector")
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLocationDropdown = true }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFE2EDFC)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Apartment,
                                    contentDescription = "Location",
                                    tint = BrandNavyPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "موقعیت پچ‌پنل و رک سازمانی",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.outline,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = selectedBranchLocation,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.UnfoldMore,
                            contentDescription = "Expand",
                            tint = BrandNavyPrimary
                        )
                    }

                    DropdownMenu(
                        expanded = showLocationDropdown,
                        onDismissRequest = { showLocationDropdown = false }
                    ) {
                        listOf(
                            "شعبه ۱ - طبقه همکف (اداری و پذیرش)",
                            "شعبه ۱ - طبقه اول (امور مالی و اسناد)",
                            "شعبه ۱ - طبقه دوم (ریاست و هیئت تشخیص)",
                            "شعبه ۱ - طبقه منفی یک (اتاق سرور و رک‌ها)",
                            "شعبه ۲ - مرکز بایگانی و اسناد راکد"
                        ).forEach { loc ->
                            DropdownMenuItem(
                                text = { Text(loc, fontSize = 13.sp) },
                                onClick = {
                                    selectedBranchLocation = loc
                                    showLocationDropdown = false
                                    viewModel.showToast("پچ‌پنل و نودهای $loc بارگذاری شدند.")
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. 3-Metric Summary with Elevated Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernNodeMetricCard(
                    title = "متصل و فعال",
                    count = activeCount.toString(),
                    subtitle = "نود در حال کار",
                    accentColor = BrandTealSecondary,
                    containerColor = Color.White,
                    modifier = Modifier.weight(1f)
                )

                ModernNodeMetricCard(
                    title = "آزاد",
                    count = idleCount.toString(),
                    subtitle = "آماده تخصیص",
                    accentColor = Color(0xFF64748B),
                    containerColor = Color.White,
                    modifier = Modifier.weight(1f)
                )

                ModernNodeMetricCard(
                    title = "رزرو / خطا",
                    count = reservedCount.toString(),
                    subtitle = "نیازمند بررسی",
                    accentColor = Color(0xFFD97706),
                    containerColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Patch Panel Switcher & Port Matrix
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp),
                border = BorderStroke(1.dp, CardBorderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header with Panel selection tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = BrandNavyPrimary.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.GridView,
                                        contentDescription = null,
                                        tint = BrandNavyPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = "ماتریس نودها (پچ‌پنل $selectedPanel)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Status Legend
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LegendDot(color = BrandTealSecondary, label = "متصل")
                            LegendDot(color = Color(0xFF94A3B8), label = "آزاد")
                            LegendDot(color = Color(0xFFD97706), label = "رزرو")
                        }
                    }

                    // Panel Selector Pills with elevation
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        panels.forEach { p ->
                            val isSelected = selectedPanel == p
                            Surface(
                                onClick = { viewModel.selectPatchPanel(p) },
                                color = if (isSelected) BrandNavyPrimary else Color(0xFFF1F5F9),
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = if (isSelected) 2.dp else 0.dp,
                                border = if (!isSelected) BorderStroke(1.dp, Color(0xFFE2E8F0)) else null
                            ) {
                                Text(
                                    text = "پچ‌پنل $p",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // 4-Column Port Grid (1 to 24 ports)
                    val rows = panelNodes.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowNodes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowNodes.forEach { node ->
                                    val isCurrentSelected = selectedNode?.id == node.id
                                    TactilePortButton(
                                        node = node,
                                        isSelected = isCurrentSelected,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.selectNode(node) }
                                    )
                                }
                                repeat(4 - rowNodes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Focused Node Detail Card with Gradient Header
        item {
            selectedNode?.let { node ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    border = BorderStroke(1.dp, CardBorderStroke)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFD4F7F2)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lan,
                                        contentDescription = "LAN",
                                        tint = BrandTealSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = "نود ${node.nodeCode} - پورت ${DateUtils.toPersianDigits(node.portNumber.toString())}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = node.rackLocation,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }

                            val (badgeBg, badgeText, badgeColor) = when (node.status) {
                                "active" -> Triple(Color(0xFFECFDF5), "متصل و فعال", Color(0xFF047857))
                                "reserved" -> Triple(Color(0xFFFEF3C7), "رزرو / بررسی", Color(0xFFB45309))
                                else -> Triple(Color(0xFFF1F5F9), "پورت آزاد", Color(0xFF64748B))
                            }

                            Surface(
                                color = badgeBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Text(
                                        text = badgeText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor
                                    )
                                }
                            }
                        }

                        // Key Info Rows in styled cards (No boring flat lines)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModernNodeInfoPill(
                                icon = Icons.Default.Devices,
                                label = "دستگاه متصل:",
                                value = node.connectedDeviceTitle.ifBlank { "بدون تجهیز متصل" }
                            )

                            ModernNodeInfoPill(
                                icon = Icons.Default.Pin,
                                label = "آدرس IP استاتیک:",
                                value = node.ipAddress.ifBlank { "---" },
                                isCode = true,
                                valueColor = BrandTealSecondary
                            )

                            ModernNodeInfoPill(
                                icon = Icons.Default.Person,
                                label = "کاربر و اتاق:",
                                value = node.locationOrUser.ifBlank { "پورت آزاد آماده بهره‌برداری" }
                            )
                        }

                        // 3 Action Buttons with Elevation: Toggle status, Edit node, Delete/Reset node
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.togglePortStatus(node) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                                shape = RoundedCornerShape(12.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "وضعیت",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Button(
                                onClick = { viewModel.showEditNodeDialog.value = node },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary),
                                shape = RoundedCornerShape(12.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "ویرایش نود",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { viewModel.resetNodeToIdle(node) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "حذف انتساب",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModernNodeMetricCard(
    title: String,
    count: String,
    subtitle: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, CardBorderStroke),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = DateUtils.formatNumber(count),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun TactilePortButton(
    node: NetworkNodeEntity,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (bgColor, contentColor, icon) = when (node.status) {
        "active" -> Triple(
            Color(0xFFD4F7F2),
            BrandTealSecondary,
            if (node.connectedDeviceTitle.contains("چاپگر") || node.connectedDeviceTitle.contains("HP")) Icons.Default.Print else Icons.Default.Devices
        )
        "reserved" -> Triple(
            Color(0xFFFEF3C7),
            Color(0xFFB45309),
            Icons.Default.Lock
        )
        else -> Triple(
            Color(0xFFF1F5F9),
            Color(0xFF64748B),
            Icons.Default.CheckBoxOutlineBlank
        )
    }

    Surface(
        onClick = onClick,
        color = if (isSelected) BrandNavyPrimary else bgColor,
        contentColor = if (isSelected) Color.White else contentColor,
        shape = RoundedCornerShape(12.dp),
        border = if (isSelected) {
            BorderStroke(2.dp, BrandTealContainer)
        } else {
            BorderStroke(1.dp, Color(0xFFE2E8F0))
        },
        shadowElevation = if (isSelected) 4.dp else 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = node.nodeCode,
                tint = if (isSelected) Color.White else contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = node.nodeCode,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else contentColor
            )
        }
    }
}

@Composable
fun ModernNodeInfoPill(
    icon: ImageVector,
    label: String,
    value: String,
    isCode: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Medium
                )
            }

            Text(
                text = value,
                fontFamily = if (isCode) JetBrainsMonoFontFamily else null,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

