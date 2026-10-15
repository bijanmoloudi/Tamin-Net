package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.*
import com.example.data.local.entities.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        EmployeeEntity::class,
        LocationEntity::class,
        AssetEntity::class,
        AssetTransferLogEntity::class,
        MaintenanceTicketEntity::class,
        NetworkNodeEntity::class,
        ConfigOptionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun employeeDao(): EmployeeDao
    abstract fun locationDao(): LocationDao
    abstract fun assetDao(): AssetDao
    abstract fun transferDao(): AssetTransferDao
    abstract fun maintenanceDao(): MaintenanceTicketDao
    abstract fun networkNodeDao(): NetworkNodeDao
    abstract fun configOptionDao(): ConfigOptionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nettamin_commercial.db"
                )
                    .addCallback(DatabaseCallback())
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedCommercialInitialData(database)
                    }
                }
            }
        }

        suspend fun seedCommercialInitialData(database: AppDatabase) {
            // 1. Seed Predefined Organizational Locations
            val defaultLocations = listOf(
                LocationEntity(name = "ریاست", floor = "طبقه دوم", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "معاونت", floor = "طبقه دوم", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "فناوری اطلاعات", floor = "طبقه اول", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "اتاق سرور", floor = "منفی یک", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "اتاق برق", floor = "منفی یک", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "مالی", floor = "طبقه اول", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "حسابداری", floor = "طبقه اول", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "اداری", floor = "طبقه همکف", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "وصول حق بیمه", floor = "طبقه همکف", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "هیئت تشخیص مطالبات", floor = "طبقه دوم", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "مستمری", floor = "طبقه همکف", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "فنی بیمه شدگان", floor = "طبقه اول", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "اجرائیات", floor = "طبقه اول", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "بازرسی", floor = "طبقه همکف", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "نامنویسی", floor = "طبقه همکف", building = "ساختمان مرکزی", isDefault = true),
                LocationEntity(name = "انبار خدمات", floor = "منفی یک", building = "ساختمان مرکزی", isStorage = true, isDefault = true),
                LocationEntity(name = "انبار راکد", floor = "منفی یک", building = "ساختمان مرکزی", isStorage = true, isDefault = true)
            )
            database.locationDao().insertLocations(defaultLocations)

            // 2. Seed Predefined Configuration Options
            val configList = listOf(
                // Monitor Brands
                ConfigOptionEntity(category = "BRAND", itemGroup = "MONITOR", optionValue = "سامسونگ"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "MONITOR", optionValue = "ال جی"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "MONITOR", optionValue = "MSI"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "MONITOR", optionValue = "Univo"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "MONITOR", optionValue = "X.Vision"),
                // Monitor Sizes
                ConfigOptionEntity(category = "MONITOR_SIZE", itemGroup = "MONITOR", optionValue = "17 اینچ"),
                ConfigOptionEntity(category = "MONITOR_SIZE", itemGroup = "MONITOR", optionValue = "19 اینچ"),
                ConfigOptionEntity(category = "MONITOR_SIZE", itemGroup = "MONITOR", optionValue = "20 اینچ"),
                ConfigOptionEntity(category = "MONITOR_SIZE", itemGroup = "MONITOR", optionValue = "22 اینچ"),
                ConfigOptionEntity(category = "MONITOR_SIZE", itemGroup = "MONITOR", optionValue = "24 اینچ"),

                // Mini PC Brands
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_MINI", optionValue = "Master Tech"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_MINI", optionValue = "Univo"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_MINI", optionValue = "ThinAva"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_MINI", optionValue = "Htaron"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_MINI", optionValue = "SimAva"),

                // Case Brands
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_CASE", optionValue = "Master Tech"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_CASE", optionValue = "Green"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_CASE", optionValue = "HP"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "COMPUTER_CASE", optionValue = "Lenovo"),

                // CPU Types
                ConfigOptionEntity(category = "CPU_TYPE", itemGroup = "COMPUTER_CASE", optionValue = "Pentium"),
                ConfigOptionEntity(category = "CPU_TYPE", itemGroup = "COMPUTER_CASE", optionValue = "Celeron"),
                ConfigOptionEntity(category = "CPU_TYPE", itemGroup = "COMPUTER_CASE", optionValue = "Core i3"),
                ConfigOptionEntity(category = "CPU_TYPE", itemGroup = "COMPUTER_CASE", optionValue = "Core i5"),
                ConfigOptionEntity(category = "CPU_TYPE", itemGroup = "COMPUTER_CASE", optionValue = "Core i7"),

                // CPU Series
                ConfigOptionEntity(category = "CPU_SERIES", itemGroup = "COMPUTER_CASE", optionValue = "G6400"),
                ConfigOptionEntity(category = "CPU_SERIES", itemGroup = "COMPUTER_CASE", optionValue = "G5905"),
                ConfigOptionEntity(category = "CPU_SERIES", itemGroup = "COMPUTER_CASE", optionValue = "10100"),
                ConfigOptionEntity(category = "CPU_SERIES", itemGroup = "COMPUTER_CASE", optionValue = "10400"),
                ConfigOptionEntity(category = "CPU_SERIES", itemGroup = "COMPUTER_CASE", optionValue = "12100"),
                ConfigOptionEntity(category = "CPU_SERIES", itemGroup = "COMPUTER_CASE", optionValue = "12400"),
                ConfigOptionEntity(category = "CPU_SERIES", itemGroup = "COMPUTER_CASE", optionValue = "13400"),

                // RAM Sizes
                ConfigOptionEntity(category = "RAM_SIZE", itemGroup = "COMPUTER_CASE", optionValue = "4 گیگابایت"),
                ConfigOptionEntity(category = "RAM_SIZE", itemGroup = "COMPUTER_CASE", optionValue = "8 گیگابایت"),
                ConfigOptionEntity(category = "RAM_SIZE", itemGroup = "COMPUTER_CASE", optionValue = "16 گیگابایت"),
                ConfigOptionEntity(category = "RAM_SIZE", itemGroup = "COMPUTER_CASE", optionValue = "32 گیگابایت"),

                // Printer Brands
                ConfigOptionEntity(category = "BRAND", itemGroup = "PRINTER", optionValue = "HP"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "PRINTER", optionValue = "Gplus"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "PRINTER", optionValue = "G&B"),

                // Printer Models
                ConfigOptionEntity(category = "MODEL", itemGroup = "PRINTER", optionValue = "2014"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PRINTER", optionValue = "2015d"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PRINTER", optionValue = "2035d"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PRINTER", optionValue = "2055d"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PRINTER", optionValue = "400dn"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PRINTER", optionValue = "402dn"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PRINTER", optionValue = "501dn"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PRINTER", optionValue = "1402dn"),

                // Scanner Brands & Models
                ConfigOptionEntity(category = "BRAND", itemGroup = "SCANNER", optionValue = "Kodak"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "SCANNER", optionValue = "Avision"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "SCANNER", optionValue = "i2600"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "SCANNER", optionValue = "AV186+"),

                // Phone Brands & Models
                ConfigOptionEntity(category = "BRAND", itemGroup = "PHONE", optionValue = "Yealink"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "PHONE", optionValue = "Fanvil"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PHONE", optionValue = "T21P E2"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PHONE", optionValue = "T27G"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PHONE", optionValue = "X3SP"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "PHONE", optionValue = "X4U"),

                // Tablet Brands & Models
                ConfigOptionEntity(category = "BRAND", itemGroup = "TABLET", optionValue = "Samsung"),
                ConfigOptionEntity(category = "BRAND", itemGroup = "TABLET", optionValue = "Lenovo"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "TABLET", optionValue = "Galaxy Tab A8"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "TABLET", optionValue = "Galaxy Tab S6 Lite"),
                ConfigOptionEntity(category = "MODEL", itemGroup = "TABLET", optionValue = "Tab M10 HD")
            )
            database.configOptionDao().insertOptions(configList)

            // NO FAKE EMPLOYEES
            // NO FAKE ASSETS
            // NO FAKE TRANSFERS
            // NO FAKE TICKETS

            // 3. Seed Clean Network Nodes for Patch Panels A to F (ports 1 to 24)
            // All initialized to idle state without mock devices or fake IPs
            val panels = listOf("A", "B", "C", "D", "E", "F")
            val nodes = mutableListOf<NetworkNodeEntity>()

            for (panel in panels) {
                for (port in 1..24) {
                    val portStr = String.format("%02d", port)
                    val nodeCode = "$panel$portStr"

                    nodes.add(
                        NetworkNodeEntity(
                            patchPanel = panel,
                            portNumber = port,
                            nodeCode = nodeCode,
                            status = "idle",
                            connectedAssetId = null,
                            connectedDeviceTitle = "بدون تجهیز",
                            ipAddress = "---",
                            locationOrUser = "پورت آزاد آماده بهره‌برداری",
                            rackLocation = "رک اصلی طبقه همکف"
                        )
                    )
                }
            }
            database.networkNodeDao().insertNodes(nodes)
        }
    }
}
