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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
    version = 8,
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

        private val seedMutex = Mutex()

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assets ADD COLUMN motherboard TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assets ADD COLUMN caseName TEXT NOT NULL DEFAULT ''")
            }
        }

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

        /**
         * Preserves all user data when upgrading from Room v6 to v7:
         * - Adds serial-tracking columns to `consumables` and `consumable_issues`
         * - Deduplicates `config_options` and adds a UNIQUE composite index to prevent future duplicates
         * - Cleans obsolete presets (POS category, 27" monitor size, legacy unit/job-role defaults)
         * - Updates standard unit names ("امور فنی مستمری‌ها" -> "مستمری‌ها", "اجرائیات و مطالبات" -> "اجرائیات")
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Serial-tracked consumables columns
                db.execSQL("ALTER TABLE consumables ADD COLUMN serialNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consumables ADD COLUMN brand TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consumables ADD COLUMN model TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consumables ADD COLUMN connectionType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consumables ADD COLUMN status TEXT NOT NULL DEFAULT 'موجود در انبار'")
                db.execSQL("ALTER TABLE consumables ADD COLUMN currentEmployeeId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE consumables ADD COLUMN currentEmployeeName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consumables ADD COLUMN currentLocationName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consumables ADD COLUMN currentAssetCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consumables ADD COLUMN currentAssetTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumables_serialNumber` ON `consumables` (`serialNumber`)")

                // 2. Serial movement timeline columns on consumable_issues
                db.execSQL("ALTER TABLE consumable_issues ADD COLUMN serialNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consumable_issues ADD COLUMN actionType TEXT NOT NULL DEFAULT 'تحویل به همکار'")
                db.execSQL("ALTER TABLE consumable_issues ADD COLUMN fromEmployeeName TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_issues_serialNumber` ON `consumable_issues` (`serialNumber`)")

                // 3. Deduplicate config_options and enforce UNIQUE index
                db.execSQL(
                    """
                    DELETE FROM config_options
                    WHERE id NOT IN (
                        SELECT MIN(id) FROM config_options GROUP BY category, itemGroup, optionValue
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_config_options_category_itemGroup_optionValue` ON `config_options` (`category`, `itemGroup`, `optionValue`)"
                )

                // 4. Remove obsolete categories/sizes & refresh ordered defaults cleanly
                db.execSQL("DELETE FROM config_options WHERE itemGroup = 'پوز / نوبت‌دهی' OR itemGroup LIKE 'پوز / نوبت‌دهی|%'")
                db.execSQL("DELETE FROM config_options WHERE category = 'HARDWARE' AND itemGroup = 'MONITOR_SIZE' AND optionValue = '27\"'")
                db.execSQL("DELETE FROM config_options WHERE category = 'CONSUMABLE_CAT'")
                db.execSQL("DELETE FROM config_options WHERE category = 'CONSUMABLE_UNIT'")
                db.execSQL("DELETE FROM config_options WHERE category = 'JOB_ROLE'")
                db.execSQL("DELETE FROM config_options WHERE category = 'RACK'")
                db.execSQL("DELETE FROM config_options WHERE category = 'BRAND' AND itemGroup IN ('چاپگر', 'مانیتور')")
                db.execSQL("DELETE FROM config_options WHERE category = 'MODEL' AND itemGroup IN ('چاپگر|HP', 'چاپگر|G&B', 'چاپگر|Gplus')")

                // 5. Standard location renames for upgraded branches
                db.execSQL("UPDATE locations SET name = 'مستمری‌ها' WHERE name = 'امور فنی مستمری‌ها'")
                db.execSQL("UPDATE locations SET name = 'اجرائیات' WHERE name = 'اجرائیات و مطالبات'")
            }
        }

        /**
         * Preserves all user data when upgrading from Room v7 to v8:
         * - Adds optional secondarySubnetPrefix on branches for merged branches
         * - Adds optional secondaryIpAddress on assets and network_nodes for Windows dual static IP
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE branches ADD COLUMN secondarySubnetPrefix TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE assets ADD COLUMN secondaryIpAddress TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE network_nodes ADD COLUMN secondaryIpAddress TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nettamin_commercial_v4.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(object : Callback() {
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
         * Builds the full, strictly deduplicated list of reusable quick-select lookup presets.
         */
        fun buildDefaultConfigOptions(): List<ConfigOptionEntity> {
            val options = mutableListOf<ConfigOptionEntity>()

            // 1. Brands per asset category (ordered by priority)
            BranchPresets.assetCategories.forEach { cat ->
                BranchPresets.brandsForCategory(cat).distinct().forEach { brand ->
                    options.add(ConfigOptionEntity(category = BranchPresets.OPT_BRAND, itemGroup = cat, optionValue = brand))
                }
            }

            // 2. Brand-specific models per (assetCategory|brand)
            BranchPresets.defaultBrandModels.forEach { (cat, brandMap) ->
                brandMap.forEach { (brand, models) ->
                    models.distinct().forEach { model ->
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

            // 3. Hardware presets
            BranchPresets.cpuTypes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_TYPE, optionValue = it)) }
            BranchPresets.cpuSeriesList.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_SERIES, optionValue = it)) }
            BranchPresets.ramSizes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_RAM_SIZE, optionValue = it)) }
            BranchPresets.storageOptions.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_STORAGE, optionValue = it)) }
            BranchPresets.motherboardPresets.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MOTHERBOARD, optionValue = it)) }
            BranchPresets.caseNamePresets.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CASE_NAME, optionValue = it)) }
            BranchPresets.monitorSizes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MONITOR_SIZE, optionValue = it)) }
            BranchPresets.upsRatings.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_UPS_RATING, optionValue = it)) }

            // 4. Organizational Job Roles
            BranchPresets.commonJobRoles.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_JOB_ROLE, itemGroup = "GENERAL", optionValue = it))
            }

            // 5. Network Racks
            BranchPresets.commonRacks.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_RACK, itemGroup = "GENERAL", optionValue = it))
            }

            // 6. Maintenance & Transfers & Consumables quick-selects
            BranchPresets.repairTypes.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_REPAIR_TYPE, itemGroup = "GENERAL", optionValue = it))
            }
            BranchPresets.repairVendors.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_REPAIR_VENDOR, itemGroup = "GENERAL", optionValue = it))
            }
            BranchPresets.transferReasons.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_TRANSFER_REASON, itemGroup = "GENERAL", optionValue = it))
            }
            BranchPresets.consumableCategories.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_CONSUMABLE_CAT, itemGroup = "GENERAL", optionValue = it))
            }
            BranchPresets.consumableUnits.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_CONSUMABLE_UNIT, itemGroup = "GENERAL", optionValue = it))
            }

            return options.distinctBy { "${it.category}|${it.itemGroup}|${it.optionValue}" }
        }

        /**
         * Seeds all default quick-select options on fresh install or full reset (serialized by Mutex).
         */
        suspend fun seedReusableHardwareOptions(db: AppDatabase) {
            seedMutex.withLock {
                db.configOptionDao().insertOptions(buildDefaultConfigOptions())
            }
        }

        /**
         * Serialized via Mutex so concurrent open/create calls can NEVER produce duplicate presets.
         * Also backfills any newly added preset groups after DB migrations without overwriting user edits.
         */
        suspend fun ensureUnifiedPresetCategoriesSeeded(db: AppDatabase) {
            seedMutex.withLock {
                val existing = db.configOptionDao().getAllOptionsOnce()
                val defaults = buildDefaultConfigOptions()

                if (existing.isEmpty()) {
                    db.configOptionDao().insertOptions(defaults)
                    return@withLock
                }

                // Backfill any category or itemGroup that is completely missing (e.g. after migrations)
                // and backfill newly added Network Equipment brands/models via IGNORE conflict strategy
                val existingGroups = existing.map { it.category to it.itemGroup }.toSet()
                val existingKeys = existing.map { "${it.category}|${it.itemGroup}|${it.optionValue.trim().lowercase()}" }.toSet()
                val missing = defaults.filter { opt ->
                    val groupMissing = (opt.category to opt.itemGroup) !in existingGroups
                    val networkNewOption = (opt.category == BranchPresets.OPT_BRAND && opt.itemGroup == "تجهیزات شبکه") ||
                        (opt.category == BranchPresets.OPT_MODEL && opt.itemGroup.startsWith("تجهیزات شبکه|"))
                    val key = "${opt.category}|${opt.itemGroup}|${opt.optionValue.trim().lowercase()}"
                    groupMissing || (networkNewOption && key !in existingKeys)
                }
                if (missing.isNotEmpty()) {
                    db.configOptionDao().insertOptions(missing)
                }
            }
        }
    }
}
