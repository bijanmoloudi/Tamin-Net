package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.entities.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.utils.UsbSyncConflictPolicy
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class DuplicateRecordException(message: String) : IllegalArgumentException(message)
class NetworkBindingValidationException(message: String) : IllegalArgumentException(message)
class ProtectedPresetException(message: String) : IllegalStateException(message)

class AssetRepository(private val db: AppDatabase) {

    // ==================== BRANCHES ====================
    val allBranches: Flow<List<BranchEntity>> = db.branchDao().getAllBranches()

    suspend fun getAllBranchesOnce(): List<BranchEntity> = db.branchDao().getAllBranchesOnce()

    fun observeBranch(branchId: Long): Flow<BranchEntity?> = db.branchDao().observeBranchById(branchId)

    suspend fun getBranchById(branchId: Long): BranchEntity? = db.branchDao().getBranchById(branchId)

    suspend fun createBranch(
        branch: BranchEntity,
        seedStandardLocations: Boolean = false,
        seedDefaultPatchPanels: Boolean = true
    ): Long {
        val branchId = db.branchDao().insertBranch(branch)
        if (seedStandardLocations) {
            seedStandardLocationsForBranch(branchId)
        }
        if (seedDefaultPatchPanels) {
            seedDefaultPatchPanelsForBranch(branchId)
        }
        return branchId
    }

    suspend fun seedDefaultPatchPanelsForBranch(
        branchId: Long,
        panels: List<String> = listOf("A", "B", "C", "D", "E", "F"),
        portsPerPanel: Int = 24
    ): Int {
        var total = 0
        val defaultRack = BranchPresets.commonRacks.first()
        panels.forEach { panel ->
            total += createPatchPanel(branchId, panel, portsPerPanel, defaultRack)
        }
        return total
    }

    suspend fun updateBranch(branch: BranchEntity) = db.branchDao().updateBranch(branch)

    suspend fun deleteBranch(branch: BranchEntity) = db.branchDao().deleteBranch(branch)

    // ==================== ASSETS (BRANCH SCOPED) ====================
    fun getAssetsByBranch(branchId: Long): Flow<List<AssetEntity>> =
        db.assetDao().getAssetsByBranch(branchId)

    fun getTotalAssetCount(branchId: Long): Flow<Int> = db.assetDao().getTotalAssetCount(branchId)
    fun getAssignedAssetCount(branchId: Long): Flow<Int> = db.assetDao().getAssignedAssetCount(branchId)
    fun getStorageAssetCount(branchId: Long): Flow<Int> = db.assetDao().getStorageAssetCount(branchId)
    fun getRepairAssetCount(branchId: Long): Flow<Int> = db.assetDao().getRepairAssetCount(branchId)
    fun getScrapAssetCount(branchId: Long): Flow<Int> = db.assetDao().getScrapAssetCount(branchId)
    fun getRepairOrScrapCount(branchId: Long): Flow<Int> = db.assetDao().getRepairOrScrapAssetCount(branchId)

    fun getAssetsByEmployee(branchId: Long, employeeId: Long): Flow<List<AssetEntity>> =
        db.assetDao().getAssetsByEmployee(branchId, employeeId)

    suspend fun getAssetById(id: Long): AssetEntity? = db.assetDao().getAssetById(id)

    suspend fun getAssetByCode(branchId: Long, code: String): AssetEntity? =
        db.assetDao().getAssetByCode(branchId, code)

    /**
     * Generates the next unique internal tracking code for equipment without an official asset tag:
     * NT-<4-digit-branchCode>-<001> (e.g. NT-6810-001).
     */
    suspend fun generateNextUnlabeledAssetCode(branchId: Long, branchCodeHint: String = ""): String {
        val rawBranchCode = branchCodeHint.ifBlank {
            db.branchDao().getBranchById(branchId)?.branchCode.orEmpty()
        }
        val branchDigits = DateUtils.toEnglishDigits(rawBranchCode)
            .filter { it.isDigit() }
            .take(4)
            .ifBlank { "0000" }
        val prefix = "NT-$branchDigits-"
        val existingAssets = db.assetDao().getAssetsByBranchOnce(branchId)
        val maxSeq = existingAssets
            .map { it.assetCode.trim().uppercase(Locale.US) }
            .filter { it.startsWith(prefix) }
            .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
            .maxOrNull() ?: 0
        return "$prefix${String.format(Locale.US, "%03d", maxSeq + 1)}"
    }

    /**
     * Inserts a new asset OR updates an existing one.
     * - Supports equipment without an official asset tag (hasAssetTag = false) by assigning a unique internal code NT-<branch>-<seq>.
     * - Enforces primary-branch-only IP for non-Windows devices such as network printers and VoIP phones.
     * - Only creates an initial registration transfer log when inserting a brand-new asset (id == 0L).
     * - Automatically syncs the linked NetworkNodeEntity in the same branch!
     */
    suspend fun saveAsset(asset: AssetEntity): Long {
        val isNew = asset.id == 0L
        val previousAsset = if (!isNew) db.assetDao().getAssetById(asset.id) else null

        val cleanedCode = DateUtils.toEnglishDigits(asset.assetCode).trim()
        val resolvedHasTag = asset.hasAssetTag && cleanedCode.isNotBlank() && !cleanedCode.endsWith("/")
        val resolvedCode = when {
            resolvedHasTag -> cleanedCode
            !isNew && cleanedCode.startsWith("NT-", ignoreCase = true) -> cleanedCode.uppercase(Locale.US)
            !isNew && previousAsset != null && previousAsset.assetCode.startsWith("NT-", ignoreCase = true) ->
                previousAsset.assetCode.uppercase(Locale.US)
            else -> generateNextUnlabeledAssetCode(asset.branchId)
        }

        // Prevent duplicate assetCode within the same branch (matching desktop server.ts)
        val duplicateAsset = db.assetDao().getAssetsByBranchOnce(asset.branchId).firstOrNull {
            it.id != asset.id && it.assetCode.trim().equals(resolvedCode, ignoreCase = true)
        }
        if (duplicateAsset != null) {
            throw DuplicateRecordException("کد اموال «$resolvedCode» قبلاً در این شعبه ثبت شده است.")
        }

        val (normalizedCategory, normalizedSubType) = BranchPresets.normalizeCategoryAndSubType(asset.category, asset.computerType)
        val rawIp = BranchPresets.normalizeIpValue(asset.ipAddress)
        val resolvedIpMode = when {
            asset.ipMode.trim().equals(BranchPresets.IP_MODE_DHCP, ignoreCase = true) -> BranchPresets.IP_MODE_DHCP
            BranchPresets.isDhcpIp(rawIp) -> BranchPresets.IP_MODE_DHCP
            else -> BranchPresets.IP_MODE_STATIC
        }
        val resolvedPrimaryIp = if (resolvedIpMode == BranchPresets.IP_MODE_DHCP) {
            val optIp = BranchPresets.extractPlainIpForCopy(rawIp)
            if (optIp.isNotBlank()) BranchPresets.composeDhcpIp(optIp) else BranchPresets.DHCP_IP_VALUE
        } else {
            rawIp
        }
        val resolvedSecondaryIp = if (
            BranchPresets.supportsDualIp(normalizedCategory, normalizedSubType) &&
            resolvedIpMode != BranchPresets.IP_MODE_DHCP
        ) {
            asset.secondaryIpAddress.trim()
        } else {
            ""
        }
        val resolvedHostName = if (BranchPresets.supportsHostName(normalizedCategory, normalizedSubType)) {
            BranchPresets.normalizeHostName(asset.hostName)
        } else {
            ""
        }
        val resolvedNode = asset.networkNode.trim().uppercase(Locale.US)
        val resolvedNetworkEnabled = asset.isNetworkEnabled ||
            resolvedPrimaryIp.isNotBlank() ||
            resolvedSecondaryIp.isNotBlank() ||
            resolvedNode.isNotBlank() ||
            resolvedHostName.isNotBlank()

        if (resolvedNode.isNotBlank() && !BranchPresets.canAssetConnectToNetworkNode(
                status = asset.status,
                employeeId = asset.currentEmployeeId,
                employeeName = asset.currentEmployeeName,
                locationName = asset.currentLocationName
            )
        ) {
            throw NetworkBindingValidationException(
                "برای اتصال تجهیز به نود شبکه ($resolvedNode)، انتخاب همکار تحویل‌گیرنده (یا اتاق فنی) و وضعیت غیرانبار/غیراسقاط الزامی است."
            )
        }

        val normalizedAsset = asset.copy(
            assetCode = resolvedCode,
            hasAssetTag = resolvedHasTag,
            category = normalizedCategory,
            computerType = normalizedSubType,
            networkNode = resolvedNode,
            ipMode = resolvedIpMode,
            hostName = resolvedHostName,
            ipAddress = resolvedPrimaryIp,
            secondaryIpAddress = resolvedSecondaryIp,
            isNetworkEnabled = resolvedNetworkEnabled,
            updatedAt = System.currentTimeMillis()
        )

        val savedId = if (isNew) {
            val id = db.assetDao().insertAsset(normalizedAsset)
            if (normalizedAsset.currentEmployeeId != null || normalizedAsset.currentEmployeeName.isNotBlank()) {
                db.transferDao().insertTransferLog(
                    AssetTransferLogEntity(
                        branchId = normalizedAsset.branchId,
                        assetId = id,
                        assetCode = normalizedAsset.assetCode,
                        fromLocation = "ثبت اولیه در سامانه",
                        toLocation = normalizedAsset.currentLocationName.ifBlank { "ثبت نشده" },
                        toEmployeeId = normalizedAsset.currentEmployeeId,
                        toEmployeeName = normalizedAsset.currentEmployeeName.ifBlank { null },
                        transferReason = if (resolvedHasTag) "ثبت تجهیز جدید" else "ثبت تجهیز فاقد برچسب",
                        documentNumber = "REG-${System.currentTimeMillis() % 10000}"
                    )
                )
            }
            id
        } else {
            db.assetDao().updateAsset(normalizedAsset)
            normalizedAsset.id
        }

        // Sync network node binding cleanly (with Voice+Data Pass-Through support)
        syncNetworkNodeForAsset(
            branchId = normalizedAsset.branchId,
            assetId = savedId,
            oldNodeCode = previousAsset?.networkNode.orEmpty(),
            newAsset = normalizedAsset.copy(id = savedId)
        )

        return savedId
    }

    suspend fun deleteAsset(asset: AssetEntity) {
        val nodeBeforeDelete = db.networkNodeDao().getNodeByAssetId(asset.branchId, asset.id)
        db.assetDao().deleteAsset(asset)
        val affectedCodes = buildSet {
            if (asset.networkNode.isNotBlank()) add(asset.networkNode.trim().uppercase(Locale.US))
            if (nodeBeforeDelete != null && nodeBeforeDelete.nodeCode.isNotBlank()) {
                add(nodeBeforeDelete.nodeCode.trim().uppercase(Locale.US))
            }
        }
        affectedCodes.forEach { code ->
            reconcileNetworkNode(asset.branchId, code)
        }
    }

    suspend fun transferAsset(
        asset: AssetEntity,
        newEmployeeId: Long?,
        newEmployeeName: String,
        newLocation: String,
        transferReason: String,
        docNumber: String,
        newNetworkNode: String = asset.networkNode,
        newIpAddress: String = asset.ipAddress,
        newSecondaryIpAddress: String = asset.secondaryIpAddress
    ) {
        val oldEmployeeId = asset.currentEmployeeId
        val oldEmployeeName = asset.currentEmployeeName
        val oldLocation = asset.currentLocationName
        val oldNode = asset.networkNode

        val isReturningToStorage = newEmployeeId == null && newEmployeeName.trim().isBlank()
        val targetNode = if (isReturningToStorage) "" else newNetworkNode.trim().uppercase(Locale.US)
        val targetIp = if (isReturningToStorage) "" else BranchPresets.normalizeIpValue(newIpAddress)
        val targetSecondaryIp = if (
            isReturningToStorage ||
            BranchPresets.isDhcpIp(targetIp) ||
            !BranchPresets.supportsDualIp(asset.category, asset.computerType)
        ) {
            ""
        } else {
            newSecondaryIpAddress.trim()
        }

        val now = System.currentTimeMillis()
        val updatedAsset = asset.copy(
            currentEmployeeId = newEmployeeId,
            currentEmployeeName = newEmployeeName,
            currentLocationName = newLocation,
            networkNode = targetNode,
            ipAddress = targetIp,
            secondaryIpAddress = targetSecondaryIp,
            isNetworkEnabled = targetNode.isNotBlank() || targetIp.isNotBlank() || targetSecondaryIp.isNotBlank(),
            status = if (!isReturningToStorage) "فعال - تحویل" else "موجود در انبار",
            assignedDate = now,
            updatedAt = now
        )
        db.assetDao().updateAsset(updatedAsset)

        syncNetworkNodeForAsset(
            branchId = asset.branchId,
            assetId = asset.id,
            oldNodeCode = oldNode,
            newAsset = updatedAsset
        )

        db.transferDao().insertTransferLog(
            AssetTransferLogEntity(
                branchId = asset.branchId,
                assetId = asset.id,
                assetCode = asset.assetCode,
                fromEmployeeId = oldEmployeeId,
                fromEmployeeName = oldEmployeeName.ifBlank { "انبار" },
                toEmployeeId = newEmployeeId,
                toEmployeeName = newEmployeeName.ifBlank { "انبار" },
                fromLocation = oldLocation,
                toLocation = newLocation,
                transferReason = transferReason.ifBlank { "جابجایی اموال" },
                documentNumber = docNumber
            )
        )
    }

    private fun canCoexistOnSameNode(first: AssetEntity, second: AssetEntity): Boolean {
        val firstIsVoip = BranchPresets.isVoipPhone(first.category, first.computerType)
        val secondIsVoip = BranchPresets.isVoipPhone(second.category, second.computerType)
        if (firstIsVoip == secondIsVoip) return false
        val dataAsset = if (firstIsVoip) second else first
        return BranchPresets.supportsVoipPassThrough(dataAsset.category)
    }

    private fun buildNodeDeviceTitle(asset: AssetEntity): String {
        return if (asset.category == "کامپیوتر" && asset.computerType == "کیس") {
            listOfNotNull(
                "کیس",
                asset.caseName.takeIf { it.isNotBlank() },
                asset.cpuType.takeIf { it.isNotBlank() }
            ).joinToString(" ")
        } else if (BranchPresets.isVoipPhone(asset.category, asset.computerType)) {
            listOfNotNull(
                "تلفن VoIP",
                asset.brand.takeIf { it.isNotBlank() },
                asset.model.takeIf { it.isNotBlank() }
            ).joinToString(" ")
        } else {
            "${asset.category} ${asset.brand} ${asset.model}".trim()
        }
    }

    private fun buildNodeUserOrLoc(asset: AssetEntity): String = buildString {
        if (asset.currentEmployeeName.isNotBlank()) append(asset.currentEmployeeName)
        if (asset.currentLocationName.isNotBlank()) {
            if (isNotEmpty()) append(" | ")
            append(asset.currentLocationName)
        }
    }

    suspend fun reconcileNetworkNode(branchId: Long, nodeCode: String) {
        val cleanCode = nodeCode.trim().uppercase(Locale.US)
        if (cleanCode.isBlank()) return
        val targetNode = db.networkNodeDao().getNodeByCode(branchId, cleanCode) ?: return

        val linkedAssets = db.assetDao().getAssetsByBranchOnce(branchId)
            .filter { it.networkNode.trim().equals(cleanCode, ignoreCase = true) }

        if (linkedAssets.isEmpty()) {
            val shouldReset = targetNode.connectedAssetId != null ||
                targetNode.secondaryConnectedAssetId != null ||
                targetNode.status == "active"
            if (shouldReset) {
                db.networkNodeDao().updateNode(
                    targetNode.copy(
                        status = "idle",
                        connectedAssetId = null,
                        connectedDeviceTitle = "",
                        hostName = "",
                        ipAddress = "",
                        secondaryIpAddress = "",
                        locationOrUser = "",
                        secondaryConnectedAssetId = null,
                        secondaryConnectedDeviceTitle = "",
                        secondaryAssetIpAddress = ""
                    )
                )
            }
            return
        }

        val voipAsset = linkedAssets.firstOrNull { BranchPresets.isVoipPhone(it.category, it.computerType) }
        val primaryAsset = linkedAssets.firstOrNull { !BranchPresets.isVoipPhone(it.category, it.computerType) }
        val displayAsset = primaryAsset ?: voipAsset!!
        val secondaryVoip = if (primaryAsset != null && voipAsset != null) voipAsset else null

        val normalizedIp = BranchPresets.normalizeIpValue(displayAsset.ipAddress)
        val normalizedSecondary = if (
            BranchPresets.supportsDualIp(displayAsset.category, displayAsset.computerType) &&
            !BranchPresets.isDhcpMode(displayAsset.ipMode, normalizedIp)
        ) {
            displayAsset.secondaryIpAddress.trim()
        } else {
            ""
        }

        val secondaryVoipIp = secondaryVoip?.let { v ->
            val rawV = BranchPresets.normalizeIpValue(v.ipAddress)
            if (BranchPresets.isDhcpMode(v.ipMode, rawV)) {
                BranchPresets.composeDhcpIp(BranchPresets.extractPlainIpForCopy(rawV))
            } else rawV
        }.orEmpty()

        db.networkNodeDao().updateNode(
            targetNode.copy(
                status = "active",
                connectedAssetId = displayAsset.id,
                connectedDeviceTitle = buildNodeDeviceTitle(displayAsset),
                hostName = displayAsset.hostName,
                ipAddress = normalizedIp,
                secondaryIpAddress = normalizedSecondary,
                locationOrUser = buildNodeUserOrLoc(displayAsset),
                secondaryConnectedAssetId = secondaryVoip?.id,
                secondaryConnectedDeviceTitle = secondaryVoip?.let { buildNodeDeviceTitle(it) }.orEmpty(),
                secondaryAssetIpAddress = secondaryVoipIp
            )
        )
    }

    private suspend fun syncNetworkNodeForAsset(
        branchId: Long,
        assetId: Long,
        oldNodeCode: String,
        newAsset: AssetEntity
    ) {
        val normalizedOld = oldNodeCode.trim().uppercase(Locale.US)
        val normalizedNew = newAsset.networkNode.trim().uppercase(Locale.US)

        if (normalizedOld.isNotBlank() && normalizedOld != normalizedNew) {
            reconcileNetworkNode(branchId, normalizedOld)
        }

        if (normalizedNew.isNotBlank()) {
            // Detach any incompatible assets previously occupying this same node
            val othersOnNode = db.assetDao().getAssetsByBranchOnce(branchId)
                .filter { it.id != assetId && it.networkNode.trim().equals(normalizedNew, ignoreCase = true) }
            val now = System.currentTimeMillis()
            othersOnNode.forEach { other ->
                if (!canCoexistOnSameNode(newAsset, other)) {
                    db.assetDao().updateAsset(other.copy(networkNode = "", updatedAt = now))
                }
            }
            reconcileNetworkNode(branchId, normalizedNew)
        } else if (normalizedOld.isBlank()) {
            // Also check if a node still pointed to this assetId by ID even though oldNodeCode was empty
            val stale = db.networkNodeDao().getNodeByAssetId(branchId, assetId)
            if (stale != null) {
                reconcileNetworkNode(branchId, stale.nodeCode)
            }
        }
    }

    // ==================== TRANSFERS LOG ====================
    fun getLogsForAsset(branchId: Long, assetId: Long): Flow<List<AssetTransferLogEntity>> =
        db.transferDao().getLogsForAsset(branchId, assetId)

    fun getRecentTransferLogs(branchId: Long): Flow<List<AssetTransferLogEntity>> =
        db.transferDao().getRecentTransferLogs(branchId)

    // ==================== EMPLOYEES ====================
    fun getEmployeesByBranch(branchId: Long): Flow<List<EmployeeEntity>> =
        db.employeeDao().getEmployeesByBranch(branchId)

    fun getEmployeeCount(branchId: Long): Flow<Int> = db.employeeDao().getEmployeeCount(branchId)

    suspend fun saveEmployee(employee: EmployeeEntity): Long {
        val previous = if (employee.id > 0L) db.employeeDao().getEmployeeById(employee.id) else null
        val savedId = db.employeeDao().insertEmployee(employee)
        val newName = employee.fullName.trim()
        val oldName = previous?.fullName?.trim().orEmpty()
        if (previous != null && oldName.isNotBlank() && newName.isNotBlank() && oldName != newName) {
            val now = System.currentTimeMillis()
            db.assetDao().updateEmployeeNameForAssets(employee.branchId, employee.id, newName, now)
            db.consumableDao().updateEmployeeNameForConsumables(employee.branchId, employee.id, newName, now)
            // Exact segment match in Kotlin (avoiding SQL REPLACE corrupting similar substrings)
            val branchNodes = db.networkNodeDao().getAllNodesByBranchOnce(employee.branchId)
            branchNodes.forEach { node ->
                val raw = node.locationOrUser.trim()
                if (raw.isNotBlank()) {
                    val segments = raw.split("|").map { it.trim() }
                    var changed = false
                    val updatedSegments = segments.map { seg ->
                        if (seg.equals(oldName, ignoreCase = true)) {
                            changed = true
                            newName
                        } else {
                            seg
                        }
                    }
                    if (changed) {
                        db.networkNodeDao().updateNode(node.copy(locationOrUser = updatedSegments.joinToString(" | ")))
                    }
                }
            }
        }
        return savedId
    }

    suspend fun updateEmployeesBulk(employees: List<EmployeeEntity>) {
        employees.forEach { emp ->
            saveEmployee(emp)
        }
    }

    suspend fun insertEmployeesBulk(employees: List<EmployeeEntity>) {
        if (employees.isNotEmpty()) {
            db.employeeDao().insertEmployees(employees)
        }
    }

    suspend fun getEmployeesByBranchOnce(branchId: Long): List<EmployeeEntity> =
        db.employeeDao().getEmployeesByBranchOnce(branchId)

    suspend fun deleteEmployee(employee: EmployeeEntity) {
        val affectedNodes = db.assetDao().getAssetsByBranchOnce(employee.branchId)
            .filter { it.currentEmployeeId == employee.id && it.networkNode.isNotBlank() }
            .map { it.networkNode.trim().uppercase(Locale.US) }
            .distinct()
        db.assetDao().getAssetsByBranchOnce(employee.branchId)
            .filter { it.currentEmployeeId == employee.id && it.networkNode.isNotBlank() }
            .forEach { asset ->
                db.assetDao().updateAsset(asset.copy(networkNode = "", updatedAt = System.currentTimeMillis()))
            }
        db.assetDao().detachEmployeeFromAssets(employee.branchId, employee.id)
        db.consumableDao().detachEmployeeFromConsumables(employee.branchId, employee.id)
        db.employeeDao().deleteEmployee(employee)
        affectedNodes.forEach { code -> reconcileNetworkNode(employee.branchId, code) }
    }

    // ==================== LOCATIONS ====================
    fun getLocationsByBranch(branchId: Long): Flow<List<LocationEntity>> =
        db.locationDao().getLocationsByBranch(branchId)

    suspend fun getLocationsByBranchOnce(branchId: Long): List<LocationEntity> =
        db.locationDao().getLocationsByBranchOnce(branchId)

    suspend fun saveLocation(location: LocationEntity): Long =
        db.locationDao().insertLocation(location)

    suspend fun updateLocation(location: LocationEntity) {
        val previous = if (location.id > 0L) db.locationDao().getLocationById(location.id) else null
        db.locationDao().updateLocation(location)
        val oldName = previous?.name?.trim().orEmpty()
        val newName = location.name.trim()
        if (previous != null && oldName.isNotBlank() && newName.isNotBlank() && oldName != newName) {
            val now = System.currentTimeMillis()
            db.employeeDao().updateLocationNameForEmployees(location.branchId, oldName, newName)
            db.assetDao().updateLocationNameForAssets(location.branchId, oldName, newName, now)
            db.consumableDao().updateLocationNameForConsumables(location.branchId, oldName, newName, now)
            val branchNodes = db.networkNodeDao().getAllNodesByBranchOnce(location.branchId)
            branchNodes.forEach { node ->
                val raw = node.locationOrUser.trim()
                if (raw.isNotBlank()) {
                    val segments = raw.split("|").map { it.trim() }
                    var changed = false
                    val updatedSegments = segments.map { seg ->
                        if (seg.equals(oldName, ignoreCase = true)) {
                            changed = true
                            newName
                        } else {
                            seg
                        }
                    }
                    if (changed) {
                        db.networkNodeDao().updateNode(node.copy(locationOrUser = updatedSegments.joinToString(" | ")))
                    }
                }
            }
        }
    }

    suspend fun deleteLocation(location: LocationEntity) =
        db.locationDao().deleteLocation(location)

    suspend fun seedStandardLocationsForBranch(branchId: Long): Int {
        val existingNames = db.locationDao().getLocationsByBranchOnce(branchId)
            .map { it.name.trim() }
            .toSet()
        val toInsert = BranchPresets.standardBranchLocations(branchId)
            .filter { it.name !in existingNames }
        if (toInsert.isNotEmpty()) {
            db.locationDao().insertLocations(toInsert)
        }
        return toInsert.size
    }

    // ==================== MAINTENANCE TICKETS ====================
    fun getTicketsByBranch(branchId: Long): Flow<List<MaintenanceTicketEntity>> =
        db.maintenanceDao().getTicketsByBranch(branchId)

    fun getOpenTickets(branchId: Long): Flow<List<MaintenanceTicketEntity>> =
        db.maintenanceDao().getOpenTickets(branchId)

    fun getOpenTicketCount(branchId: Long): Flow<Int> =
        db.maintenanceDao().getOpenTicketCount(branchId)

    fun getResolvedTicketCount(branchId: Long): Flow<Int> =
        db.maintenanceDao().getResolvedTicketCount(branchId)

    fun getTicketsForAsset(branchId: Long, assetId: Long): Flow<List<MaintenanceTicketEntity>> =
        db.maintenanceDao().getTicketsForAsset(branchId, assetId)

    /**
     * Generates the next sequential maintenance ticket number matching Desktop server.ts:
     * TK-<branchCode>-<0001> (e.g. TK-6810-0001).
     */
    suspend fun generateNextTicketNumber(branchId: Long, branchCodeHint: String = ""): String {
        val rawBranchCode = branchCodeHint.ifBlank {
            db.branchDao().getBranchById(branchId)?.branchCode.orEmpty()
        }
        val branchDigits = DateUtils.toEnglishDigits(rawBranchCode)
            .filter { it.isDigit() }
            .ifBlank { "0000" }
        val prefix = "TK-$branchDigits-"
        val existingTickets = db.maintenanceDao().getTicketsByBranchOnce(branchId)
        val maxSeq = existingTickets
            .map { it.ticketNumber.trim().uppercase(Locale.US) }
            .filter { it.startsWith(prefix.uppercase(Locale.US)) }
            .mapNotNull { it.removePrefix(prefix.uppercase(Locale.US)).toIntOrNull() }
            .maxOrNull() ?: 0
        return "$prefix${String.format(Locale.US, "%04d", maxSeq + 1)}"
    }

    suspend fun insertTicket(ticket: MaintenanceTicketEntity): Long {
        val resolvedTicketNumber = ticket.ticketNumber.trim().ifBlank {
            generateNextTicketNumber(ticket.branchId)
        }
        val finalTicket = if (ticket.status == "تکمیل شده" && ticket.returnDate == null) {
            ticket.copy(ticketNumber = resolvedTicketNumber, returnDate = System.currentTimeMillis())
        } else {
            ticket.copy(ticketNumber = resolvedTicketNumber)
        }
        val id = db.maintenanceDao().insertTicket(finalTicket)
        db.maintenanceLogDao().insertMaintenanceLog(
            MaintenanceLogs(
                branchId = finalTicket.branchId,
                assetId = finalTicket.assetId,
                assetCode = finalTicket.assetCode,
                ticketId = id,
                ticketNumber = finalTicket.ticketNumber,
                actionTitle = "ثبت خرابی / درخواست سرویس (${finalTicket.repairType})",
                statusSnapshot = finalTicket.status,
                technicianName = finalTicket.vendorOrServiceCenter.ifBlank { "واحد فناوری اطلاعات" },
                costAmount = finalTicket.costAmount,
                notes = finalTicket.issueDescription
            )
        )
        if (finalTicket.assetId > 0L) {
            val asset = db.assetDao().getAssetById(finalTicket.assetId)
            if (asset != null) {
                val now = System.currentTimeMillis()
                if (finalTicket.status == "تکمیل شده") {
                    db.assetDao().updateAsset(
                        asset.copy(
                            lastMaintenanceDate = finalTicket.returnDate ?: finalTicket.sentDate,
                            updatedAt = now
                        )
                    )
                } else {
                    val targetStatus = if (finalTicket.status == "در حال تعمیر") "در حال تعمیر" else "در انتظار تعمیر"
                    db.assetDao().updateAsset(
                        asset.copy(
                            status = targetStatus,
                            lastMaintenanceDate = finalTicket.sentDate,
                            updatedAt = now
                        )
                    )
                }
            }
        }
        return id
    }

    suspend fun updateTicket(ticket: MaintenanceTicketEntity) {
        val finalTicket = if (ticket.status == "تکمیل شده" && ticket.returnDate == null) {
            ticket.copy(returnDate = System.currentTimeMillis())
        } else {
            ticket
        }
        db.maintenanceDao().updateTicket(finalTicket)

        db.maintenanceLogDao().insertMaintenanceLog(
            MaintenanceLogs(
                branchId = finalTicket.branchId,
                assetId = finalTicket.assetId,
                assetCode = finalTicket.assetCode,
                ticketId = finalTicket.id,
                ticketNumber = finalTicket.ticketNumber,
                actionTitle = "به‌روزرسانی وضعیت به «${finalTicket.status}»",
                statusSnapshot = finalTicket.status,
                technicianName = finalTicket.vendorOrServiceCenter.ifBlank { "واحد فناوری اطلاعات" },
                costAmount = finalTicket.costAmount,
                notes = finalTicket.solutionNotes.ifBlank { finalTicket.issueDescription }
            )
        )

        if (finalTicket.assetId > 0L) {
            val asset = db.assetDao().getAssetById(finalTicket.assetId)
            if (asset != null) {
                val now = System.currentTimeMillis()
                when (finalTicket.status) {
                    "تکمیل شده" -> {
                        val restoredStatus = if (asset.currentEmployeeId != null || asset.currentEmployeeName.isNotBlank()) {
                            "فعال - تحویل"
                        } else {
                            "موجود در انبار"
                        }
                        db.assetDao().updateAsset(
                            asset.copy(
                                status = restoredStatus,
                                lastMaintenanceDate = finalTicket.returnDate ?: now,
                                updatedAt = now
                            )
                        )
                    }
                    "در حال تعمیر" -> {
                        db.assetDao().updateAsset(asset.copy(status = "در حال تعمیر", updatedAt = now))
                    }
                    "در انتظار تعمیر" -> {
                        db.assetDao().updateAsset(asset.copy(status = "در انتظار تعمیر", updatedAt = now))
                    }
                }
            }
        }
    }

    suspend fun deleteTicket(ticket: MaintenanceTicketEntity) =
        db.maintenanceDao().deleteTicket(ticket)

    // ==================== MAINTENANCE LOGS (ROOM ENTITY: MaintenanceLogs) ====================
    fun getMaintenanceLogsByBranch(branchId: Long): Flow<List<MaintenanceLogs>> =
        db.maintenanceLogDao().getMaintenanceLogsByBranch(branchId)

    fun getMaintenanceLogsForAsset(branchId: Long, assetId: Long): Flow<List<MaintenanceLogs>> =
        db.maintenanceLogDao().getMaintenanceLogsForAsset(branchId, assetId)

    fun getMaintenanceLogsForTicket(branchId: Long, ticketId: Long): Flow<List<MaintenanceLogs>> =
        db.maintenanceLogDao().getMaintenanceLogsForTicket(branchId, ticketId)

    suspend fun insertMaintenanceLog(log: MaintenanceLogs): Long =
        db.maintenanceLogDao().insertMaintenanceLog(log)

    suspend fun updateMaintenanceLog(log: MaintenanceLogs) =
        db.maintenanceLogDao().updateMaintenanceLog(log)

    suspend fun deleteMaintenanceLog(log: MaintenanceLogs) =
        db.maintenanceLogDao().deleteMaintenanceLog(log)

    // ==================== NETWORK NODES & PATCH PANELS ====================
    fun getNodesByPanel(branchId: Long, panel: String): Flow<List<NetworkNodeEntity>> =
        db.networkNodeDao().getNodesByPanel(branchId, panel)

    fun getAllNodesByBranch(branchId: Long): Flow<List<NetworkNodeEntity>> =
        db.networkNodeDao().getAllNodesByBranch(branchId)

    fun getPanelsByBranch(branchId: Long): Flow<List<String>> =
        db.networkNodeDao().getPanelsByBranch(branchId)

    fun getActiveNodeCount(branchId: Long): Flow<Int> = db.networkNodeDao().getActiveNodeCount(branchId)
    fun getIdleNodeCount(branchId: Long): Flow<Int> = db.networkNodeDao().getIdleNodeCount(branchId)
    fun getReservedNodeCount(branchId: Long): Flow<Int> = db.networkNodeDao().getReservedNodeCount(branchId)
    fun getFaultyNodeCount(branchId: Long): Flow<Int> = db.networkNodeDao().getFaultyNodeCount(branchId)

    suspend fun createPatchPanel(
        branchId: Long,
        panelName: String,
        portCount: Int = 24,
        rackLocation: String = BranchPresets.commonRacks.first()
    ): Int {
        val cleanPanel = panelName.trim().uppercase(Locale.US)
        if (cleanPanel.isBlank()) return 0
        val existing = db.networkNodeDao().getAllNodesByBranchOnce(branchId)
            .filter { it.patchPanel.equals(cleanPanel, ignoreCase = true) }
            .map { it.portNumber }
            .toSet()

        val nodes = mutableListOf<NetworkNodeEntity>()
        for (port in 1..portCount.coerceIn(4, 48)) {
            if (port !in existing) {
                val portStr = String.format(Locale.US, "%02d", port)
                nodes.add(
                    NetworkNodeEntity(
                        branchId = branchId,
                        patchPanel = cleanPanel,
                        portNumber = port,
                        nodeCode = "$cleanPanel$portStr",
                        status = "idle",
                        rackLocation = rackLocation
                    )
                )
            }
        }
        if (nodes.isNotEmpty()) {
            db.networkNodeDao().insertNodes(nodes)
        }
        return nodes.size
    }

    suspend fun renamePatchPanel(branchId: Long, oldPanel: String, newPanel: String): Boolean {
        val cleanOld = oldPanel.trim().uppercase(Locale.US)
        val cleanNew = newPanel.trim().uppercase(Locale.US)
        if (cleanOld.isBlank() || cleanNew.isBlank() || cleanOld == cleanNew) return false
        val allNodes = db.networkNodeDao().getAllNodesByBranchOnce(branchId)
        if (allNodes.any { it.patchPanel.equals(cleanNew, ignoreCase = true) }) return false
        val panelNodes = allNodes.filter { it.patchPanel.equals(cleanOld, ignoreCase = true) }
        if (panelNodes.isEmpty()) return false
        val branchAssets = db.assetDao().getAssetsByBranchOnce(branchId)
        panelNodes.forEach { n ->
            val portStr = String.format(Locale.US, "%02d", n.portNumber)
            val newCode = "$cleanNew$portStr"
            db.networkNodeDao().updateNode(n.copy(patchPanel = cleanNew, nodeCode = newCode))
            branchAssets
                .filter { it.networkNode.trim().equals(n.nodeCode, ignoreCase = true) }
                .forEach { asset ->
                    db.assetDao().updateAsset(asset.copy(networkNode = newCode))
                }
        }
        return true
    }

    suspend fun deletePatchPanel(branchId: Long, panelName: String) {
        val panelNodes = db.networkNodeDao().getAllNodesByBranchOnce(branchId)
            .filter { it.patchPanel.equals(panelName, ignoreCase = true) }
        val nodeCodes = panelNodes.map { it.nodeCode.trim().uppercase(Locale.US) }.toSet()
        db.assetDao().getAssetsByBranchOnce(branchId)
            .filter { it.networkNode.trim().uppercase(Locale.US) in nodeCodes }
            .forEach { asset ->
                db.assetDao().updateAsset(asset.copy(networkNode = ""))
            }
        db.networkNodeDao().deletePanel(branchId, panelName)
    }

    suspend fun updateNode(
        node: NetworkNodeEntity,
        voipAssetId: Long? = null,
        syncVoipPassThrough: Boolean = false
    ) {
        val cleanNodeCode = node.nodeCode.trim().uppercase(Locale.US)
        val normalizedIp = BranchPresets.normalizeIpValue(node.ipAddress)
        val normalizedSecondary = if (BranchPresets.isDhcpIp(normalizedIp)) "" else node.secondaryIpAddress.trim()
        val normalizedHostName = BranchPresets.normalizeHostName(node.hostName)
        val now = System.currentTimeMillis()

        if (node.status != "idle") {
            node.connectedAssetId?.let { assetId ->
                val primary = db.assetDao().getAssetById(assetId)
                if (primary != null && !BranchPresets.canAssetConnectToNetworkNode(primary)) {
                    throw NetworkBindingValidationException(
                        "تجهیز «${primary.assetCode}» فاقد همکار تحویل‌گیرنده یا موجود در انبار/اسقاطی است و نمی‌تواند به نود شبکه متصل شود."
                    )
                }
            }
            voipAssetId?.let { vId ->
                val voip = db.assetDao().getAssetById(vId)
                if (voip != null && !BranchPresets.canAssetConnectToNetworkNode(voip)) {
                    throw NetworkBindingValidationException(
                        "تلفن VoIP «${voip.assetCode}» فاقد همکار تحویل‌گیرنده یا موجود در انبار/اسقاطی است و نمی‌تواند به نود شبکه متصل شود."
                    )
                }
            }
        }

        if (node.status == "idle") {
            // Detach all assets (primary + pass-through VoIP) from this node
            db.assetDao().getAssetsByBranchOnce(node.branchId)
                .filter { it.networkNode.trim().equals(cleanNodeCode, ignoreCase = true) }
                .forEach { asset ->
                    db.assetDao().updateAsset(asset.copy(networkNode = "", updatedAt = now))
                }
            db.networkNodeDao().updateNode(
                node.copy(
                    status = "idle",
                    connectedAssetId = null,
                    connectedDeviceTitle = "",
                    hostName = "",
                    ipAddress = "",
                    secondaryIpAddress = "",
                    locationOrUser = "",
                    secondaryConnectedAssetId = null,
                    secondaryConnectedDeviceTitle = "",
                    secondaryAssetIpAddress = ""
                )
            )
            return
        }

        val cleanedNode = node.copy(
            ipAddress = normalizedIp,
            secondaryIpAddress = normalizedSecondary,
            hostName = normalizedHostName
        )
        db.networkNodeDao().updateNode(cleanedNode)

        val branchAssets = db.assetDao().getAssetsByBranchOnce(node.branchId)
        val currentlyOnNode = branchAssets.filter { it.networkNode.trim().equals(cleanNodeCode, ignoreCase = true) }

        val primaryAsset = node.connectedAssetId?.let { db.assetDao().getAssetById(it) }
        val primaryIsVoip = primaryAsset != null && BranchPresets.isVoipPhone(primaryAsset.category, primaryAsset.computerType)
        val primarySupportsPassThrough = primaryAsset != null && BranchPresets.supportsVoipPassThrough(primaryAsset.category)

        // Detach stale primary/non-compatible assets from this node
        currentlyOnNode.forEach { existing ->
            val keepAsPrimary = existing.id == node.connectedAssetId
            val isVoip = BranchPresets.isVoipPhone(existing.category, existing.computerType)
            val keepAsPassThrough = isVoip && primarySupportsPassThrough && (
                if (syncVoipPassThrough) existing.id == voipAssetId else true
            )
            if (!keepAsPrimary && !keepAsPassThrough) {
                db.assetDao().updateAsset(existing.copy(networkNode = "", updatedAt = now))
            }
        }

        // Sync primary connected asset
        if (primaryAsset != null) {
            val oldPrimaryNode = primaryAsset.networkNode.trim().uppercase(Locale.US)
            val canDualIp = BranchPresets.supportsDualIp(primaryAsset.category, primaryAsset.computerType)
            val canHost = BranchPresets.supportsHostName(primaryAsset.category, primaryAsset.computerType)
            val nextIp = normalizedIp.ifBlank { primaryAsset.ipAddress }
            val nextIpMode = if (BranchPresets.isDhcpIp(nextIp)) BranchPresets.IP_MODE_DHCP else BranchPresets.IP_MODE_STATIC
            val nextSecondaryIp = when {
                !canDualIp || nextIpMode == BranchPresets.IP_MODE_DHCP -> ""
                else -> normalizedSecondary
            }
            val nextHostName = if (canHost) normalizedHostName else ""
            db.assetDao().updateAsset(
                primaryAsset.copy(
                    networkNode = cleanNodeCode,
                    ipMode = nextIpMode,
                    hostName = nextHostName,
                    ipAddress = nextIp,
                    secondaryIpAddress = nextSecondaryIp,
                    isNetworkEnabled = true,
                    updatedAt = now
                )
            )
            if (oldPrimaryNode.isNotBlank() && oldPrimaryNode != cleanNodeCode) {
                reconcileNetworkNode(node.branchId, oldPrimaryNode)
            }
        }

        // Sync optional pass-through VoIP phone when primary asset supports Voice+Data pass-through
        if (voipAssetId != null && primarySupportsPassThrough && !primaryIsVoip) {
            val voipAsset = db.assetDao().getAssetById(voipAssetId)
            if (voipAsset != null && BranchPresets.isVoipPhone(voipAsset.category, voipAsset.computerType)) {
                val oldVoipNode = voipAsset.networkNode.trim().uppercase(Locale.US)
                val voipIp = BranchPresets.normalizeIpValue(voipAsset.ipAddress).ifBlank { BranchPresets.DHCP_IP_VALUE }
                val voipIpMode = if (BranchPresets.isDhcpIp(voipIp)) BranchPresets.IP_MODE_DHCP else BranchPresets.IP_MODE_STATIC
                db.assetDao().updateAsset(
                    voipAsset.copy(
                        networkNode = cleanNodeCode,
                        ipMode = voipIpMode,
                        ipAddress = voipIp,
                        isNetworkEnabled = true,
                        updatedAt = now
                    )
                )
                if (oldVoipNode.isNotBlank() && oldVoipNode != cleanNodeCode) {
                    reconcileNetworkNode(node.branchId, oldVoipNode)
                }
            }
        }

        // Reconcile node secondary Pass-Through metadata when primary asset is present
        if (primaryAsset != null || voipAssetId != null) {
            reconcileNetworkNode(node.branchId, cleanNodeCode)
        }
    }

    // ==================== CONSUMABLES / SPARE PARTS ====================
    fun getConsumablesByBranch(branchId: Long): Flow<List<ConsumableEntity>> =
        db.consumableDao().getConsumablesByBranch(branchId)

    fun getLowStockConsumables(branchId: Long): Flow<List<ConsumableEntity>> =
        db.consumableDao().getLowStockConsumables(branchId)

    suspend fun saveConsumable(item: ConsumableEntity): Long {
        val cleanSerial = item.serialNumber.trim()
        if (cleanSerial.isNotBlank()) {
            val duplicate = db.consumableDao().getConsumablesByBranchOnce(item.branchId).firstOrNull {
                it.id != item.id && it.serialNumber.trim().equals(cleanSerial, ignoreCase = true)
            }
            if (duplicate != null) {
                throw DuplicateRecordException("شماره سریال «$cleanSerial» قبلاً در انبار قطعات مصرفی این شعبه ثبت شده است.")
            }
        }
        return db.consumableDao().insertConsumable(
            item.copy(
                serialNumber = cleanSerial,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun adjustConsumableQuantity(item: ConsumableEntity, delta: Int) {
        val nextQty = (item.quantity + delta).coerceAtLeast(0)
        db.consumableDao().updateConsumable(
            item.copy(quantity = nextQty, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteConsumable(item: ConsumableEntity) =
        db.consumableDao().deleteConsumable(item)

    fun getConsumableIssuesByBranch(branchId: Long): Flow<List<ConsumableIssueEntity>> =
        db.consumableIssueDao().getIssuesByBranch(branchId)

    fun getConsumableIssuesForEmployee(branchId: Long, employeeId: Long): Flow<List<ConsumableIssueEntity>> =
        db.consumableIssueDao().getIssuesForEmployee(branchId, employeeId)

    /**
     * Records delivery or colleague-to-colleague transfer of an IT consumable.
     * For serial-tracked items (serialNumber non-blank), updates current holder & status
     * and records `fromEmployeeName` + `actionType` for a full movement timeline.
     */
    suspend fun issueConsumable(
        consumable: ConsumableEntity,
        issue: ConsumableIssueEntity
    ): Long {
        val freshItem = db.consumableDao().getConsumableById(consumable.id) ?: consumable
        val isSerialTracked = freshItem.serialNumber.isNotBlank()
        val qty = if (isSerialTracked) 1 else issue.quantity.coerceAtLeast(1)
        val previousHolder = freshItem.currentEmployeeName.ifBlank { "انبار فناوری اطلاعات" }
        val derivedActionType = when {
            isSerialTracked && freshItem.currentEmployeeName.isNotBlank() &&
                (issue.actionType.isBlank() || issue.actionType == "تحویل به همکار" || issue.actionType == "تحویل اولیه") -> "جابجایی همکار"
            issue.actionType.isBlank() || issue.actionType == "تحویل به همکار" -> "تحویل اولیه"
            else -> issue.actionType
        }

        val issueId = db.consumableIssueDao().insertIssue(
            issue.copy(
                branchId = freshItem.branchId,
                consumableId = freshItem.id,
                consumableName = freshItem.name,
                category = freshItem.category,
                unit = freshItem.unit,
                quantity = qty,
                serialNumber = freshItem.serialNumber,
                actionType = derivedActionType,
                fromEmployeeName = previousHolder
            )
        )

        val updatedItem = if (isSerialTracked) {
            freshItem.copy(
                status = "تحویل به همکار",
                quantity = 0,
                currentEmployeeId = issue.employeeId,
                currentEmployeeName = issue.employeeName.trim(),
                currentLocationName = issue.locationName.trim(),
                currentAssetCode = issue.assetCode.trim(),
                currentAssetTitle = issue.assetTitle.trim(),
                updatedAt = System.currentTimeMillis()
            )
        } else {
            freshItem.copy(
                quantity = (freshItem.quantity - qty).coerceAtLeast(0),
                updatedAt = System.currentTimeMillis()
            )
        }
        db.consumableDao().updateConsumable(updatedItem)
        return issueId
    }

    /**
     * Returns a serial-tracked consumable from its current colleague back to IT warehouse
     * (optionally marking it as defective/scrap) and logs a timeline entry for complete auditability.
     */
    suspend fun returnConsumableToWarehouse(
        consumable: ConsumableEntity,
        notes: String = "",
        markFaulty: Boolean = false
    ): Long {
        val freshItem = db.consumableDao().getConsumableById(consumable.id) ?: consumable
        val previousHolder = freshItem.currentEmployeeName.ifBlank { "همکار" }
        val actionLabel = if (markFaulty) "عودت (خراب / اسقاط)" else "عودت به انبار"
        val defaultNote = if (markFaulty) "عودت به عنوان خراب / اسقاط" else "عودت به انبار فناوری اطلاعات"
        val logId = db.consumableIssueDao().insertIssue(
            ConsumableIssueEntity(
                branchId = freshItem.branchId,
                consumableId = freshItem.id,
                consumableName = freshItem.name,
                category = freshItem.category,
                unit = freshItem.unit,
                quantity = 1,
                employeeId = null,
                employeeName = "انبار فناوری اطلاعات",
                locationName = "انبار فناوری اطلاعات",
                assetId = null,
                assetCode = freshItem.currentAssetCode,
                assetTitle = freshItem.currentAssetTitle,
                issuedAt = System.currentTimeMillis(),
                notes = notes.trim().ifBlank { defaultNote },
                serialNumber = freshItem.serialNumber,
                actionType = actionLabel,
                fromEmployeeName = previousHolder
            )
        )
        db.consumableDao().updateConsumable(
            freshItem.copy(
                status = if (markFaulty) "خراب / اسقاط" else "موجود در انبار",
                quantity = if (markFaulty) 0 else 1,
                currentEmployeeId = null,
                currentEmployeeName = "",
                currentLocationName = "",
                currentAssetCode = "",
                currentAssetTitle = "",
                updatedAt = System.currentTimeMillis()
            )
        )
        return logId
    }

    suspend fun deleteConsumableIssue(issue: ConsumableIssueEntity, restoreStock: Boolean = false) {
        db.consumableIssueDao().deleteIssue(issue)
        if (restoreStock && issue.consumableId > 0L) {
            val item = db.consumableDao().getConsumableById(issue.consumableId)
            if (item != null) {
                if (item.serialNumber.isNotBlank()) {
                    db.consumableDao().updateConsumable(
                        item.copy(
                            status = "موجود در انبار",
                            quantity = 1,
                            currentEmployeeId = null,
                            currentEmployeeName = "",
                            currentLocationName = "",
                            currentAssetCode = "",
                            currentAssetTitle = "",
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                } else {
                    db.consumableDao().updateConsumable(
                        item.copy(
                            quantity = item.quantity + issue.quantity.coerceAtLeast(1),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    // ==================== CONFIG OPTIONS ====================
    val allOptions: Flow<List<ConfigOptionEntity>> = db.configOptionDao().getAllOptions()

    private fun normalizeOptionGroup(category: String, rawGroup: String): String {
        val trimmed = rawGroup.trim()
        val globalCategories = setOf(
            BranchPresets.OPT_JOB_ROLE,
            BranchPresets.OPT_RACK,
            BranchPresets.OPT_REPAIR_TYPE,
            BranchPresets.OPT_REPAIR_VENDOR,
            BranchPresets.OPT_TRANSFER_REASON,
            BranchPresets.OPT_CONSUMABLE_CAT,
            BranchPresets.OPT_CONSUMABLE_UNIT
        )
        if (category in globalCategories && (trimmed.isBlank() || trimmed.equals("GENERAL", ignoreCase = true) || trimmed == "عمومی")) {
            return "ALL"
        }
        if ((category == BranchPresets.OPT_MODEL || category == BranchPresets.OPT_BRAND) && trimmed.contains("|")) {
            return trimmed.split("|").joinToString(" | ") { it.trim() }
        }
        return trimmed.ifBlank { "ALL" }
    }

    suspend fun insertOption(option: ConfigOptionEntity): Long {
        val cleanVal = option.optionValue.trim()
        if (cleanVal.isBlank()) return 0L
        if (option.category == BranchPresets.OPT_BRAND && cleanVal.equals("Other", ignoreCase = true)) {
            return 0L
        }
        val normalizedGroup = normalizeOptionGroup(option.category, option.itemGroup)
        val existing = db.configOptionDao().getAllOptionsOnce()
        val duplicate = existing.any {
            it.category == option.category &&
                normalizeOptionGroup(it.category, it.itemGroup).equals(normalizedGroup, ignoreCase = true) &&
                it.optionValue.equals(cleanVal, ignoreCase = true)
        }
        if (duplicate) return 0L
        return db.configOptionDao().insertOption(
            option.copy(itemGroup = normalizedGroup, optionValue = cleanVal)
        )
    }

    suspend fun updateOption(option: ConfigOptionEntity, previousValue: String? = null) {
        val cleanVal = option.optionValue.trim()
        if (cleanVal.isBlank()) return
        val existingRow = if (option.id != 0L) {
            db.configOptionDao().getAllOptionsOnce().find { it.id == option.id }
        } else null
        val oldVal = previousValue?.trim()?.takeIf { it.isNotBlank() }
            ?: existingRow?.optionValue?.trim().orEmpty()
        if (option.category == BranchPresets.OPT_CONSUMABLE_CAT) {
            if (BranchPresets.isProtectedConsumableCategory(oldVal) ||
                BranchPresets.isProtectedConsumableCategory(cleanVal)
            ) {
                throw ProtectedPresetException("دسته پیش‌فرض قابل ویرایش یا حذف نیست")
            }
        }
        val normalizedGroup = normalizeOptionGroup(option.category, option.itemGroup)
        db.configOptionDao().updateOption(option.copy(itemGroup = normalizedGroup, optionValue = cleanVal))
        if (option.category == BranchPresets.OPT_JOB_ROLE && oldVal.isNotBlank() && oldVal != cleanVal) {
            db.employeeDao().updateRoleTitleForAll(oldVal, cleanVal)
        }
        if (option.category == BranchPresets.OPT_CONSUMABLE_CAT && oldVal.isNotBlank() && oldVal != cleanVal) {
            db.configOptionDao().updateItemGroup(BranchPresets.OPT_BRAND, oldVal, cleanVal)
            db.consumableDao().updateCategoryForAll(oldVal, cleanVal)
            db.consumableIssueDao().updateCategoryForAll(oldVal, cleanVal)
        }
    }

    suspend fun deleteOption(option: ConfigOptionEntity) {
        val storedValue = if (option.id != 0L) {
            db.configOptionDao().getAllOptionsOnce().find { it.id == option.id }?.optionValue
        } else null
        if (option.category == BranchPresets.OPT_CONSUMABLE_CAT &&
            (BranchPresets.isProtectedConsumableCategory(option.optionValue) ||
                BranchPresets.isProtectedConsumableCategory(storedValue.orEmpty()))
        ) {
            throw ProtectedPresetException("دسته پیش‌فرض قابل ویرایش یا حذف نیست")
        }
        db.configOptionDao().deleteOption(option)
    }

    suspend fun ensureBrandAndModelSaved(
        assetCategory: String,
        brand: String,
        model: String,
        subType: String = ""
    ) {
        val (normCat, cleanSubType) = BranchPresets.normalizeCategoryAndSubType(assetCategory, subType)
        val cleanBrand = brand.trim()
        val cleanModel = model.trim()
        if (cleanBrand.isNotBlank() && !cleanBrand.equals("نامشخص", ignoreCase = true) && !cleanBrand.equals("Other", ignoreCase = true)) {
            val isServer = normCat == "کامپیوتر" && cleanSubType == "سرور"
            val isCase = normCat == "کامپیوتر" && cleanSubType == "کیس"
            val brandGroup = when {
                isServer -> "کامپیوتر | سرور"
                isCase -> "کامپیوتر | کیس"
                normCat == "کامپیوتر" && cleanSubType in listOf("مینی‌کیس", "آل‌این‌وان", "تین‌کلاینت", "لپ‌تاپ") -> "کامپیوتر | $cleanSubType"
                normCat in listOf("تلفن", "ذخیره‌ساز", "نظارتی", "شبکه") && cleanSubType.isNotBlank() -> "$normCat | $cleanSubType"
                else -> normCat
            }
            insertOption(
                ConfigOptionEntity(
                    category = BranchPresets.OPT_BRAND,
                    itemGroup = brandGroup,
                    optionValue = cleanBrand
                )
            )
            if (!isServer && !isCase && brandGroup != normCat) {
                insertOption(
                    ConfigOptionEntity(
                        category = BranchPresets.OPT_BRAND,
                        itemGroup = normCat,
                        optionValue = cleanBrand
                    )
                )
            }
            if (cleanModel.isNotBlank()) {
                val modelGroup = when {
                    isServer -> "سرور | $cleanBrand"
                    normCat in listOf("شبکه", "ذخیره‌ساز") && cleanSubType.isNotBlank() -> "$cleanSubType | $cleanBrand"
                    else -> "$normCat | $cleanBrand"
                }
                insertOption(
                    ConfigOptionEntity(
                        category = BranchPresets.OPT_MODEL,
                        itemGroup = modelGroup,
                        optionValue = cleanModel
                    )
                )
            }
        }
    }

    /**
     * One-time v1.6 presets migration (matching Desktop v1.6 keys `presets_v1_6_applied` & `presets_v1_6_hw_applied`).
     */
    suspend fun applyPresetsV16MigrationIfNeeded(
        isPresetsApplied: () -> Boolean,
        markPresetsApplied: () -> Unit,
        isHwApplied: () -> Boolean,
        markHwApplied: () -> Unit
    ) {
        val defaults = AppDatabase.buildDefaultConfigOptions()

        if (!isPresetsApplied()) {
            val targetBrandGroups = listOf(
                "چاپگر",
                "مانیتور",
                "کامپیوتر",
                "کامپیوتر | تین‌کلاینت",
                "کامپیوتر | آل‌این‌وان",
                "کامپیوتر | سرور",
                "کامپیوتر | کیس",
                "کامپیوتر | لپ‌تاپ",
                "اسکنر",
                "تلفن",
                "تلفن | VoIP",
                "فکس",
                "یو‌پی‌اس"
            )
            targetBrandGroups.forEach { grp ->
                db.configOptionDao().deleteOptionsByCategoryAndGroup(BranchPresets.OPT_BRAND, grp)
            }
            db.configOptionDao().deleteOptionsByCategoryAndGroup(BranchPresets.OPT_BRAND, "تجهیزات شبکه | سرور")
            db.configOptionDao().deleteOptionsByCategoryAndGroup(BranchPresets.OPT_BRAND, "شبکه | سرور")

            val targetModelPrefixes = listOf(
                "چاپگر | %",
                "مانیتور | %",
                "کامپیوتر | %",
                "سرور | %",
                "اسکنر | %",
                "تلفن | %",
                "فکس | %",
                "یو‌پی‌اس | %"
            )
            targetModelPrefixes.forEach { prefix ->
                db.configOptionDao().deleteOptionsByCategoryAndGroupLike(BranchPresets.OPT_MODEL, prefix)
            }
            db.configOptionDao().deleteOptionsByCategoryAndGroup(BranchPresets.OPT_MODEL, "کارتریج")

            // Remove "رک سرور" ONLY if no network node across any branch uses it
            val serverRackUsageCount = db.networkNodeDao().countNodesWithRack("رک سرور")
            if (serverRackUsageCount == 0) {
                db.configOptionDao().deleteOptionByCategoryAndValue(BranchPresets.OPT_RACK, "رک سرور")
            }

            val toSeed = defaults.filter { opt ->
                (opt.category == BranchPresets.OPT_BRAND && opt.itemGroup in targetBrandGroups) ||
                    (opt.category == BranchPresets.OPT_MODEL && (
                        opt.itemGroup == "کارتریج" ||
                            opt.itemGroup.startsWith("چاپگر | ") ||
                            opt.itemGroup.startsWith("مانیتور | ") ||
                            opt.itemGroup.startsWith("کامپیوتر | ") ||
                            opt.itemGroup.startsWith("سرور | ") ||
                            opt.itemGroup.startsWith("اسکنر | ") ||
                            opt.itemGroup.startsWith("تلفن | ") ||
                            opt.itemGroup.startsWith("فکس | ") ||
                            opt.itemGroup.startsWith("یو‌پی‌اس | ")
                        )) ||
                    opt.category == BranchPresets.OPT_RACK
            }
            if (toSeed.isNotEmpty()) {
                db.configOptionDao().insertOptions(toSeed)
            }
            markPresetsApplied()
        }

        if (!isHwApplied()) {
            val targetHwGroups = listOf(
                BranchPresets.HW_CPU_TYPE,
                BranchPresets.HW_CPU_SERIES,
                BranchPresets.HW_RAM_SIZE,
                BranchPresets.HW_STORAGE,
                BranchPresets.HW_MOTHERBOARD,
                BranchPresets.HW_CASE_NAME,
                BranchPresets.HW_MONITOR_SIZE,
                BranchPresets.HW_TV_SIZE,
                BranchPresets.HW_EXTERNAL_CAPACITY,
                BranchPresets.HW_UPS_RATING
            )
            targetHwGroups.forEach { grp ->
                db.configOptionDao().deleteOptionsByCategoryAndGroup(BranchPresets.OPT_HARDWARE, grp)
            }
            val hwSeed = defaults.filter { opt ->
                opt.category == BranchPresets.OPT_HARDWARE && opt.itemGroup in targetHwGroups
            }
            if (hwSeed.isNotEmpty()) {
                db.configOptionDao().insertOptions(hwSeed)
            }
            markHwApplied()
        }
    }

    suspend fun applyPresetsV16ParityPatchIfNeeded(
        isApplied: () -> Boolean,
        markApplied: () -> Unit
    ) {
        if (isApplied()) return
        val additions = listOf(
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MONITOR_SIZE, optionValue = "17\""),
            ConfigOptionEntity(category = BranchPresets.OPT_MODEL, itemGroup = "کیس | Green", optionValue = "Ava Plus")
        )
        db.configOptionDao().insertOptions(additions)
        markApplied()
    }

    /**
     * One-time v1.6 backfill for newly added unified hardware & Avision AV332U scanner presets
     * without overwriting user customizations.
     */
    suspend fun applyPresetsV16HwScannerBackfillIfNeeded(
        isApplied: () -> Boolean,
        markApplied: () -> Unit
    ) {
        if (isApplied()) return
        val legacyServerMap = mapOf(
            "SERVER_CPU_TYPE" to BranchPresets.HW_CPU_TYPE,
            "SERVER_CPU_SERIES" to BranchPresets.HW_CPU_SERIES,
            "SERVER_RAM_SIZE" to BranchPresets.HW_RAM_SIZE,
            "SERVER_STORAGE" to BranchPresets.HW_STORAGE,
            "SERVER_MOTHERBOARD" to BranchPresets.HW_MOTHERBOARD
        )
        val existing = db.configOptionDao().getAllOptionsOnce()
        val migratedLegacy = mutableListOf<ConfigOptionEntity>()
        existing.filter { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup in legacyServerMap.keys }
            .forEach { oldOpt ->
                val targetGroup = legacyServerMap[oldOpt.itemGroup] ?: return@forEach
                migratedLegacy.add(
                    ConfigOptionEntity(
                        category = BranchPresets.OPT_HARDWARE,
                        itemGroup = targetGroup,
                        optionValue = oldOpt.optionValue
                    )
                )
                db.configOptionDao().deleteOption(oldOpt)
            }
        if (migratedLegacy.isNotEmpty()) {
            db.configOptionDao().insertOptions(migratedLegacy)
        }
        val additions = listOf(
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_TYPE, optionValue = "Intel Core i5-7400"),
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_SERIES, optionValue = "Gen 7"),
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MOTHERBOARD, optionValue = "ASUS PRIME B760M-A"),
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MOTHERBOARD, optionValue = "ASUS PRIME Z270-A"),
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_TYPE, optionValue = "Intel Xeon E5-2650"),
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MOTHERBOARD, optionValue = "Intel 440BX Desktop Reference Platform"),
            ConfigOptionEntity(category = BranchPresets.OPT_MODEL, itemGroup = "اسکنر | Avision", optionValue = "AV332U")
        )
        db.configOptionDao().insertOptions(additions)
        markApplied()
    }

    suspend fun resetPresetsToDefault(
        categoryFilter: String? = null,
        itemGroupFilter: String? = null,
        itemGroupPrefix: String? = null
    ) {
        if (categoryFilter == null) {
            db.configOptionDao().deleteAllConfigOptions()
            AppDatabase.seedReusableHardwareOptions(db)
            return
        }
        val allDefaults = AppDatabase.buildDefaultConfigOptions().filter { it.category == categoryFilter }
        when {
            !itemGroupFilter.isNullOrBlank() -> {
                db.configOptionDao().deleteOptionsByCategoryAndGroup(categoryFilter, itemGroupFilter)
                val matching = allDefaults.filter { it.itemGroup == itemGroupFilter }
                if (matching.isNotEmpty()) db.configOptionDao().insertOptions(matching)
            }
            !itemGroupPrefix.isNullOrBlank() -> {
                db.configOptionDao().deleteOptionsByCategoryAndGroupLike(categoryFilter, itemGroupPrefix)
                val rawPrefix = itemGroupPrefix.removeSuffix("%")
                val matching = allDefaults.filter { it.itemGroup.startsWith(rawPrefix) }
                if (matching.isNotEmpty()) db.configOptionDao().insertOptions(matching)
            }
            else -> {
                db.configOptionDao().deleteOptionsByCategory(categoryFilter)
                if (allDefaults.isNotEmpty()) {
                    db.configOptionDao().insertOptions(allDefaults)
                }
            }
        }
    }

    /**
     * Scoped reset for a specific device type in the Brands & Models tab
     * (resets only the brands and models belonging to that device type without touching others).
     */
    suspend fun resetDeviceTypePresetsToDefault(
        brandGroups: List<String>,
        modelExactGroups: List<String> = emptyList(),
        modelGroupPrefixes: List<String> = emptyList()
    ) {
        val defaults = AppDatabase.buildDefaultConfigOptions()
        brandGroups.distinct().forEach { grp ->
            db.configOptionDao().deleteOptionsByCategoryAndGroup(BranchPresets.OPT_BRAND, grp)
        }
        modelExactGroups.distinct().forEach { grp ->
            db.configOptionDao().deleteOptionsByCategoryAndGroup(BranchPresets.OPT_MODEL, grp)
        }
        modelGroupPrefixes.distinct().forEach { prefix ->
            db.configOptionDao().deleteOptionsByCategoryAndGroupLike(BranchPresets.OPT_MODEL, prefix)
        }
        val rawPrefixes = modelGroupPrefixes.map { it.removeSuffix("%") }
        val toSeed = defaults.filter { opt ->
            (opt.category == BranchPresets.OPT_BRAND && opt.itemGroup in brandGroups) ||
                (opt.category == BranchPresets.OPT_MODEL && (
                    opt.itemGroup in modelExactGroups ||
                        rawPrefixes.any { opt.itemGroup.startsWith(it) }
                    ))
        }
        if (toSeed.isNotEmpty()) {
            db.configOptionDao().insertOptions(toSeed)
        }
    }

    suspend fun getAllOptionsOnce(): List<ConfigOptionEntity> =
        db.configOptionDao().getAllOptionsOnce()

    suspend fun getAllBranchesSnapshot(): List<BranchBackupPayload> {
        return db.branchDao().getAllBranchesOnce().mapNotNull { b -> getBranchSnapshot(b.id) }
    }

    // ==================== SNAPSHOT / CLEAR / RESTORE ====================
    suspend fun getBranchSnapshot(branchId: Long): BranchBackupPayload? {
        val branch = db.branchDao().getBranchById(branchId) ?: return null
        return BranchBackupPayload(
            branch = branch,
            locations = db.locationDao().getLocationsByBranchOnce(branchId),
            employees = db.employeeDao().getEmployeesByBranchOnce(branchId),
            assets = db.assetDao().getAssetsByBranchOnce(branchId),
            transfers = db.transferDao().getTransferLogsByBranchOnce(branchId),
            tickets = db.maintenanceDao().getTicketsByBranchOnce(branchId),
            maintenanceLogs = db.maintenanceLogDao().getMaintenanceLogsByBranchOnce(branchId),
            nodes = db.networkNodeDao().getAllNodesByBranchOnce(branchId),
            consumables = db.consumableDao().getConsumablesByBranchOnce(branchId),
            consumableIssues = db.consumableIssueDao().getIssuesByBranchOnce(branchId)
        )
    }

    /**
     * Backward-compatible overload mapping Boolean to 3-way UsbSyncConflictPolicy.
     */
    suspend fun mergeBranchPayload(
        incoming: BranchBackupPayload,
        preferIncomingOnConflict: Boolean
    ): BranchMergeStats = mergeBranchPayload(
        incoming = incoming,
        policy = if (preferIncomingOnConflict) UsbSyncConflictPolicy.PREFER_WINDOWS else UsbSyncConflictPolicy.SMART_MERGE
    )

    /**
     * Two-way smart merge of a branch payload (used by USB Sync with Windows Desktop).
     * Strictly honors 3-way conflict policy (SMART_MERGE / PREFER_WINDOWS / PREFER_ANDROID)
     * and clears stale foreign keys when assets/nodes/consumables are returned or freed.
     */
    suspend fun mergeBranchPayload(
        incoming: BranchBackupPayload,
        policy: UsbSyncConflictPolicy = UsbSyncConflictPolicy.SMART_MERGE
    ): BranchMergeStats {
        val incomingAlwaysWins = policy == UsbSyncConflictPolicy.PREFER_WINDOWS
        val localAlwaysWins = policy == UsbSyncConflictPolicy.PREFER_ANDROID

        val existingBranches = db.branchDao().getAllBranchesOnce()
        val incomingBaseName = BranchPresets.normalizeBranchBaseName(incoming.branch.branchName)
        val matchedBranch = existingBranches.firstOrNull {
            (incoming.branch.branchCode.isNotBlank() && it.branchCode.equals(incoming.branch.branchCode, ignoreCase = true)) ||
                it.branchName.equals(incoming.branch.branchName, ignoreCase = true) ||
                (incomingBaseName.isNotBlank() &&
                    BranchPresets.normalizeBranchBaseName(it.branchName).equals(incomingBaseName, ignoreCase = true))
        }

        var branchAdded = 0
        var branchMatched = 0
        val targetBranchId: Long
        if (matchedBranch == null) {
            targetBranchId = db.branchDao().insertBranch(incoming.branch.copy(id = 0L))
            branchAdded = 1
        } else {
            targetBranchId = matchedBranch.id
            branchMatched = 1
            if (incomingAlwaysWins) {
                db.branchDao().updateBranch(
                    matchedBranch.copy(
                        branchName = incoming.branch.branchName.ifBlank { matchedBranch.branchName },
                        branchCode = incoming.branch.branchCode.ifBlank { matchedBranch.branchCode },
                        province = incoming.branch.province.ifBlank { matchedBranch.province },
                        city = incoming.branch.city.ifBlank { matchedBranch.city },
                        orgTitle = incoming.branch.orgTitle.ifBlank { matchedBranch.orgTitle },
                        itOfficerName = incoming.branch.itOfficerName.ifBlank { matchedBranch.itOfficerName },
                        subnetPrefix = incoming.branch.subnetPrefix.ifBlank { matchedBranch.subnetPrefix },
                        secondarySubnetPrefix = incoming.branch.secondarySubnetPrefix,
                        secondaryBranchCode = incoming.branch.secondaryBranchCode
                    )
                )
            } else if (!localAlwaysWins) {
                val mergedBranch = matchedBranch.copy(
                    branchCode = matchedBranch.branchCode.ifBlank { incoming.branch.branchCode },
                    province = matchedBranch.province.ifBlank { incoming.branch.province },
                    city = matchedBranch.city.ifBlank { incoming.branch.city },
                    orgTitle = matchedBranch.orgTitle.ifBlank { incoming.branch.orgTitle },
                    itOfficerName = matchedBranch.itOfficerName.ifBlank { incoming.branch.itOfficerName },
                    subnetPrefix = matchedBranch.subnetPrefix.ifBlank { incoming.branch.subnetPrefix },
                    secondarySubnetPrefix = matchedBranch.secondarySubnetPrefix.ifBlank { incoming.branch.secondarySubnetPrefix },
                    secondaryBranchCode = matchedBranch.secondaryBranchCode.ifBlank { incoming.branch.secondaryBranchCode }
                )
                if (mergedBranch != matchedBranch) {
                    db.branchDao().updateBranch(mergedBranch)
                }
            }
        }

        // 1. Locations (keyed by normalized name)
        var locationsAdded = 0
        val existingLocs = db.locationDao().getLocationsByBranchOnce(targetBranchId)
            .associateBy { it.name.trim().lowercase(Locale.US) }
            .toMutableMap()
        incoming.locations.forEach { loc ->
            val key = loc.name.trim().lowercase(Locale.US)
            if (key.isBlank()) return@forEach
            val existing = existingLocs[key]
            if (existing == null) {
                val newId = db.locationDao().insertLocation(loc.copy(id = 0L, branchId = targetBranchId))
                existingLocs[key] = loc.copy(id = newId, branchId = targetBranchId)
                locationsAdded++
            } else if (incomingAlwaysWins) {
                db.locationDao().updateLocation(
                    existing.copy(
                        floor = loc.floor.ifBlank { existing.floor },
                        building = loc.building.ifBlank { existing.building },
                        roomCode = loc.roomCode.ifBlank { existing.roomCode },
                        isStorage = loc.isStorage
                    )
                )
            } else if (!localAlwaysWins) {
                val mergedLoc = existing.copy(
                    floor = existing.floor.ifBlank { loc.floor },
                    building = existing.building.ifBlank { loc.building },
                    roomCode = existing.roomCode.ifBlank { loc.roomCode }
                )
                if (mergedLoc != existing) {
                    db.locationDao().updateLocation(mergedLoc)
                }
            }
        }

        // 2. Employees (keyed by personnelNumber -> nationalCode -> fullName)
        var employeesAdded = 0
        var employeesUpdated = 0
        val currentEmps = db.employeeDao().getEmployeesByBranchOnce(targetBranchId).toMutableList()
        val empIdMap = mutableMapOf<Long, Long>()
        incoming.employees.forEach { incEmp ->
            val match = currentEmps.firstOrNull { ex ->
                (incEmp.personnelNumber.isNotBlank() && ex.personnelNumber.equals(incEmp.personnelNumber, ignoreCase = true)) ||
                    (incEmp.nationalCode.isNotBlank() && ex.nationalCode.equals(incEmp.nationalCode, ignoreCase = true)) ||
                    ex.fullName.trim().equals(incEmp.fullName.trim(), ignoreCase = true)
            }
            if (match == null) {
                val newId = db.employeeDao().insertEmployee(incEmp.copy(id = 0L, branchId = targetBranchId))
                val inserted = incEmp.copy(id = newId, branchId = targetBranchId)
                currentEmps.add(inserted)
                if (incEmp.id > 0L) empIdMap[incEmp.id] = newId
                employeesAdded++
            } else {
                if (incEmp.id > 0L) empIdMap[incEmp.id] = match.id
                if (!localAlwaysWins) {
                    val merged = if (incomingAlwaysWins) {
                        match.copy(
                            fullName = incEmp.fullName.ifBlank { match.fullName },
                            personnelNumber = incEmp.personnelNumber.ifBlank { match.personnelNumber },
                            nationalCode = incEmp.nationalCode.ifBlank { match.nationalCode },
                            defaultLocation = incEmp.defaultLocation.ifBlank { match.defaultLocation },
                            roleTitle = incEmp.roleTitle.ifBlank { match.roleTitle },
                            phoneNumber = incEmp.phoneNumber.ifBlank { match.phoneNumber },
                            extensionNumber = incEmp.extensionNumber.ifBlank { match.extensionNumber }
                        )
                    } else {
                        val mergedRole = if (match.roleTitle.isBlank() || match.roleTitle == "کارشناس اداری") {
                            incEmp.roleTitle.ifBlank { match.roleTitle }
                        } else {
                            match.roleTitle
                        }
                        match.copy(
                            personnelNumber = match.personnelNumber.ifBlank { incEmp.personnelNumber },
                            nationalCode = match.nationalCode.ifBlank { incEmp.nationalCode },
                            defaultLocation = match.defaultLocation.ifBlank { incEmp.defaultLocation },
                            roleTitle = mergedRole,
                            phoneNumber = match.phoneNumber.ifBlank { incEmp.phoneNumber },
                            extensionNumber = match.extensionNumber.ifBlank { incEmp.extensionNumber }
                        )
                    }
                    if (merged != match) {
                        db.employeeDao().updateEmployee(merged)
                        val idx = currentEmps.indexOfFirst { it.id == match.id }
                        if (idx >= 0) currentEmps[idx] = merged
                        employeesUpdated++
                    }
                }
            }
        }

        // 3. Assets (keyed by normalized assetCode)
        var assetsAdded = 0
        var assetsUpdated = 0
        val returnedToStorageAssetIds = mutableSetOf<Long>()
        val currentAssets = db.assetDao().getAssetsByBranchOnce(targetBranchId)
            .associateBy { it.assetCode.trim().uppercase(Locale.US) }
            .toMutableMap()
        val assetIdMap = mutableMapOf<Long, Long>()
        incoming.assets.forEach { incAsset ->
            val key = incAsset.assetCode.trim().uppercase(Locale.US)
            if (key.isBlank()) return@forEach
            val isIncomingInStorage = incAsset.currentEmployeeName.isBlank() || incAsset.status.contains("انبار")
            val mappedEmpId = if (isIncomingInStorage) {
                null
            } else {
                incAsset.currentEmployeeId?.let { empIdMap[it] }
                    ?: currentEmps.firstOrNull {
                        it.fullName.equals(incAsset.currentEmployeeName.trim(), ignoreCase = true)
                    }?.id
            }

            val incomingRecency = maxOf(incAsset.updatedAt, incAsset.assignedDate, incAsset.lastMaintenanceDate ?: 0L)
            val sanitizedIncoming = incAsset.copy(
                currentEmployeeId = mappedEmpId,
                currentEmployeeName = if (isIncomingInStorage) "" else incAsset.currentEmployeeName.trim(),
                networkNode = if (isIncomingInStorage && incAsset.networkNode.isBlank()) "" else incAsset.networkNode.trim(),
                ipAddress = if (isIncomingInStorage && incAsset.ipAddress.isBlank()) "" else incAsset.ipAddress.trim(),
                secondaryIpAddress = if (BranchPresets.supportsDualIp(incAsset.category, incAsset.computerType)) {
                    if (isIncomingInStorage && incAsset.secondaryIpAddress.isBlank()) "" else incAsset.secondaryIpAddress.trim()
                } else {
                    ""
                },
                isNetworkEnabled = if (isIncomingInStorage && incAsset.networkNode.isBlank() && incAsset.ipAddress.isBlank()) {
                    false
                } else {
                    incAsset.isNetworkEnabled
                },
                updatedAt = incomingRecency
            )
            val match = currentAssets[key]
            if (match == null) {
                val newId = db.assetDao().insertAsset(
                    sanitizedIncoming.copy(
                        id = 0L,
                        branchId = targetBranchId
                    )
                )
                currentAssets[key] = sanitizedIncoming.copy(id = newId, branchId = targetBranchId)
                if (incAsset.id > 0L) assetIdMap[incAsset.id] = newId
                assetsAdded++
            } else {
                if (incAsset.id > 0L) assetIdMap[incAsset.id] = match.id
                val localRecency = maxOf(match.updatedAt, match.assignedDate, match.lastMaintenanceDate ?: 0L)
                val incomingIsNewer = incomingRecency > localRecency
                val shouldTakeIncoming = incomingAlwaysWins || (!localAlwaysWins && incomingIsNewer)
                if (shouldTakeIncoming) {
                    val updated = sanitizedIncoming.copy(
                        id = match.id,
                        branchId = targetBranchId,
                        updatedAt = maxOf(incomingRecency, localRecency)
                    )
                    if (updated != match) {
                        db.assetDao().updateAsset(updated)
                        currentAssets[key] = updated
                        assetsUpdated++
                        if (isIncomingInStorage && updated.networkNode.isBlank()) {
                            returnedToStorageAssetIds.add(match.id)
                        }
                    }
                }
            }
        }

        // 4. Network Nodes (keyed by nodeCode; status rank: active > faulty > reserved > idle)
        fun nodeStatusRank(status: String): Int = when (status.trim().lowercase(Locale.US)) {
            "active" -> 4
            "faulty" -> 3
            "reserved" -> 2
            else -> 1
        }

        var nodesAdded = 0
        var nodesUpdated = 0
        val incomingActiveAssetIds = mutableSetOf<Long>()
        val existingNodes = db.networkNodeDao().getAllNodesByBranchOnce(targetBranchId)
            .associateBy { it.nodeCode.trim().uppercase(Locale.US) }
            .toMutableMap()
        val newNodesToInsert = mutableListOf<NetworkNodeEntity>()
        incoming.nodes.forEach { incNode ->
            val key = incNode.nodeCode.trim().uppercase(Locale.US)
            if (key.isBlank()) return@forEach
            val normalizedStatus = incNode.status.trim().lowercase(Locale.US)
            val isNodeDetached = normalizedStatus == "idle" || normalizedStatus == "faulty"
            val mappedAssetId = if (isNodeDetached) {
                null
            } else {
                incoming.nodeAssetCodes[key]
                    ?.let { code -> currentAssets[code.trim().uppercase(Locale.US)]?.id }
                    ?: incNode.connectedAssetId?.let { assetIdMap[it] }
                    ?: currentAssets.values.firstOrNull { it.networkNode.equals(key, ignoreCase = true) }?.id
            }
            if (normalizedStatus == "active" && mappedAssetId != null) {
                incomingActiveAssetIds.add(mappedAssetId)
            }
            val match = existingNodes[key]
            if (match == null) {
                newNodesToInsert.add(
                    incNode.copy(
                        id = 0L,
                        branchId = targetBranchId,
                        connectedAssetId = mappedAssetId
                    )
                )
                nodesAdded++
            } else {
                val incRank = nodeStatusRank(incNode.status)
                val localRank = nodeStatusRank(match.status)
                val incomingHasData = normalizedStatus != "idle" || incNode.ipAddress.isNotBlank() || incNode.secondaryIpAddress.isNotBlank() || incNode.connectedDeviceTitle.isNotBlank()
                val localIsIdle = match.status == "idle" && match.ipAddress.isBlank() && match.secondaryIpAddress.isBlank() && match.connectedDeviceTitle.isBlank()
                val localLinkedReturnedToStorage = match.connectedAssetId != null && match.connectedAssetId in returnedToStorageAssetIds && isNodeDetached
                val shouldTakeIncoming = incomingAlwaysWins || (!localAlwaysWins && (localLinkedReturnedToStorage || incRank > localRank || (incomingHasData && localIsIdle)))
                if (shouldTakeIncoming) {
                    val updated = incNode.copy(
                        id = match.id,
                        branchId = targetBranchId,
                        connectedAssetId = mappedAssetId
                    )
                    if (updated != match) {
                        db.networkNodeDao().updateNode(updated)
                        existingNodes[key] = updated
                        nodesUpdated++
                    }
                }
            }
        }
        if (newNodesToInsert.isNotEmpty()) {
            db.networkNodeDao().insertNodes(newNodesToInsert)
        } else if (matchedBranch == null && incoming.nodes.isEmpty()) {
            // Newly synced branch without nodes -> seed standard Patch Panels A..F
            nodesAdded += seedDefaultPatchPanelsForBranch(targetBranchId)
        }

        // Reconcile any node still pointing to an asset that just returned to storage (preserving Pass-Through partner if present)
        if (returnedToStorageAssetIds.isNotEmpty()) {
            val postMergeNodes = db.networkNodeDao().getAllNodesByBranchOnce(targetBranchId)
            postMergeNodes.forEach { n ->
                val linkedId = n.connectedAssetId
                if (linkedId != null && linkedId in returnedToStorageAssetIds && linkedId !in incomingActiveAssetIds) {
                    reconcileNetworkNode(targetBranchId, n.nodeCode)
                    nodesUpdated++
                }
            }
        }

        // 5. Maintenance Tickets (keyed by ticketNumber, with legacy normalization & recency/rank check)
        fun normalizeTicketStatus(status: String): String = when (status.trim()) {
            "ارسال به بیرون" -> "در حال تعمیر"
            else -> status.trim().ifBlank { "در انتظار تعمیر" }
        }

        fun normalizeRepairLocation(loc: String): String = when (loc.trim()) {
            "در شعبه", "" -> "درون‌سازمانی"
            "ارسال به بیرون" -> "برون‌سپاری"
            else -> loc.trim()
        }

        fun ticketStatusRank(status: String): Int = when (normalizeTicketStatus(status)) {
            "تکمیل شده" -> 3
            "در حال تعمیر" -> 2
            else -> 1
        }

        fun isIncomingTicketNewer(existing: MaintenanceTicketEntity, inc: MaintenanceTicketEntity): Boolean {
            val incRank = ticketStatusRank(inc.status)
            val localRank = ticketStatusRank(existing.status)
            if (incRank > localRank) return true
            if (incRank < localRank) return false
            val incTime = maxOf(inc.returnDate ?: 0L, inc.sentDate)
            val localTime = maxOf(existing.returnDate ?: 0L, existing.sentDate)
            if (incTime > localTime) return true
            return existing.solutionNotes.isBlank() && inc.solutionNotes.isNotBlank()
        }

        var ticketsAdded = 0
        var ticketsUpdated = 0
        val existingTickets = db.maintenanceDao().getTicketsByBranchOnce(targetBranchId)
            .associateBy { it.ticketNumber.trim().uppercase(Locale.US) }
        val ticketIdMap = mutableMapOf<Long, Long>()
        incoming.tickets.forEach { rawTk ->
            val incTk = rawTk.copy(
                status = normalizeTicketStatus(rawTk.status),
                repairLocation = normalizeRepairLocation(rawTk.repairLocation)
            )
            val key = incTk.ticketNumber.trim().uppercase(Locale.US)
            val mappedAssetId = assetIdMap[incTk.assetId]
                ?: currentAssets[incTk.assetCode.trim().uppercase(Locale.US)]?.id
                ?: 0L
            val match = existingTickets[key]
            if (match == null) {
                val newId = db.maintenanceDao().insertTicket(
                    incTk.copy(id = 0L, branchId = targetBranchId, assetId = mappedAssetId)
                )
                if (incTk.id > 0L) ticketIdMap[incTk.id] = newId
                ticketsAdded++
            } else {
                if (incTk.id > 0L) ticketIdMap[incTk.id] = match.id
                val shouldTakeIncoming = incomingAlwaysWins || (!localAlwaysWins && isIncomingTicketNewer(match, incTk))
                if (shouldTakeIncoming) {
                    val updated = incTk.copy(
                        id = match.id,
                        branchId = targetBranchId,
                        assetId = if (mappedAssetId > 0L) mappedAssetId else match.assetId
                    )
                    if (updated != match) {
                        db.maintenanceDao().updateTicket(updated)
                        ticketsUpdated++
                    }
                }
            }
        }

        // 6. Transfer Logs (deduplicated by assetCode + transferDate + toLocation; skip orphans when asset missing)
        var transfersAdded = 0
        val existingTransfers = db.transferDao().getTransferLogsByBranchOnce(targetBranchId)
            .map { "${it.assetCode}|${it.transferDate}|${it.toLocation}" }
            .toMutableSet()
        incoming.transfers.forEach { tr ->
            val sig = "${tr.assetCode}|${tr.transferDate}|${tr.toLocation}"
            if (sig !in existingTransfers) {
                val mappedAssetId = assetIdMap[tr.assetId]
                    ?: currentAssets[tr.assetCode.trim().uppercase(Locale.US)]?.id
                if (mappedAssetId != null && mappedAssetId > 0L) {
                    db.transferDao().insertTransferLog(
                        tr.copy(
                            id = 0L,
                            branchId = targetBranchId,
                            assetId = mappedAssetId,
                            fromEmployeeId = tr.fromEmployeeId?.let { empIdMap[it] },
                            toEmployeeId = tr.toEmployeeId?.let { empIdMap[it] }
                        )
                    )
                    existingTransfers.add(sig)
                    transfersAdded++
                }
            }
        }

        // 7. Maintenance Logs (deduplicated by assetCode + loggedAt + actionTitle)
        var maintenanceLogsAdded = 0
        val existingMLogs = db.maintenanceLogDao().getMaintenanceLogsByBranchOnce(targetBranchId)
            .map { "${it.assetCode}|${it.loggedAt}|${it.actionTitle}" }
            .toMutableSet()
        val logsToInsert = mutableListOf<MaintenanceLogs>()
        incoming.maintenanceLogs.forEach { log ->
            val sig = "${log.assetCode}|${log.loggedAt}|${log.actionTitle}"
            if (sig !in existingMLogs) {
                val mappedAssetId = assetIdMap[log.assetId]
                    ?: currentAssets[log.assetCode.trim().uppercase(Locale.US)]?.id
                    ?: 0L
                logsToInsert.add(
                    log.copy(
                        id = 0L,
                        branchId = targetBranchId,
                        assetId = mappedAssetId,
                        ticketId = log.ticketId?.let { ticketIdMap[it] }
                    )
                )
                existingMLogs.add(sig)
                maintenanceLogsAdded++
            }
        }
        if (logsToInsert.isNotEmpty()) {
            db.maintenanceLogDao().insertMaintenanceLogs(logsToInsert)
        }

        // 8. Consumables (keyed by serialNumber first if present, else name||category matching desktop syncEngine.ts)
        var consumablesAdded = 0
        var consumablesUpdated = 0
        val existingConsList = db.consumableDao().getConsumablesByBranchOnce(targetBranchId)
        val existingConsByKey = existingConsList.associateBy { c ->
            if (c.serialNumber.isNotBlank()) "SN:${c.serialNumber.trim().uppercase(Locale.US)}"
            else "${c.name.trim().lowercase(Locale.US)}||${c.category.trim().lowercase(Locale.US)}"
        }.toMutableMap()
        val consumableIdMap = mutableMapOf<Long, Long>()
        incoming.consumables.forEach { c ->
            val key = if (c.serialNumber.isNotBlank()) "SN:${c.serialNumber.trim().uppercase(Locale.US)}"
            else "${c.name.trim().lowercase(Locale.US)}||${c.category.trim().lowercase(Locale.US)}"
            val isUnassignedConsumable = c.status != "تحویل به همکار" || c.currentEmployeeName.isBlank()
            val mappedHolderId = if (isUnassignedConsumable) {
                null
            } else {
                c.currentEmployeeId?.let { empIdMap[it] }
                    ?: currentEmps.firstOrNull {
                        it.fullName.equals(c.currentEmployeeName.trim(), ignoreCase = true)
                    }?.id
            }
            val sanitizedConsumable = c.copy(
                currentEmployeeId = mappedHolderId,
                currentEmployeeName = if (isUnassignedConsumable) "" else c.currentEmployeeName.trim()
            )
            val match = existingConsByKey[key]
            if (match == null) {
                val newId = db.consumableDao().insertConsumable(
                    sanitizedConsumable.copy(id = 0L, branchId = targetBranchId)
                )
                existingConsByKey[key] = sanitizedConsumable.copy(id = newId, branchId = targetBranchId)
                if (c.id > 0L) consumableIdMap[c.id] = newId
                consumablesAdded++
            } else {
                if (c.id > 0L) consumableIdMap[c.id] = match.id
                val shouldTakeIncoming = incomingAlwaysWins || (!localAlwaysWins && c.updatedAt > match.updatedAt)
                if (shouldTakeIncoming) {
                    val updated = sanitizedConsumable.copy(
                        id = match.id,
                        branchId = targetBranchId
                    )
                    if (updated != match) {
                        db.consumableDao().updateConsumable(updated)
                        existingConsByKey[key] = updated
                        consumablesUpdated++
                    }
                }
            }
        }

        // 9. Consumable Issuance Logs (deduplicated by serialNumber + consumableName + employeeName + issuedAt + quantity + actionType)
        var consumableIssuesAdded = 0
        val existingIssues = db.consumableIssueDao().getIssuesByBranchOnce(targetBranchId)
            .map { "${it.serialNumber.trim().uppercase(Locale.US)}|${it.consumableName.trim().lowercase(Locale.US)}|${it.employeeName.trim().lowercase(Locale.US)}|${it.issuedAt}|${it.quantity}|${it.actionType.trim().lowercase(Locale.US)}" }
            .toMutableSet()
        val issuesToInsert = mutableListOf<ConsumableIssueEntity>()
        incoming.consumableIssues.forEach { issue ->
            val sig = "${issue.serialNumber.trim().uppercase(Locale.US)}|${issue.consumableName.trim().lowercase(Locale.US)}|${issue.employeeName.trim().lowercase(Locale.US)}|${issue.issuedAt}|${issue.quantity}|${issue.actionType.trim().lowercase(Locale.US)}"
            if (sig !in existingIssues) {
                val mappedConsId = consumableIdMap[issue.consumableId]
                    ?: existingConsByKey.values.firstOrNull {
                        (issue.serialNumber.isNotBlank() && it.serialNumber.equals(issue.serialNumber.trim(), ignoreCase = true)) ||
                            it.name.equals(issue.consumableName.trim(), ignoreCase = true)
                    }?.id
                    ?: 0L
                val mappedEmpId = issue.employeeId?.let { empIdMap[it] }
                    ?: currentEmps.firstOrNull { it.fullName.equals(issue.employeeName.trim(), ignoreCase = true) }?.id
                val mappedAssetId = issue.assetId?.let { assetIdMap[it] }
                    ?: currentAssets[issue.assetCode.trim().uppercase(Locale.US)]?.id
                issuesToInsert.add(
                    issue.copy(
                        id = 0L,
                        branchId = targetBranchId,
                        consumableId = mappedConsId,
                        employeeId = mappedEmpId,
                        assetId = mappedAssetId
                    )
                )
                existingIssues.add(sig)
                consumableIssuesAdded++
            }
        }
        if (issuesToInsert.isNotEmpty()) {
            db.consumableIssueDao().insertIssues(issuesToInsert)
        }

        return BranchMergeStats(
            targetBranchId = targetBranchId,
            branchAdded = branchAdded,
            branchMatched = branchMatched,
            locationsAdded = locationsAdded,
            employeesAdded = employeesAdded,
            employeesUpdated = employeesUpdated,
            assetsAdded = assetsAdded,
            assetsUpdated = assetsUpdated,
            nodesAdded = nodesAdded,
            nodesUpdated = nodesUpdated,
            ticketsAdded = ticketsAdded,
            ticketsUpdated = ticketsUpdated,
            transfersAdded = transfersAdded,
            maintenanceLogsAdded = maintenanceLogsAdded,
            consumablesAdded = consumablesAdded,
            consumablesUpdated = consumablesUpdated,
            consumableIssuesAdded = consumableIssuesAdded
        )
    }

    suspend fun importBranchSnapshot(payload: BranchBackupPayload): Long {
        val newBranchId = db.branchDao().insertBranch(
            payload.branch.copy(id = 0L, createdAt = System.currentTimeMillis())
        )

        val locToInsert = payload.locations.map { it.copy(id = 0L, branchId = newBranchId) }
        if (locToInsert.isNotEmpty()) db.locationDao().insertLocations(locToInsert)

        val empIdMap = mutableMapOf<Long, Long>()
        payload.employees.forEach { emp ->
            val newId = db.employeeDao().insertEmployee(emp.copy(id = 0L, branchId = newBranchId))
            empIdMap[emp.id] = newId
        }

        val assetIdMap = mutableMapOf<Long, Long>()
        val assetIdByCode = mutableMapOf<String, Long>()
        payload.assets.forEach { asset ->
            val mappedEmpId = asset.currentEmployeeId?.let { empIdMap[it] }
            val newId = db.assetDao().insertAsset(
                asset.copy(id = 0L, branchId = newBranchId, currentEmployeeId = mappedEmpId)
            )
            assetIdMap[asset.id] = newId
            if (asset.assetCode.isNotBlank()) {
                assetIdByCode[asset.assetCode.trim().uppercase(Locale.US)] = newId
            }
        }

        payload.transfers.forEach { log ->
            val mappedAssetId = assetIdMap[log.assetId]
                ?: assetIdByCode[log.assetCode.trim().uppercase(Locale.US)]
                ?: 0L
            db.transferDao().insertTransferLog(
                log.copy(
                    id = 0L,
                    branchId = newBranchId,
                    assetId = mappedAssetId,
                    fromEmployeeId = log.fromEmployeeId?.let { empIdMap[it] },
                    toEmployeeId = log.toEmployeeId?.let { empIdMap[it] }
                )
            )
        }

        val ticketIdMap = mutableMapOf<Long, Long>()
        payload.tickets.forEach { t ->
            val newTicketId = db.maintenanceDao().insertTicket(
                t.copy(
                    id = 0L,
                    branchId = newBranchId,
                    assetId = assetIdMap[t.assetId]
                        ?: assetIdByCode[t.assetCode.trim().uppercase(Locale.US)]
                        ?: 0L
                )
            )
            if (t.id > 0L) ticketIdMap[t.id] = newTicketId
        }

        if (payload.maintenanceLogs.isNotEmpty()) {
            val mappedLogs = payload.maintenanceLogs.map { log ->
                log.copy(
                    id = 0L,
                    branchId = newBranchId,
                    assetId = assetIdMap[log.assetId]
                        ?: assetIdByCode[log.assetCode.trim().uppercase(Locale.US)]
                        ?: 0L,
                    ticketId = log.ticketId?.let { ticketIdMap[it] }
                )
            }
            db.maintenanceLogDao().insertMaintenanceLogs(mappedLogs)
        }

        val nodesToInsert = payload.nodes.map { n ->
            val key = n.nodeCode.trim().uppercase(Locale.US)
            val resolvedAssetId = payload.nodeAssetCodes[key]
                ?.let { code -> assetIdByCode[code.trim().uppercase(Locale.US)] }
                ?: n.connectedAssetId?.let { assetIdMap[it] }
            n.copy(
                id = 0L,
                branchId = newBranchId,
                connectedAssetId = resolvedAssetId
            )
        }
        if (nodesToInsert.isNotEmpty()) db.networkNodeDao().insertNodes(nodesToInsert)

        val consumableIdMap = mutableMapOf<Long, Long>()
        payload.consumables.forEach { c ->
            val newConsId = db.consumableDao().insertConsumable(
                c.copy(
                    id = 0L,
                    branchId = newBranchId,
                    currentEmployeeId = c.currentEmployeeId?.let { empIdMap[it] }
                )
            )
            if (c.id > 0L) consumableIdMap[c.id] = newConsId
        }

        if (payload.consumableIssues.isNotEmpty()) {
            val mappedIssues = payload.consumableIssues.map { issue ->
                issue.copy(
                    id = 0L,
                    branchId = newBranchId,
                    consumableId = consumableIdMap[issue.consumableId] ?: 0L,
                    employeeId = issue.employeeId?.let { empIdMap[it] },
                    assetId = issue.assetId?.let { assetIdMap[it] }
                        ?: assetIdByCode[issue.assetCode.trim().uppercase(Locale.US)]
                )
            }
            db.consumableIssueDao().insertIssues(mappedIssues)
        }

        return newBranchId
    }

    suspend fun clearBranchData(branchId: Long) {
        db.assetDao().deleteAssetsByBranch(branchId)
        db.employeeDao().deleteEmployeesByBranch(branchId)
        db.transferDao().deleteTransfersByBranch(branchId)
        db.maintenanceDao().deleteTicketsByBranch(branchId)
        db.maintenanceLogDao().deleteMaintenanceLogsByBranch(branchId)
        db.consumableIssueDao().deleteIssuesByBranch(branchId)
        db.consumableDao().deleteConsumablesByBranch(branchId)
        db.networkNodeDao().resetAllNodesToIdle(branchId)
    }

    suspend fun resetEntireApp() {
        db.branchDao().deleteAllBranches()
        db.configOptionDao().deleteAllConfigOptions()
        AppDatabase.seedReusableHardwareOptions(db)
    }
}

data class BranchBackupPayload(
    val branch: BranchEntity,
    val locations: List<LocationEntity>,
    val employees: List<EmployeeEntity>,
    val assets: List<Assets>,
    val transfers: List<AssetTransferLogEntity>,
    val tickets: List<MaintenanceTicketEntity>,
    val maintenanceLogs: List<MaintenanceLogs> = emptyList(),
    val nodes: List<NetworkNodes>,
    val consumables: List<ConsumableEntity>,
    val consumableIssues: List<ConsumableIssueEntity> = emptyList(),
    val nodeAssetCodes: Map<String, String> = emptyMap()
)

data class BranchMergeStats(
    val targetBranchId: Long,
    val branchAdded: Int = 0,
    val branchMatched: Int = 0,
    val locationsAdded: Int = 0,
    val employeesAdded: Int = 0,
    val employeesUpdated: Int = 0,
    val assetsAdded: Int = 0,
    val assetsUpdated: Int = 0,
    val nodesAdded: Int = 0,
    val nodesUpdated: Int = 0,
    val ticketsAdded: Int = 0,
    val ticketsUpdated: Int = 0,
    val transfersAdded: Int = 0,
    val maintenanceLogsAdded: Int = 0,
    val consumablesAdded: Int = 0,
    val consumablesUpdated: Int = 0,
    val consumableIssuesAdded: Int = 0
)
