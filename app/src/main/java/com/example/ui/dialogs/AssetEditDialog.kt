package com.example.ui.dialogs

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entities.AssetEntity
import com.example.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetEditDialog(
    initialAsset: AssetEntity,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val employees by viewModel.allEmployees.collectAsState()
    val locations by viewModel.allLocations.collectAsState()

    var assetCode by remember { mutableStateOf(initialAsset.assetCode) }
    var category by remember { mutableStateOf(initialAsset.category) }
    var computerType by remember { mutableStateOf(if (initialAsset.computerType.isNotBlank()) initialAsset.computerType else "کیس") }
    var brand by remember { mutableStateOf(initialAsset.brand) }
    var model by remember { mutableStateOf(initialAsset.model) }
    var screenSize by remember { mutableStateOf(initialAsset.screenSize) }
    var cpuType by remember { mutableStateOf(if (initialAsset.cpuType.isNotBlank()) initialAsset.cpuType else "Core i5") }
    var cpuSeries by remember { mutableStateOf(if (initialAsset.cpuSeries.isNotBlank()) initialAsset.cpuSeries else "12400") }
    var ramSize by remember { mutableStateOf(if (initialAsset.ramSize.isNotBlank()) initialAsset.ramSize else "16 گیگابایت") }
    var storageDetails by remember { mutableStateOf(initialAsset.storageDetails) }
    var serialNumber by remember { mutableStateOf(initialAsset.serialNumber) }
    var networkNode by remember { mutableStateOf(initialAsset.networkNode) }
    var ipBranch1 by remember { mutableStateOf(initialAsset.ipBranch1) }
    var ipBranch2 by remember { mutableStateOf(initialAsset.ipBranch2) }
    var status by remember { mutableStateOf(initialAsset.status) }
    var selectedEmployeeId by remember { mutableStateOf(initialAsset.currentEmployeeId) }
    var selectedLocationName by remember { mutableStateOf(initialAsset.currentLocationName) }
    var notes by remember { mutableStateOf(initialAsset.notes) }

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
                    Text(
                        text = if (initialAsset.id == 0L) "ثبت دارایی جدید" else "ویرایش مشخصات دارایی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن")
                    }
                }

                Divider(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Category Selection Pills
                    Text(text = "نوع تجهیز (دسته‌بندی):", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("مانیتور", "کامپیوتر", "چاپگر", "اسکنر", "تلفن", "تبلت", "سوئیچ", "سایر").forEach { cat ->
                            val isSelected = category == cat
                            Surface(
                                onClick = {
                                    category = cat
                                    // Set default brand based on category
                                    when (cat) {
                                        "مانیتور" -> { brand = "سامسونگ"; screenSize = "24 اینچ" }
                                        "کامپیوتر" -> { brand = "Master Tech"; model = "MP600" }
                                        "چاپگر" -> { brand = "HP"; model = "2035d" }
                                        "اسکنر" -> { brand = "Kodak"; model = "i2600" }
                                        "تلفن" -> { brand = "Yealink"; model = "T27G" }
                                        "تبلت" -> { brand = "Samsung"; model = "Galaxy Tab A8" }
                                    }
                                },
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Asset Code & Serial Number
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = assetCode,
                            onValueChange = { assetCode = it },
                            label = { Text("کد اموال *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = serialNumber,
                            onValueChange = { serialNumber = it },
                            label = { Text("شماره سریال S/N") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // If Category is Computer -> Choose Mini PC vs Case
                    if (category == "کامپیوتر") {
                        Text(text = "نوع سیستم کامپیوتر:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("کیس", "مینی پی سی").forEach { cType ->
                                val isSelected = computerType == cType
                                Surface(
                                    onClick = { computerType = cType },
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(text = cType, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    // Brand Selection
                    Text(text = "نام برند:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    val brandOptions = when (category) {
                        "مانیتور" -> listOf("سامسونگ", "ال جی", "MSI", "Univo", "X.Vision")
                        "کامپیوتر" -> if (computerType == "مینی پی سی") listOf("Master Tech", "Univo", "ThinAva", "Htaron", "SimAva") else listOf("Master Tech", "Green", "HP", "Lenovo")
                        "چاپگر" -> listOf("HP", "Gplus", "G&B")
                        "اسکنر" -> listOf("Kodak", "Avision", "Fujitsu")
                        "تلفن" -> listOf("Yealink", "Fanvil", "Cisco")
                        "تبلت" -> listOf("Samsung", "Lenovo")
                        else -> listOf("متفرقه")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        brandOptions.forEach { b ->
                            val isSelected = brand == b
                            Surface(
                                onClick = { brand = b },
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = b, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("برند دلخواه (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Model Selection
                    val modelOptions = when (category) {
                        "چاپگر" -> if (brand == "HP") listOf("2014", "2015d", "2035d", "2055d", "400dn", "402dn", "501dn") else listOf("1402dn")
                        "اسکنر" -> listOf("i2600", "AV186+")
                        "تلفن" -> listOf("T21P E2", "T27G", "X3SP", "X4U")
                        "کامپیوتر" -> if (computerType == "مینی پی سی") listOf("MP500", "MP600", "V200") else listOf("MP600", "Avan 700", "G5")
                        else -> emptyList()
                    }
                    if (modelOptions.isNotEmpty()) {
                        Text(text = "مدل‌های پرکاربرد:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            modelOptions.forEach { m ->
                                val isSelected = model == m
                                Surface(
                                    onClick = { model = m },
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(text = m, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("مدل دستگاه *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Monitor Screen Size
                    if (category == "مانیتور") {
                        Text(text = "سایز صفحه نمایش (اینچ):", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("17 اینچ", "19 اینچ", "20 اینچ", "22 اینچ", "24 اینچ").forEach { s ->
                                val isSelected = screenSize == s
                                Surface(
                                    onClick = { screenSize = s },
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                        Text(text = s, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Case Specs (CPU Type, CPU Series, RAM, Storage)
                    if (category == "کامپیوتر" && computerType == "کیس") {
                        Text(text = "مشخصات پردازنده و رم:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Pentium", "Celeron", "Core i3", "Core i5", "Core i7").forEach { cpu ->
                                val isSelected = cpuType == cpu
                                Surface(
                                    onClick = { cpuType = cpu },
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                        Text(text = cpu, fontSize = 10.sp)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = cpuSeries,
                                onValueChange = { cpuSeries = it },
                                label = { Text("سری پردازنده (مثلاً 12400)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ramSize,
                                onValueChange = { ramSize = it },
                                label = { Text("میزان رم (مثلاً 16GB)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = storageDetails,
                            onValueChange = { storageDetails = it },
                            label = { Text("هارد / حافظه (مثلاً 512GB SSD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Network Node & Static IP (Required for Computers & Network Printers)
                    if (category == "کامپیوتر" || category == "چاپگر") {
                        Text(text = "تنظیمات شبکه و نود:", fontSize = 12.sp, fontWeight = FontWeight.Bold)

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = networkNode,
                                onValueChange = { networkNode = it.uppercase() },
                                label = { Text("نود شبکه (مثلاً B12, A04)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ipBranch1,
                                onValueChange = { ipBranch1 = it },
                                label = { Text("IP استاتیک شعبه ۱") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = ipBranch2,
                            onValueChange = { ipBranch2 = it },
                            label = { Text("IP استاتیک شعبه ۲ (مثلاً 172.31.14.60)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Assignment to Employee & Location
                    Text(text = "تخصیص به کارمند و محل استقرار:", fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    // Employee Dropdown
                    var empExpanded by remember { mutableStateOf(false) }
                    val currentEmployee = employees.find { it.id == selectedEmployeeId }

                    Box {
                        OutlinedButton(
                            onClick = { empExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentEmployee?.let { "${it.fullName} (کد پرسنلی: ${it.personnelNumber})" } ?: "تحویل به هیچ کارمندی داده نشده (در انبار)",
                                    fontSize = 12.sp
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = empExpanded,
                            onDismissRequest = { empExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("فاقد تحویل‌گیرنده (موجود در انبار)") },
                                onClick = {
                                    selectedEmployeeId = null
                                    status = "موجود در انبار"
                                    empExpanded = false
                                }
                            )
                            employees.forEach { emp ->
                                DropdownMenuItem(
                                    text = { Text("${emp.fullName} • واحد ${emp.defaultLocation}") },
                                    onClick = {
                                        selectedEmployeeId = emp.id
                                        selectedLocationName = emp.defaultLocation
                                        status = "فعال - تحویل"
                                        empExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Location Dropdown
                    var locExpanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(
                            onClick = { locExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "محل استقرار: $selectedLocationName",
                                    fontSize = 12.sp
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = locExpanded,
                            onDismissRequest = { locExpanded = false }
                        ) {
                            locations.forEach { loc ->
                                DropdownMenuItem(
                                    text = { Text("${loc.name} (${loc.floor})") },
                                    onClick = {
                                        selectedLocationName = loc.name
                                        locExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("توضیحات و یادداشت تکنسین") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Footer Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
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
                            if (assetCode.isNotBlank() && model.isNotBlank()) {
                                val empName = employees.find { it.id == selectedEmployeeId }?.fullName ?: ""
                                val updated = initialAsset.copy(
                                    assetCode = assetCode.trim(),
                                    category = category,
                                    computerType = if (category == "کامپیوتر") computerType else "",
                                    brand = brand.trim(),
                                    model = model.trim(),
                                    screenSize = if (category == "مانیتور") screenSize else "",
                                    cpuType = if (category == "کامپیوتر" && computerType == "کیس") cpuType else "",
                                    cpuSeries = if (category == "کامپیوتر" && computerType == "کیس") cpuSeries.trim() else "",
                                    ramSize = if (category == "کامپیوتر" && computerType == "کیس") ramSize.trim() else "",
                                    storageDetails = storageDetails.trim(),
                                    serialNumber = serialNumber.trim(),
                                    networkNode = networkNode.trim(),
                                    ipBranch1 = ipBranch1.trim(),
                                    ipBranch2 = ipBranch2.trim(),
                                    isNetworkEnabled = ipBranch1.isNotBlank() || networkNode.isNotBlank(),
                                    status = status,
                                    currentEmployeeId = selectedEmployeeId,
                                    currentEmployeeName = empName,
                                    currentLocationName = selectedLocationName,
                                    notes = notes.trim()
                                )
                                viewModel.saveAsset(updated)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره مشخصات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
