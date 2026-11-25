package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.MaintenanceTicketEntity
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun MaintenanceScreen(
    viewModel: AppViewModel,
    isTablet: Boolean = false
) {
    val allTickets by viewModel.allTickets.collectAsState()
    val openCount by viewModel.openTicketCount.collectAsState()
    val resolvedCount by viewModel.resolvedTicketCount.collectAsState()

    var selectedFilter by remember { mutableStateOf("باز") }
    var searchQuery by remember { mutableStateOf("") }

    val displayedTickets = remember(allTickets, selectedFilter, searchQuery) {
        allTickets.filter { ticket ->
            val matchesStatus = when (selectedFilter) {
                "باز" -> ticket.status != "تکمیل شده"
                "انجام شده" -> ticket.status == "تکمیل شده"
                "فوری" -> (ticket.priority == "فوری" || ticket.priority == "حیاتی") && ticket.status != "تکمیل شده"
                else -> true
            }
            val q = searchQuery.trim()
            val matchesSearch = if (q.isEmpty()) true else {
                ticket.ticketNumber.contains(q, ignoreCase = true) ||
                    ticket.assetCode.contains(q, ignoreCase = true) ||
                    ticket.assetTitle.contains(q, ignoreCase = true) ||
                    ticket.issueDescription.contains(q, ignoreCase = true) ||
                    ticket.employeeName.contains(q, ignoreCase = true) ||
                    ticket.locationName.contains(q, ignoreCase = true)
            }
            matchesStatus && matchesSearch
        }
    }

    val totalRepairCost = remember(allTickets) { allTickets.sumOf { it.costAmount } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.showNewTicketPickerDialog.value = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "ثبت تیکت خرابی") },
                text = { Text("ثبت خرابی") },
                containerColor = BrandNavyPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_ticket")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("maintenance_screen")
        ) {
            // Top Summary & Filters
            Surface(
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isTablet) 24.dp else 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TicketMiniStat(
                            label = "تیکت باز",
                            value = DateUtils.formatNumber(openCount),
                            color = StatusWarning,
                            bg = StatusWarningContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TicketMiniStat(
                            label = "تعمیر شده",
                            value = DateUtils.formatNumber(resolvedCount),
                            color = StatusSuccess,
                            bg = StatusSuccessContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TicketMiniStat(
                            label = "هزینه کل",
                            value = if (totalRepairCost > 0) DateUtils.formatCurrency(totalRepairCost) else "۰ تومان",
                            color = BrandNavyPrimary,
                            bg = LightSurfaceContainer,
                            modifier = Modifier.weight(1.3f)
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("جستجو شماره تیکت، کد اموال، شرح ایراد...", style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf(
                            "باز" to openCount,
                            "فوری" to allTickets.count { (it.priority == "فوری" || it.priority == "حیاتی") && it.status != "تکمیل شده" },
                            "انجام شده" to resolvedCount,
                            "همه" to allTickets.size
                        )
                        items(filters) { (label, count) ->
                            FilterChip(
                                selected = selectedFilter == label,
                                onClick = { selectedFilter = label },
                                label = { Text("$label (${DateUtils.formatNumber(count)})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandNavyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            if (displayedTickets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = StatusSuccess,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = if (allTickets.isEmpty()) "هیچ تیکت خرابی در این شعبه ثبت نشده است" else "موردی در این بخش وجود ندارد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "برای ثبت خرابی جدید یا سرویس دوره‌ای PM از دکمه «ثبت خرابی» استفاده کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LightOnSurfaceVariant
                        )
                    }
                }
            } else if (isTablet) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 350.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 88.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(displayedTickets, key = { it.id }) { ticket ->
                        MaintenanceTicketCard(
                            ticket = ticket,
                            onEdit = { viewModel.showEditTicketDialog.value = ticket },
                            onAdvanceStatus = { nextStatus -> viewModel.updateTicketStatus(ticket, nextStatus) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayedTickets, key = { it.id }) { ticket ->
                        MaintenanceTicketCard(
                            ticket = ticket,
                            onEdit = { viewModel.showEditTicketDialog.value = ticket },
                            onAdvanceStatus = { nextStatus -> viewModel.updateTicketStatus(ticket, nextStatus) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketMiniStat(
    label: String,
    value: String,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LightOnSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MaintenanceTicketCard(
    ticket: MaintenanceTicketEntity,
    onEdit: () -> Unit,
    onAdvanceStatus: (String) -> Unit
) {
    val (statusColor, statusBg) = when (ticket.status) {
        "تکمیل شده" -> StatusSuccess to StatusSuccessContainer
        "در حال تعمیر" -> StatusInfo to StatusInfoContainer
        "ارسال به بیرون" -> AccentPurple to Color(0xFFF3E8FF)
        else -> StatusWarning to StatusWarningContainer
    }

    val priorityColor = when (ticket.priority) {
        "حیاتی" -> StatusError
        "فوری" -> StatusWarning
        else -> LightOnSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
            .testTag("ticket_card_${ticket.ticketNumber}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ticket.ticketNumber,
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = priorityColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = ticket.priority,
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg
                ) {
                    Text(
                        text = ticket.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${ticket.assetTitle} | ${ticket.assetCode}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ticket.issueDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${ticket.locationName} | ${ticket.repairType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = DateUtils.formatShamsiDate(ticket.sentDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (ticket.costAmount > 0 || ticket.vendorOrServiceCenter.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (ticket.vendorOrServiceCenter.isNotBlank()) {
                        Text(
                            text = "مرکز سرویس: ${ticket.vendorOrServiceCenter}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ticket.costAmount > 0) {
                        Text(
                            text = DateUtils.formatCurrency(ticket.costAmount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealSecondary
                        )
                    }
                }
            }

            // 1-Tap Quick Status Progression Buttons
            if (ticket.status != "تکمیل شده") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (ticket.status == "در انتظار تعمیر") {
                        OutlinedButton(
                            onClick = { onAdvanceStatus("در حال تعمیر") },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("شروع تعمیر", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = { onAdvanceStatus("تکمیل شده") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تکمیل و تحویل", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
