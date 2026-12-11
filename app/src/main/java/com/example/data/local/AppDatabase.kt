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
    version = 14,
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

        /**
         * Preserves all user data when upgrading from Room v8 to v9:
         * - Normalizes config_options itemGroup ('GENERAL'/'عمومی'/'' -> 'ALL', 'X|Y' -> 'X | Y')
         * - Removes 'Other' from BRAND presets
         * - Unifies consumable status ('مصرف‌شده / اسقاط' -> 'خراب / اسقاط')
         * - Unifies maintenance ticket repairLocation ('در شعبه'/'' -> 'درون‌سازمانی', 'ارسال به بیرون' -> 'برون‌سپاری')
         *   and ticket status ('ارسال به بیرون' -> 'در حال تعمیر')
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                normalizeLegacyRecords(db)
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assets ADD COLUMN hasAssetTag INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assets ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE assets SET updatedAt = MAX(assignedDate, COALESCE(lastMaintenanceDate, 0))")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add optional manual Hostname column to assets and network_nodes
                db.execSQL("ALTER TABLE assets ADD COLUMN hostName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE network_nodes ADD COLUMN hostName TEXT NOT NULL DEFAULT ''")

                // 2. Unify job role category 'اداری و پشتیبانی' / 'اداری' -> 'اداری و دبیرخانه' safely
                db.execSQL(
                    """
                    UPDATE OR IGNORE config_options
                    SET itemGroup = 'اداری و دبیرخانه'
                    WHERE category = 'JOB_ROLE' AND itemGroup IN ('اداری و پشتیبانی', 'اداری')
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM config_options
                    WHERE category = 'JOB_ROLE' AND itemGroup IN ('اداری و پشتیبانی', 'اداری')
                    """.trimIndent()
                )

                // 3. Ensure default Pension unit roles exist without touching user's custom roles
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue)
                    VALUES ('JOB_ROLE', 'مستمری ها', 'مسئول واحد مستمری')
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue)
                    VALUES ('JOB_ROLE', 'مستمری ها', 'کارشناس مستمری')
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1) Assets: ipMode (hostName already added in MIGRATION_11_12)
                db.execSQL("ALTER TABLE assets ADD COLUMN ipMode TEXT NOT NULL DEFAULT 'STATIC'")
                db.execSQL(
                    """
                    UPDATE assets SET ipMode = 'DHCP'
                    WHERE UPPER(TRIM(COALESCE(ipAddress, ''))) = 'DHCP'
                       OR UPPER(TRIM(COALESCE(ipAddress, ''))) LIKE 'DHCP:%'
                       OR ((category IN ('تلفن VoIP', 'تلفن') AND (computerType = '' OR computerType = 'VoIP'))
                           AND TRIM(COALESCE(ipAddress, '')) = '')
                    """.trimIndent()
                )

                // 2) Locations: locationType
                db.execSQL("ALTER TABLE locations ADD COLUMN locationType TEXT NOT NULL DEFAULT 'personnel'")
                db.execSQL("UPDATE locations SET locationType = 'storage' WHERE isStorage = 1")
                db.execSQL(
                    """
                    UPDATE locations SET locationType = 'technical'
                    WHERE isStorage = 0 AND (name LIKE '%اتاق سرور%' OR name LIKE '%اتاق برق%' OR name LIKE '%اتاق فنی%' OR name LIKE '%اتاق رک%')
                    """.trimIndent()
                )

                // 3) NetworkNodes: VoIP Pass-Through secondary slot
                db.execSQL("ALTER TABLE network_nodes ADD COLUMN secondaryConnectedAssetId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE network_nodes ADD COLUMN secondaryConnectedDeviceTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE network_nodes ADD COLUMN secondaryAssetIpAddress TEXT NOT NULL DEFAULT ''")

                // 4) Migrate legacy categories & subtypes to v1.6 11-category standard
                db.execSQL("UPDATE assets SET category = 'تلفن', computerType = 'VoIP' WHERE category = 'تلفن VoIP'")
                db.execSQL("UPDATE assets SET category = 'تلفن', computerType = 'آنالوگ باسیم' WHERE category IN ('تلفن آنالوگ', 'تلفن آنالوگ (رومیزی)')")
                db.execSQL("UPDATE assets SET category = 'کامپیوتر', computerType = 'لپ‌تاپ' WHERE category = 'تبلت و لپ‌تاپ' AND computerType LIKE '%لپ%'")
                db.execSQL("UPDATE assets SET category = 'موبایل و تبلت' WHERE category = 'تبلت و لپ‌تاپ'")
                db.execSQL("UPDATE assets SET category = 'ذخیره‌ساز' WHERE category = 'ذخیره‌سازی و درایو اکسترنال'")
                db.execSQL("UPDATE assets SET category = 'ذخیره‌ساز', computerType = 'NAS' WHERE category = 'تجهیزات شبکه' AND (computerType LIKE '%NAS%' OR computerType LIKE '%ذخیره‌ساز%')")
                db.execSQL("UPDATE assets SET category = 'نظارتی' WHERE category = 'صوتی، تصویری و نظارتی'")
                db.execSQL("UPDATE assets SET category = 'یو‌پی‌اس' WHERE category IN ('UPS', 'یوپی‌اس')")
                // 'سرور' belongs exclusively under 'کامپیوتر' (removed from 'تجهیزات شبکه')
                db.execSQL("UPDATE assets SET category = 'کامپیوتر' WHERE category = 'تجهیزات شبکه' AND computerType = 'سرور'")
                db.execSQL("UPDATE assets SET computerType = 'VoIP Gateway' WHERE category = 'تجهیزات شبکه' AND computerType LIKE '%Gateway%'")
                db.execSQL("UPDATE assets SET computerType = 'KVM Switch' WHERE category = 'تجهیزات شبکه' AND computerType LIKE '%KVM%'")
                db.execSQL("UPDATE assets SET computerType = 'لیبل و فیش‌پرینتر' WHERE category = 'چاپگر' AND computerType = 'لیبل/فیش‌پرینتر'")
                db.execSQL("UPDATE assets SET computerType = 'پاسپورت و کارت' WHERE category = 'اسکنر' AND computerType = 'پاسپورت/کارت'")

                // 5) Merge SERVER_* hardware presets into unified hardware groups
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'CPU_TYPE' WHERE category = 'HARDWARE' AND itemGroup = 'SERVER_CPU_TYPE'")
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'CPU_SERIES' WHERE category = 'HARDWARE' AND itemGroup = 'SERVER_CPU_SERIES'")
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'RAM_SIZE' WHERE category = 'HARDWARE' AND itemGroup = 'SERVER_RAM_SIZE'")
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'STORAGE' WHERE category = 'HARDWARE' AND itemGroup = 'SERVER_STORAGE'")
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'MOTHERBOARD' WHERE category = 'HARDWARE' AND itemGroup = 'SERVER_MOTHERBOARD'")
                db.execSQL("DELETE FROM config_options WHERE category = 'HARDWARE' AND itemGroup IN ('SERVER_CPU_TYPE', 'SERVER_CPU_SERIES', 'SERVER_RAM_SIZE', 'SERVER_STORAGE', 'SERVER_MOTHERBOARD')")

                // 6) Clean up deprecated network-server brand/subtype options & migrate brand groups
                db.execSQL("DELETE FROM config_options WHERE category = 'ASSET_SUBTYPE' AND itemGroup = 'تجهیزات شبکه' AND optionValue = 'سرور'")
                db.execSQL("DELETE FROM config_options WHERE category = 'BRAND' AND itemGroup = 'تجهیزات شبکه | سرور'")
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'تلفن | VoIP' WHERE category = 'BRAND' AND itemGroup = 'تلفن VoIP'")
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'یو‌پی‌اس' WHERE category = 'BRAND' AND itemGroup = 'UPS'")
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'تجهیزات شبکه | VoIP Gateway' WHERE category = 'BRAND' AND itemGroup = 'تجهیزات شبکه | ویپ Gateway'")
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'تجهیزات شبکه | KVM Switch' WHERE category = 'BRAND' AND itemGroup = 'تجهیزات شبکه | KVM سوییچ'")
                db.execSQL("DELETE FROM config_options WHERE category = 'BRAND' AND itemGroup IN ('تلفن VoIP', 'UPS', 'تبلت و لپ‌تاپ', 'سایر', 'تجهیزات شبکه | ویپ Gateway', 'تجهیزات شبکه | KVM سوییچ')")

                // 7) Job roles: unify 'اداری و پشتیبانی' -> 'اداری و دبیرخانه' & ensure pension roles
                db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'اداری و دبیرخانه' WHERE category = 'JOB_ROLE' AND itemGroup IN ('اداری و پشتیبانی', 'اداری')")
                db.execSQL("DELETE FROM config_options WHERE category = 'JOB_ROLE' AND itemGroup IN ('اداری و پشتیبانی', 'اداری')")
                db.execSQL("INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue) VALUES ('JOB_ROLE', 'مستمری ها', 'مسئول واحد مستمری')")
                db.execSQL("INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue) VALUES ('JOB_ROLE', 'مستمری ها', 'کارشناس مستمری')")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ensureSecondaryBranchCodeColumn(db)
                migrateNetworkEquipmentCategoryToNetwork(db)
            }
        }

        private fun ensureSecondaryBranchCodeColumn(db: SupportSQLiteDatabase) {
            var hasColumn = false
            db.query("PRAGMA table_info(branches)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx) == "secondaryBranchCode") {
                        hasColumn = true
                        break
                    }
                }
            }
            if (!hasColumn) {
                db.execSQL("ALTER TABLE branches ADD COLUMN secondaryBranchCode TEXT NOT NULL DEFAULT ''")
            }
        }

        private fun migrateNetworkEquipmentCategoryToNetwork(db: SupportSQLiteDatabase) {
            db.execSQL("UPDATE assets SET category = 'شبکه' WHERE category = 'تجهیزات شبکه'")
            db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'شبکه' WHERE category = 'ASSET_SUBTYPE' AND itemGroup = 'تجهیزات شبکه'")
            db.execSQL("DELETE FROM config_options WHERE category = 'ASSET_SUBTYPE' AND itemGroup = 'تجهیزات شبکه'")
            db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = 'شبکه' WHERE category = 'BRAND' AND itemGroup = 'تجهیزات شبکه'")
            db.execSQL("DELETE FROM config_options WHERE category = 'BRAND' AND itemGroup = 'تجهیزات شبکه'")
            db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = REPLACE(itemGroup, 'تجهیزات شبکه | ', 'شبکه | ') WHERE category = 'BRAND' AND itemGroup LIKE 'تجهیزات شبکه | %'")
            db.execSQL("DELETE FROM config_options WHERE category = 'BRAND' AND itemGroup LIKE 'تجهیزات شبکه | %'")
            db.execSQL("UPDATE OR IGNORE config_options SET itemGroup = REPLACE(itemGroup, 'تجهیزات شبکه | ', 'شبکه | ') WHERE category = 'MODEL' AND itemGroup LIKE 'تجهیزات شبکه | %'")
            db.execSQL("DELETE FROM config_options WHERE category = 'MODEL' AND itemGroup LIKE 'تجهیزات شبکه | %'")
        }

        private fun normalizeLegacyRecords(db: SupportSQLiteDatabase) {
            // 1. Normalize global config_options itemGroup -> 'ALL' without violating UNIQUE index
            db.execSQL(
                """
                UPDATE OR IGNORE config_options
                SET itemGroup = 'ALL'
                WHERE category IN ('JOB_ROLE', 'RACK', 'REPAIR_TYPE', 'REPAIR_VENDOR', 'TRANSFER_REASON', 'CONSUMABLE_CAT', 'CONSUMABLE_UNIT')
                  AND (itemGroup IN ('GENERAL', 'عمومی', '') OR TRIM(itemGroup) = '')
                """.trimIndent()
            )
            db.execSQL(
                """
                DELETE FROM config_options
                WHERE category IN ('JOB_ROLE', 'RACK', 'REPAIR_TYPE', 'REPAIR_VENDOR', 'TRANSFER_REASON', 'CONSUMABLE_CAT', 'CONSUMABLE_UNIT')
                  AND itemGroup IN ('GENERAL', 'عمومی', '')
                """.trimIndent()
            )

            // 2. Remove 'Other' from BRAND presets
            db.execSQL("DELETE FROM config_options WHERE category = 'BRAND' AND LOWER(TRIM(optionValue)) = 'other'")

            // 3. Normalize OPT_MODEL itemGroup from 'Cat|Brand' to 'Cat | Brand' safely
            db.execSQL(
                """
                UPDATE OR IGNORE config_options
                SET itemGroup = REPLACE(itemGroup, '|', ' | ')
                WHERE category = 'MODEL'
                  AND itemGroup LIKE '%|%'
                  AND itemGroup NOT LIKE '% | %'
                """.trimIndent()
            )
            db.execSQL(
                """
                DELETE FROM config_options
                WHERE category = 'MODEL'
                  AND itemGroup LIKE '%|%'
                  AND itemGroup NOT LIKE '% | %'
                """.trimIndent()
            )

            // 4. Unify consumable statuses
            db.execSQL("UPDATE consumables SET status = 'خراب / اسقاط' WHERE status = 'مصرف‌شده / اسقاط'")

            // 5. Unify maintenance ticket repairLocation and statuses
            db.execSQL("UPDATE maintenance_tickets SET repairLocation = 'درون‌سازمانی' WHERE repairLocation IN ('در شعبه', '')")
            db.execSQL("UPDATE maintenance_tickets SET repairLocation = 'برون‌سپاری' WHERE repairLocation = 'ارسال به بیرون'")
            db.execSQL("UPDATE maintenance_tickets SET status = 'در حال تعمیر' WHERE status = 'ارسال به بیرون'")
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nettamin_commercial_v4.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)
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
         * Builds the full, strictly deduplicated list of reusable quick-select lookup presets
         * aligned 100% with desktop (database.ts).
         */
        fun buildDefaultConfigOptions(): List<ConfigOptionEntity> {
            val options = mutableListOf<ConfigOptionEntity>()

            // 0. Standard asset subtypes per category (11-category standard)
            BranchPresets.assetCategories.forEach { cat ->
                BranchPresets.subTypesForCategory(cat).distinct().forEach { sub ->
                    options.add(ConfigOptionEntity(category = BranchPresets.OPT_ASSET_SUBTYPE, itemGroup = cat, optionValue = sub))
                }
            }

            // 1. Brands per asset category (excluding "Other")
            BranchPresets.assetCategories.forEach { cat ->
                BranchPresets.brandsForCategory(cat)
                    .filter { !it.equals("Other", ignoreCase = true) }
                    .distinct()
                    .forEach { brand ->
                        options.add(ConfigOptionEntity(category = BranchPresets.OPT_BRAND, itemGroup = cat, optionValue = brand))
                    }
            }

            // 1b. Subtype-specific brands (Computer, Phone, Storage, Surveillance, Network Equipment)
            listOf("سرور", "کیس", "مینی‌کیس", "آل‌این‌وان", "لپ‌تاپ").forEach { sub ->
                BranchPresets.brandsForCategory("کامپیوتر", sub)
                    .filter { !it.equals("Other", ignoreCase = true) }
                    .distinct()
                    .forEach { brand ->
                        options.add(ConfigOptionEntity(category = BranchPresets.OPT_BRAND, itemGroup = "کامپیوتر | $sub", optionValue = brand))
                    }
            }
            listOf("تلفن", "ذخیره‌ساز", "نظارتی", "شبکه").forEach { cat ->
                BranchPresets.subTypesForCategory(cat).forEach { sub ->
                    BranchPresets.brandsForCategory(cat, sub)
                        .filter { !it.equals("Other", ignoreCase = true) }
                        .distinct()
                        .forEach { brand ->
                            options.add(ConfigOptionEntity(category = BranchPresets.OPT_BRAND, itemGroup = "$cat | $sub", optionValue = brand))
                        }
                }
            }

            // 1c. Peripheral brands for Mouse & Keyboard
            listOf("ماوس", "کیبورد").forEach { cat ->
                BranchPresets.peripheralBrands
                    .filter { !it.equals("Other", ignoreCase = true) }
                    .distinct()
                    .forEach { brand ->
                        options.add(ConfigOptionEntity(category = BranchPresets.OPT_BRAND, itemGroup = cat, optionValue = brand))
                    }
            }

            // 2. Brand-specific models per "$cat | $brand" (spaced pipe — desktop parity)
            BranchPresets.defaultBrandModels.forEach { (cat, brandMap) ->
                brandMap.forEach { (brand, models) ->
                    models.distinct().forEach { model ->
                        options.add(
                            ConfigOptionEntity(
                                category = BranchPresets.OPT_MODEL,
                                itemGroup = "$cat | $brand",
                                optionValue = model
                            )
                        )
                    }
                }
            }

            // 2b. Network, NAS & Server subtype-scoped models per "$subType | $brand"
            BranchPresets.networkSubTypeBrandModels.forEach { (subType, brandMap) ->
                brandMap.forEach { (brand, models) ->
                    models.distinct().forEach { model ->
                        options.add(
                            ConfigOptionEntity(
                                category = BranchPresets.OPT_MODEL,
                                itemGroup = "$subType | $brand",
                                optionValue = model
                            )
                        )
                    }
                }
            }

            // 2c. Cartridge models (exact 13 v1.6 models)
            BranchPresets.defaultCartridgeModels.distinct().forEach { model ->
                options.add(
                    ConfigOptionEntity(
                        category = BranchPresets.OPT_MODEL,
                        itemGroup = "کارتریج",
                        optionValue = model
                    )
                )
            }

            // 3. Unified Hardware presets (Client + Server merged, plus TV_SIZE & EXTERNAL_CAPACITY)
            BranchPresets.cpuTypes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_TYPE, optionValue = it)) }
            BranchPresets.cpuSeriesList.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CPU_SERIES, optionValue = it)) }
            BranchPresets.ramSizes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_RAM_SIZE, optionValue = it)) }
            BranchPresets.storageOptions.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_STORAGE, optionValue = it)) }
            BranchPresets.motherboardPresets.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MOTHERBOARD, optionValue = it)) }
            BranchPresets.caseNamePresets.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_CASE_NAME, optionValue = it)) }
            BranchPresets.monitorSizes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_MONITOR_SIZE, optionValue = it)) }
            BranchPresets.tvSizes.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_TV_SIZE, optionValue = it)) }
            BranchPresets.externalCapacities.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_EXTERNAL_CAPACITY, optionValue = it)) }
            BranchPresets.upsRatings.forEach { options.add(ConfigOptionEntity(category = BranchPresets.OPT_HARDWARE, itemGroup = BranchPresets.HW_UPS_RATING, optionValue = it)) }

            // 4. Organizational Job Roles with official category in itemGroup
            BranchPresets.jobRoleGroups.forEach { (groupName, roles) ->
                roles.distinct().forEach { role ->
                    options.add(ConfigOptionEntity(category = BranchPresets.OPT_JOB_ROLE, itemGroup = groupName, optionValue = role))
                }
            }

            // 5. Network Racks (exact 4 standard racks)
            BranchPresets.commonRacks.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_RACK, itemGroup = "ALL", optionValue = it))
            }

            // 6. Maintenance & Transfers & Consumables quick-selects (ALL)
            BranchPresets.repairTypes.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_REPAIR_TYPE, itemGroup = "ALL", optionValue = it))
            }
            BranchPresets.repairVendors.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_REPAIR_VENDOR, itemGroup = "ALL", optionValue = it))
            }
            BranchPresets.transferReasons.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_TRANSFER_REASON, itemGroup = "ALL", optionValue = it))
            }
            BranchPresets.consumableCategories.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_CONSUMABLE_CAT, itemGroup = "ALL", optionValue = it))
            }
            BranchPresets.consumableUnits.distinct().forEach {
                options.add(ConfigOptionEntity(category = BranchPresets.OPT_CONSUMABLE_UNIT, itemGroup = "ALL", optionValue = it))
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
         * Serialized via Mutex so concurrent open/create/migration calls can NEVER collide or produce duplicates.
         */
        suspend fun runWithSeedLock(db: AppDatabase, afterSeed: suspend () -> Unit = {}) {
            seedMutex.withLock {
                ensureUnifiedPresetCategoriesSeededUnlocked(db)
                afterSeed()
            }
        }

        suspend fun ensureUnifiedPresetCategoriesSeeded(db: AppDatabase) {
            seedMutex.withLock {
                ensureUnifiedPresetCategoriesSeededUnlocked(db)
            }
        }

        private suspend fun ensureUnifiedPresetCategoriesSeededUnlocked(db: AppDatabase) {
            runCatching {
                val writableDb = db.openHelper.writableDatabase
                normalizeLegacyRecords(writableDb)
                ensureSecondaryBranchCodeColumn(writableDb)
                migrateNetworkEquipmentCategoryToNetwork(writableDb)
                writableDb.apply {
                    execSQL("DELETE FROM config_options WHERE category = 'ASSET_SUBTYPE' AND itemGroup = 'اسکنر' AND optionValue = 'پاسپورت و کارت'")
                    execSQL("DELETE FROM config_options WHERE category = 'BRAND' AND itemGroup = 'اسکنر | پاسپورت و کارت'")
                    execSQL("INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue) VALUES ('CONSUMABLE_CAT', 'ALL', 'کارتریج')")
                    execSQL("INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue) VALUES ('CONSUMABLE_CAT', 'ALL', 'ماوس')")
                    execSQL("INSERT OR IGNORE INTO config_options (category, itemGroup, optionValue) VALUES ('CONSUMABLE_CAT', 'ALL', 'کیبورد')")
                }
            }

            val existing = db.configOptionDao().getAllOptionsOnce()
            val defaults = buildDefaultConfigOptions()

            if (existing.isEmpty()) {
                db.configOptionDao().insertOptions(defaults)
                return
            }

            val existingGroups = existing.map { it.category to it.itemGroup }.toSet()
            val existingKeys = existing.map { "${it.category}|${it.itemGroup}|${it.optionValue.trim().lowercase()}" }.toSet()
            val existingJobRoles = existing
                .filter { it.category == BranchPresets.OPT_JOB_ROLE }
                .map { it.optionValue.trim().lowercase() }
                .toSet()

            val missing = defaults.filter { opt ->
                if (opt.category == BranchPresets.OPT_JOB_ROLE) {
                    // Never duplicate an existing job role that was stored under "ALL"
                    opt.optionValue.trim().lowercase() !in existingJobRoles
                } else {
                    val groupMissing = (opt.category to opt.itemGroup) !in existingGroups
                    val key = "${opt.category}|${opt.itemGroup}|${opt.optionValue.trim().lowercase()}"
                    groupMissing && key !in existingKeys
                }
            }
            if (missing.isNotEmpty()) {
                db.configOptionDao().insertOptions(missing)
            }
        }
    }
}
