package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entities.*
import com.example.data.repository.AssetRepository
import com.example.utils.ExcelExportHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

sealed class ScreenTab(val route: String, val title: String) {
    data object Dashboard : ScreenTab("dashboard", "داشبورد")
    data object AssetCatalog : ScreenTab("asset_catalog", "اموال")
    data object NetworkAndNodes : ScreenTab("network_and_nodes", "شبکه و نود")
    data object Maintenance : ScreenTab("maintenance", "تعمیرات")
    data object MoreMenu : ScreenTab("more_menu", "بیشتر")

    // Sub-screens under MoreMenu
    data object Employees : ScreenTab("employees", "پرسنل")
    data object Locations : ScreenTab("locations", "مکان‌ها")
    data object Reports : ScreenTab("reports", "گزارش‌ها")
    data object Settings : ScreenTab("settings", "تنظیمات")
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = AssetRepository(db)

    // Branch Settings (Persistent via SharedPreferences)
    private val prefs = application.getSharedPreferences("branch_settings", Context.MODE_PRIVATE)

    private val _branchName = MutableStateFlow(prefs.getString("branch_name", "شعبه ۱۴") ?: "شعبه ۱۴")
    val branchName: StateFlow<String> = _branchName.asStateFlow()

    private val _orgName = MutableStateFlow(
        prefs.getString("org_name", "سازمان تأمین اجتماعی جمهوری اسلامی ایران")
            ?: "سازمان تأمین اجتماعی جمهوری اسلامی ایران"
    )
    val orgName: StateFlow<String> = _orgName.asStateFlow()

    private val _branchSubtitle = MutableStateFlow(
        prefs.getString("branch_subtitle", "مرکز پایش دارایی و زیرساخت")
            ?: "مرکز پایش دارایی و زیرساخت"
    )
    val branchSubtitle: StateFlow<String> = _branchSubtitle.asStateFlow()

    private val _itAdminName = MutableStateFlow(
        prefs.getString("it_admin_name", "مسئول فناوری اطلاعات") ?: "مسئول فناوری اطلاعات"
    )
    val itAdminName: StateFlow<String> = _itAdminName.asStateFlow()

    fun updateBranchSettings(branch: String, org: String, subtitle: String, admin: String) {
        prefs.edit()
            .putString("branch_name", branch)
            .putString("org_name", org)
            .putString("branch_subtitle", subtitle)
            .putString("it_admin_name", admin)
            .apply()
        _branchName.value = branch
        _orgName.value = org
        _branchSubtitle.value = subtitle
        _itAdminName.value = admin
        showToast("اطلاعات شعبه با موفقیت ذخیره شد.")
    }

    // Current navigation state
    private val _currentTab = MutableStateFlow<ScreenTab>(ScreenTab.Dashboard)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    fun navigateTo(tab: ScreenTab) {
        _currentTab.value = tab
    }

    // Dashboard & Stats - initial count values set to 0 for commercial release
    val totalAssetCount: StateFlow<Int> = repository.totalAssetCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val assignedAssetCount: StateFlow<Int> = repository.assignedAssetCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val storageAssetCount: StateFlow<Int> = repository.storageAssetCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val repairOrScrapCount: StateFlow<Int> = repository.repairOrScrapCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentTransferLogs: StateFlow<List<AssetTransferLogEntity>> = repository.recentTransferLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Assets
    val allAssets: StateFlow<List<AssetEntity>> = repository.allAssets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Asset Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("همه")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow("همه")
    val selectedStatusFilter: StateFlow<String> = _selectedStatusFilter.asStateFlow()

    val filteredAssets: StateFlow<List<AssetEntity>> = combine(
        allAssets,
        _searchQuery,
        _selectedCategoryFilter,
        _selectedStatusFilter
    ) { assets, query, cat, status ->
        assets.filter { asset ->
            val matchesQuery = if (query.isBlank()) true else {
                asset.assetCode.contains(query, ignoreCase = true) ||
                        asset.brand.contains(query, ignoreCase = true) ||
                        asset.model.contains(query, ignoreCase = true) ||
                        asset.currentEmployeeName.contains(query, ignoreCase = true) ||
                        asset.serialNumber.contains(query, ignoreCase = true) ||
                        asset.currentLocationName.contains(query, ignoreCase = true) ||
                        asset.networkNode.contains(query, ignoreCase = true) ||
                        asset.ipBranch1.contains(query, ignoreCase = true)
            }

            val matchesCategory = if (cat == "همه") true else {
                when (cat) {
                    "رایانه‌ها" -> asset.category == "کامپیوتر"
                    "مانیتورها" -> asset.category == "مانیتور"
                    "پرینترها" -> asset.category == "چاپگر"
                    "تجهیزات پسیو" -> asset.category in listOf("سوئیچ", "تلفن", "اسکنر", "تبلت", "رک")
                    else -> asset.category == cat
                }
            }

            val matchesStatus = if (status == "همه") true else {
                when (status) {
                    "تحویل‌شده" -> asset.status.startsWith("فعال")
                    "در انبار" -> asset.status.contains("انبار")
                    "در تعمیر" -> asset.status.contains("تعمیر")
                    else -> asset.status == status
                }
            }

            matchesQuery && matchesCategory && matchesStatus
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: String) {
        _selectedCategoryFilter.value = category
    }

    fun setStatusFilter(status: String) {
        _selectedStatusFilter.value = status
    }

    // Employees
    val allEmployees: StateFlow<List<EmployeeEntity>> = repository.allEmployees
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Locations
    val allLocations: StateFlow<List<LocationEntity>> = repository.allLocations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Maintenance Tickets
    val allTickets: StateFlow<List<MaintenanceTicketEntity>> = repository.allTickets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openTickets: StateFlow<List<MaintenanceTicketEntity>> = repository.openTickets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openTicketCount: StateFlow<Int> = repository.openTicketCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val resolvedTicketCount: StateFlow<Int> = repository.resolvedTicketCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Network & Nodes
    private val _selectedPatchPanel = MutableStateFlow("B")
    val selectedPatchPanel: StateFlow<String> = _selectedPatchPanel.asStateFlow()

    val currentPanelNodes: StateFlow<List<NetworkNodeEntity>> = _selectedPatchPanel
        .flatMapLatest { panel -> repository.getNodesByPanel(panel) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeNodeCount: StateFlow<Int> = repository.activeNodeCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val idleNodeCount: StateFlow<Int> = repository.idleNodeCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val reservedNodeCount: StateFlow<Int> = repository.reservedNodeCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _selectedNode = MutableStateFlow<NetworkNodeEntity?>(null)
    val selectedNode: StateFlow<NetworkNodeEntity?> = _selectedNode.asStateFlow()

    fun selectPatchPanel(panel: String) {
        _selectedPatchPanel.value = panel
    }

    fun selectNode(node: NetworkNodeEntity) {
        _selectedNode.value = node
    }

    fun togglePortStatus(node: NetworkNodeEntity) {
        viewModelScope.launch {
            val nextStatus = when (node.status) {
                "active" -> "idle"
                "idle" -> "reserved"
                else -> "active"
            }
            val updated = node.copy(status = nextStatus)
            repository.updateNode(updated)
            _selectedNode.value = updated
            showToast("وضعیت نود ${node.nodeCode} تغییر کرد.")
        }
    }

    fun updateNodeDetails(node: NetworkNodeEntity, device: String, ip: String, userLoc: String) {
        viewModelScope.launch {
            val updated = node.copy(
                connectedDeviceTitle = device,
                ipAddress = ip,
                locationOrUser = userLoc,
                status = if (device.isNotBlank() && device != "بدون تجهیز") "active" else "idle"
            )
            repository.updateNode(updated)
            _selectedNode.value = updated
            showToast("اطلاعات نود ${node.nodeCode} به‌روز شد.")
        }
    }

    fun resetNodeToIdle(node: NetworkNodeEntity) {
        viewModelScope.launch {
            val updated = node.copy(
                status = "idle",
                connectedAssetId = null,
                connectedDeviceTitle = "بدون تجهیز",
                ipAddress = "---",
                locationOrUser = "پورت آزاد آماده بهره‌برداری"
            )
            repository.updateNode(updated)
            _selectedNode.value = updated
            showToast("اطلاعات نود ${node.nodeCode} پاکسازی و پورت آزاد شد.")
        }
    }

    // Config options
    val allOptions: StateFlow<List<ConfigOptionEntity>> = repository.allOptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dialog & UI Action States
    var showAddEditAssetDialog = MutableStateFlow<AssetEntity?>(null)
    var showAssetDetailDialog = MutableStateFlow<AssetEntity?>(null)
    var showTransferDialog = MutableStateFlow<AssetEntity?>(null)
    var showAddTicketDialog = MutableStateFlow<AssetEntity?>(null)
    var showEditTicketDialog = MutableStateFlow<MaintenanceTicketEntity?>(null)
    var showAddEmployeeDialog = MutableStateFlow<EmployeeEntity?>(null)
    var showBarcodeScanModal = MutableStateFlow(false)
    var showEditNodeDialog = MutableStateFlow<NetworkNodeEntity?>(null)
    var showAddLocationDialog = MutableStateFlow(false)

    // Toast message trigger
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    // Asset CRUD operations
    fun saveAsset(asset: AssetEntity) {
        viewModelScope.launch {
            val id = repository.insertAsset(asset)
            showAddEditAssetDialog.value = null
            showToast(if (asset.id == 0L) "دارایی جدید با موفقیت ثبت شد." else "تغییرات دارایی با موفقیت ذخیره شد.")
        }
    }

    fun deleteAsset(asset: AssetEntity) {
        viewModelScope.launch {
            repository.deleteAsset(asset)
            showAssetDetailDialog.value = null
            showToast("دارایی ${asset.assetCode} با موفقیت حذف شد.")
        }
    }

    fun transferAsset(
        asset: AssetEntity,
        newEmployeeId: Long?,
        newEmployeeName: String,
        newLocation: String,
        reason: String,
        docNum: String
    ) {
        viewModelScope.launch {
            repository.transferAsset(
                asset = asset,
                newEmployeeId = newEmployeeId,
                newEmployeeName = newEmployeeName,
                newLocation = newLocation,
                transferReason = reason,
                docNumber = docNum
            )
            showTransferDialog.value = null
            showToast("انتقال دارایی ${asset.assetCode} با موفقیت ثبت شد.")
        }
    }

    // Maintenance Ticket CRUD operations
    fun saveTicket(ticket: MaintenanceTicketEntity) {
        viewModelScope.launch {
            if (ticket.id == 0L) {
                repository.insertTicket(ticket)
                showToast("تیکت تعمیراتی ${ticket.ticketNumber} با موفقیت ثبت شد.")
            } else {
                repository.updateTicket(ticket)
                showToast("تیکت تعمیراتی ${ticket.ticketNumber} با موفقیت به‌روزرسانی شد.")
            }
            showAddTicketDialog.value = null
            showEditTicketDialog.value = null
        }
    }

    fun updateTicket(ticket: MaintenanceTicketEntity) {
        viewModelScope.launch {
            repository.updateTicket(ticket)
            showEditTicketDialog.value = null
            showToast("تغییرات تیکت ${ticket.ticketNumber} با موفقیت ذخیره شد.")
        }
    }

    fun updateTicketStatus(ticket: MaintenanceTicketEntity, newStatus: String) {
        viewModelScope.launch {
            repository.updateTicket(ticket.copy(status = newStatus))
            showToast("وضعیت تیکت ${ticket.ticketNumber} به «$newStatus» تغییر یافت.")
        }
    }

    fun deleteTicket(ticket: MaintenanceTicketEntity) {
        viewModelScope.launch {
            repository.deleteTicket(ticket)
            showEditTicketDialog.value = null
            showToast("تیکت تعمیراتی ${ticket.ticketNumber} حذف شد.")
        }
    }

    // Employee CRUD operations
    fun saveEmployee(employee: EmployeeEntity) {
        viewModelScope.launch {
            repository.insertEmployee(employee)
            showAddEmployeeDialog.value = null
            showToast("مشخصات پرسنل ذخیره شد.")
        }
    }

    fun deleteEmployee(employee: EmployeeEntity) {
        viewModelScope.launch {
            repository.deleteEmployee(employee)
            showToast("کارمند ${employee.fullName} حذف شد.")
        }
    }

    // Location CRUD operations
    fun saveLocation(location: LocationEntity) {
        viewModelScope.launch {
            repository.insertLocation(location)
            showAddLocationDialog.value = false
            showToast("مکان جدید افزوده شد.")
        }
    }

    fun saveLocation(name: String, floor: String, building: String, isStorage: Boolean) {
        viewModelScope.launch {
            repository.insertLocation(
                LocationEntity(
                    name = name,
                    floor = floor,
                    building = building,
                    isStorage = isStorage
                )
            )
            showAddLocationDialog.value = false
            showToast("مکان جدید «$name» با موفقیت افزوده شد.")
        }
    }

    fun deleteLocation(location: LocationEntity) {
        viewModelScope.launch {
            repository.deleteLocation(location)
            showToast("مکان ${location.name} حذف شد.")
        }
    }

    // Configuration Options
    fun addConfigOption(category: String, group: String, value: String) {
        viewModelScope.launch {
            repository.insertOption(
                ConfigOptionEntity(
                    category = category,
                    itemGroup = group,
                    optionValue = value
                )
            )
            showToast("گزینه جدید اضافه شد.")
        }
    }

    fun deleteConfigOption(option: ConfigOptionEntity) {
        viewModelScope.launch {
            repository.deleteOption(option)
            showToast("گزینه حذف شد.")
        }
    }

    fun getAssetLogs(assetId: Long): Flow<List<AssetTransferLogEntity>> {
        return repository.getLogsForAsset(assetId)
    }

    fun getEmployeeAssets(employeeId: Long): Flow<List<AssetEntity>> {
        return repository.getAssetsByEmployee(employeeId)
    }

    // Export Excel
    fun exportAllAssetsToExcel() {
        val file = ExcelExportHelper.exportAssetsToExcel(getApplication(), allAssets.value)
        if (file != null) {
            ExcelExportHelper.shareExportedFile(getApplication(), file, "فهرست اموال و دارایی‌های شعبه")
        } else {
            showToast("خطا در ایجاد فایل خروجی")
        }
    }

    fun exportEmployeeAssets(employee: EmployeeEntity) {
        viewModelScope.launch {
            val assets = allAssets.value.filter { it.currentEmployeeId == employee.id }
            val file = ExcelExportHelper.exportEmployeeAssetsToExcel(getApplication(), employee, assets)
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "صورتجلسه اموال ${employee.fullName}")
            } else {
                showToast("خطا در صدور صورتجلسه")
            }
        }
    }

    fun exportMaintenanceLog() {
        val file = ExcelExportHelper.exportMaintenanceLogToExcel(getApplication(), allTickets.value)
        if (file != null) {
            ExcelExportHelper.shareExportedFile(getApplication(), file, "گزارش تعمیرات و سرویس‌های شعبه")
        } else {
            showToast("خطا در ایجاد گزارش تعمیرات")
        }
    }

    fun clearDatabaseForCommercial() {
        viewModelScope.launch {
            repository.clearAllCommercialData()
            _selectedNode.value = null
            showToast("پایگاه داده جهت نصب تجاری کاملاً پاکسازی شد.")
        }
    }

    fun resetToCommercialDefaults() {
        viewModelScope.launch {
            repository.resetToCommercialDefaults()
            _selectedNode.value = null
            showToast("پایگاه داده با موفقیت به حالت اولیه خام تجاری بازنشانی شد.")
        }
    }
}
