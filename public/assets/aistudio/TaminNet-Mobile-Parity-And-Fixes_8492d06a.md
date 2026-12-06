# دستورالعمل مهندسی، رفع باگ و همسان‌سازی کامل نسخه موبایل (اندروید) — `Tamin-Net`

> **مخاطب:** دستیار توسعه AI Studio پروژه اندروید (`mobile/Tamin-Net`)
> **هدف:** رفع باگ‌های بحرانی کشف‌شده در ممیزی مهندسی (به‌ویژه در موتور همگام‌سازی USB، اعتبارسنجی داده‌ها، محاسبات داشبورد و تم شب) و همسان‌سازی ۱۰۰ درصدی با نسخه ویندوز (`desktop/TaminNet-Windows`).
> **نکته مهم پیش از اعمال تغییرات:** در این محیط، اسکریپت `gradlew.bat` برای اجرای بیلد و تست‌های Robolectric روی ویندوز موجود نبود و ممیزی به‌صورت استاتیک انجام شد. پس از اعمال تغییرات، حتماً تست‌های واحد و Robolectric را در Android Studio یا با Gradle اجرا و تکمیل کنید.

---

## اولویت P0 — باگ‌های بحرانی همگام‌سازی USB و منطق هسته

### ۱. اصلاح نسخه پروتکل در سرور USB (`schemaVersion = 9`)
- **فایل:** `app/src/main/java/com/example/utils/UsbSyncServer.kt` (خط `223`)
- **مشکل فعلی:** در اندپوینت `/api/v1/status` مقدار `"schemaVersion"` برابر `8` برگردانده می‌شود، در حالی که `BranchBackupHelper.kt` (خطوط `20` و `552`) و نسخه دسکتاپ (`server.ts:1973`) از `schemaVersion = 9` استفاده می‌کنند.
- **راه‌حل:** خط `223` را اصلاح کنید:
  ```kotlin
  put("schemaVersion", 9)
  ```

### ۲. رفع نادیده‌گرفتن سیاست `?policy=MERGE_LATEST` ارسالی از ویندوز
- **فایل:** `app/src/main/java/com/example/viewmodel/AppViewModel.kt` (خط `1400`)
- **مشکل فعلی:**
  ```kotlin
  val effectivePolicy = if (reqPolicy == UsbSyncConflictPolicy.SMART_MERGE) _usbSyncPolicy.value else reqPolicy
  ```
  اگر در موبایل سیاست روی `PREFER_ANDROID` یا `PREFER_WINDOWS` مانده باشد و کاربر از نرم‌افزار ویندوز همگام‌سازی با حالت پیش‌فرض `SMART` (`?policy=MERGE_LATEST`) را بزند، موبایل درخواست ویندوز را نادیده گرفته و سیاست محلی خودش را اعمال می‌کند!
- **راه‌حل:** اگر پارامتر `policy` در کوئری HTTP ارسال شده باشد (`UsbSyncServer` آن را بخواند)، مستقیماً `reqPolicy` اعمال شود و فقط در صورت نبود پارامتر، از `_usbSyncPolicy.value` استفاده گردد.

### ۳. رفع شکست کامل سیاست `PREFER_ANDROID` (اولویت با گوشی) در ادغام داده‌ها
- **فایل‌ها:** `app/src/main/java/com/example/viewmodel/AppViewModel.kt` (خطوط `1303-1333`) و `app/src/main/java/com/example/data/repository/AssetRepository.kt` (خطوط `927-1305`)
- **مشکل فعلی:** `AppViewModel.mergeIncomingSyncJson` یک `enum` سه‌حالته (`SMART_MERGE` / `PREFER_WINDOWS` / `PREFER_ANDROID`) را به یک `Boolean` تک‌متغیره (`preferIncomingOnConflict`) تبدیل می‌کند (`SMART_MERGE -> false`, `PREFER_ANDROID -> false`)! در نتیجه داخل `AssetRepository.mergeBranchPayload`:
  - تجهیزات (خط `1074`): `if (preferIncomingOnConflict || incomingIsNewer)`
  - نودهای شبکه (خط `1126`): `if (preferIncomingOnConflict || incRank > localRank || ...)`
  - تیکت‌ها (خط `1163`): `if (preferIncomingOnConflict || (incTk.status == "تکمیل شده" && ...))`
  - قطعات مصرفی (خط `1253`): `if (preferIncomingOnConflict || c.updatedAt > match.updatedAt)`
  **در نتیجه حتی با انتخاب «اولویت با گوشی» (`PREFER_ANDROID`)، اگر تاریخ یا وضعیت رکورد ویندوز جدیدتر/بالاتر باشد، اطلاعات گوشی بازنویسی می‌شوند!**
- **راه‌حل (مطابق `syncEngine.ts:307-308`):**
  به `mergeBranchPayload` به‌جای تک بولین، کل `policy: UsbSyncConflictPolicy` (یا دو بولین `incomingAlwaysWins` و `localAlwaysWins`) پاس دهید:
  - `incomingAlwaysWins = (policy == UsbSyncConflictPolicy.PREFER_WINDOWS)`
  - `localAlwaysWins = (policy == UsbSyncConflictPolicy.PREFER_ANDROID)`
  - برای **تجهیزات:** `val shouldTakeIncoming = incomingAlwaysWins || (!localAlwaysWins && incomingIsNewer)`
  - برای **نودهای شبکه:** `val shouldTakeIncoming = incomingAlwaysWins || (!localAlwaysWins && (incRank > localRank || (incomingHasData && localIsIdle)))`
  - برای **تیکت‌ها:** `val shouldTakeIncoming = incomingAlwaysWins || (!localAlwaysWins && isIncomingTicketNewer(existing = match, incoming = incTk))` (شامل مقایسه `returnDate` و رتبه‌بندی وضعیت و نرمال‌سازی وضعیت/محل تعمیر قدیمی)
  - برای **قطعات مصرفی:** `val shouldTakeIncoming = incomingAlwaysWins || (!localAlwaysWins && c.updatedAt > match.updatedAt)`
  - برای **شعبه، واحدها و پرسنل:** در حالت `SMART_MERGE` نیز مقادیر خالی محلی با ورودی غیرخالی پر شوند و `roleTitle` پرسنل در `SMART` و `PREFER_WINDOWS` درست ادغام شود (`L1019` فعلاً `roleTitle` را در `SMART` نادیده می‌گیرد).

### ۴. رفع باگ باقی‌ماندن شناسه قبلی (Stale Foreign Keys) هنگام عودت/آزادسازی در Sync
- **فایل:** `app/src/main/java/com/example/data/repository/AssetRepository.kt` (خطوط `1079`, `1130`, `1257`)
- **مشکل فعلی:** در به‌روزرسانی هنگام Merge از عملگر `?:` استفاده شده است:
  - خط `1079` (Assets): `currentEmployeeId = mappedEmpId ?: match.currentEmployeeId` — اگر تجهیز در ویندوز به انبار عودت داده شده باشد (`currentEmployeeName == ""`)، `mappedEmpId` برابر `null` می‌شود ولی ID همکار قبلی در موبایل پاک نمی‌شود!
  - خط `1130` (NetworkNodes): `connectedAssetId = mappedAssetId ?: match.connectedAssetId` — اگر نود در ویندوز `idle` یا `faulty` شده باشد، `connectedAssetId` قبلی باقی می‌ماند!
  - خط `1257` (Consumables): `currentEmployeeId = mappedHolderId ?: match.currentEmployeeId` — اگر قطعه مصرفی در ویندوز به انبار عودت یا خراب شده باشد (`status != "تحویل به همکار"`)، `currentEmployeeId` قبلی پاک نمی‌شود!
- **راه‌حل:**
  - برای تجهیز: اگر `incAsset.currentEmployeeName.isBlank() || incAsset.status == "موجود در انبار"` بود، `currentEmployeeId = null` و `currentEmployeeName = ""` قرار دهید.
  - برای نود شبکه: اگر `incNode.status == "idle" || incNode.status == "faulty"` بود، `connectedAssetId = null` قرار دهید.
  - برای قطعه مصرفی: اگر `c.status != "تحویل به همکار" || c.currentEmployeeName.isBlank()` بود، `currentEmployeeId = null` و `currentEmployeeName = ""` قرار دهید.
  - همچنین کلید تطبیق قطعات مصرفیِ بدون سریال (خطوط `1232, 1237`) را از `name|compatibleModel` به `name||category` (`"${c.name.trim().lowercase()}||${c.category.trim().lowercase()}"`) تغییر دهید تا دقیقاً با دسکتاپ (`syncEngine.ts:865`) یکی باشد، و در انتقال‌های ورودی (`transfers` خطوط `1184-1196`) در صورت پیدانشدن تجهیز مرتبط (`mappedAssetId == null`) از درج رکورد یتیم با `assetId = 0L` جلوگیری کنید (مطابق دسکتاپ `syncEngine.ts:1049-1050`).

### ۵. جلوگیری از ثبت کد اموال تکراری و سریال مصرفی تکراری در یک شعبه
- **فایل‌ها:** `app/src/main/java/com/example/data/repository/AssetRepository.kt` (`saveAsset` خط `99` و `saveConsumable`), `AppDaos.kt`, `AppViewModel.kt`, `AssetEditDialog.kt`
- **مشکل فعلی:** دسکتاپ (`server.ts:687-690, 799-802` و `1265, 1336`) کد اموال تکراری و شماره سریال مصرفی تکراری در یک شعبه را با خطا رد می‌کند. در موبایل `saveAsset` هیچ کنترلی روی تکراری بودن `assetCode` ندارد و رکورد تکراری درج می‌کند!
- **راه‌حل:** در `AssetRepository.saveAsset` و `saveConsumable` تکراری نبودن `assetCode` و `serialNumber` (با `trim().uppercase()`) را در همان `branchId` بررسی کنید و در صورت تکراری بودن خطای واضح فارسی به UI/Toast برگردانید.

### ۶. یکسان‌سازی منطق تیکت تعمیراتی و `actionType` عودت قطعه مصرفی
- **فایل:** `app/src/main/java/com/example/data/repository/AssetRepository.kt`
- **مشکلات فعلی:**
  1. **ایجاد تیکت در حالت «تکمیل شده» (خط `419`):** اگر کاربر تیکتی را از ابتدا با وضعیت `تکمیل شده` ثبت کند، موبایل باز هم وضعیت تجهیز را به `در انتظار تعمیر` تغییر می‌دهد و همچنین `lastMaintenanceDate` را به‌روز نمی‌کند! (در دسکتاپ `server.ts:1004-1008` تیکت بسته‌شده هنگام ثبت، تجهیز را به وضعیت تعمیر نمی‌برد و در تیکت باز `lastMaintenanceDate = sentDate` ست می‌شود.)
  2. **تکمیل تیکت (خط `454-461`):** موبایل فقط زمانی وضعیت تجهیز را برمی‌گرداند که `asset.status.contains("تعمیر")` باشد و فقط `asset.currentEmployeeId != null` را چک می‌کند (اگر `currentEmployeeName` پر باشد ولی `Id` نال باشد، به انبار برمی‌گرداند!). مطابق دسکتاپ (`server.ts:1058-1070`) هنگام `تکمیل شده` بدون قید و شرط وضعیت تجهیز را با بررسی `currentEmployeeId != null || currentEmployeeName.isNotBlank()` بازگردانی و `lastMaintenanceDate` را به‌روز کنید.
  3. **عودت قطعه مصرفی معیوب (خط `713`):** در هماهنگی با دسکتاپ، در زمان Sync یا در روال عودت، مقدار `actionType`های `'تحویل اولیه'`، `'جابجایی همکار'` و `'عودت (خراب / اسقاط)'` به‌طور کامل با دسکتاپ هم‌خوان شوند (دسکتاپ نیز `actionType.startsWith('عودت')` را پشتیبانی خواهد کرد).

---

## اولویت P1 — رفع باگ‌های محاسباتی، Presetها، اکسل و تم شب (Dark Mode)

### ۷. باگ محاسبه نودهای شبکه و شمارنده تجهیزات در داشبورد
- **فایل‌ها:** `app/src/main/java/com/example/ui/screens/DashboardScreen.kt` (خط `55`) و `app/src/main/java/com/example/data/local/dao/AppDaos.kt` (خطوط `120-126`)
- **مشکلات فعلی:**
  1. در `DashboardScreen.kt:55`:
     ```kotlin
     val totalNodes = activeNodes + idleNodes + reservedNodes
     ```
     پورت‌های معیوب (`faultyNodeCount`) در محاسبه `totalNodes` لحاظ نشده‌اند! (در دسکتاپ `server.ts:228` از `COUNT(*)` کل پورت‌ها استفاده می‌شود.)
  2. در `AppDaos.kt:120` تابع `getAssignedAssetCount` شرط `AND currentEmployeeId IS NOT NULL` دارد؛ اگر تجهیزی وضعیت `فعال - تحویل` داشته باشد اما بعد از Sync یا حذف کارمند `currentEmployeeId` آن خالی مانده باشد، در شمارنده تجهیزات فعال نمی‌آید (در دسکتاپ `status IN ('فعال - تحویل', 'فعال')` شمرده می‌شود).
  3. در KPIها تفکیک `در تعمیر` از `اسقاطی / مستعمل` مشابه دسکتاپ انجام شود و آمار انبار مصرفی (`موجود در انبار` و `خراب / اسقاط`) دقیقاً هم‌راستا با اقلام سریال‌دار (که `minThreshold = 0` دارند) محاسبه شود.

### ۸. رفع باگ‌های فرم تجهیز، کپی (Duplicate) و عنوان پورت شبکه
- **فایل‌ها:** `app/src/main/java/com/example/ui/screens/AssetCatalogScreen.kt` (خط `406`) و `app/src/main/java/com/example/ui/dialogs/EditNodeDialog.kt` (خط `506`)
- **مشکلات فعلی:**
  1. در `AssetCatalogScreen.kt:406` هنگام «کپی تجهیز» (Duplicate)، مقدار `isNetworkEnabled = false` هاردکد شده است، در حالی که دسکتاپ (`AssetsView.tsx:316`) برای دسته‌های شبکه‌ای (`کامپیوتر`, `چاپگر`, `اسکنر`, `تلفن VoIP`, `تجهیزات شبکه`, `تبلت و لپ‌تاپ`) به‌طور پیش‌فرض `isNetworkEnabled = true` می‌گذارد.
  2. در `EditNodeDialog.kt:506` عنوان تجهیز متصل را با کد اموال (`"(${asset.assetCode})"`) ذخیره می‌کند، در حالی که `AssetRepository.syncNetworkNodeForAsset` و دسکتاپ کد اموال را در `connectedDeviceTitle` قرار نمی‌دهند. این دو باید یکسان شوند.

### ۹. رفع هاردکد رنگ سفید (`Color.White`) و تم روشن در حالت شب (Dark Mode)
- **فایل‌ها:**
  - `app/src/main/java/com/example/ui/dialogs/EmployeeDialog.kt` (خط `72` و `229`)
  - `app/src/main/java/com/example/ui/screens/LocationsScreen.kt` (خطوط `102, 134, 172, 199, 492, 522, 533, 541`)
  - `app/src/main/java/com/example/ui/dialogs/LocationDialog.kt` (خط `48, 149, 157`)
  - `app/src/main/java/com/example/ui/dialogs/SystemStatusDialog.kt` (خطوط `51, 121, 168, 210, 215, 236, 257, 262, 274, 275, 291, 305`)
  - `app/src/main/java/com/example/ui/screens/MaintenanceScreen.kt` (خطوط `825, 847`)
- **مشکل فعلی:** در تمام این فایل‌ها به‌جای رنگ‌های پویا (`MaterialTheme.colorScheme.surface`, `surfaceContainerLow`, `onSurface`, `onSurfaceVariant`, `outlineVariant`) از `Color.White`، `LightSurfaceContainer` و `LightOnSurface` استفاده شده که باعث ناخوانا شدن متن یا سفیدی زننده کارت‌ها در حالت Dark Mode می‌شود.

### ۱۰. تکمیل `BranchPresets.kt` و صفحه `PresetsManagerScreen.kt`
- **فایل‌ها:** `app/src/main/java/com/example/utils/BranchPresets.kt` و `app/src/main/java/com/example/ui/screens/PresetsManagerScreen.kt`
- **مشکلات فعلی:**
  1. در `BranchPresets.defaultBrandModels["کامپیوتر"]` (`BranchPresets.kt:180-190`) برند `"Dell Wyse"` (مدل‌های `Wyse 3040`, `Wyse 5070`) وجود ندارد؛ در نتیجه اگر در فرم تین‌کلاینت برند `Dell Wyse` انتخاب شود هیچ مدلی پیشنهاد نمی‌شود (برخلاف دسکتاپ `branchPresets.ts:119`).
  2. در `defaultCartridgeModels` (`BranchPresets.kt:131-136`) مدل‌های `HP 37A`, `HP 49A`, `HP 58A`, `G&B 1402`, `Gplus G123`, `Gplus L2540` موجود در دسکتاپ جا افتاده‌اند. هر دو نسخه به لیست کامل ۲۵ مدل یکسان برسند.
  3. در `PresetsManagerScreen.kt` (خطوط `90-130`): صفحه مدیریت تعاریف برای برندها و مدل‌ها فقط `BranchPresets.assetCategories` و فرمت `"$selectedAssetCat | $selectedBrandForModels"` را نمایش می‌دهد! در نتیجه کاربر در موبایل نمی‌تواند موارد زیر را ببیند، ویرایش یا اضافه کند:
     - مدل‌های `"کارتریج"` (`OPT_MODEL`, `itemGroup = "کارتریج"`)
     - برندهای زیرگروهی مثل `"کامپیوتر | تین‌کلاینت"` و `"تجهیزات شبکه | سوئیچ"` (`OPT_BRAND`)
     - مدل‌های زیرگروهی شبکه مثل `"سوئیچ | Cisco"` یا `"روتر | MikroTik"` (`OPT_MODEL`)
     - برندهای `"ماوس"` و `"کیبورد"` (`OPT_BRAND`)
     **راه‌حل:** صفحه `PresetsManagerScreen.kt` را مطابق `PresetsView.tsx` به‌روز کنید تا تمام `itemGroup`های واقعی دیتابیس به همراه فیلتر «نمایش همه زیرگروه‌ها» در دسترس باشند.
  4. ساختار دسته‌بندی ۹تایی واحدهای شغلی (`jobRoles.ts` در دسکتاپ) را با `jobRoleGroups` در `BranchPresets.kt:81-96` یکسان کنید.

### ۱۱. همسان‌سازی خروجی‌های اکسل، فایل نمونه CSV و صورتجلسه
- **فایل‌ها:** `app/src/main/java/com/example/utils/ExcelExportHelper.kt`, `app/src/main/java/com/example/utils/EmployeeImportHelper.kt`, `app/src/main/java/com/example/viewmodel/AppViewModel.kt`
- **تغییرات مورد نیاز:**
  1. **صورتجلسه تکی تجهیز (`AppViewModel.kt:1154-1158`):** در `AssetDetailAndTimelineDialog` وقتی کاربر روی «صورتجلسه اکسل» می‌زند، `exportAssetHandoverReceipt` کل اموال همکار را خروجی می‌گیرد نه فقط همان تجهیز انتخاب‌شده را! (دسکتاپ در `AssetsView` فقط تجهیز انتخاب‌شده و در `PeopleUnitsView` کل اموال همکار را خروجی می‌گیرد.) پارامتر لیست `assets` برای خروجی تکی پشتیبانی شود.
  2. **ستون‌های گزارش قطعات مصرفی و سوابق تحویل:**
     - در `buildConsumablesSheet` (`ExcelExportHelper.kt:342-428`): افزودن ستون‌های مجزای `برند`، `مدل` و ستون `تجهیز مرتبط` (`currentAssetCode - currentAssetTitle`) مطابق دسکتاپ (`excelService.ts:673-688`).
     - در `exportConsumableIssuesToExcel` (`ExcelExportHelper.kt:896-950`) و بخش گردش شیت مصرفی (`L440`): افزودن ستون `دستگاه مرتبط` (`assetTitle`) مطابق دسکتاپ (`excelService.ts:740-752`).
     - یکسان‌سازی کاراکتر جایگزین فیلد خالی (`"—"` یا `"---"`) و ساختار ۶ شیتی / ۵ شیتی گزارش جامع با دسکتاپ.
  3. **ورود و قالب CSV پرسنل (`EmployeesScreen.kt` + `EmployeeImportHelper.kt`):** افزودن دکمه دانلود فایل نمونه `CSV` (علاوه بر `.xlsx`) مشابه دسکتاپ.

---

## اولویت P2 — تکمیل قابلیت‌های موجود در دسکتاپ روی موبایل (Feature Parity)

### ۱۲. نمایش پروفایل کامل همکار و مصرفی‌های تحویلی در `EmployeesScreen.kt`
- **وضعیت فعلی:** در دسکتاپ (`PeopleUnitsView.tsx`) با کلیک روی هر همکار، مودال پروفایل باز می‌شود که علاوه بر تجهیزات اموالی، لیست **قطعات مصرفی در اختیار / دریافتی** آن همکار و خروجی اکسل «سوابق مصرفی این همکار» را نیز نمایش می‌دهد. در موبایل `EmployeesScreen.kt` فقط اموال (`allAssets`) را نشان می‌دهد و ارتباطی با `allConsumables` / `allConsumableIssues` ندارد.
- **تغییرات مورد نیاز:** نمایش تجهیزات مصرفی تحویلی هر همکار روی کارت یا مودال جزئیات همکار و افزودن دکمه خروجی اکسل سوابق مصرفی همان همکار.

### ۱۳. نمایش نشانگر «تداخل IP» روی کارت هر پورت در `NetworkAndNodesScreen.kt`
- **وضعیت فعلی:** موبایل فقط بنر کلی تداخل IP در بالای صفحه شبکه دارد؛ در دسکتاپ (`NetworkView.tsx:448`) روی کارت/سلول هر پورت درگیر نیز نشانگر قرمز «تداخل IP» نمایش داده می‌شود.
- **تغییرات مورد نیاز:** بررسی `ipConflicts` روی هر سلول پورت در `NetworkAndNodesScreen.kt` و نمایش حاشیه و بج «تداخل IP» روی کارت آن پورت.

### ۱۴. فیلد «استان» و اعتبارسنجی یکسان «کد شعبه» در `BranchesScreen.kt`
- **وضعیت فعلی:** در `BranchesScreen.kt` متغیر `province` تعریف شده (خط `54`) اما هیچ فیلد متنی برای ویرایش استان وجود ندارد! همچنین در `BranchOnboardingScreen.kt:196` و `BranchSwitcherDialog.kt:231` کد شعبه دقیقاً ۴ رقم (`take(4)`) اجباری است، در حالی که در `BranchesScreen.kt:119` از `take(6)` بدون اعتبارسنجی ۴ رقمی استفاده شده است.
- **تغییرات مورد نیاز:** افزودن فیلد ویرایش `استان` در فرم شعبه فعال `BranchesScreen.kt` و یکسان‌سازی اعتبارسنجی ۴ رقمی کد شعبه با دسکتاپ (`InitialSetupView.tsx` و `BranchesView.tsx`).

### ۱۵. افزودن `gradlew.bat` برای سازگاری توسعه روی ویندوز
- **مکان:** ریشه پروژه `mobile/Tamin-Net/`
- **توضیح:** در پروژه `Tamin-Net` فایل `gradlew` (لینوکس/مک) موجود است اما `gradlew.bat` برای اجرای دستورات Gradle در ویندوز وجود ندارد؛ با اجرای `gradle wrapper` می‌توان `gradlew.bat` استاندارد را نیز تولید کرد.

---

## چک‌لیست تست و راستی‌آزمایی پس از اعمال تغییرات در پروژه موبایل
1. اجرای کامل تست‌های واحد و Robolectric:
   ```powershell
   .\gradlew.bat testDebugUnitTest --no-daemon
   ```
2. افزودن یا بروزرسانی تست‌ها در `ExampleRobolectricTest.kt` برای موارد جدید:
   - بررسی مقدار `"schemaVersion": 9` در پاسخ `/api/v1/status` از `UsbSyncServer`.
   - تست سیاست‌های سه‌گانه `SMART_MERGE`, `PREFER_WINDOWS`, `PREFER_ANDROID` (به‌خصوص تضمین عدم بازنویسی اطلاعات اندروید در حالت `PREFER_ANDROID` حتی با تاریخ جدیدتر در بسته ورودی).
   - تست پاک‌شدن `currentEmployeeId` هنگام همگام‌سازی بازگشت تجهیز/مصرفی به انبار و پاک‌شدن `connectedAssetId` هنگام `idle` شدن نود.
   - تست جلوگیری از ثبت `assetCode` تکراری و `serialNumber` تکراری در یک شعبه.
   - تست شمارش `faultyNodeCount` در `totalNodes` داشبورد و رفتار صحیح ثبت تیکت با وضعیت `تکمیل شده`.
   - بازبینی بصری صفحات `EmployeeDialog`, `LocationsScreen`, `LocationDialog`, `SystemStatusDialog` و `MaintenanceScreen` در حالت Dark Mode.
