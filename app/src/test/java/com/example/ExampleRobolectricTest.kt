package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entities.*
import com.example.data.repository.AssetRepository
import com.example.data.repository.BranchBackupPayload
import com.example.data.repository.ProtectedPresetException
import com.example.ui.dialogs.CameraCodeParser
import com.example.viewmodel.AppViewModel
import com.example.ui.dialogs.CameraScanTarget
import com.example.ui.theme.AppDarkMode
import com.example.ui.theme.AppFontScale
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.buildAppTypography
import com.example.utils.BranchBackupHelper
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.utils.EmployeeImportHelper
import com.example.utils.ExcelExportHelper
import com.example.utils.UsbSyncConflictPolicy
import com.example.utils.UsbSyncServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: AssetRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AssetRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches commercial Persian branding`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("تأمین نت", appName)
    }

    @Test
    fun `exact Jalali calendar conversion verifies well-known Persian dates`() {
        // Nowruz 1403 = 2024-03-20
        assertEquals(Triple(1403, 1, 1), DateUtils.gregorianToJalali(2024, 3, 20))
        // Nowruz 1404 = 2025-03-21
        assertEquals(Triple(1404, 1, 1), DateUtils.gregorianToJalali(2025, 3, 21))
        // 2024-12-21 = 1403/10/01 (Yalda / Dey 1)
        assertEquals(Triple(1403, 10, 1), DateUtils.gregorianToJalali(2024, 12, 21))
        // Persian <-> English digits
        assertEquals("172.31.10.5", DateUtils.toEnglishDigits("۱۷۲.۳۱.۱۰.۵"))
        assertEquals("۱۴۰۴/۰۱/۰۱", DateUtils.toPersianDigits("1404/01/01"))
    }

    @Test
    fun `fresh commercial database starts completely empty with zero fake records`() = runBlocking {
        assertTrue(repository.getAllBranchesOnce().isEmpty())
    }

    @Test
    fun `strict multi-branch isolation prevents data leakage between branches`() = runBlocking {
        val branchA = repository.createBranch(
            branch = BranchEntity(branchCode = "1010", branchName = "شعبه ۱ تهران", province = "تهران"),
            seedStandardLocations = true,
            seedDefaultPatchPanels = true
        )
        val branchB = repository.createBranch(
            branch = BranchEntity(branchCode = "2020", branchName = "شعبه ۲ اصفهان", province = "اصفهان"),
            seedStandardLocations = false,
            seedDefaultPatchPanels = false
        )

        // Add data to Branch A
        val empA = repository.saveEmployee(
            EmployeeEntity(branchId = branchA, fullName = "علی رضایی", personnelNumber = "1001", defaultLocation = "درآمد")
        )
        repository.saveAsset(
            AssetEntity(
                branchId = branchA,
                assetCode = "SSA-1010-PC-001",
                category = "کامپیوتر",
                brand = "Master Tech",
                model = "MP600",
                status = "فعال - تحویل",
                currentEmployeeId = empA,
                currentEmployeeName = "علی رضایی",
                currentLocationName = "درآمد",
                networkNode = "A01",
                ipAddress = "172.31.1.10",
                isNetworkEnabled = true
            )
        )
        repository.saveConsumable(
            ConsumableEntity(branchId = branchA, name = "کارتریج HP 05A", category = "کارتریج و تونر", quantity = 1, minThreshold = 3)
        )

        // Add distinct data to Branch B
        repository.saveAsset(
            AssetEntity(
                branchId = branchB,
                assetCode = "SSA-2020-PR-001",
                category = "چاپگر",
                brand = "HP",
                model = "M402dn",
                status = "موجود در انبار",
                currentLocationName = "انبار فناوری اطلاعات"
            )
        )

        // Verify Branch A sees ONLY Branch A data
        val assetsA = repository.getAssetsByBranch(branchA).first()
        assertEquals(1, assetsA.size)
        assertEquals("SSA-1010-PC-001", assetsA.first().assetCode)
        val locsA = repository.getLocationsByBranch(branchA).first()
        assertEquals(16, locsA.size)
        assertTrue(locsA.all { it.floor == "همکف" })
        assertTrue(locsA.none { it.name.contains("پذیرش") })
        assertTrue(locsA.any { it.name == "وصول حق بیمه" })
        assertTrue(locsA.any { it.name == "اتاق برق" })
        assertEquals(144, repository.getAllNodesByBranch(branchA).first().size)
        assertEquals(1, repository.getEmployeesByBranch(branchA).first().size)
        assertEquals(1, repository.getLowStockConsumables(branchA).first().size)

        // Verify Branch B sees ONLY Branch B data
        val assetsB = repository.getAssetsByBranch(branchB).first()
        assertEquals(1, assetsB.size)
        assertEquals("SSA-2020-PR-001", assetsB.first().assetCode)
        assertTrue(repository.getLocationsByBranch(branchB).first().isEmpty())
        assertTrue(repository.getAllNodesByBranch(branchB).first().isEmpty())
        assertTrue(repository.getEmployeesByBranch(branchB).first().isEmpty())
        assertTrue(repository.getConsumablesByBranch(branchB).first().isEmpty())
    }

    @Test
    fun `asset save syncs network node and editing does not create duplicate transfer logs`() = runBlocking {
        val branchId = repository.createBranch(
            branch = BranchEntity(branchCode = "3030", branchName = "شعبه ۳ شیراز"),
            seedDefaultPatchPanels = true
        )

        // Initial unassigned storage registration creates 0 transfer logs (desktop parity)
        val warehouseAssetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "SSA-3030-PC-001",
                category = "کامپیوتر",
                brand = "HP",
                model = "ProDesk",
                status = "موجود در انبار",
                currentLocationName = "انبار فناوری اطلاعات"
            )
        )
        assertEquals(0, repository.getLogsForAsset(branchId, warehouseAssetId).first().size)

        // Registering an assigned asset on node A03 creates exactly 1 initial transfer log and activates node A03
        val assignedAssetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "SSA-3030-PC-002",
                category = "کامپیوتر",
                brand = "HP",
                model = "ProDesk",
                status = "فعال - تحویل",
                currentEmployeeName = "علی رضایی",
                currentLocationName = "فناوری اطلاعات",
                networkNode = "A03",
                ipAddress = "172.31.3.25",
                isNetworkEnabled = true
            )
        )
        assertEquals(1, repository.getLogsForAsset(branchId, assignedAssetId).first().size)
        val nodeA03 = repository.getAllNodesByBranch(branchId).first().find { it.nodeCode == "A03" }
        assertNotNull(nodeA03)
        assertEquals("active", nodeA03?.status)
        assertEquals("172.31.3.25", nodeA03?.ipAddress)

        // Editing the asset moves it from A03 to A05 without creating duplicate transfer logs
        val existing = repository.getAssetById(assignedAssetId)!!
        repository.saveAsset(existing.copy(ramSize = "16 GB", networkNode = "A05", ipAddress = "172.31.3.30"))

        assertEquals(1, repository.getLogsForAsset(branchId, assignedAssetId).first().size)
        val nodesAfter = repository.getAllNodesByBranch(branchId).first()
        assertEquals("idle", nodesAfter.find { it.nodeCode == "A03" }?.status)
        assertEquals("active", nodesAfter.find { it.nodeCode == "A05" }?.status)
        assertEquals("172.31.3.30", nodesAfter.find { it.nodeCode == "A05" }?.ipAddress)
    }

    @Test
    fun `asset transfer to employee and return to storage properly updates logs and frees network node`() = runBlocking {
        val branchId = repository.createBranch(
            branch = BranchEntity(branchCode = "4040", branchName = "شعبه ۴ مشهد"),
            seedDefaultPatchPanels = true
        )
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "مریم محمدی", personnelNumber = "5544", defaultLocation = "مستمری‌ها")
        )
        val assetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "SSA-4040-PC-010",
                category = "کامپیوتر",
                brand = "Lenovo",
                model = "ThinkCentre",
                status = "موجود در انبار",
                currentLocationName = "انبار فناوری اطلاعات"
            )
        )

        // Transfer to employee on node A02
        val asset = repository.getAssetById(assetId)!!
        repository.transferAsset(
            asset = asset,
            newEmployeeId = empId,
            newEmployeeName = "مریم محمدی",
            newLocation = "مستمری‌ها",
            transferReason = "تخصیص به همکار",
            docNumber = "DOC-101",
            newNetworkNode = "A02",
            newIpAddress = "172.31.4.40"
        )

        val assigned = repository.getAssetById(assetId)!!
        assertEquals("فعال - تحویل", assigned.status)
        assertEquals(empId, assigned.currentEmployeeId)
        assertEquals("A02", assigned.networkNode)
        assertEquals("active", repository.getAllNodesByBranch(branchId).first().find { it.nodeCode == "A02" }?.status)

        // Return to storage frees node A02
        repository.transferAsset(
            asset = assigned,
            newEmployeeId = null,
            newEmployeeName = "",
            newLocation = "انبار فناوری اطلاعات",
            transferReason = "عودت به انبار IT",
            docNumber = "DOC-102"
        )

        val returned = repository.getAssetById(assetId)!!
        assertEquals("موجود در انبار", returned.status)
        assertNull(returned.currentEmployeeId)
        assertEquals("", returned.networkNode)
        assertEquals("idle", repository.getAllNodesByBranch(branchId).first().find { it.nodeCode == "A02" }?.status)
        assertEquals(2, repository.getLogsForAsset(branchId, assetId).first().size)
    }

    @Test
    fun `maintenance ticket lifecycle updates and restores asset status`() = runBlocking {
        val branchId = repository.createBranch(BranchEntity(branchCode = "5050", branchName = "شعبه ۵ تبریز"))
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "رضا کریمی", personnelNumber = "7788", defaultLocation = "درآمد")
        )
        val assetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "SSA-5050-PR-002",
                category = "چاپگر",
                brand = "HP",
                model = "P2035d",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "رضا کریمی",
                currentLocationName = "درآمد"
            )
        )

        val ticketId = repository.insertTicket(
            MaintenanceTicketEntity(
                branchId = branchId,
                ticketNumber = "TK-00001",
                assetId = assetId,
                assetCode = "SSA-5050-PR-002",
                assetTitle = "چاپگر HP P2035d",
                employeeName = "رضا کریمی",
                locationName = "درآمد",
                issueDescription = "گیر کردن کاغذ",
                repairType = "سخت‌افزاری",
                repairLocation = "درون‌سازمانی",
                status = "در انتظار تعمیر"
            )
        )

        assertEquals("در انتظار تعمیر", repository.getAssetById(assetId)?.status)
        assertEquals(1, repository.getOpenTicketCount(branchId).first())

        val createdTicket = repository.getTicketsByBranch(branchId).first().first { it.id == ticketId }
        repository.updateTicket(createdTicket.copy(status = "تکمیل شده", solutionNotes = "تعویض پیکاپ کاغذ"))

        assertEquals("فعال - تحویل", repository.getAssetById(assetId)?.status)
        assertEquals(0, repository.getOpenTicketCount(branchId).first())
        assertEquals(1, repository.getResolvedTicketCount(branchId).first())
    }

    @Test
    fun `consumables stock adjustment and low-stock detection work accurately`() = runBlocking {
        val branchId = repository.createBranch(BranchEntity(branchCode = "6060", branchName = "شعبه ۶ یزد"))
        val itemId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "باتری UPS 12V 9Ah",
                category = "باتری و برق",
                quantity = 3,
                minThreshold = 2
            )
        )

        assertTrue(repository.getLowStockConsumables(branchId).first().isEmpty())

        val item = repository.getConsumablesByBranch(branchId).first().first { it.id == itemId }
        repository.adjustConsumableQuantity(item, -1)

        val lowStock = repository.getLowStockConsumables(branchId).first()
        assertEquals(1, lowStock.size)
        assertEquals(2, lowStock.first().quantity)
    }

    @Test
    fun `branch JSON backup and restore preserves full relational integrity`() = runBlocking {
        val branchId = repository.createBranch(
            branch = BranchEntity(branchCode = "7070", branchName = "شعبه ۷ کرج", province = "البرز", itOfficerName = "مهندس حسینی"),
            seedStandardLocations = true,
            seedDefaultPatchPanels = true
        )
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "سارا احمدی", personnelNumber = "3210", defaultLocation = "مالی و حسابداری")
        )
        repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "SSA-7070-PC-001",
                category = "کامپیوتر",
                brand = "Master Tech",
                model = "MP500",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "سارا احمدی",
                currentLocationName = "مالی و حسابداری",
                networkNode = "A01",
                ipAddress = "172.31.7.15",
                isNetworkEnabled = true
            )
        )
        repository.saveConsumable(
            ConsumableEntity(branchId = branchId, name = "کارتریج HP 26A", category = "کارتریج و تونر", quantity = 4, minThreshold = 2)
        )

        val snapshot = repository.getBranchSnapshot(branchId)!!
        val json = BranchBackupHelper.toJsonString(snapshot)
        assertTrue(json.contains("شعبه ۷ کرج"))
        assertTrue(json.contains("SSA-7070-PC-001"))

        val parsed = BranchBackupHelper.fromJsonString(json)
        val restoredBranchId = repository.importBranchSnapshot(parsed)

        assertNotEquals(branchId, restoredBranchId)
        assertEquals(16, repository.getLocationsByBranch(restoredBranchId).first().size)
        assertEquals(144, repository.getAllNodesByBranch(restoredBranchId).first().size)
        assertEquals(1, repository.getEmployeesByBranch(restoredBranchId).first().size)
        val restoredAssets = repository.getAssetsByBranch(restoredBranchId).first()
        assertEquals(1, restoredAssets.size)
        assertEquals("SSA-7070-PC-001", restoredAssets.first().assetCode)
        assertNotNull(restoredAssets.first().currentEmployeeId)
        assertEquals(1, repository.getConsumablesByBranch(restoredBranchId).first().size)
    }

    private fun readXlsxEntry(file: File, entryName: String): String {
        ZipFile(file).use { zip ->
            val entry = zip.getEntry(entryName)
            assertNotNull("Missing XLSX entry $entryName in ${file.name}", entry)
            return zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).readText()
        }
    }

    @Test
    fun `excel xlsx export is genuine RTL print-ready OpenXML workbook with Persian fonts`() = runBlocking {
        val branch = BranchEntity(branchCode = "8080", branchName = "شعبه ۸ رشت", province = "گیلان", itOfficerName = "مهندس امینی")
        val asset = AssetEntity(
            branchId = 1L,
            assetCode = "8080/1001",
            category = "اسکنر",
            brand = "Kodak",
            model = "i2600",
            status = "فعال - تحویل",
            currentLocationName = "دبیرخانه"
        )
        val file = ExcelExportHelper.exportAssetsToExcel(context, branch, listOf(asset))
        assertNotNull(file)
        assertTrue(file!!.exists())
        assertTrue(file.name.endsWith(".xlsx"))

        val sheetXml = readXlsxEntry(file, "xl/worksheets/sheet1.xml")
        val stylesXml = readXlsxEntry(file, "xl/styles.xml")
        val workbookXml = readXlsxEntry(file, "xl/workbook.xml")

        assertTrue(sheetXml.contains("""rightToLeft="1""""))
        assertTrue(sheetXml.contains("""paperSize="9""""))
        assertTrue(sheetXml.contains("""fitToWidth="1""""))
        assertTrue(sheetXml.contains("شعبه ۸ رشت"))
        assertTrue(sheetXml.contains("8080/1001"))
        assertTrue(stylesXml.contains("B Titr"))
        assertTrue(stylesXml.contains("B Nazanin"))
        assertTrue(stylesXml.contains("Calibri"))
        assertTrue(workbookXml.contains("_xlnm.Print_Titles"))
    }

    @Test
    fun `room entities Assets NetworkNodes and MaintenanceLogs persist and query locally`() = runBlocking {
        val branchId = repository.createBranch(
            branch = BranchEntity(branchCode = "9090", branchName = "شعبه ۹ ساری"),
            seedDefaultPatchPanels = false
        )

        // 1. Direct NetworkNodes entity persistence via DAO
        val nodeId = db.networkNodeDao().insertNode(
            NetworkNodes(
                branchId = branchId,
                patchPanel = "B",
                portNumber = 7,
                nodeCode = "B07",
                status = "idle",
                vlan = "VLAN 20 (تلفن VoIP)",
                switchPort = "Gi0/7",
                rackLocation = "رک طبقه اول"
            )
        )
        assertTrue(nodeId > 0L)

        // 2. Direct Assets entity persistence & node sync
        val assetId = repository.saveAsset(
            Assets(
                branchId = branchId,
                assetCode = "SSA-9090-VP-007",
                category = "تلفن VoIP",
                brand = "Yealink",
                model = "T27G",
                voipExtension = "207",
                networkNode = "B07",
                ipAddress = "172.31.9.7",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentEmployeeName = "واحد مستمری‌ها",
                currentLocationName = "مستمری‌ها"
            )
        )
        val storedAsset = db.assetDao().getAssetById(assetId)
        assertNotNull(storedAsset)
        assertEquals("SSA-9090-VP-007", storedAsset?.assetCode)
        val syncedNode = db.networkNodeDao().getNodeByCode(branchId, "B07")
        assertEquals("active", syncedNode?.status)
        assertEquals(assetId, syncedNode?.connectedAssetId)

        // 3. MaintenanceLogs entity: automatic log on ticket + manual PM log + backup/restore
        val ticketId = repository.insertTicket(
            MaintenanceTicketEntity(
                branchId = branchId,
                ticketNumber = "TK-90901",
                assetId = assetId,
                assetCode = "SSA-9090-VP-007",
                assetTitle = "تلفن VoIP Yealink T27G",
                employeeName = "واحد مستمری‌ها",
                locationName = "مستمری‌ها",
                issueDescription = "قطعی خط داخلی",
                repairType = "شبکه",
                repairLocation = "درون‌سازمانی",
                status = "در انتظار تعمیر"
            )
        )
        val manualLogId = repository.insertMaintenanceLog(
            MaintenanceLogs(
                branchId = branchId,
                assetId = assetId,
                assetCode = "SSA-9090-VP-007",
                ticketId = ticketId,
                ticketNumber = "TK-90901",
                actionTitle = "تعویض پچ‌کورد و تست PoE",
                statusSnapshot = "در حال تعمیر",
                technicianName = "مهندس رضوی",
                partsUsed = "پچ‌کورد Cat6",
                costAmount = 150000L,
                notes = "پورت سوئیچ ریست و پچ‌کورد تعویض شد"
            )
        )
        assertTrue(manualLogId > 0L)

        val assetLogs = repository.getMaintenanceLogsForAsset(branchId, assetId).first()
        assertEquals(2, assetLogs.size)
        assertTrue(assetLogs.any { it.actionTitle == "تعویض پچ‌کورد و تست PoE" && it.partsUsed == "پچ‌کورد Cat6" })

        val ticketLogs = repository.getMaintenanceLogsForTicket(branchId, ticketId).first()
        assertEquals(2, ticketLogs.size)

        // Verify MaintenanceLogs round-trip in JSON backup & restore
        val snapshot = repository.getBranchSnapshot(branchId)!!
        assertEquals(2, snapshot.maintenanceLogs.size)
        val restoredBranchId = repository.importBranchSnapshot(BranchBackupHelper.fromJsonString(BranchBackupHelper.toJsonString(snapshot)))
        val restoredLogs = repository.getMaintenanceLogsByBranch(restoredBranchId).first()
        assertEquals(2, restoredLogs.size)
        assertTrue(restoredLogs.any { it.partsUsed == "پچ‌کورد Cat6" })
    }

    @Test
    fun `camera code parser normalizes standard 4-digit branch asset codes and extracts OCR serials`() {
        // Standard Social Security format: 4-digit branch code / 4+ digit asset number
        assertEquals("6810/1234", CameraCodeParser.normalizeCode("6810/1234", CameraScanTarget.ASSET_CODE, "6810"))
        // Persian digits + backslash
        assertEquals("6810/45678", CameraCodeParser.normalizeCode("۶۸۱۰\\۴۵۶۷۸", CameraScanTarget.ASSET_CODE, "6810"))
        // Hyphen separator normalized to slash
        assertEquals("6810/9876", CameraCodeParser.normalizeCode("6810-9876", CameraScanTarget.ASSET_CODE, "6810"))
        // Continuous digits starting with branch code auto-insert slash
        assertEquals("6810/1234", CameraCodeParser.normalizeCode("68101234", CameraScanTarget.ASSET_CODE, "6810"))
        // Custom asset code from another branch or legacy format is preserved without forcing active branch prefix
        assertEquals("1402/5588", CameraCodeParser.normalizeCode("1402/5588", CameraScanTarget.ASSET_CODE, "6810"))
        assertEquals("998877", CameraCodeParser.normalizeCode("۹۹۸۸۷۷", CameraScanTarget.ASSET_CODE, "6810"))

        // OCR candidate extraction for asset plates and serial numbers
        val plateText = "سازمان تامین اجتماعی\nکد اموال: ۶۸۱۰/۷۸۹۰۱\nS/N: CNB1K90421"
        val assetCandidates = CameraCodeParser.extractOcrCandidates(plateText, CameraScanTarget.ASSET_CODE, "6810")
        assertTrue(assetCandidates.contains("6810/78901"))

        val serialCandidates = CameraCodeParser.extractOcrCandidates(plateText, CameraScanTarget.SERIAL_NUMBER, "6810")
        assertTrue(serialCandidates.contains("CNB1K90421"))
    }

    @Test
    fun `smart device label parser extracts serial, brand and model together`() {
        val stickerText = """
            HP LaserJet M404dn
            Model: M404dn
            S/N: VNC3K84912
        """.trimIndent()
        val parsed = CameraCodeParser.parseSmartDeviceLabel(stickerText)
        assertEquals("VNC3K84912", parsed.serialNumber)
        assertEquals("HP", parsed.brand)
        assertTrue(parsed.model.contains("M404dn", ignoreCase = true))
    }

    @Test
    fun `english brand-scoped models, Celeron CPU, and default racks match requirements`() {
        // #9: English monitor brands (no Persian Samsung/LG)
        val monitorBrands = BranchPresets.brandsForCategory("مانیتور")
        assertTrue(monitorBrands.contains("Samsung"))
        assertTrue(monitorBrands.contains("LG"))
        assertFalse(monitorBrands.contains("سامسونگ"))
        assertFalse(monitorBrands.contains("ال جی"))

        // Brand-specific models (v1.6)
        val hpPrinterModels = BranchPresets.modelsForBrand("چاپگر", "HP")
        assertTrue(hpPrinterModels.any { it.contains("M402dn") })
        assertTrue(hpPrinterModels.none { it.contains("LBP6030") })

        val canonFaxModels = BranchPresets.modelsForBrand("فکس", "Canon")
        assertEquals(listOf("MF4870dn"), canonFaxModels)

        // Celeron CPU preset
        assertTrue(BranchPresets.cpuTypes.any { it.contains("Celeron") })

        // User-friendly default network racks (exact 4 in v1.6)
        assertEquals(4, BranchPresets.commonRacks.size)
        assertTrue(BranchPresets.commonRacks.contains("رک سوئیچ‌ها"))
        assertTrue(BranchPresets.commonRacks.contains("رک شعبه اصلی"))
        assertTrue(BranchPresets.commonRacks.contains("رک شعبه ادغامی"))
        assertTrue(BranchPresets.commonRacks.contains("رک دوربین نظارتی"))
    }

    @Test
    fun `PC Case asset stores motherboard and caseName and RTL Excel handover receipt includes signatures`() = runBlocking {
        val branch = BranchEntity(branchCode = "6810", branchName = "شعبه اردکان", province = "یزد", itOfficerName = "مهندس رضایی")
        val branchId = repository.createBranch(branch)
        val empId = repository.saveEmployee(
            EmployeeEntity(
                branchId = branchId,
                fullName = "بیژن مولودی",
                personnelNumber = "365290",
                nationalCode = "4440011223",
                defaultLocation = "فناوری اطلاعات",
                roleTitle = "مسئول فناوری اطلاعات"
            )
        )
        val assetId = repository.saveAsset(
            Assets(
                branchId = branchId,
                assetCode = "6810/3001",
                category = "کامپیوتر",
                computerType = "کیس",
                brand = "",
                model = "",
                caseName = "Green Pars Evo",
                motherboard = "Asus H610M-K",
                cpuType = "Celeron",
                cpuSeries = "Gen 12",
                ramSize = "8 GB",
                storageDetails = "256GB SSD",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "بیژن مولودی",
                currentLocationName = "فناوری اطلاعات"
            )
        )
        val saved = repository.getAssetById(assetId)!!
        assertEquals("Green Pars Evo", saved.caseName)
        assertEquals("Asus H610M-K", saved.motherboard)
        assertEquals("Celeron", saved.cpuType)

        // #6 & #2 (v3.0): Genuine RTL Print-Ready XLSX handover receipt with signatures
        val emp = repository.getEmployeesByBranch(branchId).first().first()
        val receiptFile = ExcelExportHelper.exportEmployeeAssetsToExcel(context, branch, emp, listOf(saved))
        assertNotNull(receiptFile)
        assertTrue(receiptFile!!.name.endsWith(".xlsx"))
        val receiptSheet = readXlsxEntry(receiptFile, "xl/worksheets/sheet1.xml")
        val receiptStyles = readXlsxEntry(receiptFile, "xl/styles.xml")
        assertTrue(receiptSheet.contains("""rightToLeft="1""""))
        assertTrue(receiptSheet.contains("""paperSize="9""""))
        assertTrue(receiptStyles.contains("B Nazanin"))
        assertTrue(receiptSheet.contains("امضاء تحویل‌گیرنده"))
        assertTrue(receiptSheet.contains("امضاء مسئول فناوری اطلاعات شعبه"))
        assertTrue(receiptSheet.contains("Green Pars Evo"))
        assertTrue(receiptSheet.contains("Asus H610M-K"))

        // #22 & #2 (v3.0): Network XLSX export excludes VLAN and Switch Port columns and is RTL print-ready
        val node = NetworkNodes(
            branchId = branchId,
            patchPanel = "A",
            portNumber = 1,
            nodeCode = "A01",
            status = "active",
            connectedDeviceTitle = "کیس Green Pars Evo",
            ipAddress = "172.31.11.45",
            rackLocation = "رک شعبه اصلی"
        )
        val netFile = ExcelExportHelper.exportNetworkNodesToExcel(context, branch, listOf(node))
        assertNotNull(netFile)
        assertTrue(netFile!!.name.endsWith(".xlsx"))
        val netSheet = readXlsxEntry(netFile, "xl/worksheets/sheet1.xml")
        assertTrue(netSheet.contains("""rightToLeft="1""""))
        assertFalse(netSheet.contains("VLAN"))
        assertFalse(netSheet.contains("پورت سوئیچ"))
        assertTrue(netSheet.contains("رک شعبه اصلی"))
    }

    @Test
    fun `bulk employee Excel CSV import parses Persian columns and skips duplicates`() {
        val csv = """
            نام و نام خانوادگی,شماره پرسنلی,کد ملی,شماره موبایل
            محمد حلوایی,۳۶۵۲۹۰,۴۴۴۹۹۸۸۷۷۶,۰۹۱۳۱۱۱۲۲۳۳
            سارا کریمی,365291,4449988777,09134445566
            محمد حلوایی,365290,4449988776,09131112233
        """.trimIndent()

        val result = EmployeeImportHelper.parseEmployeesFromBytes(
            branchId = 1L,
            rawBytes = csv.toByteArray(Charsets.UTF_8)
        )
        assertEquals(2, result.employees.size)
        assertEquals(1, result.skippedDuplicates)
        assertEquals("365290", result.employees[0].personnelNumber)
        assertEquals("4449988776", result.employees[0].nationalCode)
        assertEquals("09131112233", result.employees[0].phoneNumber)
    }

    @Test
    fun `config options manager supports editing and resetting to standard defaults`() = runBlocking {
        repository.resetPresetsToDefault(BranchPresets.OPT_RACK)
        val racks = repository.allOptions.first().filter { it.category == BranchPresets.OPT_RACK }
        assertEquals(4, racks.size)
        assertTrue(racks.any { it.optionValue == "رک شعبه اصلی" })

        val firstRack = racks.first()
        repository.updateOption(firstRack.copy(optionValue = "رک طبقه همکف"))
        val updated = repository.allOptions.first().filter { it.category == BranchPresets.OPT_RACK }
        assertTrue(updated.any { it.optionValue == "رک طبقه همکف" })

        repository.resetPresetsToDefault(BranchPresets.OPT_RACK)
        val restored = repository.allOptions.first().filter { it.category == BranchPresets.OPT_RACK }
        assertEquals(4, restored.size)
        assertFalse(restored.any { it.optionValue == "رک طبقه همکف" })
    }

    @Test
    fun `default branch creation seeds Patch Panels A through F with 24 ports each`() = runBlocking {
        val branchId = repository.createBranch(
            branch = BranchEntity(branchCode = "8670", branchName = "شعبه تست پچ‌پنل")
        )
        val nodes = repository.getAllNodesByBranch(branchId).first()
        assertEquals(144, nodes.size)
        val panels = nodes.map { it.patchPanel }.distinct().sorted()
        assertEquals(listOf("A", "B", "C", "D", "E", "F"), panels)
        panels.forEach { p ->
            val pNodes = nodes.filter { it.patchPanel == p }
            assertEquals(24, pNodes.size)
            assertTrue(pNodes.any { it.nodeCode == "${p}01" })
            assertTrue(pNodes.any { it.nodeCode == "${p}24" })
        }
    }

    @Test
    fun `smart label interactive tokens extract brand, model, serial and MAC cleanly`() {
        val denseSticker = """
            Univo Technology
            Model: UM2400
            S/N: UNV24K99812
            MAC: 00:1A:2B:3C:4D:5E
            220V 50Hz CE RoHS
        """.trimIndent()
        val parsed = CameraCodeParser.parseSmartDeviceLabel(fullText = denseSticker)
        assertEquals("Univo", parsed.brand)
        assertEquals("UM2400", parsed.model)
        assertEquals("UNV24K99812", parsed.serialNumber)
        assertEquals("00:1A:2B:3C:4D:5E", parsed.macAddress)

        val chips = CameraCodeParser.extractInteractiveLabelTokens(latinText = denseSticker)
        assertTrue(chips.contains("UM2400"))
        assertTrue(chips.contains("UNV24K99812"))
        assertTrue(chips.contains("00:1A:2B:3C:4D:5E"))
    }

    @Test
    fun `bidirectional USB sync smart merge combines Windows and Android records without duplicates`() = runBlocking {
        // 1. Existing Android branch with 1 employee + 1 PC Case (with motherboard & caseName)
        val branchId = repository.createBranch(
            branch = BranchEntity(branchCode = "8670", branchName = "شعبه اصلی", province = "تهران"),
            seedStandardLocations = true,
            seedDefaultPatchPanels = true
        )
        repository.saveEmployee(
            EmployeeEntity(
                branchId = branchId,
                fullName = "مهدی رضایی",
                personnelNumber = "1001",
                defaultLocation = "فناوری اطلاعات",
                phoneNumber = ""
            )
        )
        repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "8670/3533",
                category = "کامپیوتر",
                brand = "",
                computerType = "کیس",
                caseName = "Green Pars Evo",
                motherboard = "Asus H610M-K",
                cpuType = "Core i5",
                status = "موجود در انبار",
                currentLocationName = "انبار فناوری اطلاعات"
            )
        )

        // 2. Build incoming Windows SyncPackage for the SAME branchCode "8670"
        val incomingBranchPayload = BranchBackupPayload(
            branch = BranchEntity(
                branchCode = "8670",
                branchName = "شعبه اصلی",
                province = "تهران",
                itOfficerName = "مهندس کریمی"
            ),
            locations = emptyList(),
            employees = listOf(
                // Updates existing employee's empty phone number
                EmployeeEntity(
                    branchId = 0L,
                    fullName = "مهدی رضایی",
                    personnelNumber = "1001",
                    defaultLocation = "فناوری اطلاعات",
                    phoneNumber = "09121112233"
                ),
                // Adds a brand-new employee created on Windows
                EmployeeEntity(
                    branchId = 0L,
                    fullName = "زهرا نوری",
                    personnelNumber = "1002",
                    defaultLocation = "وصول حق بیمه"
                )
            ),
            assets = listOf(
                // Updates existing PC Case with RAM info and newer timestamp
                AssetEntity(
                    branchId = 0L,
                    assetCode = "8670/3533",
                    category = "کامپیوتر",
                    brand = "",
                    computerType = "کیس",
                    caseName = "Green Pars Evo",
                    motherboard = "Asus H610M-K",
                    cpuType = "Core i5",
                    ramSize = "16 GB",
                    status = "فعال - تحویل",
                    currentEmployeeName = "مهدی رضایی",
                    currentLocationName = "فناوری اطلاعات",
                    assignedDate = System.currentTimeMillis() + 5000L
                ),
                // Adds a new monitor created on Windows
                AssetEntity(
                    branchId = 0L,
                    assetCode = "8670/3534",
                    category = "مانیتور",
                    brand = "Univo",
                    model = "UM2400",
                    screenSize = "24 اینچ",
                    status = "فعال - تحویل",
                    currentEmployeeName = "زهرا نوری",
                    currentLocationName = "وصول حق بیمه"
                )
            ),
            transfers = emptyList(),
            tickets = emptyList(),
            maintenanceLogs = emptyList(),
            nodes = emptyList(),
            consumables = listOf(
                ConsumableEntity(
                    branchId = 0L,
                    name = "کارتریج HP 26A",
                    category = "کارتریج و تونر",
                    compatibleModel = "HP M402dn / M404dn",
                    quantity = 4,
                    minThreshold = 2,
                    unit = "عدد"
                )
            ),
            consumableIssues = listOf(
                ConsumableIssueEntity(
                    branchId = 0L,
                    consumableName = "کارتریج HP 26A",
                    category = "کارتریج و تونر",
                    unit = "عدد",
                    quantity = 1,
                    employeeName = "زهرا نوری",
                    locationName = "وصول حق بیمه",
                    assetCode = "8670/3534",
                    assetTitle = "چاپگر HP M404dn",
                    issuedAt = 1760000001000L,
                    notes = "تعویض کارتریج خالی"
                )
            )
        )

        // Round-trip through Schema v8 JSON serializer/deserializer first
        val json = BranchBackupHelper.toSyncPackageJson(
            branches = listOf(incomingBranchPayload),
            configOptions = listOf(
                ConfigOptionEntity(category = BranchPresets.OPT_BRAND, itemGroup = "مانیتور", optionValue = "BenQ")
            ),
            deviceName = "IT-Office-PC",
            platform = "windows"
        )
        assertTrue(json.contains("\"schemaVersion\": 9") || json.contains("\"schemaVersion\":9"))
        val parsed = BranchBackupHelper.fromSyncPackageJson(json)
        assertEquals("windows", parsed.platform)
        assertEquals("IT-Office-PC", parsed.deviceName)
        assertEquals(1, parsed.branches.size)
        assertEquals(1, parsed.branches.first().consumableIssues.size)
        assertEquals(1, parsed.configOptions.size)
        assertEquals(3, UsbSyncConflictPolicy.entries.size)

        val stats = repository.mergeBranchPayload(
            incoming = parsed.branches.first(),
            preferIncomingOnConflict = false
        )
        assertEquals(0, stats.branchAdded)
        assertEquals(1, stats.employeesAdded)
        assertEquals(1, stats.employeesUpdated)
        assertEquals(1, stats.assetsAdded)
        assertEquals(1, stats.assetsUpdated)
        assertEquals(1, stats.consumablesAdded)
        assertEquals(1, stats.consumableIssuesAdded)

        // Running the exact same merge a second time must create ZERO duplicate consumable issues
        val repeatStats = repository.mergeBranchPayload(
            incoming = parsed.branches.first(),
            preferIncomingOnConflict = false
        )
        assertEquals(0, repeatStats.consumableIssuesAdded)

        // Verify zero duplicates & merged values
        val mergedEmployees = repository.getEmployeesByBranch(branchId).first()
        assertEquals(2, mergedEmployees.size)
        assertEquals("09121112233", mergedEmployees.first { it.personnelNumber == "1001" }.phoneNumber)

        val mergedAssets = repository.getAssetsByBranch(branchId).first()
        assertEquals(2, mergedAssets.size)
        val mergedCase = mergedAssets.first { it.assetCode == "8670/3533" }
        assertEquals("16 GB", mergedCase.ramSize)
        assertEquals("Asus H610M-K", mergedCase.motherboard)
        assertEquals("Green Pars Evo", mergedCase.caseName)

        val mergedIssues = repository.getConsumableIssuesByBranch(branchId).first()
        assertEquals(1, mergedIssues.size)
        assertEquals("زهرا نوری", mergedIssues.first().employeeName)
        assertEquals("کارتریج HP 26A", mergedIssues.first().consumableName)
    }

    @Test
    fun `theme palettes dark modes and standard font scaling are configured properly`() {
        assertEquals(5, AppThemePalette.entries.size)
        assertEquals(3, AppDarkMode.entries.size)
        assertEquals(4, AppFontScale.entries.size)

        val stdTypo = buildAppTypography(AppFontScale.STANDARD.scale)
        val largeTypo = buildAppTypography(AppFontScale.LARGE.scale)
        assertEquals(13.5f, stdTypo.bodyMedium.fontSize.value, 0.01f)
        assertTrue(largeTypo.bodyMedium.fontSize.value > stdTypo.bodyMedium.fontSize.value)
    }

    @Test
    fun `consumable issuance logs recipient device date decrements stock restores on undo and exports RTL xlsx`() = runBlocking {
        val branch = BranchEntity(branchCode = "6810", branchName = "شعبه اردکان", province = "یزد", itOfficerName = "مهندس حیدری")
        val branchId = repository.createBranch(branch)
        val empId = repository.saveEmployee(
            EmployeeEntity(
                branchId = branchId,
                fullName = "حسین احمدی",
                personnelNumber = "4455",
                defaultLocation = "وصول حق بیمه"
            )
        )
        val printerId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6810/5511",
                category = "چاپگر",
                brand = "HP",
                model = "LaserJet M404dn",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "حسین احمدی",
                currentLocationName = "وصول حق بیمه"
            )
        )
        val consumableId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "کارتریج HP 59A",
                category = "کارتریج و تونر",
                compatibleModel = "HP M404dn",
                quantity = 5,
                minThreshold = 2,
                unit = "عدد"
            )
        )
        val consumable = repository.getConsumablesByBranch(branchId).first().first { it.id == consumableId }
        val printer = repository.getAssetById(printerId)!!

        val issueId = repository.issueConsumable(
            consumable = consumable,
            issue = ConsumableIssueEntity(
                branchId = branchId,
                consumableId = consumable.id,
                consumableName = consumable.name,
                category = consumable.category,
                unit = consumable.unit,
                quantity = 2,
                employeeId = empId,
                employeeName = "حسین احمدی",
                locationName = "وصول حق بیمه",
                assetId = printer.id,
                assetCode = printer.assetCode,
                assetTitle = "چاپگر HP LaserJet M404dn",
                notes = "تعویض کارتریج پرینتر واحد درآمد"
            )
        )
        assertTrue(issueId > 0L)

        // Stock decremented from 5 to 3
        val updatedConsumable = repository.getConsumablesByBranch(branchId).first().first { it.id == consumableId }
        assertEquals(3, updatedConsumable.quantity)

        val issues = repository.getConsumableIssuesByBranch(branchId).first()
        assertEquals(1, issues.size)
        val logged = issues.first()
        assertEquals("حسین احمدی", logged.employeeName)
        assertEquals("6810/5511", logged.assetCode)
        assertEquals(2, logged.quantity)

        // Export genuine RTL print-ready XLSX of consumable issuance history
        val xlsxFile = ExcelExportHelper.exportConsumableIssuesToExcel(
            context = context,
            branch = branch,
            issues = issues,
            reportTitle = "گزارش سوابق تحویل اقلام مصرفی — حسین احمدی"
        )
        assertNotNull(xlsxFile)
        assertTrue(xlsxFile!!.name.endsWith(".xlsx"))
        val sheetXml = readXlsxEntry(xlsxFile, "xl/worksheets/sheet1.xml")
        val stylesXml = readXlsxEntry(xlsxFile, "xl/styles.xml")
        val workbookXml = readXlsxEntry(xlsxFile, "xl/workbook.xml")
        assertTrue(sheetXml.contains("""rightToLeft="1""""))
        assertTrue(sheetXml.contains("""paperSize="9""""))
        assertTrue(sheetXml.contains("حسین احمدی"))
        assertTrue(sheetXml.contains("کارتریج "))
        assertTrue(sheetXml.contains("HP 59A"))
        assertTrue(sheetXml.contains("6810/5511"))
        assertTrue(sheetXml.contains("تأیید و امضای ریاست / معاونت شعبه"))
        assertTrue(stylesXml.contains("B Nazanin"))
        assertTrue(workbookXml.contains("_xlnm.Print_Titles"))

        // Undo issuance restores stock back from 3 to 5
        repository.deleteConsumableIssue(logged, restoreStock = true)
        assertTrue(repository.getConsumableIssuesByBranch(branchId).first().isEmpty())
        val restoredConsumable = repository.getConsumablesByBranch(branchId).first().first { it.id == consumableId }
        assertEquals(5, restoredConsumable.quantity)
    }

    @Test
    fun `v1_1 presets verify Yazd default, exact printer and monitor presets, units, job roles, and no POS`() {
        assertEquals("یزد", BranchPresets.DEFAULT_PROVINCE)
        assertEquals("یزد", BranchEntity(branchCode = "6810", branchName = "اردکان").province)

        // No POS category
        assertFalse(BranchPresets.assetCategories.contains("پوز / نوبت‌دهی"))

        // Printer brands: HP, G&B, Gplus (v1.6 exact presets)
        val printerBrands = BranchPresets.brandsForCategory("چاپگر")
        assertEquals(listOf("HP", "G&B", "Gplus"), printerBrands)
        val hpModels = BranchPresets.modelsForBrand("چاپگر", "HP")
        assertTrue(hpModels.contains("LaserJet P2014"))
        assertTrue(hpModels.contains("LaserJet P2015"))
        assertTrue(hpModels.contains("LaserJet P2015d"))
        assertTrue(hpModels.contains("LaserJet P2035"))
        assertTrue(hpModels.contains("LaserJet P2055"))
        assertTrue(hpModels.contains("LaserJet P2055d"))
        assertTrue(hpModels.contains("LaserJet Pro 400 (M401dn)"))
        assertTrue(hpModels.contains("LaserJet Pro M402dn"))
        assertTrue(hpModels.contains("LaserJet Pro M501"))
        assertTrue(BranchPresets.modelsForBrand("چاپگر", "G&B").contains("1402DN"))
        assertTrue(BranchPresets.modelsForBrand("چاپگر", "Gplus").contains("G123DN"))

        // Monitor brands & sizes 17..24 (no 27")
        val monitorBrands = BranchPresets.brandsForCategory("مانیتور")
        assertEquals(listOf("Samsung", "LG", "MSI", "Univo"), monitorBrands)
        assertEquals(listOf("17\"", "19\"", "20\"", "22\"", "24\""), BranchPresets.monitorSizes)
        assertFalse(BranchPresets.monitorSizes.any { it.contains("27") })

        // Standard units renamed cleanly
        val locNames = BranchPresets.standardBranchLocations(1L).map { it.name }
        assertTrue(locNames.contains("مستمری‌ها"))
        assertTrue(locNames.contains("اجرائیات"))
        assertFalse(locNames.contains("امور فنی مستمری‌ها"))
        assertFalse(locNames.contains("اجرائیات و مطالبات"))

        // Exact 22 organizational job roles (desktop parity including pension roles)
        assertEquals(22, BranchPresets.commonJobRoles.size)
        assertTrue(BranchPresets.commonJobRoles.contains("رئیس شعبه"))
        assertTrue(BranchPresets.commonJobRoles.contains("معاون شعبه"))
        assertTrue(BranchPresets.commonJobRoles.contains("مسئول مطالبات"))
        assertTrue(BranchPresets.commonJobRoles.contains("مسئول تعهدات بیمه‌ای"))
        assertTrue(BranchPresets.commonJobRoles.contains("مسئول واحد بازرسی"))
        assertTrue(BranchPresets.commonJobRoles.contains("کارشناس بازرسی"))
        assertTrue(BranchPresets.commonJobRoles.contains("مسئول واحد مستمری"))
        assertTrue(BranchPresets.commonJobRoles.contains("کارشناس مستمری"))

        // Consumables default strictly Cartridge, Mouse, Keyboard (Patch 2 order)
        assertEquals(listOf("کارتریج", "ماوس", "کیبورد"), BranchPresets.consumableCategories)
    }

    @Test
    fun `config_options unique index prevents duplicate racks, units, or categories`() = runBlocking {
        val dup1 = ConfigOptionEntity(category = BranchPresets.OPT_RACK, itemGroup = "GENERAL", optionValue = "رک سوئیچ‌ها")
        val dup2 = ConfigOptionEntity(category = BranchPresets.OPT_RACK, itemGroup = "GENERAL", optionValue = "رک سوئیچ‌ها")
        db.configOptionDao().insertOptions(listOf(dup1, dup2))
        db.configOptionDao().insertOption(dup1)

        val racks = db.configOptionDao().getAllOptionsOnce().filter { it.category == BranchPresets.OPT_RACK }
        assertEquals(1, racks.count { it.optionValue == "رک سوئیچ‌ها" })
    }

    @Test
    fun `serial-tracked consumable lifecycle tracks warehouse to colleague transfer and return timeline`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6810", branchName = "شعبه اردکان")
        )
        val emp1 = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "علی رضایی", personnelNumber = "1101", defaultLocation = "مستمری‌ها")
        )
        val emp2 = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "مریم کریمی", personnelNumber = "1102", defaultLocation = "اجرائیات")
        )

        val consId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "کارتریج HP 05A",
                category = "کارتریج",
                model = "HP 05A",
                serialNumber = "CRG-05A-9901",
                compatibleModel = "HP LaserJet P2035 | HP LaserJet P2055dn",
                status = "موجود در انبار",
                quantity = 1,
                unit = "کارتریج"
            )
        )

        // 1. Issue from Warehouse -> Ali Rezaei
        val initialItem = repository.getConsumablesByBranch(branchId).first().first { it.id == consId }
        repository.issueConsumable(
            consumable = initialItem,
            issue = ConsumableIssueEntity(
                branchId = branchId,
                consumableId = consId,
                consumableName = initialItem.name,
                category = initialItem.category,
                serialNumber = initialItem.serialNumber,
                employeeId = emp1,
                employeeName = "علی رضایی",
                locationName = "مستمری‌ها",
                issuedAt = 1760000001000L
            )
        )
        val withEmp1 = repository.getConsumablesByBranch(branchId).first().first { it.id == consId }
        assertEquals("تحویل به همکار", withEmp1.status)
        assertEquals("علی رضایی", withEmp1.currentEmployeeName)

        // 2. Transfer from Ali Rezaei -> Maryam Karimi
        repository.issueConsumable(
            consumable = withEmp1,
            issue = ConsumableIssueEntity(
                branchId = branchId,
                consumableId = consId,
                consumableName = withEmp1.name,
                category = withEmp1.category,
                serialNumber = withEmp1.serialNumber,
                employeeId = emp2,
                employeeName = "مریم کریمی",
                locationName = "اجرائیات",
                issuedAt = 1760000002000L
            )
        )
        val withEmp2 = repository.getConsumablesByBranch(branchId).first().first { it.id == consId }
        assertEquals("مریم کریمی", withEmp2.currentEmployeeName)

        // 3. Return from Maryam Karimi -> Warehouse
        repository.returnConsumableToWarehouse(withEmp2, "تخلیه تونر و عودت")
        val backInWarehouse = repository.getConsumablesByBranch(branchId).first().first { it.id == consId }
        assertEquals("موجود در انبار", backInWarehouse.status)
        assertEquals("", backInWarehouse.currentEmployeeName)

        // 4. Verify complete 3-step chronological timeline for serial CRG-05A-9901
        val timeline = db.consumableIssueDao().getIssuesBySerial(branchId, "CRG-05A-9901").first()
        assertEquals(3, timeline.size)
        assertEquals("تحویل اولیه", timeline[0].actionType)
        assertEquals("انبار فناوری اطلاعات", timeline[0].fromEmployeeName)
        assertEquals("علی رضایی", timeline[0].employeeName)
        assertEquals("جابجایی همکار", timeline[1].actionType)
        assertEquals("علی رضایی", timeline[1].fromEmployeeName)
        assertEquals("مریم کریمی", timeline[1].employeeName)
        assertEquals("عودت به انبار", timeline[2].actionType)
        assertEquals("مریم کریمی", timeline[2].fromEmployeeName)

        // 5. Verify Schema v7 JSON backup round-trip preserves serial timeline fields
        val snapshot = repository.getBranchSnapshot(branchId)!!
        val json = BranchBackupHelper.toJsonString(snapshot)
        assertTrue(json.contains("CRG-05A-9901"))
        assertTrue(json.contains("HP LaserJet P2035 | HP LaserJet P2055dn"))
        val restoredBranchId = repository.importBranchSnapshot(BranchBackupHelper.fromJsonString(json))
        val restoredCons = repository.getConsumablesByBranch(restoredBranchId).first()
        assertEquals(1, restoredCons.size)
        assertEquals("CRG-05A-9901", restoredCons.first().serialNumber)
        assertEquals(3, repository.getConsumableIssuesByBranch(restoredBranchId).first().size)
    }

    @Test
    fun `network equipment includes Switch, Router, Modem, VoIP Gateway, KVM Switch, Rack while Server is under Computer and NAS under Storage`() {
        val netSubTypes = BranchPresets.subTypesForCategory("تجهیزات شبکه")
        assertEquals(listOf("سوئیچ", "روتر", "مودم", "VoIP Gateway", "KVM Switch", "رک"), netSubTypes)
        assertFalse(netSubTypes.contains("سرور"))
        assertFalse(netSubTypes.contains("اکسس‌پوینت"))
        assertFalse(netSubTypes.contains("مبدل فیبر"))

        // Server belongs exclusively under کامپیوتر (v1.6 exact presets)
        assertTrue(BranchPresets.subTypesForCategory("کامپیوتر").contains("سرور"))
        assertEquals(listOf("HP"), BranchPresets.brandsForCategory("کامپیوتر", "سرور"))
        assertEquals(listOf("ProLiant G5", "ProLiant G8"), BranchPresets.modelsForBrand("کامپیوتر", "HP", "سرور"))

        // Modem brands & subtype-scoped models
        assertTrue(BranchPresets.brandsForCategory("تجهیزات شبکه", "مودم").containsAll(listOf("D-Link", "TP-Link", "Huawei")))
        val dlinkModems = BranchPresets.modelsForBrand("تجهیزات شبکه", "D-Link", "مودم")
        assertTrue(dlinkModems.contains("DSL-2740U"))
        assertFalse(dlinkModems.contains("DGS-1210-28"))

        // NAS belongs under ذخیره‌ساز
        assertTrue(BranchPresets.subTypesForCategory("ذخیره‌ساز").contains("NAS"))
        assertTrue(BranchPresets.brandsForCategory("ذخیره‌ساز", "NAS").containsAll(listOf("QNAP", "Synology")))
        assertTrue(BranchPresets.modelsForBrand("ذخیره‌ساز", "QNAP", "NAS").contains("TS-464"))

        // VoIP Gateway brands & models
        assertTrue(BranchPresets.brandsForCategory("تجهیزات شبکه", "VoIP Gateway").containsAll(listOf("Grandstream", "NewRock", "Dinstar", "Yeastar")))
        assertTrue(BranchPresets.modelsForBrand("تجهیزات شبکه", "Grandstream", "VoIP Gateway").contains("GXW4104 4-FXO"))

        // KVM Switch brands & subtype-scoped models
        assertTrue(BranchPresets.brandsForCategory("تجهیزات شبکه", "KVM Switch").containsAll(listOf("ATEN", "D-Link")))
        assertTrue(BranchPresets.modelsForBrand("تجهیزات شبکه", "ATEN", "KVM Switch").contains("CS1308 8-Port"))
        assertTrue(BranchPresets.modelsForBrand("تجهیزات شبکه", "D-Link", "KVM Switch").contains("KVM-440 8-Port"))
    }

    @Test
    fun `merged branch supports dual static Windows IP on a single network node without affecting non-Windows devices`() = runBlocking {
        // 1. Verify Windows/compute eligibility rule (v1.6 11-category standard)
        assertTrue(BranchPresets.supportsDualIp("کامپیوتر", "کیس"))
        assertTrue(BranchPresets.supportsDualIp("کامپیوتر", "مینی‌کیس"))
        assertTrue(BranchPresets.supportsDualIp("کامپیوتر", "آل‌این‌وان"))
        assertTrue(BranchPresets.supportsDualIp("کامپیوتر", "لپ‌تاپ"))
        assertTrue(BranchPresets.supportsDualIp("کامپیوتر", "سرور"))
        assertFalse(BranchPresets.supportsDualIp("چاپگر", "لیزری تک‌کاره"))
        assertFalse(BranchPresets.supportsDualIp("تلفن", "VoIP"))
        assertFalse(BranchPresets.supportsDualIp("تجهیزات شبکه", "سوئیچ"))
        assertFalse(BranchPresets.supportsDualIp("تجهیزات شبکه", "مودم"))
        assertFalse(BranchPresets.supportsDualIp("مانیتور", ""))

        // 2. Create a merged branch with primary (172.31.11.) and optional secondary (172.31.14.) ranges
        val branchId = repository.createBranch(
            branch = BranchEntity(
                branchCode = "6810",
                branchName = "شعبه اردکان",
                province = "یزد",
                city = "اردکان",
                subnetPrefix = "172.31.11.",
                secondarySubnetPrefix = "172.31.14."
            ),
            seedStandardLocations = true,
            seedDefaultPatchPanels = true
        )

        // 3. Save a Windows Mini PC with TWO static IPs (different last octets) on ONE network port A05
        val pcId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6810/2001",
                category = "کامپیوتر",
                computerType = "مینی‌کیس",
                brand = "Lenovo",
                model = "ThinkCentre M70q",
                isNetworkEnabled = true,
                networkNode = "A05",
                ipAddress = "172.31.11.45",
                secondaryIpAddress = "172.31.14.88",
                status = "فعال - تحویل",
                currentEmployeeName = "بیژن مولودی",
                currentLocationName = "فناوری اطلاعات"
            )
        )

        // Verify ONLY ONE port (A05) is active and carries BOTH IPs
        val allNodes = db.networkNodeDao().getAllNodesByBranchOnce(branchId)
        val activeNodes = allNodes.filter { it.status == "active" }
        assertEquals(1, activeNodes.size)
        assertEquals("A05", activeNodes.first().nodeCode)
        assertEquals(pcId, activeNodes.first().connectedAssetId)
        assertEquals("172.31.11.45", activeNodes.first().ipAddress)
        assertEquals("172.31.14.88", activeNodes.first().secondaryIpAddress)

        // 4. Verify Schema v8 JSON backup round-trip preserves secondarySubnetPrefix and secondaryIpAddress
        val snapshot = repository.getBranchSnapshot(branchId)!!
        val json = BranchBackupHelper.toJsonString(snapshot)
        assertTrue(json.contains("\"schemaVersion\": 9"))
        assertTrue(json.contains("172.31.14."))
        assertTrue(json.contains("172.31.14.88"))

        val restoredBranchId = repository.importBranchSnapshot(BranchBackupHelper.fromJsonString(json))
        val restoredBranch = db.branchDao().getAllBranchesOnce().first { it.id == restoredBranchId }
        assertEquals("172.31.14.", restoredBranch.secondarySubnetPrefix)
        val restoredPc = db.assetDao().getAssetsByBranchOnce(restoredBranchId).first { it.assetCode == "6810/2001" }
        assertEquals("172.31.11.45", restoredPc.ipAddress)
        assertEquals("172.31.14.88", restoredPc.secondaryIpAddress)
        val restoredNode = db.networkNodeDao().getNodeByCode(restoredBranchId, "A05")!!
        assertEquals("172.31.14.88", restoredNode.secondaryIpAddress)

        // 5. Verify Excel exports include dual IP columns cleanly
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assetsXlsx = ExcelExportHelper.exportAssetsToExcel(context, restoredBranch, listOf(restoredPc))
        val nodesXlsx = ExcelExportHelper.exportNetworkNodesToExcel(context, restoredBranch, listOf(restoredNode))
        assertNotNull(assetsXlsx)
        assertNotNull(nodesXlsx)
        assertTrue(assetsXlsx!!.length() > 1000L)
        assertTrue(nodesXlsx!!.length() > 1000L)
    }

    @Test
    fun `desktop parity USB sync uses port 18475 and maps desktop conflict policy aliases`() {
        assertEquals(18475, UsbSyncServer.DEFAULT_PORT)
        assertEquals(UsbSyncConflictPolicy.SMART_MERGE, UsbSyncConflictPolicy.fromKey("MERGE_LATEST"))
        assertEquals(UsbSyncConflictPolicy.PREFER_WINDOWS, UsbSyncConflictPolicy.fromKey("WINDOWS_WINS"))
        assertEquals(UsbSyncConflictPolicy.PREFER_ANDROID, UsbSyncConflictPolicy.fromKey("ANDROID_WINS"))
        assertEquals(UsbSyncConflictPolicy.SMART_MERGE, UsbSyncConflictPolicy.fromKey("SMART"))
    }

    @Test
    fun `desktop parity backup parser handles null assignedDate, connectedAssetCode relinking, faulty node rank, consumablesUpdated, and actionType dedupe`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6820", branchName = "شعبه تفت", subnetPrefix = "172.31.12."),
            seedDefaultPatchPanels = true
        )
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "سعید مرادی", personnelNumber = "3001", defaultLocation = "درآمد")
        )
        val assetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6820/5001",
                category = "کامپیوتر",
                brand = "Lenovo",
                model = "ThinkCentre",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "سعید مرادی",
                currentLocationName = "درآمد"
            )
        )
        val consId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "کارتریج HP 05A",
                category = "کارتریج",
                model = "HP 05A",
                serialNumber = "CRG-5001",
                status = "موجود در انبار",
                quantity = 1,
                unit = "کارتریج",
                updatedAt = 1000L
            )
        )

        // Incoming desktop JSON with assignedDate: null, connectedAssetCode, faulty node, updated consumable, and 2 distinct consumable actions
        val incomingJson = """
            {
              "schemaVersion": 8,
              "exportedAt": 5000,
              "branch": {
                "branchCode": "6820",
                "branchName": "شعبه تفت",
                "province": "یزد",
                "city": "تفت",
                "subnetPrefix": "172.31.12.",
                "createdAt": 1000
              },
              "locations": [{"name": "درآمد", "floor": "همکف"}],
              "employees": [{"fullName": "سعید مرادی", "personnelNumber": "3001", "defaultLocation": "درآمد", "createdAt": 1000}],
              "assets": [{
                "assetCode": "6820/5001",
                "category": "کامپیوتر",
                "brand": "Lenovo",
                "model": "ThinkCentre",
                "status": "فعال - تحویل",
                "currentEmployeeName": "سعید مرادی",
                "currentLocationName": "درآمد",
                "assignedDate": null
              }],
              "nodes": [
                {
                  "nodeCode": "A04",
                  "patchPanel": "A",
                  "portNumber": 4,
                  "status": "active",
                  "connectedAssetCode": "6820/5001",
                  "ipAddress": "172.31.12.44"
                },
                {
                  "nodeCode": "A06",
                  "patchPanel": "A",
                  "portNumber": 6,
                  "status": "faulty",
                  "locationOrUser": "قطعی زوج سیم"
                }
              ],
              "consumables": [{
                "name": "کارتریج HP 05A",
                "category": "کارتریج",
                "model": "HP 05A",
                "serialNumber": "CRG-5001",
                "status": "تحویل به همکار",
                "currentEmployeeName": "سعید مرادی",
                "quantity": 0,
                "unit": "کارتریج",
                "updatedAt": 4500000000000
              }],
              "consumableIssues": [
                {
                  "consumableName": "کارتریج HP 05A",
                  "category": "کارتریج",
                  "serialNumber": "CRG-5001",
                  "employeeName": "سعید مرادی",
                  "actionType": "تحویل به همکار",
                  "fromEmployeeName": "انبار فناوری اطلاعات",
                  "issuedAt": 3000
                },
                {
                  "consumableName": "کارتریج HP 05A",
                  "category": "کارتریج",
                  "serialNumber": "CRG-5001",
                  "employeeName": "سعید مرادی",
                  "actionType": "عودت به انبار",
                  "fromEmployeeName": "سعید مرادی",
                  "issuedAt": 3000
                }
              ]
            }
        """.trimIndent()

        val parsed = BranchBackupHelper.fromJsonString(incomingJson)
        assertEquals(0L, parsed.assets.first().assignedDate)
        assertEquals("6820/5001", parsed.nodeAssetCodes["A04"])

        val summary = repository.mergeBranchPayload(
            incoming = parsed,
            preferIncomingOnConflict = false
        )
        assertEquals(1, summary.consumablesUpdated)
        assertEquals(2, summary.consumableIssuesAdded)

        val nodeA04 = db.networkNodeDao().getNodeByCode(branchId, "A04")!!
        assertEquals(assetId, nodeA04.connectedAssetId)
        assertEquals("active", nodeA04.status)

        val nodeA06 = db.networkNodeDao().getNodeByCode(branchId, "A06")!!
        assertEquals("faulty", nodeA06.status)
        assertEquals(1, repository.getFaultyNodeCount(branchId).first())

        val updatedCons = db.consumableDao().getConsumableById(consId)!!
        assertEquals("تحویل به همکار", updatedCons.status)
        assertEquals("سعید مرادی", updatedCons.currentEmployeeName)
    }

    @Test
    fun `desktop parity native XLSX employee template and import supports upsert matching`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6830", branchName = "شعبه میبد")
        )
        val existingId = repository.saveEmployee(
            EmployeeEntity(
                branchId = branchId,
                fullName = "علی احمدی",
                personnelNumber = "1001",
                nationalCode = "4431112223",
                roleTitle = "کارشناس درآمد",
                defaultLocation = "درآمد"
            )
        )
        val existingEmployees = db.employeeDao().getEmployeesByBranchOnce(branchId)

        // Generate native .xlsx template — verify it is valid OOXML and safely skips the "نمونه:" placeholder row
        val templateFile = EmployeeImportHelper.generateEmployeeTemplateFile(context)
        assertNotNull(templateFile)
        assertTrue(templateFile!!.name.endsWith(".xlsx"))
        val templateBytes = templateFile.readBytes()
        assertTrue(EmployeeImportHelper.isXlsxZipBytes(templateBytes))
        val templateParse = EmployeeImportHelper.parseEmployeesFromBytes(
            branchId = branchId,
            rawBytes = templateBytes,
            existingEmployees = existingEmployees
        )
        assertEquals(0, templateParse.employees.size)
        assertEquals(1, templateParse.skippedEmpty)

        // Build a custom .xlsx file with 1 existing employee (updated role/unit) and 1 brand-new employee
        val upsertFile = File(context.cacheDir, "test_upsert_employees.xlsx")
        val builder = com.example.utils.XlsxWorkbookBuilder(
            sheetName = "پرسنل",
            columnWidths = listOf(24.0, 14.0, 14.0, 20.0, 18.0, 12.0, 14.0)
        )
        builder.addSimpleRow(
            values = listOf("نام و نام خانوادگی", "شماره پرسنلی", "کد ملی", "سمت سازمانی", "واحد استقرار", "داخلی تلفن", "شماره موبایل"),
            styleForCol = { com.example.utils.XlsxWorkbookBuilder.STYLE_TABLE_HEADER }
        )
        builder.addSimpleRow(
            values = listOf("علی احمدی", "1001", "4431112223", "مسئول درآمد", "مدیریت", "210", "09131112233"),
            styleForCol = { com.example.utils.XlsxWorkbookBuilder.STYLE_DATA_EVEN }
        )
        builder.addSimpleRow(
            values = listOf("زهرا نوری", "1002", "4432223334", "کارشناس مستمری", "مستمری‌ها", "215", "09132223344"),
            styleForCol = { com.example.utils.XlsxWorkbookBuilder.STYLE_DATA_ODD }
        )
        builder.writeToFile(upsertFile)

        val upsertResult = EmployeeImportHelper.parseEmployeesFromBytes(
            branchId = branchId,
            rawBytes = upsertFile.readBytes(),
            existingEmployees = existingEmployees
        )
        assertEquals(1, upsertResult.employees.size)
        assertEquals("زهرا نوری", upsertResult.employees.first().fullName)
        assertEquals(1, upsertResult.updatedEmployees.size)
        assertEquals(existingId, upsertResult.updatedEmployees.first().id)
        assertEquals("مسئول درآمد", upsertResult.updatedEmployees.first().roleTitle)
        assertEquals("مدیریت", upsertResult.updatedEmployees.first().defaultLocation)
    }

    @Test
    fun `desktop parity 5-sheet comprehensive branch Excel workbook contains all 5 worksheets and parity columns`() = runBlocking {
        val branch = BranchEntity(
            id = 1L,
            branchCode = "6840",
            branchName = "شعبه مهریز",
            province = "یزد",
            city = "مهریز",
            subnetPrefix = "172.31.15.",
            secondarySubnetPrefix = "172.31.18."
        )
        val employee = EmployeeEntity(
            id = 1L,
            branchId = 1L,
            fullName = "مهدی کریمی",
            personnelNumber = "4001",
            defaultLocation = "فناوری اطلاعات"
        )
        val asset = AssetEntity(
            id = 1L,
            branchId = 1L,
            assetCode = "6840/1001",
            category = "کامپیوتر",
            computerType = "مینی‌کیس",
            brand = "HP",
            model = "ProDesk",
            ipAddress = "172.31.15.20",
            secondaryIpAddress = "172.31.18.40",
            status = "فعال - تحویل",
            currentEmployeeName = "مهدی کریمی",
            currentLocationName = "فناوری اطلاعات",
            assignedDate = 1760000000000L
        )
        val ticket = MaintenanceTicketEntity(
            id = 1L,
            branchId = 1L,
            ticketNumber = "TKT-6840-001",
            assetId = 1L,
            assetCode = "6840/1001",
            assetTitle = "HP ProDesk",
            employeeName = "مهدی کریمی",
            locationName = "فناوری اطلاعات",
            issueDescription = "تعمیر منبع تغذیه",
            repairType = "سخت‌افزار",
            repairLocation = "برون‌سپاری",
            priority = "فوری",
            status = "در حال تعمیر",
            costAmount = 1200000L
        )
        val faultyNode = NetworkNodeEntity(
            id = 1L,
            branchId = 1L,
            patchPanel = "A",
            portNumber = 9,
            nodeCode = "A09",
            status = "faulty",
            locationOrUser = "خرابی کیستون"
        )
        val consumable = ConsumableEntity(
            id = 1L,
            branchId = 1L,
            name = "کارتریج HP 05A",
            category = "کارتریج",
            serialNumber = "CRG-8811",
            status = "موجود در انبار",
            quantity = 1,
            unit = "کارتریج"
        )

        val file = ExcelExportHelper.exportFullBranchWorkbook(
            context = context,
            branch = branch,
            assets = listOf(asset),
            employees = listOf(employee),
            tickets = listOf(ticket),
            nodes = listOf(faultyNode),
            consumables = listOf(consumable),
            issues = emptyList()
        )
        assertNotNull(file)
        assertTrue(file!!.name.startsWith("TaminNet_Report_6840"))

        ZipFile(file).use { zip ->
            for (i in 1..6) {
                assertNotNull("Missing sheet$i.xml", zip.getEntry("xl/worksheets/sheet$i.xml"))
            }
            val sheet2Xml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet2.xml")).bufferedReader().readText()
            assertTrue(sheet2Xml.contains("تاریخ تحویل"))
            val sheet4Xml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet4.xml")).bufferedReader().readText()
            assertTrue(sheet4Xml.contains("خراب / قطع"))
            val sheet5Xml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet5.xml")).bufferedReader().readText()
            assertTrue(sheet5Xml.contains("واحد استقرار"))
            assertTrue(sheet5Xml.contains("انبار فناوری اطلاعات"))
            val workbookXml = zip.getInputStream(zip.getEntry("xl/workbook.xml")).bufferedReader().readText()
            assertTrue(workbookXml.contains("انبار قطعات مصرفی"))
            assertTrue(workbookXml.contains("سوابق تحویل مصرفی"))
        }
    }

    @Test
    fun `desktop parity cascades rename patch panel, employee rename and delete, and faulty consumable return`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6850", branchName = "شعبه بافق"),
            seedDefaultPatchPanels = true
        )
        // 1. Rename patch panel A -> P
        assertTrue(repository.renamePatchPanel(branchId, "A", "P"))
        val renamedNodes = db.networkNodeDao().getAllNodesByBranchOnce(branchId)
        assertTrue(renamedNodes.any { it.patchPanel == "P" && it.nodeCode == "P01" })
        assertFalse(renamedNodes.any { it.patchPanel == "A" })

        // 2. Employee rename cascades to assets, nodes, and consumables
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "حسین علوی", personnelNumber = "9001", defaultLocation = "پذیرش")
        )
        val assetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6850/101",
                category = "کامپیوتر",
                brand = "Dell",
                model = "OptiPlex",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "حسین علوی",
                currentLocationName = "پذیرش",
                networkNode = "P01",
                ipAddress = "172.31.15.11",
                isNetworkEnabled = true
            )
        )
        val consId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "ماوس Logitech",
                category = "ماوس",
                brand = "Logitech",
                serialNumber = "MS-7001",
                status = "موجود در انبار",
                quantity = 1,
                unit = "عدد"
            )
        )
        val cons = db.consumableDao().getConsumableById(consId)!!
        repository.issueConsumable(
            consumable = cons,
            issue = ConsumableIssueEntity(
                branchId = branchId,
                consumableId = consId,
                consumableName = cons.name,
                category = cons.category,
                serialNumber = cons.serialNumber,
                employeeId = empId,
                employeeName = "حسین علوی",
                locationName = "پذیرش"
            )
        )

        val savedEmp = db.employeeDao().getEmployeesByBranchOnce(branchId).first { it.id == empId }
        repository.saveEmployee(savedEmp.copy(fullName = "سید حسین علوی"))

        assertEquals("سید حسین علوی", db.assetDao().getAssetById(assetId)!!.currentEmployeeName)
        assertEquals("سید حسین علوی", db.consumableDao().getConsumableById(consId)!!.currentEmployeeName)
        assertEquals("سید حسین علوی | پذیرش", db.networkNodeDao().getNodeByCode(branchId, "P01")!!.locationOrUser)

        // 3. Return consumable marked faulty sets status="خراب / اسقاط" and quantity=0
        val issuedCons = db.consumableDao().getConsumableById(consId)!!
        repository.returnConsumableToWarehouse(issuedCons, notes = "خرابی کلید چپ", markFaulty = true)
        val faultyCons = db.consumableDao().getConsumableById(consId)!!
        assertEquals("خراب / اسقاط", faultyCons.status)
        assertEquals(0, faultyCons.quantity)
        assertEquals("", faultyCons.currentEmployeeName)

        // 4. Delete employee detaches assets cleanly
        val renamedEmp = db.employeeDao().getEmployeesByBranchOnce(branchId).first { it.id == empId }
        repository.deleteEmployee(renamedEmp)
        val detachedAsset = db.assetDao().getAssetById(assetId)!!
        assertNull(detachedAsset.currentEmployeeId)
        assertEquals("", detachedAsset.currentEmployeeName)
    }

    @Test
    fun `v15 unlabeled equipment auto-generates sequential NT codes, assigns to staff or warehouse, syncs via schema v9, and exports to Excel`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6810", branchName = "شعبه اردکان", subnetPrefix = "172.31.11."),
            seedStandardLocations = true,
            seedDefaultPatchPanels = true
        )
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "مهدی کریمی", personnelNumber = "4101", defaultLocation = "پذیرش")
        )

        // 1. Register first unlabeled item (in warehouse) with blank assetCode & hasAssetTag = false
        val id1 = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "",
                hasAssetTag = false,
                category = "اسکنر",
                brand = "Canon",
                model = "DR-C240",
                status = "موجود در انبار",
                currentLocationName = "انبار فناوری اطلاعات"
            )
        )
        val saved1 = db.assetDao().getAssetById(id1)!!
        assertFalse(saved1.hasAssetTag)
        assertEquals("NT-6810-001", saved1.assetCode)

        // 2. Register second unlabeled item (prefix-only assetCode "6810/" treated automatically as unlabeled) assigned to employee
        val id2 = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6810/",
                hasAssetTag = true,
                category = "مانیتور",
                brand = "LG",
                model = "22MK400",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "مهدی کریمی",
                currentLocationName = "پذیرش"
            )
        )
        val saved2 = db.assetDao().getAssetById(id2)!!
        assertFalse(saved2.hasAssetTag)
        assertEquals("NT-6810-002", saved2.assetCode)
        assertEquals(empId, saved2.currentEmployeeId)

        // 3. Round-trip through Schema v9 JSON backup & verify hasAssetTag preserved
        val snapshot = repository.getBranchSnapshot(branchId)!!
        val json = BranchBackupHelper.toJsonString(snapshot)
        assertTrue(json.contains("\"schemaVersion\": 9"))
        assertTrue(json.contains("\"hasAssetTag\": false"))
        assertTrue(json.contains("NT-6810-001"))

        val parsed = BranchBackupHelper.fromJsonString(json)
        assertEquals(2, parsed.assets.count { !it.hasAssetTag })

        val restoredBranchId = repository.importBranchSnapshot(parsed)
        val restoredAssets = db.assetDao().getAssetsByBranchOnce(restoredBranchId)
        assertEquals(2, restoredAssets.size)
        assertTrue(restoredAssets.all { !it.hasAssetTag })

        // 4. Verify Excel export & employee handover receipt succeed with unlabeled items
        val context = ApplicationProvider.getApplicationContext<Context>()
        val branch = db.branchDao().getBranchById(branchId)!!
        val emp = db.employeeDao().getEmployeesByBranchOnce(branchId).first { it.id == empId }
        val assetsXlsx = ExcelExportHelper.exportAssetsToExcel(context, branch, listOf(saved1, saved2))
        val receiptXlsx = ExcelExportHelper.exportEmployeeAssetsToExcel(context, branch, emp, listOf(saved2))
        assertNotNull(assetsXlsx)
        assertNotNull(receiptXlsx)
        assertTrue(assetsXlsx!!.length() > 1000L)
        assertTrue(receiptXlsx!!.length() > 1000L)
    }

    @Test
    fun `v15 VoIP phone and network printer store primary branch IP and strictly strip secondary merged-branch IP`() = runBlocking {
        assertFalse(BranchPresets.supportsDualIp("تلفن VoIP", ""))
        assertFalse(BranchPresets.supportsDualIp("چاپگر", "لیزری شبکه"))

        val branchId = repository.createBranch(
            BranchEntity(
                branchCode = "6810",
                branchName = "شعبه اردکان ادغامی",
                subnetPrefix = "172.31.11.",
                secondarySubnetPrefix = "172.31.14."
            ),
            seedDefaultPatchPanels = true
        )

        // 1. Save VoIP phone with extension, primary IP, node A08, AND an attempted secondary IP (must be stripped!)
        val voipId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6810/7701",
                hasAssetTag = true,
                category = "تلفن VoIP",
                brand = "Cisco",
                model = "7821",
                voipExtension = "204",
                isNetworkEnabled = true,
                networkNode = "A08",
                ipAddress = "172.31.11.61",
                secondaryIpAddress = "172.31.14.61",
                status = "فعال - تحویل",
                currentEmployeeName = "رضا محمدی",
                currentLocationName = "پذیرش"
            )
        )
        val savedVoip = db.assetDao().getAssetById(voipId)!!
        assertEquals("204", savedVoip.voipExtension)
        assertEquals("172.31.11.61", savedVoip.ipAddress)
        assertEquals("", savedVoip.secondaryIpAddress)
        assertTrue(savedVoip.isNetworkEnabled)

        val voipNode = db.networkNodeDao().getNodeByCode(branchId, "A08")!!
        assertEquals("active", voipNode.status)
        assertEquals("172.31.11.61", voipNode.ipAddress)
        assertEquals("", voipNode.secondaryIpAddress)

        // 2. Save network printer with attempted secondary IP -> strictly stripped
        val printerId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6810/7702",
                category = "چاپگر",
                computerType = "چندکاره شبکه",
                brand = "HP",
                model = "M428fdn",
                isNetworkEnabled = true,
                networkNode = "A09",
                ipAddress = "172.31.11.72",
                secondaryIpAddress = "172.31.14.72",
                status = "فعال - تحویل",
                currentEmployeeName = "واحد درآمد",
                currentLocationName = "درآمد"
            )
        )
        val savedPrinter = db.assetDao().getAssetById(printerId)!!
        assertEquals("172.31.11.72", savedPrinter.ipAddress)
        assertEquals("", savedPrinter.secondaryIpAddress)
        val printerNode = db.networkNodeDao().getNodeByCode(branchId, "A09")!!
        assertEquals("172.31.11.72", printerNode.ipAddress)
        assertEquals("", printerNode.secondaryIpAddress)
    }

    @Test
    fun `audit P0 usb sync status returns schemaVersion 9 and forwards explicit MERGE_LATEST policy`() = runBlocking {
        val port = 19475 + (System.currentTimeMillis() % 500).toInt()
        var capturedPolicy: UsbSyncConflictPolicy? = UsbSyncConflictPolicy.PREFER_ANDROID
        var mergeCalled = false

        val server = UsbSyncServer(
            port = port,
            onPingInfo = { org.json.JSONObject().apply { put("branchCount", 1) } },
            onExportPackage = { "{}" },
            onMergePackage = { _, policy ->
                mergeCalled = true
                capturedPolicy = policy
                com.example.utils.UsbSyncReport() to "{}"
            },
            onStatusUpdate = {}
        )
        assertTrue(server.start(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)))
        try {
            // 1. GET /api/v1/status must report schemaVersion = 9
            val statusConn = java.net.URL("http://127.0.0.1:$port/api/v1/status").openConnection() as java.net.HttpURLConnection
            statusConn.requestMethod = "GET"
            statusConn.setRequestProperty("X-Sync-Token", server.sessionPin)
            statusConn.connectTimeout = 2000
            statusConn.readTimeout = 2000
            assertEquals(200, statusConn.responseCode)
            val statusJson = org.json.JSONObject(statusConn.inputStream.bufferedReader().readText())
            assertEquals(9, statusJson.getInt("schemaVersion"))
            statusConn.disconnect()

            // 2. POST /api/v1/sync?policy=MERGE_LATEST must pass explicit SMART_MERGE (non-null)
            val syncConn = java.net.URL("http://127.0.0.1:$port/api/v1/sync?policy=MERGE_LATEST").openConnection() as java.net.HttpURLConnection
            syncConn.requestMethod = "POST"
            syncConn.doOutput = true
            syncConn.setRequestProperty("X-Sync-Token", server.sessionPin)
            syncConn.setRequestProperty("Content-Type", "application/json")
            syncConn.outputStream.use { it.write("{}".toByteArray()) }
            assertEquals(200, syncConn.responseCode)
            syncConn.disconnect()
            assertTrue(mergeCalled)
            assertEquals(UsbSyncConflictPolicy.SMART_MERGE, capturedPolicy)

            // 3. POST /api/v1/sync without policy query param passes null so ViewModel falls back to local preference
            mergeCalled = false
            capturedPolicy = UsbSyncConflictPolicy.PREFER_WINDOWS
            val fallbackConn = java.net.URL("http://127.0.0.1:$port/api/v1/sync").openConnection() as java.net.HttpURLConnection
            fallbackConn.requestMethod = "POST"
            fallbackConn.doOutput = true
            fallbackConn.setRequestProperty("X-Sync-Token", server.sessionPin)
            fallbackConn.setRequestProperty("Content-Type", "application/json")
            fallbackConn.outputStream.use { it.write("{}".toByteArray()) }
            assertEquals(200, fallbackConn.responseCode)
            fallbackConn.disconnect()
            assertTrue(mergeCalled)
            assertNull(capturedPolicy)
        } finally {
            server.stop()
        }
    }

    @Test
    fun `audit P0 3-way policy PREFER_ANDROID preserves local records even when incoming is newer`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6860", branchName = "شعبه اشکذر", subnetPrefix = "172.31.16."),
            seedDefaultPatchPanels = true
        )
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "امین جلالی", personnelNumber = "5001", defaultLocation = "درآمد")
        )
        val assetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6860/1001",
                category = "کامپیوتر",
                brand = "HP",
                model = "ProDesk 600",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "امین جلالی",
                currentLocationName = "درآمد",
                assignedDate = 1000L
            )
        )
        val consId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "کارتریج HP 05A",
                category = "کارتریج",
                serialNumber = "CRG-6860-1",
                status = "موجود در انبار",
                quantity = 1,
                unit = "کارتریج",
                updatedAt = 1000L
            )
        )

        val incomingJson = """
            {
              "schemaVersion": 9,
              "exportedAt": 9999999999,
              "branch": {
                "branchCode": "6860",
                "branchName": "شعبه اشکذر ویندوز",
                "subnetPrefix": "172.31.99.",
                "createdAt": 1000
              },
              "locations": [],
              "employees": [{"fullName": "امین جلالی", "personnelNumber": "5001", "roleTitle": "سمت جدید ویندوز", "defaultLocation": "درآمد"}],
              "assets": [{
                "assetCode": "6860/1001",
                "category": "کامپیوتر",
                "brand": "Lenovo",
                "model": "ThinkCentre M90",
                "status": "موجود در انبار",
                "currentEmployeeName": "",
                "currentLocationName": "انبار فناوری اطلاعات",
                "assignedDate": 9999999999
              }],
              "nodes": [{
                "nodeCode": "A02",
                "patchPanel": "A",
                "portNumber": 2,
                "status": "active",
                "ipAddress": "172.31.16.55"
              }],
              "consumables": [{
                "name": "کارتریج HP 05A",
                "category": "کارتریج",
                "serialNumber": "CRG-6860-1",
                "status": "تحویل به همکار",
                "currentEmployeeName": "امین جلالی",
                "quantity": 0,
                "unit": "کارتریج",
                "updatedAt": 9999999999
              }]
            }
        """.trimIndent()

        val parsed = BranchBackupHelper.fromJsonString(incomingJson)
        val summary = repository.mergeBranchPayload(parsed, policy = UsbSyncConflictPolicy.PREFER_ANDROID)

        // Under PREFER_ANDROID, local Android records must NOT be overwritten
        assertEquals(0, summary.assetsUpdated)
        assertEquals(0, summary.nodesUpdated)
        assertEquals(0, summary.consumablesUpdated)
        val localAsset = db.assetDao().getAssetById(assetId)!!
        assertEquals("HP", localAsset.brand)
        assertEquals("فعال - تحویل", localAsset.status)
        assertEquals("امین جلالی", localAsset.currentEmployeeName)
        val localNode = db.networkNodeDao().getNodeByCode(branchId, "A02")!!
        assertEquals("idle", localNode.status)
        val localCons = db.consumableDao().getConsumableById(consId)!!
        assertEquals("موجود در انبار", localCons.status)
    }

    @Test
    fun `audit P0 merge clears stale foreign keys on return to storage, idle node, skips orphan transfers, and matches non-serial consumables by name and category`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6870", branchName = "شعبه خاتم", subnetPrefix = "172.31.17."),
            seedDefaultPatchPanels = true
        )
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "فرهاد رضایی", personnelNumber = "6001", defaultLocation = "پذیرش")
        )
        val assetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6870/2001",
                category = "کامپیوتر",
                brand = "HP",
                model = "EliteDesk",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "فرهاد رضایی",
                currentLocationName = "پذیرش",
                isNetworkEnabled = true,
                networkNode = "A03",
                ipAddress = "172.31.17.30",
                assignedDate = 1000L
            )
        )
        val consId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "کارتریج HP 12A",
                category = "کارتریج",
                serialNumber = "CRG-6870-1",
                status = "تحویل به همکار",
                currentEmployeeId = empId,
                currentEmployeeName = "فرهاد رضایی",
                quantity = 0,
                unit = "کارتریج",
                updatedAt = 1000L
            )
        )
        val bulkConsId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "پچ‌کورد CAT6 2m",
                category = "کابل شبکه",
                compatibleModel = "مدل قدیم",
                serialNumber = "",
                status = "موجود در انبار",
                quantity = 5,
                unit = "عدد",
                updatedAt = 1000L
            )
        )

        val incomingJson = """
            {
              "schemaVersion": 9,
              "exportedAt": 5000,
              "branch": {
                "branchCode": "6870",
                "branchName": "شعبه خاتم",
                "subnetPrefix": "172.31.17."
              },
              "locations": [],
              "employees": [],
              "assets": [{
                "assetCode": "6870/2001",
                "category": "کامپیوتر",
                "brand": "HP",
                "model": "EliteDesk",
                "status": "موجود در انبار",
                "currentEmployeeName": "",
                "currentLocationName": "انبار فناوری اطلاعات",
                "assignedDate": 5000
              }],
              "nodes": [{
                "nodeCode": "A03",
                "patchPanel": "A",
                "portNumber": 3,
                "status": "idle",
                "ipAddress": "",
                "connectedDeviceTitle": "",
                "locationOrUser": ""
              }],
              "transfers": [{
                "assetCode": "NON-EXISTENT-9999",
                "fromEmployeeName": "فرهاد رضایی",
                "toEmployeeName": "انبار",
                "transferDate": 5000
              }],
              "consumables": [
                {
                  "name": "کارتریج HP 12A",
                  "category": "کارتریج",
                  "serialNumber": "CRG-6870-1",
                  "status": "موجود در انبار",
                  "currentEmployeeName": "",
                  "quantity": 1,
                  "unit": "کارتریج",
                  "updatedAt": 5000
                },
                {
                  "name": "پچ‌کورد CAT6 2m",
                  "category": "کابل شبکه",
                  "compatibleModel": "مدل جدید",
                  "serialNumber": "",
                  "status": "موجود در انبار",
                  "quantity": 12,
                  "unit": "عدد",
                  "updatedAt": 5000
                }
              ]
            }
        """.trimIndent()

        repository.mergeBranchPayload(
            incoming = BranchBackupHelper.fromJsonString(incomingJson),
            policy = UsbSyncConflictPolicy.PREFER_WINDOWS
        )

        val mergedAsset = db.assetDao().getAssetById(assetId)!!
        assertNull("Stale currentEmployeeId must be cleared when asset returns to storage", mergedAsset.currentEmployeeId)
        assertEquals("", mergedAsset.currentEmployeeName)

        val mergedNode = db.networkNodeDao().getNodeByCode(branchId, "A03")!!
        assertEquals("idle", mergedNode.status)
        assertNull("Stale connectedAssetId must be cleared when node becomes idle", mergedNode.connectedAssetId)

        val mergedCons = db.consumableDao().getConsumableById(consId)!!
        assertEquals("موجود در انبار", mergedCons.status)
        assertNull("Stale currentEmployeeId must be cleared when consumable returns to storage", mergedCons.currentEmployeeId)
        assertEquals("", mergedCons.currentEmployeeName)

        // Non-serial consumable must merge by name||category rather than duplicating when compatibleModel differs
        val allCons = db.consumableDao().getConsumablesByBranchOnce(branchId)
        assertEquals(2, allCons.size)
        assertEquals(12, db.consumableDao().getConsumableById(bulkConsId)!!.quantity)

        // Orphan transfer referencing missing asset must NOT be inserted
        val allTransfers = db.transferDao().getTransferLogsByBranchOnce(branchId)
        assertTrue(allTransfers.none { it.assetCode == "NON-EXISTENT-9999" || it.assetId == 0L })
    }

    @Test
    fun `audit P0 duplicate assetCode and duplicate consumable serialNumber throw DuplicateRecordException`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6880", branchName = "شعبه بهاباد")
        )
        repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6880/3001",
                category = "مانیتور",
                brand = "LG",
                model = "22MK400",
                status = "موجود در انبار"
            )
        )
        var duplicateAssetThrown = false
        try {
            repository.saveAsset(
                AssetEntity(
                    branchId = branchId,
                    assetCode = " 6880/3001 ",
                    category = "چاپگر",
                    brand = "HP",
                    model = "P2055",
                    status = "موجود در انبار"
                )
            )
        } catch (_: com.example.data.repository.DuplicateRecordException) {
            duplicateAssetThrown = true
        }
        assertTrue("Expected DuplicateRecordException for duplicate assetCode", duplicateAssetThrown)

        repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "ماوس A4Tech",
                category = "ماوس",
                serialNumber = "SN-ABC-01",
                quantity = 1,
                unit = "عدد"
            )
        )
        var duplicateSerialThrown = false
        try {
            repository.saveConsumable(
                ConsumableEntity(
                    branchId = branchId,
                    name = "ماوس دوم",
                    category = "ماوس",
                    serialNumber = "sn-abc-01",
                    quantity = 1,
                    unit = "عدد"
                )
            )
        } catch (_: com.example.data.repository.DuplicateRecordException) {
            duplicateSerialThrown = true
        }
        assertTrue("Expected DuplicateRecordException for duplicate consumable serialNumber", duplicateSerialThrown)
    }

    @Test
    fun `audit P0 and P1 ticket completion, repair vs scrap KPIs, presets parity, and CSV template`() = runBlocking {
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6890", branchName = "شعبه ابرکوه")
        )
        val assetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6890/4001",
                category = "کامپیوتر",
                brand = "Dell Wyse",
                model = "Wyse 5070",
                status = "فعال - تحویل",
                currentEmployeeId = null,
                currentEmployeeName = "محمد صادقی",
                currentLocationName = "مستمری‌ها"
            )
        )

        // 1. Assigned asset count must count status LIKE 'فعال%' even if currentEmployeeId is null
        assertEquals(1, repository.getAssignedAssetCount(branchId).first())

        // 2. Inserting an already-completed ticket must NOT set asset status to repair
        repository.insertTicket(
            MaintenanceTicketEntity(
                branchId = branchId,
                ticketNumber = "TKT-6890-001",
                assetId = assetId,
                assetCode = "6890/4001",
                assetTitle = "Dell Wyse Wyse 5070",
                employeeName = "محمد صادقی",
                locationName = "مستمری‌ها",
                issueDescription = "سرویس دوره‌ای",
                repairType = "سخت‌افزار",
                repairLocation = "داخل شعبه",
                status = "تکمیل شده",
                sentDate = 2000L
            )
        )
        val afterCompletedInsert = db.assetDao().getAssetById(assetId)!!
        assertEquals("فعال - تحویل", afterCompletedInsert.status)
        assertNotNull(afterCompletedInsert.lastMaintenanceDate)

        // 3. Opening a repair ticket sets repair status, and completing it restores "فعال - تحویل" using employeeName even when employeeId == null
        val openTkId = repository.insertTicket(
            MaintenanceTicketEntity(
                branchId = branchId,
                ticketNumber = "TKT-6890-002",
                assetId = assetId,
                assetCode = "6890/4001",
                assetTitle = "Dell Wyse Wyse 5070",
                employeeName = "محمد صادقی",
                locationName = "مستمری‌ها",
                issueDescription = "تعویض آداپتور",
                repairType = "سخت‌افزار",
                repairLocation = "برون‌سپاری",
                status = "در حال تعمیر",
                sentDate = 3000L
            )
        )
        assertEquals(1, repository.getRepairAssetCount(branchId).first())
        assertEquals(0, repository.getScrapAssetCount(branchId).first())

        val openTk = db.maintenanceDao().getTicketsByBranchOnce(branchId).first { it.id == openTkId }
        repository.updateTicket(openTk.copy(status = "تکمیل شده", solutionNotes = "آداپتور نو نصب شد"))
        val restoredAsset = db.assetDao().getAssetById(assetId)!!
        assertEquals("فعال - تحویل", restoredAsset.status)
        assertEquals(0, repository.getRepairAssetCount(branchId).first())

        // 4. Presets parity (v1.6): 10 populated jobRoleGroups across 13 jobRoleCategories, 13 cartridge models, Univo thin-client models, CSV template
        assertEquals(10, BranchPresets.jobRoleGroups.size)
        assertEquals(13, BranchPresets.jobRoleCategories.size)
        assertEquals(13, BranchPresets.defaultCartridgeModels.size)
        assertTrue(BranchPresets.modelsForBrand("کامپیوتر", "Univo").containsAll(listOf("U3160", "UR1H610", "UR1K3500S")))
        val csvTemplate = EmployeeImportHelper.generateEmployeeCsvTemplateFile(context)
        assertNotNull(csvTemplate)
        assertTrue(csvTemplate!!.name.endsWith(".csv"))
        assertTrue(csvTemplate.readText(Charsets.UTF_8).contains("نام,نام خانوادگی"))
    }

    @Test
    fun `v1_6 desktop parity - branch title formatting, Yazd subnets, exact categories, server HW, cartridges, job roles, migration, and schema v9 sync`() = runBlocking {
        // 1. Version & Branch title formatting (no duplicate "شعبه شعبه")
        assertEquals("1.6", BuildConfig.VERSION_NAME)
        assertEquals(16, BuildConfig.VERSION_CODE)
        assertEquals("شعبه اردکان", BranchPresets.formatBranchTitle("اردکان"))
        assertEquals("شعبه اردکان", BranchPresets.formatBranchTitle("شعبه اردکان"))
        assertEquals("شعبه", BranchPresets.formatBranchTitle("   "))

        // 2. Yazd IP presets & LTR display formatting without trailing '.' or 'x.'
        assertEquals(11, BranchPresets.commonSubnets.size)
        assertEquals("172.31.11.", BranchPresets.commonSubnets.first())
        assertEquals("172.31.", BranchPresets.commonSubnets.last())
        assertTrue(BranchPresets.commonSubnets.none { it.contains("x", ignoreCase = true) })
        assertEquals("172.31.11", BranchPresets.formatIpPrefixDisplay("172.31.11."))
        assertEquals("172.31", BranchPresets.formatIpPrefixDisplay("172.31."))

        // 3. Exact 11 asset categories order + Fax does not support dual IP
        assertEquals(
            listOf("کامپیوتر", "مانیتور", "چاپگر", "اسکنر", "فکس", "تلفن", "موبایل و تبلت", "ذخیره‌ساز", "نظارتی", "شبکه", "یو‌پی‌اس"),
            BranchPresets.assetCategories
        )
        assertFalse(BranchPresets.supportsDualIp("فکس"))
        assertFalse(BranchPresets.supportsDualIp("چاپگر"))
        assertFalse(BranchPresets.supportsDualIp("تلفن", "VoIP"))
        assertTrue(BranchPresets.supportsDualIp("کامپیوتر", "تین‌کلاینت"))
        assertTrue(BranchPresets.supportsDualIp("کامپیوتر", "سرور"))

        // 4. Unified hardware & exact v1.6 presets (no HW_SERVER_* split, server strictly under کامپیوتر)
        assertEquals(listOf("HP"), BranchPresets.brandsForCategory("کامپیوتر", "سرور"))
        assertEquals(listOf("ProLiant G5", "ProLiant G8"), BranchPresets.modelsForBrand("کامپیوتر", "سرور", "سرور").ifEmpty {
            BranchPresets.modelsForBrand("کامپیوتر", "HP", "سرور")
        })
        assertEquals(listOf("Green", "Awest"), BranchPresets.brandsForCategory("کامپیوتر", "کیس"))
        assertEquals(listOf("Green Ava Plus", "Awest"), BranchPresets.caseNamePresets)
        assertEquals(listOf("HP", "G&B", "Gplus"), BranchPresets.brandsForCategory("چاپگر"))
        assertEquals(listOf("Samsung", "LG", "MSI", "Univo"), BranchPresets.brandsForCategory("مانیتور"))
        assertEquals(listOf("Kodak", "Avision"), BranchPresets.brandsForCategory("اسکنر"))
        assertEquals(listOf("Yealink", "Fanvil"), BranchPresets.brandsForCategory("تلفن", "VoIP"))
        assertEquals(listOf("Canon"), BranchPresets.brandsForCategory("فکس"))
        assertEquals(listOf("MF4870dn"), BranchPresets.modelsForBrand("فکس", "Canon"))
        assertTrue(BranchPresets.cpuTypes.contains("Intel Xeon E5-2650"))
        assertTrue(BranchPresets.cpuTypes.contains("Intel Core i5-7400"))
        assertTrue(BranchPresets.ramSizes.contains("32 GB ECC"))
        assertTrue(BranchPresets.motherboardPresets.contains("HP ProLiant G8 System Board"))
        assertTrue(BranchPresets.tvSizes.contains("43\""))
        assertTrue(BranchPresets.externalCapacities.contains("1TB"))

        // 5. Cartridge auto-compatibility mapping (including Canon 728 -> Canon MF4870dn)
        assertEquals(13, BranchPresets.defaultCartridgeModels.size)
        assertEquals(listOf("Canon MF4870dn"), BranchPresets.compatiblePrintersForCartridge("Canon 728"))
        assertEquals(listOf("HP LaserJet P2035", "HP LaserJet P2055", "HP LaserJet P2055d"), BranchPresets.compatiblePrintersForCartridge("HP 05A (CE505A)"))
        assertEquals(listOf("G&B 1402DN"), BranchPresets.compatiblePrintersForCartridge("G&B T402"))
        assertEquals(listOf("Gplus G123DN"), BranchPresets.compatiblePrintersForCartridge("Gplus G23"))

        // 6. Job Role 13 categories, legacy "ALL" fallback, and unit-based suggested roles
        assertEquals(13, BranchPresets.jobRoleCategories.size)
        assertEquals("فناوری اطلاعات", BranchPresets.resolveJobRoleCategory("فناوری اطلاعات", "سمت دلخواه"))
        assertEquals("مالی و حسابداری", BranchPresets.resolveJobRoleCategory("ALL", "کارشناس حسابداری ارشد"))
        val suggestedIt = BranchPresets.suggestedRolesForUnit("فناوری اطلاعات", emptyList())
        assertTrue(suggestedIt.any { it.contains("فناوری اطلاعات") })

        // 7. One-time v1.6 migration & conditional "رک سرور" deletion
        db.configOptionDao().insertOption(
            ConfigOptionEntity(category = BranchPresets.OPT_RACK, itemGroup = "ALL", optionValue = "رک سرور")
        )
        db.configOptionDao().insertOption(
            ConfigOptionEntity(category = BranchPresets.OPT_MODEL, itemGroup = "چاپگر | Canon", optionValue = "LBP6030")
        )
        var presetsFlag = false
        var hwFlag = false
        repository.applyPresetsV16MigrationIfNeeded(
            isPresetsApplied = { presetsFlag },
            markPresetsApplied = { presetsFlag = true },
            isHwApplied = { hwFlag },
            markHwApplied = { hwFlag = true }
        )
        assertTrue(presetsFlag)
        assertTrue(hwFlag)
        val optsAfterMig = db.configOptionDao().getAllOptionsOnce()
        assertTrue(optsAfterMig.none { it.category == BranchPresets.OPT_RACK && it.optionValue == "رک سرور" })
        assertTrue(optsAfterMig.any { it.category == BranchPresets.OPT_MODEL && it.itemGroup == "سرور | HP" && it.optionValue == "ProLiant G8" })
        assertTrue(optsAfterMig.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == BranchPresets.HW_RAM_SIZE && it.optionValue == "32 GB ECC" })

        // If "رک سرور" IS used by a NetworkNode, migration must keep it intact!
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6811", branchName = "اردکان", subnetPrefix = "172.31.11.", secondarySubnetPrefix = "172.31.14.")
        )
        repository.createPatchPanel(branchId, "G", 4, "رک سرور")
        db.configOptionDao().insertOption(
            ConfigOptionEntity(category = BranchPresets.OPT_RACK, itemGroup = "ALL", optionValue = "رک سرور")
        )
        var presetsFlag2 = false
        repository.applyPresetsV16MigrationIfNeeded(
            isPresetsApplied = { presetsFlag2 },
            markPresetsApplied = { presetsFlag2 = true },
            isHwApplied = { true },
            markHwApplied = {}
        )
        val optsWhenRackInUse = db.configOptionDao().getAllOptionsOnce()
        assertTrue(optsWhenRackInUse.any { it.category == BranchPresets.OPT_RACK && it.optionValue == "رک سرور" })

        // 8. Schema v9 USB Sync preserves macAddress, secondaryIpAddress, hasAssetTag, SERVER_* HW, and categorized JOB_ROLE itemGroup
        repository.insertOption(
            ConfigOptionEntity(
                category = BranchPresets.OPT_JOB_ROLE,
                itemGroup = "حراست و نگهبانی",
                optionValue = "مسئول شیفت حراست"
            )
        )
        val srvId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6811/9001",
                hasAssetTag = true,
                category = "کامپیوتر",
                computerType = "سرور",
                brand = "HP",
                model = "ProLiant G8",
                motherboard = "HP ProLiant G8 System Board",
                cpuType = "Intel Xeon E5-2640 v2",
                ramSize = "32 GB ECC",
                storageDetails = "600GB SAS",
                ipAddress = "172.31.11.10",
                secondaryIpAddress = "172.31.14.10",
                macAddress = "AA:BB:CC:DD:EE:FF",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentLocationName = "اتاق سرور"
            )
        )
        assertTrue(srvId > 0L)

        val snapshot = repository.getBranchSnapshot(branchId)!!
        val syncJson = BranchBackupHelper.toSyncPackageJson(
            branches = listOf(snapshot),
            configOptions = db.configOptionDao().getAllOptionsOnce(),
            deviceName = "TaminNet-Test-v1.6"
        )
        assertTrue(syncJson.contains("\"schemaVersion\": 9") || syncJson.contains("\"schemaVersion\":9"))
        assertTrue(syncJson.contains("AA:BB:CC:DD:EE:FF"))
        assertTrue(syncJson.contains("172.31.14.10"))
        assertTrue(syncJson.contains("حراست و نگهبانی"))
        assertTrue(syncJson.contains("RAM_SIZE"))

        // Import/merge full USB sync package into a clean second DB and verify everything survives unchanged
        val db2 = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo2 = AssetRepository(db2)
            val pkg = BranchBackupHelper.fromSyncPackageJson(syncJson)
            val report = repo2.mergeBranchPayload(pkg.branches.first(), policy = UsbSyncConflictPolicy.SMART_MERGE)
            pkg.configOptions.forEach { repo2.insertOption(it) }
            assertTrue(report.assetsAdded >= 1)
            val syncedAsset = db2.assetDao().getAssetsByBranchOnce(report.targetBranchId).first { it.assetCode == "6811/9001" }
            assertEquals("AA:BB:CC:DD:EE:FF", syncedAsset.macAddress)
            assertEquals("172.31.14.10", syncedAsset.secondaryIpAddress)
            assertTrue(syncedAsset.hasAssetTag)
            assertEquals("HP ProLiant G8 System Board", syncedAsset.motherboard)
            val syncedOpts = db2.configOptionDao().getAllOptionsOnce()
            val syncedRole = syncedOpts.firstOrNull { it.category == BranchPresets.OPT_JOB_ROLE && it.optionValue == "مسئول شیفت حراست" }
            assertNotNull(syncedRole)
            assertEquals("حراست و نگهبانی", syncedRole!!.itemGroup)
            assertTrue(syncedOpts.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == BranchPresets.HW_CPU_TYPE })
        } finally {
            db2.close()
        }
    }

    @Test
    fun `v1_6 audit fixes - desktop SQLite 0-1 booleans, updatedAt SMART_MERGE, sequential tickets, and storage return node release`() = runBlocking {
        // 1. optFlexBoolean parses Desktop SQLite 0/1 integer booleans accurately
        val desktopJson = """
            {
              "schemaVersion": 9,
              "exportedAt": 1760000000000,
              "branch": {
                "branchCode": "6812",
                "branchName": "شعبه میبد",
                "subnetPrefix": "172.31.12."
              },
              "locations": [
                {"name": "انبار فناوری اطلاعات", "floor": "همکف", "isStorage": 1, "isDefault": 1}
              ],
              "employees": [],
              "assets": [
                {
                  "assetCode": "NT-6812-001",
                  "hasAssetTag": 0,
                  "category": "کامپیوتر",
                  "brand": "Univo",
                  "model": "U3160",
                  "isNetworkEnabled": 1,
                  "ipAddress": "172.31.12.20",
                  "status": "موجود در انبار",
                  "currentLocationName": "انبار فناوری اطلاعات",
                  "updatedAt": 1760000005000
                }
              ],
              "nodes": []
            }
        """.trimIndent()

        val parsed = BranchBackupHelper.fromJsonString(desktopJson)
        assertEquals(1, parsed.locations.size)
        assertTrue(parsed.locations.first().isStorage)
        assertTrue(parsed.locations.first().isDefault)
        assertEquals(1, parsed.assets.size)
        assertFalse(parsed.assets.first().hasAssetTag)
        assertTrue(parsed.assets.first().isNetworkEnabled)
        assertEquals(1760000005000L, parsed.assets.first().updatedAt)

        // 2. New branch imported with empty nodes auto-seeds Patch Panels A..F (144 nodes)
        val mergeNew = repository.mergeBranchPayload(parsed, policy = UsbSyncConflictPolicy.SMART_MERGE)
        assertEquals(1, mergeNew.branchAdded)
        assertEquals(0, mergeNew.branchMatched)
        val targetBranchId = mergeNew.targetBranchId
        assertEquals(144, db.networkNodeDao().getAllNodesByBranchOnce(targetBranchId).size)

        // 3. Assets.updatedAt wins SMART_MERGE on hardware/IP edit even when assignedDate is unchanged,
        //    and returning asset to storage clears its old network node
        val existingAsset = db.assetDao().getAssetsByBranchOnce(targetBranchId).first()
        val oldTs = 1760000001000L
        repository.saveAsset(
            existingAsset.copy(
                ramSize = "8 GB",
                networkNode = "A04",
                ipAddress = "172.31.12.20",
                status = "فعال - تحویل",
                currentEmployeeName = "کاربر تست",
                currentLocationName = "درآمد",
                assignedDate = oldTs,
                updatedAt = oldTs
            )
        )
        // Force stored updatedAt to oldTs so incoming newer updatedAt (oldTs + 50000) wins cleanly
        val storedBeforeMerge = db.assetDao().getAssetById(existingAsset.id)!!
        db.assetDao().updateAsset(storedBeforeMerge.copy(updatedAt = oldTs))
        assertEquals("active", db.networkNodeDao().getNodeByCode(targetBranchId, "A04")!!.status)

        val incomingUpdate = parsed.copy(
            assets = listOf(
                storedBeforeMerge.copy(
                    ramSize = "16 GB",
                    networkNode = "",
                    ipAddress = "",
                    status = "موجود در انبار",
                    currentEmployeeId = null,
                    currentEmployeeName = "",
                    currentLocationName = "انبار فناوری اطلاعات",
                    assignedDate = oldTs,
                    updatedAt = oldTs + 50_000L
                )
            )
        )
        val mergeUpdated = repository.mergeBranchPayload(incomingUpdate, policy = UsbSyncConflictPolicy.SMART_MERGE)
        assertEquals(1, mergeUpdated.branchMatched)
        assertEquals(1, mergeUpdated.assetsUpdated)
        val afterMergeAsset = db.assetDao().getAssetById(existingAsset.id)!!
        assertEquals("16 GB", afterMergeAsset.ramSize)
        assertEquals("موجود در انبار", afterMergeAsset.status)
        assertEquals("idle", db.networkNodeDao().getNodeByCode(targetBranchId, "A04")!!.status)

        // 4. Sequential ticket numbering TK-<branchCode>-0001, TK-<branchCode>-0002
        val tk1Id = repository.insertTicket(
            MaintenanceTicketEntity(
                branchId = targetBranchId,
                ticketNumber = "",
                assetId = existingAsset.id,
                assetCode = existingAsset.assetCode,
                assetTitle = "Univo U3160",
                employeeName = "",
                locationName = "انبار فناوری اطلاعات",
                issueDescription = "خرابی اول",
                repairType = "سخت‌افزاری",
                repairLocation = "درون‌سازمانی",
                status = "در انتظار تعمیر"
            )
        )
        val tk2Id = repository.insertTicket(
            MaintenanceTicketEntity(
                branchId = targetBranchId,
                ticketNumber = "",
                assetId = existingAsset.id,
                assetCode = existingAsset.assetCode,
                assetTitle = "Univo U3160",
                employeeName = "",
                locationName = "انبار فناوری اطلاعات",
                issueDescription = "خرابی دوم",
                repairType = "نرم‌افزاری",
                repairLocation = "درون‌سازمانی",
                status = "در انتظار تعمیر"
            )
        )
        val tickets = db.maintenanceDao().getTicketsByBranchOnce(targetBranchId)
        assertEquals("TK-6812-0001", tickets.first { it.id == tk1Id }.ticketNumber)
        assertEquals("TK-6812-0002", tickets.first { it.id == tk2Id }.ticketNumber)
    }

    @Test
    fun `v1_6 audit fixes - UsbSyncServer returns 400 on malformed JSON, scoped preset reset, location cascade, and consumable detach status`() = runBlocking {
        // 1. UsbSyncServer error handling (HTTP 400 on malformed JSON) + extended UsbSyncReport JSON keys
        val port = 19610 + (System.currentTimeMillis() % 300).toInt()
        val server = UsbSyncServer(
            port = port,
            onPingInfo = { org.json.JSONObject().apply { put("branchCount", 1) } },
            onExportPackage = { "{}" },
            onMergePackage = { body, _ ->
                // Trigger JSONException on invalid payload
                org.json.JSONObject(body)
                com.example.utils.UsbSyncReport(
                    branchesCreated = 1,
                    branchesMatched = 2,
                    transfersAdded = 3,
                    maintenanceLogsAdded = 4
                ) to "{}"
            },
            onStatusUpdate = {}
        )
        assertTrue(server.sessionPin.toInt() in 1000..9999)
        val reportJson = com.example.utils.UsbSyncReport(
            branchesCreated = 1,
            branchesMatched = 2,
            transfersAdded = 3,
            maintenanceLogsAdded = 4
        ).toJson()
        assertEquals(1, reportJson.getInt("branchesCreated"))
        assertEquals(2, reportJson.getInt("branchesMatched"))
        assertEquals(3, reportJson.getInt("transfersAdded"))
        assertEquals(4, reportJson.getInt("maintenanceLogsAdded"))

        assertTrue(server.start(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)))
        try {
            val badConn = java.net.URL("http://127.0.0.1:$port/api/v1/sync").openConnection() as java.net.HttpURLConnection
            badConn.requestMethod = "POST"
            badConn.doOutput = true
            badConn.setRequestProperty("X-Sync-Token", server.sessionPin)
            badConn.setRequestProperty("Content-Type", "application/json")
            badConn.outputStream.use { it.write("{ invalid json !!!".toByteArray()) }
            assertEquals(400, badConn.responseCode)
            badConn.disconnect()
        } finally {
            server.stop()
        }

        // 2. Scoped preset reset: resetting cartridge models must NOT delete custom printer models
        repository.insertOption(
            ConfigOptionEntity(category = BranchPresets.OPT_MODEL, itemGroup = "چاپگر | HP", optionValue = "Custom-HP-999")
        )
        repository.insertOption(
            ConfigOptionEntity(category = BranchPresets.OPT_MODEL, itemGroup = "کارتریج", optionValue = "Custom-Toner-X")
        )
        repository.resetPresetsToDefault(categoryFilter = BranchPresets.OPT_MODEL, itemGroupFilter = "کارتریج")
        val optsAfterCartridgeReset = db.configOptionDao().getAllOptionsOnce()
        assertTrue(
            "Custom printer model must survive scoped cartridge reset",
            optsAfterCartridgeReset.any { it.category == BranchPresets.OPT_MODEL && it.itemGroup == "چاپگر | HP" && it.optionValue == "Custom-HP-999" }
        )
        assertFalse(
            "Custom cartridge model must be removed by scoped cartridge reset",
            optsAfterCartridgeReset.any { it.category == BranchPresets.OPT_MODEL && it.itemGroup == "کارتریج" && it.optionValue == "Custom-Toner-X" }
        )

        // 3. Location rename cascades to employees, assets, consumables, and nodes
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6813", branchName = "شعبه تفت"),
            seedStandardLocations = true,
            seedDefaultPatchPanels = true
        )
        val loc = db.locationDao().getLocationsByBranchOnce(branchId).first { it.name == "وصول حق بیمه" }
        val empId = repository.saveEmployee(
            EmployeeEntity(branchId = branchId, fullName = "کاظم امیری", personnelNumber = "8801", defaultLocation = "وصول حق بیمه")
        )
        val assetId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6813/101",
                category = "کامپیوتر",
                brand = "Univo",
                model = "U3160",
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "کاظم امیری",
                currentLocationName = "وصول حق بیمه",
                networkNode = "A01",
                ipAddress = "172.31.13.10",
                isNetworkEnabled = true
            )
        )
        val consId = repository.saveConsumable(
            ConsumableEntity(
                branchId = branchId,
                name = "ماوس بی‌سیم",
                category = "ماوس",
                serialNumber = "MS-6813-1",
                status = "موجود در انبار",
                quantity = 1,
                unit = "عدد"
            )
        )
        val cons = db.consumableDao().getConsumableById(consId)!!
        repository.issueConsumable(
            consumable = cons,
            issue = ConsumableIssueEntity(
                branchId = branchId,
                consumableId = consId,
                consumableName = cons.name,
                category = cons.category,
                serialNumber = cons.serialNumber,
                employeeId = empId,
                employeeName = "کاظم امیری",
                locationName = "وصول حق بیمه"
            )
        )

        repository.updateLocation(loc.copy(name = "واحد درآمد و حق بیمه"))
        assertEquals("واحد درآمد و حق بیمه", db.employeeDao().getEmployeesByBranchOnce(branchId).first { it.id == empId }.defaultLocation)
        assertEquals("واحد درآمد و حق بیمه", db.assetDao().getAssetById(assetId)!!.currentLocationName)
        assertEquals("واحد درآمد و حق بیمه", db.consumableDao().getConsumableById(consId)!!.currentLocationName)
        assertEquals("کاظم امیری | واحد درآمد و حق بیمه", db.networkNodeDao().getNodeByCode(branchId, "A01")!!.locationOrUser)

        // 4. Deleting employee detaches issued serial consumable back to "موجود در انبار" with quantity = 1
        val savedEmp = db.employeeDao().getEmployeesByBranchOnce(branchId).first { it.id == empId }
        repository.deleteEmployee(savedEmp)
        val detachedCons = db.consumableDao().getConsumableById(consId)!!
        assertNull(detachedCons.currentEmployeeId)
        assertEquals("", detachedCons.currentEmployeeName)
        assertEquals("", detachedCons.currentLocationName)
        assertEquals("موجود در انبار", detachedCons.status)
        assertEquals(1, detachedCons.quantity)
    }

    @Test
    fun `v1_6 latest desktop parity - hw presets backfill, 8-col dropdown template, normalized USB branch merge, job role and computer subType`() = runBlocking {
        // 1. Unified hardware presets (client + server merged), Avision AV332U, and jobRoleGroups update
        assertTrue(BranchPresets.cpuTypes.contains("Intel Core i5-7400"))
        assertTrue(BranchPresets.cpuTypes.contains("Intel Xeon E5-2650"))
        assertTrue(BranchPresets.cpuSeriesList.contains("Gen 7"))
        assertTrue(BranchPresets.motherboardPresets.containsAll(listOf("ASUS PRIME B760M-A", "ASUS PRIME Z270-A", "Intel 440BX Desktop Reference Platform")))
        assertTrue(BranchPresets.modelsForBrand("اسکنر", "Avision").contains("AV332U"))
        val jobRoleMap = BranchPresets.jobRoleGroups.toMap()
        assertTrue(jobRoleMap["وصول حق بیمه"].orEmpty().contains("مسئول مطالبات"))
        assertFalse(jobRoleMap["اجرائیات"].orEmpty().contains("مسئول مطالبات"))

        // 2. One-time HW/Scanner backfill merges any legacy SERVER_* items into unified HW_* groups
        db.configOptionDao().insertOption(
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = "SERVER_CPU_TYPE", optionValue = "Intel Xeon E5-2650")
        )
        db.configOptionDao().insertOption(
            ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = "SERVER_MOTHERBOARD", optionValue = "Intel 440BX Desktop Reference Platform")
        )
        var backfillFlag = false
        repository.applyPresetsV16HwScannerBackfillIfNeeded(
            isApplied = { backfillFlag },
            markApplied = { backfillFlag = true }
        )
        assertTrue(backfillFlag)

        val allOptions = db.configOptionDao().getAllOptionsOnce()
        assertFalse(allOptions.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup.startsWith("SERVER_") })
        assertTrue(allOptions.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == BranchPresets.HW_CPU_TYPE && it.optionValue == "Intel Xeon E5-2650" })
        assertTrue(allOptions.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == BranchPresets.HW_MOTHERBOARD && it.optionValue == "Intel 440BX Desktop Reference Platform" })
        assertTrue(allOptions.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == BranchPresets.HW_CPU_TYPE && it.optionValue == "Intel Core i5-7400" })
        assertTrue(allOptions.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == BranchPresets.HW_CPU_SERIES && it.optionValue == "Gen 7" })
        assertTrue(allOptions.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == BranchPresets.HW_MOTHERBOARD && it.optionValue == "ASUS PRIME B760M-A" })
        assertTrue(allOptions.any { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == BranchPresets.HW_MOTHERBOARD && it.optionValue == "ASUS PRIME Z270-A" })
        assertTrue(allOptions.any { it.category == BranchPresets.OPT_MODEL && it.itemGroup == "اسکنر | Avision" && it.optionValue == "AV332U" })

        // 3. ensureBrandAndModelSaved routes computer sub-types cleanly
        repository.ensureBrandAndModelSaved(
            assetCategory = "کامپیوتر",
            brand = "HP",
            model = "EliteDesk 800 G6",
            subType = "مینی‌کیس"
        )
        val afterSubTypeSave = db.configOptionDao().getAllOptionsOnce()
        assertTrue(afterSubTypeSave.any { it.category == BranchPresets.OPT_BRAND && it.itemGroup == "کامپیوتر | مینی‌کیس" && it.optionValue == "HP" })
        assertTrue(afterSubTypeSave.any { it.category == BranchPresets.OPT_MODEL && it.itemGroup == "کامپیوتر | HP" && it.optionValue == "EliteDesk 800 G6" })

        // 4. 8-column Employee XLSX template with hidden Lists sheet, text cell format, and Excel data validations
        val liveUnits = listOf("فناوری اطلاعات", "وصول حق بیمه", "واحد ویژه اردکان")
        val liveRoles = listOf("کارشناس فناوری اطلاعات", "مسئول مطالبات")
        val xlsxTemplate = EmployeeImportHelper.generateEmployeeTemplateFile(
            context = context,
            branchLocations = liveUnits,
            jobRoles = liveRoles
        )
        assertNotNull(xlsxTemplate)
        ZipFile(xlsxTemplate!!).use { zip ->
            val workbookXml = zip.getInputStream(zip.getEntry("xl/workbook.xml")).bufferedReader().readText()
            val stylesXml = zip.getInputStream(zip.getEntry("xl/styles.xml")).bufferedReader().readText()
            val sheet1Xml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
            val sheet2Xml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet2.xml")).bufferedReader().readText()

            assertTrue(workbookXml.contains("name=\"Lists\"") && workbookXml.contains("state=\"hidden\""))
            assertTrue(stylesXml.contains("numFmtId=\"49\""))
            assertTrue(sheet1Xml.contains("<dataValidations count=\"2\">"))
            assertTrue(sheet1Xml.contains("sqref=\"F2:F500\""))
            assertTrue(sheet1Xml.contains("Lists!\$A\$2:\$A\$4"))
            assertTrue(sheet1Xml.contains("sqref=\"G2:G500\""))
            assertTrue(sheet1Xml.contains("Lists!\$B\$2:\$B\$3"))
            assertTrue(sheet1Xml.contains("showDropDown=\"0\""))
            assertTrue(sheet1Xml.contains("نام خانوادگی"))
            assertTrue(sheet2Xml.contains("واحد ویژه اردکان"))
            assertTrue(sheet2Xml.contains("مسئول مطالبات"))
        }

        // Untouched template sample row (علی رضایی / 1001 / 4430000001) is skipped cleanly on import
        val untouchedParse = EmployeeImportHelper.parseEmployeesFromBytes(
            branchId = 1L,
            rawBytes = xlsxTemplate.readBytes()
        )
        assertEquals(0, untouchedParse.employees.size)
        assertEquals(1, untouchedParse.skippedEmpty)

        // 8-column separated first/last name CSV & legacy 7-column CSV both parse accurately (including "نام واحد" not misread as first name)
        val new8ColCsv = buildString {
            appendLine("نام,نام خانوادگی,شماره پرسنلی,کد ملی,شماره موبایل,نام واحد,سمت سازمانی,داخلی تلفن")
            appendLine("علی,رضایی,1001,4430000001,09131510000,فناوری اطلاعات,کارشناس فناوری اطلاعات,101")
            appendLine("مریم,حسینی,2045,4431234567,09132223344,وصول حق بیمه,مسئول مطالبات,208")
        }.toByteArray(Charsets.UTF_8)
        val parsed8Col = EmployeeImportHelper.parseEmployeesFromBytes(branchId = 1L, rawBytes = new8ColCsv)
        assertEquals(1, parsed8Col.employees.size)
        assertEquals(1, parsed8Col.skippedEmpty)
        val emp8 = parsed8Col.employees.first()
        assertEquals("مریم حسینی", emp8.fullName)
        assertEquals("2045", emp8.personnelNumber)
        assertEquals("4431234567", emp8.nationalCode)
        assertEquals("09132223344", emp8.phoneNumber)
        assertEquals("وصول حق بیمه", emp8.defaultLocation)
        assertEquals("مسئول مطالبات", emp8.roleTitle)
        assertEquals("208", emp8.extensionNumber)

        val legacy7ColCsv = buildString {
            appendLine("نام و نام خانوادگی,شماره پرسنلی,کد ملی,موبایل,نام واحد,سمت,داخلی")
            appendLine("سعید اکبری,3010,4439988776,09139998877,مالی و حسابداری,حسابدار,305")
        }.toByteArray(Charsets.UTF_8)
        val parsed7Col = EmployeeImportHelper.parseEmployeesFromBytes(branchId = 1L, rawBytes = legacy7ColCsv)
        assertEquals(1, parsed7Col.employees.size)
        assertEquals("سعید اکبری", parsed7Col.employees.first().fullName)
        assertEquals("مالی و حسابداری", parsed7Col.employees.first().defaultLocation)
        assertEquals("حسابدار", parsed7Col.employees.first().roleTitle)

        // 5. Normalized branch matching in USB Sync prevents duplicate branches ("اردکان" vs "شعبه اردکان")
        assertEquals("اردکان", BranchPresets.normalizeBranchBaseName("شعبه اردکان"))
        assertEquals("اردکان", BranchPresets.normalizeBranchBaseName("اردکان"))

        val existingBranchId = repository.createBranch(
            BranchEntity(branchCode = "6811", branchName = "اردکان", province = "یزد")
        )
        val incomingFromDesktop = BranchBackupPayload(
            branch = BranchEntity(branchCode = "", branchName = "شعبه اردکان", province = "یزد"),
            locations = emptyList(),
            employees = listOf(
                EmployeeEntity(branchId = 0L, fullName = "حسن محمدی", personnelNumber = "7701", defaultLocation = "فناوری اطلاعات")
            ),
            assets = emptyList(),
            transfers = emptyList(),
            tickets = emptyList(),
            maintenanceLogs = emptyList(),
            nodes = emptyList(),
            consumables = emptyList(),
            consumableIssues = emptyList()
        )
        val mergeStats = repository.mergeBranchPayload(incomingFromDesktop, preferIncomingOnConflict = true)
        val branchesAfterMerge = db.branchDao().getAllBranchesOnce()
        assertEquals(1, branchesAfterMerge.size)
        assertEquals(existingBranchId, branchesAfterMerge.first().id)
        assertEquals(1, mergeStats.employeesAdded)
        assertTrue(db.employeeDao().getEmployeesByBranchOnce(existingBranchId).any { it.fullName == "حسن محمدی" })
    }

    @Test
    fun `v1_6 voip pass-through, dhcp mode, hostname, mandatory recipient, smart voip ext, non-personnel units, and pension roles`() = runBlocking {
        // 1. Version & Default Theme lock
        assertEquals("1.6", BuildConfig.VERSION_NAME)
        assertEquals(16, BuildConfig.VERSION_CODE)
        assertEquals(com.example.ui.theme.AppThemePalette.TAMIN_BLUE, com.example.ui.theme.AppThemePalette.fromKey(null))

        // 2. DHCP & Hostname helpers
        assertTrue(BranchPresets.isDhcpIp("DHCP"))
        assertTrue(BranchPresets.isDhcpIp("DHCP:172.31.11.55"))
        assertFalse(BranchPresets.isDhcpIp("172.31.11.55"))
        assertEquals("DHCP", BranchPresets.formatIpDisplay("DHCP"))
        assertEquals("DHCP · 172.31.11.55", BranchPresets.formatIpDisplay("DHCP:172.31.11.55"))
        assertEquals("172.31.11.55", BranchPresets.extractPlainIpForCopy("DHCP:172.31.11.55"))
        assertEquals("", BranchPresets.extractPlainIpForCopy("DHCP"))
        assertEquals("DHCP:172.31.11.55", BranchPresets.composeDhcpIp("172.31.11.55"))
        assertEquals("DHCP", BranchPresets.composeDhcpIp(""))
        assertEquals("172.31.11.55", BranchPresets.normalizeIpValue("172.31.11.55"))
        assertEquals("WS-4430123456", BranchPresets.normalizeHostName("  ws-4430123456  "))
        assertTrue(BranchPresets.supportsHostName("کامپیوتر", "کیس"))
        assertTrue(BranchPresets.supportsHostName("کامپیوتر", "لپ‌تاپ"))
        assertTrue(BranchPresets.supportsHostName("کامپیوتر", "سرور"))
        assertFalse(BranchPresets.supportsHostName("تلفن", "VoIP"))
        assertFalse(BranchPresets.supportsHostName("چاپگر", ""))

        // 3. Pension job roles & unified "اداری و دبیرخانه"
        val jobMap = BranchPresets.jobRoleGroups.toMap()
        assertEquals(10, BranchPresets.jobRoleGroups.size)
        assertTrue(jobMap["مستمری ها"].orEmpty().containsAll(listOf("مسئول واحد مستمری", "کارشناس مستمری")))
        assertTrue(jobMap.containsKey("اداری و دبیرخانه"))
        assertFalse(jobMap.containsKey("اداری و پشتیبانی"))
        assertEquals("اداری و دبیرخانه", BranchPresets.resolveJobRoleCategory("اداری و پشتیبانی", "کارشناس اداری"))

        // 4. Non-personnel location detection & Employee Excel template filtering
        assertTrue(BranchPresets.isNonPersonnelLocation("اتاق سرور"))
        assertTrue(BranchPresets.isNonPersonnelLocation("اتاق برق"))
        assertTrue(BranchPresets.isNonPersonnelLocation("انبار فناوری اطلاعات"))
        assertFalse(BranchPresets.isNonPersonnelLocation("فناوری اطلاعات"))
        assertFalse(BranchPresets.isNonPersonnelLocation("مستمری‌ها"))

        val templateFile = EmployeeImportHelper.generateEmployeeTemplateFile(
            context = context,
            branchLocations = listOf("فناوری اطلاعات", "مستمری‌ها", "اتاق سرور", "انبار فناوری اطلاعات", "اتاق برق"),
            jobRoles = listOf("مسئول واحد مستمری", "کارشناس مستمری")
        )
        assertNotNull(templateFile)
        ZipFile(templateFile!!).use { zip ->
            val sheet2Xml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet2.xml")).bufferedReader().readText()
            assertTrue(sheet2Xml.contains("فناوری اطلاعات"))
            assertTrue(sheet2Xml.contains("مستمری‌ها"))
            assertFalse(sheet2Xml.contains("اتاق سرور"))
            assertFalse(sheet2Xml.contains("انبار فناوری اطلاعات"))
            assertFalse(sheet2Xml.contains("اتاق برق"))
        }

        // 5. Mandatory recipient rule for network node binding
        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6820", branchName = "شعبه میبد", province = "یزد"),
            seedDefaultPatchPanels = true
        )
        var warehouseRejected = false
        try {
            repository.saveAsset(
                AssetEntity(
                    branchId = branchId,
                    assetCode = "6820/1001",
                    category = "کامپیوتر",
                    brand = "HP",
                    model = "ProDesk",
                    status = "موجود در انبار",
                    currentLocationName = "انبار فناوری اطلاعات",
                    networkNode = "A01",
                    ipAddress = "172.31.11.20",
                    isNetworkEnabled = true
                )
            )
        } catch (_: com.example.data.repository.NetworkBindingValidationException) {
            warehouseRejected = true
        }
        assertTrue("Warehouse asset must not bind to a network node", warehouseRejected)

        var missingRecipientRejected = false
        try {
            repository.saveAsset(
                AssetEntity(
                    branchId = branchId,
                    assetCode = "6820/1002",
                    category = "کامپیوتر",
                    brand = "HP",
                    model = "ProDesk",
                    status = "فعال - تحویل",
                    currentEmployeeName = "",
                    currentLocationName = "فناوری اطلاعات",
                    networkNode = "A01",
                    ipAddress = "172.31.11.21",
                    isNetworkEnabled = true
                )
            )
        } catch (_: com.example.data.repository.NetworkBindingValidationException) {
            missingRecipientRejected = true
        }
        assertTrue("Asset without recipient must not bind to a network node", missingRecipientRejected)

        // 6. Smart VoIP Extension (prefers Employee profile extension over asset.voipExtension)
        val empId = repository.saveEmployee(
            EmployeeEntity(
                branchId = branchId,
                fullName = "حسین کریمی",
                personnelNumber = "5001",
                defaultLocation = "مستمری‌ها",
                roleTitle = "کارشناس مستمری",
                extensionNumber = "312"
            )
        )
        val employee = db.employeeDao().getEmployeesByBranchOnce(branchId).first { it.id == empId }

        // 7. Voice + Data Pass-Through coexistence on single node A01 with DHCP & Hostname
        val pcId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6820/2001",
                category = "کامپیوتر",
                computerType = "کیس",
                brand = "Green",
                model = "Ava Plus",
                caseName = "Green Ava Plus",
                hostName = "ws-4431112222",
                networkNode = "A01",
                ipAddress = "DHCP:172.31.11.44",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = employee.fullName,
                currentLocationName = "مستمری‌ها"
            )
        )
        val voipId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6820/2002",
                category = "تلفن VoIP",
                brand = "Yealink",
                model = "T27G",
                voipExtension = "999",
                networkNode = "A01",
                ipAddress = "DHCP",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = employee.fullName,
                currentLocationName = "مستمری‌ها"
            )
        )

        val savedPc = db.assetDao().getAssetById(pcId)!!
        val savedVoip = db.assetDao().getAssetById(voipId)!!
        assertEquals("WS-4431112222", savedPc.hostName)
        assertEquals("A01", savedPc.networkNode)
        assertEquals("A01", savedVoip.networkNode)
        assertEquals("312", BranchPresets.resolveEffectiveVoipExtension(savedVoip, listOf(employee)))

        val sharedNode = db.networkNodeDao().getNodeByCode(branchId, "A01")!!
        assertEquals("active", sharedNode.status)
        assertEquals(pcId, sharedNode.connectedAssetId)
        assertEquals("WS-4431112222", sharedNode.hostName)
        assertEquals("DHCP:172.31.11.44", sharedNode.ipAddress)

        // Removing VoIP keeps PC active on A01
        repository.deleteAsset(savedVoip)
        val afterVoipDelete = db.networkNodeDao().getNodeByCode(branchId, "A01")!!
        assertEquals("active", afterVoipDelete.status)
        assertEquals(pcId, afterVoipDelete.connectedAssetId)

        // Re-add VoIP on A01, then remove PC -> VoIP is promoted to primary on A01
        val voip2Id = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6820/2003",
                category = "تلفن VoIP",
                brand = "Yealink",
                model = "T31P",
                networkNode = "A01",
                ipAddress = "172.31.11.88",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = employee.fullName,
                currentLocationName = "مستمری‌ها"
            )
        )
        repository.deleteAsset(db.assetDao().getAssetById(pcId)!!)
        val afterPcDelete = db.networkNodeDao().getNodeByCode(branchId, "A01")!!
        assertEquals("active", afterPcDelete.status)
        assertEquals(voip2Id, afterPcDelete.connectedAssetId)
        assertEquals("172.31.11.88", afterPcDelete.ipAddress)
        assertEquals("", afterPcDelete.hostName)

        // Network printer remains exclusive on A01 and detaches existing VoIP
        val printerId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6820/2004",
                category = "چاپگر",
                computerType = "لیزری شبکه",
                brand = "HP",
                model = "LaserJet Pro M404dn",
                networkNode = "A01",
                ipAddress = "172.31.11.90",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentEmployeeName = "واحد مستمری‌ها",
                currentLocationName = "مستمری‌ها"
            )
        )
        val detachedVoip = db.assetDao().getAssetById(voip2Id)!!
        assertEquals("", detachedVoip.networkNode)
        val printerNode = db.networkNodeDao().getNodeByCode(branchId, "A01")!!
        assertEquals(printerId, printerNode.connectedAssetId)

        // 8. Backup JSON round-trip preserves hostName & DHCP IP while keeping schemaVersion = 9
        val pc3Id = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6820/2005",
                category = "کامپیوتر",
                computerType = "کیس",
                brand = "Green",
                model = "Ava Plus",
                hostName = "WS-682010",
                networkNode = "A02",
                ipAddress = "DHCP:172.31.11.95",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = employee.fullName,
                currentLocationName = "مستمری‌ها"
            )
        )
        val snapshot = repository.getBranchSnapshot(branchId)!!
        val exportedJson = BranchBackupHelper.toJsonString(snapshot)
        assertTrue(exportedJson.contains("\"schemaVersion\": 9"))
        assertTrue(exportedJson.contains("WS-682010"))
        assertTrue(exportedJson.contains("DHCP:172.31.11.95"))
        val parsedPayload = BranchBackupHelper.fromJsonString(exportedJson)
        val parsedPc = parsedPayload.assets.first { it.assetCode == "6820/2005" }
        assertEquals("WS-682010", parsedPc.hostName)
        assertEquals("DHCP:172.31.11.95", parsedPc.ipAddress)
        val parsedNodeA02 = parsedPayload.nodes.first { it.nodeCode == "A02" }
        assertEquals("WS-682010", parsedNodeA02.hostName)

        // 9. Excel export includes "برند کیس", "نام سیستم (Hostname)", and formatted DHCP IP
        val assetsXlsx = ExcelExportHelper.exportAssetsToExcel(
            context = context,
            branch = db.branchDao().getBranchById(branchId)!!,
            assets = listOf(db.assetDao().getAssetById(pc3Id)!!),
            employees = listOf(employee)
        )
        assertNotNull(assetsXlsx)
        ZipFile(assetsXlsx!!).use { zip ->
            val sheetXml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
            assertTrue(sheetXml.contains("برند / برند کیس"))
            assertTrue(sheetXml.contains("نام سیستم ("))
            assertTrue(sheetXml.contains("Hostname"))
            assertTrue(sheetXml.contains("WS-682010"))
            assertTrue(sheetXml.contains("DHCP · 172.31.11.95"))
        }
    }

    @Test
    fun `v1_6 unified desktop parity - 11 categories, dynamic IT officer, Pass-Through secondary slot, and bilingual RichText auto-height Excel`() = runBlocking {
        // 1. Legacy category & subtype normalization to exact 11-category standard
        assertEquals("تلفن" to "VoIP", BranchPresets.normalizeCategoryAndSubType("تلفن VoIP", ""))
        assertEquals("کامپیوتر" to "سرور", BranchPresets.normalizeCategoryAndSubType("تجهیزات شبکه", "سرور"))
        assertEquals("کامپیوتر" to "لپ‌تاپ", BranchPresets.normalizeCategoryAndSubType("تبلت و لپ‌تاپ", "لپ‌تاپ"))
        assertEquals("موبایل و تبلت" to "تبلت", BranchPresets.normalizeCategoryAndSubType("تبلت و لپ‌تاپ", ""))
        assertEquals("ذخیره‌ساز" to "NAS", BranchPresets.normalizeCategoryAndSubType("تجهیزات شبکه", "NAS"))
        assertEquals("یو‌پی‌اس" to "", BranchPresets.normalizeCategoryAndSubType("UPS", ""))
        assertEquals("نظارتی" to "دوربین مداربسته", BranchPresets.normalizeCategoryAndSubType("صوتی، تصویری و نظارتی", "دوربین مداربسته"))
        assertFalse(BranchPresets.subTypesForCategory("تجهیزات شبکه").contains("سرور"))
        assertTrue(BranchPresets.subTypesForCategory("کامپیوتر").contains("سرور"))
        assertEquals(BranchPresets.IP_MODE_DHCP, BranchPresets.defaultIpModeForAsset("تلفن", "VoIP"))
        assertEquals(BranchPresets.IP_MODE_STATIC, BranchPresets.defaultIpModeForAsset("کامپیوتر", "کیس"))
        assertTrue(BranchPresets.isNetworkDefaultCategory("ذخیره‌ساز", "NAS"))
        assertTrue(BranchPresets.isNetworkDefaultCategory("نظارتی", "NVR"))

        // 2. Dynamic IT officer resolution when branch.itOfficerName is blank
        val empList = listOf(
            EmployeeEntity(id = 1L, branchId = 1L, fullName = "مهدی راد", personnelNumber = "1001", defaultLocation = "وصول حق بیمه", roleTitle = "کارشناس درآمد"),
            EmployeeEntity(id = 2L, branchId = 1L, fullName = "مهندس بیژن مولودی", personnelNumber = "1002", defaultLocation = "فناوری اطلاعات", roleTitle = "مسئول واحد فناوری اطلاعات")
        )
        assertEquals("مهندس بیژن مولودی", BranchPresets.resolveItOfficerName("", empList))
        assertEquals("مهندس کریمی", BranchPresets.resolveItOfficerName("مهندس کریمی", empList))

        // 3. LocationType inference & VoIP Pass-Through secondary slot persistence + JSON schema v9 round-trip
        assertEquals("storage", BranchPresets.inferLocationType("انبار فناوری اطلاعات", isStorage = true))
        assertEquals("technical", BranchPresets.inferLocationType("اتاق سرور", isStorage = false))
        assertEquals("personnel", BranchPresets.inferLocationType("مستمری ها", isStorage = false))

        val branchId = repository.createBranch(
            BranchEntity(branchCode = "6830", branchName = "شعبه اشکذر", itOfficerName = ""),
            seedStandardLocations = true,
            seedDefaultPatchPanels = true
        )
        val empId = repository.saveEmployee(
            EmployeeEntity(
                branchId = branchId,
                fullName = "مهندس بیژن مولودی",
                personnelNumber = "365290",
                nationalCode = "4430011223",
                phoneNumber = "09131510000",
                defaultLocation = "فناوری اطلاعات",
                roleTitle = "مسئول واحد فناوری اطلاعات",
                extensionNumber = "104"
            )
        )
        val pcId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6830/1001",
                category = "کامپیوتر",
                computerType = "کیس",
                brand = "",
                caseName = "Green Ava Plus",
                motherboard = "ASUS PRIME H610M-K",
                cpuType = "Intel Core i5-12400",
                ramSize = "16 GB DDR4",
                storageDetails = "512GB NVMe SSD + 1TB HDD",
                hostName = "WS-4430011223",
                ipMode = BranchPresets.IP_MODE_STATIC,
                ipAddress = "172.31.11.30",
                networkNode = "A04",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "مهندس بیژن مولودی",
                currentLocationName = "فناوری اطلاعات"
            )
        )
        val voipId = repository.saveAsset(
            AssetEntity(
                branchId = branchId,
                assetCode = "6830/1002",
                category = "تلفن",
                computerType = "VoIP",
                brand = "Yealink",
                model = "T31P",
                ipMode = BranchPresets.IP_MODE_DHCP,
                ipAddress = "DHCP",
                networkNode = "A04",
                isNetworkEnabled = true,
                status = "فعال - تحویل",
                currentEmployeeId = empId,
                currentEmployeeName = "مهندس بیژن مولودی",
                currentLocationName = "فناوری اطلاعات"
            )
        )
        val passNode = db.networkNodeDao().getNodeByCode(branchId, "A04")!!
        assertEquals(pcId, passNode.connectedAssetId)
        assertEquals(voipId, passNode.secondaryConnectedAssetId)
        assertTrue(passNode.secondaryConnectedDeviceTitle.contains("Yealink"))
        assertEquals("DHCP", passNode.secondaryAssetIpAddress)

        // Schema v9 backup preserves ipMode, locationType, and secondary Pass-Through fields
        val snap = repository.getBranchSnapshot(branchId)!!
        val json = BranchBackupHelper.toJsonString(snap)
        val restored = BranchBackupHelper.fromJsonString(json)
        assertEquals(BranchPresets.IP_MODE_DHCP, restored.assets.first { it.assetCode == "6830/1002" }.ipMode)
        assertEquals(voipId, restored.nodes.first { it.nodeCode == "A04" }.secondaryConnectedAssetId)
        assertTrue(restored.locations.any { it.name == "اتاق سرور" && it.locationType == "technical" })

        // 4. Bilingual RichText Excel engine (B Titr / B Nazanin / Calibri, <r><rPr>, auto row height, print setup, employees export)
        val branch = db.branchDao().getBranchById(branchId)!!
        val assets = db.assetDao().getAssetsByBranchOnce(branchId)
        val employees = db.employeeDao().getEmployeesByBranchOnce(branchId)

        val assetsExcel = ExcelExportHelper.exportAssetsToExcel(context, branch, assets, employees = employees)
        assertNotNull(assetsExcel)
        ZipFile(assetsExcel!!).use { zip ->
            val stylesXml = zip.getInputStream(zip.getEntry("xl/styles.xml")).bufferedReader().readText()
            val sheetXml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
            val workbookXml = zip.getInputStream(zip.getEntry("xl/workbook.xml")).bufferedReader().readText()

            // Real fonts with proper Arabic charset only on Persian fonts
            assertTrue(stylesXml.contains("""<name val="B Titr"/><family val="2"/><charset val="178"/>"""))
            assertTrue(stylesXml.contains("""<name val="B Nazanin"/><family val="2"/><charset val="178"/>"""))
            assertTrue(stylesXml.contains("""<name val="Calibri"/><family val="2"/></font>"""))

            // Mixed Persian + English Inline RichText runs (<r><rPr>...<rFont val="Calibri"/>)
            assertTrue(sheetXml.contains("<r><rPr>"))
            assertTrue(sheetXml.contains("""<rFont val="Calibri"/>"""))
            assertTrue(sheetXml.contains("""<rFont val="B Nazanin"/><family val="2"/><charset val="178"/>"""))
            assertTrue(sheetXml.contains("""<rFont val="B Titr"/><family val="2"/><charset val="178"/>"""))

            // Resolved IT officer appears automatically even though branch.itOfficerName was blank
            assertTrue(sheetXml.contains("مهندس بیژن مولودی"))

            // Auto row height: row 5 (PC with multi-line hardware specs) expands well above single-line 27pt
            val row5HeightMatch = Regex("""<row r="5" ht="([0-9.]+)" customHeight="1">""").find(sheetXml)
            assertNotNull(row5HeightMatch)
            val row5Height = row5HeightMatch!!.groupValues[1].toDouble()
            assertTrue("Expected multi-line specs row height >= 45pt, was $row5Height", row5Height >= 45.0)

            // Print-ready A4 setup
            assertTrue(sheetXml.contains("""fitToWidth="1" fitToHeight="0""""))
            assertTrue(sheetXml.contains("""horizontalCentered="1""""))
            assertTrue(sheetXml.contains("""left="0.35" right="0.35" top="0.55" bottom="0.55""""))
            assertTrue(workbookXml.contains("_xlnm.Print_Titles"))
        }

        // Filtered employees list export
        val employeesExcel = ExcelExportHelper.exportEmployeesListToExcel(context, branch, employees, assets)
        assertNotNull(employeesExcel)
        ZipFile(employeesExcel!!).use { zip ->
            val sheetXml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
            assertTrue(sheetXml.contains("فهرست پرسنل و همکاران شعبه"))
            assertTrue(sheetXml.contains("مهندس بیژن مولودی"))
            assertTrue(sheetXml.contains("365290"))
            assertTrue(sheetXml.contains("6830/1001"))
        }
    }

    @Test
    fun `v1_6 patch 2 - protected consumables, cascade rename, cleaned subtypes, and persistent appearance settings`() = runBlocking {
        // 1. Subtype cleanup: monitor, scanner, fax
        assertEquals(listOf("تخت", "خمیده"), BranchPresets.subTypesForCategory("مانیتور"))
        assertEquals(listOf("فیدردار پرسرعت", "تخت", "اسکنر اثر انگشت"), BranchPresets.subTypesForCategory("اسکنر"))
        assertFalse(BranchPresets.subTypesForCategory("اسکنر").contains("پاسپورت و کارت"))
        assertEquals(listOf("لیزری", "حرارتی", "جوهرافشان"), BranchPresets.subTypesForCategory("فکس"))

        // 2. Protected consumable categories helper
        assertTrue(BranchPresets.isProtectedConsumableCategory("کارتریج"))
        assertTrue(BranchPresets.isProtectedConsumableCategory("ماوس"))
        assertTrue(BranchPresets.isProtectedConsumableCategory("کیبورد"))
        assertFalse(BranchPresets.isProtectedConsumableCategory("پچ‌کورد"))

        // 3. DB cleanup removes stale 'پاسپورت و کارت' & guarantees 3 protected CONSUMABLE_CAT rows
        val sqliteDb = db.openHelper.writableDatabase
        sqliteDb.execSQL("INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue) VALUES ('ASSET_SUBTYPE', 'اسکنر', 'پاسپورت و کارت')")
        sqliteDb.execSQL("INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue) VALUES ('BRAND', 'اسکنر | پاسپورت و کارت', 'Plustek')")
        AppDatabase.ensureUnifiedPresetCategoriesSeeded(db)

        val optionsAfterCleanup = db.configOptionDao().getAllOptionsOnce()
        assertFalse(optionsAfterCleanup.any { it.category == BranchPresets.OPT_ASSET_SUBTYPE && it.itemGroup == "اسکنر" && it.optionValue == "پاسپورت و کارت" })
        assertFalse(optionsAfterCleanup.any { it.category == BranchPresets.OPT_BRAND && it.itemGroup == "اسکنر | پاسپورت و کارت" })
        val consumableCatValues = optionsAfterCleanup.filter { it.category == BranchPresets.OPT_CONSUMABLE_CAT }.map { it.optionValue }
        assertTrue(consumableCatValues.containsAll(listOf("کارتریج", "ماوس", "کیبورد")))

        // 4. Protected consumable categories cannot be edited or deleted in AssetRepository
        val cartridgeOpt = optionsAfterCleanup.first { it.category == BranchPresets.OPT_CONSUMABLE_CAT && it.optionValue == "کارتریج" }
        try {
            repository.updateOption(cartridgeOpt.copy(optionValue = "کارتریج جدید"))
            fail("Expected ProtectedPresetException when renaming protected consumable category")
        } catch (e: ProtectedPresetException) {
            assertEquals("دسته پیش‌فرض قابل ویرایش یا حذف نیست", e.message)
        }
        try {
            repository.deleteOption(cartridgeOpt)
            fail("Expected ProtectedPresetException when deleting protected consumable category")
        } catch (e: ProtectedPresetException) {
            assertEquals("دسته پیش‌فرض قابل ویرایش یا حذف نیست", e.message)
        }

        // 5. Custom consumable category rename cascades to OPT_BRAND itemGroup, consumables.category, and consumable_issues.category
        val branchId = repository.createBranch(BranchEntity(branchCode = "6840", branchName = "شعبه بافق"))
        repository.insertOption(ConfigOptionEntity(category = BranchPresets.OPT_CONSUMABLE_CAT, itemGroup = "ALL", optionValue = "کابل شبکه"))
        repository.insertOption(ConfigOptionEntity(category = BranchPresets.OPT_BRAND, itemGroup = "کابل شبکه", optionValue = "Nexans"))
        val consId = repository.saveConsumable(
            ConsumableEntity(branchId = branchId, name = "پچ‌کورد ۳ متری", category = "کابل شبکه", quantity = 5, minThreshold = 2)
        )
        val cons = repository.getConsumablesByBranch(branchId).first().first { it.id == consId }
        repository.issueConsumable(
            consumable = cons,
            issue = ConsumableIssueEntity(
                branchId = branchId,
                consumableId = cons.id,
                consumableName = cons.name,
                category = "کابل شبکه",
                unit = "عدد",
                quantity = 1,
                employeeName = "علی کریمی",
                locationName = "فناوری اطلاعات"
            )
        )
        val customCatOpt = db.configOptionDao().getAllOptionsOnce()
            .first { it.category == BranchPresets.OPT_CONSUMABLE_CAT && it.optionValue == "کابل شبکه" }
        repository.updateOption(customCatOpt.copy(optionValue = "پچ‌کورد"))

        val updatedOptions = db.configOptionDao().getAllOptionsOnce()
        assertTrue(updatedOptions.any { it.category == BranchPresets.OPT_BRAND && it.itemGroup == "پچ‌کورد" && it.optionValue == "Nexans" })
        assertFalse(updatedOptions.any { it.category == BranchPresets.OPT_BRAND && it.itemGroup == "کابل شبکه" })
        assertEquals("پچ‌کورد", repository.getConsumablesByBranch(branchId).first().first { it.id == consId }.category)
        assertEquals("پچ‌کورد", repository.getConsumableIssuesByBranch(branchId).first().first().category)

        // 6. Appearance settings persist reliably in SharedPreferences across fresh AppViewModel instances
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences(AppViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val vm1 = AppViewModel(app)
        vm1.setDarkMode(AppDarkMode.DARK)
        vm1.setThemePalette(AppThemePalette.EMERALD_GREEN)
        vm1.setFontScale(AppFontScale.LARGE)

        assertEquals(AppDarkMode.DARK.key, prefs.getString(AppViewModel.KEY_THEME_MODE, null))
        assertEquals(AppThemePalette.EMERALD_GREEN.key, prefs.getString(AppViewModel.KEY_COLOR_THEME, null))
        assertEquals(AppFontScale.LARGE.key, prefs.getString(AppViewModel.KEY_FONT_SCALE, null))

        val vm2 = AppViewModel(app)
        assertEquals(AppDarkMode.DARK, vm2.darkMode.value)
        assertEquals(AppThemePalette.EMERALD_GREEN, vm2.themePalette.value)
        assertEquals(AppFontScale.LARGE, vm2.fontScale.value)
    }

    @Test
    fun `v1_6 Patch 3 - secondaryBranchCode backup merge, LTR bidi isolation, and network category rename migration`() = runBlocking {
        // 1. Version & category rename rules
        assertTrue(BranchPresets.assetCategories.contains("شبکه"))
        assertFalse(BranchPresets.assetCategories.contains("تجهیزات شبکه"))
        assertEquals("شبکه", BranchPresets.normalizeCategoryKey("تجهیزات شبکه"))
        assertEquals("شبکه" to "سوئیچ", BranchPresets.normalizeCategoryAndSubType("تجهیزات شبکه", "سوئیچ"))
        assertTrue(BranchPresets.isNetworkDefaultCategory("شبکه", "سوئیچ"))

        // 2. LTR Bidi isolation prevents 20" scrambling in RTL titles and spec summaries
        assertEquals("\u206620\"\u2069", BranchPresets.isolateLtr("20\""))
        assertEquals("", BranchPresets.isolateLtr("   "))
        val monitorAsset = AssetEntity(
            branchId = 1L,
            assetCode = "6810/0189",
            category = "مانیتور",
            computerType = "تخت",
            brand = "Samsung",
            model = "S20H315B Plus",
            screenSize = "20\"",
            status = "فعال - تحویل"
        )
        val displayTitle = BranchPresets.buildAssetDisplayTitle(monitorAsset)
        assertTrue(displayTitle.contains("\u2066Samsung S20H315B Plus\u2069"))
        assertTrue(displayTitle.contains("\u206620\"\u2069"))

        val specSummary = BranchPresets.buildAssetSpecSummary(monitorAsset)
        assertTrue(specSummary.contains("\u206620\"\u2069"))

        // 3. secondaryBranchCode persists in Room, round-trips in JSON schema v9, and merges cleanly
        val branchId = repository.createBranch(
            BranchEntity(
                branchCode = "6810",
                branchName = "شعبه اردکان",
                province = "یزد",
                subnetPrefix = "172.31.11.",
                secondaryBranchCode = "6811",
                secondarySubnetPrefix = "172.31.14."
            ),
            seedStandardLocations = false,
            seedDefaultPatchPanels = false
        )
        val storedBranch = db.branchDao().getBranchById(branchId)!!
        assertEquals("6811", storedBranch.secondaryBranchCode)
        assertEquals("172.31.14.", storedBranch.secondarySubnetPrefix)

        val snap = repository.getBranchSnapshot(branchId)!!
        assertEquals(9, BranchBackupHelper.toBranchJsonObject(snap).getInt("schemaVersion"))
        val json = BranchBackupHelper.toJsonString(snap)
        assertTrue(json.contains("\"secondaryBranchCode\""))
        assertTrue(json.contains("\"6811\""))
        val parsed = BranchBackupHelper.fromJsonString(json)
        assertEquals("6811", parsed.branch.secondaryBranchCode)

        // Legacy SyncPackage containing "تجهیزات شبکه" configOptions normalizes to "شبکه" on import
        val legacySyncJson = """
            {
              "packageType": "TAMINNET_SYNC_PACKAGE",
              "schemaVersion": 9,
              "platform": "windows",
              "deviceName": "Desktop",
              "branches": [],
              "configOptions": [
                {"category": "BRAND", "itemGroup": "تجهیزات شبکه | سوئیچ", "optionValue": "MikroTikLegacy"},
                {"category": "ASSET_SUBTYPE", "itemGroup": "تجهیزات شبکه", "optionValue": "سوئیچ"}
              ]
            }
        """.trimIndent()
        val parsedSync = BranchBackupHelper.fromSyncPackageJson(legacySyncJson)
        assertTrue(parsedSync.configOptions.any { it.itemGroup == "شبکه | سوئیچ" && it.optionValue == "MikroTikLegacy" })
        assertTrue(parsedSync.configOptions.any { it.itemGroup == "شبکه" && it.optionValue == "سوئیچ" })
        assertFalse(parsedSync.configOptions.any { it.itemGroup.startsWith("تجهیزات شبکه") })

        // 4. SQL migration moves legacy 'تجهیزات شبکه' rows in assets & config_options to 'شبکه'
        val sqlDb = db.openHelper.writableDatabase
        sqlDb.execSQL(
            """
            INSERT INTO assets (branchId, assetCode, hasAssetTag, category, computerType, brand, model, screenSize, cpuType, cpuSeries, ramSize, storageDetails, motherboard, caseName, powerRating, serialNumber, networkNode, ipMode, hostName, ipAddress, secondaryIpAddress, macAddress, voipExtension, isNetworkEnabled, status, currentEmployeeId, currentEmployeeName, currentLocationName, assignedDate, lastMaintenanceDate, updatedAt, notes)
            VALUES ($branchId, '6810/9991', 1, 'تجهیزات شبکه', 'سوئیچ', 'Cisco', '2960', '', '', '', '', '', '', '', '', '', '', 'STATIC', '', '', '', '', '', 1, 'موجود در انبار', NULL, '', 'اتاق سرور', 0, NULL, 0, '')
            """.trimIndent()
        )
        sqlDb.execSQL(
            "INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue) VALUES ('BRAND', 'تجهیزات شبکه | سوئیچ', 'LegacyNetBrand')"
        )
        AppDatabase.ensureUnifiedPresetCategoriesSeeded(db)

        val migratedAssets = db.assetDao().getAssetsByBranchOnce(branchId)
        val migratedSwitch = migratedAssets.first { it.assetCode == "6810/9991" }
        assertEquals("شبکه", migratedSwitch.category)

        val allOptsAfter = db.configOptionDao().getAllOptionsOnce()
        assertTrue(allOptsAfter.any { it.category == "BRAND" && it.itemGroup == "شبکه | سوئیچ" && it.optionValue == "LegacyNetBrand" })
        assertFalse(allOptsAfter.any { it.itemGroup == "تجهیزات شبکه" || it.itemGroup.startsWith("تجهیزات شبکه | ") })
    }
}


