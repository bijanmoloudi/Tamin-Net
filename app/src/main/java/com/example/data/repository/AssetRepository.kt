package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.entities.*
import kotlinx.coroutines.flow.Flow

class AssetRepository(private val db: AppDatabase) {
    // Assets
    val allAssets: Flow<List<AssetEntity>> = db.assetDao().getAllAssets()
    val totalAssetCount: Flow<Int> = db.assetDao().getTotalAssetCount()
    val assignedAssetCount: Flow<Int> = db.assetDao().getAssignedAssetCount()
    val storageAssetCount: Flow<Int> = db.assetDao().getStorageAssetCount()
    val repairOrScrapCount: Flow<Int> = db.assetDao().getRepairOrScrapAssetCount()

    fun getAssetsByCategory(category: String): Flow<List<AssetEntity>> =
        db.assetDao().getAssetsByCategory(category)

    fun getAssetsByStatus(status: String): Flow<List<AssetEntity>> =
        db.assetDao().getAssetsByStatus(status)

    fun getAssetsByEmployee(employeeId: Long): Flow<List<AssetEntity>> =
        db.assetDao().getAssetsByEmployee(employeeId)

    suspend fun getAssetById(id: Long): AssetEntity? = db.assetDao().getAssetById(id)

    suspend fun insertAsset(asset: AssetEntity): Long {
        val id = db.assetDao().insertAsset(asset)
        // Log initial registration/allocation
        db.transferDao().insertTransferLog(
            AssetTransferLogEntity(
                assetId = id,
                assetCode = asset.assetCode,
                fromLocation = "ثبت اولیه در سامانه",
                toLocation = asset.currentLocationName,
                toEmployeeId = asset.currentEmployeeId,
                toEmployeeName = asset.currentEmployeeName.ifBlank { null },
                transferReason = "ثبت دارایی جدید در پایگاه داده",
                documentNumber = "REG-${System.currentTimeMillis() % 10000}"
            )
        )
        return id
    }

    suspend fun updateAsset(asset: AssetEntity) = db.assetDao().updateAsset(asset)

    suspend fun deleteAsset(asset: AssetEntity) = db.assetDao().deleteAsset(asset)

    suspend fun transferAsset(
        asset: AssetEntity,
        newEmployeeId: Long?,
        newEmployeeName: String,
        newLocation: String,
        transferReason: String,
        docNumber: String
    ) {
        val oldEmployeeId = asset.currentEmployeeId
        val oldEmployeeName = asset.currentEmployeeName
        val oldLocation = asset.currentLocationName

        val updatedAsset = asset.copy(
            currentEmployeeId = newEmployeeId,
            currentEmployeeName = newEmployeeName,
            currentLocationName = newLocation,
            status = if (newEmployeeId != null) "فعال - تحویل" else "موجود در انبار",
            assignedDate = System.currentTimeMillis()
        )
        db.assetDao().updateAsset(updatedAsset)

        db.transferDao().insertTransferLog(
            AssetTransferLogEntity(
                assetId = asset.id,
                assetCode = asset.assetCode,
                fromEmployeeId = oldEmployeeId,
                fromEmployeeName = oldEmployeeName.ifBlank { "فاقد تحویل‌گیرنده" },
                toEmployeeId = newEmployeeId,
                toEmployeeName = newEmployeeName.ifBlank { "فاقد تحویل‌گیرنده" },
                fromLocation = oldLocation,
                toLocation = newLocation,
                transferReason = transferReason,
                documentNumber = docNumber
            )
        )
    }

    // Transfers Log
    fun getLogsForAsset(assetId: Long): Flow<List<AssetTransferLogEntity>> =
        db.transferDao().getLogsForAsset(assetId)

    val recentTransferLogs: Flow<List<AssetTransferLogEntity>> =
        db.transferDao().getRecentTransferLogs()

    // Employees
    val allEmployees: Flow<List<EmployeeEntity>> = db.employeeDao().getAllEmployees()
    val employeeCount: Flow<Int> = db.employeeDao().getEmployeeCount()

    suspend fun insertEmployee(employee: EmployeeEntity): Long =
        db.employeeDao().insertEmployee(employee)

    suspend fun updateEmployee(employee: EmployeeEntity) =
        db.employeeDao().updateEmployee(employee)

    suspend fun deleteEmployee(employee: EmployeeEntity) =
        db.employeeDao().deleteEmployee(employee)

    // Locations
    val allLocations: Flow<List<LocationEntity>> = db.locationDao().getAllLocations()

    suspend fun insertLocation(location: LocationEntity): Long =
        db.locationDao().insertLocation(location)

    suspend fun deleteLocation(location: LocationEntity) =
        db.locationDao().deleteLocation(location)

    // Maintenance Tickets
    val allTickets: Flow<List<MaintenanceTicketEntity>> = db.maintenanceDao().getAllTickets()
    val openTickets: Flow<List<MaintenanceTicketEntity>> = db.maintenanceDao().getOpenTickets()
    val openTicketCount: Flow<Int> = db.maintenanceDao().getOpenTicketCount()
    val resolvedTicketCount: Flow<Int> = db.maintenanceDao().getResolvedTicketCount()

    fun getTicketsForAsset(assetId: Long): Flow<List<MaintenanceTicketEntity>> =
        db.maintenanceDao().getTicketsForAsset(assetId)

    suspend fun insertTicket(ticket: MaintenanceTicketEntity): Long {
        val id = db.maintenanceDao().insertTicket(ticket)
        // Automatically reflect ticket status on asset
        val asset = db.assetDao().getAssetById(ticket.assetId)
        if (asset != null) {
            db.assetDao().updateAsset(asset.copy(status = "در انتظار تعمیر"))
        }
        return id
    }

    suspend fun updateTicket(ticket: MaintenanceTicketEntity) {
        db.maintenanceDao().updateTicket(ticket)
        if (ticket.status == "تکمیل شده") {
            val asset = db.assetDao().getAssetById(ticket.assetId)
            if (asset != null && asset.status.contains("تعمیر")) {
                db.assetDao().updateAsset(
                    asset.copy(
                        status = if (asset.currentEmployeeId != null) "فعال - تحویل" else "موجود در انبار",
                        lastMaintenanceDate = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun deleteTicket(ticket: MaintenanceTicketEntity) =
        db.maintenanceDao().deleteTicket(ticket)

    // Network Nodes
    fun getNodesByPanel(panel: String): Flow<List<NetworkNodeEntity>> =
        db.networkNodeDao().getNodesByPanel(panel)

    val activeNodeCount: Flow<Int> = db.networkNodeDao().getActiveNodeCount()
    val idleNodeCount: Flow<Int> = db.networkNodeDao().getIdleNodeCount()
    val reservedNodeCount: Flow<Int> = db.networkNodeDao().getReservedNodeCount()

    suspend fun updateNode(node: NetworkNodeEntity) = db.networkNodeDao().updateNode(node)

    // Config Options
    fun getOptions(category: String, group: String): Flow<List<ConfigOptionEntity>> =
        db.configOptionDao().getOptions(category, group)

    val allOptions: Flow<List<ConfigOptionEntity>> = db.configOptionDao().getAllOptions()

    suspend fun insertOption(option: ConfigOptionEntity): Long =
        db.configOptionDao().insertOption(option)

    suspend fun deleteOption(option: ConfigOptionEntity) =
        db.configOptionDao().deleteOption(option)

    suspend fun clearAllCommercialData() {
        db.assetDao().deleteAllAssets()
        db.employeeDao().deleteAllEmployees()
        db.transferDao().deleteAllTransfers()
        db.maintenanceDao().deleteAllTickets()
        db.networkNodeDao().resetAllNodesToIdle()
    }

    suspend fun resetToCommercialDefaults() {
        clearAllCommercialData()
        AppDatabase.seedCommercialInitialData(db)
    }
}

