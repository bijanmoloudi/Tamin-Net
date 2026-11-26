package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.*
import com.example.data.local.entities.*
import com.example.utils.BranchPresets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        BranchEntity::class,
        EmployeeEntity::class,
        LocationEntity::class,
        Assets::class,
        AssetTransferLogEntity::class,
        MaintenanceTicketEntity::class,
        MaintenanceLogs::class,
        NetworkNodes::class,
        ConsumableEntity::class,
        ConsumableIssueEntity::class,
        ConfigOptionEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun branchDao(): BranchDao
    abstract fun assetDao(): AssetDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun locationDao(): LocationDao
    abstract fun transferDao(): AssetTransferDao
    abstract fun maintenanceDao(): MaintenanceTicketDao
    abstract fun maintenanceLogDao(): MaintenanceLogDao
    abstract fun networkNodeDao(): NetworkNodeDao
    abstract fun consumableDao(): ConsumableDao
    abstract fun consumableIssueDao(): ConsumableIssueDao
    abstract fun configOptionDao(): ConfigOptionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Preserves all existing user data when upgrading from Room v4 to v5
         * by adding dedicated motherboard & caseName columns for PC Case assets (#14).
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assets ADD COLUMN motherboard TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assets ADD COLUMN caseName TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Preserves all existing user data when upgrading from Room v5 to v6
         * by adding consumable_issues table for IT consumables issuance history & reporting.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `consumable_issues` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `branchId` INTEGER NOT NULL,
                        `consumableId` INTEGER NOT NULL,
                        `consumableName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `unit` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `employeeId` INTEGER,
                        `employeeName` TEXT NOT NULL,
                        `locationName` TEXT NOT NULL,
                        `assetId` INTEGER,
                        `assetCode` TEXT NOT NULL,
                        `assetTitle` TEXT NOT NULL,
                        `issuedAt` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        FOREIGN KEY(`branchId`) REFERENCES `branches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_issues_branchId` ON `consumable_issues` (`branchId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_issues_consumableId` ON `consumable_issues` (`consumableId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_issues_employeeId` ON `consumable_issues` (`employeeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_issues_issuedAt` ON `consumable_issues` (`issuedAt`)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nettamin_commercial_v4.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    seedReusableHardwareOptions(database)
                                }
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    ensureUnifiedPresetCategoriesSeeded(database)
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * Builds the full list of reusable quick-select lookup presets (zero fake branches/assets/employees).
         * Users can edit, delete, or add new entries in every single category via Settings / Locations (#1, #2, #9, #10, #15, #23).
         */
        fun buildDefaultConfigOptions(): List<ConfigOptionEntity> {
            val options = mutableListOf<ConfigOptionEntity>()

            // 1. Brands per asset category (English only #9)
            BranchPresets.assetCategories.forEach { cat ->
                BranchPresets.brandsForCategory(cat).distinct().forEach { brand ->
                    options.add(ConfigOptionEntity(category = BranchPresets.OPT_BRAND, itemGroup = cat, optionValue = brand))
                }
            }

            // 2. Brand-specific models per (assetCategory|brand) (#10)
            BranchPresets.defaultBrandModels.forEach { (cat, brandMap) ->
                brandMap.forEach { (brand, models) ->
                    models.forEach { model ->
                        options.add(
                            ConfigOptionEntity(
                                category = BranchPresets.OPT_MODEL,
                                itemGroup = "$cat|$brand",
                                optionValue = model
                            )
                        )
                    }
                }
            }

            // 3. Hardware presets (#14, #15)
            BranchPresets.cpuTypes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_TYPE, optionValue = it)) }
            BranchPresets.cpuSeriesList.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_SERIES, optionValue = it)) }
            BranchPresets.ramSizes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_RAM_SIZE, optionValue = it)) }
            BranchPresets.storageOptions.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_STORAGE, optionValue = it)) }
            BranchPresets.motherboardPresets.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MOTHERBOARD, optionValue = it)) }
            BranchPresets.caseNamePresets.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CASE_NAME, optionValue = it)) }
            BranchPresets.monitorSizes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MONITOR_SIZE, optionValue = it)) }
            BranchPresets.upsRatings.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_UPS_RATING, optionValue = it)) }

            // 4. Organizational Job Roles (#1)
            BranchPresets.commonJobRoles.forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_JOB_ROLE, itemGroup = "GENERAL", optionValue = it))
            }

            // 5. Network Racks (#23)
            BranchPresets.commonRacks.forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_RACK, itemGroup = "GENERAL", optionValue = it))
            }

            // 6. Maintenance & Transfers & Consumables quick-selects (#2)
            BranchPresets.repairTypes.forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_REPAIR_TYPE, itemGroup = "GENERAL", optionValue = it))
            }
            BranchPresets.repairVendors.forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_REPAIR_VENDOR, itemGroup = "GENERAL", optionValue = it))
            }
            BranchPresets.transferReasons.forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_TRANSFER_REASON, itemGroup = "GENERAL", optionValue = it))
            }
            BranchPresets.consumableCategories.forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_CONSUMABLE_CAT, itemGroup = "GENERAL", optionValue = it))
            }
            BranchPresets.consumableUnits.forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_CONSUMABLE_UNIT, itemGroup = "GENERAL", optionValue = it))
            }

            return options
        }

        /**
         * Seeds all default quick-select options on fresh install or full reset.
         */
        suspend fun seedReusableHardwareOptions(db: AppDatabase) {
            db.configOptionDao().insertOptions(buildDefaultConfigOptions())
        }

        /**
         * Ensures existing v4->v5 upgraded installs receive the new unified preset categories
         * (BRAND, MODEL, HARDWARE incl. Celeron/Motherboard/CaseName, JOB_ROLE, RACK, etc.)
         * without deleting any user-added presets.
         */
        suspend fun ensureUnifiedPresetCategoriesSeeded(db: AppDatabase) {
            val existing = db.configOptionDao().getAllOptionsOnce()
            val existingCategories = existing.map { it.category }.toSet()
            val defaults = buildDefaultConfigOptions()
            val missing = defaults.filter { it.category !in existingCategories }
            if (missing.isNotEmpty()) {
                db.configOptionDao().insertOptions(missing)
            }
            // Also ensure Celeron exists in CPU_TYPE if user hasn't customized away from v4
            val existingHwGroups = existing.filter { it.category == BranchPresets.OPT_HARDWARE }.map { it.itemGroup }.toSet()
            val missingHw = defaults.filter {
                it.category == BranchPresets.OPT_HARDWARE && it.itemGroup !in existingHwGroups
            }
            if (missingHw.isNotEmpty()) {
                db.configOptionDao().insertOptions(missingHw)
            }
        }
    }
}
