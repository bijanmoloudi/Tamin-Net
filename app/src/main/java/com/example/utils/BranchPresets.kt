package com.example.utils

import com.example.data.local.entities.LocationEntity

/**
 * Standard, domain-authentic presets for Iranian Social Security Organization (سازمان تأمین اجتماعی) branches.
 * - All brand and model names strictly in English (#9).
 * - Brand-specific real-world default models (#10).
 * - Celeron + full PC Case hardware presets (motherboard, caseName) (#14, #15).
 * - Standard branch locations: all default to "همکف", no reception, clean unit names (#19).
 * - User-configurable network rack defaults (#23).
 */
object BranchPresets {

    // ConfigOptionEntity category keys for unified presets management (#2)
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

    val provinces = listOf(
        "تهران", "البرز", "اصفهان", "خراسان رضوی", "فارس", "آذربایجان شرقی",
        "خوزستان", "مازندران", "گیلان", "قم", "کرمان", "آذربایجان غربی",
        "یزد", "قزوین", "مرکزی", "همدان", "کرمانشاه", "گلستان", "اردبیل",
        "زنجان", "لرستان", "بوشهر", "هرمزگان", "سمنان", "سیستان و بلوچستان",
        "کردستان", "چهارمحال و بختیاری", "خراسان شمالی", "خراسان جنوبی",
        "کهگیلویه و بویراحمد", "ایلام"
    )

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
        "پوز / نوبت‌دهی",
        "سایر"
    )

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

    // Default network racks (#23) — also seeded into ConfigOptionEntity for full user editing!
    val commonRacks = listOf(
        "رک سوئیچ‌ها",
        "رک شعبه اصلی",
        "رک شعبه ادغامی"
    )

    // Organizational job roles (#1, #19) — seeded into ConfigOptionEntity for full editing in Locations & Settings!
    val commonJobRoles = listOf(
        "رئیس شعبه",
        "معاون شعبه",
        "معاون بیمه‌ای",
        "معاون منابع و پشتیبانی",
        "مسئول فناوری اطلاعات",
        "کارشناس فناوری اطلاعات",
        "رئیس اداره نام‌نویسی و حساب‌های انفرادی",
        "کارشناس نام‌نویسی",
        "رئیس اداره وصول حق بیمه",
        "کارشناس وصول حق بیمه",
        "کارشناس بازرسی کارگاه‌ها",
        "رئیس اداره امور فنی بیمه‌شدگان",
        "کارشناس امور فنی بیمه‌شدگان",
        "رئیس اداره مستمری‌ها",
        "کارشناس مستمری‌ها",
        "رئیس اداره مطالبات و اجرائیات",
        "کارشناس اجرائیات",
        "مسئول دبیرخانه و بایگانی",
        "کارشناس اداری و منابع انسانی",
        "کارشناس مالی و حسابداری",
        "کارشناس حقوقی",
        "متصدی حراست و انتظامات"
    )

    // Hardware specs (#14, #15) — Celeron included + Motherboards + Case Names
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
    val monitorSizes = listOf("19\"", "20\"", "22\"", "24\"", "27\"")
    val upsRatings = listOf("650VA", "1000VA", "1500VA", "2000VA", "3000VA", "6KVA", "10KVA")

    val repairTypes = listOf("سخت‌افزاری", "نرم‌افزاری", "شبکه", "سرویس دوره‌ای (PM)", "تعویض قطعه / کارتریج")
    val repairPriorities = listOf("عادی", "فوری", "حیاتی")
    val repairVendors = listOf("واحد IT شعبه", "واحد IT اداره کل استان", "پیمانکار سخت‌افزار طرف قرارداد", "شرکت خدمات ماشین‌های اداری", "سایر")
    val transferReasons = listOf("تخصیص به همکار", "جابجایی بین واحدها", "عودت به انبار IT", "جایگزینی تجهیز معیوب", "ارسال جهت اسقاط")
    val consumableCategories = listOf("کارتریج و تونر", "قطعات سخت‌افزاری", "تجهیزات جانبی", "کابل و شبکه", "باتری و برق")
    val consumableUnits = listOf("عدد", "بسته", "حلقه", "ست", "کارتریج")

    data class QuickConsumableTemplate(
        val name: String,
        val category: String,
        val compatibleModel: String,
        val minThreshold: Int,
        val unit: String
    )

    val quickConsumableTemplates = listOf(
        QuickConsumableTemplate("کارتریج HP 26A / 59A", "کارتریج و تونر", "HP LaserJet M402 / M404", 3, "کارتریج"),
        QuickConsumableTemplate("کارتریج HP 05A / 85A", "کارتریج و تونر", "HP P2035 / P1102 / Canon 6030", 3, "کارتریج"),
        QuickConsumableTemplate("کارتریج Canon 725 / 057", "کارتریج و تونر", "Canon LBP6030 / LBP223", 2, "کارتریج"),
        QuickConsumableTemplate("ماوس سیمی USB", "تجهیزات جانبی", "PC / Desktop", 5, "عدد"),
        QuickConsumableTemplate("کیبورد فارسی سیمی USB", "تجهیزات جانبی", "PC / Desktop", 4, "عدد"),
        QuickConsumableTemplate("ست کیبورد و ماوس", "تجهیزات جانبی", "USB", 3, "ست"),
        QuickConsumableTemplate("کابل برق پاور / مانیتور", "کابل و شبکه", "PC / Monitor / Printer", 5, "عدد"),
        QuickConsumableTemplate("کابل USB پرینتر", "کابل و شبکه", "HP / Canon / Scanner", 4, "عدد"),
        QuickConsumableTemplate("پچ‌کورد شبکه ۲ متری Cat6", "کابل و شبکه", "Patch Panel / Wall Jack", 10, "عدد"),
        QuickConsumableTemplate("سوکت شبکه RJ45", "کابل و شبکه", "Cat6", 1, "بسته"),
        QuickConsumableTemplate("رم DDR4 8GB", "قطعات سخت‌افزاری", "PC / Desktop", 2, "عدد"),
        QuickConsumableTemplate("هارد SSD 256GB", "قطعات سخت‌افزاری", "SATA / NVMe", 2, "عدد"),
        QuickConsumableTemplate("باتری UPS 12V 9Ah", "باتری و برق", "Faratel / APC / Pernik", 4, "عدد")
    )

    /**
     * All brands strictly in English (#9).
     */
    fun brandsForCategory(category: String, subType: String = ""): List<String> = when (category) {
        "کامپیوتر" -> when (subType) {
            "تین‌کلاینت" -> listOf("ThinAva", "SimAva", "HP", "Dell Wyse", "Master Tech", "Lenovo", "Other")
            "آل‌این‌وان" -> listOf("Master Tech", "Univo", "HP", "Lenovo", "Asus", "MSI", "Dell", "Other")
            else -> listOf("HP", "Lenovo", "Dell", "Asus", "MSI", "Master Tech", "ThinAva", "SimAva", "Univo", "Green", "Other")
        }
        "مانیتور" -> listOf("Samsung", "LG", "MSI", "Asus", "HP", "Dell", "BenQ", "AOC", "Gplus", "Master Tech", "Univo", "X.Vision", "Other")
        "چاپگر" -> listOf("HP", "Canon", "Brother", "Epson", "Bixolon", "Samsung", "Kyocera", "Lexmark", "Gplus", "ThinAva", "Other")
        "اسکنر" -> listOf("Kodak", "Avision", "Fujitsu", "Canon", "Epson", "HP", "Plustek", "Other")
        "تلفن VoIP" -> listOf("Yealink", "Fanvil", "Cisco", "Grandstream", "Avaya", "Panasonic", "Other")
        "UPS" -> listOf("Faratel", "APC", "Pernik", "Hazhir Sanat", "Alef-Ba", "Master", "Other")
        "تجهیزات شبکه" -> listOf("Cisco", "MikroTik", "D-Link", "TP-Link", "HP Aruba", "Ubiquiti", "Nexans", "Other")
        "تبلت و لپ‌تاپ" -> listOf("Lenovo", "HP", "Asus", "Dell", "Samsung", "Acer", "Apple", "Microsoft", "Other")
        "پوز / نوبت‌دهی" -> listOf("Bixolon", "Epson", "Wincor", "Ingenico", "PAX", "TakCom", "Ava Nobat", "Other")
        else -> listOf("HP", "Samsung", "LG", "Sony", "Hikvision", "Dahua", "Other")
    }

    /**
     * Brand-specific real-world default models (#10).
     * Key format in ConfigOptionEntity: category = OPT_MODEL, itemGroup = "$assetCategory|$brand"
     */
    val defaultBrandModels: Map<String, Map<String, List<String>>> = mapOf(
        "کامپیوتر" to mapOf(
            "HP" to listOf("ProDesk 400 G7", "ProDesk 600 G6", "EliteDesk 800 G6", "ProOne 440 G9", "t640 Thin Client"),
            "Lenovo" to listOf("ThinkCentre M70q", "ThinkCentre M720s", "IdeaCentre AIO 3", "V50a AIO"),
            "Dell" to listOf("OptiPlex 3080", "OptiPlex 5090", "OptiPlex 7010", "Wyse 3040", "Wyse 5070"),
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
            "MSI" to listOf("PRO MP223", "PRO MP242", "PRO MP243X", "PRO MP273"),
            "Asus" to listOf("VA229HR", "VA24EHE", "VY249HE", "VP228HE"),
            "HP" to listOf("P22v G4", "P24v G4", "M22f", "M24f", "E24 G4"),
            "Dell" to listOf("E2222H", "E2422H", "P2222H", "P2422H", "SE2422H"),
            "BenQ" to listOf("GW2283", "GW2480", "BL2480"),
            "AOC" to listOf("22B2H", "24B2XH", "E2270SWN"),
            "Gplus" to listOf("GDM-225JN", "GDM-245JN", "GDM-245LN"),
            "Master Tech" to listOf("PA225", "PA245", "GC245"),
            "Univo" to listOf("U22F", "U24F"),
            "X.Vision" to listOf("XL2220AIH", "XL2420AIH")
        ),
        "چاپگر" to mapOf(
            "HP" to listOf("LaserJet M402dn", "LaserJet M404dn", "LaserJet 4003dn", "LaserJet P2035", "LaserJet P2055dn", "LaserJet M428fdn", "LaserJet P1102", "LaserJet M130a"),
            "Canon" to listOf("i-SENSYS LBP6030", "i-SENSYS LBP223dw", "i-SENSYS LBP2900", "i-SENSYS MF3010", "i-SENSYS MF237w", "i-SENSYS MF445dw"),
            "Brother" to listOf("HL-L2365DW", "HL-L5100DN", "DCP-L2540DW", "MFC-L2700DW", "MFC-L5700DN"),
            "Epson" to listOf("LQ-350", "LQ-2190", "LQ-2090II", "EcoTank L3250", "TM-T88V"),
            "Bixolon" to listOf("SRP-350III", "SRP-350plusIII", "SRP-E300", "SLP-TX400"),
            "Samsung" to listOf("ML-2160", "M2020", "M2835DW", "SCX-4623F"),
            "Kyocera" to listOf("ECOSYS P2040dn", "ECOSYS M2040dn", "FS-1040"),
            "Lexmark" to listOf("MS321dn", "MS431dn", "MX431adn"),
            "Gplus" to listOf("GP-L2540", "GP-M2545"),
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
            "Cisco" to listOf("Catalyst 2960-X 24P", "Catalyst 2960-X 48P", "Catalyst 9200L-24P", "SG350-28", "ISR 4321"),
            "MikroTik" to listOf("RB2011UiAS-RM", "RB3011UiAS-RM", "CRS326-24G-2S+", "hEX RB750Gr3", "CCR1009"),
            "D-Link" to listOf("DGS-1210-28", "DGS-1024D", "DES-1024D", "DAP-2610"),
            "TP-Link" to listOf("TL-SG1024D", "TL-SG1016D", "TL-SG2428P", "EAP225"),
            "HP Aruba" to listOf("Aruba 2530-24G", "Aruba 2930F-24G", "Instant On 1930 24G"),
            "Ubiquiti" to listOf("UniFi Switch 24", "UniFi U6-Lite", "EdgeRouter X")
        ),
        "تبلت و لپ‌تاپ" to mapOf(
            "Lenovo" to listOf("ThinkPad E14", "ThinkPad E15", "ThinkPad T14", "IdeaPad 3", "V15 G3"),
            "HP" to listOf("ProBook 450 G8", "ProBook 450 G9", "EliteBook 840 G8", "250 G8"),
            "Asus" to listOf("ExpertBook B1", "VivoBook 15", "ZenBook 14"),
            "Dell" to listOf("Latitude 3520", "Latitude 5420", "Vostro 3510"),
            "Samsung" to listOf("Galaxy Tab A8", "Galaxy Tab S9 FE", "Galaxy Tab Active4 Pro"),
            "Acer" to listOf("Aspire 5", "TravelMate P2", "Extensa 15")
        ),
        "پوز / نوبت‌دهی" to mapOf(
            "Bixolon" to listOf("SRP-350III", "SRP-330II", "SRP-E300"),
            "Epson" to listOf("TM-T20III", "TM-T88VI"),
            "Ingenico" to listOf("Move/5000", "Desk/3500", "iCT220"),
            "PAX" to listOf("S90", "S910", "A920"),
            "TakCom" to listOf("Kiosk Q1", "Display LED-4D"),
            "Ava Nobat" to listOf("Kiosk AN-200", "Counter Display AN-10")
        )
    )

    /**
     * Strictly returns models belonging ONLY to the selected Brand in the selected Category (#10).
     */
    fun modelsForBrand(category: String, brand: String): List<String> {
        if (brand.isBlank()) return emptyList()
        val catMap = defaultBrandModels[category] ?: return emptyList()
        val exact = catMap[brand]
        if (exact != null) return exact
        return catMap.entries.firstOrNull { it.key.equals(brand.trim(), ignoreCase = true) }?.value.orEmpty()
    }

    fun subTypesForCategory(category: String): List<String> = when (category) {
        "کامپیوتر" -> listOf("کیس", "مینی‌کیس", "آل‌این‌وان", "تین‌کلاینت", "سرور")
        "چاپگر" -> listOf("لیزری تک‌کاره", "چندکاره", "سوزنی", "لیبل/فیش‌پرینتر")
        "اسکنر" -> listOf("فیدردار پرسرعت", "تخت (Flatbed)", "پاسپورت/کارت")
        "تجهیزات شبکه" -> listOf("سوئیچ", "روتر", "اکسس‌پوینت", "مبدل فیبر", "رک")
        "UPS" -> listOf("آنلاین", "لاین‌اینترکتیو", "کابینت باتری")
        "تبلت و لپ‌تاپ" -> listOf("لپ‌تاپ", "تبلت")
        else -> emptyList()
    }

    fun commonFaultsForCategory(category: String): List<String> = when (category) {
        "کامپیوتر", "تبلت و لپ‌تاپ" -> listOf(
            "روشن نمی‌شود / خرابی پاور",
            "کندی شدید سیستم و نیاز به نصب مجدد ویندوز",
            "صفحه آبی (BSOD) و خطای رم/هارد",
            "عدم نمایش تصویر (خرابی مادربورد/کارت گرافیک)",
            "قطعی ارتباط شبکه و سامانه متمرکز",
            "سرویس دوره‌ای، گردگیری و تعویض خمیر سیلیکون"
        )
        "چاپگر" -> listOf(
            "گیر کردن مکرر کاغذ (Paper Jam)",
            "کمرنگ چاپ کردن / نیاز به شارژ کارتریج",
            "خط سیاه عمودی روی برگه (خرابی درام/فیوزر)",
            "عدم شناسایی در شبکه شعبه",
            "کشیدن چند برگه همزمان (خرابی پیکاپ رولر)"
        )
        "اسکنر" -> listOf(
            "خرابی فیدر و نکشیدن سند",
            "ایجاد خط رنگی روی تصویر اسکن‌شده",
            "عدم اتصال به درایور TWAIN / سامانه",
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
            "عدم نگهداری شارژ (خرابی باتری‌ها)",
            "بوق ممتد خطا و هشدار Overload",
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
     * 16 Standard organizational units for Iranian Social Security Organization branches (#19):
     * - All default to floor = "همکف"
     * - Removed "پذیرش و نوبت‌دهی"
     * - Renamed "وصول حق بیمه (درآمد)" -> "وصول حق بیمه"
     * - Renamed "اتاق برق و UPS" -> "اتاق برق"
     */
    fun standardBranchLocations(branchId: Long): List<LocationEntity> = listOf(
        LocationEntity(branchId = branchId, name = "ریاست شعبه", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "معاونت شعبه", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "فناوری اطلاعات", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "اتاق سرور", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "وصول حق بیمه", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "نام‌نویسی و حساب‌های انفرادی", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "امور فنی بیمه‌شدگان", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "امور فنی مستمری‌ها", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "اجرائیات و مطالبات", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "بازرسی کارگاه‌ها", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "مالی و حسابداری", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "اداری و دبیرخانه", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "بایگانی و اسناد", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "اتاق برق", floor = "همکف", building = "ساختمان مرکزی"),
        LocationEntity(branchId = branchId, name = "انبار فناوری اطلاعات", floor = "همکف", building = "ساختمان مرکزی", isStorage = true),
        LocationEntity(branchId = branchId, name = "انبار راکد و اسقاط", floor = "همکف", building = "ساختمان مرکزی", isStorage = true)
    )
}
