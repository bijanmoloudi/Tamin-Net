package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "branches")
data class BranchEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchCode: String,
    val branchName: String,
    val province: String = "یزد",
    val city: String = "",
    val orgTitle: String = "سازمان تأمین اجتماعی",
    val itOfficerName: String = "",
    val subnetPrefix: String = "172.31.",
    val secondarySubnetPrefix: String = "",
    val secondaryBranchCode: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "employees",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("branchId")]
)
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchId: Long,
    val fullName: String,
    val personnelNumber: String,
    val nationalCode: String = "",
    val defaultLocation: String,
    val roleTitle: String = "کارشناس اداری",
    val phoneNumber: String = "",
    val extensionNumber: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "locations",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("branchId")]
)
data class LocationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchId: Long,
    val name: String,
    val floor: String = "همکف",
    val building: String = "ساختمان مرکزی",
    val roomCode: String = "",
    val isStorage: Boolean = false,
    val isDefault: Boolean = false,
    val locationType: String = "personnel" // "personnel" (واحد پرسنلی) | "technical" (اتاق فنی) | "storage" (انبار)
)

typealias AssetEntity = Assets
typealias NetworkNodeEntity = NetworkNodes

@Entity(
    tableName = "asset_transfers",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("branchId"), Index("assetId")]
)
data class AssetTransferLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchId: Long,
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

@Entity(
    tableName = "maintenance_tickets",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("branchId"), Index("assetId")]
)
data class MaintenanceTicketEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchId: Long,
    val ticketNumber: String,
    val assetId: Long,
    val assetCode: String,
    val assetTitle: String,
    val employeeName: String,
    val locationName: String,
    val issueDescription: String,
    val repairType: String,
    val repairLocation: String,
    val vendorOrServiceCenter: String = "",
    val priority: String = "عادی",
    val status: String,
    val sentDate: Long = System.currentTimeMillis(),
    val returnDate: Long? = null,
    val costAmount: Long = 0,
    val solutionNotes: String = ""
)

@Entity(
    tableName = "consumables",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("branchId"), Index("serialNumber")]
)
data class ConsumableEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchId: Long,
    val name: String,
    val category: String,
    val compatibleModel: String = "",
    val quantity: Int = 1,
    val minThreshold: Int = 1,
    val unit: String = "عدد",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    // v7: Serial-tracked consumables inventory fields
    val serialNumber: String = "",
    val brand: String = "",
    val model: String = "",
    val connectionType: String = "",
    val status: String = "موجود در انبار",
    val currentEmployeeId: Long? = null,
    val currentEmployeeName: String = "",
    val currentLocationName: String = "",
    val currentAssetCode: String = "",
    val currentAssetTitle: String = ""
)

@Entity(
    tableName = "consumable_issues",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("branchId"),
        Index("consumableId"),
        Index("employeeId"),
        Index("issuedAt"),
        Index("serialNumber")
    ]
)
data class ConsumableIssueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchId: Long,
    val consumableId: Long = 0,
    val consumableName: String,
    val category: String = "",
    val unit: String = "عدد",
    val quantity: Int = 1,
    val employeeId: Long? = null,
    val employeeName: String,
    val locationName: String = "",
    val assetId: Long? = null,
    val assetCode: String = "",
    val assetTitle: String = "",
    val issuedAt: Long = System.currentTimeMillis(),
    val notes: String = "",
    // v7: Serial movement timeline fields
    val serialNumber: String = "",
    val actionType: String = "تحویل به همکار",
    val fromEmployeeName: String = ""
)

@Entity(
    tableName = "config_options",
    indices = [
        Index(value = ["category", "itemGroup", "optionValue"], unique = true)
    ]
)
data class ConfigOptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String,
    val itemGroup: String,
    val optionValue: String
)
