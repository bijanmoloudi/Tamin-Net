package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entities.*
import com.example.data.repository.AssetRepository
import com.example.data.repository.DuplicateRecordException
import com.example.data.repository.NetworkBindingValidationException
import com.example.data.repository.ProtectedPresetException
import android.os.Build
import com.example.ui.theme.AppDarkMode
import com.example.ui.theme.AppFontScale
import com.example.ui.theme.AppThemePalette
import com.example.utils.BranchBackupHelper
import com.example.utils.BranchPresets
import com.example.utils.EmployeeImportHelper
import com.example.utils.ExcelExportHelper
import com.example.utils.UsbSyncConflictPolicy
import com.example.utils.UsbSyncReport
import com.example.utils.UsbSyncServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed class ScreenTab(val route: String, val title: String) {
    data object Dashboard : ScreenTab("dashboard", "داشبورد")
    data object AssetCatalog : ScreenTab("asset_catalog", "تجهیزات")
    data object NetworkAndNodes : ScreenTab("network_and_nodes", "شبکه و نود")
    data object Maintenance : ScreenTab("maintenance", "تعمیرات")
    data object MoreMenu : ScreenTab("more_menu", "بیشتر")

    // Sub-screens under MoreMenu
    data object Employees : ScreenTab("employees", "پرسنل")
    data object Locations : ScreenTab("locations", "واحدها و اتاق‌ها")
    data object Consumables : ScreenTab("consumables", "انبارداری قطعات مصرفی")
    data object Reports : ScreenTab("reports", "گزارش‌ها")
    data object PresetsManager : ScreenTab("presets_manager", "تعاریف پایه")
    data object UsbSync : ScreenTab("usb_sync", "همگام‌سازی USB ویندوز")
    data object Branches : ScreenTab("branches", "مدیریت شعب")
    data object Settings : ScreenTab("settings", "تنظیمات اپلیکیشن")
}

enum class AssetSortOption(val label: String) {
    NEWEST("جدیدترین"),
    ASSET_CODE("کد اموال"),
    STATUS("وضعیت"),
    LOCATION("واحد استقرار"),
    CATEGORY("نوع تجهیز")
}

data class IpConflict(
    val ipAddress: String,
    val assetCodes: List<String>
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = AssetRepository(db)

    companion object {
        const val PREFS_NAME = "nettamin_prefs"
        const val KEY_THEME_MODE = "app_theme_mode"
        const val KEY_COLOR_THEME = "app_color_theme"
        const val KEY_FONT_SCALE = "app_font_scale"
    }

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ==================== APP APPEARANCE SETTINGS (THEME, DARK MODE, FONT SCALE) ====================
    private val _themePalette = MutableStateFlow(
        AppThemePalette.fromKey(
            prefs.getString(KEY_COLOR_THEME, null)
                ?: prefs.getString("app_theme_palette", AppThemePalette.TAMIN_BLUE.key)
        )
    )
    val themePalette: StateFlow<AppThemePalette> = _themePalette.asStateFlow()

    private val _darkMode = MutableStateFlow(
        AppDarkMode.fromKey(
            prefs.getString(KEY_THEME_MODE, null)
                ?: prefs.getString("app_dark_mode", AppDarkMode.LIGHT.key)
        )
    )
    val darkMode: StateFlow<AppDarkMode> = _darkMode.asStateFlow()

    private val _fontScale = MutableStateFlow(
        AppFontScale.fromKey(prefs.getString(KEY_FONT_SCALE, AppFontScale.STANDARD.key))
    )
    val fontScale: StateFlow<AppFontScale> = _fontScale.asStateFlow()

    fun setThemePalette(palette: AppThemePalette) {
        _themePalette.value = palette
        prefs.edit()
            .putString(KEY_COLOR_THEME, palette.key)
            .putString("app_theme_palette", palette.key)
            .commit()
        showToast("تم رنگی «${palette.label}» فعال شد.")
    }

    fun setDarkMode(mode: AppDarkMode) {
        _darkMode.value = mode
        prefs.edit()
            .putString(KEY_THEME_MODE, mode.key)
            .putString("app_dark_mode", mode.key)
            .commit()
        showToast("حالت نمایش به «${mode.label}» تغییر یافت.")
    }

    fun setFontScale(scale: AppFontScale) {
        _fontScale.value = scale
        prefs.edit()
            .putString(KEY_FONT_SCALE, scale.key)
            .commit()
        showToast("اندازه فونت به «${scale.label}» تغییر یافت.")
    }

    // ==================== MULTI-BRANCH STATE ====================
    val allBranches: StateFlow<List<BranchEntity>> = repository.allBranches
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _branchesLoaded = MutableStateFlow(false)
    val branchesLoaded: StateFlow<Boolean> = _branchesLoaded.asStateFlow()

    private val _activeBranchId = MutableStateFlow<Long?>(
        prefs.getLong("active_branch_id", -1L).takeIf { it > 0L }
    )
    val activeBranchId: StateFlow<Long?> = _activeBranchId.asStateFlow()

    val activeBranch: StateFlow<BranchEntity?> = combine(allBranches, _activeBranchId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val branchName: StateFlow<String> = activeBranch
        .map { it?.branchName ?: "انتخاب شعبه" }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "انتخاب شعبه")

    val orgName: StateFlow<String> = activeBranch
        .map { it?.orgTitle ?: "سازمان تأمین اجتماعی" }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "سازمان تأمین اجتماعی")

    val itAdminName: StateFlow<String> = activeBranch
        .map { it?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات" }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "مسئول فناوری اطلاعات")

    init {
        viewModelScope.launch(Dispatchers.IO) {
            AppDatabase.runWithSeedLock(db) {
                repository.applyPresetsV16MigrationIfNeeded(
                    isPresetsApplied = { prefs.getBoolean("presets_v1_6_applied", false) },
                    markPresetsApplied = { prefs.edit().putBoolean("presets_v1_6_applied", true).apply() },
                    isHwApplied = { prefs.getBoolean("presets_v1_6_hw_applied", false) },
                    markHwApplied = { prefs.edit().putBoolean("presets_v1_6_hw_applied", true).apply() }
                )
                repository.applyPresetsV16ParityPatchIfNeeded(
                    isApplied = { prefs.getBoolean("presets_v1_6_parity_patch_applied", false) },
                    markApplied = { prefs.edit().putBoolean("presets_v1_6_parity_patch_applied", true).apply() }
                )
                repository.applyPresetsV16HwScannerBackfillIfNeeded(
                    isApplied = { prefs.getBoolean("presets_v1_6_hw_scanner_backfill_applied", false) },
                    markApplied = { prefs.edit().putBoolean("presets_v1_6_hw_scanner_backfill_applied", true).apply() }
                )
            }
        }
        viewModelScope.launch {
            repository.allBranches.collect { branches ->
                _branchesLoaded.value = true
                val currentId = _activeBranchId.value
                if (branches.isEmpty()) {
                    if (currentId != null) setActiveBranchId(null)
                } else if (currentId == null || branches.none { it.id == currentId }) {
                    setActiveBranchId(branches.first().id)
                }
            }
        }
    }

    private fun setActiveBranchId(id: Long?) {
        _activeBranchId.value = id
        prefs.edit().putLong("active_branch_id", id ?: -1L).apply()
        _selectedNode.value = null
        _selectedPatchPanel.value = null
        _searchQuery.value = ""
        _selectedCategoryFilter.value = "همه"
        _selectedStatusFilter.value = "همه"
        _selectedLocationFilter.value = "همه"
        _selectedTagFilter.value = "همه"
        _sortOption.value = AssetSortOption.NEWEST
    }

    fun switchBranch(branch: BranchEntity) {
        setActiveBranchId(branch.id)
        showToast("شعبه فعال به «${BranchPresets.formatBranchTitle(branch.branchName)}» تغییر یافت.")
    }

    fun createBranch(
        branchCode: String,
        branchName: String,
        province: String,
        city: String,
        itOfficerName: String,
        subnetPrefix: String,
        secondarySubnetPrefix: String = "",
        secondaryBranchCode: String = "",
        seedStandardLocations: Boolean,
        seedDefaultPatchPanel: Boolean = true,
        onCreated: ((Long) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val id = repository.createBranch(
                branch = BranchEntity(
                    branchCode = branchCode.trim(),
                    branchName = branchName.trim(),
                    province = province.trim().ifBlank { BranchPresets.DEFAULT_PROVINCE },
                    city = city.trim(),
                    itOfficerName = itOfficerName.trim(),
                    subnetPrefix = subnetPrefix.trim().ifBlank { "172.31." },
                    secondarySubnetPrefix = secondarySubnetPrefix.trim(),
                    secondaryBranchCode = secondaryBranchCode.trim()
                ),
                seedStandardLocations = seedStandardLocations,
                seedDefaultPatchPanels = seedDefaultPatchPanel
            )
            setActiveBranchId(id)
            showToast("${BranchPresets.formatBranchTitle(branchName)} با پچ‌پنل‌های A تا F راه‌اندازی شد.")
            onCreated?.invoke(id)
        }
    }

    fun updateActiveBranch(
        branchCode: String,
        branchName: String,
        province: String,
        city: String,
        orgTitle: String,
        itOfficerName: String,
        subnetPrefix: String,
        secondarySubnetPrefix: String = activeBranch.value?.secondarySubnetPrefix.orEmpty(),
        secondaryBranchCode: String = activeBranch.value?.secondaryBranchCode.orEmpty()
    ) {
        val current = activeBranch.value ?: return
        viewModelScope.launch {
            repository.updateBranch(
                current.copy(
                    branchCode = branchCode.trim(),
                    branchName = branchName.trim(),
                    province = province.trim(),
                    city = city.trim(),
                    orgTitle = orgTitle.trim().ifBlank { "سازمان تأمین اجتماعی" },
                    itOfficerName = itOfficerName.trim(),
                    subnetPrefix = subnetPrefix.trim(),
                    secondarySubnetPrefix = secondarySubnetPrefix.trim(),
                    secondaryBranchCode = secondaryBranchCode.trim()
                )
            )
            showToast("مشخصات ${BranchPresets.formatBranchTitle(branchName)} ذخیره شد.")
        }
    }

    fun deleteBranch(branch: BranchEntity) {
        viewModelScope.launch {
            repository.deleteBranch(branch)
            showToast("${BranchPresets.formatBranchTitle(branch.branchName)} و کلیه داده‌های آن حذف شد.")
        }
    }

    // ==================== NAVIGATION ====================
    private val _currentTab = MutableStateFlow<ScreenTab>(ScreenTab.Dashboard)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    fun navigateTo(tab: ScreenTab) {
        _currentTab.value = tab
    }

    fun navigateToAssetsWithStatus(statusFilter: String) {
        _selectedCategoryFilter.value = "همه"
        _selectedLocationFilter.value = "همه"
        _selectedTagFilter.value = "همه"
        _selectedStatusFilter.value = statusFilter
        _currentTab.value = ScreenTab.AssetCatalog
    }

    // ==================== BRANCH-SCOPED FLOWS ====================
    private val effectiveBranchId: Flow<Long> = activeBranch.mapNotNull { it?.id }.distinctUntilChanged()

    val allAssets: StateFlow<List<AssetEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getAssetsByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalAssetCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getTotalAssetCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val assignedAssetCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getAssignedAssetCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val storageAssetCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getStorageAssetCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val repairAssetCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getRepairAssetCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val scrapAssetCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getScrapAssetCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val repairOrScrapCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getRepairOrScrapCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentTransferLogs: StateFlow<List<AssetTransferLogEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getRecentTransferLogs(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== CROSS-SCREEN GLOBAL SEARCH ROUTING ====================
    private val _networkSearchQuery = MutableStateFlow("")
    val networkSearchQuery: StateFlow<String> = _networkSearchQuery.asStateFlow()
    fun setNetworkSearchQuery(query: String) { _networkSearchQuery.value = query }

    private val _employeeSearchQuery = MutableStateFlow("")
    val employeeSearchQuery: StateFlow<String> = _employeeSearchQuery.asStateFlow()
    fun setEmployeeSearchQuery(query: String) { _employeeSearchQuery.value = query }

    private val _maintenanceSearchQuery = MutableStateFlow("")
    val maintenanceSearchQuery: StateFlow<String> = _maintenanceSearchQuery.asStateFlow()
    fun setMaintenanceSearchQuery(query: String) { _maintenanceSearchQuery.value = query }

    private val _consumableSearchQuery = MutableStateFlow("")
    val consumableSearchQuery: StateFlow<String> = _consumableSearchQuery.asStateFlow()
    fun setConsumableSearchQuery(query: String) { _consumableSearchQuery.value = query }

    fun navigateToWithSearch(tab: ScreenTab, query: String) {
        val clean = query.trim()
        when (tab) {
            ScreenTab.AssetCatalog -> {
                _selectedCategoryFilter.value = "همه"
                _selectedStatusFilter.value = "همه"
                _selectedLocationFilter.value = "همه"
                _selectedTagFilter.value = "همه"
                _searchQuery.value = clean
            }
            ScreenTab.NetworkAndNodes -> _networkSearchQuery.value = clean
            ScreenTab.Employees -> _employeeSearchQuery.value = clean
            ScreenTab.Maintenance -> _maintenanceSearchQuery.value = clean
            ScreenTab.Consumables -> _consumableSearchQuery.value = clean
            else -> {}
        }
        _currentTab.value = tab
    }

    // ==================== ASSET FILTER & SORT ====================
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("همه")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow("همه")
    val selectedStatusFilter: StateFlow<String> = _selectedStatusFilter.asStateFlow()

    private val _selectedLocationFilter = MutableStateFlow("همه")
    val selectedLocationFilter: StateFlow<String> = _selectedLocationFilter.asStateFlow()

    private val _selectedTagFilter = MutableStateFlow("همه")
    val selectedTagFilter: StateFlow<String> = _selectedTagFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(AssetSortOption.NEWEST)
    val sortOption: StateFlow<AssetSortOption> = _sortOption.asStateFlow()

    val filteredAssets: StateFlow<List<AssetEntity>> = combine(
        allAssets,
        _searchQuery,
        _selectedCategoryFilter,
        _selectedStatusFilter,
        combine(_selectedLocationFilter, _selectedTagFilter, _sortOption) { loc, tag, sort -> Triple(loc, tag, sort) }
    ) { assets, query, cat, status, (locFilter, tagFilter, sort) ->
        val filtered = assets.filter { asset ->
            val q = query.trim()
            val matchesQuery = if (q.isEmpty()) true else {
                asset.assetCode.contains(q, ignoreCase = true) ||
                    asset.brand.contains(q, ignoreCase = true) ||
                    asset.model.contains(q, ignoreCase = true) ||
                    asset.category.contains(q, ignoreCase = true) ||
                    asset.currentEmployeeName.contains(q, ignoreCase = true) ||
                    asset.serialNumber.contains(q, ignoreCase = true) ||
                    asset.currentLocationName.contains(q, ignoreCase = true) ||
                    asset.networkNode.contains(q, ignoreCase = true) ||
                    asset.hostName.contains(q, ignoreCase = true) ||
                    asset.ipAddress.contains(q, ignoreCase = true) ||
                    BranchPresets.formatIpDisplay(asset.ipAddress).contains(q, ignoreCase = true) ||
                    asset.secondaryIpAddress.contains(q, ignoreCase = true) ||
                    asset.voipExtension.contains(q, ignoreCase = true) ||
                    asset.motherboard.contains(q, ignoreCase = true) ||
                    asset.caseName.contains(q, ignoreCase = true) ||
                    (!asset.hasAssetTag && ("فاقد برچسب".contains(q) || "بدون برچسب".contains(q)))
            }

            val matchesCategory = if (cat == "همه") true else asset.category == cat

            val matchesStatus = when (status) {
                "همه" -> true
                "تحویل‌شده" -> asset.status.startsWith("فعال")
                "در انبار" -> asset.status.contains("انبار")
                "در تعمیر" -> asset.status.contains("تعمیر")
                "اسقاط" -> asset.status.contains("اسقاط")
                "تعمیر و اسقاط" -> asset.status.contains("تعمیر") || asset.status.contains("اسقاط")
                else -> asset.status == status
            }

            val matchesLocation = if (locFilter == "همه") true else asset.currentLocationName == locFilter

            val matchesTag = when (tagFilter) {
                "دارای برچسب" -> asset.hasAssetTag
                "فاقد برچسب" -> !asset.hasAssetTag
                else -> true
            }

            matchesQuery && matchesCategory && matchesStatus && matchesLocation && matchesTag
        }

        when (sort) {
            AssetSortOption.NEWEST -> filtered.sortedByDescending { it.id }
            AssetSortOption.ASSET_CODE -> filtered.sortedBy { it.assetCode }
            AssetSortOption.STATUS -> filtered.sortedBy { it.status }
            AssetSortOption.LOCATION -> filtered.sortedBy { it.currentLocationName }
            AssetSortOption.CATEGORY -> filtered.sortedBy { it.category }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setCategoryFilter(category: String) { _selectedCategoryFilter.value = category }
    fun setStatusFilter(status: String) { _selectedStatusFilter.value = status }
    fun setLocationFilter(location: String) { _selectedLocationFilter.value = location }
    fun setTagFilter(tagFilter: String) { _selectedTagFilter.value = tagFilter }
    fun setSortOption(option: AssetSortOption) {
        _sortOption.value = option
        showToast("مرتب‌سازی بر اساس «${option.label}» اعمال شد.")
    }

    // ==================== EMPLOYEES & LOCATIONS ====================
    val allEmployees: StateFlow<List<EmployeeEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getEmployeesByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLocations: StateFlow<List<LocationEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getLocationsByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== MAINTENANCE TICKETS ====================
    val allTickets: StateFlow<List<MaintenanceTicketEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getTicketsByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openTickets: StateFlow<List<MaintenanceTicketEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getOpenTickets(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openTicketCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getOpenTicketCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val resolvedTicketCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getResolvedTicketCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allMaintenanceLogs: StateFlow<List<MaintenanceLogs>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getMaintenanceLogsByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== NETWORK & NODES ====================
    val availablePanels: StateFlow<List<String>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getPanelsByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedPatchPanel = MutableStateFlow<String?>(null)
    val selectedPatchPanel: StateFlow<String?> = combine(availablePanels, _selectedPatchPanel) { panels, sel ->
        if (sel != null && sel in panels) sel else panels.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allBranchNodes: StateFlow<List<NetworkNodeEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getAllNodesByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== IP CONFLICT DETECTION (ASSETS + STANDALONE/DIVERGENT NODES) ====================
    val ipConflicts: StateFlow<List<IpConflict>> = combine(allAssets, allBranchNodes) { assets, nodes ->
        val entries = mutableListOf<Pair<String, String>>()
        val assetById = assets.associateBy { it.id }

        assets.forEach { asset ->
            listOf(
                BranchPresets.extractPlainIpForCopy(asset.ipAddress).trim(),
                asset.secondaryIpAddress.trim()
            )
                .filter { it.isNotBlank() && it != "---" }
                .distinct()
                .forEach { ip -> entries.add(ip to asset.assetCode) }
        }

        nodes.forEach { node ->
            val linkedAsset = node.connectedAssetId?.let { assetById[it] }
            val linkedIps = if (linkedAsset != null) {
                setOf(
                    BranchPresets.extractPlainIpForCopy(linkedAsset.ipAddress).trim(),
                    linkedAsset.secondaryIpAddress.trim()
                )
                    .filter { it.isNotBlank() && it != "---" }
                    .toSet()
            } else emptySet()

            listOf(node.ipAddress.trim(), node.secondaryIpAddress.trim())
                .filter { it.isNotBlank() && it != "---" && !BranchPresets.isDhcpIp(it) }
                .distinct()
                .forEach { ip ->
                    if (linkedAsset == null || ip !in linkedIps) {
                        entries.add(ip to "نود ${node.nodeCode}")
                    }
                }
        }

        entries
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, owners) -> owners.distinct() }
            .filter { (_, owners) -> owners.size > 1 }
            .map { (ip, owners) -> IpConflict(ip, owners) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentPanelNodes: StateFlow<List<NetworkNodeEntity>> = combine(activeBranch, selectedPatchPanel) { b, panel ->
        b to panel
    }.flatMapLatest { (b, panel) ->
        if (b == null || panel == null) flowOf(emptyList())
        else repository.getNodesByPanel(b.id, panel)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeNodeCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getActiveNodeCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val idleNodeCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getIdleNodeCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val reservedNodeCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getReservedNodeCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val faultyNodeCount: StateFlow<Int> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(0) else repository.getFaultyNodeCount(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _selectedNode = MutableStateFlow<NetworkNodeEntity?>(null)
    val selectedNode: StateFlow<NetworkNodeEntity?> = _selectedNode.asStateFlow()

    fun selectPatchPanel(panel: String) {
        _selectedPatchPanel.value = panel
        _selectedNode.value = null
    }

    fun selectNode(node: NetworkNodeEntity?) {
        _selectedNode.value = node
    }

    fun createPatchPanel(panelName: String, portCount: Int, rackLocation: String) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            val created = repository.createPatchPanel(branchId, panelName, portCount, rackLocation)
            if (created > 0) {
                _selectedPatchPanel.value = panelName.trim().uppercase()
                showToast("پچ‌پنل ${panelName.trim().uppercase()} با $created پورت ایجاد شد.")
            } else {
                showToast("این پچ‌پنل قبلاً در شعبه وجود دارد.")
            }
        }
    }

    fun renamePatchPanel(oldPanel: String, newPanel: String) {
        val branchId = activeBranch.value?.id ?: return
        val cleanNew = newPanel.trim().uppercase()
        if (cleanNew.isBlank()) {
            showToast("نام جدید پچ‌پنل نمی‌تواند خالی باشد.")
            return
        }
        viewModelScope.launch {
            val ok = repository.renamePatchPanel(branchId, oldPanel, cleanNew)
            if (ok) {
                _selectedPatchPanel.value = cleanNew
                _selectedNode.value = null
                showToast("پچ‌پنل $oldPanel به $cleanNew تغییر نام یافت.")
            } else {
                showToast("تغییر نام انجام نشد؛ ممکن است نام «$cleanNew» تکراری باشد.")
            }
        }
    }

    fun deletePatchPanel(panelName: String) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            repository.deletePatchPanel(branchId, panelName)
            _selectedNode.value = null
            showToast("پچ‌پنل $panelName حذف شد.")
        }
    }

    fun togglePortStatus(node: NetworkNodeEntity) {
        viewModelScope.launch {
            val nextStatus = when (node.status) {
                "active" -> "idle"
                "idle" -> "reserved"
                "reserved" -> "faulty"
                else -> "active"
            }
            val updated = if (nextStatus == "idle") {
                node.copy(
                    status = "idle",
                    connectedAssetId = null,
                    connectedDeviceTitle = "",
                    hostName = "",
                    ipAddress = "",
                    secondaryIpAddress = "",
                    locationOrUser = ""
                )
            } else {
                node.copy(status = nextStatus)
            }
            repository.updateNode(updated, voipAssetId = null, syncVoipPassThrough = (nextStatus == "idle"))
            _selectedNode.value = updated
            showToast("وضعیت نود ${node.nodeCode} به‌روزرسانی شد.")
        }
    }

    fun updateNodeDetails(
        node: NetworkNodeEntity,
        connectedAssetId: Long?,
        device: String,
        ip: String,
        secondaryIp: String = "",
        vlan: String,
        switchPort: String,
        userLoc: String,
        rackLocation: String,
        explicitStatus: String? = null,
        voipAssetId: Long? = null,
        hostName: String = "",
        syncVoipPassThrough: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                val normalizedIp = BranchPresets.normalizeIpValue(ip)
                val normalizedSecondary = if (BranchPresets.isDhcpIp(normalizedIp)) "" else secondaryIp.trim()
                val normalizedHostName = BranchPresets.normalizeHostName(hostName)
                val isOccupied = device.isNotBlank() || connectedAssetId != null || normalizedIp.isNotBlank() || normalizedSecondary.isNotBlank() || normalizedHostName.isNotBlank()
                val resolvedStatus = when {
                    explicitStatus in listOf("active", "idle", "reserved", "faulty") -> explicitStatus!!
                    isOccupied -> "active"
                    else -> "idle"
                }
                val updated = node.copy(
                    connectedAssetId = if (resolvedStatus == "idle") null else connectedAssetId,
                    connectedDeviceTitle = if (resolvedStatus == "idle") "" else device.trim(),
                    hostName = if (resolvedStatus == "idle") "" else normalizedHostName,
                    ipAddress = if (resolvedStatus == "idle") "" else normalizedIp,
                    secondaryIpAddress = if (resolvedStatus == "idle") "" else normalizedSecondary,
                    vlan = vlan.trim(),
                    switchPort = switchPort.trim(),
                    locationOrUser = if (resolvedStatus == "idle") "" else userLoc.trim(),
                    rackLocation = rackLocation.trim(),
                    status = resolvedStatus
                )
                repository.updateNode(
                    node = updated,
                    voipAssetId = if (resolvedStatus == "idle") null else voipAssetId,
                    syncVoipPassThrough = syncVoipPassThrough
                )
                _selectedNode.value = updated
                showEditNodeDialog.value = null
                showToast("مشخصات نود ${node.nodeCode} ذخیره شد.")
            } catch (e: NetworkBindingValidationException) {
                showToast(e.message ?: "برای اتصال به نود شبکه، انتخاب همکار تحویل‌گیرنده الزامی است.")
            }
        }
    }

    fun resetNodeToIdle(node: NetworkNodeEntity) {
        viewModelScope.launch {
            val updated = node.copy(
                status = "idle",
                connectedAssetId = null,
                connectedDeviceTitle = "",
                hostName = "",
                ipAddress = "",
                secondaryIpAddress = "",
                switchPort = "",
                locationOrUser = ""
            )
            repository.updateNode(updated, voipAssetId = null, syncVoipPassThrough = true)
            _selectedNode.value = updated
            showToast("پورت ${node.nodeCode} آزادسازی شد.")
        }
    }

    // ==================== CONSUMABLES / SPARE PARTS ====================
    val allConsumables: StateFlow<List<ConsumableEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getConsumablesByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockConsumables: StateFlow<List<ConsumableEntity>> = allConsumables
        .map { items ->
            val legacyLow = items.filter { it.serialNumber.isBlank() && it.quantity <= it.minThreshold }
            val serialDepletedCategories = items
                .filter { it.serialNumber.isNotBlank() }
                .groupBy { it.category.ifBlank { "مصرفی" } }
                .entries
                .filter { (_, group) -> group.isNotEmpty() && group.none { it.status == "موجود در انبار" } }
                .mapIndexed { idx, (cat, group) ->
                    ConsumableEntity(
                        id = -1000L - idx,
                        branchId = group.first().branchId,
                        name = "اتمام موجودی $cat در انبار",
                        category = cat,
                        quantity = 0,
                        minThreshold = 1,
                        unit = group.first().unit,
                        status = "تحویل به همکار"
                    )
                }
            legacyLow + serialDepletedCategories
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allConsumableIssues: StateFlow<List<ConsumableIssueEntity>> = activeBranch
        .flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repository.getConsumableIssuesByBranch(b.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveConsumable(item: ConsumableEntity) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            try {
                repository.saveConsumable(item.copy(branchId = branchId))
                if (item.category.isNotBlank()) {
                    repository.insertOption(
                        ConfigOptionEntity(
                            category = BranchPresets.OPT_CONSUMABLE_CAT,
                            itemGroup = "ALL",
                            optionValue = item.category.trim()
                        )
                    )
                }
                showToast("کالای مصرفی «${item.name}» ثبت شد.")
            } catch (e: DuplicateRecordException) {
                showToast(e.message ?: "شماره سریال وارد شده تکراری است.")
            }
        }
    }

    fun adjustConsumableStock(item: ConsumableEntity, delta: Int) {
        viewModelScope.launch {
            repository.adjustConsumableQuantity(item, delta)
        }
    }

    fun deleteConsumable(item: ConsumableEntity) {
        viewModelScope.launch {
            repository.deleteConsumable(item)
            showToast("«${item.name}» از انبار مصرفی حذف شد.")
        }
    }

    fun issueConsumable(
        consumable: ConsumableEntity,
        quantity: Int,
        employeeId: Long?,
        employeeName: String,
        locationName: String,
        assetId: Long?,
        assetCode: String,
        assetTitle: String,
        issuedAt: Long = System.currentTimeMillis(),
        notes: String = "",
        actionType: String = ""
    ) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            val cleanEmp = employeeName.trim()
            val qty = if (consumable.serialNumber.isNotBlank()) 1 else quantity.coerceAtLeast(1)
            repository.issueConsumable(
                consumable = consumable.copy(branchId = branchId),
                issue = ConsumableIssueEntity(
                    branchId = branchId,
                    consumableId = consumable.id,
                    consumableName = consumable.name,
                    category = consumable.category,
                    unit = consumable.unit,
                    quantity = qty,
                    employeeId = employeeId,
                    employeeName = cleanEmp,
                    locationName = locationName.trim(),
                    assetId = assetId,
                    assetCode = assetCode.trim(),
                    assetTitle = assetTitle.trim(),
                    issuedAt = issuedAt,
                    notes = notes.trim(),
                    serialNumber = consumable.serialNumber,
                    actionType = actionType
                )
            )
            val actionLabel = if (consumable.currentEmployeeName.isNotBlank()) "جابجایی" else "تحویل"
            showToast("$actionLabel «${consumable.name}» به «$cleanEmp» ثبت شد.")
        }
    }

    fun returnConsumableToWarehouse(
        consumable: ConsumableEntity,
        notes: String = "",
        markFaulty: Boolean = false
    ) {
        viewModelScope.launch {
            repository.returnConsumableToWarehouse(consumable, notes = notes, markFaulty = markFaulty)
            val msg = if (markFaulty) {
                "«${consumable.name}» به عنوان خراب / اسقاط عودت داده شد."
            } else {
                "«${consumable.name}» به انبار فناوری اطلاعات عودت داده شد."
            }
            showToast(msg)
        }
    }

    fun deleteConsumableIssue(issue: ConsumableIssueEntity, restoreStock: Boolean = true) {
        viewModelScope.launch {
            repository.deleteConsumableIssue(issue, restoreStock = restoreStock)
            val msg = if (restoreStock) {
                "سابقه تحویل حذف و وضعیت کالا به موجود در انبار بازگردانده شد."
            } else {
                "سابقه تحویل از تاریخچه حذف شد."
            }
            showToast(msg)
        }
    }

    // ==================== TOTAL ALERT COUNT (HEADER BELL) ====================
    val totalAlertCount: StateFlow<Int> = combine(
        openTicketCount,
        lowStockConsumables,
        ipConflicts,
        scrapAssetCount
    ) { openTk, lowStock, conflicts, scrapCount ->
        openTk + lowStock.size + conflicts.size + scrapCount
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // ==================== CONFIG OPTIONS ====================
    val allOptions: StateFlow<List<ConfigOptionEntity>> = repository.allOptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== DIALOG STATES ====================
    var showAddEditAssetDialog = MutableStateFlow<AssetEntity?>(null)
    var showAssetDetailDialog = MutableStateFlow<AssetEntity?>(null)
    var showTransferDialog = MutableStateFlow<AssetEntity?>(null)
    var showAddTicketDialog = MutableStateFlow<AssetEntity?>(null)
    var showNewTicketPickerDialog = MutableStateFlow(false)
    var showEditTicketDialog = MutableStateFlow<MaintenanceTicketEntity?>(null)
    var showAddEmployeeDialog = MutableStateFlow<EmployeeEntity?>(null)
    var showBarcodeScanModal = MutableStateFlow(false)
    var showEditNodeDialog = MutableStateFlow<NetworkNodeEntity?>(null)
    var showAddLocationDialog = MutableStateFlow<LocationEntity?>(null)
    var showSystemStatusDialog = MutableStateFlow(false)
    var showBranchSwitcherDialog = MutableStateFlow(false)

    // ==================== TOASTS ====================
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun showToast(msg: String) { _toastMessage.value = msg }
    fun clearToast() { _toastMessage.value = null }

    // ==================== ASSET CRUD ====================
    fun createEmptyAssetDraft(prefilledCode: String = "", category: String = "کامپیوتر"): AssetEntity {
        val branch = activeBranch.value
        val defaultLoc = allLocations.value.firstOrNull { !it.isStorage }?.name
            ?: allLocations.value.firstOrNull()?.name
            ?: "فناوری اطلاعات"
        val branchDigits = com.example.utils.DateUtils.toEnglishDigits(branch?.branchCode.orEmpty())
            .filter { it.isDigit() }
            .take(4)
        val initialCode = prefilledCode.ifBlank {
            if (branchDigits.isNotEmpty()) "$branchDigits/" else ""
        }
        val (normCat, defaultSub) = BranchPresets.normalizeCategoryAndSubType(category, "")
        val resolvedSub = defaultSub.ifBlank {
            if (normCat == "تلفن") "VoIP" else ""
        }
        val defaultNetworkEnabled = BranchPresets.isNetworkDefaultCategory(normCat, resolvedSub)
        val defaultIpMode = BranchPresets.defaultIpModeForAsset(normCat, resolvedSub)
        return AssetEntity(
            branchId = branch?.id ?: 0L,
            assetCode = initialCode,
            category = normCat,
            computerType = resolvedSub,
            brand = "",
            model = "",
            ipMode = defaultIpMode,
            isNetworkEnabled = defaultNetworkEnabled,
            status = "موجود در انبار",
            currentLocationName = defaultLoc
        )
    }

    fun saveAsset(asset: AssetEntity) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            try {
                val isNew = asset.id == 0L
                val savedId = repository.saveAsset(asset.copy(branchId = branchId))
                val savedAsset = repository.getAssetById(savedId)
                // Auto-learn newly typed or camera-scanned brand, model & hardware specs into quick-select presets
                val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
                if (!isPcCase) {
                    repository.ensureBrandAndModelSaved(asset.category, asset.brand, asset.model, subType = asset.computerType)
                } else {
                    if (asset.caseName.isNotBlank()) {
                        repository.insertOption(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CASE_NAME, optionValue = asset.caseName))
                    }
                }
                if (asset.motherboard.isNotBlank()) {
                    repository.insertOption(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MOTHERBOARD, optionValue = asset.motherboard))
                }
                showAddEditAssetDialog.value = null
                val displayCode = savedAsset?.assetCode ?: asset.assetCode
                val isUnlabeled = savedAsset?.hasAssetTag == false || !asset.hasAssetTag
                val toast = when {
                    isNew && isUnlabeled -> "تجهیز فاقد برچسب با شناسه $displayCode ثبت شد."
                    isNew -> "تجهیز $displayCode با موفقیت ثبت شد."
                    isUnlabeled -> "تغییرات تجهیز فاقد برچسب ($displayCode) ذخیره شد."
                    else -> "تغییرات تجهیز $displayCode ذخیره شد."
                }
                showToast(toast)
            } catch (e: DuplicateRecordException) {
                showToast(e.message ?: "کد اموال وارد شده تکراری است.")
            } catch (e: NetworkBindingValidationException) {
                showToast(e.message ?: "برای اتصال به نود شبکه، انتخاب همکار تحویل‌گیرنده الزامی است.")
            }
        }
    }

    fun deleteAsset(asset: AssetEntity) {
        viewModelScope.launch {
            repository.deleteAsset(asset)
            showAssetDetailDialog.value = null
            showToast("دارایی ${asset.assetCode} حذف شد.")
        }
    }

    fun transferAsset(
        asset: AssetEntity,
        newEmployeeId: Long?,
        newEmployeeName: String,
        newLocation: String,
        reason: String,
        docNum: String,
        newNetworkNode: String = asset.networkNode,
        newIpAddress: String = asset.ipAddress,
        newSecondaryIpAddress: String = asset.secondaryIpAddress
    ) {
        viewModelScope.launch {
            repository.transferAsset(
                asset = asset,
                newEmployeeId = newEmployeeId,
                newEmployeeName = newEmployeeName,
                newLocation = newLocation,
                transferReason = reason,
                docNumber = docNum,
                newNetworkNode = newNetworkNode,
                newIpAddress = newIpAddress,
                newSecondaryIpAddress = newSecondaryIpAddress
            )
            showTransferDialog.value = null
            showToast("انتقال دارایی ${asset.assetCode} ثبت شد.")
        }
    }

    // ==================== TICKET CRUD ====================
    fun saveTicket(ticket: MaintenanceTicketEntity) {
        val branch = activeBranch.value ?: return
        viewModelScope.launch {
            val scoped = ticket.copy(branchId = branch.id)
            if (scoped.id == 0L) {
                val resolvedNumber = scoped.ticketNumber.trim().ifBlank {
                    repository.generateNextTicketNumber(branch.id, branch.branchCode)
                }
                repository.insertTicket(scoped.copy(ticketNumber = resolvedNumber))
                showToast("تیکت تعمیراتی $resolvedNumber ثبت شد.")
            } else {
                repository.updateTicket(scoped)
                showToast("تیکت ${scoped.ticketNumber} به‌روزرسانی شد.")
            }
            showAddTicketDialog.value = null
            showNewTicketPickerDialog.value = false
            showEditTicketDialog.value = null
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
            showToast("تیکت ${ticket.ticketNumber} حذف شد.")
        }
    }

    // ==================== EMPLOYEE CRUD ====================
    fun saveEmployee(employee: EmployeeEntity) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            repository.saveEmployee(employee.copy(branchId = branchId))
            showAddEmployeeDialog.value = null
            showToast("مشخصات همکار «${employee.fullName}» ذخیره شد.")
        }
    }

    fun deleteEmployee(employee: EmployeeEntity) {
        viewModelScope.launch {
            repository.deleteEmployee(employee)
            showToast("همکار «${employee.fullName}» حذف و اموال منتسب به انبار منتقل شد.")
        }
    }

    fun importEmployeesFromExcelUri(uri: Uri) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            try {
                val existing = repository.getEmployeesByBranchOnce(branchId)
                val result = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        EmployeeImportHelper.parseEmployeesFromStream(branchId, stream, existing)
                    }
                }
                if (result == null) {
                    showToast("خطا در خواندن فایل انتخاب‌شده.")
                    return@launch
                }
                if (result.employees.isEmpty() && result.updatedEmployees.isEmpty()) {
                    val reason = if (result.skippedDuplicates > 0) {
                        "همه ردیف‌ها (${result.skippedDuplicates} نفر) بدون تغییر قبلاً ثبت شده بودند."
                    } else {
                        "هیچ ردیف معتبری در فایل یافت نشد. لطفاً فرمت فایل نمونه را بررسی کنید."
                    }
                    showToast(reason)
                    return@launch
                }
                if (result.employees.isNotEmpty()) {
                    repository.insertEmployeesBulk(result.employees)
                }
                if (result.updatedEmployees.isNotEmpty()) {
                    repository.updateEmployeesBulk(result.updatedEmployees)
                }
                val parts = buildList {
                    if (result.employees.isNotEmpty()) add("${result.employees.size} نفر جدید")
                    if (result.updatedEmployees.isNotEmpty()) add("${result.updatedEmployees.size} نفر بروزرسانی")
                    if (result.skippedDuplicates > 0) add("${result.skippedDuplicates} بدون تغییر")
                }
                showToast("ورود پرسنل از اکسل تکمیل شد: ${parts.joinToString(" | ")}.")
            } catch (e: Exception) {
                showToast("خطا در ورود فایل اکسل پرسنل: فایل معتبر .xlsx یا CSV انتخاب کنید.")
            }
        }
    }

    fun exportEmployeeImportTemplate() {
        val branchId = activeBranch.value?.id
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val branchUnits = if (branchId != null) {
                    repository.getLocationsByBranchOnce(branchId)
                        .filter { !BranchPresets.isNonPersonnelLocation(it) }
                        .map { it.name }
                } else {
                    emptyList()
                }
                val jobRoles = repository.getAllOptionsOnce()
                    .filter { it.category == BranchPresets.OPT_JOB_ROLE }
                    .map { it.optionValue }
                    .distinct()
                EmployeeImportHelper.generateEmployeeTemplateFile(
                    context = getApplication(),
                    branchLocations = branchUnits,
                    jobRoles = jobRoles
                )
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "فایل نمونه ورود گروهی پرسنل تأمین نت")
            } else {
                showToast("خطا در ساخت فایل نمونه")
            }
        }
    }

    fun exportEmployeeCsvTemplate() {
        val branchId = activeBranch.value?.id
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val branchUnits = if (branchId != null) {
                    repository.getLocationsByBranchOnce(branchId)
                        .filter { !BranchPresets.isNonPersonnelLocation(it) }
                        .map { it.name }
                } else {
                    emptyList()
                }
                val jobRoles = repository.getAllOptionsOnce()
                    .filter { it.category == BranchPresets.OPT_JOB_ROLE }
                    .map { it.optionValue }
                    .distinct()
                EmployeeImportHelper.generateEmployeeCsvTemplateFile(
                    context = getApplication(),
                    branchLocations = branchUnits,
                    jobRoles = jobRoles
                )
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "فایل نمونه CSV ورود گروهی پرسنل تأمین نت")
            } else {
                showToast("خطا در ساخت فایل نمونه CSV")
            }
        }
    }

    // ==================== LOCATION CRUD ====================
    fun saveLocation(location: LocationEntity) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            if (location.id == 0L) {
                repository.saveLocation(location.copy(branchId = branchId))
                showToast("واحد «${location.name}» اضافه شد.")
            } else {
                repository.updateLocation(location.copy(branchId = branchId))
                showToast("تغییرات واحد «${location.name}» ذخیره شد.")
            }
            showAddLocationDialog.value = null
        }
    }

    fun deleteLocation(location: LocationEntity) {
        viewModelScope.launch {
            repository.deleteLocation(location)
            showToast("واحد «${location.name}» حذف شد.")
        }
    }

    fun seedStandardUnitsForActiveBranch() {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            val added = repository.seedStandardLocationsForBranch(branchId)
            if (added > 0) {
                showToast("$added واحد استاندارد تأمین اجتماعی اضافه شد.")
            } else {
                showToast("کلیه واحدهای استاندارد قبلاً ثبت شده‌اند.")
            }
        }
    }

    // ==================== CONFIG OPTIONS ====================
    fun addConfigOption(category: String, group: String, value: String) {
        viewModelScope.launch {
            val inserted = repository.insertOption(
                ConfigOptionEntity(category = category, itemGroup = group, optionValue = value)
            )
            if (inserted > 0L) {
                showToast("گزینه «${value.trim()}» اضافه شد.")
            } else {
                showToast("این گزینه قبلاً ثبت شده است.")
            }
        }
    }

    fun updateConfigOption(option: ConfigOptionEntity, newValue: String, newGroup: String = option.itemGroup) {
        if (option.category == BranchPresets.OPT_CONSUMABLE_CAT &&
            BranchPresets.isProtectedConsumableCategory(option.optionValue)
        ) {
            showToast("دسته پیش‌فرض قابل ویرایش یا حذف نیست")
            return
        }
        viewModelScope.launch {
            try {
                repository.updateOption(
                    option.copy(optionValue = newValue, itemGroup = newGroup),
                    previousValue = option.optionValue
                )
                showToast("گزینه به «${newValue.trim()}» ویرایش شد.")
            } catch (e: ProtectedPresetException) {
                showToast(e.message ?: "دسته پیش‌فرض قابل ویرایش یا حذف نیست")
            }
        }
    }

    fun deleteConfigOption(option: ConfigOptionEntity) {
        if (option.category == BranchPresets.OPT_CONSUMABLE_CAT &&
            BranchPresets.isProtectedConsumableCategory(option.optionValue)
        ) {
            showToast("دسته پیش‌فرض قابل ویرایش یا حذف نیست")
            return
        }
        viewModelScope.launch {
            try {
                repository.deleteOption(option)
                showToast("گزینه «${option.optionValue}» حذف شد.")
            } catch (e: ProtectedPresetException) {
                showToast(e.message ?: "دسته پیش‌فرض قابل ویرایش یا حذف نیست")
            }
        }
    }

    fun ensureBrandAndModelOption(assetCategory: String, brand: String, model: String) {
        viewModelScope.launch {
            repository.ensureBrandAndModelSaved(assetCategory, brand, model)
        }
    }

    fun resetPresetsToDefault(
        categoryFilter: String? = null,
        itemGroupFilter: String? = null,
        itemGroupPrefix: String? = null
    ) {
        viewModelScope.launch {
            repository.resetPresetsToDefault(categoryFilter, itemGroupFilter, itemGroupPrefix)
            showToast(
                if (categoryFilter == null) "تمامی تعاریف و انتخاب‌های سریع به حالت استاندارد بازگردانده شد."
                else "لیست انتخاب‌شده به مقادیر استاندارد بازگردانده شد."
            )
        }
    }

    fun resetDeviceTypePresetsToDefault(
        brandGroups: List<String>,
        modelExactGroups: List<String> = emptyList(),
        modelGroupPrefixes: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            repository.resetDeviceTypePresetsToDefault(brandGroups, modelExactGroups, modelGroupPrefixes)
            showToast("برندها و مدل‌های این نوع تجهیز به مقادیر استاندارد بازگردانده شد.")
        }
    }

    fun getAssetLogs(assetId: Long): Flow<List<AssetTransferLogEntity>> {
        val branchId = activeBranch.value?.id ?: return flowOf(emptyList())
        return repository.getLogsForAsset(branchId, assetId)
    }

    fun getAssetTickets(assetId: Long): Flow<List<MaintenanceTicketEntity>> {
        val branchId = activeBranch.value?.id ?: return flowOf(emptyList())
        return repository.getTicketsForAsset(branchId, assetId)
    }

    fun getAssetMaintenanceLogs(assetId: Long): Flow<List<MaintenanceLogs>> {
        val branchId = activeBranch.value?.id ?: return flowOf(emptyList())
        return repository.getMaintenanceLogsForAsset(branchId, assetId)
    }

    fun getTicketMaintenanceLogs(ticketId: Long): Flow<List<MaintenanceLogs>> {
        val branchId = activeBranch.value?.id ?: return flowOf(emptyList())
        return repository.getMaintenanceLogsForTicket(branchId, ticketId)
    }

    fun addMaintenanceLog(
        asset: Assets?,
        actionTitle: String,
        partsUsed: String = "",
        costAmount: Long = 0L,
        notes: String = "",
        ticketId: Long? = null,
        ticketNumber: String = ""
    ) {
        val branch = activeBranch.value ?: return
        viewModelScope.launch {
            repository.insertMaintenanceLog(
                MaintenanceLogs(
                    branchId = branch.id,
                    assetId = asset?.id ?: 0L,
                    assetCode = asset?.assetCode.orEmpty(),
                    ticketId = ticketId,
                    ticketNumber = ticketNumber,
                    actionTitle = actionTitle.trim(),
                    statusSnapshot = asset?.status.orEmpty(),
                    technicianName = branch.itOfficerName.ifBlank { "مسئول فناوری اطلاعات" },
                    partsUsed = partsUsed.trim(),
                    costAmount = costAmount,
                    notes = notes.trim()
                )
            )
            showToast("گزارش سرویس و نگهداری ثبت شد.")
        }
    }

    fun deleteMaintenanceLog(log: MaintenanceLogs) {
        viewModelScope.launch {
            repository.deleteMaintenanceLog(log)
            showToast("لاگ تعمیراتی حذف شد.")
        }
    }

    // ==================== EXPORTS & BACKUP ====================
    fun exportFullBranchWorkbook() {
        val branch = activeBranch.value
        val assets = allAssets.value
        val employees = allEmployees.value
        val tickets = allTickets.value
        val nodes = allBranchNodes.value
        val consumables = allConsumables.value
        val issues = allConsumableIssues.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportFullBranchWorkbook(
                    context = getApplication(),
                    branch = branch,
                    assets = assets,
                    employees = employees,
                    tickets = tickets,
                    nodes = nodes,
                    consumables = consumables,
                    issues = issues
                )
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(
                    getApplication(),
                    file,
                    "گزارش جامع ۶ شیت ${BranchPresets.formatBranchTitle(branch?.branchName)}"
                )
            } else {
                showToast("خطا در ایجاد فایل اکسل جامع شعبه")
            }
        }
    }

    fun exportAllAssetsToExcel() {
        val branch = activeBranch.value
        val assets = allAssets.value
        val employees = allEmployees.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportAssetsToExcel(getApplication(), branch, assets, employees = employees)
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "فهرست اموال ${BranchPresets.formatBranchTitle(branch?.branchName)}")
            } else {
                showToast("خطا در ایجاد فایل اکسل")
            }
        }
    }

    fun exportAssetsSubsetToExcel(subset: List<AssetEntity>, title: String) {
        val branch = activeBranch.value
        val employees = allEmployees.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportAssetsToExcel(getApplication(), branch, subset, title, employees = employees)
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "$title - ${BranchPresets.formatBranchTitle(branch?.branchName)}")
            } else {
                showToast("خطا در ایجاد فایل خروجی")
            }
        }
    }

    fun exportEmployeeAssets(employee: EmployeeEntity) {
        val branch = activeBranch.value
        val assets = allAssets.value.filter { it.currentEmployeeId == employee.id }
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportEmployeeAssetsToExcel(getApplication(), branch, employee, assets)
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "صورتجلسه تحویل ${employee.fullName}")
            } else {
                showToast("خطا در صدور صورتجلسه")
            }
        }
    }

    fun exportAssetHandoverReceipt(asset: AssetEntity) {
        val branch = activeBranch.value
        val matchedEmp = asset.currentEmployeeId?.let { empId ->
            allEmployees.value.firstOrNull { it.id == empId }
        } ?: asset.currentEmployeeName.takeIf { it.isNotBlank() }?.let { empName ->
            allEmployees.value.firstOrNull { it.fullName.equals(empName, ignoreCase = true) }
                ?: EmployeeEntity(
                    id = 0L,
                    branchId = branch?.id ?: asset.branchId,
                    fullName = empName,
                    personnelNumber = "",
                    defaultLocation = asset.currentLocationName
                )
        }
        if (matchedEmp == null) {
            showToast("این تجهیز هنوز به همکاری تحویل داده نشده است.")
            return
        }
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportEmployeeAssetsToExcel(getApplication(), branch, matchedEmp, listOf(asset))
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "صورتجلسه تحویل ${asset.assetCode} - ${matchedEmp.fullName}")
            } else {
                showToast("خطا در صدور صورتجلسه تحویل")
            }
        }
    }

    fun exportMaintenanceLog(subset: List<MaintenanceTicketEntity>? = null) {
        val branch = activeBranch.value
        val tickets = subset ?: allTickets.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportMaintenanceLogToExcel(getApplication(), branch, tickets)
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "گزارش تعمیرات ${BranchPresets.formatBranchTitle(branch?.branchName)}")
            } else {
                showToast("خطا در ایجاد گزارش تعمیرات")
            }
        }
    }

    fun exportNetworkMap(subset: List<NetworkNodeEntity>? = null) {
        val branch = activeBranch.value
        val nodes = subset ?: allBranchNodes.value
        val assets = allAssets.value
        val employees = allEmployees.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportNetworkNodesToExcel(getApplication(), branch, nodes, assets = assets, employees = employees)
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "نقشه شبکه ${BranchPresets.formatBranchTitle(branch?.branchName)}")
            } else {
                showToast("خطا در ایجاد نقشه شبکه")
            }
        }
    }

    fun exportConsumablesReport(subset: List<ConsumableEntity>? = null) {
        val branch = activeBranch.value
        val items = subset ?: allConsumables.value
        val issues = allConsumableIssues.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportConsumablesToExcel(
                    context = getApplication(),
                    branch = branch,
                    items = items,
                    issues = issues
                )
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "گزارش قطعات مصرفی ${BranchPresets.formatBranchTitle(branch?.branchName)}")
            } else {
                showToast("خطا در ایجاد گزارش قطعات مصرفی")
            }
        }
    }

    fun exportEmployeesList(subset: List<EmployeeEntity>? = null) {
        val branch = activeBranch.value
        val employees = subset ?: allEmployees.value
        val assets = allAssets.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportEmployeesListToExcel(
                    context = getApplication(),
                    branch = branch,
                    employees = employees,
                    assets = assets
                )
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "فهرست پرسنل ${BranchPresets.formatBranchTitle(branch?.branchName)}")
            } else {
                showToast("خطا در ایجاد گزارش پرسنل")
            }
        }
    }

    fun exportConsumableIssuesReport(
        subset: List<ConsumableIssueEntity> = allConsumableIssues.value,
        reportTitle: String = "گزارش سوابق تحویل اقلام مصرفی به پرسنل"
    ) {
        val branch = activeBranch.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                ExcelExportHelper.exportConsumableIssuesToExcel(
                    context = getApplication(),
                    branch = branch,
                    issues = subset,
                    reportTitle = reportTitle
                )
            }
            if (file != null) {
                ExcelExportHelper.shareExportedFile(getApplication(), file, "$reportTitle - ${BranchPresets.formatBranchTitle(branch?.branchName)}")
            } else {
                showToast("خطا در ایجاد گزارش تحویل اقلام مصرفی")
            }
        }
    }

    fun exportFullAppBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) { buildFullSyncPackageJson() }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                showToast("پشتیبان کامل همه شعبات و تنظیمات با موفقیت ذخیره شد.")
            } catch (e: Exception) {
                showToast("خطا در ذخیره فایل پشتیبان کامل: ${e.localizedMessage}")
            }
        }
    }

    fun exportBranchBackupToUri(uri: Uri) {
        val branchId = activeBranch.value?.id ?: return
        viewModelScope.launch {
            try {
                val payload = repository.getBranchSnapshot(branchId) ?: return@launch
                val json = withContext(Dispatchers.IO) { BranchBackupHelper.toJsonString(payload) }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                showToast("فایل پشتیبان شعبه فعال با موفقیت ذخیره شد.")
            } catch (e: Exception) {
                showToast("خطا در ذخیره فایل پشتیبان: ${e.localizedMessage}")
            }
        }
    }

    fun importBranchBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: ""
                }
                if (json.isBlank()) {
                    showToast("فایل انتخاب‌شده خالی است.")
                    return@launch
                }
                val report = withContext(Dispatchers.IO) {
                    mergeIncomingSyncJson(json, UsbSyncConflictPolicy.SMART_MERGE)
                }
                if (report.branchesProcessed == 0) {
                    showToast("هیچ شعبه‌ای در فایل پشتیبان یافت نشد.")
                    return@launch
                }
                showToast(
                    "بازیابی هوشمند انجام شد | شعبات: ${report.branchesProcessed} (${report.branchesCreated} جدید، ${report.branchesMatched} ادغام) | تجهیزات جدید: ${report.assetsAdded} | بروزرسانی: ${report.assetsUpdated}"
                )
            } catch (e: Exception) {
                showToast("فایل پشتیبان نامعتبر است.")
            }
        }
    }

    fun clearActiveBranchData() {
        val branch = activeBranch.value ?: return
        viewModelScope.launch {
            repository.clearBranchData(branch.id)
            _selectedNode.value = null
            showToast("کلیه داده‌های عملیاتی ${BranchPresets.formatBranchTitle(branch.branchName)} پاکسازی شد.")
        }
    }

    // ==================== BIDIRECTIONAL USB SYNC (ANDROID <-> WINDOWS) ====================
    private val _usbSyncRunning = MutableStateFlow(false)
    val usbSyncRunning: StateFlow<Boolean> = _usbSyncRunning.asStateFlow()

    private val _usbSyncPin = MutableStateFlow("")
    val usbSyncPin: StateFlow<String> = _usbSyncPin.asStateFlow()

    private val _usbSyncStatus = MutableStateFlow("آماده اتصال با کابل USB به نسخه ویندوز")
    val usbSyncStatus: StateFlow<String> = _usbSyncStatus.asStateFlow()

    private val _usbSyncPolicy = MutableStateFlow(UsbSyncConflictPolicy.SMART_MERGE)
    val usbSyncPolicy: StateFlow<UsbSyncConflictPolicy> = _usbSyncPolicy.asStateFlow()

    private val _lastSyncReport = MutableStateFlow<UsbSyncReport?>(null)
    val lastSyncReport: StateFlow<UsbSyncReport?> = _lastSyncReport.asStateFlow()

    private var usbSyncServer: UsbSyncServer? = null

    fun setUsbSyncPolicy(policy: UsbSyncConflictPolicy) {
        _usbSyncPolicy.value = policy
    }

    private suspend fun buildFullSyncPackageJson(): String {
        val branches = repository.getAllBranchesSnapshot()
        val options = repository.getAllOptionsOnce()
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }
        return BranchBackupHelper.toSyncPackageJson(
            branches = branches,
            configOptions = options,
            deviceName = deviceName,
            platform = "android"
        )
    }

    private suspend fun mergeIncomingSyncJson(
        jsonStr: String,
        policy: UsbSyncConflictPolicy
    ): UsbSyncReport {
        val pkg = BranchBackupHelper.fromSyncPackageJson(jsonStr)

        var branchesAdded = 0
        var branchesMatched = 0
        var assetsAdded = 0
        var assetsUpdated = 0
        var employeesAdded = 0
        var employeesUpdated = 0
        var locationsAdded = 0
        var nodesAdded = 0
        var nodesUpdated = 0
        var ticketsAdded = 0
        var ticketsUpdated = 0
        var transfersAdded = 0
        var maintenanceLogsAdded = 0
        var consumablesAdded = 0
        var consumablesUpdated = 0
        var consumableIssuesAdded = 0
        var firstTargetBranchId: Long? = null

        pkg.branches.forEach { branchPayload ->
            val stats = repository.mergeBranchPayload(
                incoming = branchPayload,
                policy = policy
            )
            if (firstTargetBranchId == null) firstTargetBranchId = stats.targetBranchId
            branchesAdded += stats.branchAdded
            branchesMatched += stats.branchMatched
            assetsAdded += stats.assetsAdded
            assetsUpdated += stats.assetsUpdated
            employeesAdded += stats.employeesAdded
            employeesUpdated += stats.employeesUpdated
            locationsAdded += stats.locationsAdded
            nodesAdded += stats.nodesAdded
            nodesUpdated += stats.nodesUpdated
            ticketsAdded += stats.ticketsAdded
            ticketsUpdated += stats.ticketsUpdated
            transfersAdded += stats.transfersAdded
            maintenanceLogsAdded += stats.maintenanceLogsAdded
            consumablesAdded += stats.consumablesAdded
            consumablesUpdated += stats.consumablesUpdated
            consumableIssuesAdded += stats.consumableIssuesAdded
        }

        var optionsAdded = 0
        pkg.configOptions.forEach { opt ->
            val inserted = repository.insertOption(opt)
            if (inserted > 0L) optionsAdded++
        }

        if (_activeBranchId.value == null && firstTargetBranchId != null) {
            setActiveBranchId(firstTargetBranchId)
        }

        val report = UsbSyncReport(
            timestamp = System.currentTimeMillis(),
            sourceDevice = pkg.deviceName.ifBlank { "نسخه ویندوز" },
            branchesProcessed = pkg.branches.size,
            branchesAdded = branchesAdded,
            branchesCreated = branchesAdded,
            branchesMatched = branchesMatched,
            assetsAdded = assetsAdded,
            assetsUpdated = assetsUpdated,
            employeesAdded = employeesAdded,
            employeesUpdated = employeesUpdated,
            locationsAdded = locationsAdded,
            nodesAdded = nodesAdded,
            nodesUpdated = nodesUpdated,
            ticketsAdded = ticketsAdded,
            ticketsUpdated = ticketsUpdated,
            transfersAdded = transfersAdded,
            maintenanceLogsAdded = maintenanceLogsAdded,
            consumablesAdded = consumablesAdded,
            consumablesUpdated = consumablesUpdated,
            consumableIssuesAdded = consumableIssuesAdded,
            optionsAdded = optionsAdded
        )
        _lastSyncReport.value = report
        return report
    }

    fun startUsbSyncServer() {
        if (_usbSyncRunning.value) return
        val server = UsbSyncServer(
            port = UsbSyncServer.DEFAULT_PORT,
            onPingInfo = {
                val branches = repository.getAllBranchesOnce()
                val active = activeBranch.value
                JSONObject().apply {
                    put("branchCount", branches.size)
                    put("activeBranchName", active?.branchName.orEmpty())
                    put("activeBranchCode", active?.branchCode.orEmpty())
                    put("assetCount", totalAssetCount.value)
                    put("employeeCount", allEmployees.value.size)
                }
            },
            onExportPackage = { buildFullSyncPackageJson() },
            onMergePackage = { body, reqPolicy ->
                val effectivePolicy = reqPolicy ?: _usbSyncPolicy.value
                val report = mergeIncomingSyncJson(body, effectivePolicy)
                val mergedOut = buildFullSyncPackageJson()
                report to mergedOut
            },
            onStatusUpdate = { status ->
                _usbSyncStatus.value = status
            }
        )
        val started = server.start(viewModelScope)
        if (started) {
            usbSyncServer = server
            _usbSyncPin.value = server.sessionPin
            _usbSyncRunning.value = true
            showToast("پل همگام‌سازی USB روی پورت ${UsbSyncServer.DEFAULT_PORT} فعال شد.")
        } else {
            _usbSyncRunning.value = false
            showToast("امکان راه‌اندازی پل همگام‌سازی USB وجود نداشت.")
        }
    }

    fun stopUsbSyncServer() {
        usbSyncServer?.stop()
        usbSyncServer = null
        _usbSyncRunning.value = false
        _usbSyncPin.value = ""
    }

    fun exportUsbSyncPackageToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) { buildFullSyncPackageJson() }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                _usbSyncStatus.value = "بسته همگام‌سازی با موفقیت برای انتقال با کابل USB ذخیره شد"
                showToast("بسته همگام‌سازی USB ذخیره شد. اکنون فایل را در نسخه ویندوز باز کنید.")
            } catch (e: Exception) {
                showToast("خطا در ذخیره بسته همگام‌سازی: ${e.localizedMessage}")
            }
        }
    }

    fun importAndMergeUsbSyncFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: ""
                }
                if (json.isBlank()) {
                    showToast("فایل همگام‌سازی انتخاب‌شده خالی است.")
                    return@launch
                }
                val report = withContext(Dispatchers.IO) {
                    mergeIncomingSyncJson(json, _usbSyncPolicy.value)
                }
                _usbSyncStatus.value = "ادغام هوشمند با بسته ویندوز تکمیل شد"
                showToast(
                    "همگام‌سازی انجام شد | اموال جدید: ${report.assetsAdded} | بروزرسانی: ${report.assetsUpdated}"
                )
            } catch (e: Exception) {
                showToast("فایل همگام‌سازی نامعتبر است.")
            }
        }
    }

    override fun onCleared() {
        usbSyncServer?.stop()
        super.onCleared()
    }

    fun resetEntireAppForCommercialDelivery() {
        viewModelScope.launch {
            repository.resetEntireApp()
            setActiveBranchId(null)
            _currentTab.value = ScreenTab.Dashboard
            showToast("سامانه به حالت اولیه بازنشانی شد.")
        }
    }
}
