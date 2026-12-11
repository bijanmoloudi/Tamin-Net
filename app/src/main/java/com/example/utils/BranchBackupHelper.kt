package com.example.utils

import com.example.data.local.entities.*
import com.example.data.repository.BranchBackupPayload
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON serializer/deserializer for full branch backup & restore without extra dependencies.
 */
object BranchBackupHelper {

    private fun JSONObject.optFlexBoolean(key: String, default: Boolean = false): Boolean {
        if (!has(key) || isNull(key)) return default
        return when (val v = opt(key)) {
            is Boolean -> v
            is Number -> v.toInt() != 0
            is String -> when (v.trim().lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> default
            }
            else -> default
        }
    }

    fun toJsonString(payload: BranchBackupPayload): String {
        val root = toBranchJsonObject(payload)
        return root.toString(2)
    }

    fun toBranchJsonObject(payload: BranchBackupPayload): JSONObject {
        val root = JSONObject()
        root.put("schemaVersion", 9)
        root.put("exportedAt", System.currentTimeMillis())

        val b = payload.branch
        root.put("branch", JSONObject().apply {
            put("branchCode", b.branchCode)
            put("branchName", b.branchName)
            put("province", b.province)
            put("city", b.city)
            put("orgTitle", b.orgTitle)
            put("itOfficerName", b.itOfficerName)
            put("subnetPrefix", b.subnetPrefix)
            put("secondarySubnetPrefix", b.secondarySubnetPrefix)
            put("secondaryBranchCode", b.secondaryBranchCode)
            put("createdAt", b.createdAt)
        })

        root.put("locations", JSONArray().apply {
            payload.locations.forEach { loc ->
                put(JSONObject().apply {
                    put("name", loc.name)
                    put("floor", loc.floor)
                    put("building", loc.building)
                    put("roomCode", loc.roomCode)
                    put("isStorage", loc.isStorage)
                    put("isDefault", loc.isDefault)
                    put("locationType", loc.locationType.ifBlank { BranchPresets.inferLocationType(loc.name, loc.isStorage) })
                })
            }
        })

        root.put("employees", JSONArray().apply {
            payload.employees.forEach { emp ->
                put(JSONObject().apply {
                    put("id", emp.id)
                    put("fullName", emp.fullName)
                    put("personnelNumber", emp.personnelNumber)
                    put("nationalCode", emp.nationalCode)
                    put("defaultLocation", emp.defaultLocation)
                    put("roleTitle", emp.roleTitle)
                    put("phoneNumber", emp.phoneNumber)
                    put("extensionNumber", emp.extensionNumber)
                    put("createdAt", emp.createdAt)
                })
            }
        })

        root.put("assets", JSONArray().apply {
            payload.assets.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("assetCode", a.assetCode)
                    put("hasAssetTag", a.hasAssetTag)
                    put("category", a.category)
                    put("computerType", a.computerType)
                    put("brand", a.brand)
                    put("model", a.model)
                    put("screenSize", a.screenSize)
                    put("cpuType", a.cpuType)
                    put("cpuSeries", a.cpuSeries)
                    put("ramSize", a.ramSize)
                    put("storageDetails", a.storageDetails)
                    put("motherboard", a.motherboard)
                    put("caseName", a.caseName)
                    put("powerRating", a.powerRating)
                    put("serialNumber", a.serialNumber)
                    put("networkNode", a.networkNode)
                    val resolvedIpMode = if (BranchPresets.isDhcpMode(a.ipMode, a.ipAddress)) BranchPresets.IP_MODE_DHCP else BranchPresets.IP_MODE_STATIC
                    put("ipMode", resolvedIpMode)
                    put("hostName", a.hostName)
                    put("ipAddress", BranchPresets.normalizeIpValue(a.ipAddress))
                    put("secondaryIpAddress", if (resolvedIpMode == BranchPresets.IP_MODE_DHCP) "" else a.secondaryIpAddress)
                    put("macAddress", a.macAddress)
                    put("voipExtension", a.voipExtension)
                    put("isNetworkEnabled", a.isNetworkEnabled)
                    put("status", a.status)
                    put("currentEmployeeId", a.currentEmployeeId ?: JSONObject.NULL)
                    put("currentEmployeeName", a.currentEmployeeName)
                    put("currentLocationName", a.currentLocationName)
                    put("assignedDate", a.assignedDate)
                    put("notes", a.notes)
                    put("lastMaintenanceDate", a.lastMaintenanceDate ?: JSONObject.NULL)
                    put("updatedAt", a.updatedAt)
                })
            }
        })

        root.put("transfers", JSONArray().apply {
            payload.transfers.forEach { t ->
                put(JSONObject().apply {
                    put("assetId", t.assetId)
                    put("assetCode", t.assetCode)
                    put("fromEmployeeId", t.fromEmployeeId ?: JSONObject.NULL)
                    put("fromEmployeeName", t.fromEmployeeName ?: "")
                    put("toEmployeeId", t.toEmployeeId ?: JSONObject.NULL)
                    put("toEmployeeName", t.toEmployeeName ?: "")
                    put("fromLocation", t.fromLocation)
                    put("toLocation", t.toLocation)
                    put("transferDate", t.transferDate)
                    put("transferReason", t.transferReason)
                    put("documentNumber", t.documentNumber)
                })
            }
        })

        root.put("tickets", JSONArray().apply {
            payload.tickets.forEach { tk ->
                put(JSONObject().apply {
                    put("id", tk.id)
                    put("ticketNumber", tk.ticketNumber)
                    put("assetId", tk.assetId)
                    put("assetCode", tk.assetCode)
                    put("assetTitle", tk.assetTitle)
                    put("employeeName", tk.employeeName)
                    put("locationName", tk.locationName)
                    put("issueDescription", tk.issueDescription)
                    put("repairType", tk.repairType)
                    put("repairLocation", tk.repairLocation)
                    put("vendorOrServiceCenter", tk.vendorOrServiceCenter)
                    put("priority", tk.priority)
                    put("status", tk.status)
                    put("sentDate", tk.sentDate)
                    put("returnDate", tk.returnDate ?: JSONObject.NULL)
                    put("costAmount", tk.costAmount)
                    put("solutionNotes", tk.solutionNotes)
                })
            }
        })

        root.put("maintenanceLogs", JSONArray().apply {
            payload.maintenanceLogs.forEach { log ->
                put(JSONObject().apply {
                    put("assetId", log.assetId)
                    put("assetCode", log.assetCode)
                    put("ticketId", log.ticketId ?: JSONObject.NULL)
                    put("ticketNumber", log.ticketNumber)
                    put("actionTitle", log.actionTitle)
                    put("statusSnapshot", log.statusSnapshot)
                    put("technicianName", log.technicianName)
                    put("partsUsed", log.partsUsed)
                    put("costAmount", log.costAmount)
                    put("notes", log.notes)
                    put("loggedAt", log.loggedAt)
                })
            }
        })

        val assetCodeById = payload.assets.associate { it.id to it.assetCode }
        root.put("nodes", JSONArray().apply {
            payload.nodes.forEach { n ->
                val linkedCode = n.connectedAssetId?.let { assetCodeById[it] }
                    ?: payload.nodeAssetCodes[n.nodeCode.trim().uppercase()].orEmpty()
                put(JSONObject().apply {
                    put("patchPanel", n.patchPanel)
                    put("portNumber", n.portNumber)
                    put("nodeCode", n.nodeCode)
                    put("status", n.status)
                    put("connectedAssetId", n.connectedAssetId ?: JSONObject.NULL)
                    put("connectedAssetCode", linkedCode)
                    put("connectedDeviceTitle", n.connectedDeviceTitle)
                    put("hostName", n.hostName)
                    put("ipAddress", BranchPresets.normalizeIpValue(n.ipAddress))
                    put("secondaryIpAddress", if (BranchPresets.isDhcpIp(n.ipAddress)) "" else n.secondaryIpAddress)
                    put("vlan", n.vlan)
                    put("switchPort", n.switchPort)
                    put("locationOrUser", n.locationOrUser)
                    put("rackLocation", n.rackLocation)
                    put("secondaryConnectedAssetId", n.secondaryConnectedAssetId ?: JSONObject.NULL)
                    put("secondaryConnectedDeviceTitle", n.secondaryConnectedDeviceTitle)
                    put("secondaryAssetIpAddress", BranchPresets.normalizeIpValue(n.secondaryAssetIpAddress))
                })
            }
        })

        root.put("consumables", JSONArray().apply {
            payload.consumables.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("category", c.category)
                    put("compatibleModel", c.compatibleModel)
                    put("quantity", c.quantity)
                    put("minThreshold", c.minThreshold)
                    put("unit", c.unit)
                    put("notes", c.notes)
                    put("updatedAt", c.updatedAt)
                    put("serialNumber", c.serialNumber)
                    put("brand", c.brand)
                    put("model", c.model)
                    put("connectionType", c.connectionType)
                    put("status", c.status)
                    put("currentEmployeeId", c.currentEmployeeId ?: JSONObject.NULL)
                    put("currentEmployeeName", c.currentEmployeeName)
                    put("currentLocationName", c.currentLocationName)
                    put("currentAssetCode", c.currentAssetCode)
                    put("currentAssetTitle", c.currentAssetTitle)
                })
            }
        })

        root.put("consumableIssues", JSONArray().apply {
            payload.consumableIssues.forEach { issue ->
                put(JSONObject().apply {
                    put("consumableId", issue.consumableId)
                    put("consumableName", issue.consumableName)
                    put("category", issue.category)
                    put("unit", issue.unit)
                    put("quantity", issue.quantity)
                    put("employeeId", issue.employeeId ?: JSONObject.NULL)
                    put("employeeName", issue.employeeName)
                    put("locationName", issue.locationName)
                    put("assetId", issue.assetId ?: JSONObject.NULL)
                    put("assetCode", issue.assetCode)
                    put("assetTitle", issue.assetTitle)
                    put("issuedAt", issue.issuedAt)
                    put("notes", issue.notes)
                    put("serialNumber", issue.serialNumber)
                    put("actionType", issue.actionType)
                    put("fromEmployeeName", issue.fromEmployeeName)
                })
            }
        })

        return root
    }

    fun fromJsonString(jsonStr: String): BranchBackupPayload {
        val root = JSONObject(jsonStr)
        return fromBranchJsonObject(root)
    }

    fun fromBranchJsonObject(root: JSONObject): BranchBackupPayload {
        val bObj = root.getJSONObject("branch")
        val branch = BranchEntity(
            branchCode = bObj.optString("branchCode", "0000"),
            branchName = bObj.optString("branchName", "شعبه بازیابی‌شده"),
            province = bObj.optString("province", BranchPresets.DEFAULT_PROVINCE),
            city = bObj.optString("city", ""),
            orgTitle = bObj.optString("orgTitle", "سازمان تأمین اجتماعی"),
            itOfficerName = bObj.optString("itOfficerName", ""),
            subnetPrefix = bObj.optString("subnetPrefix", "172.31."),
            secondarySubnetPrefix = bObj.optString("secondarySubnetPrefix", ""),
            secondaryBranchCode = bObj.optString("secondaryBranchCode", ""),
            createdAt = if (bObj.has("createdAt") && !bObj.isNull("createdAt")) {
                bObj.optLong("createdAt", System.currentTimeMillis())
            } else {
                System.currentTimeMillis()
            }
        )

        val locations = mutableListOf<LocationEntity>()
        val locArr = root.optJSONArray("locations") ?: JSONArray()
        for (i in 0 until locArr.length()) {
            val o = locArr.getJSONObject(i)
            val locName = o.optString("name")
            val isStorageVal = o.optFlexBoolean("isStorage", false)
            val rawType = o.optString("locationType", "").trim()
            val resolvedType = if (rawType in setOf("personnel", "technical", "storage")) {
                rawType
            } else {
                BranchPresets.inferLocationType(locName, isStorageVal)
            }
            locations.add(
                LocationEntity(
                    branchId = 0L,
                    name = locName,
                    floor = o.optString("floor", "همکف"),
                    building = o.optString("building", "ساختمان مرکزی"),
                    roomCode = o.optString("roomCode", ""),
                    isStorage = isStorageVal || resolvedType == "storage",
                    isDefault = o.optFlexBoolean("isDefault", false),
                    locationType = resolvedType
                )
            )
        }

        val employees = mutableListOf<EmployeeEntity>()
        val empArr = root.optJSONArray("employees") ?: JSONArray()
        for (i in 0 until empArr.length()) {
            val o = empArr.getJSONObject(i)
            employees.add(
                EmployeeEntity(
                    id = o.optLong("id", 0L),
                    branchId = 0L,
                    fullName = o.optString("fullName"),
                    personnelNumber = o.optString("personnelNumber"),
                    nationalCode = o.optString("nationalCode", ""),
                    defaultLocation = o.optString("defaultLocation", ""),
                    roleTitle = o.optString("roleTitle", "کارشناس اداری"),
                    phoneNumber = o.optString("phoneNumber", ""),
                    extensionNumber = o.optString("extensionNumber", ""),
                    createdAt = if (o.has("createdAt") && !o.isNull("createdAt")) {
                        o.optLong("createdAt", System.currentTimeMillis())
                    } else {
                        System.currentTimeMillis()
                    }
                )
            )
        }

        val assets = mutableListOf<AssetEntity>()
        val assetArr = root.optJSONArray("assets") ?: JSONArray()
        for (i in 0 until assetArr.length()) {
            val o = assetArr.getJSONObject(i)
            val parsedCode = o.optString("assetCode")
            val rawCategory = o.optString("category", "کامپیوتر")
            val rawSubType = o.optString("computerType", "")
            val (parsedCategory, parsedSubType) = BranchPresets.normalizeCategoryAndSubType(rawCategory, rawSubType)
            val parsedHasTag = if (o.has("hasAssetTag") && !o.isNull("hasAssetTag")) {
                o.optFlexBoolean("hasAssetTag", true)
            } else {
                !parsedCode.trim().startsWith("NT-", ignoreCase = true)
            }
            val rawIp = BranchPresets.normalizeIpValue(o.optString("ipAddress", ""))
            val rawIpMode = o.optString("ipMode", "").trim().uppercase()
            val parsedIpMode = when {
                rawIpMode == BranchPresets.IP_MODE_DHCP -> BranchPresets.IP_MODE_DHCP
                rawIpMode == BranchPresets.IP_MODE_STATIC -> if (BranchPresets.isDhcpIp(rawIp)) BranchPresets.IP_MODE_DHCP else BranchPresets.IP_MODE_STATIC
                BranchPresets.isDhcpIp(rawIp) -> BranchPresets.IP_MODE_DHCP
                rawIp.isBlank() -> BranchPresets.defaultIpModeForAsset(parsedCategory, parsedSubType)
                else -> BranchPresets.IP_MODE_STATIC
            }
            val parsedIp = if (parsedIpMode == BranchPresets.IP_MODE_DHCP) {
                BranchPresets.composeDhcpIp(BranchPresets.extractPlainIpForCopy(rawIp))
            } else {
                rawIp
            }
            val parsedSecondaryIp = if (BranchPresets.supportsDualIp(parsedCategory, parsedSubType) && parsedIpMode != BranchPresets.IP_MODE_DHCP) {
                o.optString("secondaryIpAddress", "")
            } else {
                ""
            }
            val parsedAssignedDate = if (o.isNull("assignedDate")) 0L else o.optLong("assignedDate", 0L)
            val parsedLastMaint = if (o.isNull("lastMaintenanceDate")) null else o.optLong("lastMaintenanceDate")
            val fallbackUpdatedAt = maxOf(parsedAssignedDate, parsedLastMaint ?: 0L)
            val parsedUpdatedAt = if (o.has("updatedAt") && !o.isNull("updatedAt")) {
                o.optLong("updatedAt", fallbackUpdatedAt)
            } else {
                fallbackUpdatedAt
            }
            assets.add(
                AssetEntity(
                    id = o.optLong("id", 0L),
                    branchId = 0L,
                    assetCode = parsedCode,
                    hasAssetTag = parsedHasTag,
                    category = parsedCategory,
                    computerType = parsedSubType,
                    brand = o.optString("brand", ""),
                    model = o.optString("model", ""),
                    screenSize = o.optString("screenSize", ""),
                    cpuType = o.optString("cpuType", ""),
                    cpuSeries = o.optString("cpuSeries", ""),
                    ramSize = o.optString("ramSize", ""),
                    storageDetails = o.optString("storageDetails", ""),
                    motherboard = o.optString("motherboard", ""),
                    caseName = o.optString("caseName", ""),
                    powerRating = o.optString("powerRating", ""),
                    serialNumber = o.optString("serialNumber", ""),
                    networkNode = o.optString("networkNode", ""),
                    ipMode = parsedIpMode,
                    hostName = BranchPresets.normalizeHostName(o.optString("hostName", "")),
                    ipAddress = parsedIp,
                    secondaryIpAddress = parsedSecondaryIp,
                    macAddress = o.optString("macAddress", ""),
                    voipExtension = o.optString("voipExtension", ""),
                    isNetworkEnabled = o.optFlexBoolean("isNetworkEnabled", false),
                    status = o.optString("status", "موجود در انبار"),
                    currentEmployeeId = if (o.isNull("currentEmployeeId")) null else o.optLong("currentEmployeeId"),
                    currentEmployeeName = o.optString("currentEmployeeName", ""),
                    currentLocationName = o.optString("currentLocationName", ""),
                    assignedDate = parsedAssignedDate,
                    notes = o.optString("notes", ""),
                    lastMaintenanceDate = parsedLastMaint,
                    updatedAt = parsedUpdatedAt
                )
            )
        }

        val transfers = mutableListOf<AssetTransferLogEntity>()
        val trArr = root.optJSONArray("transfers") ?: JSONArray()
        for (i in 0 until trArr.length()) {
            val o = trArr.getJSONObject(i)
            transfers.add(
                AssetTransferLogEntity(
                    branchId = 0L,
                    assetId = o.optLong("assetId", 0L),
                    assetCode = o.optString("assetCode"),
                    fromEmployeeId = if (o.isNull("fromEmployeeId")) null else o.optLong("fromEmployeeId"),
                    fromEmployeeName = o.optString("fromEmployeeName").ifBlank { null },
                    toEmployeeId = if (o.isNull("toEmployeeId")) null else o.optLong("toEmployeeId"),
                    toEmployeeName = o.optString("toEmployeeName").ifBlank { null },
                    fromLocation = o.optString("fromLocation", ""),
                    toLocation = o.optString("toLocation", ""),
                    transferDate = o.optLong("transferDate", System.currentTimeMillis()),
                    transferReason = o.optString("transferReason", ""),
                    documentNumber = o.optString("documentNumber", "")
                )
            )
        }

        val tickets = mutableListOf<MaintenanceTicketEntity>()
        val tkArr = root.optJSONArray("tickets") ?: JSONArray()
        for (i in 0 until tkArr.length()) {
            val o = tkArr.getJSONObject(i)
            tickets.add(
                MaintenanceTicketEntity(
                    id = o.optLong("id", 0L),
                    branchId = 0L,
                    ticketNumber = o.optString("ticketNumber"),
                    assetId = o.optLong("assetId", 0L),
                    assetCode = o.optString("assetCode", ""),
                    assetTitle = o.optString("assetTitle", ""),
                    employeeName = o.optString("employeeName", ""),
                    locationName = o.optString("locationName", ""),
                    issueDescription = o.optString("issueDescription", ""),
                    repairType = o.optString("repairType", "سخت‌افزاری"),
                    repairLocation = normalizeRepairLocation(o.optString("repairLocation", "درون‌سازمانی")),
                    vendorOrServiceCenter = o.optString("vendorOrServiceCenter", ""),
                    priority = o.optString("priority", "عادی"),
                    status = normalizeTicketStatus(o.optString("status", "در انتظار تعمیر")),
                    sentDate = o.optLong("sentDate", System.currentTimeMillis()),
                    returnDate = if (o.isNull("returnDate")) null else o.optLong("returnDate"),
                    costAmount = o.optLong("costAmount", 0L),
                    solutionNotes = o.optString("solutionNotes", "")
                )
            )
        }

        val maintenanceLogs = mutableListOf<MaintenanceLogs>()
        val mlArr = root.optJSONArray("maintenanceLogs") ?: JSONArray()
        for (i in 0 until mlArr.length()) {
            val o = mlArr.getJSONObject(i)
            maintenanceLogs.add(
                MaintenanceLogs(
                    branchId = 0L,
                    assetId = o.optLong("assetId", 0L),
                    assetCode = o.optString("assetCode", ""),
                    ticketId = if (o.isNull("ticketId")) null else o.optLong("ticketId"),
                    ticketNumber = o.optString("ticketNumber", ""),
                    actionTitle = o.optString("actionTitle", ""),
                    statusSnapshot = o.optString("statusSnapshot", ""),
                    technicianName = o.optString("technicianName", ""),
                    partsUsed = o.optString("partsUsed", ""),
                    costAmount = o.optLong("costAmount", 0L),
                    notes = o.optString("notes", ""),
                    loggedAt = o.optLong("loggedAt", System.currentTimeMillis())
                )
            )
        }

        val nodes = mutableListOf<NetworkNodeEntity>()
        val nodeAssetCodes = mutableMapOf<String, String>()
        val nArr = root.optJSONArray("nodes") ?: JSONArray()
        for (i in 0 until nArr.length()) {
            val o = nArr.getJSONObject(i)
            val nodeCode = o.optString("nodeCode", "A01")
            val assetCodeLink = if (o.isNull("connectedAssetCode")) "" else o.optString("connectedAssetCode", "").trim()
            if (assetCodeLink.isNotBlank()) {
                nodeAssetCodes[nodeCode.trim().uppercase()] = assetCodeLink
            }
            val parsedNodeIp = BranchPresets.normalizeIpValue(o.optString("ipAddress", ""))
            nodes.add(
                NetworkNodeEntity(
                    branchId = 0L,
                    patchPanel = o.optString("patchPanel", "A"),
                    portNumber = o.optInt("portNumber", 1),
                    nodeCode = nodeCode,
                    status = o.optString("status", "idle"),
                    connectedAssetId = if (o.isNull("connectedAssetId")) null else o.optLong("connectedAssetId"),
                    connectedDeviceTitle = o.optString("connectedDeviceTitle", ""),
                    hostName = BranchPresets.normalizeHostName(o.optString("hostName", "")),
                    ipAddress = parsedNodeIp,
                    secondaryIpAddress = if (BranchPresets.isDhcpIp(parsedNodeIp)) "" else o.optString("secondaryIpAddress", ""),
                    vlan = o.optString("vlan", ""),
                    switchPort = o.optString("switchPort", ""),
                    locationOrUser = o.optString("locationOrUser", ""),
                    rackLocation = o.optString("rackLocation", "رک سوئیچ‌ها"),
                    secondaryConnectedAssetId = if (o.isNull("secondaryConnectedAssetId")) null else o.optLong("secondaryConnectedAssetId"),
                    secondaryConnectedDeviceTitle = o.optString("secondaryConnectedDeviceTitle", ""),
                    secondaryAssetIpAddress = BranchPresets.normalizeIpValue(o.optString("secondaryAssetIpAddress", ""))
                )
            )
        }

        val consumables = mutableListOf<ConsumableEntity>()
        val cArr = root.optJSONArray("consumables") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            val o = cArr.getJSONObject(i)
            val rawStatus = o.optString("status", "موجود در انبار")
            val normalizedStatus = if (rawStatus == "مصرف‌شده / اسقاط") "خراب / اسقاط" else rawStatus
            consumables.add(
                ConsumableEntity(
                    id = o.optLong("id", 0L),
                    branchId = 0L,
                    name = o.optString("name"),
                    category = o.optString("category", "ماوس"),
                    compatibleModel = o.optString("compatibleModel", ""),
                    quantity = o.optInt("quantity", 1),
                    minThreshold = o.optInt("minThreshold", 0),
                    unit = o.optString("unit", "عدد"),
                    notes = o.optString("notes", ""),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    serialNumber = o.optString("serialNumber", ""),
                    brand = o.optString("brand", ""),
                    model = o.optString("model", ""),
                    connectionType = o.optString("connectionType", ""),
                    status = normalizedStatus,
                    currentEmployeeId = if (o.isNull("currentEmployeeId")) null else o.optLong("currentEmployeeId"),
                    currentEmployeeName = o.optString("currentEmployeeName", ""),
                    currentLocationName = o.optString("currentLocationName", ""),
                    currentAssetCode = o.optString("currentAssetCode", ""),
                    currentAssetTitle = o.optString("currentAssetTitle", "")
                )
            )
        }

        val consumableIssues = mutableListOf<ConsumableIssueEntity>()
        val ciArr = root.optJSONArray("consumableIssues") ?: JSONArray()
        for (i in 0 until ciArr.length()) {
            val o = ciArr.getJSONObject(i)
            consumableIssues.add(
                ConsumableIssueEntity(
                    branchId = 0L,
                    consumableId = o.optLong("consumableId", 0L),
                    consumableName = o.optString("consumableName", ""),
                    category = o.optString("category", ""),
                    unit = o.optString("unit", "عدد"),
                    quantity = o.optInt("quantity", 1),
                    employeeId = if (o.isNull("employeeId")) null else o.optLong("employeeId"),
                    employeeName = o.optString("employeeName", ""),
                    locationName = o.optString("locationName", ""),
                    assetId = if (o.isNull("assetId")) null else o.optLong("assetId"),
                    assetCode = o.optString("assetCode", ""),
                    assetTitle = o.optString("assetTitle", ""),
                    issuedAt = o.optLong("issuedAt", System.currentTimeMillis()),
                    notes = o.optString("notes", ""),
                    serialNumber = o.optString("serialNumber", ""),
                    actionType = o.optString("actionType", "تحویل به همکار"),
                    fromEmployeeName = o.optString("fromEmployeeName", "")
                )
            )
        }

        return BranchBackupPayload(
            branch = branch,
            locations = locations,
            employees = employees,
            assets = assets,
            transfers = transfers,
            tickets = tickets,
            maintenanceLogs = maintenanceLogs,
            nodes = nodes,
            consumables = consumables,
            consumableIssues = consumableIssues,
            nodeAssetCodes = nodeAssetCodes
        )
    }

    private fun normalizeRepairLocation(raw: String): String = when (raw.trim()) {
        "", "در شعبه" -> "درون‌سازمانی"
        "ارسال به بیرون" -> "برون‌سپاری"
        else -> raw.trim()
    }

    private fun normalizeTicketStatus(raw: String): String = when (raw.trim()) {
        "ارسال به بیرون" -> "در حال تعمیر"
        "" -> "در انتظار تعمیر"
        else -> raw.trim()
    }

    /**
     * Full cross-platform USB Sync Package (schema v9) shared between Android & Windows Desktop.
     * Supports syncing all branches + unlabeled equipment (hasAssetTag) + serial-tracked consumables & timelines + all ConfigOptions in one package.
     */
    fun toSyncPackageJson(
        branches: List<BranchBackupPayload>,
        configOptions: List<ConfigOptionEntity>,
        deviceName: String,
        platform: String = "android"
    ): String {
        val root = JSONObject()
        root.put("packageType", "taminnet_sync")
        root.put("schemaVersion", 9)
        root.put("platform", platform)
        root.put("sourcePlatform", platform.uppercase())
        root.put("deviceName", deviceName)
        root.put("sourceDevice", deviceName)
        root.put("exportedAt", System.currentTimeMillis())

        val branchesArr = JSONArray()
        branches.forEach { payload ->
            branchesArr.put(toBranchJsonObject(payload))
        }
        root.put("branches", branchesArr)

        val optsArr = JSONArray()
        configOptions.forEach { opt ->
            optsArr.put(JSONObject().apply {
                put("category", opt.category)
                put("itemGroup", opt.itemGroup)
                put("optionValue", opt.optionValue)
            })
        }
        root.put("configOptions", optsArr)
        return root.toString(2)
    }

    fun fromSyncPackageJson(jsonStr: String): SyncPackagePayload {
        val root = JSONObject(jsonStr)
        val resolvedPlatform = root.optString("platform", "").ifBlank {
            root.optString("sourcePlatform", "windows").lowercase()
        }
        val resolvedDevice = root.optString("sourceDevice", "").ifBlank {
            root.optString("deviceName", "تأمین نت ویندوز")
        }

        // Also gracefully accept a single-branch backup JSON file!
        if (!root.has("branches") && root.has("branch")) {
            return SyncPackagePayload(
                platform = resolvedPlatform.ifBlank { "unknown" },
                deviceName = resolvedDevice.ifBlank { "نسخه ویندوز / پشتیبان" },
                exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
                branches = listOf(fromBranchJsonObject(root)),
                configOptions = emptyList()
            )
        }

        val branchesList = mutableListOf<BranchBackupPayload>()
        val branchesArr = root.optJSONArray("branches") ?: JSONArray()
        for (i in 0 until branchesArr.length()) {
            branchesList.add(fromBranchJsonObject(branchesArr.getJSONObject(i)))
        }

        val optsList = mutableListOf<ConfigOptionEntity>()
        val optsArr = root.optJSONArray("configOptions") ?: JSONArray()
        for (i in 0 until optsArr.length()) {
            val o = optsArr.getJSONObject(i)
            val cat = o.optString("category", "")
            val valStr = o.optString("optionValue", "")
            if (cat.isNotBlank() && valStr.isNotBlank()) {
                val rawGroup = o.optString("itemGroup", "")
                val normalizedGroup = when {
                    rawGroup == "تجهیزات شبکه" -> "شبکه"
                    rawGroup.startsWith("تجهیزات شبکه | ") -> rawGroup.replaceFirst("تجهیزات شبکه | ", "شبکه | ")
                    else -> rawGroup
                }
                optsList.add(
                    ConfigOptionEntity(
                        category = cat,
                        itemGroup = normalizedGroup,
                        optionValue = valStr
                    )
                )
            }
        }

        return SyncPackagePayload(
            platform = resolvedPlatform.ifBlank { "windows" },
            deviceName = resolvedDevice.ifBlank { "تأمین نت ویندوز" },
            exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
            branches = branchesList,
            configOptions = optsList
        )
    }
}

data class SyncPackagePayload(
    val platform: String,
    val deviceName: String,
    val exportedAt: Long,
    val branches: List<BranchBackupPayload>,
    val configOptions: List<ConfigOptionEntity>
)

