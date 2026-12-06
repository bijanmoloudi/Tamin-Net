package com.example.utils

import com.example.data.local.entities.LocationEntity

/**
 * Standard, domain-authentic presets for Iranian Social Security Organization (سازمان تأمین اجتماعی) branches.
 */
object BranchPresets {

    const val DEFAULT_PROVINCE = "یزد"

    // ConfigOptionEntity category keys for unified presets management
    const val OPT_BRAND = "BRAND"
    const val OPT_MODEL = "MODEL"
    const val OPT_HARDWARE = "HARDWARE"
    const val OPT_JOB_ROLE = "JOB_ROLE"
    const val OPT_RACK = "RACK"
    const val OPT_REPAIR_TYPE = "REPAIR_TYPE"
    const val OPT_REPAIR_VENDOR = "REPAIR_VENDOR"
    const val OPT_TRANSFER_REASON = "TRANSFER_REASON"
    const val OPT_CONSUMABLE_CAT = "CONSUMABLE_CAT"
    const val OPT_CONSUMABLE_UNIT = "CONSUMABLE_UNIT"

    // Hardware itemGroup keys under OPT_HARDWARE
    const val HW_CPU_TYPE = "CPU_TYPE"
    const val HW_CPU_SERIES = "CPU_SERIES"
    const val HW_RAM_SIZE = "RAM_SIZE"
    const val HW_STORAGE = "STORAGE"
    const val HW_MOTHERBOARD = "MOTHERBOARD"
    const val HW_CASE_NAME = "CASE_NAME"
    const val HW_MONITOR_SIZE = "MONITOR_SIZE"
    const val HW_UPS_RATING = "UPS_RATING"

    val commonSubnets = listOf("172.31.", "172.16.", "10.10.", "192.168.1.")

    val assetCategories = listOf(
        "کامپیوتر",
        "مانیتور",
        "چاپگر",
        "اسکنر",
        "تلفن VoIP",
        "UPS",
        "تجهیزات شبکه",
        "تبلت و لپ‌تاپ",
        "سایر"
    )

    /**
     * Only Windows / compute equipment (PCs, Mini PCs, AIOs, Thin Clients, Laptops, Servers)
     * support a second static IP on the same network port when two branches are merged.
     * Printers, VoIP phones, scanners, UPS, switches, routers, modems, etc. use only the primary IP.
     */
    fun supportsDualIp(category: String, subType: String = ""): Boolean {
        return category == "کامپیوتر" ||
            category == "تبلت و لپ‌تاپ" ||
            (category == "تجهیزات شبکه" && subType == "سرور")
    }

    val assetStatuses = listOf(
        "فعال - تحویل",
        "موجود در انبار",
        "در انتظار تعمیر",
        "در حال تعمیر",
        "اسقاطی"
    )

    val commonFloors = listOf(
        "همکف", "طبقه اول", "طبقه دوم", "طبقه سوم", "طبقه چهارم", "منفی یک", "ساختمان الحاقی"
    )

    val commonBuildings = listOf("ساختمان مرکزی", "ساختمان الحاقی", "ساختمان بایگانی", "واحد کارگزاری")

    // Default network racks — strictly deduplicated
    val commonRacks = listOf(
        "رک سوئیچ‌ها",
        "رک شعبه اصلی",
        "رک شعبه ادغامی"
    )

    // 20 Standard organizational job roles in 9 groups aligned 100% with desktop (src/utils/jobRoles.ts)
    val jobRoleGroups: List<Pair<String, List<String>>> = listOf(
        "ریاست و معاونت" to listOf("رئیس شعبه", "معاون شعبه"),
        "فناوری اطلاعات" to listOf("مسئول واحد فناوری اطلاعات", "کارشناس فناوری اطلاعات"),
        "اداری" to listOf("مسئول واحد اداری", "کارشناس اداری"),
        "مالی" to listOf("مسئول واحد مالی", "کارشناس مالی"),
        "اجرائیات و مطالبات" to listOf("مسئول واحد اجرائیات", "کارشناس اجرائیات", "مسئول مطالبات"),
        "وصول حق بیمه" to listOf("مسئول واحد وصول حق بیمه", "کارشناس وصول حق بیمه"),
        "فنی بیمه‌شدگان و تعهدات" to listOf("مسئول واحد فنی بیمه‌شدگان", "کارشناس فنی بیمه‌شدگان", "مسئول تعهدات بیمه‌ای"),
        "نام‌نویسی" to listOf("مسئول واحد نام‌نویسی", "کارشناس نام‌نویسی"),
        "بازرسی" to listOf("مسئول واحد بازرسی", "کارشناس بازرسی")
    )

    val commonJobRoles: List<String> = jobRoleGroups.flatMap { it.second }

    // Hardware specs
    val cpuTypes = listOf("Celeron", "Pentium", "Core i3", "Core i5", "Core i7", "Core i9", "Ryzen 3", "Ryzen 5", "Ryzen 7", "Xeon")
    val cpuSeriesList = listOf("Gen 4", "Gen 6", "Gen 7", "Gen 8", "Gen 9", "Gen 10", "Gen 11", "Gen 12", "Gen 13", "Gen 14")
    val ramSizes = listOf("4 GB", "8 GB", "16 GB", "32 GB", "64 GB")
    val storageOptions = listOf("128GB SSD", "256GB SSD", "512GB SSD", "1TB SSD", "500GB HDD", "1TB HDD", "256GB SSD + 1TB HDD", "512GB SSD + 1TB HDD")
    val motherboardPresets = listOf(
        "Asus H610M-K", "Asus H510M-K", "Asus H410M-K", "Asus H310M-K", "Asus H110M-C", "Asus H81M-C",
        "Gigabyte H610M", "Gigabyte H510M", "Gigabyte H310M", "Gigabyte H81M",
        "MSI PRO H610M", "MSI H510M-A", "ECS H81H3", "Biostar H610MH"
    )
    val caseNamePresets = listOf(
        "Green Ava", "Green Oraman", "Green Pars Evo", "Green Aria", "Green Wee",
        "Green Hiwa", "Master Tech T300", "TSCO TC 4480", "Viera", "Next", "Perfect", "Generic ATX"
    )
    val monitorSizes = listOf("19\"", "20\"", "22\"", "24\"")
    val upsRatings = listOf("650VA", "1000VA", "1500VA", "2000VA", "3000VA", "6KVA", "10KVA")

    val repairTypes = listOf("سخت‌افزاری", "نرم‌افزاری", "شبکه", "سرویس دوره‌ای", "تعویض قطعه / کارتریج")
    val repairPriorities = listOf("عادی", "فوری", "حیاتی")
    val repairLocations = listOf("درون‌سازمانی", "برون‌سپاری")
    val maintenanceTicketStatuses = listOf("در انتظار تعمیر", "در حال تعمیر", "تکمیل شده")
    val repairVendors = listOf("واحد IT شعبه", "واحد IT اداره کل استان", "پیمانکار سخت‌افزار طرف قرارداد", "شرکت خدمات ماشین‌های اداری", "سایر")
    val transferReasons = listOf("تخصیص به همکار", "جابجایی بین واحدها", "عودت به انبار فناوری اطلاعات", "جایگزینی تجهیز معیوب", "ارسال جهت اسقاط")

    // Serial-tracked consumables defaults
    val consumableCategories = listOf("ماوس", "کیبورد", "کارتریج")
    val consumableUnits = listOf("عدد", "بسته", "کارتریج")
    val peripheralBrands = listOf(
        "Logitech", "Rapoo", "TSCO", "Farassoo", "Green", "A4Tech",
        "Genius", "HP", "Lenovo", "Microsoft", "Master Tech"
    )
    val defaultCartridgeModels = listOf(
        "HP 05A", "HP 12A", "HP 26A", "HP 35A", "HP 37A", "HP 49A",
        "HP 53A", "HP 58A", "HP 59A", "HP 78A", "HP 80A", "HP 83A",
        "HP 85A", "HP 87A", "HP 151A",
        "G&B 1402", "Gplus G123", "Gplus L2540",
        "Canon 719", "Canon 725", "Canon 728", "Canon 057",
        "Samsung MLT-D111S", "Samsung MLT-D101S", "Brother TN-2320"
    )
    val connectionTypes = listOf("باسیم", "بی‌سیم")
    val consumableStatuses = listOf("موجود در انبار", "تحویل به همکار", "خراب / اسقاط")

    /**
     * All brands strictly in English, ordered by operational priority (no "Other" entry in presets).
     */
    fun brandsForCategory(category: String, subType: String = ""): List<String> = when (category) {
        "کامپیوتر" -> when (subType) {
            "تین‌کلاینت" -> listOf("ThinAva", "SimAva", "HP", "Dell Wyse", "Master Tech", "Lenovo")
            "آل‌این‌وان" -> listOf("Master Tech", "Univo", "HP", "Lenovo", "Asus", "MSI", "Dell")
            else -> listOf("HP", "Lenovo", "Dell", "Asus", "MSI", "Master Tech", "ThinAva", "SimAva", "Univo", "Green")
        }
        "مانیتور" -> listOf("Samsung", "LG", "MSI", "Master Tech", "Asus", "HP", "Dell", "BenQ", "AOC", "Gplus", "Univo", "X.Vision")
        "چاپگر" -> listOf("HP", "G&B", "Gplus", "Canon", "Brother", "Epson", "Samsung", "Kyocera", "Lexmark", "ThinAva")
        "اسکنر" -> listOf("Kodak", "Avision", "Fujitsu", "Canon", "Epson", "HP", "Plustek")
        "تلفن VoIP" -> listOf("Yealink", "Fanvil", "Cisco", "Grandstream", "Avaya", "Panasonic")
        "UPS" -> listOf("Faratel", "APC", "Pernik", "Hazhir Sanat", "Alef-Ba", "Master")
        "تجهیزات شبکه" -> when (subType) {
            "سوئیچ" -> listOf("Cisco", "HP Aruba", "MikroTik", "D-Link", "TP-Link", "Ubiquiti")
            "روتر" -> listOf("MikroTik", "Cisco", "Ubiquiti", "TP-Link", "D-Link")
            "سرور" -> listOf("HPE", "Dell", "Lenovo", "Supermicro")
            "مودم" -> listOf("D-Link", "TP-Link", "Huawei", "UTel", "Cisco", "Zyxel")
            "ذخیره‌ساز NAS" -> listOf("QNAP", "Synology", "WD", "Asustor")
            "ویپ Gateway" -> listOf("Grandstream", "NewRock", "Dinstar", "Yeastar", "Cisco", "Sangoma")
            "KVM سوییچ" -> listOf("ATEN", "D-Link", "TP-Link", "TRENDnet", "UGREEN")
            "رک" -> listOf("HPix", "Kaveh", "Nexans")
            else -> listOf(
                "Cisco", "MikroTik", "HP Aruba", "HPE", "Dell", "Lenovo", "Supermicro",
                "D-Link", "TP-Link", "Huawei", "UTel", "Zyxel",
                "QNAP", "Synology", "WD", "Asustor",
                "Grandstream", "NewRock", "Dinstar", "Yeastar", "Sangoma",
                "ATEN", "TRENDnet", "UGREEN", "Ubiquiti", "HPix", "Kaveh", "Nexans"
            )
        }
        "تبلت و لپ‌تاپ" -> listOf("Lenovo", "HP", "Asus", "Dell", "Samsung", "Acer", "Apple", "Microsoft")
        else -> listOf("HP", "Samsung", "LG", "Sony", "Hikvision", "Dahua")
    }

    /**
     * Brand-specific real-world default models.
     * Key format in ConfigOptionEntity: category = OPT_MODEL, itemGroup = "$assetCategory|$brand"
     */
    val defaultBrandModels: Map<String, Map<String, List<String>>> = mapOf(
        "کامپیوتر" to mapOf(
            "HP" to listOf("ProDesk 400 G7", "ProDesk 600 G6", "EliteDesk 800 G6", "ProOne 440 G9", "t640 Thin Client"),
            "Lenovo" to listOf("ThinkCentre M70q", "ThinkCentre M720s", "IdeaCentre AIO 3", "V50a AIO"),
            "Dell" to listOf("OptiPlex 3080", "OptiPlex 5090", "OptiPlex 7010", "Wyse 3040", "Wyse 5070"),
            "Dell Wyse" to listOf("Wyse 3040", "Wyse 5070"),
            "Asus" to listOf("ExpertCenter D500", "Vivo AIO V241", "PN64 Mini PC"),
            "MSI" to listOf("PRO AP241", "PRO AP242", "Cubi 5 12M"),
            "Master Tech" to listOf("MP500", "MP600", "MP700", "AIO 24G"),
            "ThinAva" to listOf("TA-100", "TA-200", "TA-400", "MP500"),
            "SimAva" to listOf("SA-100", "SA-200", "SA-300"),
            "Univo" to listOf("U24 AIO", "U22 AIO", "Mini M1")
        ),
        "مانیتور" to mapOf(
            "Samsung" to listOf("S22R350", "S24R350", "F22T350", "F24T350", "LS24C310", "S19F355"),
            "LG" to listOf("22MK400H", "24MK430H", "22MP410", "24MP400", "20MK400A", "19M38A"),
            "MSI" to listOf("PRO MP223", "PRO MP242", "PRO MP243X"),
            "Master Tech" to listOf("PA225", "PA245", "GC245"),
            "Asus" to listOf("VA229HR", "VA24EHE", "VY249HE", "VP228HE"),
            "HP" to listOf("P22v G4", "P24v G4", "M22f", "M24f", "E24 G4"),
            "Dell" to listOf("E2222H", "E2422H", "P2222H", "P2422H", "SE2422H"),
            "BenQ" to listOf("GW2283", "GW2480", "BL2480"),
            "AOC" to listOf("22B2H", "24B2XH", "E2270SWN"),
            "Gplus" to listOf("GDM-225JN", "GDM-245JN", "GDM-245LN"),
            "Univo" to listOf("U22F", "U24F"),
            "X.Vision" to listOf("XL2220AIH", "XL2420AIH")
        ),
        "چاپگر" to mapOf(
            "HP" to listOf(
                "LaserJet P2014",
                "LaserJet P2015dn",
                "LaserJet P2035",
                "LaserJet P2055dn",
                "LaserJet Pro 400 M401dn",
                "LaserJet Pro M501dn",
                "LaserJet M402dn",
                "LaserJet M404dn",
                "LaserJet 4003dn",
                "LaserJet M428fdn",
                "LaserJet P1102"
            ),
            "G&B" to listOf("1402DN"),
            "Gplus" to listOf("GP-G123DN", "GP-L2540"),
            "Canon" to listOf("i-SENSYS LBP6030", "i-SENSYS LBP223dw", "i-SENSYS LBP2900", "i-SENSYS MF3010", "i-SENSYS MF237w", "i-SENSYS MF445dw"),
            "Brother" to listOf("HL-L2365DW", "HL-L5100DN", "DCP-L2540DW", "MFC-L2700DW", "MFC-L5700DN"),
            "Epson" to listOf("LQ-350", "LQ-2190", "LQ-2090II", "EcoTank L3250", "TM-T88V"),
            "Samsung" to listOf("ML-2160", "M2020", "M2835DW", "SCX-4623F"),
            "Kyocera" to listOf("ECOSYS P2040dn", "ECOSYS M2040dn", "FS-1040"),
            "Lexmark" to listOf("MS321dn", "MS431dn", "MX431adn"),
            "ThinAva" to listOf("MP500", "TP-300")
        ),
        "اسکنر" to mapOf(
            "Kodak" to listOf("i2600", "i2620", "i2820", "S2050", "S2070", "E1030"),
            "Avision" to listOf("AD240", "AD250", "AD280", "AD345G", "AV186+"),
            "Fujitsu" to listOf("fi-7160", "fi-8170", "fi-6130", "ScanSnap iX1600"),
            "Canon" to listOf("DR-C240", "DR-M260", "DR-F120", "LiDE 300"),
            "Epson" to listOf("WorkForce DS-530II", "WorkForce DS-770II", "Perfection V39"),
            "HP" to listOf("ScanJet Pro 2600 f1", "ScanJet Pro 3000 s4", "ScanJet Enterprise Flow 5000 s5"),
            "Plustek" to listOf("SmartOffice PS286+", "SmartOffice PS3150U")
        ),
        "تلفن VoIP" to mapOf(
            "Yealink" to listOf("SIP-T21P E2", "SIP-T27G", "SIP-T31P", "SIP-T33G", "SIP-T42S", "SIP-T46S"),
            "Fanvil" to listOf("X3S", "X3SP", "X4U", "X5U", "V62"),
            "Cisco" to listOf("CP-7821", "CP-7841", "CP-8841", "SPA504G", "SPA303"),
            "Grandstream" to listOf("GXP1625", "GXP1628", "GRP2612P", "GRP2614"),
            "Avaya" to listOf("J139", "J169", "9608G"),
            "Panasonic" to listOf("KX-HDV130", "KX-HDV230")
        ),
        "UPS" to mapOf(
            "Faratel" to listOf("SDC1000", "SDC1500", "SDC2000", "DSS3000", "SST1000", "SP650"),
            "APC" to listOf("Back-UPS 1100VA", "Back-UPS 1400VA", "Smart-UPS 1500VA", "Smart-UPS 3000VA"),
            "Pernik" to listOf("PR1000", "PR1500", "PR2000", "PR3000 Online"),
            "Hazhir Sanat" to listOf("HS-1000", "HS-2000", "HS-3000 Online"),
            "Alef-Ba" to listOf("AB-1000", "AB-2000", "AB-3000")
        ),
        "تجهیزات شبکه" to mapOf(
            // سوئیچ و روتر و مودم و ویپ Gateway
            "Cisco" to listOf(
                "Catalyst 2960-X 24P", "Catalyst 2960-X 48P", "Catalyst 9200L-24P", "SG350-28",
                "ISR 4321", "ISR 1100", "RV340",
                "887VA", "897VA",
                "VG204XM", "VG224", "SPA8000"
            ),
            "MikroTik" to listOf("RB2011UiAS-RM", "RB3011UiAS-RM", "CRS326-24G-2S+", "CRS328-24P-4S+", "hEX RB750Gr3", "CCR1009", "CCR2004-16G-2S+"),
            "HP Aruba" to listOf("Aruba 2530-24G", "Aruba 2930F-24G", "Instant On 1930 24G"),
            "Ubiquiti" to listOf("UniFi Switch 24", "EdgeRouter X", "EdgeRouter 4"),
            // سرور
            "HPE" to listOf("ProLiant DL380 Gen10", "ProLiant DL380 Gen9", "ProLiant DL360 Gen10", "ProLiant ML350 Gen10", "ProLiant ML110 Gen10"),
            "Dell" to listOf("PowerEdge R740", "PowerEdge R730", "PowerEdge R640", "PowerEdge T440"),
            "Lenovo" to listOf("ThinkSystem SR650", "ThinkSystem SR550", "ThinkSystem ST550"),
            "Supermicro" to listOf("SuperServer 6029P", "SuperServer 1029P", "SuperServer 5019S"),
            // مودم، سوئیچ و KVM
            "D-Link" to listOf(
                "DGS-1210-28", "DGS-1024D", "DES-1024D",
                "DSL-2740U", "DSL-2750U", "DSL-224", "DWR-921 4G",
                "KVM-440 8-Port", "KVM-450 16-Port", "KVM-221"
            ),
            "TP-Link" to listOf(
                "TL-SG1024D", "TL-SG1016D", "TL-SG2428P",
                "TD-W8961N", "TD-W9960 VDSL", "Archer VR300", "TL-MR6400 4G",
                "TL-KVM202", "TL-KVM402"
            ),
            "Huawei" to listOf("B315s 4G", "B535 4G", "HG8245H", "E5577"),
            "UTel" to listOf("V304F VDSL", "A304", "L443 4G"),
            "Zyxel" to listOf("VMG1312-T20B", "AMG1202", "LTE3301"),
            // ذخیره‌ساز NAS
            "QNAP" to listOf("TS-233", "TS-431P3", "TS-453D", "TS-464", "TS-664", "TS-873A"),
            "Synology" to listOf("DS220+", "DS224+", "DS423+", "DS920+", "DS923+", "RS822+"),
            "WD" to listOf("My Cloud EX2 Ultra", "My Cloud PR4100", "My Cloud EX4100"),
            "Asustor" to listOf("Drivestor 2 AS1102T", "Lockerstor 4 AS6604T", "Nimbustor 4 AS5304T"),
            // ویپ Gateway
            "Grandstream" to listOf("GXW4104 4-FXO", "GXW4108 8-FXO", "GXW4216 16-FXS", "HT814", "HT818"),
            "NewRock" to listOf("MX8G", "MX60E", "OM20G", "HX4G"),
            "Dinstar" to listOf("DAG1000-4O", "DAG1000-8O", "DAG2000-16S", "DAG2000-24S"),
            "Yeastar" to listOf("TA410 4-FXO", "TA810 8-FXO", "TA800 8-FXS", "TG400"),
            "Sangoma" to listOf("Vega 60G 4-FXO", "Vega 60G 8-FXO", "Vega 100G"),
            // KVM سوییچ
            "ATEN" to listOf("CS1308 8-Port", "CS1316 16-Port", "CS1708A", "CL1008M Rack LCD", "CS62US"),
            "TRENDnet" to listOf("TK-803R 8-Port", "TK-1603R 16-Port", "TK-207K"),
            "UGREEN" to listOf("CM206", "CM194", "CM293"),
            // رک
            "HPix" to listOf("Rack 42U", "Rack 27U", "Rack 12U Wall", "Rack 9U Wall"),
            "Kaveh" to listOf("Rack 42U", "Rack 27U", "Rack 12U"),
            "Nexans" to listOf("Rack 42U", "Rack 24U", "Rack 9U")
        ),
        "تبلت و لپ‌تاپ" to mapOf(
            "Lenovo" to listOf("ThinkPad E14", "ThinkPad E15", "ThinkPad T14", "IdeaPad 3", "V15 G3"),
            "HP" to listOf("ProBook 450 G8", "ProBook 450 G9", "EliteBook 840 G8", "250 G8"),
            "Asus" to listOf("ExpertBook B1", "VivoBook 15", "ZenBook 14"),
            "Dell" to listOf("Latitude 3520", "Latitude 5420", "Vostro 3510"),
            "Samsung" to listOf("Galaxy Tab A8", "Galaxy Tab S9 FE", "Galaxy Tab Active4 Pro"),
            "Acer" to listOf("Aspire 5", "TravelMate P2", "Extensa 15")
        )
    )

    /**
     * Subtype-scoped models for Network Equipment so multi-role brands (Cisco, D-Link, TP-Link)
     * surface only the relevant models when a specific subtype (Modem, Switch, VoIP Gateway, KVM, etc.) is active.
     */
    val networkSubTypeBrandModels: Map<String, Map<String, List<String>>> = mapOf(
        "سوئیچ" to mapOf(
            "Cisco" to listOf("Catalyst 2960-X 24P", "Catalyst 2960-X 48P", "Catalyst 9200L-24P", "SG350-28"),
            "HP Aruba" to listOf("Aruba 2530-24G", "Aruba 2930F-24G", "Instant On 1930 24G"),
            "MikroTik" to listOf("CRS326-24G-2S+", "CRS328-24P-4S+"),
            "D-Link" to listOf("DGS-1210-28", "DGS-1024D", "DES-1024D"),
            "TP-Link" to listOf("TL-SG1024D", "TL-SG1016D", "TL-SG2428P"),
            "Ubiquiti" to listOf("UniFi Switch 24")
        ),
        "روتر" to mapOf(
            "MikroTik" to listOf("RB2011UiAS-RM", "RB3011UiAS-RM", "hEX RB750Gr3", "CCR1009", "CCR2004-16G-2S+"),
            "Cisco" to listOf("ISR 4321", "ISR 1100", "RV340"),
            "Ubiquiti" to listOf("EdgeRouter X", "EdgeRouter 4"),
            "TP-Link" to listOf("ER605", "ER7206"),
            "D-Link" to listOf("DSR-250N", "DSR-500")
        ),
        "سرور" to mapOf(
            "HPE" to listOf("ProLiant DL380 Gen10", "ProLiant DL380 Gen9", "ProLiant DL360 Gen10", "ProLiant ML350 Gen10", "ProLiant ML110 Gen10"),
            "Dell" to listOf("PowerEdge R740", "PowerEdge R730", "PowerEdge R640", "PowerEdge T440"),
            "Lenovo" to listOf("ThinkSystem SR650", "ThinkSystem SR550", "ThinkSystem ST550"),
            "Supermicro" to listOf("SuperServer 6029P", "SuperServer 1029P", "SuperServer 5019S")
        ),
        "مودم" to mapOf(
            "D-Link" to listOf("DSL-2740U", "DSL-2750U", "DSL-224", "DWR-921 4G"),
            "TP-Link" to listOf("TD-W8961N", "TD-W9960 VDSL", "Archer VR300", "TL-MR6400 4G"),
            "Huawei" to listOf("B315s 4G", "B535 4G", "HG8245H", "E5577"),
            "UTel" to listOf("V304F VDSL", "A304", "L443 4G"),
            "Cisco" to listOf("887VA", "897VA"),
            "Zyxel" to listOf("VMG1312-T20B", "AMG1202", "LTE3301")
        ),
        "ذخیره‌ساز NAS" to mapOf(
            "QNAP" to listOf("TS-233", "TS-431P3", "TS-453D", "TS-464", "TS-664", "TS-873A"),
            "Synology" to listOf("DS220+", "DS224+", "DS423+", "DS920+", "DS923+", "RS822+"),
            "WD" to listOf("My Cloud EX2 Ultra", "My Cloud PR4100", "My Cloud EX4100"),
            "Asustor" to listOf("Drivestor 2 AS1102T", "Lockerstor 4 AS6604T", "Nimbustor 4 AS5304T")
        ),
        "ویپ Gateway" to mapOf(
            "Grandstream" to listOf("GXW4104 4-FXO", "GXW4108 8-FXO", "GXW4216 16-FXS", "HT814", "HT818"),
            "NewRock" to listOf("MX8G", "MX60E", "OM20G", "HX4G"),
            "Dinstar" to listOf("DAG1000-4O", "DAG1000-8O", "DAG2000-16S", "DAG2000-24S"),
            "Yeastar" to listOf("TA410 4-FXO", "TA810 8-FXO", "TA800 8-FXS", "TG400"),
            "Cisco" to listOf("VG204XM", "VG224", "SPA8000"),
            "Sangoma" to listOf("Vega 60G 4-FXO", "Vega 60G 8-FXO", "Vega 100G")
        ),
        "KVM سوییچ" to mapOf(
            "ATEN" to listOf("CS1308 8-Port", "CS1316 16-Port", "CS1708A", "CL1008M Rack LCD", "CS62US"),
            "D-Link" to listOf("KVM-440 8-Port", "KVM-450 16-Port", "KVM-221"),
            "TP-Link" to listOf("TL-KVM202", "TL-KVM402"),
            "TRENDnet" to listOf("TK-803R 8-Port", "TK-1603R 16-Port", "TK-207K"),
            "UGREEN" to listOf("CM206", "CM194", "CM293")
        ),
        "رک" to mapOf(
            "HPix" to listOf("Rack 42U", "Rack 27U", "Rack 12U Wall", "Rack 9U Wall"),
            "Kaveh" to listOf("Rack 42U", "Rack 27U", "Rack 12U"),
            "Nexans" to listOf("Rack 42U", "Rack 24U", "Rack 9U")
        )
    )

    /**
     * Strictly returns models belonging ONLY to the selected Brand in the selected Category (and optional subType).
     */
    fun modelsForBrand(category: String, brand: String, subType: String = ""): List<String> {
        if (brand.isBlank()) return emptyList()
        if (category == "تجهیزات شبکه" && subType.isNotBlank()) {
            val subMap = networkSubTypeBrandModels[subType]
            val subModels = subMap?.entries?.firstOrNull { it.key.equals(brand.trim(), ignoreCase = true) }?.value
            if (!subModels.isNullOrEmpty()) return subModels
        }
        val catMap = defaultBrandModels[category] ?: return emptyList()
        val exact = catMap[brand]
        if (exact != null) return exact
        return catMap.entries.firstOrNull { it.key.equals(brand.trim(), ignoreCase = true) }?.value.orEmpty()
    }

    fun subTypesForCategory(category: String): List<String> = when (category) {
        "کامپیوتر" -> listOf("کیس", "مینی‌کیس", "آل‌این‌وان", "تین‌کلاینت", "سرور")
        "چاپگر" -> listOf("لیزری تک‌کاره", "چندکاره", "سوزنی", "لیبل/فیش‌پرینتر")
        "اسکنر" -> listOf("فیدردار پرسرعت", "تخت", "پاسپورت/کارت")
        "تجهیزات شبکه" -> listOf("سوئیچ", "روتر", "سرور", "مودم", "ذخیره‌ساز NAS", "ویپ Gateway", "KVM سوییچ", "رک")
        "UPS" -> listOf("آنلاین", "لاین‌اینترکتیو", "کابینت باتری")
        "تبلت و لپ‌تاپ" -> listOf("لپ‌تاپ", "تبلت")
        else -> emptyList()
    }

    fun commonFaultsForCategory(category: String): List<String> = when (category) {
        "کامپیوتر", "تبلت و لپ‌تاپ" -> listOf(
            "روشن نمی‌شود / خرابی پاور",
            "کندی شدید سیستم و نیاز به نصب مجدد ویندوز",
            "صفحه آبی و خطای رم/هارد",
            "عدم نمایش تصویر و خرابی مادربورد/گرافیک",
            "قطعی ارتباط شبکه و سامانه متمرکز",
            "سرویس دوره‌ای، گردگیری و تعویض خمیر سیلیکون"
        )
        "چاپگر" -> listOf(
            "گیر کردن مکرر کاغذ",
            "کمرنگ چاپ کردن / نیاز به شارژ کارتریج",
            "خط سیاه عمودی روی برگه و خرابی درام/فیوزر",
            "عدم شناسایی در شبکه شعبه",
            "کشیدن چند برگه همزمان و خرابی پیکاپ رولر"
        )
        "اسکنر" -> listOf(
            "خرابی فیدر و نکشیدن سند",
            "ایجاد خط رنگی روی تصویر اسکن‌شده",
            "عدم اتصال به درایور و سامانه",
            "تمیزکاری لنز و رولرهای فیدر"
        )
        "مانیتور" -> listOf(
            "تصویر نمی‌دهد / چراغ پاور چشمک می‌زند",
            "پرش تصویر یا خرابی کابل تصویر",
            "خرابی آداپتور / برد تغذیه"
        )
        "تلفن VoIP" -> listOf(
            "قطع شدن داخلی و عدم رجیستر روی سرور",
            "خرابی سیم یا گوشی هندست",
            "عدم دریافت برق PoE از پورت شبکه"
        )
        "UPS" -> listOf(
            "عدم نگهداری شارژ و خرابی باتری‌ها",
            "بوق ممتد خطا و هشدار بار اضافی",
            "روشن نشدن در زمان قطع برق"
        )
        else -> listOf(
            "قطع ارتباط و عدم عملکرد صحیح",
            "خرابی تغذیه / آداپتور",
            "نیاز به بررسی و سرویس دوره‌ای"
        )
    }

    val commonSolutions = listOf(
        "سرویس، گردگیری و تست کامل انجام شد",
        "قطعه معیوب تعویض و تحویل واحد گردید",
        "نصب مجدد سیستم‌عامل، درایورها و آنتی‌ویروس",
        "شارژ کارتریج و سرویس فیوزر/پیکاپ انجام شد",
        "تنظیم مجدد IP، DNS و پورت شبکه",
        "تعویض باتری و کالیبراسیون انجام شد"
    )

    /**
     * 16 Standard organizational units for Iranian Social Security Organization branches.
     */
    fun standardBranchLocations(branchId: Long): List<LocationEntity> = listOf(
        LocationEntity(branchId = branchId, name = "ریاست شعبه", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "معاونت شعبه", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "فناوری اطلاعات", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "اتاق سرور", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "وصول حق بیمه", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "نام‌نویسی و حساب‌های انفرادی", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "امور فنی بیمه‌شدگان", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "مستمری‌ها", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "اجرائیات", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "بازرسی کارگاه‌ها", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "مالی و حسابداری", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "اداری و دبیرخانه", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "بایگانی و اسناد", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "اتاق برق", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "انبار فناوری اطلاعات", floor = "همکف", building = "ساختمان مرکزی", isStorage = true),
        LocationEntity(branchId = branchId, name = "انبار راکد و اسقاط", floor = "همکف", building = "ساختمان مرکزی", isStorage = true)
    )
}
