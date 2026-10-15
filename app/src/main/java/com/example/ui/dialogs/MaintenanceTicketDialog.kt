package com.example.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.MaintenanceTicketEntity
import com.example.viewmodel.AppViewModel

@Composable
fun MaintenanceTicketDialog(
    preselectedAsset: AssetEntity? = null,
    existingTicket: MaintenanceTicketEntity? = null,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val allAssets by viewModel.allAssets.collectAsState()

    val isEditing = existingTicket != null

    var selectedAssetId by remember {
        mutableStateOf(existingTicket?.assetId ?: preselectedAsset?.id ?: 0L)
    }
    var currentAsset by remember {
        mutableStateOf(preselectedAsset ?: allAssets.firstOrNull { it.id == selectedAssetId })
    }

    var issueDescription by remember { mutableStateOf(existingTicket?.issueDescription ?: "") }
    var repairType by remember { mutableStateOf(existingTicket?.repairType ?: "سخت‌افزاری") }
    var repairLocation by remember { mutableStateOf(existingTicket?.repairLocation ?: "در شعبه") }
    var priority by remember { mutableStateOf(existingTicket?.priority ?: "عادی") }
    var vendorName by remember { mutableStateOf(existingTicket?.vendorOrServiceCenter ?: "واحد سخت‌افزار شعبه") }
    var ticketStatus by remember { mutableStateOf(existingTicket?.status ?: "در انتظار تعمیر") }
    var solutionNotes by remember { mutableStateOf(existingTicket?.solutionNotes ?: "") }

    var showConfirmDelete by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isEditing) "ویرایش تیکت تعمیرات ${existingTicket?.ticketNumber}" else "ثبت تیکت خرابی و ارجاع به تعمیرات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEditing) "ویرایش جزئیات نقص فنی، اولویت و وضعیت اقدام" else "فرم اعزام دستگاه و ثبت درخواست پشتیبانی فنی",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Asset Selection (only if creating new)
                    if (!isEditing) {
                        Text(text = "انتخاب دستگاه دچار نقص فنی:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        var assetDropdownExpanded by remember { mutableStateOf(false) }

                        Box {
                            OutlinedButton(
                                onClick = { assetDropdownExpanded = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (currentAsset != null) {
                                            "${currentAsset?.brand} ${currentAsset?.model} (${currentAsset?.assetCode})"
                                        } else {
                                            "انتخاب از فهرست اموال شعبه..."
                                        },
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = assetDropdownExpanded,
                                onDismissRequest = { assetDropdownExpanded = false }
                            ) {
                                allAssets.forEach { a ->
                                    DropdownMenuItem(
                                        text = { Text("${a.category}: ${a.brand} ${a.model} - ${a.assetCode} (${a.currentLocationName})") },
                                        onClick = {
                                            selectedAssetId = a.id
                                            currentAsset = a
                                            assetDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // Display fixed asset info when editing
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تجهیز: ${existingTicket?.assetTitle} (${existingTicket?.assetCode})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "واحد: ${existingTicket?.locationName}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }

                    // Priority Selector
                    Text(text = "درجه اولویت و فوریت:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("عادی", "فوری", "حیاتی").forEach { p ->
                            val isSelected = priority == p
                            val btnColor = when (p) {
                                "حیاتی" -> MaterialTheme.colorScheme.error
                                "فوری" -> Color(0xFFD97706)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                onClick = { priority = p },
                                color = if (isSelected) btnColor else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(text = p, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }

                    // Repair Type Selector
                    Text(text = "نوع تعمیرات و سرویس:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("سخت‌افزاری", "نرم‌افزاری", "سرویس دوره‌ای PM", "تعویض قطعه").forEach { rt ->
                            val isSelected = repairType == rt
                            Surface(
                                onClick = { repairType = rt },
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(text = rt, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }

                    // Status Selector (only in edit mode)
                    if (isEditing) {
                        Text(text = "وضعیت تیکت:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("در انتظار تعمیر", "در حال تعمیر", "تکمیل شده").forEach { st ->
                                val isSelected = ticketStatus == st
                                Surface(
                                    onClick = { ticketStatus = st },
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                        Text(text = st, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }

                    // Repair Location Selector
                    Text(text = "محل انجام تعمیرات:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("در شعبه", "خارج شعبه").forEach { rl ->
                            val isSelected = repairLocation == rl
                            Surface(
                                onClick = {
                                    repairLocation = rl
                                    if (vendorName.isBlank() || vendorName == "واحد سخت‌افزار شعبه" || vendorName == "تعمیرگاه مجاز مرکزی طرف قرارداد") {
                                        vendorName = if (rl == "در شعبه") "واحد سخت‌افزار شعبه" else "تعمیرگاه مجاز مرکزی طرف قرارداد"
                                    }
                                },
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(text = rl, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = vendorName,
                        onValueChange = { vendorName = it },
                        label = { Text("تعمیرکار یا پیمانکار طرف قرارداد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Issue Description
                    OutlinedTextField(
                        value = issueDescription,
                        onValueChange = { issueDescription = it },
                        label = { Text("علت و شرح دقیق نقص فنی *") },
                        placeholder = { Text("مثلاً: گیر کردن مکرر کاغذ، سوختن پاور، پرش تصویر...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isEditing) {
                        OutlinedTextField(
                            value = solutionNotes,
                            onValueChange = { solutionNotes = it },
                            label = { Text("اقدامات انجام‌شده / گزارش تکنسین") },
                            placeholder = { Text("شرح قطعات تعویضی و نتیجه تست نهایی") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Actions Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEditing && existingTicket != null) {
                        OutlinedButton(
                            onClick = { showConfirmDelete = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف تیکت", modifier = Modifier.size(18.dp))
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("انصراف")
                    }

                    Button(
                        onClick = {
                            if (issueDescription.isNotBlank()) {
                                if (isEditing && existingTicket != null) {
                                    val updated = existingTicket.copy(
                                        issueDescription = issueDescription.trim(),
                                        repairType = repairType,
                                        repairLocation = repairLocation,
                                        vendorOrServiceCenter = vendorName.trim(),
                                        priority = priority,
                                        status = ticketStatus,
                                        solutionNotes = solutionNotes.trim(),
                                        returnDate = if (ticketStatus == "تکمیل شده") System.currentTimeMillis() else existingTicket.returnDate
                                    )
                                    viewModel.saveTicket(updated)
                                } else {
                                    val asset = currentAsset
                                    if (asset != null) {
                                        val ticket = MaintenanceTicketEntity(
                                            ticketNumber = "#${(4000..4999).random()}",
                                            assetId = asset.id,
                                            assetCode = asset.assetCode,
                                            assetTitle = "${asset.category} ${asset.brand} ${asset.model}",
                                            employeeName = asset.currentEmployeeName.ifBlank { "فاقد تخصیص" },
                                            locationName = asset.currentLocationName,
                                            issueDescription = issueDescription.trim(),
                                            repairType = repairType,
                                            repairLocation = repairLocation,
                                            vendorOrServiceCenter = vendorName.trim(),
                                            priority = priority,
                                            status = "در انتظار تعمیر"
                                        )
                                        viewModel.saveTicket(ticket)
                                    } else {
                                        viewModel.showToast("لطفاً یک دستگاه را انتخاب کنید.")
                                    }
                                }
                            } else {
                                viewModel.showToast("لطفاً شرح نقص فنی را وارد کنید.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isEditing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text(if (isEditing) "ذخیره تغییرات تیکت" else "ثبت و ارجاع تیکت", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showConfirmDelete && existingTicket != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("حذف تیکت تعمیراتی", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف تیکت شماره ${existingTicket.ticketNumber} اطمینان دارید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTicket(existingTicket)
                        showConfirmDelete = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف تیکت")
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
