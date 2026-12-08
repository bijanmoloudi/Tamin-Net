package com.example.utils

import com.example.data.local.entities.ConfigOptionEntity
import com.example.data.local.entities.LocationEntity

/**
 * Standard, domain-authentic presets for Iranian Social Security Organization (سازمان تأمین اجتماعی) branches.
 * Aligned 100% with TaminNet Desktop v1.6.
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

    // Client hardware itemGroup keys under OPT_HARDWARE
    const val HW_CPU_TYPE = "CPU_TYPE"
    const val HW_CPU_SERIES = "CPU_SERIES"
    const val HW_RAM_SIZE = "RAM_SIZE"
    const val HW_STORAGE = "STORAGE"
    const val HW_MOTHERBOARD = "MOTHERBOARD"
    const val HW_CASE_NAME = "CASE_NAME"
    const val HW_MONITOR_SIZE = "MONITOR_SIZE"
    const val HW_UPS_RATING = "UPS_RATING"

    // Server hardware itemGroup keys under OPT_HARDWARE (HP ProLiant G5 / G8)
    const val HW_SERVER_CPU_TYPE = "SERVER_CPU_TYPE"
    const val HW_SERVER_CPU_SERIES = "SERVER_CPU_SERIES"
    const val HW_SERVER_RAM_SIZE = "SERVER_RAM_SIZE"
    const val HW_SERVER_STORAGE = "SERVER_STORAGE"
    const val HW_SERVER_MOTHERBOARD = "SERVER_MOTHERBOARD"

    /**
     * Prevents duplicate "شعبه شعبه ..." prefixes across all headers, titles, and dialogs.
     */
    fun formatBranchTitle(branchName: String?): String {
        val clean = (branchName ?: "").trim()
        if (clean.isEmpty()) return "شعبه"
        return if (clean.startsWith("شعبه")) clean else "شعبه $clean"
    }

    /**
     * Strips leading "شعبه" prefix so "اردکان" and "شعبه اردکان" always match the same branch during sync.
     */
    fun normalizeBranchBaseName(branchName: String?): String {
        return (branchName ?: "")
            .trim()
            .replace(Regex("""^شعبه\s*"""), "")
            .trim()
    }

    /**
     * Formats an IP subnet prefix for clean LTR display without trailing '.' or 'x.' (e.g. "172.31.11").
     */
    fun formatIpPrefixDisplay(prefix: String?): String {
        val clean = (prefix ?: "").trim().trimEnd('.')
        return clean.ifBlank { "---" }
    }

    /**
     * Returns cleaned subnet prefix without trailing dot, or empty string when unset.
     */
    fun formatIpPrefixOrEmpty(prefix: String?): String {
        return (prefix ?: "").trim().trimEnd('.')
    }

    // Yazd Province standardized IP range presets (172.31.11. through 172.31.20. + base 172.31.)
    val commonSubnets = listOf(
        "172.31.11.",
        "172.31.12.",
        "172.31.13.",
        "172.31.14.",
        "172.31.15.",
        "172.31.16.",
        "172.31.17.",
        "172.31.18.",
        "172.31.19.",
        "172.31.20.",
        "172.31."
    )

    // Exact v1.6 asset categories order
    val assetCategories = listOf(
        "کامپیوتر",
        "مانیتور",
        "چاپگر",
        "اسکنر",
        "تلفن VoIP",
        "تبلت و لپ‌تاپ",
        "فکس",
        "UPS",
        "تجهیزات شبکه",
        "سایر"
    )

    /**
     * Only Windows / compute equipment (PCs, Mini PCs, AIOs, Thin Clients, Laptops, Servers)
     * support a second static IP on the same network port when two branches are merged.
     * Printers, VoIP phones, scanners, faxes, UPS, switches, routers, modems, etc. use only the primary IP.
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

    // Exact 4 standard network racks (v1.6)
    val commonRacks = listOf(
        "رک شعبه اصلی",
        "رک سوئیچ‌ها",
        "رک شعبه ادغامی",
        "رک دوربین نظارتی"
    )

    // 13 Standard job role categories (v1.6 desktop parity)
    val jobRoleCategories: List<String> = listOf(
        "مدیریت و سرپرستی",
        "فناوری اطلاعات",
        "مالی و حسابداری",
        "اداری و پشتیبانی",
        "امور فنی بیمه‌شدگان",
        "مستمری ها",
        "وصول حق بیمه",
        "بازرسی کارگاهی",
        "نام‌نویسی و حساب‌های انفرادی",
        "اجرائیات",
        "حراست و نگهبانی",
        "دبیرخانه و بایگانی",
        "سایر سمت‌ها"
    )

    // Standard organizational job roles mapped to their official v1.6 categories
    val jobRoleGroups: List<Pair<String, List<String>>> = listOf(
        "مدیریت و سرپرستی" to listOf("رئیس شعبه", "معاون شعبه"),
        "فناوری اطلاعات" to listOf("مسئول واحد فناوری اطلاعات", "کارشناس فناوری اطلاعات"),
        "اداری و پشتیبانی" to listOf("مسئول واحد اداری", "کارشناس اداری"),
        "مالی و حسابداری" to listOf("مسئول واحد مالی", "کارشناس مالی"),
        "اجرائیات" to listOf("مسئول واحد اجرائیات", "کارشناس اجرائیات"),
        "وصول حق بیمه" to listOf("مسئول واحد وصول حق بیمه", "کارشناس وصول حق بیمه", "مسئول مطالبات"),
        "امور فنی بیمه‌شدگان" to listOf("مسئول واحد فنی بیمه‌شدگان", "کارشناس فنی بیمه‌شدگان", "مسئول تعهدات بیمه‌ای"),
        "نام‌نویسی و حساب‌های انفرادی" to listOf("مسئول واحد نام‌نویسی", "کارشناس نام‌نویسی"),
        "بازرسی کارگاهی" to listOf("مسئول واحد بازرسی", "کارشناس بازرسی")
    )

    val commonJobRoles: List<String> = jobRoleGroups.flatMap { it.second }

    /**
     * Resolves the display category for a job role option.
     * Uses stored `itemGroup` first; falls back to title-matching rules when `itemGroup` is blank or "ALL".
     */
    fun resolveJobRoleCategory(itemGroup: String, roleTitle: String): String {
        val cleanGroup = itemGroup.trim()
        if (cleanGroup.isNotBlank() &&
            !cleanGroup.equals("ALL", ignoreCase = true) &&
            !cleanGroup.equals("GENERAL", ignoreCase = true) &&
            cleanGroup != "عمومی"
        ) {
            return when (cleanGroup) {
                "امور فنی مستمری‌ها", "مستمری‌ها" -> "مستمری ها"
                "درآمد و حق بیمه" -> "وصول حق بیمه"
                else -> cleanGroup
            }
        }
        return inferJobRoleCategoryFromTitle(roleTitle)
    }

    fun inferJobRoleCategoryFromTitle(roleTitle: String): String {
        val t = roleTitle.trim()
        return when {
            t.contains("رئیس") || t.contains("معاون") || t.contains("سرپرست") || t.contains("مدیریت") || t.contains("مدیر") -> "مدیریت و سرپرستی"
            t.contains("فناوری") || t.contains("رایانه") || t.contains("شبکه") || t.contains("IT", ignoreCase = true) -> "فناوری اطلاعات"
            t.contains("مالی") || t.contains("حسابدار") || t.contains("ذی‌حساب") || t.contains("خزانه") -> "مالی و حسابداری"
            t.contains("مستمری") -> "مستمری ها"
            t.contains("بیمه‌شدگان") || t.contains("بیمه شدگان") || t.contains("فنی") || t.contains("تعهدات") -> "امور فنی بیمه‌شدگان"
            t.contains("وصول") || t.contains("درآمد") || t.contains("حق بیمه") || t.contains("مطالبات") -> "وصول حق بیمه"
            t.contains("بازرسی") || t.contains("بازرس") -> "بازرسی کارگاهی"
            t.contains("نام‌نویسی") || t.contains("نام نویسی") || t.contains("انفرادی") -> "نام‌نویسی و حساب‌های انفرادی"
            t.contains("اجرائیات") || t.contains("اجراییات") || t.contains("اجرا") -> "اجرائیات"
            t.contains("حراست") || t.contains("نگهبان") || t.contains("انتظامات") -> "حراست و نگهبانی"
            t.contains("دبیرخانه") || t.contains("بایگانی") || t.contains("اسناد") -> "دبیرخانه و بایگانی"
            t.contains("اداری") || t.contains("پشتیبانی") || t.contains("خدمات") || t.contains("تدارکات") -> "اداری و پشتیبانی"
            else -> "سایر سمت‌ها"
        }
    }

    /**
     * Maps a selected organizational unit name ("واحد محل خدمت") to the most relevant job role categories,
     * returning 1-tap suggested job role titles for fast employee registration.
     */
    fun suggestedRolesForUnit(unitName: String, allRoleOptions: List<ConfigOptionEntity>): List<String> {
        val u = unitName.trim()
        if (u.isBlank()) return emptyList()

        val targetCategories = buildList {
            if (u.contains("ریاست") || u.contains("معاونت") || u.contains("مدیریت")) add("مدیریت و سرپرستی")
            if (u.contains("فناوری") || u.contains("سرور") || u.contains("شبکه") || u.contains("انبار فناوری") || u.contains("IT", ignoreCase = true)) add("فناوری اطلاعات")
            if (u.contains("مالی") || u.contains("حسابداری")) add("مالی و حسابداری")
            if (u.contains("مستمری")) add("مستمری ها")
            if (u.contains("بیمه‌شدگان") || u.contains("بیمه شدگان") || u.contains("فنی")) add("امور فنی بیمه‌شدگان")
            if (u.contains("وصول") || u.contains("درآمد") || u.contains("حق بیمه")) add("وصول حق بیمه")
            if (u.contains("بازرسی")) add("بازرسی کارگاهی")
            if (u.contains("نام‌نویسی") || u.contains("نام نویسی") || u.contains("انفرادی")) add("نام‌نویسی و حساب‌های انفرادی")
            if (u.contains("اجرائیات") || u.contains("اجراییات") || u.contains("مطالبات")) add("اجرائیات")
            if (u.contains("حراست") || u.contains("نگهبانی")) add("حراست و نگهبانی")
            if (u.contains("دبیرخانه") || u.contains("بایگانی") || u.contains("اسناد")) add("دبیرخانه و بایگانی")
            if (u.contains("اداری") || u.contains("پشتیبانی") || u.contains("انبار")) add("اداری و پشتیبانی")
        }.distinct()

        if (targetCategories.isEmpty()) return emptyList()

        val dbRoles = allRoleOptions
            .filter { it.category == OPT_JOB_ROLE }
            .filter { opt -> resolveJobRoleCategory(opt.itemGroup, opt.optionValue) in targetCategories }
            .map { it.optionValue }

        val fallbackRoles = jobRoleGroups
            .filter { it.first in targetCategories }
            .flatMap { it.second }

        return (dbRoles + fallbackRoles).distinct().take(8)
    }

    // ==================== CLIENT HARDWARE PRESETS (v1.6) ====================
    val cpuTypes = listOf(
        "Intel Celeron J1900",
        "Intel Celeron J3160",
        "Intel Pentium G645",
        "Intel Pentium G2030",
        "Intel Core i3-3210",
        "Intel Core i3-5005U",
        "Intel Core i5-7400",
        "Intel Core i3-9100",
        "Intel Core i3-12100",
        "Intel Core i5-12400",
        "Intel Core i5-1335U",
        "Intel Core i5-13400",
        "Intel Core i5-14400"
    )
    val cpuSeriesList = listOf(
        "J-Series (Thin Client)", "Gen 2", "Gen 3", "Gen 5", "Gen 7", "Gen 9", "Gen 12", "Gen 13", "Gen 14"
    )
    val ramSizes = listOf("2 GB", "4 GB", "8 GB", "16 GB", "32 GB")
    val storageOptions = listOf(
        "60GB SSD", "120GB SSD", "128GB SSD", "256GB SSD", "512GB SSD", "1TB SSD",
        "500GB HDD", "1TB HDD", "256GB SSD + 1TB HDD", "512GB SSD + 1TB HDD"
    )
    val motherboardPresets = listOf(
        "ASUS PRIME H610T2-CSM D4",
        "ASUS PRIME H610T5-CSM D4",
        "ASUS PRIME H310T2 R2.0",
        "ASUS PRIME B760M-A",
        "ASUS PRIME B760M-K",
        "ASUS PRIME Z270-A",
        "ASUS H61-PLUS",
        "ASUS P8H61/USB3 R2.0",
        "ASUS J1900I-C",
        "Gigabyte H610M H V2 DDR4",
        "JETWAY NLBT-I Series",
        "ECS BSWI-D",
        "sharevdi HK-BDW01",
        "AMI Aptio CRB"
    )
    val caseNamePresets = listOf("Green Ava Plus", "Awest")
    val monitorSizes = listOf("17\"", "19\"", "20\"", "22\"", "24\"")
    val upsRatings = listOf("650VA", "1000VA", "1500VA", "2000VA", "3000VA", "6KVA", "10KVA")

    // ==================== SERVER HARDWARE PRESETS (v1.6 — HP ProLiant G5 / G8) ====================
    val serverCpuTypes = listOf(
        "Intel Xeon E5420",
        "Intel Xeon E5450",
        "Intel Xeon X5460",
        "Intel Xeon E5-2620",
        "Intel Xeon E5-2620 v2",
        "Intel Xeon E5-2640 v2",
        "Intel Xeon E5-2650",
        "Intel Xeon E5-2650 v2",
        "Intel Xeon E5-2670 v2"
    )
    val serverCpuSeriesList = listOf(
        "Xeon 5400 (G5)",
        "Xeon E5 v1 (G8)",
        "Xeon E5 v2 (G8)"
    )
    val serverRamSizes = listOf("8 GB ECC", "16 GB ECC", "32 GB ECC", "64 GB ECC", "128 GB ECC")
    val serverStorageOptions = listOf(
        "300GB SAS", "600GB SAS", "900GB SAS", "1.2TB SAS", "2TB SAS",
        "256GB SSD", "512GB SSD", "1TB SSD"
    )
    val serverMotherboardPresets = listOf(
        "HP ProLiant G5 System Board",
        "HP ProLiant G8 System Board",
        "Intel 440BX Desktop Reference Platform"
    )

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

    // Exact 13 cartridge models mapped to compatible printers & fax (v1.6)
    val cartridgeCompatiblePrinters: Map<String, List<String>> = linkedMapOf(
        "HP 05A (CE505A)" to listOf("HP LaserJet P2035", "HP LaserJet P2055", "HP LaserJet P2055d"),
        "HP 05X (CE505X)" to listOf("HP LaserJet P2055", "HP LaserJet P2055d"),
        "HP 26A (CF226A)" to listOf("HP LaserJet Pro M402dn"),
        "HP 26X (CF226X)" to listOf("HP LaserJet Pro M402dn"),
        "HP 53A (Q7553A)" to listOf("HP LaserJet P2014", "HP LaserJet P2015", "HP LaserJet P2015d"),
        "HP 53X (Q7553X)" to listOf("HP LaserJet P2015", "HP LaserJet P2015d"),
        "HP 80A (CF280A)" to listOf("HP LaserJet Pro 400 (M401dn)"),
        "HP 80X (CF280X)" to listOf("HP LaserJet Pro 400 (M401dn)"),
        "HP 87A (CF287A)" to listOf("HP LaserJet Pro M501"),
        "HP 87X (CF287X)" to listOf("HP LaserJet Pro M501"),
        "G&B T402" to listOf("G&B 1402DN"),
        "Gplus G23" to listOf("Gplus G123DN"),
        "Canon 728" to listOf("Canon MF4870dn")
    )

    val defaultCartridgeModels: List<String> = cartridgeCompatiblePrinters.keys.toList()

    fun compatiblePrintersForCartridge(cartridgeModel: String): List<String> {
        val clean = cartridgeModel.trim()
        if (clean.isBlank()) return emptyList()
        return cartridgeCompatiblePrinters.entries
            .firstOrNull { it.key.equals(clean, ignoreCase = true) }
            ?.value
            .orEmpty()
    }

    val connectionTypes = listOf("باسیم", "بی‌سیم")
    val consumableStatuses = listOf("موجود در انبار", "تحویل به همکار", "خراب / اسقاط")

    // Exact v1.6 brands per category & computer subtype
    val serverBrands = listOf("HP")
    val serverBrandModels: Map<String, List<String>> = mapOf(
        "HP" to listOf("ProLiant G5", "ProLiant G8")
    )
    val caseBrands = listOf("Green", "Awest")

    /**
     * All brands strictly in English, ordered by operational priority (no "Other" entry in presets).
     * Exact v1.6 desktop parity.
     */
    fun brandsForCategory(category: String, subType: String = ""): List<String> = when (category) {
        "کامپیوتر" -> when (subType) {
            "سرور" -> serverBrands
            "کیس" -> caseBrands
            else -> listOf("Master Tech", "SimAva", "ThinAva", "Hatron", "HST", "Univo")
        }
        "مانیتور" -> listOf("Samsung", "LG", "MSI", "Univo")
        "چاپگر" -> listOf("HP", "G&B", "Gplus")
        "اسکنر" -> listOf("Kodak", "Avision")
        "تلفن VoIP" -> listOf("Yealink", "Fanvil")
        "تبلت و لپ‌تاپ" -> listOf("Lenovo", "HP", "Asus", "Dell", "Samsung", "Acer", "Apple", "Microsoft")
        "فکس" -> listOf("Canon")
        "UPS" -> listOf("Faratel", "APC", "Pernik", "Hazhir Sanat", "Alef-Ba", "Master")
        "تجهیزات شبکه" -> when (subType) {
            "سوئیچ" -> listOf("Cisco", "HP Aruba", "MikroTik", "D-Link", "TP-Link", "Ubiquiti")
            "روتر" -> listOf("MikroTik", "Cisco", "Ubiquiti", "TP-Link", "D-Link")
            "سرور" -> serverBrands
            "مودم" -> listOf("D-Link", "TP-Link", "Huawei", "UTel", "Cisco", "Zyxel")
            "ذخیره‌ساز NAS" -> listOf("QNAP", "Synology", "WD", "Asustor")
            "ویپ Gateway" -> listOf("Grandstream", "NewRock", "Dinstar", "Yeastar", "Cisco", "Sangoma")
            "KVM سوییچ" -> listOf("ATEN", "D-Link", "TP-Link", "TRENDnet", "UGREEN")
            "رک" -> listOf("HPix", "Kaveh", "Nexans")
            else -> listOf(
                "Cisco", "MikroTik", "HP Aruba", "HP", "Dell", "Lenovo", "Supermicro",
                "D-Link", "TP-Link", "Huawei", "UTel", "Zyxel",
                "QNAP", "Synology", "WD", "Asustor",
                "Grandstream", "NewRock", "Dinstar", "Yeastar", "Sangoma",
                "ATEN", "TRENDnet", "UGREEN", "Ubiquiti", "HPix", "Kaveh", "Nexans"
            )
        }
        else -> listOf("HP", "Samsung", "LG", "Sony", "Hikvision", "Dahua")
    }

    /**
     * Brand-specific real-world default models (exact v1.6 desktop parity).
     * Key format in ConfigOptionEntity: category = OPT_MODEL, itemGroup = "$assetCategory | $brand"
     */
    val defaultBrandModels: Map<String, Map<String, List<String>>> = mapOf(
        "کامپیوتر" to mapOf(
            "Master Tech" to listOf("MP500", "MP600"),
            "SimAva" to listOf("E850", "F810", "M810"),
            "ThinAva" to listOf("J1900"),
            "Hatron" to listOf("Compact", "Spark"),
            "HST" to emptyList(),
            "Univo" to listOf("U3160", "UR1H610", "UR1K3500S")
        ),
        "کیس" to mapOf(
            "Green" to listOf("Ava Plus")
        ),
        "مانیتور" to mapOf(
            "Samsung" to listOf("N1750", "E1945 NX Plus", "S20B315B Plus", "S20C325B Plus", "S20H315B Plus"),
            "LG" to listOf("1750", "1752", "1752S", "1755S", "20MP38HB", "20MP48A", "22MK400H"),
            "MSI" to listOf("G244F (3BB4)", "MD2412P (3PA5)", "PRO MP251 (3PC2)", "PRO MP252 (3PC4)"),
            "Univo" to listOf("UM2421")
        ),
        "چاپگر" to mapOf(
            "HP" to listOf(
                "LaserJet P2014",
                "LaserJet P2015",
                "LaserJet P2015d",
                "LaserJet P2035",
                "LaserJet P2055",
                "LaserJet P2055d",
                "LaserJet Pro 400 (M401dn)",
                "LaserJet Pro M402dn",
                "LaserJet Pro M501"
            ),
            "G&B" to listOf("1402DN"),
            "Gplus" to listOf("G123DN")
        ),
        "اسکنر" to mapOf(
            "Kodak" to listOf("i2600", "i2620"),
            "Avision" to listOf("AD230", "AD240", "AD250", "AD340", "AD345", "AD545", "AD570", "AV332U")
        ),
        "تلفن VoIP" to mapOf(
            "Yealink" to listOf("T19", "T21E2", "T21P E2", "T30", "T31"),
            "Fanvil" to listOf("X3SG Lite")
        ),
        "تبلت و لپ‌تاپ" to mapOf(
            "Lenovo" to listOf("ThinkPad E14", "ThinkPad E15", "ThinkPad T14", "IdeaPad 3", "V15 G3"),
            "HP" to listOf("ProBook 450 G8", "ProBook 450 G9", "EliteBook 840 G8", "250 G8"),
            "Asus" to listOf("ExpertBook B1", "VivoBook 15", "ZenBook 14"),
            "Dell" to listOf("Latitude 3520", "Latitude 5420", "Vostro 3510"),
            "Samsung" to listOf("Galaxy Tab A8", "Galaxy Tab S9 FE", "Galaxy Tab Active4 Pro"),
            "Acer" to listOf("Aspire 5", "TravelMate P2", "Extensa 15")
        ),
        "فکس" to mapOf(
            "Canon" to listOf("MF4870dn")
        ),
        "UPS" to mapOf(
            "Faratel" to listOf("SDC1000", "SDC1500", "SDC2000", "DSS3000", "SST1000", "SP650"),
            "APC" to listOf("Back-UPS 1100VA", "Back-UPS 1400VA", "Smart-UPS 1500VA", "Smart-UPS 3000VA"),
            "Pernik" to listOf("PR1000", "PR1500", "PR2000", "PR3000 Online"),
            "Hazhir Sanat" to listOf("HS-1000", "HS-2000", "HS-3000 Online"),
            "Alef-Ba" to listOf("AB-1000", "AB-2000", "AB-3000")
        ),
        "تجهیزات شبکه" to mapOf(
            "Cisco" to listOf(
                "Catalyst 2960-X 24P", "Catalyst 2960-X 48P", "Catalyst 9200L-24P", "SG350-28",
                "ISR 4321", "ISR 1100", "RV340",
                "887VA", "897VA",
                "VG204XM", "VG224", "SPA8000"
            ),
            "MikroTik" to listOf("RB2011UiAS-RM", "RB3011UiAS-RM", "CRS326-24G-2S+", "CRS328-24P-4S+", "hEX RB750Gr3", "CCR1009", "CCR2004-16G-2S+"),
            "HP Aruba" to listOf("Aruba 2530-24G", "Aruba 2930F-24G", "Instant On 1930 24G"),
            "Ubiquiti" to listOf("UniFi Switch 24", "EdgeRouter X", "EdgeRouter 4"),
            "HP" to listOf("ProLiant G5", "ProLiant G8"),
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
            "QNAP" to listOf("TS-233", "TS-431P3", "TS-453D", "TS-464", "TS-664", "TS-873A"),
            "Synology" to listOf("DS220+", "DS224+", "DS423+", "DS920+", "DS923+", "RS822+"),
            "WD" to listOf("My Cloud EX2 Ultra", "My Cloud PR4100", "My Cloud EX4100"),
            "Asustor" to listOf("Drivestor 2 AS1102T", "Lockerstor 4 AS6604T", "Nimbustor 4 AS5304T"),
            "Grandstream" to listOf("GXW4104 4-FXO", "GXW4108 8-FXO", "GXW4216 16-FXS", "HT814", "HT818"),
            "NewRock" to listOf("MX8G", "MX60E", "OM20G", "HX4G"),
            "Dinstar" to listOf("DAG1000-4O", "DAG1000-8O", "DAG2000-16S", "DAG2000-24S"),
            "Yeastar" to listOf("TA410 4-FXO", "TA810 8-FXO", "TA800 8-FXS", "TG400"),
            "Sangoma" to listOf("Vega 60G 4-FXO", "Vega 60G 8-FXO", "Vega 100G"),
            "ATEN" to listOf("CS1308 8-Port", "CS1316 16-Port", "CS1708A", "CL1008M Rack LCD", "CS62US"),
            "TRENDnet" to listOf("TK-803R 8-Port", "TK-1603R 16-Port", "TK-207K"),
            "UGREEN" to listOf("CM206", "CM194", "CM293"),
            "HPix" to listOf("Rack 42U", "Rack 27U", "Rack 12U Wall", "Rack 9U Wall"),
            "Kaveh" to listOf("Rack 42U", "Rack 27U", "Rack 12U"),
            "Nexans" to listOf("Rack 42U", "Rack 24U", "Rack 9U")
        )
    )

    /**
     * Subtype-scoped models for Network Equipment & Server so multi-role brands (Cisco, D-Link, TP-Link, HP)
     * surface only the relevant models when a specific subtype (Server, Modem, Switch, VoIP Gateway, KVM, etc.) is active.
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
        "سرور" to serverBrandModels,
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
        if ((category == "کامپیوتر" || category == "تجهیزات شبکه") && subType == "سرور") {
            return serverBrandModels.entries
                .firstOrNull { it.key.equals(brand.trim(), ignoreCase = true) }
                ?.value
                .orEmpty()
        }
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
        "چاپگر", "فکس" -> listOf(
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
