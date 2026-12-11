package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing IT Assets managed per Social Security branch.
 * Supports full hardware specifications including dedicated Motherboard & Case Name for PC Cases.
 */
@Entity(
    tableName = "assets",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["branchId"]),
        Index(value = ["branchId", "assetCode"])
    ]
)
data class Assets(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val branchId: Long = 0,
    val assetCode: String,
    val hasAssetTag: Boolean = true,
    val category: String,                  // کامپیوتر، مانیتور، چاپگر، اسکنر، فکس، تلفن، موبایل و تبلت، ذخیره‌ساز، نظارتی، شبکه، یو‌پی‌اس
    val computerType: String = "",         // کیس، مینی‌کیس، آل‌این‌وان، تین‌کلاینت، لپ‌تاپ، سرور، VoIP، آنالوگ باسیم...
    val brand: String,
    val model: String = "",
    val screenSize: String = "",
    val cpuType: String = "",
    val cpuSeries: String = "",
    val ramSize: String = "",
    val storageDetails: String = "",
    val motherboard: String = "",          // مادربورد (مخصوص کیس)
    val caseName: String = "",             // برند کیس (مخصوص کیس)
    val powerRating: String = "",          // توان یو‌پی‌اس (1KVA, 2KVA, ...)
    val serialNumber: String = "",
    val networkNode: String = "",
    val ipMode: String = "STATIC",         // "STATIC" یا "DHCP"
    val hostName: String = "",             // نام سیستم در شبکه / دامنه (مثلاً WS-2980285873)
    val ipAddress: String = "",
    val secondaryIpAddress: String = "",
    val macAddress: String = "",
    val voipExtension: String = "",
    val isNetworkEnabled: Boolean = false,
    val status: String,                    // فعال - تحویل، موجود در انبار، در انتظار تعمیر، در حال تعمیر، اسقاطی
    val currentEmployeeId: Long? = null,
    val currentEmployeeName: String = "",
    val currentLocationName: String = "",
    val assignedDate: Long = System.currentTimeMillis(),
    val lastMaintenanceDate: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val notes: String = ""
)
