package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "maintenance_logs",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("branchId"), Index("assetId"), Index("ticketId")]
)
data class MaintenanceLogs(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchId: Long,
    val assetId: Long = 0L,
    val assetCode: String = "",
    val ticketId: Long? = null,
    val ticketNumber: String = "",
    val actionTitle: String,
    val statusSnapshot: String = "",
    val technicianName: String = "",
    val partsUsed: String = "",
    val costAmount: Long = 0L,
    val notes: String = "",
    val loggedAt: Long = System.currentTimeMillis()
)
