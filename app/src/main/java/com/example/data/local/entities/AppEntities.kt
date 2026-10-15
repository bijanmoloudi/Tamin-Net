package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fullName: String,
    val personnelNumber: String,
    val nationalCode: String,
    val defaultLocation: String,
    val roleTitle: String = "کارشناس اداری",
    val phoneNumber: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val floor: String = "همکف",
    val building: String = "ساختمان مرکزی",
    val isStorage: Boolean = false,
    val isDefault: Boolean = false
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val assetCode: String, // کد اموال، مثلاً SSA-PC-8841 یا 6810/1025
    val category: String, // مانیتور, کامپیوتر, چاپگر, اسکنر, تلفن, تبلت, سوئیچ, سایر
    val computerType: String = "", // کیس یا مینی پی سی
    val brand: String,
    val model: String,
    val screenSize: String = "", // برای مانیتور: 17, 19, 20, 22, 24
    val cpuType: String = "", // برای کیس: Pentium, Celeron, Core i3, Core i5, Core i7
    val cpuSeries: String = "", // مثلا 12400, 10100, G6400
    val ramSize: String = "", // 4, 8, 16, 32
    val storageDetails: String = "", // 256GB SSD, 1TB HDD
    val serialNumber: String = "",
    val networkNode: String = "", // مثلاً B12, A04
    val ipBranch1: String = "", // 172.31.11.24
    val ipBranch2: String = "", // 172.31.14.60
    val isNetworkEnabled: Boolean = false,
    val status: String, // فعال - تحویل, موجود در انبار, در انتظار تعمیر, در حال تعمیر, اسقاط
    val currentEmployeeId: Long? = null,
    val currentEmployeeName: String = "",
    val currentLocationName: String,
    val assignedDate: Long = System.currentTimeMillis(),
    val notes: String = "",
    val lastMaintenanceDate: Long? = null
)

@Entity(tableName = "asset_transfers")
data class AssetTransferLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val assetId: Long,
    val assetCode: String,
    val fromEmployeeId: Long? = null,
    val fromEmployeeName: String? = null,
    val toEmployeeId: Long? = null,
    val toEmployeeName: String? = null,
    val fromLocation: String,
    val toLocation: String,
    val transferDate: Long = System.currentTimeMillis(),
    val transferReason: String = "تخصیص اولیه",
    val documentNumber: String = ""
)

@Entity(tableName = "maintenance_tickets")
data class MaintenanceTicketEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ticketNumber: String, // #4180
    val assetId: Long,
    val assetCode: String,
    val assetTitle: String,
    val employeeName: String,
    val locationName: String,
    val issueDescription: String,
    val repairType: String, // سخت‌افزاری, نرم‌افزاری, سرویس دوره‌ای PM, تعویض قطعه
    val repairLocation: String, // در شعبه, خارج شعبه
    val vendorOrServiceCenter: String = "",
    val priority: String = "عادی", // عادی, فوری, حیاتی
    val status: String, // در انتظار تعمیر, در حال تعمیر, تکمیل شده
    val sentDate: Long = System.currentTimeMillis(),
    val returnDate: Long? = null,
    val costAmount: Long = 0,
    val solutionNotes: String = ""
)

@Entity(tableName = "network_nodes")
data class NetworkNodeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val patchPanel: String, // A, B, C, D, E, F
    val portNumber: Int, // 1 to 24
    val nodeCode: String, // B12
    val status: String, // active (متصل و فعال), idle (آزاد), reserved (رزرو/بررسی)
    val connectedAssetId: Long? = null,
    val connectedDeviceTitle: String = "",
    val ipAddress: String = "",
    val locationOrUser: String = "",
    val rackLocation: String = "رک اصلی طبقه همکف"
)

@Entity(tableName = "config_options")
data class ConfigOptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String, // BRAND, MODEL, MONITOR_SIZE, CPU_TYPE, CPU_SERIES, RAM_SIZE
    val itemGroup: String, // MONITOR, COMPUTER, PRINTER, SCANNER, PHONE, TABLET, GENERAL
    val optionValue: String
)
