package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BranchDao {
    @Query("SELECT * FROM branches ORDER BY id ASC")
    fun getAllBranches(): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches ORDER BY id ASC")
    suspend fun getAllBranchesOnce(): List<BranchEntity>

    @Query("SELECT * FROM branches WHERE id = :id LIMIT 1")
    suspend fun getBranchById(id: Long): BranchEntity?

    @Query("SELECT * FROM branches WHERE id = :id LIMIT 1")
    fun observeBranchById(id: Long): Flow<BranchEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranch(branch: BranchEntity): Long

    @Update
    suspend fun updateBranch(branch: BranchEntity)

    @Delete
    suspend fun deleteBranch(branch: BranchEntity)

    @Query("DELETE FROM branches")
    suspend fun deleteAllBranches()
}

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees WHERE branchId = :branchId ORDER BY fullName ASC")
    fun getEmployeesByBranch(branchId: Long): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees WHERE branchId = :branchId ORDER BY fullName ASC")
    suspend fun getEmployeesByBranchOnce(branchId: Long): List<EmployeeEntity>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getEmployeeById(id: Long): EmployeeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployee(employee: EmployeeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployees(employees: List<EmployeeEntity>)

    @Update
    suspend fun updateEmployee(employee: EmployeeEntity)

    @Delete
    suspend fun deleteEmployee(employee: EmployeeEntity)

    @Query("SELECT COUNT(*) FROM employees WHERE branchId = :branchId")
    fun getEmployeeCount(branchId: Long): Flow<Int>

    @Query("UPDATE employees SET roleTitle = :newTitle WHERE roleTitle = :oldTitle")
    suspend fun updateRoleTitleForAll(oldTitle: String, newTitle: String)

    @Query("UPDATE employees SET defaultLocation = :newName WHERE branchId = :branchId AND defaultLocation = :oldName")
    suspend fun updateLocationNameForEmployees(branchId: Long, oldName: String, newName: String)

    @Query("DELETE FROM employees WHERE branchId = :branchId")
    suspend fun deleteEmployeesByBranch(branchId: Long)
}

@Dao
interface LocationDao {
    @Query("SELECT * FROM locations WHERE branchId = :branchId ORDER BY isStorage ASC, name ASC")
    fun getLocationsByBranch(branchId: Long): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE branchId = :branchId ORDER BY name ASC")
    suspend fun getLocationsByBranchOnce(branchId: Long): List<LocationEntity>

    @Query("SELECT * FROM locations WHERE id = :id LIMIT 1")
    suspend fun getLocationById(id: Long): LocationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocation(location: LocationEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLocations(locations: List<LocationEntity>)

    @Update
    suspend fun updateLocation(location: LocationEntity)

    @Delete
    suspend fun deleteLocation(location: LocationEntity)

    @Query("DELETE FROM locations WHERE branchId = :branchId")
    suspend fun deleteLocationsByBranch(branchId: Long)
}

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets WHERE branchId = :branchId ORDER BY id DESC")
    fun getAssetsByBranch(branchId: Long): Flow<List<Assets>>

    @Query("SELECT * FROM assets WHERE branchId = :branchId ORDER BY id DESC")
    suspend fun getAssetsByBranchOnce(branchId: Long): List<Assets>

    @Query("SELECT * FROM assets WHERE id = :id LIMIT 1")
    suspend fun getAssetById(id: Long): Assets?

    @Query("SELECT * FROM assets WHERE branchId = :branchId AND assetCode = :code LIMIT 1")
    suspend fun getAssetByCode(branchId: Long, code: String): Assets?

    @Query("SELECT * FROM assets WHERE branchId = :branchId AND currentEmployeeId = :employeeId ORDER BY id DESC")
    fun getAssetsByEmployee(branchId: Long, employeeId: Long): Flow<List<Assets>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: Assets): Long

    @Update
    suspend fun updateAsset(asset: Assets)

    @Delete
    suspend fun deleteAsset(asset: Assets)

    @Query("SELECT COUNT(*) FROM assets WHERE branchId = :branchId")
    fun getTotalAssetCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE branchId = :branchId AND status LIKE 'فعال%'")
    fun getAssignedAssetCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE branchId = :branchId AND status LIKE '%انبار%'")
    fun getStorageAssetCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE branchId = :branchId AND status LIKE '%تعمیر%'")
    fun getRepairAssetCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE branchId = :branchId AND status LIKE '%اسقاط%'")
    fun getScrapAssetCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE branchId = :branchId AND (status LIKE '%تعمیر%' OR status LIKE '%اسقاط%')")
    fun getRepairOrScrapAssetCount(branchId: Long): Flow<Int>

    @Query("UPDATE assets SET currentEmployeeId = NULL, currentEmployeeName = '', status = 'موجود در انبار', updatedAt = :now WHERE branchId = :branchId AND currentEmployeeId = :employeeId")
    suspend fun detachEmployeeFromAssets(branchId: Long, employeeId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE assets SET currentEmployeeName = :newName, updatedAt = :now WHERE branchId = :branchId AND currentEmployeeId = :employeeId")
    suspend fun updateEmployeeNameForAssets(branchId: Long, employeeId: Long, newName: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE assets SET currentLocationName = :newName, updatedAt = :now WHERE branchId = :branchId AND currentLocationName = :oldName")
    suspend fun updateLocationNameForAssets(branchId: Long, oldName: String, newName: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM assets WHERE branchId = :branchId")
    suspend fun deleteAssetsByBranch(branchId: Long)
}

@Dao
interface AssetTransferDao {
    @Query("SELECT * FROM asset_transfers WHERE branchId = :branchId AND assetId = :assetId ORDER BY transferDate DESC")
    fun getLogsForAsset(branchId: Long, assetId: Long): Flow<List<AssetTransferLogEntity>>

    @Query("SELECT * FROM asset_transfers WHERE branchId = :branchId ORDER BY transferDate DESC LIMIT 25")
    fun getRecentTransferLogs(branchId: Long): Flow<List<AssetTransferLogEntity>>

    @Query("SELECT * FROM asset_transfers WHERE branchId = :branchId ORDER BY transferDate DESC")
    suspend fun getTransferLogsByBranchOnce(branchId: Long): List<AssetTransferLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransferLog(log: AssetTransferLogEntity): Long

    @Query("DELETE FROM asset_transfers WHERE branchId = :branchId")
    suspend fun deleteTransfersByBranch(branchId: Long)
}

@Dao
interface MaintenanceTicketDao {
    @Query("SELECT * FROM maintenance_tickets WHERE branchId = :branchId ORDER BY sentDate DESC")
    fun getTicketsByBranch(branchId: Long): Flow<List<MaintenanceTicketEntity>>

    @Query("SELECT * FROM maintenance_tickets WHERE branchId = :branchId ORDER BY sentDate DESC")
    suspend fun getTicketsByBranchOnce(branchId: Long): List<MaintenanceTicketEntity>

    @Query("SELECT * FROM maintenance_tickets WHERE branchId = :branchId AND assetId = :assetId ORDER BY sentDate DESC")
    fun getTicketsForAsset(branchId: Long, assetId: Long): Flow<List<MaintenanceTicketEntity>>

    @Query("SELECT * FROM maintenance_tickets WHERE branchId = :branchId AND status != 'تکمیل شده' ORDER BY sentDate DESC")
    fun getOpenTickets(branchId: Long): Flow<List<MaintenanceTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: MaintenanceTicketEntity): Long

    @Update
    suspend fun updateTicket(ticket: MaintenanceTicketEntity)

    @Delete
    suspend fun deleteTicket(ticket: MaintenanceTicketEntity)

    @Query("SELECT COUNT(*) FROM maintenance_tickets WHERE branchId = :branchId AND status != 'تکمیل شده'")
    fun getOpenTicketCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM maintenance_tickets WHERE branchId = :branchId AND status = 'تکمیل شده'")
    fun getResolvedTicketCount(branchId: Long): Flow<Int>

    @Query("DELETE FROM maintenance_tickets WHERE branchId = :branchId")
    suspend fun deleteTicketsByBranch(branchId: Long)
}

@Dao
interface MaintenanceLogDao {
    @Query("SELECT * FROM maintenance_logs WHERE branchId = :branchId ORDER BY loggedAt DESC")
    fun getMaintenanceLogsByBranch(branchId: Long): Flow<List<MaintenanceLogs>>

    @Query("SELECT * FROM maintenance_logs WHERE branchId = :branchId ORDER BY loggedAt DESC")
    suspend fun getMaintenanceLogsByBranchOnce(branchId: Long): List<MaintenanceLogs>

    @Query("SELECT * FROM maintenance_logs WHERE branchId = :branchId AND assetId = :assetId ORDER BY loggedAt DESC")
    fun getMaintenanceLogsForAsset(branchId: Long, assetId: Long): Flow<List<MaintenanceLogs>>

    @Query("SELECT * FROM maintenance_logs WHERE branchId = :branchId AND ticketId = :ticketId ORDER BY loggedAt DESC")
    fun getMaintenanceLogsForTicket(branchId: Long, ticketId: Long): Flow<List<MaintenanceLogs>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenanceLog(log: MaintenanceLogs): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenanceLogs(logs: List<MaintenanceLogs>)

    @Update
    suspend fun updateMaintenanceLog(log: MaintenanceLogs)

    @Delete
    suspend fun deleteMaintenanceLog(log: MaintenanceLogs)

    @Query("DELETE FROM maintenance_logs WHERE branchId = :branchId")
    suspend fun deleteMaintenanceLogsByBranch(branchId: Long)
}

@Dao
interface NetworkNodeDao {
    @Query("SELECT * FROM network_nodes WHERE branchId = :branchId AND patchPanel = :panel ORDER BY portNumber ASC")
    fun getNodesByPanel(branchId: Long, panel: String): Flow<List<NetworkNodes>>

    @Query("SELECT * FROM network_nodes WHERE branchId = :branchId ORDER BY patchPanel ASC, portNumber ASC")
    fun getAllNodesByBranch(branchId: Long): Flow<List<NetworkNodes>>

    @Query("SELECT * FROM network_nodes WHERE branchId = :branchId ORDER BY patchPanel ASC, portNumber ASC")
    suspend fun getAllNodesByBranchOnce(branchId: Long): List<NetworkNodes>

    @Query("SELECT DISTINCT patchPanel FROM network_nodes WHERE branchId = :branchId ORDER BY patchPanel ASC")
    fun getPanelsByBranch(branchId: Long): Flow<List<String>>

    @Query("SELECT * FROM network_nodes WHERE branchId = :branchId AND nodeCode = :code LIMIT 1")
    suspend fun getNodeByCode(branchId: Long, code: String): NetworkNodes?

    @Query("SELECT * FROM network_nodes WHERE branchId = :branchId AND connectedAssetId = :assetId LIMIT 1")
    suspend fun getNodeByAssetId(branchId: Long, assetId: Long): NetworkNodes?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNode(node: NetworkNodes): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNodes(nodes: List<NetworkNodes>)

    @Update
    suspend fun updateNode(node: NetworkNodes)

    @Query("SELECT COUNT(*) FROM network_nodes WHERE branchId = :branchId AND status = 'active'")
    fun getActiveNodeCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM network_nodes WHERE branchId = :branchId AND status = 'idle'")
    fun getIdleNodeCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM network_nodes WHERE branchId = :branchId AND status = 'reserved'")
    fun getReservedNodeCount(branchId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM network_nodes WHERE branchId = :branchId AND status = 'faulty'")
    fun getFaultyNodeCount(branchId: Long): Flow<Int>

    @Query("UPDATE network_nodes SET locationOrUser = REPLACE(locationOrUser, :oldName, :newName) WHERE branchId = :branchId AND locationOrUser LIKE '%' || :oldName || '%'")
    suspend fun updateLocationOrUserForEmployee(branchId: Long, oldName: String, newName: String)

    @Query("UPDATE network_nodes SET status = 'idle', connectedAssetId = NULL, connectedDeviceTitle = '', ipAddress = '', secondaryIpAddress = '', locationOrUser = '' WHERE branchId = :branchId")
    suspend fun resetAllNodesToIdle(branchId: Long)

    @Query("SELECT COUNT(*) FROM network_nodes WHERE rackLocation = :rackName")
    suspend fun countNodesWithRack(rackName: String): Int

    @Query("DELETE FROM network_nodes WHERE branchId = :branchId AND patchPanel = :panel")
    suspend fun deletePanel(branchId: Long, panel: String)

    @Query("DELETE FROM network_nodes WHERE branchId = :branchId")
    suspend fun deleteNodesByBranch(branchId: Long)
}

@Dao
interface ConsumableDao {
    @Query("SELECT * FROM consumables WHERE branchId = :branchId ORDER BY (status = 'موجود در انبار') DESC, updatedAt DESC, name ASC")
    fun getConsumablesByBranch(branchId: Long): Flow<List<ConsumableEntity>>

    @Query("SELECT * FROM consumables WHERE branchId = :branchId ORDER BY name ASC")
    suspend fun getConsumablesByBranchOnce(branchId: Long): List<ConsumableEntity>

    @Query("SELECT * FROM consumables WHERE id = :id LIMIT 1")
    suspend fun getConsumableById(id: Long): ConsumableEntity?

    @Query("SELECT * FROM consumables WHERE branchId = :branchId AND serialNumber = :serialNumber LIMIT 1")
    suspend fun getConsumableBySerial(branchId: Long, serialNumber: String): ConsumableEntity?

    @Query("SELECT * FROM consumables WHERE branchId = :branchId AND serialNumber = '' AND quantity <= minThreshold ORDER BY quantity ASC")
    fun getLowStockConsumables(branchId: Long): Flow<List<ConsumableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsumable(item: ConsumableEntity): Long

    @Update
    suspend fun updateConsumable(item: ConsumableEntity)

    @Delete
    suspend fun deleteConsumable(item: ConsumableEntity)

    @Query("UPDATE consumables SET currentEmployeeId = NULL, currentEmployeeName = '', currentLocationName = '', currentAssetCode = '', currentAssetTitle = '', status = 'موجود در انبار', quantity = CASE WHEN serialNumber != '' THEN 1 ELSE quantity END, updatedAt = :now WHERE branchId = :branchId AND currentEmployeeId = :employeeId")
    suspend fun detachEmployeeFromConsumables(branchId: Long, employeeId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE consumables SET currentEmployeeName = :newName, updatedAt = :now WHERE branchId = :branchId AND currentEmployeeId = :employeeId")
    suspend fun updateEmployeeNameForConsumables(branchId: Long, employeeId: Long, newName: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE consumables SET currentLocationName = :newName, updatedAt = :now WHERE branchId = :branchId AND currentLocationName = :oldName")
    suspend fun updateLocationNameForConsumables(branchId: Long, oldName: String, newName: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE consumables SET category = :newCategory, updatedAt = :now WHERE category = :oldCategory")
    suspend fun updateCategoryForAll(oldCategory: String, newCategory: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM consumables WHERE branchId = :branchId")
    suspend fun deleteConsumablesByBranch(branchId: Long)
}

@Dao
interface ConsumableIssueDao {
    @Query("SELECT * FROM consumable_issues WHERE branchId = :branchId ORDER BY issuedAt DESC, id DESC")
    fun getIssuesByBranch(branchId: Long): Flow<List<ConsumableIssueEntity>>

    @Query("SELECT * FROM consumable_issues WHERE branchId = :branchId ORDER BY issuedAt DESC, id DESC")
    suspend fun getIssuesByBranchOnce(branchId: Long): List<ConsumableIssueEntity>

    @Query("SELECT * FROM consumable_issues WHERE branchId = :branchId AND consumableId = :consumableId ORDER BY issuedAt DESC, id DESC")
    fun getIssuesForConsumable(branchId: Long, consumableId: Long): Flow<List<ConsumableIssueEntity>>

    @Query("SELECT * FROM consumable_issues WHERE branchId = :branchId AND serialNumber = :serialNumber ORDER BY issuedAt ASC, id ASC")
    fun getIssuesBySerial(branchId: Long, serialNumber: String): Flow<List<ConsumableIssueEntity>>

    @Query("SELECT * FROM consumable_issues WHERE branchId = :branchId AND employeeId = :employeeId ORDER BY issuedAt DESC, id DESC")
    fun getIssuesForEmployee(branchId: Long, employeeId: Long): Flow<List<ConsumableIssueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssue(issue: ConsumableIssueEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssues(issues: List<ConsumableIssueEntity>)

    @Delete
    suspend fun deleteIssue(issue: ConsumableIssueEntity)

    @Query("UPDATE consumable_issues SET category = :newCategory WHERE category = :oldCategory")
    suspend fun updateCategoryForAll(oldCategory: String, newCategory: String)

    @Query("DELETE FROM consumable_issues WHERE branchId = :branchId")
    suspend fun deleteIssuesByBranch(branchId: Long)
}

@Dao
interface ConfigOptionDao {
    @Query("SELECT * FROM config_options WHERE category = :category AND (itemGroup = :group OR itemGroup = 'ALL' OR itemGroup = 'GENERAL') ORDER BY id ASC")
    fun getOptions(category: String, group: String): Flow<List<ConfigOptionEntity>>

    @Query("SELECT * FROM config_options ORDER BY id ASC")
    fun getAllOptions(): Flow<List<ConfigOptionEntity>>

    @Query("SELECT * FROM config_options ORDER BY id ASC")
    suspend fun getAllOptionsOnce(): List<ConfigOptionEntity>

    @Query("SELECT COUNT(*) FROM config_options")
    suspend fun getOptionCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOption(option: ConfigOptionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOptions(options: List<ConfigOptionEntity>)

    @Update
    suspend fun updateOption(option: ConfigOptionEntity)

    @Query("UPDATE config_options SET itemGroup = :newGroup WHERE category = :category AND itemGroup = :oldGroup")
    suspend fun updateItemGroup(category: String, oldGroup: String, newGroup: String)

    @Delete
    suspend fun deleteOption(option: ConfigOptionEntity)

    @Query("DELETE FROM config_options WHERE id NOT IN (SELECT MIN(id) FROM config_options GROUP BY category, itemGroup, optionValue)")
    suspend fun deleteDuplicateOptions()

    @Query("DELETE FROM config_options WHERE category = :category")
    suspend fun deleteOptionsByCategory(category: String)

    @Query("DELETE FROM config_options WHERE category = :category AND itemGroup = :group")
    suspend fun deleteOptionsByCategoryAndGroup(category: String, group: String)

    @Query("DELETE FROM config_options WHERE category = :category AND itemGroup LIKE :groupPrefix")
    suspend fun deleteOptionsByCategoryAndGroupLike(category: String, groupPrefix: String)

    @Query("DELETE FROM config_options WHERE category = :category AND optionValue = :value")
    suspend fun deleteOptionByCategoryAndValue(category: String, value: String)

    @Query("DELETE FROM config_options")
    suspend fun deleteAllConfigOptions()
}
