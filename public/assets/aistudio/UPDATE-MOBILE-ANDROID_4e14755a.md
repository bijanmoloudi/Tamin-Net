# دستورالعمل اصلاح باگ‌ها و همسان‌سازی کامل نسخه موبایل اندروید «تأمین نت» (`Tamin-Net`) با نسخه دسکتاپ ویندوز

این سند بر اساس بررسی دقیق مهندسی، دیباگ و مقایسه هم‌زمان کدهای دو پروژه `mobile/Tamin-Net` (v1.6 - Kotlin + Jetpack Compose + Room) و `desktop/TaminNet-Windows` (v1.6.0 - Electron + Express + sql.js + React) تهیه شده است.
لطفاً تمام موارد زیر را به ترتیب اولویت روی پروژه **موبایل اندروید** اعمال کنید تا باگ‌های بحرانی برطرف شده و هر دو نسخه از نظر داده، منطق تجاری، همگام‌سازی USB و رابط کاربری کاملاً هم‌تراز شوند.

---

## بخش ۱: باگ‌های بحرانی همگام‌سازی USB و یکپارچگی دیتابیس (فوری)

### ۱. باگ بحرانی `optBoolean` هنگام دریافت JSON از دسکتاپ در `BranchBackupHelper.kt`
- **فایل:** `app/src/main/java/com/example/utils/BranchBackupHelper.kt` (خطوط `270`, `271`, `341`)
- **علت باگ:** نسخه دسکتاپ فیلدهای `locations.isStorage`، `locations.isDefault` و `assets.isNetworkEnabled` را مستقیم از SQLite به صورت عدد `0` یا `1` صادر می‌کند. در اندروید تابع استاندارد `org.json.JSONObject.optBoolean(key, false)` برای مقادیر عددی `1` مقدار `false` برمی‌گرداند! در نتیجه پس از هر Sync یا بازیابی بکاپ دسکتاپ در موبایل، تمام انبارها `isStorage = false` و تمام تجهیزات شبکه `isNetworkEnabled = false` می‌شوند!
- **اصلاح مورد نیاز:**
  - تعریف یک تابع کمکی در `BranchBackupHelper.kt`:
    ```kotlin
    private fun JSONObject.optFlexBoolean(key: String, default: Boolean = false): Boolean {
        if (!has(key) || isNull(key)) return default
        return when (val v = opt(key)) {
            is Boolean -> v
            is Number -> v.toInt() != 0
            is String -> when (v.trim().lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> default
            }
            else -> default
        }
    }
    ```
  - جایگزینی `o.optBoolean("isStorage", false)`, `o.optBoolean("isDefault", false)` و `o.optBoolean("isNetworkEnabled", false)` با `o.optFlexBoolean(...)`.

### ۲. نبود ستون `updatedAt` روی موجودیت `Assets` (نادیده گرفته شدن ویرایش‌های مستقیم در Sync هوشمند)
- **فایل‌ها:** `Assets.kt`, `AppDatabase.kt`, `AssetRepository.kt`, `BranchBackupHelper.kt`
- **علت باگ:** در دسکتاپ جدول `assets` دارای ستون `updatedAt` است و هنگام ویرایش یا Sync به‌روز می‌شود. در موبایل `Assets` فقط `assignedDate` و `lastMaintenanceDate` دارد و `saveAsset` در حالت ویرایش هیچ‌کدام را تغییر نمی‌دهد. به همین دلیل در `mergeBranchPayload` (`AssetRepository.kt:1267`) مقایسه `maxOf(incAsset.assignedDate, incAsset.lastMaintenanceDate ?: 0L)` انجام می‌شود؛ اگر در دسکتاپ یا موبایل فقط شماره سریال، IP، رم، مادربورد، یادداشت یا وضعیت تجهیز ویرایش شود، در `SMART_MERGE` زمان تغییر برابر دیده شده و ویرایش نادیده گرفته می‌شود!
- **اصلاح مورد نیاز:**
  1. افزودن `val updatedAt: Long = System.currentTimeMillis()` به `Assets.kt`.
  2. ارتقای `AppDatabase` به `version = 11` و افزودن `MIGRATION_10_11`:
     ```kotlin
     val MIGRATION_10_11 = object : Migration(10, 11) {
         override fun migrate(db: SupportSQLiteDatabase) {
             db.execSQL("ALTER TABLE assets ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
             db.execSQL("UPDATE assets SET updatedAt = MAX(assignedDate, COALESCE(lastMaintenanceDate, 0))")
         }
     }
     ```
  3. در `AssetRepository.kt`: در `saveAsset`, `transferAsset`, `insertTicket`, `updateTicket` و `updateNode` (هنگام آپدیت کردن دارایی مرتبط) فیلد `updatedAt = System.currentTimeMillis()` مقداردهی شود.
  4. در `BranchBackupHelper.kt`:
     - در `toBranchJsonObject` فیلد `put("updatedAt", a.updatedAt)` اضافه شود.
     - در `fromBranchJsonObject` خواندن `updatedAt` (با fallback به `maxOf(assignedDate, lastMaintenanceDate ?: 0L)` در نبود فیلد) اضافه شود.
  5. در `AssetRepository.mergeBranchPayload` (`L1267-1270`): مقایسه زمانی روی `maxOf(updatedAt, assignedDate, lastMaintenanceDate ?: 0L)` انجام شود و در صورت تغییر نکردن از دسکتاپ، مقدار بزرگ‌تر حفظ شود.

### ۳. خطر Crash در `UsbSyncServer.kt` و ناسازگاری گزارش همگام‌سازی و PIN
- **فایل:** `app/src/main/java/com/example/utils/UsbSyncServer.kt` (`L49-87`, `L124`, `L140-142`, `L171-266`, `L209`)
- **مشکلات:**
  1. تابع `handleClient(socket)` هیچ `try/catch` ندارد؛ ارسال JSON خراب یا بدنه ناقص باعث `JSONException` کنترل‌نشده داخل `viewModelScope` و کرش برنامه می‌شود.
  2. `Random.nextInt(1000, 9999)` عدد `9999` را تولید نمی‌کند (`until` exclusive است).
  3. `UsbSyncReport.toJson()` کلیدهای `branchesMatched`, `branchesCreated`, `transfersAdded`, `maintenanceLogsAdded` را که دسکتاپ در `SyncView.tsx` نمایش می‌دهد ارسال نمی‌کند.
- **اصلاح مورد نیاز:**
  1. کل بدنه `handleClient` را در `try { ... } catch (e: Throwable) { ... }` بپوشانید و در خطاهای پارس JSON کد `400` با JSON استاندارد `{"error":"..."}` برگردانید.
  2. تغییر `Random.nextInt(1000, 9999)` به `Random.nextInt(1000, 10000)`.
  3. در `BranchMergeStats`, `UsbSyncReport` و `AppViewModel.mergeIncomingSyncJson`: شمارش و ارسال کلیدهای `branchesMatched`, `branchesCreated`, `transfersAdded`, `maintenanceLogsAdded` را علاوه بر کلیدهای قبلی (`branchesProcessed`, `branchesAdded`, ...) اضافه کنید.

### ۴. اصلاح بازیابی و پشتیبان‌گیری JSON در `SettingsScreen` و `BranchOnboardingScreen`
- **فایل‌ها:** `AppViewModel.kt` (`L1255-1293`), `SettingsScreen.kt`, `BranchOnboardingScreen.kt`
- **مشکل فعلی:**
  - پشتیبان‌گیری (`exportBranchBackupToUri`) فقط تک‌شعبه‌ای است و امکان تهیه بکاپ کامل همه شعبات مانند دسکتاپ وجود ندارد.
  - بازیابی (`importBranchBackupFromUri`) فقط فایل تک‌شعبه‌ای می‌پذیرد (اگر فایل چندشعبه‌ای `TaminNet-Sync.json` دسکتاپ را بدهید خطای «فایل پشتیبان نامعتبر است» می‌دهد!) و در صورت وجود شعبه با همان کد، به جای ادغام هوشمند، **شعبه تکراری جدید** می‌سازد.
- **اصلاح مورد نیاز:**
  1. در `SettingsScreen.kt` دو دکمه واضح «پشتیبان کامل (همه شعبات)» (`TaminNetSyncPackage`) و «پشتیبان شعبه فعال» ارائه شود (همانند `SettingsView.tsx`).
  2. در `importBranchBackupFromUri` (برای هم `SettingsScreen` و هم `BranchOnboardingScreen`): از `BranchBackupHelper.fromSyncPackageJson` استفاده شود (که هم تک‌شعبه‌ای و هم چندشعبه‌ای را پشتیبانی می‌کند) و به جای `importBranchSnapshot` کورکورانه، از `mergeIncomingSyncJson(json, UsbSyncConflictPolicy.SMART_MERGE)` استفاده شود تا هم شعبات جدید ساخته شوند و هم شعبات هم‌کد بدون تکرار ادغام شوند.

### ۵. پاک شدن درست فیلدهای شبکه هنگام عودت به انبار و تکمیل فیلدها در `mergeBranchPayload`
- **فایل:** `AssetRepository.kt` (`L1245-1280`, `L1328-1338`)
- اگر `incAsset` در حالت `'موجود در انبار'` و بدون تحویل‌گیرنده است و برنده ادغام (`shouldTakeIncoming`) می‌شود، مطمئن شوید `networkNode`, `ipAddress`, `secondaryIpAddress`, `isNetworkEnabled` مطابق رکورد ورودی پاک شوند (از جمله نود مرتبط در `network_nodes` آزاد شود اگر تجهیز به انبار برگشته و نود دیگری آن را نگه نداشته است).
- اگر یک شعبه جدید در موبایل از طریق Sync ساخته شد (`matchedBranch == null`) و در فایل ورودی لیست `nodes` خالی بود، `seedDefaultPatchPanelsForBranch(targetBranchId)` اجرا شود.

---

## بخش ۲: همسان‌سازی داده‌ها، پیش‌فرض‌ها و فرم‌ها با دسکتاپ

### ۶. اصلاح لیست‌های `BranchPresets.kt` و منطق Seed در `AppDatabase.kt`
- **فایل‌ها:** `app/src/main/java/com/example/utils/BranchPresets.kt`, `app/src/main/java/com/example/data/local/AppDatabase.kt`
- **موارد ناهماهنگ با دسکتاپ:**
  1. **سایز مانیتور `17"` جا افتاده است (`BranchPresets.kt:264`):** دسکتاپ `['17"', '19"', '20"', '22"', '24"']` دارد ولی موبایل `"17\""` را ندارد (با اینکه مدل‌های `Samsung N1750` و `LG 1750/1752/1755S` در لیست هستند). `"17\""` را به `monitorSizes` اضافه کنید.
  2. **ناهمخوانی `JOB_ROLE` با دسکتاپ:** دو نسخه باید یک لیست دسته کاملاً یکسان داشته باشند (رجوع به بخش ۲ دستورالعمل دسکتاپ: هر دو پروژه دقیقاً ۱۳ دسته استاندارد `مدیریت و سرپرستی`, `فناوری اطلاعات`, `مالی و حسابداری`, `اداری و پشتیبانی`, `امور فنی بیمه‌شدگان`, `مستمری ها`, `وصول حق بیمه`, `بازرسی کارگاهی`, `نام‌نویسی و حساب‌های انفرادی`, `اجرائیات`, `حراست و نگهبانی`, `دبیرخانه و بایگانی`, `سایر سمت‌ها` را استفاده کنند و عنوان‌های پیش‌فرض ۲۰گانه دسکتاپ در `jobRoleGroups` یکسان باشند). توجه: در `BranchPresets.kt` الان نام‌های دسته در `jobRoleGroups` درست ۱۳تایی است، اما در دسکتاپ ۱۱تایی بود؛ هم‌زمان پس از آپدیت دسکتاپ به ۱۳ دسته، نگاشت `itemGroup` بین دو برنامه ۱۰۰٪ یکی می‌شود.
  3. **باگ `ensureUnifiedPresetCategoriesSeeded` (`AppDatabase.kt:425-434`):** شرط `groupMissing && key !in existingKeys` مانع اضافه شدن مقادیر پیش‌فرض جدید (مثل `"17\""`) به گروه‌هایی می‌شود که از قبل حداقل یک آیتم داشته‌اند! در مهاجرت نسخه‌ای (`applyPresetsV16MigrationIfNeeded` یا مهاجرت بعدی) گزینه‌های استاندارد جدید را با `insertOptions(IGNORE)` اضافه کنید و در `AppViewModel.init` کل اجرای مهاجرت را داخل یک lock مشترک (`seedMutex`) قرار دهید تا هم‌زمان با `Callback.onOpen` تداخل نکند.
  4. **هماهنگی `defaultBrandModels` برای کیس و سرور شبکه (`BranchPresets.kt`):**
     - برای `کیس | Green` مدل `Ava Plus` را همسان با `MODELS_BY_GROUP` دسکتاپ لحاظ کنید.
     - در `AssetEditDialog.kt:145` هنگام `isServer == true`، علاوه بر `"کامپیوتر | سرور"`, گروه `"تجهیزات شبکه | سرور"` را هم در نظر بگیرید تا گزینه‌های سفارشی کاربر در هر دو گروه دیده شوند.

### ۷. اصلاح نمایش `"| شعبه ادغامی: ---"` در صفحه شبکه (`NetworkAndNodesScreen.kt`)
- **فایل‌ها:** `BranchPresets.kt` (`L55-58`), `NetworkAndNodesScreen.kt` (`L156, L175`)
- **مشکل:** `BranchPresets.formatIpPrefixDisplay("")` رشته `"---"` برمی‌گرداند؛ به همین دلیل در `NetworkAndNodesScreen.kt:175` شرط `if (secondaryIpRange.isNotBlank())` همیشه برقرار است و برای شعب غیر ادغامی هم متن `| شعبه ادغامی: ---` نمایش داده می‌شود!
- **اصلاح:** شرط نمایش بخش شعبه ادغامی را روی `!activeBranch?.secondarySubnetPrefix.isNullOrBlank()` بگذارید (یا یک تابع کمکی جدا برای برگرداندن `""` در حالت خالی تعریف کنید).

### ۸. اصلاح اعتبارسنجی‌های فرم تجهیز در `AssetEditDialog.kt`
- **فایل:** `app/src/main/java/com/example/ui/dialogs/AssetEditDialog.kt` (`L292-295`, `L627`, `L748`, `L1085-1144`)
- **مشکلات و اصلاحات:**
  1. **تبدیل بی‌صدای کد ناقص به «فاقد برچسب»:** اگر تیک «فاقد برچسب اموال» **خاموش** باشد ولی کاربر کد را روی پیش‌وند خالی مثل `6810/` رها کند، با زدن ذخیره بدون هیچ هشداری به عنوان `NT-...` (فاقد برچسب) ذخیره می‌شود! باید در این حالت پیام خطا نمایش داده شود و ذخیره متوقف شود: «کد اموال را کامل وارد کنید یا تیک فاقد برچسب اموال را بزنید».
  2. **فیلدهای ستاره‌دار بدون اعتبارسنجی:** فیلدهای «برند» (در غیر کیس) و «نام کیس» (در کیس) با `RequiredFieldLabel` (`*`) نشان داده می‌شوند اما ذخیره با مقدار خالی مجاز است. یا اعتبارسنجی واقعی اضافه کنید و در دسکتاپ هم همسان کنید، یا در صورت اختیاری بودن برند/نام کیس در هر دو پلتفرم یکسان رفتار کنید (پیشنهاد: اجباری کردن در هر دو).
  3. **عدم همخوانی وضعیت `'فعال - تحویل'` بدون تحویل‌گیرنده:** اگر وضعیت `'فعال - تحویل'` انتخاب شده ولی هیچ همکاری انتخاب نشده است، با خطای واضح مانع ذخیره شوید تا آمار داشبورد خراب نشود.
  4. **مقدار `macAddress` در اسکنر هوشمند (`L1171-1174`):** از آنجا که فیلد MAC در نسخه ۱.۶ از فرم UI حذف شده است، هنگام اسکن هوشمند برچسب، مقدار `macAddress` را مخفیانه در پس‌زمینه تغییر ندهید یا اگر ذخیره می‌شود در خلاصه/اطلاعات تجهیز قابل مشاهده باشد (برای همسانی با دسکتاپ: از تغییر مخفیانه UI خودداری و فقط فیلدهای فعال برند/مدل/سریال در فرم اعمال شوند).

### ۹. یکسان‌سازی فرمت شماره تیکت تعمیرات و مشخصات سرور در اکسل
- **شماره تیکت (`MaintenanceTicketDialog.kt:443`):**
  - موبایل از `TK-${(System.currentTimeMillis() % 100000).toString().padStart(5, '0')}` استفاده می‌کند، در حالی که دسکتاپ (`server.ts:972`) از الگوی استاندارد شعبه `TK-<branchCode>-0001` (شمارنده افزایشی در شعبه) استفاده می‌کند.
  - **اصلاح:** در `AssetRepository` / `MaintenanceTicketDialog` شماره تیکت جدید به صورت `TK-${branchDigits}-${nextSeq.toString().padStart(4, '0')}` تولید شود (همسان با دسکتاپ).
- **خروجی اکسل مشخصات سرور (`ExcelExportHelper.kt:23-37`):**
  - در `formatAssetSpecsForExport` شرط `when (asset.category)` برای `"تجهیزات شبکه"` با `asset.computerType == "سرور"` مشخصات CPU/RAM/Storage/Motherboard را صادر نمی‌کند و فقط `"سرور"` چاپ می‌کند! شرط `"کامپیوتر", "تبلت و لپ‌تاپ"` را به `asset.category == "کامپیوتر" || asset.category == "تبلت و لپ‌تاپ" || (asset.category == "تجهیزات شبکه" && asset.computerType == "سرور")` اصلاح کنید و نمایش `motherboard` در عنوان/مشخصات برای همه انواع کامپیوتر و سرور فعال باشد.
- **همسان‌سازی ستون‌ها و شیت‌های اکسل با دسکتاپ (`ExcelExportHelper.kt`):**
  - گزارش جامع شعبه (`exportFullBranchWorkbook`) در دسکتاپ ۶ شیت جداگانه دارد (جداسازی «انبار قطعات مصرفی» و «سوابق تحویل مصرفی» از هم)؛ در موبایل هم ۵ شیت را به ۶ شیت استاندارد همسان با دسکتاپ ارتقا دهید تا دو خروجی دسکتاپ و موبایل یکدست باشند.

---

## بخش ۳: همسان‌سازی صفحه «تعمیرات»، «داشبورد» و «تعاریف پایه»

### ۱۰. رفع باگ شمارنده و هشدار اسقاطی در `DashboardScreen.kt` و `AppViewModel.kt`
- **فایل‌ها:** `DashboardScreen.kt` (`L44, L187, L230, L340-347`), `AppViewModel.kt` (`L737-743`)
- **مشکلات:**
  1. کارت داشبورد با عنوان `"در تعمیر / اسقاط"` به `viewModel.repairAssetCount` وصل است نه `viewModel.repairOrScrapCount`! بنابراین تجهیزات `اسقاطی` در عدد کارت و فیلتر کلیک‌شده شمرده نمی‌شوند.
  2. بنر هشدار (`L187`) در شرط نمایش خود `scrapAssets > 0` را ندارد (در حالی که داخل بدنه بنر خط 230 از `scrapAssets` استفاده شده) و `totalAlertCount` در `AppViewModel.kt` هم آن را نمی‌شمارد.
- **اصلاح:** اتصال کارت به `repairOrScrapCount` (یا تفکیک واضح `در تعمیر` و `اسقاطی` همسان با دسکتاپ) و هماهنگی کامل شرط بنر هشدار و `totalAlertCount`.

### ۱۱. اصلاح صفحه «تعاریف و انتخاب‌های سریع» (`PresetsManagerScreen.kt`)
- **فایل:** `app/src/main/java/com/example/ui/screens/PresetsManagerScreen.kt` (`L51-64`, `L211-214`, `L476-492`, `L796-802`)
- **اصلاحات مورد نیاز:**
  1. **باگ پاک شدن کل برندها/مدل‌ها/سخت‌افزارها هنگام «بازنشانی بخش»:** وقتی کاربر روی زیرگروه «مدل کارتریج» (`OPT_MODEL | کارتریج`) یا «برند ماوس» (`OPT_BRAND | ماوس`) یا هر زیرگروه `OPT_HARDWARE` دکمه «بازنشانی بخش» را می‌زند، کل رکوردهای آن `category` (همه مدل‌های چاپگر و مانیتور یا همه برندها و سخت‌افزارها) پاک می‌شوند! تابع `resetPresetsToDefault` را طوری اصلاح کنید که `itemGroup` اختیاری هم بپذیرد و فقط گروه فعال را بازنشانی کند (و برای تب `BRANDS_AND_MODELS` هم برند و هم مدل دستگاه‌ها بازنشانی شوند).
  2. **افزودن `مینی‌کیس`، `آل‌این‌وان` و انتخاب زیرگروه `تجهیزات شبکه`:** در `deviceTypeSpecs` موارد `مینی‌کیس` (`کامپیوتر | مینی‌کیس`) و `آل‌این‌وان` (`کامپیوتر | آل‌این‌وان`) و در تب `تجهیزات شبکه` انتخابگر زیرگروه (`سوئیچ`، `روتر`، `سرور`، `مودم`، `ذخیره‌ساز NAS`، `ویپ Gateway`، `KVM سوییچ`، `رک`) اضافه شود تا مدل‌های واقعی (`سوئیچ | Cisco` و...) دیده و ویرایش شوند (همسان با `PresetsView.tsx`).
  3. **حذف افزودن برند برای کیس:** در حالت `isCaseMode` (`کیس`) دکمه افزودن برند را غیرفعال/حذف کنید تا با `AssetEditDialog` که برند/مدل کیس را مخفی می‌کند همخوان باشد.

---

## بخش ۴: باگ‌های عملیاتی، Dark Mode، کارایی و UI

### ۱۲. رفع باگ‌های حالت تاریک (Dark Mode) و اندازه فونت بزرگ (`EXTRA_LARGE`)
- **فایل‌ها:** `AssetCatalogScreen.kt:91`, `MaintenanceScreen.kt:127, 596`, `AssetDetailAndTimelineDialog.kt:60`, `BarcodeScannerModal.kt:81`, `ModernFormComponents.kt:350, 768`
- **مشکل:** در این فایل‌ها از رنگ‌های هاردکد `Color.White` و `LightOnSurface` استفاده شده که در حالت تاریک باعث سفید شدن پس‌زمینه و نامرئی شدن متن روشن (`onSurface`) می‌شود.
- **اصلاح:** جایگزینی همه `Color.White` پس‌زمینه کارت/نوار بالا با `MaterialTheme.colorScheme.surface` (یا `surfaceContainerLow`) و رنگ متن‌ها با `MaterialTheme.colorScheme.onSurface` / `onSurfaceVariant` / `primary`.
- **اندازه فونت:** در `AssetEditDialog.kt:496` و `ModernFormComponents.kt:350` استفاده از `Modifier.height(56.dp)` / `height(58.dp)` را به `Modifier.heightIn(min = 56.dp)` تغییر دهید تا در مقیاس فونت `EXTRA_LARGE` (`1.26f`) متن داخل کادر بریده نشود.

### ۱۳. باگ‌های عملیاتی در پچ‌پنل، حذف همکار، تغییر نام واحد و اسکنر دوربین
1. **`AppViewModel.togglePortStatus` (`L530-543`):** هنگام تبدیل وضعیت پورت از `"active"` به `"idle"`، علاوه بر جدا کردن نود از دارایی، فیلدهای `connectedAssetId = null`, `connectedDeviceTitle = ""`, `ipAddress = ""`, `secondaryIpAddress = ""`, `locationOrUser = ""` روی `NetworkNodes` هم پاک شوند (مشابه `resetNodeToIdle`).
2. **`EditNodeDialog.kt` (`L531-532`):** هنگام ذخیره نود، مقادیر قبلی `node.vlan` و `node.switchPort` با رشته خالی `""` بازنویسی نشوند؛ مقادیر فعلی `node` حفظ شوند.
3. **`AssetRepository.deleteEmployee` / `ConsumableDao.detachEmployeeFromConsumables` (`AppDaos.kt:309`):** هنگام حذف همکار، علاوه بر `currentEmployeeId = NULL`, فیلد `currentEmployeeName = ''` و `status = 'موجود در انبار'` (و `quantity = 1` برای اقلام برگشتی به انبار) همسان با دارایی‌ها و نسخه دسکتاپ پاک/بازگردانی شود.
4. **تغییر نام واحد (`AssetRepository.updateLocation`):** هنگام تغییر نام واحد، نام جدید در `employees.defaultLocation`, `assets.currentLocationName`, `consumables.currentLocationName` در همان شعبه آبشار (cascade) شود (همسان با دسکتاپ).
5. **`NetworkNodeDao.updateLocationOrUserForEmployee` (`AppDaos.kt:267`):** به‌جای `SQL REPLACE` که ممکن است زیررشته‌های مشابه را خراب کند، در Kotlin فقط نودهایی که نام دقیق همکار را دارند به‌روزرسانی شوند.
6. **`CameraCodeScannerDialog.kt` (`L915-940`):** افزودن `addOnFailureListener { isAnalyzingFrame = false }` به `textRecognizer.process(inputImage)` و ریست `isAnalyzingFrame = false` هنگام تغییر مود از `SMART_LABEL` به `BARCODE` تا وضعیت اسکن قفل نشود.
7. **عملکرد Thread و اشتراک‌گذاری CSV (`AppViewModel.kt:965-981, 1122-1253` & `ExcelExportHelper.kt:984-1000`):**
   - انتقال عملیات ساخت فایل اکسل در `export*` به `withContext(Dispatchers.IO)` تا UI فریز نشود.
   - افزودن شاخه `"csv" -> "text/csv"` و عنوان مناسب به `ExcelExportHelper.shareExportedFile`.
8. **پاکسازی فیلترها هنگام تعویض شعبه (`AppViewModel.setActiveBranchId` و `BranchesScreen.kt:54-68`):**
   - در `setActiveBranchId`: ریست کردن `_selectedTagFilter`, `_sortOption` و `_selectedPatchPanel`.
   - در `BranchesScreen.kt`: تغییر کلیدهای `remember(activeBranch?.id)` به `remember(activeBranch)` تا تغییرات ناشی از Sync بلافاصله در فرم شعبه فعال منعکس شوند.

---

## بخش ۵: چک‌لیست تست و راستی‌آزمایی پس از اعمال تغییرات

1. **تست یکپارچگی Sync با دسکتاپ (`optBoolean` و `updatedAt`):**
   - خروجی گرفتن بسته JSON از دسکتاپ (که `isStorage: 1` و `isNetworkEnabled: 1` دارد) و ادغام در موبایل -> انبارها باید `isStorage == true` و تجهیزات شبکه باید `isNetworkEnabled == true` باقی بمانند.
   - ویرایش مستقیم یک تجهیز در موبایل (مثلاً فقط شماره سریال یا IP) و Sync `SMART` به دسکتاپ -> باید در دسکتاپ به‌روز شود (و برعکس).
   - تست عودت تجهیز به انبار و آزادسازی پورت شبکه در هر دو سمت.
   - ارسال JSON نامعتبر به `POST /api/v1/sync` در `UsbSyncServer` -> باید HTTP `400` برگرداند و کرش نکند.
2. **تست بکاپ/بازیابی چندشعبه‌ای:**
   - وارد کردن فایل چندشعبه‌ای `TaminNet-Sync.json` دسکتاپ از طریق صفحه راه‌اندازی اولیه (`BranchOnboardingScreen`) و تنظیمات (`SettingsScreen`) -> باید بدون خطا ادغام شود و شعبه تکراری نسازد.
3. **تست فرم تجهیز و اعتبارسنجی‌ها:**
   - امتحان رها کردن کد اموال روی `6810/` بدون تیک «فاقد برچسب» -> باید خطا بدهد و بی‌صدا `NT-` نسازد.
   - بررسی وجود سایز `"17\""` در مانیتور و نمایش صحیح مدل‌های زیرگروه‌های `تجهیزات شبکه` و `مینی‌کیس`/`آل‌این‌وان` در `PresetsManagerScreen`.
   - بررسی عدم نمایش `| شعبه ادغامی: ---` در شعبات عادی در `NetworkAndNodesScreen`.
4. **تست Dark Mode و فونت بزرگ:** بررسی صفحات تجهیزات، تعمیرات، جزئیات تجهیز و تایم‌لاین در حالت تاریک و فونت `EXTRA_LARGE`.
5. **اجرای تست‌های واحد و بیلد:** اجرای `./gradlew testDebugUnitTest` (اضافه کردن تست واحد برای `optFlexBoolean`, `updatedAt` در `SMART_MERGE`, شماره تیکت `TK-<branchCode>-NNNN` و هندل خطای `UsbSyncServer`) و گرفتن APK جدید نسخه `1.6.1` یا `1.7`.
