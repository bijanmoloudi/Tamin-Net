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
import com.example.data.local.entities.EmployeeEntity
import com.example.viewmodel.AppViewModel

@Composable
fun EmployeeDialog(
    initialEmployee: EmployeeEntity,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val locations by viewModel.allLocations.collectAsState()

    var fullName by remember { mutableStateOf(initialEmployee.fullName) }
    var personnelNumber by remember { mutableStateOf(initialEmployee.personnelNumber) }
    var nationalCode by remember { mutableStateOf(initialEmployee.nationalCode) }
    var defaultLocation by remember { mutableStateOf(initialEmployee.defaultLocation) }
    var roleTitle by remember { mutableStateOf(initialEmployee.roleTitle) }
    var phoneNumber by remember { mutableStateOf(initialEmployee.phoneNumber) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.95f)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialEmployee.id == 0L) "تعریف کارمند جدید" else "ویرایش مشخصات کارمند",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن")
                    }
                }

                Divider(color = MaterialTheme.colorScheme.surfaceContainer)

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("نام و نام خانوادگی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = personnelNumber,
                    onValueChange = { personnelNumber = it },
                    label = { Text("شماره پرسنلی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nationalCode,
                    onValueChange = { nationalCode = it },
                    label = { Text("کد ملی ۱۰ رقمی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    label = { Text("سمت و عنوان شغلی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Location Picker
                Text(text = "واحد / محل خدمت پیش‌فرض:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                            Text(text = defaultLocation.ifBlank { "انتخاب واحد سازمانی..." }, fontSize = 12.sp)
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
                                    defaultLocation = loc.name
                                    locDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("شماره تماس همراه / داخلی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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
                            if (fullName.isNotBlank() && personnelNumber.isNotBlank() && nationalCode.isNotBlank()) {
                                viewModel.saveEmployee(
                                    initialEmployee.copy(
                                        fullName = fullName.trim(),
                                        personnelNumber = personnelNumber.trim(),
                                        nationalCode = nationalCode.trim(),
                                        defaultLocation = defaultLocation.trim(),
                                        roleTitle = roleTitle.trim(),
                                        phoneNumber = phoneNumber.trim()
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره کارمند", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
