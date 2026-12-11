package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "network_nodes",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("branchId"), Index("patchPanel"), Index("nodeCode")]
)
data class NetworkNodes(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val branchId: Long,
    val patchPanel: String,
    val portNumber: Int,
    val nodeCode: String,
    val status: String = "idle",
    val connectedAssetId: Long? = null,
    val connectedDeviceTitle: String = "",
    val hostName: String = "",
    val ipAddress: String = "",
    val secondaryIpAddress: String = "",
    val vlan: String = "",
    val switchPort: String = "",
    val locationOrUser: String = "",
    val rackLocation: String = "رک سوئیچ‌ها",
    val secondaryConnectedAssetId: Long? = null,
    val secondaryConnectedDeviceTitle: String = "",
    val secondaryAssetIpAddress: String = ""
)
