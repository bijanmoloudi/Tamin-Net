package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees ORDER BY fullName ASC")
    fun getAllEmployees(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getEmployeeById(id: Long): EmployeeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployee(employee: EmployeeEntity): Long

    @Update
    suspend fun updateEmployee(employee: EmployeeEntity)

    @Delete
    suspend fun deleteEmployee(employee: EmployeeEntity)

    @Query("SELECT COUNT(*) FROM employees")
    fun getEmployeeCount(): Flow<Int>

    @Query("DELETE FROM employees")
    suspend fun deleteAllEmployees()
}

@Dao
interface LocationDao {
    @Query("SELECT * FROM locations ORDER BY name ASC")
    fun getAllLocations(): Flow<List<LocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocation(location: LocationEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLocations(locations: List<LocationEntity>)

    @Update
    suspend fun updateLocation(location: LocationEntity)

    @Delete
    suspend fun deleteLocation(location: LocationEntity)

    @Query("DELETE FROM locations")
    suspend fun deleteAllLocations()
}

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets ORDER BY id DESC")
    fun getAllAssets(): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets WHERE id = :id LIMIT 1")
    suspend fun getAssetById(id: Long): AssetEntity?

    @Query("SELECT * FROM assets WHERE assetCode = :code LIMIT 1")
    suspend fun getAssetByCode(code: String): AssetEntity?

    @Query("SELECT * FROM assets WHERE currentEmployeeId = :employeeId ORDER BY id DESC")
    fun getAssetsByEmployee(employeeId: Long): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets WHERE category = :category ORDER BY id DESC")
    fun getAssetsByCategory(category: String): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets WHERE currentLocationName = :locationName ORDER BY id DESC")
    fun getAssetsByLocation(locationName: String): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets WHERE status = :status ORDER BY id DESC")
    fun getAssetsByStatus(status: String): Flow<List<AssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: AssetEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAssets(assets: List<AssetEntity>)

    @Update
    suspend fun updateAsset(asset: AssetEntity)

    @Delete
    suspend fun deleteAsset(asset: AssetEntity)

    @Query("SELECT COUNT(*) FROM assets")
    fun getTotalAssetCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE currentEmployeeId IS NOT NULL AND status LIKE 'فعال%'")
    fun getAssignedAssetCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE status LIKE '%انبار%'")
    fun getStorageAssetCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE status LIKE '%تعمیر%' OR status LIKE '%اسقاط%'")
    fun getRepairOrScrapAssetCount(): Flow<Int>

    @Query("DELETE FROM assets")
    suspend fun deleteAllAssets()
}

@Dao
interface AssetTransferDao {
    @Query("SELECT * FROM asset_transfers WHERE assetId = :assetId ORDER BY transferDate DESC")
    fun getLogsForAsset(assetId: Long): Flow<List<AssetTransferLogEntity>>

    @Query("SELECT * FROM asset_transfers ORDER BY transferDate DESC LIMIT 20")
    fun getRecentTransferLogs(): Flow<List<AssetTransferLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransferLog(log: AssetTransferLogEntity): Long

    @Query("DELETE FROM asset_transfers")
    suspend fun deleteAllTransfers()
}

@Dao
interface MaintenanceTicketDao {
    @Query("SELECT * FROM maintenance_tickets ORDER BY sentDate DESC")
    fun getAllTickets(): Flow<List<MaintenanceTicketEntity>>

    @Query("SELECT * FROM maintenance_tickets WHERE assetId = :assetId ORDER BY sentDate DESC")
    fun getTicketsForAsset(assetId: Long): Flow<List<MaintenanceTicketEntity>>

    @Query("SELECT * FROM maintenance_tickets WHERE status != 'تکمیل شده' ORDER BY sentDate DESC")
    fun getOpenTickets(): Flow<List<MaintenanceTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: MaintenanceTicketEntity): Long

    @Update
    suspend fun updateTicket(ticket: MaintenanceTicketEntity)

    @Delete
    suspend fun deleteTicket(ticket: MaintenanceTicketEntity)

    @Query("SELECT COUNT(*) FROM maintenance_tickets WHERE status != 'تکمیل شده'")
    fun getOpenTicketCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM maintenance_tickets WHERE status = 'تکمیل شده'")
    fun getResolvedTicketCount(): Flow<Int>

    @Query("DELETE FROM maintenance_tickets")
    suspend fun deleteAllTickets()
}

@Dao
interface NetworkNodeDao {
    @Query("SELECT * FROM network_nodes WHERE patchPanel = :panel ORDER BY portNumber ASC")
    fun getNodesByPanel(panel: String): Flow<List<NetworkNodeEntity>>

    @Query("SELECT * FROM network_nodes ORDER BY patchPanel ASC, portNumber ASC")
    fun getAllNodes(): Flow<List<NetworkNodeEntity>>

    @Query("SELECT * FROM network_nodes WHERE nodeCode = :code LIMIT 1")
    suspend fun getNodeByCode(code: String): NetworkNodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNode(node: NetworkNodeEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNodes(nodes: List<NetworkNodeEntity>)

    @Update
    suspend fun updateNode(node: NetworkNodeEntity)

    @Query("SELECT COUNT(*) FROM network_nodes WHERE status = 'active'")
    fun getActiveNodeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM network_nodes WHERE status = 'idle'")
    fun getIdleNodeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM network_nodes WHERE status = 'reserved'")
    fun getReservedNodeCount(): Flow<Int>

    @Query("UPDATE network_nodes SET status = 'idle', connectedAssetId = NULL, connectedDeviceTitle = 'بدون تجهیز', ipAddress = '---', locationOrUser = 'پورت آزاد آماده بهره‌برداری'")
    suspend fun resetAllNodesToIdle()

    @Query("DELETE FROM network_nodes")
    suspend fun deleteAllNodes()
}

@Dao
interface ConfigOptionDao {
    @Query("SELECT * FROM config_options WHERE category = :category AND (itemGroup = :group OR itemGroup = 'GENERAL')")
    fun getOptions(category: String, group: String): Flow<List<ConfigOptionEntity>>

    @Query("SELECT * FROM config_options ORDER BY id ASC")
    fun getAllOptions(): Flow<List<ConfigOptionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOption(option: ConfigOptionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOptions(options: List<ConfigOptionEntity>)

    @Delete
    suspend fun deleteOption(option: ConfigOptionEntity)

    @Query("DELETE FROM config_options")
    suspend fun deleteAllConfigOptions()
}
