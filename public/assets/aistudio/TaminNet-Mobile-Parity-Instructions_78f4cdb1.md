# دستورالعمل کامل مهندسی، دیباگ و هم‌ترازی نسخه موبایل / اندروید سامانه «تأمین نت» (`mobile/Tamin-Net`)

> **هدف این سند:** این فایل به‌عنوان **پرامپت و نقشه راه دقیق اجرایی** برای پروژه اندروید `mobile/Tamin-Net` (پشته Kotlin + Jetpack Compose + Room DB v8) طراحی شده است تا تمامی باگ‌های کشف‌شده رفع شوند و این نسخه از نظر **پروتکل همگام‌سازی USB/JSON، تعاریف پایه، منطق داده، امکانات و گزارش‌های اکسل** دقیقاً هم‌تراز و آینه نسخه دسکتاپ ویندوزی (`desktop/TaminNet-Windows`) شود.
>
> **قواعد اجرایی برای هوش مصنوعی / توسعه‌دهنده:**
> 1. اگر ساختار Room نیاز به ارتقای نسخه یا مهاجرت (`Migration(8, 9)`) برای پاک‌سازی `config_options` دارد، مهاجرت کاملاً بدون حذف داده (`non-destructive`) نوشته شود؛ در عین حال در تبادل JSON و Sync همچنان سازگاری با `schemaVersion = 8` حفظ گردد.
> 2. تمام متون UI، خطاها و گزارش‌ها باید **کاملاً فارسی و راست‌به‌چپ (`RTL`)** و ورودی‌های فنی به‌صورت **`LTR`** باقی بمانند.
> 3. تمام تست‌های واحد، Robolectric و بیلد پروژه (`./gradlew testDebugUnitTest assembleDebug`) پس از تغییرات با موفقیت پاس شوند.

---

## اولویت ۱ (حیاتی): رفع باگ‌های بحرانی و برقراری همگام‌سازی واقعی USB / JSON با ویندوز

### ۱.۱. اصلاح کامل سرور همگام‌سازی USB (`UsbSyncServer.kt`) برای اتصال به دسکتاپ
در حال حاضر اتصال زنده USB با نسخه ویندوز ۱۰۰٪ قطع است، زیرا پورت، هدر PIN، مسیرهای API و قالب پاسخ با سرور ویندوز (`server.ts`) فرق دارند.
- **محل تغییرات:**
  - `app/src/main/java/com/example/utils/UsbSyncServer.kt`
  - `app/src/main/java/com/example/ui/screens/UsbSyncScreen.kt` (متن توضیحات/پورت در خط ۳۹)
- **تغییرات الزامی در `UsbSyncServer.kt`:**
  1. **تغییر پورت پیش‌فرض (خط ۱۰۲):**
     ```kotlin
     const val DEFAULT_PORT = 18475 // هم‌سان با ADB_BRIDGE_PORT در ویندوز و TaminNet-Windows-Spec.md
     ```
  2. **پذیرش هر دو هدر امنیتی (خط ۱۹۴):**
     ```kotlin
     val providedPin = headers["x-sync-token"]
         ?: headers["x-taminnet-pin"]
         ?: queryParams["pin"].orEmpty()
     ```
     و اجازه دسترسی بدون PIN هم برای `path == "/api/ping"` و هم `path == "/api/v1/status"`.
  3. **پشتیبانی از هر دو مجموعه مسیر API (نسخه v1 ویندوز + نام‌های قبلی اندروید):**
     - `GET /api/v1/status` **و** `GET /api/ping`: هر دو اطلاعات دستگاه را برگردانند و علاوه بر `platform`/`deviceName`، کلیدهای `sourcePlatform: "ANDROID"` و `sourceDevice` را هم شامل شوند.
     - `GET /api/v1/export` **و** `GET /api/sync/export`: خروجی بسته JSON کامل همگام‌سازی را برگردانند.
     - `POST /api/v1/sync` **و** `POST /api/sync/merge`: هر دو policyهای `MERGE_LATEST` / `SMART`، `WINDOWS_WINS` / `PREFER_WINDOWS` و `ANDROID_WINS` / `PREFER_ANDROID` را بپذیرند (`UsbSyncConflictPolicy.fromKey` به‌روزرسانی شود) و در پاسخ JSON علاوه بر `"report"` و `"mergedPackage"`، کلید `"data": JSONObject(mergedPackageJson)` را نیز برگردانند.

### ۱.۲. اصلاح باگ‌های قالب و ادغام JSON در `BranchBackupHelper.kt`، `AssetRepository.kt` و `AppViewModel.kt`
1. **سازگاری نام فیلدهای بسته Sync در `BranchBackupHelper.kt` (خطوط ۴۹۲ تا ۵۶۶):**
   - در `toSyncPackageJson`: علاوه بر `packageType`, `platform`, `deviceName`, فیلدهای `sourcePlatform = platform.uppercase()` و `sourceDevice = deviceName` را هم بنویسید.
   - در `fromSyncPackageJson`: برای خواندن مبدأ، به هر دو فیلد توجه کنید:
     ```kotlin
     platform = root.optString("sourcePlatform").ifBlank { root.optString("platform", "windows") }
     deviceName = root.optString("sourceDevice").ifBlank { root.optString("deviceName", "تأمین نت ویندوز") }
     ```
2. **باگ بحرانی `null` در `assignedDate` (`BranchBackupHelper.kt` خط ۳۱۵):**
   - **علت باگ:** ویندوز برای اموال انبار مقدار `assignedDate: null` می‌فرستد. متد Android `o.optLong("assignedDate", System.currentTimeMillis())` وقتی مقدار JSON برابر `null` (`JSONObject.NULL`) باشد به‌جای بازگشت به عدد، مقدار پیش‌فرض `System.currentTimeMillis()` را برمی‌گرداند! در نتیجه همه اموال انبار ویندوز ناگهان از رکوردهای واقعی موبایل «جدیدتر» تلقی می‌شوند!
   - **راه‌حل:**
     ```kotlin
     assignedDate = if (o.isNull("assignedDate")) 0L else o.optLong("assignedDate", 0L)
     ```
3. **اصلاح پیش‌فرض‌های اشتباه در `BranchBackupHelper.kt` (خطوط ۳۶۰، ۴۰۹-۴۱۲، ۴۲۶-۴۲۹):**
   - خط ۳۶۰ (`repairLocation`): پیش‌فرض را از `"در شعبه"` به **`"درون‌سازمانی"`** تغییر دهید (و اگر مقدار ورودی `"ارسال به بیرون"` بود هنگام نمایش/نگاشت هماهنگ باشد).
   - خطوط ۴۰۹-۴۱۲ (`nodes`): پیش‌فرض `vlan` را `""` (به‌جای `"VLAN 10 (اداری)"`) و پیش‌فرض `rackLocation` را **`"رک سوئیچ‌ها"`** (به‌جای `"رک اصلی اتاق سرور"`) قرار دهید. (همین اصلاح را روی مقادیر پیش‌فرض کلاس `NetworkNodes.kt` خطوط ۳۲ و ۳۴ نیز اعمال کنید!)
   - خطوط ۴۲۶-۴۲۹ (`consumables`): پیش‌فرض `category` را `"ماوس"` و `minThreshold` را `0` قرار دهید.
4. **صادرات و اتصال مجدد `connectedAssetCode` در `network_nodes`:**
   - در `BranchBackupHelper.toBranchJsonObject` (خطوط ۱۵۸-۱۷۵): روی هر نود علاوه بر `connectedAssetId`، فیلد `connectedAssetCode` را نیز از جدول `assets` (یا فیلد موجود در `NetworkNodes.connectedAssetCode`) بنویسید.
   - در `AssetRepository.mergeBranchPayload` (خطوط ۹۱۳-۹۵۲):
     - هنگام ادغام `nodes[]`، `mappedAssetId` را نه فقط از `assetIdMap[incNode.connectedAssetId]` (چون خروجی ویندوز `id` عددی ندارد!) بلکه با اولویت `incNode.connectedAssetCode` (یا از روی `asset.networkNode == node.nodeCode` در `currentAssets`) پیدا و ثبت کنید!
     - در مقایسه وضعیت نود در حالت `SMART_MERGE`، رتبه‌بندی وضعیت (`active (4) > faulty (3) > reserved (2) > idle (1)`) را پیاده‌سازی کنید (در حال حاضر خط ۹۳۶ فقط `localIsIdle` را چک می‌کند و وضعیت `faulty` یا `reserved` را پشتیبانی نمی‌کند).
5. **باگ‌های `mergeBranchPayload` و `AppViewModel.mergeIncomingSyncJson`:**
   - در `AssetRepository.kt` خط ۸۹۶: مقایسه تازگی تجهیز فقط `incAsset.assignedDate > match.assignedDate` را چک می‌کند؛ باید `maxOf(incAsset.assignedDate, incAsset.lastMaintenanceDate ?: 0L) > maxOf(match.assignedDate, match.lastMaintenanceDate ?: 0L)` بررسی شود.
   - در `AssetRepository.kt` خط ۱۰۷۸ (ضدتکرار `consumable_issues`): فیلد `actionType` را نیز (مانند ویندوز) به امضای ضدتکرار اضافه کنید تا اگر دو رویداد هم‌زمان با دو نوع عملیات متفاوت (`تحویل` و `عودت`) ثبت شدند، دومی حذف نشود.
   - به `BranchMergeStats` و `UsbSyncReport` فیلد `consumablesUpdated` را اضافه کنید (در حال حاضر موبایل در خطوط ۱۰۶۳-۱۰۷۰ آیتم را آپدیت می‌کند ولی شمارنده‌اش را برنمی‌گرداند).
   - در `AppViewModel.kt` خط ۱۱۷۵-۱۱۷۹: هنگام درج `pkg.configOptions`، حتماً `itemGroup`ها را نرمال‌سازی کنید تا `'ALL'` و `'GENERAL'` و `' | '` / `'|'` باعث ایجاد رکوردهای تکراری نشوند!

### ۱.۳. رفع باگ‌های کشف‌شده در DAO، ViewModel و UI موبایل
1. **باگ کشف تداخل IP (`AppViewModel.kt` خطوط ۳۴۴-۳۵۷):**
   - **باگ:** `ipConflicts` فقط `allAssets` را بررسی می‌کند و IPهای تکراری ثبت‌شده مستقیم روی `network_nodes` (پورت‌های بدون تجهیز متصل یا دارای IP متفاوت) را اصلاً تشخیص نمی‌دهد!
   - **راه‌حل:** `combine(allAssets, allBranchNodes)` کنید و علاوه‌بر IPهای اول و دوم `allAssets`، نودهای `allBranchNodes` را (به شرط عدم هم‌ترازی با تجهیز متصل خودشان یعنی وقتی `connectedAssetId == null` یا IP نود با IP تجهیز متصل متفاوت است) در محاسبه تداخل IP وارد کنید (دقیقاً مطابق منطق `server.ts` ویندوز).
2. **باگ کوئری `getLowStockConsumables` (`AppDaos.kt` خط ۲۷۶):**
   - **باگ:** کوئری `WHERE branchId = :branchId AND serialNumber = '' AND quantity <= minThreshold` در سیستم سریال‌محور فعلی همیشه `emptyList()` برمی‌گرداند! بنابراین هشدار مصرفی در `SystemStatusDialog` و داشبورد عملاً از کار افتاده است.
   - **راه‌حل:** علاوه بر اقلام غیرسریالی کم‌موجودی، وضعیت واقعی انبار مصرفی را هم‌سان با داشبورد دسکتاپ محاسبه کنید (یا تعداد اقلام `موجود در انبار` و اقلام `خراب / اسقاط` را به‌صورت دقیق در داشبورد و دیالوگ وضعیت عملیاتی نمایش دهید؛ اگر فقط تعداد کمبود واقعی مدنظر است برای دسته‌های پایه بدون موجودی در انبار هشدار دهید).
3. **باگ `EditNodeDialog.kt` خط ۴۶۵ (ذخیره رک در گروه اشتباه):**
   - در خط ۴۶۵ دستور `viewModel.addConfigOption(BranchPresets.OPT_RACK, "عمومی", cleanRack)` وجود دارد در حالی که همه جای دیگر از `"ALL"` / `"GENERAL"` استفاده می‌کنند! باید به کلید واحد **`"ALL"`** تغییر یابد.
4. **باگ دکمه تکثیر تجهیز (`AssetCatalogScreen.kt` خط ۳۴۸):**
   - در `onDuplicate` (هم در نمای تبلت و هم موبایل، خطوط ۳۴۸ و ۳۸۵)، علاوه بر پاک کردن `ipAddress`، `networkNode`، `macAddress` و `serialNumber`، حتماً **`secondaryIpAddress = ""`** و **`isNetworkEnabled = false`** را هم صفر کنید تا IP دوم تجهیز مبدا روی کلون جدید باقی نماند!
5. **باگ گزارش اکسل تعمیرات و شبکه (`ExcelExportHelper.kt`):**
   - در خط ۳۵۴-۳۵۵ (گزارش تعمیرات): شرط رنگ‌آمیزی `فوری` نوشته شده `if (col == 10 && t.priority == "فوری")` در حالی که ستون `۱۰` وضعیت (`status`) و ستون **`۹`** اولویت (`priority`) است! شاخص ستون را به **`9`** اصلاح کنید.
   - در خط ۴۵۴ (گزارش شبکه): وضعیت `"faulty"` را با برچسب **`"خراب / قطع"`** و رنگ خطا اضافه کنید (در حال حاضر به اشتباه `"آزاد"` چاپ می‌شود!).

---

## اولویت ۲: یکسان‌سازی `config_options`، ثابت‌ها و زنجیره به‌روزرسانی‌ها با دسکتاپ

### ۲.۱. یکسان‌سازی کلیدهای `config_options`
1. **تغییر کلید عمومی از `"GENERAL"` به `"ALL"` (در `AppDatabase.kt`, `PresetsManagerScreen.kt`, `EmployeeDialog.kt`, `EditNodeDialog.kt`, `AppDaos.kt`):**
   - در کل پروژه از کلید واحد **`"ALL"`** (مانند ویندوز) استفاده کنید و در `AppDatabase` هنگام مهاجرت یا استارتاپ (`ensureUnifiedPresetCategoriesSeeded`) هر رکوردی با `itemGroup IN ('GENERAL', 'عمومی', '')` برای دسته‌های عمومی را به `"ALL"` تبدیل و موارد تکراری را پاک کنید.
   - در `AppDaos.kt` خط ۳۲۴ (`getOptions`): شرط `(itemGroup = :group OR itemGroup = 'ALL' OR itemGroup = 'GENERAL')` را برای تاب‌آوری بگذارید.
2. **هم‌ترازی `OPT_BRAND`, `OPT_MODEL` و حذف `'Other'` از دیتابیس (`AppDatabase.kt`):**
   - هنگام seed برندها در `buildDefaultConfigOptions()`، برند `"Other"` را از درج در `config_options` حذف کنید (`if (brand != "Other")`)، دقیقاً مطابق ویندوز (`database.ts:214`).
   - برندهای اختصاصی زیرگروه‌ها (مانند `کامپیوتر | تین‌کلاینت`، `کامپیوتر | آل‌این‌وان` و هر ۸ زیرگروه `تجهیزات شبکه | سوئیچ`, `روتر`, `سرور`, `مودم`, `ذخیره‌ساز NAS`, `ویپ Gateway`, `KVM سوییچ`, `رک`) و همچنین برندهای `ماوس` و `کیبورد` و مدل‌های `کارتریج` را نیز در `config_options` seed کنید.
   - فرمت `itemGroup` برای `OPT_MODEL` را با دسکتاپ یکی کنید: **`"$cat | $brand"`** (با فاصله اطراف `|`) و برای `تجهیزات شبکه` به‌صورت **`"$subType | $brand"`** (مثلاً `"سوئیچ | Cisco"`) تعریف کنید تا مدیریت مدل‌ها در `PresetsManagerScreen` و Sync با ویندوز ۱۰۰٪ یک‌دست شود. (مهاجرت بدون حذف داده در استارتاپ می‌تواند `itemGroup`های بدون فاصله مثل `کامپیوتر|HP` را به `کامپیوتر | HP` تبدیل و ادغام کند.)

### ۲.۲. یکسان‌سازی دقیق لیست‌ها، سمت‌ها و برچسب‌ها با دسکتاپ
1. **سمت‌های سازمانی (`BranchPresets.commonJobRoles` — ۲۰ سمت استاندارد):**
   - لیست `commonJobRoles` در `BranchPresets.kt` را با ۲۰ سمت دقیق دسکتاپ هم‌تراز کنید:
     `رئیس شعبه`, `معاون شعبه`, `مسئول واحد فناوری اطلاعات`, `کارشناس فناوری اطلاعات`, `مسئول واحد اداری`, `کارشناس اداری`, `مسئول واحد مالی`, `کارشناس مالی`, `مسئول واحد اجرائیات`, `کارشناس اجرائیات`, `مسئول واحد وصول حق بیمه`, `کارشناس وصول حق بیمه`, `مسئول مطالبات`, `مسئول واحد فنی بیمه‌شدگان`, `کارشناس فنی بیمه‌شدگان`, `مسئول تعهدات بیمه‌ای`, `مسئول واحد نام‌نویسی`, `کارشناس نام‌نویسی`, `مسئول واحد بازرسی`, `کارشناس بازرسی`.
   - مانند `src/utils/jobRoles.ts` دسکتاپ، سمت‌ها را در `LocationsScreen` به‌صورت **گروه‌بندی‌شده بر اساس واحد** (ریاست و معاونت، فناوری اطلاعات، اداری و مالی، اجرائیات و مطالبات، فنی و نام‌نویسی و بازرسی، وصول حق بیمه) نمایش دهید و امکان **ویرایش درون‌خطی/دیالوگ نام سمت** را در تب سمت‌ها بگذارید.
2. **یکسان‌سازی وضعیت‌ها و نام انبار:**
   - در `BranchPresets.kt` خط ۱۳۲: `consumableStatuses` را به `listOf("موجود در انبار", "تحویل به همکار", "خراب / اسقاط")` اصلاح کنید (رفع ناهماهنگی `"مصرف‌شده / اسقاط"`).
   - در `AssetRepository.kt` خطوط ۵۴۹ و ۶۱۱: به‌جای `"انبار IT"` از **`"انبار فناوری اطلاعات"`** استفاده کنید تا با سرور ویندوز (`server.ts:1315,1398`) یکسان باشد.
   - در `MaintenanceTicketDialog.kt` و `MaintenanceScreen.kt`: وضعیت تیکت را به ۳ وضعیت استاندارد **`["در انتظار تعمیر", "در حال تعمیر", "تکمیل شده"]`** و محل تعمیر را به **`["درون‌سازمانی", "برون‌سپاری"]`** (دقیقاً مطابق دسکتاپ) یکسان کنید.

### ۲.۳. افزودن بروزرسانی‌های زنجیره‌ای (Cascade Updates) در `AssetRepository` / `AppViewModel`
1. **تغییر نام همکار (`saveEmployee`):** هنگام ویرایش نام همکار، اگر `fullName` تغییر کرد، هم‌زمان `currentEmployeeName` در جدول `assets`، `consumables` و `locationOrUser` در `network_nodes` را هم به‌روزرسانی کنید (مانند `server.ts:390`).
2. **حذف همکار (`deleteEmployee`):** هنگام حذف همکار، علاوه بر `detachEmployeeFromAssets`، در جدول `consumables` نیز `currentEmployeeId = NULL` را پاک کنید (یا هم‌تراز با ویندوز عمل کنید).
3. **ویرایش نام سمت سازمانی (`updateConfigOption`):** وقتی یک `JOB_ROLE` ویرایش می‌شود، `employees.roleTitle` همکارانی که آن سمت را داشته‌اند نیز خودکار به نام جدید تغییر یابد (مانند `server.ts:1626`).
4. **کد ۴ رقمی شعبه:** در `BranchOnboardingScreen.kt` (خط ۳۶۲) و `BranchSwitcherDialog.kt` (خط ۳۵۱)، به‌جای مقدار پیش‌فرض `"1001"` یا کد تصادفی هنگام خالی بودن، کاربر را راهنمایی کنید کد ۴ رقمی معتبر شعبه را وارد کند (یا اعتبارسنجی ۴ رقمی دقیقاً مثل دسکتاپ اعمال شود).
5. **ثبت لاگ انتقال اولیه (`saveAsset`):** در `AssetRepository.kt` خطوط ۸۰-۹۲، اگر تجهیز بدون تحویل‌گیرنده (`currentEmployeeName` خالی) و صرفاً در انبار ثبت می‌شود، یا لاگ انتقال اولیه نسازید یا با منطق دسکتاپ (`'تخصیص به همکار'` فقط هنگام تحویل به همکار/واحد مشخص) هماهنگ شوید تا تاریخچه انبار بی‌دلیل شلوغ نشود.

---

## اولویت ۳: افزودن قابلیت‌های موجود در دسکتاپ به موبایل (Feature Parity)

موارد زیر در نسخه دسکتاپ ویندوزی پیاده‌سازی شده‌اند و باید به نسخه موبایل اضافه شوند:

### ۳.۱. ارتقای کامل بخش شبکه و پچ‌پنل (`NetworkAndNodesScreen.kt` و `EditNodeDialog.kt`)
1. **جستجوی سراسری نودها و فیلتر رک:**
   - بالای صفحه `NetworkAndNodesScreen` یک کادر جستجو (روی `nodeCode`, `connectedDeviceTitle`, `ipAddress`, `secondaryIpAddress`, `locationOrUser`) و فیلتر **محل رک (`rackFilter`)** و **فیلتر وضعیت پورت (`همه` / `فعال` / `آزاد` / `رزرو` / `خراب`)** اضافه کنید تا جستجو بین تمام پچ‌پنل‌ها سریع انجام شود.
2. **پشتیبانی از وضعیت ۴ام نود (`faulty` — `خراب / قطع`):**
   - در `EditNodeDialog.kt`، گرید پچ‌پنل و کارت آمار `NetworkAndNodesScreen`، وضعیت **`faulty` («خراب / قطع»)** را با رنگ قرمز (مانند ویندوز) اضافه کنید تا کاربر بتواند پورت‌های معیوب را علامت‌گذاری و مدیریت کند.
3. **بنر هشدار تداخل IP در صفحه شبکه:**
   - اگر `ipConflicts` غیرخالی بود، چیپ‌ها/بنر تداخل IP را مستقیماً در بالای `NetworkAndNodesScreen` نیز نمایش دهید.
4. **مدیریت پنل:** امکان تغییر نام یا حذف پچ‌پنل + افزودن پنل با تعداد پورت و نام رک دلخواه، هم‌تراز با `NetworkView.tsx`.

### ۳.۲. افزودن تب «لاگ‌های سرویس و نگهداری» و ثبت دستی لاگ در `MaintenanceScreen.kt`
- **معادل دسکتاپ:** `MaintenanceView.tsx`
- **نیازمندی دقیق:**
  - در `MaintenanceScreen.kt` دو ساب‌تب قرار دهید:
    1. **تب «تیکت‌های تعمیراتی»** (لیست فعلی تیکت‌ها + دکمه‌های سریع تغییر وضعیت)
    2. **تب «لاگ‌های سرویس و نگهداری»** (نمایش جدول/فهرست تمامی `maintenance_logs` شعبه با جستجو و قابلیت **`«ثبت لاگ سرویس دوره‌ای»`** برای هر تجهیز، حتی بدون تیکت).
  - دکمه خروجی اکسل تعمیرات را مستقیم در نوار بالای `MaintenanceScreen` نیز قرار دهید.

### ۳.۳. خروجی اکسل «گزارش جامع شعبه (۵ شیت در یک فایل XLSX)» و صورت‌جلسه در جزئیات تجهیز
- **معادل دسکتاپ:** `excelService.ts` (`generateBranchReportBuffer`) و `AssetsView.tsx`
- **نیازمندی دقیق:**
  1. در `XlsxWorkbookBuilder.kt` امکان ساخت فایل چندشیتی (`Multi-Sheet .xlsx`) را اضافه کنید و در `ExcelExportHelper.kt` متد **`exportFullBranchWorkbook(...)`** را برای تولید یک فایل `TaminNet_Report_<branchCode>.xlsx` شامل ۵ شیت (**خلاصه مدیریتی**، **فهرست اموال**، **تعمیرات و تیکت‌ها**، **نقشه شبکه و پچ‌پنل**، **انبار مصرفی و تحویل‌ها**) پیاده‌سازی و دکمه آن را در `ReportsAndExcelScreen.kt` و منوی هدر اضافه کنید.
  2. در `AssetDetailAndTimelineDialog.kt`، دکمه **`«صورتجلسه اکسل»`** را در نوار اکشن بالای تایم‌لاین اضافه کنید تا کاربر مستقیماً از کارت یا جزئیات تجهیز بتواند صورت‌جلسه تحویل برای تحویل‌گیرنده آن صادر کند.

### ۳.۴. ورود گروهی پرسنل با فایل `.xlsx` واقعی + قالب `.xlsx` + بروزرسانی رکوردهای تکراری (Upsert)
- **معادل دسکتاپ:** `server.ts` و `excelService.ts` (`generateEmployeeTemplateBuffer`, `parseEmployeesFromExcel`)
- **نیازمندی دقیق (`EmployeeImportHelper.kt` و `EmployeesScreen.kt`):**
  - در حال حاضر موبایل فقط CSV/TSV/XML می‌خواند و فایل نمونه CSV می‌سازد؛ اگر کاربر فایل `.xlsx` خروجی‌گرفته‌شده از ویندوز یا Excel را انتخاب کند، خطا می‌گیرد!
  - یک پارسر سبک Zip/OpenXML (`ZipInputStream` + `XmlPullParser` که در کتابخانه استاندارد اندروید هست و هیچ وابستگی سنگینی نیاز ندارد) به `EmployeeImportHelper.kt` اضافه کنید تا **فایل‌های واقعی `.xlsx`** را مستقیم بخواند و همچنین فایل نمونه پرسنل را در قالب واقعی **`.xlsx`** (با استفاده از `XlsxWorkbookBuilder`) تولید کند (با حفظ پشتیبانی از CSV).
  - هنگام ایمپورت، اگر همکاری بر اساس `شماره پرسنلی`، `کد ملی` یا `نام و نام خانوادگی` از قبل وجود داشت، به‌جای نادیده‌گرفتن کامل، فیلدهای خالی یا جدید آن را بروزرسانی (Upsert) کنید (و تعداد اضافه‌شده و بروزرسانی‌شده را نمایش دهید).

### ۳.۵. ارتقای بخش قطعات مصرفی (`ConsumablesScreen.kt` و `ConsumableDialogs.kt`)
1. **دیالوگ «عودت قطعه به انبار» (`ConsumablesScreen.kt` خط ۵۵۲):**
   - به‌جای تاییدیه ساده، یک دیالوگ با دو گزینه برای وضعیت عودت قرار دهید:
     - **توضیحات عودت** (`notes`)
     - سوییچ/انتخاب **`«عودت به‌عنوان خراب / اسقاط»`** (`markFaulty` — در صورت فعال بودن، وضعیت قطعه به `'خراب / اسقاط'` و `quantity = 0` تغییر یابد).
2. **انتخاب واحد شمارش (`unit`) و پشتیبانی `model` در ماوس/کیبورد:**
   - در `ConsumableEditDialog.kt` (خط ۵۳۸)، به‌جای هاردکد کردن `if (isCartridge) "کارتریج" else "عدد"`، کاربر بتواند واحد شمارش را از لیست `OPT_CONSUMABLE_UNIT` (`عدد`, `بسته`, `کارتریج` + واحدهای سفارشی) انتخاب کند و برای ماوس و کیبورد نیز فیلد اختیاری `مدل` (در صورت نیاز) و ساخت خودکار نام منطبق بر `[category, brand, model, connectionType]` وجود داشته باشد.
   - در فرم ایجاد `ConsumableEditDialog.kt` امکان انتخاب اولیه وضعیت (`موجود در انبار` / `خراب / اسقاط`) یا هنگام ثبت دسته سفارشی، ذخیره خودکار دسته در `OPT_CONSUMABLE_CAT` با `itemGroup = "ALL"` تضمین شود.

---

## اولویت ۴: هم‌ترازی ستون‌ها و قالب فایل‌های اکسل و JSON Backup با دسکتاپ

1. در `ExcelExportHelper.kt`:
   - ستون `تاریخ تحویل` را به گزارش `Assets` اضافه کنید تا اطلاعات تاریخی نیز در اکسل موبایل چاپ شود.
   - برای گزارش `Consumables`، ستون **`واحد استقرار`** (`currentLocationName`) را هم کنار `تحویل‌گیرنده فعلی` چاپ کنید.
   - باگ‌های ستون اولویت (`9` به‌جای `10`) و وضعیت `faulty` در گزارش شبکه را (مطابق بخش ۱.۳) حتماً برطرف کنید.
2. در `BranchBackupHelper.kt`:
   - کلیدهای `branch.createdAt` و `employees.createdAt` را نیز خروجی بگیرید و بخوانید تا ترتیب و تاریخچه در دسکتاپ حفظ شود.

---

## چک‌لیست تست و راستی‌آزمایی پایانی موبایل (`QA Checklist`)
پس از اعمال تغییرات بالا، موارد زیر را تست کنید:
1. **تست Sync واقعی دوطرفه با ویندوز:**
   - پل USB در `UsbSyncScreen` را روشن کرده و مطمئن شوید روی `127.0.0.1:18475` بالا می‌آید و با `adb forward tcp:18475 tcp:18475` پینگ و سینک کامل از ویندوز با PIN با هدر `X-Sync-Token` انجام می‌شود.
   - تست فایل JSON (`TaminNet-Sync.json`): خروجی دسکتاپ (دارای لپ‌تاپ با CPU/RAM، اموال با `assignedDate = null`، نود متصل و `faulty`، و گزینه‌های `'ALL'` و `'کامپیوتر | HP'`) را روی موبایل ایمپورت و Merge کنید و مطمئن شوید:
     - هیچ `ConfigOption` تکراری ایجاد نشده است.
     - اموال انبار ویندوز رکوردهای قدیمی/جدید را به اشتباه بازنویسی نمی‌کنند (`assignedDate` نال می‌شود `0L` نه `now`).
     - نودهای متصل در نقشه شبکه `connectedAssetId` و `connectedDeviceTitle` صحیح دارند.
2. **تست شبکه و تعمیرات:**
   - جستجوی سراسری و فیلتر رک در `NetworkAndNodesScreen` + تغییر وضعیت یک نود به `faulty` + تشخیص تداخل IP بین نود و تجهیز.
   - ثبت لاگ سرویس دوره‌ای در تب دوم `MaintenanceScreen`.
3. **تست ایمپورت پرسنل از دسکتاپ:** فایل `.xlsx` قالب پرسنل دسکتاپ را مستقیم در `EmployeesScreen` ایمپورت کنید و Upsert را بررسی کنید.
4. **تست کلون تجهیز:** روی دکمه تکثیر تجهیز دارای دو IP بزنید و مطمئن شوید `secondaryIpAddress` نیز پاک شده است.
5. **تست اکسل:** گزارش ۵ شیتی جامع + گزارش تعمیرات (با تیکت فوری) + گزارش شبکه (با پورت `faulty`) را تولید و باز کنید.
6. **اجرای تست‌های خودکار:** `./gradlew testDebugUnitTest assembleDebug` بدون خطا و با PASS شدن تمام تست‌ها.
