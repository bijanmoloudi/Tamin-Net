package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.MaintenanceTicketEntity
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun MaintenanceScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val allTickets by viewModel.allTickets.collectAsState()
    val openTicketCount by viewModel.openTicketCount.collectAsState()
    val resolvedCount by viewModel.resolvedTicketCount.collectAsState()

    var selectedFilter by remember { mutableStateOf("همه تیکت‌ها") }

    val filteredTickets = remember(allTickets, selectedFilter) {
        when (selectedFilter) {
            "فوری" -> allTickets.filter { it.priority == "فوری" || it.priority == "حیاتی" }
            "در حال تعمیر" -> allTickets.filter { it.status == "در حال تعمیر" }
            "تکمیل شده" -> allTickets.filter { it.status == "تکمیل شده" }
            else -> allTickets
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Stats Bar (تیکت‌های باز / تکمیل شده) with Elevated Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp),
                        border = BorderStroke(1.dp, CardBorderStroke),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "تیکت‌های فعال باز",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateUtils.formatNumber(openTicketCount),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandNavyPrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFE2EDFC)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PendingActions,
                                    contentDescription = null,
                                    tint = BrandNavyPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp),
                        border = BorderStroke(1.dp, CardBorderStroke),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "تکمیل‌شده (ماه)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateUtils.formatNumber(resolvedCount),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandTealSecondary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFD4F7F2)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = BrandTealSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Ticket Filter Pills with Elevation
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "همه تیکت‌ها" to "${allTickets.size}",
                        "فوری" to "${allTickets.count { it.priority == "فوری" || it.priority == "حیاتی" }}",
                        "در حال تعمیر" to "${allTickets.count { it.status == "در حال تعمیر" }}",
                        "تکمیل شده" to "${allTickets.count { it.status == "تکمیل شده" }}"
                    ).forEach { (label, count) ->
                        val isSelected = selectedFilter == label
                        Surface(
                            onClick = { selectedFilter = label },
                            color = if (isSelected) BrandNavyPrimary else Color.White,
                            contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = if (isSelected) 3.dp else 1.dp,
                            border = if (!isSelected) BorderStroke(1.dp, CardBorderStroke) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = DateUtils.formatNumber(count),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }

            // 3. Ticket Cards List
            if (filteredTickets.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(18.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, CardBorderStroke),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD4F7F2)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TaskAlt,
                                    contentDescription = null,
                                    tint = BrandTealSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "هیچ تیکتی در این بخش وجود ندارد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "تمام تجهیزات در وضعیت پایدار هستند یا تیکت‌ها تکمیل شده‌اند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredTickets, key = { it.id }) { ticket ->
                    ModernTicketCardItem(
                        ticket = ticket,
                        onStatusChange = { newStatus ->
                            viewModel.updateTicketStatus(ticket, newStatus)
                        },
                        onEditClick = {
                            viewModel.showEditTicketDialog.value = ticket
                        },
                        onDeleteClick = {
                            viewModel.deleteTicket(ticket)
                        }
                    )
                }
            }
        }

        // Floating Action Button for New Maintenance Ticket
        Button(
            onClick = {
                viewModel.showAddTicketDialog.value = com.example.data.local.entities.AssetEntity(
                    assetCode = "SSA-PR-5520",
                    category = "چاپگر",
                    brand = "HP",
                    model = "2035d",
                    status = "در انتظار تعمیر",
                    currentLocationName = "وصول حق بیمه"
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary),
            shape = RoundedCornerShape(24.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 5.dp, pressedElevation = 8.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
                .fillMaxWidth(0.85f)
                .testTag("fab_new_ticket")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "ثبت تیکت تعمیرات جدید",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ModernTicketCardItem(
    ticket: MaintenanceTicketEntity,
    onStatusChange: (String) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showConfirmDelete by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp, pressedElevation = 6.dp),
        border = BorderStroke(1.dp, CardBorderStroke),
        modifier = Modifier.fillMaxWidth().testTag("ticket_card_${ticket.ticketNumber}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Icon + Asset Title + Priority Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (ticket.priority == "فوری" || ticket.priority == "حیاتی") Color(0xFFFEE2E2) else Color(0xFFE2EDFC)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (ticket.assetTitle.contains("چاپگر") || ticket.assetTitle.contains("HP")) Icons.Default.Print else Icons.Default.Build,
                            contentDescription = null,
                            tint = if (ticket.priority == "فوری" || ticket.priority == "حیاتی") Color(0xFFDC2626) else BrandNavyPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = ticket.assetTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "واحد ${ticket.locationName} • ${ticket.assetCode}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                val (badgeBg, badgeText, badgeColor) = when {
                    ticket.status == "تکمیل شده" -> Triple(Color(0xFFECFDF5), "تکمیل‌شده", Color(0xFF047857))
                    ticket.priority == "فوری" || ticket.priority == "حیاتی" -> Triple(Color(0xFFFEE2E2), "فوری", Color(0xFFDC2626))
                    ticket.status == "در حال تعمیر" -> Triple(Color(0xFFE0F2FE), "در حال تعمیر", Color(0xFF0369A1))
                    else -> Triple(Color(0xFFFEF3C7), "در انتظار", Color(0xFFB45309))
                }

                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Issue Description Box
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Text(
                    text = ticket.issueDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }

            // Repair Meta Pill Row
            Surface(
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "نوع: ${ticket.repairType}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(text = "•", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = "محل: ${ticket.repairLocation}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = DateUtils.formatRelativeTime(ticket.sentDate),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            // Action Buttons: Edit, Delete, and Status Changer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                var showStatusMenu by remember { mutableStateOf(false) }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        Button(
                            onClick = { showStatusMenu = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ticket.status == "تکمیل شده") Color(0xFFF1F5F9) else BrandNavyPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (ticket.status == "تکمیل شده") Icons.Default.Visibility else Icons.Default.EditCalendar,
                                    contentDescription = null,
                                    tint = if (ticket.status == "تکمیل شده") MaterialTheme.colorScheme.onSurface else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (ticket.status == "تکمیل شده") "مشاهده اقدامات" else "تغییر وضعیت",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ticket.status == "تکمیل شده") MaterialTheme.colorScheme.onSurface else Color.White
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showStatusMenu,
                            onDismissRequest = { showStatusMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("در انتظار تعمیر") },
                                onClick = {
                                    onStatusChange("در انتظار تعمیر")
                                    showStatusMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("در حال تعمیر") },
                                onClick = {
                                    onStatusChange("در حال تعمیر")
                                    showStatusMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("تکمیل شده و تحویل به واحد") },
                                onClick = {
                                    onStatusChange("تکمیل شده")
                                    showStatusMenu = false
                                }
                            )
                        }
                    }

                    // Edit Button
                    OutlinedButton(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "ویرایش تیکت", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("ویرایش", fontSize = 11.sp)
                    }

                    // Delete Button
                    IconButton(
                        onClick = { showConfirmDelete = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف تیکت",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    color = Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Text(
                        text = "تیکت ${DateUtils.toPersianDigits(ticket.ticketNumber)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandNavyPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("حذف تیکت تعمیراتی", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف تیکت شماره ${ticket.ticketNumber} مربوط به «${ticket.assetTitle}» اطمینان دارید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteClick()
                        showConfirmDelete = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

