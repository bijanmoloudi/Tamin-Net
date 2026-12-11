# راهنمای کامل آپدیت هم‌ترازی نسخه موبایل اندروید (Tamin-Net v1.6)

> **مخزن هدف:** `https://github.com/bijanmoloudi/Tamin-Net` (بر پایه کامیت فعلی `8b79b47`)
> **هم‌ترازی با:** نسخه **دسکتاپ ویندوز `1.6.0`**
>
> ### خلاصه تغییرات این آپدیت (بسته یکپارچه نسخه `1.6`):
> 1. **نود مشترک Voice+Data (عبور کامپیوتر/لپ‌تاپ از پورت PC تلفن VoIP / Pass-Through):** تشخیص دقیق تجهیز اصلی دیتا در برابر تلفن VoIP عبوری، نمایش تفکیک‌شده هر دو بخش (شامل **IP تلفن VoIP** با برچسب `DHCP` / `DHCP · IP` و دکمه کپی) در بازرس پورت و ویرایش نود، و حفظ انحصاری بودن چاپگرها و تجهیزات شبکه.
> 2. **حالت آدرس‌دهی `خودکار (DHCP)` / `دستی (Static)` همراه با IP اختیاری در حالت DHCP:** ذخیره به‌شکل `"DHCP"` یا `"DHCP:172.31.x.y"` و نمایش `DHCP` یا `DHCP · 172.31.x.y`. متن راهنمای زیر فیلد ساده و کاربردی باشد (بدون عبارت گیج‌کننده تداخل IP): `اختیاری — در صورت تمایل برای دسترسی از راه دور، آخرین IP فعلی یا رزروشده را ثبت کنید.` (در پس‌زمینه، `DHCP` همچنان از هشدار تداخل IP مستثنی می‌ماند).
> 3. **فیلد دستی و اختیاری «نام سیستم در شبکه / دامنه (Hostname)» (`hostName`) با چیدمان فشرده:** نمایش در کنار «نحوه دریافت IP» (در یک ردیف ۲ستونه در صفحات عریض یا بخش فشرده بدون اشغال ۲ ردیف مجزا)، Placeholder دقیقاً **`WS-کدملی`**، دکمه **کپی تک‌کلیکی**، جستجو، اکسل و همگام‌سازی USB.
>    - **قانون اکید:** هیچ‌گونه اسکن شبکه، DNS Lookup، Ping، اتصال به Active Directory یا دسترسی ادمین پیاده‌سازی **نشود**؛ این فیلد صرفاً دستی و اختیاری است.
> 4. **تغییر عنوان «نام کیس» به «برند کیس»** در تمام فرم‌ها، جزئیات، پیش‌فرض‌ها و خروجی اکسل (نام ستون دیتابیس و کلید JSON همچنان `caseName` باقی می‌ماند).
> 5. **الزام وجود «همکار تحویل‌گیرنده» برای تجهیزات متصل به نود شبکه:** هیچ تجهیزی بدون تحویل‌گیرنده یا با وضعیت `موجود در انبار` / `اسقاطی` نباید بتواند به نود شبکه متصل شود (هم در فرم‌ها و هم در `AssetRepository`).
> 6. **مدیریت هوشمند شماره داخلی VoIP (وابسته به همکار نه سخت‌افزار تلفن):** داخلی مؤثر هر تلفن VoIP ابتدا از پروفایل همکار تحویل‌گیرنده (`employee.extensionNumber`) خوانده شود تا با جابجایی پرسنل نیاز به ویرایش دستی گوشی نباشد؛ فیلد `voipExtension` روی تجهیز تلفن فقط به‌صورت اختیاری («داخلی عمومی (اختیاری)») برای تلفن‌های بدون تحویل‌گیرنده (عمومی/مشترک) نمایش داده شود.
> 7. **تفکیک «واحدهای پرسنلی» از «اتاق‌های فنی و انبارها»:** اتاق‌هایی مانند `اتاق برق`، `اتاق سرور`، `انبار فناوری اطلاعات` و `انبار راکد و اسقاط` نباید در فیلتر واحد پرسنل، انتخاب واحد فرم همکار و اکسل نمونه پرسنل نمایش داده شوند (ولی در اموال، نودهای شبکه و مدیریت واحدها/اتاق‌ها همچنان حضور دارند و با تگ «اتاق فنی» / «انبار» مشخص می‌شوند).
> 8. **منوی عملیات با عنوان فارسی + دیالوگ «مشاهده جزئیات» فقط‌خواندنی در تمام بخش‌ها:** جایگزینی آیکون‌های شلوغ و بدون توضیح با منوی `عملیات` (دارای آیکون و عنوان فارسی) و افزودن نمای فقط‌خواندنی «مشاهده جزئیات» برای اموال، پورت شبکه، تیکت تعمیرات و کالای مصرفی تا کاربر برای دیدن اطلاعات مجبور به زدن «ویرایش» نشود.
> 9. **سمت‌های مستمری، یکسان‌سازی `اداری و دبیرخانه` و اکسل نمونه پویا:** افزودن `مسئول واحد مستمری` و `کارشناس مستمری` زیر دسته `مستمری ها`، تبدیل دسته `اداری و پشتیبانی` به `اداری و دبیرخانه`، و تضمین خواندن زنده آخرین واحدهای پرسنلی و سمت‌های دیتابیس هنگام دانلود اکسل نمونه پرسنل.
> 10. **تم پیش‌فرض برنامه:** اطمینان از اینکه تم پیش‌فرض نصب تازه **`AppThemePalette.TAMIN_BLUE` (آبی تأمین)** باقی بماند.
>
> ### قوانین حیاتی نسخه و حفظ داده‌های کاربر:
> - **نسخه برنامه ثابت می‌ماند:** در `app/build.gradle.kts` مقادیر `versionCode = 16` و `versionName = "1.6"` **تغییر نکنند**.
> - **نسخه پروتکل همگام‌سازی USB ثابت می‌ماند:** `SCHEMA_VERSION = 9` در `BranchBackupHelper.kt` ثابت بماند (فیلد `hostName` به‌صورت اختیاری با پیش‌فرض `""` خوانده و نوشته می‌شود).
> - **مهاجرت دیتابیس Room کاملاً امن (بدون پاک شدن اطلاعات):** نسخه Room از `11` به `12` با `MIGRATION_11_12` ارتقا می‌یابد و تمام داده‌های فعلی کاربر ۱۰۰٪ حفظ می‌شوند.

---

## گام ۱: افزودن ستون `hostName` و Migration امن (`11 → 12`)

### ۱.۱ `app/src/main/java/com/example/data/local/entities/Assets.kt`
- کامنت خط `42` را به `// برند کیس (مخصوص کیس)` به‌روزرسانی کنید (نام فیلد `caseName` دست‌نخورده بماند).
- فیلد جدید زیر را کنار `networkNode` / `ipAddress` اضافه کنید:
```kotlin
val hostName: String = "",             // نام سیستم در شبکه / دامنه (Hostname — دستی و اختیاری)
```

### ۱.۲ `app/src/main/java/com/example/data/local/entities/NetworkNodes.kt`
- فیلد جدید زیر را کنار `ipAddress` اضافه کنید:
```kotlin
val hostName: String = "",
```

### ۱.۳ `app/src/main/java/com/example/data/local/AppDatabase.kt`
- در `@Database(...)` خط `32` مقدار `version = 11` را به `version = 12` تغییر دهید.
- `MIGRATION_11_12` را اضافه کنید و در `addMigrations(...)` ثبت کنید:

```kotlin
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
```
- در `getDatabase(...)` حتماً `MIGRATION_11_12` را به `.addMigrations(..., MIGRATION_10_11, MIGRATION_11_12)` اضافه کنید.

---

## گام ۲: به‌روزرسانی `BranchPresets.kt` (DHCP، Hostname، تفکیک اتاق‌های فنی، سمت‌های مستمری و `اداری و دبیرخانه`)

**مسیر فایل:** `app/src/main/java/com/example/utils/BranchPresets.kt`

### ۲.۱ یکسان‌سازی دسته‌های سمت و افزودن ۲ سمت مستمری (خطوط `140` تا `240`)
1. در `jobRoleCategories` (خط `144`): `"اداری و پشتیبانی"` را به **`"اداری و دبیرخانه"`** تغییر دهید.
2. در `jobRoleGroups` (خطوط `157` تا `168`):
   - کلید `"اداری و پشتیبانی"` را به **`"اداری و دبیرخانه"`** تغییر دهید.
   - گروه **`"مستمری ها" to listOf("مسئول واحد مستمری", "کارشناس مستمری")`** را اضافه کنید (مجموعاً ۲۲ سمت پیش‌فرض — کاملاً هم‌تراز با دسکتاپ).
3. در `resolveJobRoleCategory` (خط `183`):
   ```kotlin
   return when (cleanGroup) {
       "امور فنی مستمری‌ها", "مستمری‌ها" -> "مستمری ها"
       "درآمد و حق بیمه" -> "وصول حق بیمه"
       "اداری و پشتیبانی", "اداری" -> "اداری و دبیرخانه"
       else -> cleanGroup
   }
   ```
4. در `inferJobRoleCategoryFromTitle` (خط `205`): به جای `"اداری و پشتیبانی"` مقدار **`"اداری و دبیرخانه"`** برگردانده شود و شرط `"اداری"` قبل از `"دبیرخانه"` بررسی شود.
5. در `suggestedRolesForUnit` (خط `230`):
   ```kotlin
   if (u.contains("اداری") || u.contains("پشتیبانی") || u.contains("انبار")) add("اداری و دبیرخانه")
   if (u.contains("دبیرخانه") || u.contains("بایگانی") || u.contains("اسناد")) {
       if (u.contains("اداری")) add("اداری و دبیرخانه") else add("دبیرخانه و بایگانی")
   }
   ```

### ۲.۲ افزودن توابع کمکی DHCP، Pass-Through، Hostname و تفکیک واحدهای پرسنلی در `BranchPresets`

این ثابت و توابع را به `object BranchPresets` اضافه کنید (کاملاً هم‌تراز با `src/utils/format.ts` دسکتاپ):

```kotlin
const val DHCP_IP_VALUE = "DHCP"
private const val DHCP_IP_PREFIX = "DHCP:"

fun isDhcpIp(value: String?): Boolean {
    val clean = value?.trim().orEmpty()
    return clean.equals(DHCP_IP_VALUE, ignoreCase = true) ||
        clean.startsWith(DHCP_IP_PREFIX, ignoreCase = true)
}

fun extractDhcpOptionalIp(value: String?): String {
    val clean = value?.trim().orEmpty()
    if (!clean.startsWith(DHCP_IP_PREFIX, ignoreCase = true)) return ""
    return clean.substring(DHCP_IP_PREFIX.length).trim()
}

fun composeDhcpIp(optionalIp: String? = null): String {
    val clean = optionalIp?.trim().orEmpty()
    if (clean.isBlank() || clean.equals(DHCP_IP_VALUE, ignoreCase = true)) return DHCP_IP_VALUE
    val stripped = if (clean.startsWith(DHCP_IP_PREFIX, ignoreCase = true)) {
        clean.substring(DHCP_IP_PREFIX.length).trim()
    } else clean
    return if (stripped.isBlank()) DHCP_IP_VALUE else "$DHCP_IP_PREFIX$stripped"
}

fun normalizeIpValue(value: String?): String {
    val clean = value?.trim().orEmpty()
    if (clean.isBlank()) return ""
    return if (isDhcpIp(clean)) composeDhcpIp(extractDhcpOptionalIp(clean)) else clean
}

fun formatIpDisplay(value: String?): String {
    val clean = value?.trim().orEmpty()
    if (clean.isBlank()) return ""
    if (isDhcpIp(clean)) {
        val opt = extractDhcpOptionalIp(clean)
        return if (opt.isNotBlank()) "DHCP · $opt" else "DHCP"
    }
    return clean
}

fun isVoipPhoneCategory(category: String): Boolean = category.trim() == "تلفن VoIP"

fun supportsVoipPassThrough(category: String): Boolean {
    val c = category.trim()
    return c == "کامپیوتر" || c == "تبلت و لپ‌تاپ"
}

fun supportsHostName(category: String, computerType: String = ""): Boolean {
    val c = category.trim()
    if (c == "کامپیوتر" || c == "تبلت و لپ‌تاپ") return true
    return computerType.trim() == "سرور"
}

fun normalizeHostName(value: String?): String {
    return DateUtils.toEnglishDigits(value?.trim().orEmpty())
        .replace(Regex("\\s+"), "-")
        .uppercase(Locale.US)
}

fun defaultIsDhcpForAsset(
    category: String,
    computerType: String = "",
    hasSecondarySubnet: Boolean = false
): Boolean {
    val c = category.trim()
    if (isVoipPhoneCategory(c)) return true
    if (supportsVoipPassThrough(c)) {
        if (computerType.trim() == "سرور") return false
        return !hasSecondarySubnet
    }
    return false
}

/**
 * تشخیص اتاق‌های فنی و انبارها که پرسنل مستقری در آن‌ها ثبت نمی‌شود
 * (در فیلتر پرسنل، انتخاب واحد همکار و اکسل نمونه پرسنل حذف می‌شوند؛
 * ولی برای اموال و نودهای شبکه همچنان در دسترس هستند).
 */
private val NON_PERSONNEL_LOCATION_KEYWORDS = listOf(
    "اتاق برق",
    "اتاق سرور",
    "اتاق رک",
    "رک سوئیچ",
    "انبار",
    "تأسیسات",
    "تاسیسات",
    "موتورخانه",
    "بایگانی راکد",
    "آبدارخانه"
)

fun isNonPersonnelLocation(location: LocationEntity): Boolean {
    if (location.isStorage) return true
    val normalized = location.name.trim()
        .replace('ي', 'ی')
        .replace('ك', 'ک')
    return NON_PERSONNEL_LOCATION_KEYWORDS.any { kw ->
        normalized.contains(kw)
    }
}

/**
 * استخراج شماره داخلی مؤثر یک تلفن VoIP:
 * اولویت اول با شماره داخلی ثبت‌شده در پروفایل همکار تحویل‌گیرنده است؛
 * در صورت نبود تحویل‌گیرنده (تلفن عمومی/مشترک)، از voipExtension تجهیز استفاده می‌شود.
 */
fun resolveEffectiveVoipExtension(
    asset: Assets,
    employeesById: Map<Long, EmployeeEntity>
): String {
    val empExt = asset.currentEmployeeId?.let { employeesById[it]?.extensionNumber?.trim() }.orEmpty()
    return empExt.ifBlank { asset.voipExtension.trim() }
}
```

---

## گام ۳: همگام‌سازی USB (`BranchBackupHelper.kt`) با `hostName` و `DHCP:...`

**مسیر فایل:** `app/src/main/java/com/example/utils/BranchBackupHelper.kt`

1. در Export اموال (کنار خط `99`):
   ```kotlin
   put("hostName", a.hostName)
   put("ipAddress", BranchPresets.normalizeIpValue(a.ipAddress))
   ```
2. در Export نودها (کنار خط `189`):
   ```kotlin
   put("hostName", n.hostName)
   put("ipAddress", BranchPresets.normalizeIpValue(n.ipAddress))
   ```
3. در Parse/Import اموال (کنار خط `360`):
   ```kotlin
   val parsedIp = BranchPresets.normalizeIpValue(o.optString("ipAddress", ""))
   // ...
   hostName = BranchPresets.normalizeHostName(o.optString("hostName", "")),
   ipAddress = parsedIp,
   secondaryIpAddress = if (BranchPresets.isDhcpIp(parsedIp)) "" else parsedSecondaryIp,
   ```
4. در Parse/Import نودها (کنار خط `468`):
   ```kotlin
   val parsedNodeIp = BranchPresets.normalizeIpValue(o.optString("ipAddress", ""))
   // ...
   hostName = BranchPresets.normalizeHostName(o.optString("hostName", "")),
   ipAddress = parsedNodeIp,
   secondaryIpAddress = if (BranchPresets.isDhcpIp(parsedNodeIp)) "" else o.optString("secondaryIpAddress", ""),
   ```
5. `SCHEMA_VERSION` همچنان **`9`** بماند!

---

## گام ۴: بررسی تم پیش‌فرض، مستثنی کردن `DHCP` از تداخل IP و به‌روزرسانی `AppViewModel.kt`

### ۴.۱ تأیید تم پیش‌فرض «آبی تأمین»
- در `app/src/main/java/com/example/ui/theme/Theme.kt` (خطوط `80`، `96`، `405`) و `AppViewModel.kt` (خط `71`) مطمئن شوید پیش‌فرض همچنان **`AppThemePalette.TAMIN_BLUE`** است تا در اولین اجرای برنامه همواره با آبی تأمین باز شود.

### ۴.۲ `app/src/main/java/com/example/viewmodel/AppViewModel.kt`
1. **در بلوک `ipConflicts` (خطوط `431` تا `465`):**
   هر دو حلقه `assets.forEach` و `nodes.forEach` باید با `!BranchPresets.isDhcpIp(it)` فیلتر شوند تا نه `"DHCP"` و نه `"DHCP:172.31.x.y"` هیچ‌گاه باعث هشدار تداخل IP نشوند.
2. **در `updateNodeDetails` (خطوط `569` تا `603`):**
   - پارامترهای اختیاری `voipAssetId: Long? = null` و `hostName: String = ""` را اضافه کنید و از `BranchPresets.normalizeIpValue(ip)` استفاده کنید.
   - **اعتبارسنجی تحویل‌گیرنده (بند ۷):** قبل از اتصال `connectedAssetId` یا `voipAssetId` به نود، بررسی کنید تجهیز انتخاب‌شده دارای `currentEmployeeId != null || currentEmployeeName.isNotBlank()` و وضعیت مجاز (غیر از `موجود در انبار` و `اسقاطی`) باشد؛ در غیر این صورت پیام خطا با `showToast(...)` نمایش داده و ذخیره متوقف شود.
3. **در `exportEmployeeImportTemplate` و `exportEmployeeCsvTemplate` (خطوط `993–1045`):**
   - فهرست واحدها را قبل از ارسال به `EmployeeImportHelper` با **`filter { !BranchPresets.isNonPersonnelLocation(it) }`** فیلتر کنید تا اتاق برق، اتاق سرور و انبارها در اکسل نمونه پرسنل نیایند.
   - فهرست سمت‌ها را به‌صورت زنده از دیتابیس (`repository.getAllOptionsOnce().filter { it.category == BranchPresets.OPT_JOB_ROLE }`) بخوانید و فایل قبلی را قبل از ساخت نسخه تازه حذف کنید تا همیشه آخرین تغییرات کاربر در اکسل نمونه باشد.

---

## گام ۵: بازنویسی نود مشترک Voice+Data و قوانین تحویل‌گیرنده در `AssetRepository.kt`

**مسیر فایل:** `app/src/main/java/com/example/data/repository/AssetRepository.kt`

1. **قانون الزام تحویل‌گیرنده برای اتصال به نود شبکه:**
   - در `saveAsset`: اگر `asset.isNetworkEnabled && asset.networkNode.isNotBlank()` باشد و تجهیز فاقد `currentEmployeeId`/`currentEmployeeName` یا دارای وضعیت `موجود در انبار` یا `اسقاطی` باشد، اجازه ثبت نود داده نشود (یا Exception با پیام فارسی مناسب برگردانده شود و در UI جلوگیری گردد).
   - در `transferAsset`: اگر تجهیز به انبار بازگردانده یا اسقاط می‌شود (`موجود در انبار` / `اسقاطی` یا بدون تحویل‌گیرنده)، اتصال آن به نود شبکه به‌صورت خودکار آزاد (`networkNode = ""`) و نود قبلی `reconcileNetworkNode` شود.
2. **افزودن `reconcileNetworkNode(branchId, nodeCode)`:**
   - تمام اموال متصل به `nodeCode` را بخوانید.
   - `voipAsset = linkedAssets.firstOrNull { BranchPresets.isVoipPhoneCategory(it.category) }`
   - `primaryAsset = linkedAssets.firstOrNull { !BranchPresets.isVoipPhoneCategory(it.category) }`
   - `displayAsset = primaryAsset ?: voipAsset` (تجهیز دیتا همیشه تجهیز اصلی نود است و تلفن VoIP به‌عنوان تجهیز عبوری همراه آن نگهداری می‌شود؛ اگر فقط تلفن روی نود باشد، خود تلفن نمایش داده می‌شود).
   - روی رکورد `NetworkNodes` مقادیر `connectedAssetId`، `connectedDeviceTitle`، `ipAddress` (نرمال‌شده با `normalizeIpValue`)، `secondaryIpAddress`، `hostName` و `locationOrUser` از روی `displayAsset` ثبت شوند.
3. **اصلاح `syncNetworkNodeForAsset` و `deleteAsset`:**
   - هم‌زیستی روی یک نود فقط بین `(تلفن VoIP)` و `(کامپیوتر یا تبلت و لپ‌تاپ)` مجاز است.
   - در `deleteAsset`: ابتدا `db.assetDao().deleteAsset(asset)` و سپس `freeNodeForAsset(...)` اجرا شود تا در نود مشترک، تجهیز همراه باقی بماند.
4. **در `updateNode(node: NetworkNodes, voipAssetId: Long? = null)`:**
   - اگر `connectedAssetId != null` باشد، `ipAddress`، `secondaryIpAddress` و `hostName` روی آن `Assets` نیز همگام شوند.
   - اگر `voipAssetId != null` باشد و تجهیز اصلی از Pass-Through پشتیبانی کند، روی تلفن VoIP مقدار `networkNode = node.nodeCode` و `isNetworkEnabled = true` ثبت شود.

---

## گام ۶: به‌روزرسانی فرم‌ها و دیالوگ‌ها (`AssetEditDialog.kt`، `AssetTransferDialog.kt`، `EditNodeDialog.kt`، `EmployeeDialog.kt`)

### ۶.۱ تغییر «نام کیس» به «برند کیس»
- `AssetEditDialog.kt` خط `752`: `RequiredFieldLabel("نام کیس")` ← **`RequiredFieldLabel("برند کیس")`**
- `AssetEditDialog.kt` خط `1130`: `"لطفاً نام کیس را انتخاب یا وارد کنید."` ← **`"لطفاً برند کیس را انتخاب یا وارد کنید."`**
- `AssetDetailAndTimelineDialog.kt` خط `136`: `DetailPair("نام کیس", asset.caseName)` ← **`DetailPair("برند کیس", asset.caseName)`**
- `PresetsManagerScreen.kt` خطوط `649`, `671`, `695`, `696`: «نام کیس» ← «برند کیس» و «نام‌های کیس» ← «برندها و مدل‌های کیس».

### ۶.۲ اصلاحات کلیدی در `AssetEditDialog.kt`
1. **چیدمان فشرده برای «نحوه دریافت IP» و «نام سیستم (Hostname)»:**
   - به جای اشغال دو کارت/ردیف کامل و بلند، در بخش شبکه این دو مورد را به‌صورت فشرده (در عرض‌های کافی به‌صورت `Row` دوتایی کنار هم با `weight(1f)` و در گوشی‌های باریک به‌شکل دو ردیف فشرده داخل یک باکس واحد) قرار دهید.
   - Placeholder فیلد «نام سیستم در شبکه / دامنه (Hostname — اختیاری)» دقیقاً **`WS-کدملی`** باشد (نه هیچ مثال دیگر!).
   - دکمه کوچک کپی (`Icons.Rounded.ContentCopy`) کنار فیلد قرار گیرد.
2. **حالت `خودکار (DHCP)` با IP اختیاری و متن راهنمای ساده:**
   - برای `تلفن VoIP` (و کامپیوترهای شعبه غیر ادغامی) پیش‌فرض روی `خودکار (DHCP)` تنظیم شود و `isNetworkEnabled = true` باشد.
   - در حالت `DHCP` فیلد IP قفل نشود؛ با عنوان **«آخرین IP فعلی / رزرو DHCP (اختیاری)»** باز بماند و متن راهنمای زیر آن دقیقاً و به اختصار این باشد:
     > `اختیاری — در صورت تمایل برای دسترسی از راه دور، آخرین IP فعلی یا رزروشده را ثبت کنید.`
     *(هیچ اشاره‌ای به «تداخل IP» در این متن نباشد.)*
3. **مدیریت هوشمند شماره داخلی تلفن VoIP (خط `866`):**
   - وقتی `category == "تلفن VoIP"` است:
     - اگر همکار تحویل‌گیرنده انتخاب شده است، به جای تکرار فیلد ورودی، یک باکس راهنمای جمع‌وجور نشان دهید:
       - در صورت داشتن داخلی در پروفایل همکار: `داخلی فعال از پروفایل همکار: <شماره داخلی>` + توضیح کوتاه `با جابجایی همکار، داخلی به‌صورت خودکار به‌روز می‌شود.`
       - در صورت نبود داخلی روی همکار: `داخلی در پروفایل همکار ثبت نشده (از بخش پرسنل قابل ثبت است).`
     - اگر همکار تحویل‌گیرنده انتخاب **نشده** (تلفن عمومی/مشترک)، یک فیلد اختیاری کوچک با عنوان **`شماره داخلی عمومی (اختیاری — ویژه تلفن‌های بدون تحویل‌گیرنده)`** نمایش دهید.
4. **الزام انتخاب همکار تحویل‌گیرنده هنگام اتصال به نود شبکه:**
   - به محض اینکه کاربر یک `networkNode` انتخاب کند:
     - اگر وضعیت فعلی `موجود در انبار` بود، خودکار به `فعال - تحویل` تغییر کند.
     - برچسب بخش تحویل‌گیرنده با ستاره قرمز (`همکار تحویل‌گیرنده *`) برجسته شود و پیام راهنمای کوتاه `برای اتصال به نود شبکه، انتخاب تحویل‌گیرنده الزامی است.` نمایش داده شود.
   - در دکمه ذخیره، اگر `isNetworkEnabled && networkNode.isNotBlank()` است ولی تحویل‌گیرنده خالی است یا وضعیت `موجود در انبار` / `اسقاطی` است، ذخیره متوقف و خطای فارسی شفاف نمایش داده شود.
5. **انتخاب نود Pass-Through:**
   - نودهای قابل اشتراک با برچسب `A05 (VoIP)` یا `A05 (PC)` نمایش داده شوند و زیر نود انتخاب‌شده پیام اتصال عبوری نشان داده شود.

### ۶.۳ `EditNodeDialog.kt` و `AssetTransferDialog.kt`
- **در `EditNodeDialog.kt`:**
  - خلاصه بالای دیالوگ علاوه بر Hostname و IP اصلی، در صورت وجود تلفن VoIP عبوری روی این نود، ردیف **تلفن VoIP عبوری** (مدل، داخلی مؤثر و **IP تلفن با `formatIpDisplay`**) را نمایش دهد.
  - «نحوه دریافت IP» و «نام سیستم (Hostname)» (با Placeholder **`WS-کدملی`**) به‌صورت فشرده چیدمان شوند و متن راهنمای DHCP ساده باشد.
  - در هر دو منوی «اتصال به تجهیز اصلی» و «تلفن VoIP عبوری»، تجهیزاتی که فاقد تحویل‌گیرنده هستند یا وضعیت `موجود در انبار`/`اسقاطی` دارند قابل انتخاب نباشند (غیرفعال با برچسب `نیاز به تحویل‌گیرنده`).
- **در `AssetTransferDialog.kt`:**
  - همان سوییچ `DHCP / Static` با IP اختیاری، نودهای Pass-Through و قانون الزام تحویل‌گیرنده هنگام انتخاب نود شبکه اعمال شود.

### ۶.۴ `EmployeeDialog.kt` (خطوط `56` تا `82`)
- جایگزین کردن فیلتر `!it.isStorage` با **`!BranchPresets.isNonPersonnelLocation(it)`** در:
  - انتخاب واحد پیش‌فرض همکار جدید (`personnelLocations.firstOrNull()?.name ?: "اداری و دبیرخانه"`)
  - فهرست کشویی انتخاب واحد محل خدمت (`personnelLocations`، با این استثنا که اگر همکاری قبلاً روی یک اتاق خاص ثبت شده باشد همان یک مورد در لیست حفظ شود تا مقدار فعلی گم نشود).

---

## گام ۷: نمایش تفکیک‌شده نود مشترک (با IP تلفن VoIP)، منوی `عملیات` با عنوان فارسی و دیالوگ «مشاهده جزئیات»

### ۷.۱ `NetworkAndNodesScreen.kt` (به‌ویژه `NodeInspectorCard` خطوط `765` تا `950`)
1. **کارت پورت در شبکه:**
   - نمایش آیکون تلفن (`Icons.Rounded.Call`) برای نودهای مشترک Voice+Data.
   - نمایش `DHCP` یا `DHCP · <اکتت آخر>` و `node.hostName`.
2. **نمای فقط‌خواندنی بازرس پورت (`NodeInspectorCard`) — تفکیک شفاف دیتا و صوت:**
   - هنگام کلیک روی هر پورت، ابتدا این پنل/دیالوگ **فقط‌خواندنی** نمایش داده شود (دکمه «ویرایش تنظیمات پورت» جداگانه باشد).
   - اگر نود مشترک باشد (مثلاً `A01` دارای کامپیوتر و تلفن VoIP)، دو بخش مجزا و منظم زیر هم نمایش داده شود (بدون شلوغی):
     - **بخش دیتا (تجهیز اصلی):** کد اموال، عنوان تجهیز، تحویل‌گیرنده، Hostname (با کپی) و IP اصلی / ادغامی (با کپی).
     - **بخش صوت (تلفن VoIP عبوری / Pass-Through):** کد اموال، برند و مدل تلفن، داخلی فعال (از `resolveEffectiveVoipExtension`) و **آدرس IP تلفن VoIP** (`formatIpDisplay(voipAsset.ipAddress)` — اگر خالی بود `DHCP` — همراه با دکمه کپی در صورت وجود IP).
   - اگر فقط یک تجهیز روی پورت باشد، همان یک کارت تمیز نمایش داده شود.

### ۷.۲ `AssetCatalogScreen.kt` و `AssetDetailAndTimelineDialog.kt`
- **نمایش IP تلفن VoIP در لیست اموال:** برای هر تجهیز دارای `isNetworkEnabled` (از جمله تلفن VoIP که با `DHCP` ثبت شده)، `formatIpDisplay(asset.ipAddress)` (و در نبود IP برای VoIP، برچسب `DHCP`) در چیپ شبکه کارت دیده شود.
- **داخلی مؤثر VoIP:** در لیست و جزئیات اموال از `BranchPresets.resolveEffectiveVoipExtension(asset, employeesById)` استفاده شود.
- **منوی عملیات با عنوان فارسی (`عملیات ▾` / `DropdownMenu`):** روی کارت‌های اموال، به جای ردیف فشرده آیکون‌های بدون برچسب، یک دکمه اصلی **«مشاهده جزئیات»** (یا کلیک روی خود کارت) و یک دکمه منوی **«عملیات»** با `DropdownMenu` شامل آیکون + عنوان فارسی واضح (`مشاهده جزئیات`، `ویرایش مشخصات`، `انتقال / تغییر تحویل‌گیرنده`، `ثبت تعمیر / خرابی`، `کپی برای ثبت مشابه`، `حذف تجهیز`) قرار گیرد.
- **در `AssetDetailAndTimelineDialog.kt`:** بخش شبکه شامل `Hostname` (با کپی)، `IP` (با کپی)، نود پچ‌پنل و در صورت اشتراک نود، کارت کوچک نمایش تجهیز همراه (تلفن VoIP عبوری همراه با IP و داخلی، یا کامپیوتر متصل به پورت PC تلفن) باشد.

### ۷.۳ `EmployeesScreen.kt` و `LocationsScreen.kt`
- **در `EmployeesScreen.kt`:**
  - فیلتر واحد بالای صفحه را به **`همه واحدهای پرسنلی`** تغییر دهید و فهرست گزینه‌های آن را با `!BranchPresets.isNonPersonnelLocation(loc)` فیلتر کنید (با حفظ اتاق‌هایی که احیاناً همکار ثبت‌شده دارند) تا «اتاق برق»، «اتاق سرور» و «انبارها» لیست فیلتر پرسنل را شلوغ نکنند.
  - اکشن‌های هر کارت همکار در منوی **`عملیات`** با آیکون و عنوان فارسی (`مشاهده پرونده و اموال`، `ویرایش مشخصات`، `حذف همکار`) قرار گیرند.
- **در `LocationsScreen.kt`:**
  - روی کارت هر واحد/اتاق، برچسب شفاف نوع فضا نمایش داده شود:
    - اگر `loc.isStorage`: برچسب **`انبار`**
    - else if `BranchPresets.isNonPersonnelLocation(loc)`: برچسب **`اتاق فنی`**
    - else: برچسب **`واحد پرسنلی`**

### ۷.۴ افزودن دیالوگ «مشاهده جزئیات» و منوی `عملیات` در `MaintenanceScreen.kt` و `ConsumablesScreen.kt`
- **`MaintenanceScreen.kt`:** کلیک روی کارت تیکت یا انتخاب «مشاهده جزئیات» از منوی `عملیات` یک دیالوگ **فقط‌خواندنی** باز کند (شماره تیکت، وضعیت، اولویت، تجهیز مرتبط، گزارش‌دهنده، شرح مشکل، اقدامات انجام‌شده، هزینه و تاریخ‌ها + دکمه رفتن به ویرایش).
- **`ConsumablesScreen.kt`:** کلیک روی کارت کالای مصرفی یا انتخاب «مشاهده جزئیات» از منوی `عملیات` یک دیالوگ **فقط‌خواندنی** باز کند (سریال، نام کالا، دسته‌بندی، موجودی فعلی و حداقل، وضعیت انبار، توضیحات و دسترسی به ثبت ورود/خروج یا ویرایش).

---

## گام ۸: اکسل‌ها (`ExcelExportHelper.kt` و `EmployeeImportHelper.kt`)

### ۸.۱ `app/src/main/java/com/example/utils/ExcelExportHelper.kt`
1. خطوط `85` و `91`: `"برند / نام کیس"` ← **`"برند / برند کیس"`**.
2. به ستون‌های خروجی اموال و خروجی شبکه ستون **`"نام سیستم (Hostname)"`** را اضافه کنید.
3. در چاپ ستون IP از `BranchPresets.formatIpDisplay(ip).ifBlank { "---" }` استفاده کنید.
4. در خروجی اموال برای تلفن VoIP از `resolveEffectiveVoipExtension` استفاده شود.
5. در `buildNetworkSheet`: در ستون «دستگاه متصل» اگر نود دارای تلفن VoIP عبوری باشد، علاوه بر عنوان کامپیوتر، اطلاعات تلفن VoIP (داخلی مؤثر + `formatIpDisplay(voip.ipAddress)`) نیز درج شود.

### ۸.۲ `app/src/main/java/com/example/utils/EmployeeImportHelper.kt`
- قبل از نوشتن فایل نمونه اکسل/CSV، فایل قدیمی در `exportDir` حذف شود تا نسخه کش‌شده باز نشود.
- فهرست واحدهای شیت `Lists` فقط شامل **واحدهای پرسنلی زنده دیتابیس** (`!isNonPersonnelLocation`) و فهرست سمت‌ها شامل **آخرین سمت‌های زنده دیتابیس** (شامل `مسئول واحد مستمری`، `کارشناس مستمری` و دسته `اداری و دبیرخانه`) باشد.

---

## چک‌لیست تست نهایی قبل از بیلد APK (نسخه `1.6`)

1. **تم پیش‌فرض:** در نصب تازه، تم **`آبی تأمین (TAMIN_BLUE)`** فعال باشد.
2. **چیدمان فرم شبکه و Hostname:** «نحوه دریافت IP» و «نام سیستم (Hostname)» چیدمان فشرده داشته باشند، Placeholder دقیقاً **`WS-کدملی`** باشد و متن زیر DHCP ساده و بدون اشاره به «تداخل IP» باشد.
3. **الزام تحویل‌گیرنده برای نود شبکه:** ثبت یا اتصال تجهیز بدون تحویل‌گیرنده یا موجود در انبار به نود شبکه مسدود شود و پیام فارسی شفاف نمایش دهد.
4. **داخلی VoIP هوشمند:** تلفن VoIP تحویل‌داده‌شده به همکار، داخلی را خودکار از پروفایل همکار بخواند؛ تلفن بدون تحویل‌گیرنده فیلد اختیاری «داخلی عمومی» داشته باشد.
5. **نود مشترک `A01` (کامپیوتر + تلفن VoIP):** در بازرس پورت، «بخش دیتا (تجهیز اصلی)» و «بخش صوت (تلفن VoIP عبوری)» به‌صورت تفکیک‌شده همراه با **IP تلفن VoIP** (`DHCP` / `DHCP · IP`) نمایش داده شوند و در لیست اموال نیز IP/DHCP تلفن دیده شود.
6. **منوی `عملیات` و «مشاهده جزئیات»:** در اموال، نود شبکه، پرسنل، تعمیرات و مصرفی‌ها، مشاهده جزئیات فقط‌خواندنی بدون ورود به فرم ویرایش ممکن باشد و دکمه‌های عملیات با عنوان فارسی در منو باشند.
7. **فیلتر واحد پرسنل و اکسل نمونه:** «اتاق برق»، «اتاق سرور» و «انبارها» در فیلتر پرسنل، فرم همکار و اکسل نمونه پرسنل نیایند؛ ولی در اموال و شبکه در دسترس باشند.
8. **سمت‌های مستمری، `اداری و دبیرخانه` و `برند کیس`:** مهاجرت `11 → 12` بدون پاک شدن داده اجرا شود و همگام‌سازی USB با دسکتاپ `1.6.0` (`SCHEMA_VERSION = 9`) بدون خطا انجام گیرد.
9. **کنترل نسخه:** `versionCode = 16` و `versionName = "1.6"` در `app/build.gradle.kts` ثابت باقی مانده باشد.
