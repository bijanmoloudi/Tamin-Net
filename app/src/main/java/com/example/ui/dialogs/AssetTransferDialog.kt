package com.example.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entities.AssetEntity
import com.example.ui.theme.BrandTealSecondary
import com.example.viewmodel.AppViewModel

@Composable
fun AssetTransferDialog(
    asset: AssetEntity,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val employees by viewModel.allEmployees.collectAsState()
    val locations by viewModel.allLocations.collectAsState()

    var selectedEmployeeId by remember { mutableStateOf<Long?>(null) }
    var selectedLocationName by remember { mutableStateOf(asset.currentLocationName) }
    var transferReason by remember { mutableStateOf("جابجایی پرسنل و تغییر اتاق") }
    var documentNumber by remember { mutableStateOf("TRF-${System.currentTimeMillis() % 10000}") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "انتقال و چرخش اموال",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "دستگاه: ${asset.brand} ${asset.model} (${asset.assetCode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن")
                    }
                }

                Divider(color = MaterialTheme.colorScheme.surfaceContainer)

                // Current Owner & Location Status
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "تحویل‌گیرنده فعلی: ${asset.currentEmployeeName.ifBlank { "موجود در انبار" }}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "محل استقرار فعلی: واحد ${asset.currentLocationName}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                // Select Target Employee
                Text(text = "تحویل‌گیرنده جدید:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                var empDropdownExpanded by remember { mutableStateOf(false) }
                val targetEmployee = employees.find { it.id == selectedEmployeeId }

                Box {
                    OutlinedButton(
                        onClick = { empDropdownExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = targetEmployee?.let { "${it.fullName} (کد: ${it.personnelNumber})" } ?: "ارسال به انبار (سلب مالکیت)",
                                fontSize = 12.sp
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = empDropdownExpanded,
                        onDismissRequest = { empDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("ارسال به انبار خدمات (فاقد تحویل‌گیرنده شخص)") },
                            onClick = {
                                selectedEmployeeId = null
                                selectedLocationName = "انبار خدمات"
                                empDropdownExpanded = false
                            }
                        )
                        employees.forEach { emp ->
                            DropdownMenuItem(
                                text = { Text("${emp.fullName} • واحد ${emp.defaultLocation}") },
                                onClick = {
                                    selectedEmployeeId = emp.id
                                    selectedLocationName = emp.defaultLocation
                                    empDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Select Target Location
                Text(text = "محل استقرار جدید:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                var locDropdownExpanded by remember { mutableStateOf(false) }

                Box {
                    OutlinedButton(
                        onClick = { locDropdownExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "محل جدید: $selectedLocationName",
                                fontSize = 12.sp
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = locDropdownExpanded,
                        onDismissRequest = { locDropdownExpanded = false }
                    ) {
                        locations.forEach { loc ->
                            DropdownMenuItem(
                                text = { Text("${loc.name} (${loc.floor})") },
                                onClick = {
                                    selectedLocationName = loc.name
                                    locDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Transfer Reason
                Text(text = "علت انتقال:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("تغییر پست سازمانی", "نیاز فوری واحد", "ارجاع به انبار", "جابجایی فیزیکی").forEach { r ->
                        val isSelected = transferReason == r
                        Surface(
                            onClick = { transferReason = r },
                            color = if (isSelected) BrandTealSecondary else MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = if (isSelected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = r, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = transferReason,
                    onValueChange = { transferReason = it },
                    label = { Text("علت یا شرح انتقال") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = documentNumber,
                    onValueChange = { documentNumber = it },
                    label = { Text("شماره صورتجلسه / سند تحویل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("انصراف")
                    }

                    Button(
                        onClick = {
                            val newEmpName = targetEmployee?.fullName ?: ""
                            viewModel.transferAsset(
                                asset = asset,
                                newEmployeeId = selectedEmployeeId,
                                newEmployeeName = newEmpName,
                                newLocation = selectedLocationName,
                                reason = transferReason,
                                docNum = documentNumber
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ثبت انتقال قطعی", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
