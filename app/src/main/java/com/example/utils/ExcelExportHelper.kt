package com.example.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.entities.*
import java.io.File

/**
 * Generates genuine, print-ready, Right-to-Left Persian Microsoft Excel (.xlsx) reports
 * across all modules (5-Sheet Full Branch Workbook, Assets, Employee Handover Receipt,
 * Maintenance, Network Map, Consumables, and Consumable Issuance Timeline).
 */
object ExcelExportHelper {

    private fun prepareFile(context: Context, prefix: String, exactFileName: String? = null): File {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()
        val fileName = exactFileName ?: "${prefix}_${System.currentTimeMillis() % 100000}.xlsx"
        return File(exportDir, fileName)
    }

    fun formatAssetSpecsForExport(asset: AssetEntity): String {
        val isComputeOrServer = asset.category == "کامپیوتر" ||
            asset.category == "تبلت و لپ‌تاپ" ||
            (asset.category == "تجهیزات شبکه" && asset.computerType == "سرور")
        if (isComputeOrServer) {
            return listOfNotNull(
                asset.caseName.takeIf { it.isNotBlank() }?.let { "کیس: $it" },
                asset.motherboard.takeIf { it.isNotBlank() }?.let { "مادربورد: $it" },
                listOf(asset.cpuType, asset.cpuSeries).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() }?.let { "CPU: $it" },
                asset.ramSize.takeIf { it.isNotBlank() }?.let { "RAM: $it" },
                asset.storageDetails.takeIf { it.isNotBlank() }?.let { "حافظه: $it" }
            ).joinToString(" | ")
        }
        return when (asset.category) {
            "مانیتور" -> asset.screenSize.takeIf { it.isNotBlank() }?.let { "سایز: $it" }.orEmpty()
            "UPS" -> asset.powerRating.takeIf { it.isNotBlank() }?.let { "توان: $it" }.orEmpty()
            "تلفن VoIP" -> asset.voipExtension.takeIf { it.isNotBlank() }?.let { "داخلی: $it" }.orEmpty()
            else -> asset.computerType
        }
    }

    private fun buildAssetsSheet(
        branch: BranchEntity?,
        assets: List<AssetEntity>,
        reportTitle: String = "فهرست اموال و دارایی‌های شعبه",
        sheetName: String = "فهرست اموال",
        includeSignatures: Boolean = true
    ): XlsxWorkbookBuilder {
        val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
        val branchTitle = branch?.branchName ?: "شعبه"
        val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
        val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
        val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())

        val hasDualIp = !branch?.secondarySubnetPrefix.isNullOrBlank() || assets.any { it.secondaryIpAddress.isNotBlank() }

        val colWidths = if (hasDualIp) {
            listOf(6.0, 14.0, 13.0, 13.0, 12.5, 15.0, 15.0, 25.0, 16.5, 10.0, 14.5, 14.5, 10.0, 17.0, 17.0, 13.0, 13.0, 20.0)
        } else {
            listOf(6.5, 15.0, 13.5, 13.5, 13.5, 16.0, 16.0, 27.0, 17.5, 11.0, 15.0, 11.0, 18.0, 18.0, 14.0, 13.5, 22.0)
        }

        val builder = XlsxWorkbookBuilder(
            sheetName = sheetName,
            columnWidths = colWidths,
            landscape = true,
            repeatHeaderEndRow = 4,
            freezeTopRows = 4
        )

        builder.addMergedBannerRow("$orgTitle | $reportTitle", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
        val unlabeledTotal = assets.count { !it.hasAssetTag }
        val unlabeledSuffix = if (unlabeledTotal > 0) "  |  فاقد برچسب: ${DateUtils.formatNumber(unlabeledTotal)}" else ""
        builder.addMergedBannerRow(
            "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  مسئول فناوری اطلاعات: $itOfficer  |  تاریخ گزارش: $todayShamsi  |  تعداد کل: ${DateUtils.formatNumber(assets.size)} قلم$unlabeledSuffix",
            XlsxWorkbookBuilder.STYLE_SUB_BANNER,
            25.0
        )
        builder.addBlankRow(8.0)

        val headers = if (hasDualIp) {
            listOf(
                "ردیف", "کد اموال / شناسه", "وضعیت برچسب", "دسته‌بندی", "زیرنوع", "برند / نام کیس", "مدل / مادربورد",
                "مشخصات فنی", "شماره سریال", "نود شبکه", "آدرس IP شعبه اصلی", "آدرس IP شعبه ادغامی", "داخلی VoIP",
                "تحویل‌گیرنده", "محل استقرار", "وضعیت", "تاریخ تحویل", "توضیحات"
            )
        } else {
            listOf(
                "ردیف", "کد اموال / شناسه", "وضعیت برچسب", "دسته‌بندی", "زیرنوع", "برند / نام کیس", "مدل / مادربورد",
                "مشخصات فنی", "شماره سریال", "نود شبکه", "آدرس IP", "داخلی VoIP",
                "تحویل‌گیرنده", "محل استقرار", "وضعیت", "تاریخ تحویل", "توضیحات"
            )
        }
        builder.addSimpleRow(headers, { XlsxWorkbookBuilder.STYLE_TABLE_HEADER }, heightPt = 28.0)

        if (assets.isEmpty()) {
            builder.addMergedBannerRow("هیچ تجهیزی برای نمایش در این گزارش ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 28.0)
        } else {
            val codeCols = if (hasDualIp) listOf(1, 8, 9, 10, 11, 12) else listOf(1, 8, 9, 10, 11)
            val tagCol = 2
            val statusCol = if (hasDualIp) 15 else 14
            assets.forEachIndexed { idx, asset ->
                val isOdd = idx % 2 == 1
                val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
                val displayBrand = if (isPcCase) asset.caseName.ifBlank { "کیس اسمبل‌شده" } else asset.brand
                val displayModel = if (isPcCase) asset.motherboard else asset.model
                val specs = formatAssetSpecsForExport(asset).ifBlank { "---" }
                val assignedDateText = if (asset.assignedDate > 0L) DateUtils.formatShamsiDate(asset.assignedDate) else "---"
                val secondaryIpDisplay = if (BranchPresets.supportsDualIp(asset.category, asset.computerType)) {
                    asset.secondaryIpAddress.ifBlank { "---" }
                } else {
                    "---"
                }

                val values = buildList {
                    add(DateUtils.formatNumber(idx + 1))
                    add(asset.assetCode)
                    add(if (asset.hasAssetTag) "دارای برچسب" else "فاقد برچسب")
                    add(asset.category)
                    add(asset.computerType.ifBlank { "---" })
                    add(displayBrand.ifBlank { "---" })
                    add(displayModel.ifBlank { "---" })
                    add(specs)
                    add(asset.serialNumber.ifBlank { "---" })
                    add(asset.networkNode.ifBlank { "---" })
                    add(asset.ipAddress.ifBlank { "---" })
                    if (hasDualIp) add(secondaryIpDisplay)
                    add(asset.voipExtension.ifBlank { "---" })
                    add(asset.currentEmployeeName.ifBlank { "انبار / بدون تخصیص" })
                    add(asset.currentLocationName.ifBlank { "---" })
                    add(asset.status)
                    add(assignedDateText)
                    add(asset.notes.ifBlank { "---" })
                }
                builder.addSimpleRow(
                    values = values,
                    styleForCol = { col ->
                        when {
                            col == tagCol && !asset.hasAssetTag -> XlsxWorkbookBuilder.STYLE_ALERT
                            col in codeCols -> if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                            col == statusCol && (asset.status.contains("تعمیر") || asset.status.contains("اسقاط")) -> XlsxWorkbookBuilder.STYLE_ALERT
                            col == statusCol && asset.status.contains("فعال") -> XlsxWorkbookBuilder.STYLE_SUCCESS
                            else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                        }
                    },
                    heightPt = 25.0
                )
            }
        }

        if (includeSignatures) {
            builder.addBlankRow(10.0)
            builder.addRow(
                heightPt = 58.0,
                cells = listOf(
                    XlsxWorkbookBuilder.CellSpec(
                        0,
                        "تهیه و تنظیم (فناوری اطلاعات)\n$itOfficer\nتاریخ: $todayShamsi",
                        XlsxWorkbookBuilder.STYLE_SIGNATURE,
                        mergeAcross = if (hasDualIp) 8 else 7
                    ),
                    XlsxWorkbookBuilder.CellSpec(
                        if (hasDualIp) 9 else 8,
                        "تأیید و امضای ریاست / معاونت شعبه\n$branchTitle\nمهر و امضاء",
                        XlsxWorkbookBuilder.STYLE_SIGNATURE,
                        mergeAcross = 8
                    )
                )
            )
        }
        return builder
    }

    private fun buildMaintenanceSheet(
        branch: BranchEntity?,
        tickets: List<MaintenanceTicketEntity>,
        sheetName: String = "تعمیرات و تیکت‌ها"
    ): XlsxWorkbookBuilder {
        val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
        val branchTitle = branch?.branchName ?: "شعبه"
        val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
        val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
        val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())
        val totalCost = tickets.sumOf { it.costAmount }

        val builder = XlsxWorkbookBuilder(
            sheetName = sheetName,
            columnWidths = listOf(7.0, 14.0, 14.0, 20.0, 20.0, 26.0, 14.0, 14.0, 18.0, 11.0, 13.0, 13.0, 13.0, 15.0, 24.0),
            landscape = true,
            repeatHeaderEndRow = 4,
            freezeTopRows = 4
        )

        builder.addMergedBannerRow("$orgTitle | گزارش جامع سوابق نگهداری، خرابی و تعمیرات تجهیزات", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
        builder.addMergedBannerRow(
            "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  تاریخ گزارش: $todayShamsi  |  تعداد تیکت‌ها: ${DateUtils.formatNumber(tickets.size)}  |  جمع هزینه‌ها: ${DateUtils.formatCurrency(totalCost)}",
            XlsxWorkbookBuilder.STYLE_SUB_BANNER,
            25.0
        )
        builder.addBlankRow(8.0)

        builder.addSimpleRow(
            values = listOf(
                "ردیف", "شماره تیکت", "کد اموال", "عنوان تجهیز", "کاربر و واحد", "شرح نقص فنی",
                "نوع تعمیر", "محل تعمیر", "تعمیرکار / پیمانکار", "اولویت", "وضعیت",
                "تاریخ ثبت", "تاریخ تکمیل", "هزینه (تومان)", "اقدامات انجام‌شده"
            ),
            styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
            heightPt = 28.0
        )

        if (tickets.isEmpty()) {
            builder.addMergedBannerRow("هیچ تیکت تعمیراتی در این شعبه ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 28.0)
        } else {
            tickets.forEachIndexed { idx, t ->
                val isOdd = idx % 2 == 1
                val userUnit = listOf(t.employeeName, t.locationName).filter { it.isNotBlank() }.joinToString(" | ").ifBlank { "---" }
                builder.addSimpleRow(
                    values = listOf(
                        DateUtils.formatNumber(idx + 1),
                        t.ticketNumber,
                        t.assetCode,
                        t.assetTitle,
                        userUnit,
                        t.issueDescription,
                        t.repairType.ifBlank { "---" },
                        t.repairLocation.ifBlank { "---" },
                        t.vendorOrServiceCenter.ifBlank { "---" },
                        t.priority,
                        t.status,
                        DateUtils.formatShamsiDate(t.sentDate),
                        t.returnDate?.let { DateUtils.formatShamsiDate(it) } ?: "---",
                        DateUtils.formatNumber(t.costAmount),
                        t.solutionNotes.ifBlank { "---" }
                    ),
                    styleForCol = { col ->
                        when {
                            col in listOf(1, 2) -> if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                            col == 9 && (t.priority == "فوری" || t.priority == "حیاتی") -> XlsxWorkbookBuilder.STYLE_ALERT
                            col == 10 && t.status == "تکمیل شده" -> XlsxWorkbookBuilder.STYLE_SUCCESS
                            else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                        }
                    },
                    heightPt = 26.0
                )
            }
        }

        builder.addBlankRow(8.0)
        builder.addMergedBannerRow(
            "جمع کل هزینه‌های تعمیرات ثبت‌شده: ${DateUtils.formatCurrency(totalCost)}  |  مسئول فناوری اطلاعات: $itOfficer",
            XlsxWorkbookBuilder.STYLE_PLEDGE,
            26.0
        )
        return builder
    }

    private fun buildNetworkSheet(
        branch: BranchEntity?,
        nodes: List<NetworkNodeEntity>,
        sheetName: String = "نقشه شبکه و پچ‌پنل"
    ): XlsxWorkbookBuilder {
        val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
        val branchTitle = branch?.branchName ?: "شعبه"
        val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
        val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())
        val activeCount = nodes.count { it.status == "active" }
        val faultyCount = nodes.count { it.status == "faulty" }

        val hasDualIp = !branch?.secondarySubnetPrefix.isNullOrBlank() || nodes.any { it.secondaryIpAddress.isNotBlank() }
        val nodeColWidths = if (hasDualIp) {
            listOf(6.0, 11.0, 10.0, 10.0, 14.0, 24.0, 15.0, 15.0, 20.0, 18.0)
        } else {
            listOf(8.0, 12.0, 11.0, 11.0, 16.0, 26.0, 17.0, 22.0, 20.0)
        }

        val builder = XlsxWorkbookBuilder(
            sheetName = sheetName,
            columnWidths = nodeColWidths,
            landscape = true,
            repeatHeaderEndRow = 4,
            freezeTopRows = 4
        )

        builder.addMergedBannerRow("$orgTitle | نقشه نودهای شبکه، پچ‌پنل و آدرس‌های IP استاتیک", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
        builder.addMergedBannerRow(
            "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  تاریخ گزارش: $todayShamsi  |  پورت‌های فعال: ${DateUtils.formatNumber(activeCount)} از ${DateUtils.formatNumber(nodes.size)}  |  خراب: ${DateUtils.formatNumber(faultyCount)}",
            XlsxWorkbookBuilder.STYLE_SUB_BANNER,
            25.0
        )
        builder.addBlankRow(8.0)

        val nodeHeaders = if (hasDualIp) {
            listOf("ردیف", "کد نود", "پچ‌پنل", "شماره پورت", "وضعیت پورت", "دستگاه متصل", "آدرس IP شعبه اصلی", "آدرس IP شعبه ادغامی", "کاربر / واحد", "موقعیت رک")
        } else {
            listOf("ردیف", "کد نود", "پچ‌پنل", "شماره پورت", "وضعیت پورت", "دستگاه متصل", "آدرس IP", "کاربر / واحد", "موقعیت رک")
        }
        builder.addSimpleRow(
            values = nodeHeaders,
            styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
            heightPt = 28.0
        )

        if (nodes.isEmpty()) {
            builder.addMergedBannerRow("هیچ نود شبکه‌ای در این شعبه ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 28.0)
        } else {
            val nodeCodeCols = if (hasDualIp) listOf(1, 2, 6, 7) else listOf(1, 2, 6)
            nodes.forEachIndexed { idx, n ->
                val isOdd = idx % 2 == 1
                val statusLabel = when (n.status) {
                    "active" -> "متصل و فعال"
                    "reserved" -> "رزرو / بررسی"
                    "faulty" -> "خراب / قطع"
                    else -> "آزاد"
                }
                val rowValues = buildList {
                    add(DateUtils.formatNumber(idx + 1))
                    add(n.nodeCode)
                    add(n.patchPanel)
                    add(DateUtils.formatNumber(n.portNumber))
                    add(statusLabel)
                    add(n.connectedDeviceTitle.ifBlank { "---" })
                    add(n.ipAddress.ifBlank { "---" })
                    if (hasDualIp) add(n.secondaryIpAddress.ifBlank { "---" })
                    add(n.locationOrUser.ifBlank { "---" })
                    add(n.rackLocation.ifBlank { "---" })
                }
                builder.addSimpleRow(
                    values = rowValues,
                    styleForCol = { col ->
                        when {
                            col in nodeCodeCols -> if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                            col == 4 && n.status == "active" -> XlsxWorkbookBuilder.STYLE_SUCCESS
                            col == 4 && n.status == "faulty" -> XlsxWorkbookBuilder.STYLE_ALERT
                            else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                        }
                    },
                    heightPt = 24.0
                )
            }
        }
        return builder
    }

    private fun buildConsumablesSheet(
        branch: BranchEntity?,
        items: List<ConsumableEntity>,
        issues: List<ConsumableIssueEntity>,
        sheetName: String = "انبار قطعات مصرفی",
        includeIssuesSection: Boolean = false
    ): XlsxWorkbookBuilder {
        val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
        val branchTitle = branch?.branchName ?: "شعبه"
        val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
        val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())
        val inStockCount = items.count { it.status == "موجود در انبار" }
        val assignedCount = items.count { it.status == "تحویل به همکار" }
        val faultyCount = items.count { it.status.contains("خراب") || it.status.contains("اسقاط") }

        val builder = XlsxWorkbookBuilder(
            sheetName = sheetName,
            columnWidths = listOf(6.5, 20.0, 12.5, 17.0, 14.0, 15.0, 11.5, 20.0, 14.5, 17.0, 15.5, 22.0, 13.5, 20.0),
            landscape = true,
            repeatHeaderEndRow = 4,
            freezeTopRows = 4
        )

        builder.addMergedBannerRow("$orgTitle | گزارش انبارداری قطعات مصرفی و اقلام سریال‌دار فناوری اطلاعات", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
        builder.addMergedBannerRow(
            "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  تاریخ گزارش: $todayShamsi  |  کل اقلام: ${DateUtils.formatNumber(items.size)}  |  موجود در انبار: ${DateUtils.formatNumber(inStockCount)}  |  تحویل‌شده: ${DateUtils.formatNumber(assignedCount)}  |  خراب/اسقاط: ${DateUtils.formatNumber(faultyCount)}",
            XlsxWorkbookBuilder.STYLE_SUB_BANNER,
            25.0
        )
        builder.addBlankRow(8.0)

        builder.addSimpleRow(
            values = listOf(
                "ردیف", "نام کالا", "نوع کالا", "شماره سریال", "برند", "مدل",
                "نوع اتصال", "چاپگرهای سازگار", "وضعیت فعلی",
                "تحویل‌گیرنده فعلی", "واحد استقرار", "تجهیز مرتبط", "تاریخ آخرین تغییر", "توضیحات"
            ),
            styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
            heightPt = 28.0
        )

        if (items.isEmpty()) {
            builder.addMergedBannerRow("هیچ کالای مصرفی در انبار شعبه ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 28.0)
        } else {
            items.forEachIndexed { idx, item ->
                val isOdd = idx % 2 == 1
                val lastIssue = issues
                    .filter {
                        (item.serialNumber.isNotBlank() && it.serialNumber.equals(item.serialNumber, ignoreCase = true)) ||
                            (it.consumableId > 0L && it.consumableId == item.id)
                    }
                    .maxByOrNull { it.issuedAt }
                val holderDisplay = item.currentEmployeeName.ifBlank {
                    if (item.status == "موجود در انبار") "انبار فناوری اطلاعات" else lastIssue?.employeeName.orEmpty().ifBlank { "---" }
                }
                val locationDisplay = item.currentLocationName.ifBlank {
                    if (item.status == "موجود در انبار") "انبار فناوری اطلاعات" else lastIssue?.locationName.orEmpty().ifBlank { "---" }
                }
                val linkedAssetDisplay = listOf(item.currentAssetCode, item.currentAssetTitle)
                    .filter { it.isNotBlank() }
                    .joinToString(" - ")
                    .ifBlank { "---" }
                val lastDate = DateUtils.formatShamsiDate(lastIssue?.issuedAt ?: item.updatedAt)

                builder.addSimpleRow(
                    values = listOf(
                        DateUtils.formatNumber(idx + 1),
                        item.name,
                        item.category,
                        item.serialNumber.ifBlank { "---" },
                        item.brand.ifBlank { "---" },
                        item.model.ifBlank { "---" },
                        item.connectionType.ifBlank { "---" },
                        item.compatibleModel.ifBlank { "---" },
                        item.status,
                        holderDisplay,
                        locationDisplay,
                        linkedAssetDisplay,
                        lastDate,
                        item.notes.ifBlank { "---" }
                    ),
                    styleForCol = { col ->
                        when {
                            col == 3 -> if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                            col == 8 && item.status == "موجود در انبار" -> XlsxWorkbookBuilder.STYLE_SUCCESS
                            col == 8 && (item.status.contains("خراب") || item.status.contains("اسقاط")) -> XlsxWorkbookBuilder.STYLE_ALERT
                            else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                        }
                    },
                    heightPt = 25.0
                )
            }
        }

        if (includeIssuesSection) {
            builder.addBlankRow(14.0)
            builder.addMergedBannerRow(
                "تاریخچه و گردش تحویل قطعات مصرفی (${DateUtils.formatNumber(issues.size)} رخداد)",
                XlsxWorkbookBuilder.STYLE_SUB_BANNER,
                26.0
            )
            builder.addSimpleRow(
                values = listOf(
                    "ردیف", "تاریخ عملیات", "شماره سریال", "نام کالای مصرفی", "نوع کالا",
                    "تعداد", "نوع عملیات", "مبدأ / تحویل‌دهنده", "تحویل‌گیرنده", "واحد سازمانی", "کد اموال دستگاه", "دستگاه مرتبط", "توضیحات", ""
                ),
                styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
                heightPt = 28.0
            )
            if (issues.isEmpty()) {
                builder.addMergedBannerRow("هیچ سابقه تحویل کالای مصرفی در این شعبه ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 26.0)
            } else {
                issues.forEachIndexed { idx, issue ->
                    val isOdd = idx % 2 == 1
                    builder.addSimpleRow(
                        values = listOf(
                            DateUtils.formatNumber(idx + 1),
                            DateUtils.formatShamsiDate(issue.issuedAt),
                            issue.serialNumber.ifBlank { "---" },
                            issue.consumableName,
                            issue.category.ifBlank { "---" },
                            "${DateUtils.formatNumber(issue.quantity)} ${issue.unit}".trim(),
                            issue.actionType.ifBlank { "تحویل اولیه" },
                            issue.fromEmployeeName.ifBlank { "انبار فناوری اطلاعات" },
                            issue.employeeName.ifBlank { "---" },
                            issue.locationName.ifBlank { "---" },
                            issue.assetCode.ifBlank { "---" },
                            issue.assetTitle.ifBlank { "---" },
                            issue.notes.ifBlank { "---" },
                            ""
                        ),
                        styleForCol = { col ->
                            when {
                                col in listOf(2, 10) -> if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                                else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                            }
                        },
                        heightPt = 24.0
                    )
                }
            }
        }
        return builder
    }

    private fun buildExecutiveSummarySheet(
        branch: BranchEntity?,
        assets: List<AssetEntity>,
        employees: List<EmployeeEntity>,
        tickets: List<MaintenanceTicketEntity>,
        nodes: List<NetworkNodeEntity>,
        consumables: List<ConsumableEntity>,
        issues: List<ConsumableIssueEntity>
    ): XlsxWorkbookBuilder {
        val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
        val branchTitle = branch?.branchName ?: "شعبه"
        val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
        val provinceCity = listOf(branch?.province.orEmpty(), branch?.city.orEmpty()).filter { it.isNotBlank() }.joinToString(" / ").ifBlank { "---" }
        val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
        val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())

        val assignedAssets = assets.count { it.status.startsWith("فعال") }
        val storageAssets = assets.count { it.status.contains("انبار") }
        val repairAssets = assets.count { it.status.contains("تعمیر") || it.status.contains("اسقاط") }
        val openTickets = tickets.count { it.status != "تکمیل شده" }
        val resolvedTickets = tickets.count { it.status == "تکمیل شده" }
        val totalRepairCost = tickets.sumOf { it.costAmount }
        val activePorts = nodes.count { it.status == "active" }
        val idlePorts = nodes.count { it.status == "idle" }
        val reservedPorts = nodes.count { it.status == "reserved" }
        val faultyPorts = nodes.count { it.status == "faulty" }
        val inStockConsumables = consumables.count { it.status == "موجود در انبار" }
        val assignedConsumables = consumables.count { it.status == "تحویل به همکار" }
        val faultyConsumables = consumables.count { it.status.contains("خراب") || it.status.contains("اسقاط") }

        val builder = XlsxWorkbookBuilder(
            sheetName = "خلاصه مدیریتی",
            columnWidths = listOf(22.0, 18.0, 22.0, 18.0, 22.0, 18.0),
            landscape = true,
            repeatHeaderEndRow = 2,
            freezeTopRows = 2
        )

        builder.addMergedBannerRow("$orgTitle | گزارش جامع مدیریتی شعبه (۶ شیت)", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 36.0)
        builder.addMergedBannerRow(
            "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  استان / شهر: $provinceCity  |  تاریخ تهیه گزارش: $todayShamsi",
            XlsxWorkbookBuilder.STYLE_SUB_BANNER,
            26.0
        )
        builder.addBlankRow(8.0)

        builder.addRow(
            heightPt = 25.0,
            cells = listOf(
                XlsxWorkbookBuilder.CellSpec(0, "نام شعبه / واحد:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                XlsxWorkbookBuilder.CellSpec(1, branchTitle, XlsxWorkbookBuilder.STYLE_META_VALUE),
                XlsxWorkbookBuilder.CellSpec(2, "کد ۴ رقمی شعبه:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                XlsxWorkbookBuilder.CellSpec(3, branchCode, XlsxWorkbookBuilder.STYLE_CODE_EVEN),
                XlsxWorkbookBuilder.CellSpec(4, "مسئول فناوری اطلاعات:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                XlsxWorkbookBuilder.CellSpec(5, itOfficer, XlsxWorkbookBuilder.STYLE_META_VALUE)
            )
        )
        val subnetInfo = listOfNotNull(
            branch?.subnetPrefix?.takeIf { it.isNotBlank() },
            branch?.secondarySubnetPrefix?.takeIf { it.isNotBlank() }?.let { "رنج دوم: $it" }
        ).joinToString(" | ").ifBlank { "---" }
        builder.addRow(
            heightPt = 25.0,
            cells = listOf(
                XlsxWorkbookBuilder.CellSpec(0, "رنج IP شبکه شعبه:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                XlsxWorkbookBuilder.CellSpec(1, subnetInfo, XlsxWorkbookBuilder.STYLE_CODE_ODD, mergeAcross = 2),
                XlsxWorkbookBuilder.CellSpec(4, "تعداد پرسنل ثبت‌شده:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                XlsxWorkbookBuilder.CellSpec(5, "${DateUtils.formatNumber(employees.size)} نفر", XlsxWorkbookBuilder.STYLE_META_VALUE)
            )
        )
        builder.addBlankRow(10.0)

        builder.addSimpleRow(
            values = listOf("شاخص کلیدی (KPI)", "مقدار", "شاخص کلیدی (KPI)", "مقدار", "شاخص کلیدی (KPI)", "مقدار"),
            styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
            heightPt = 28.0
        )

        val kpiRows = listOf(
            listOf("کل اموال ثبت‌شده", DateUtils.formatNumber(assets.size), "اموال فعال و تحویل‌شده", DateUtils.formatNumber(assignedAssets), "اموال موجود در انبار", DateUtils.formatNumber(storageAssets)),
            listOf("اموال در تعمیر / اسقاط", DateUtils.formatNumber(repairAssets), "تیکت‌های تعمیراتی باز", DateUtils.formatNumber(openTickets), "تیکت‌های تکمیل‌شده", DateUtils.formatNumber(resolvedTickets)),
            listOf("جمع کل هزینه‌های تعمیرات", DateUtils.formatCurrency(totalRepairCost), "پورت‌های شبکه فعال", DateUtils.formatNumber(activePorts), "پورت‌های شبکه آزاد", DateUtils.formatNumber(idlePorts)),
            listOf("پورت‌های رزرو / خراب", "${DateUtils.formatNumber(reservedPorts)} رزرو / ${DateUtils.formatNumber(faultyPorts)} خراب", "اقلام مصرفی موجود در انبار", DateUtils.formatNumber(inStockConsumables), "اقلام مصرفی تحویل‌شده / خراب", "${DateUtils.formatNumber(assignedConsumables)} / ${DateUtils.formatNumber(faultyConsumables)}"),
            listOf("کل رخدادهای تحویل مصرفی", DateUtils.formatNumber(issues.size), "کل نودهای شبکه شعبه", DateUtils.formatNumber(nodes.size), "تعداد تیکت‌های ثبت‌شده", DateUtils.formatNumber(tickets.size))
        )
        kpiRows.forEachIndexed { idx, row ->
            val isOdd = idx % 2 == 1
            builder.addSimpleRow(
                values = row,
                styleForCol = { col ->
                    when {
                        col % 2 == 0 -> XlsxWorkbookBuilder.STYLE_META_LABEL
                        idx == 1 && col == 1 && repairAssets > 0 -> XlsxWorkbookBuilder.STYLE_ALERT
                        idx == 1 && col == 3 && openTickets > 0 -> XlsxWorkbookBuilder.STYLE_ALERT
                        idx == 0 && col == 3 -> XlsxWorkbookBuilder.STYLE_SUCCESS
                        else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                    }
                },
                heightPt = 25.0
            )
        }

        builder.addBlankRow(12.0)
        builder.addMergedBannerRow("تفکیک موجودی تجهیزات بر اساس دسته‌بندی", XlsxWorkbookBuilder.STYLE_SUB_BANNER, 25.0)
        builder.addSimpleRow(
            values = listOf("ردیف", "دسته‌بندی تجهیز", "تعداد کل", "فعال / تحویل‌شده", "موجود در انبار", "در تعمیر / اسقاط"),
            styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
            heightPt = 27.0
        )

        val byCategory = assets.groupBy { it.category }.entries.sortedByDescending { it.value.size }
        if (byCategory.isEmpty()) {
            builder.addMergedBannerRow("هنوز هیچ تجهیزی در شعبه ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 26.0)
        } else {
            byCategory.forEachIndexed { idx, (cat, list) ->
                val isOdd = idx % 2 == 1
                val act = list.count { it.status.startsWith("فعال") }
                val sto = list.count { it.status.contains("انبار") }
                val rep = list.count { it.status.contains("تعمیر") || it.status.contains("اسقاط") }
                builder.addSimpleRow(
                    values = listOf(
                        DateUtils.formatNumber(idx + 1),
                        cat,
                        DateUtils.formatNumber(list.size),
                        DateUtils.formatNumber(act),
                        DateUtils.formatNumber(sto),
                        DateUtils.formatNumber(rep)
                    ),
                    styleForCol = { col ->
                        when {
                            col == 5 && rep > 0 -> XlsxWorkbookBuilder.STYLE_ALERT
                            col == 3 && act > 0 -> XlsxWorkbookBuilder.STYLE_SUCCESS
                            else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                        }
                    },
                    heightPt = 24.0
                )
            }
        }

        builder.addBlankRow(12.0)
        builder.addRow(
            heightPt = 60.0,
            cells = listOf(
                XlsxWorkbookBuilder.CellSpec(0, "تهیه و تنظیم (فناوری اطلاعات)\n$itOfficer\nتاریخ: $todayShamsi", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 2),
                XlsxWorkbookBuilder.CellSpec(3, "تأیید و امضای ریاست / معاونت شعبه\n$branchTitle\nمهر و امضاء", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 2)
            )
        )
        return builder
    }

    /**
     * 0. Comprehensive 6-Sheet Branch Excel Workbook (Parity with Desktop `TaminNet_Report_<branchCode>.xlsx`)
     */
    fun exportFullBranchWorkbook(
        context: Context,
        branch: BranchEntity?,
        assets: List<AssetEntity>,
        employees: List<EmployeeEntity>,
        tickets: List<MaintenanceTicketEntity>,
        nodes: List<NetworkNodeEntity>,
        consumables: List<ConsumableEntity>,
        issues: List<ConsumableIssueEntity>
    ): File? {
        return try {
            val safeBranchCode = DateUtils.toEnglishDigits(branch?.branchCode.orEmpty())
                .replace(Regex("[^A-Za-z0-9_-]"), "")
                .ifBlank { "Branch" }
            val file = prepareFile(
                context = context,
                prefix = "TaminNet_Report_$safeBranchCode",
                exactFileName = "TaminNet_Report_${safeBranchCode}.xlsx"
            )
            val sheets = listOf(
                buildExecutiveSummarySheet(branch, assets, employees, tickets, nodes, consumables, issues),
                buildAssetsSheet(branch, assets, sheetName = "فهرست اموال"),
                buildMaintenanceSheet(branch, tickets, sheetName = "تعمیرات و تیکت‌ها"),
                buildNetworkSheet(branch, nodes, sheetName = "نقشه شبکه و پچ‌پنل"),
                buildConsumablesSheet(branch, consumables, issues, sheetName = "انبار قطعات مصرفی", includeIssuesSection = false),
                buildConsumableIssuesSheet(branch, issues, sheetName = "سوابق تحویل مصرفی")
            )
            XlsxWorkbookBuilder.writeMultiSheetWorkbook(file, sheets)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 1. Complete / Filtered Assets Report (.xlsx, RTL, A4 Landscape, Print-Ready)
     */
    fun exportAssetsToExcel(
        context: Context,
        branch: BranchEntity?,
        assets: List<AssetEntity>,
        reportTitle: String = "فهرست اموال و دارایی‌های شعبه"
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_Assets_${branch?.branchCode ?: "Branch"}")
            val builder = buildAssetsSheet(branch, assets, reportTitle = reportTitle, sheetName = "فهرست اموال شعبه")
            builder.writeToFile(file)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 2. Official Right-to-Left Persian Excel Handover Receipt (صورتجلسه تحویل اموال - .xlsx)
     */
    fun exportEmployeeAssetsToExcel(
        context: Context,
        branch: BranchEntity?,
        employee: EmployeeEntity,
        assets: List<AssetEntity>
    ): File? {
        return try {
            val safeId = employee.personnelNumber.ifBlank { employee.id.toString() }
            val file = prepareFile(context, "Tahvil_${safeId}")
            val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
            val branchTitle = branch?.branchName ?: "شعبه"
            val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
            val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
            val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())

            val builder = XlsxWorkbookBuilder(
                sheetName = "صورتجلسه تحویل اموال",
                columnWidths = listOf(7.0, 16.0, 16.0, 22.0, 30.0, 18.0, 12.0, 16.0, 14.0),
                landscape = true,
                repeatHeaderEndRow = 6,
                freezeTopRows = 6
            )

            builder.addMergedBannerRow("$orgTitle | صورتجلسه رسمی تحویل اموال و تجهیزات فناوری اطلاعات", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
            builder.addMergedBannerRow("شعبه: $branchTitle  |  کد شعبه: $branchCode  |  تاریخ تنظیم: $todayShamsi", XlsxWorkbookBuilder.STYLE_SUB_BANNER, 25.0)

            // Employee metadata rows
            builder.addRow(
                heightPt = 24.0,
                cells = listOf(
                    XlsxWorkbookBuilder.CellSpec(0, "نام و نام خانوادگی تحویل‌گیرنده:", XlsxWorkbookBuilder.STYLE_META_LABEL, mergeAcross = 1),
                    XlsxWorkbookBuilder.CellSpec(2, employee.fullName, XlsxWorkbookBuilder.STYLE_META_VALUE, mergeAcross = 1),
                    XlsxWorkbookBuilder.CellSpec(4, "شماره پرسنلی:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                    XlsxWorkbookBuilder.CellSpec(5, DateUtils.toPersianDigits(employee.personnelNumber.ifBlank { "---" }), XlsxWorkbookBuilder.STYLE_META_VALUE),
                    XlsxWorkbookBuilder.CellSpec(6, "کد ملی:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                    XlsxWorkbookBuilder.CellSpec(7, DateUtils.toPersianDigits(employee.nationalCode.ifBlank { "---" }), XlsxWorkbookBuilder.STYLE_META_VALUE, mergeAcross = 1)
                )
            )
            builder.addRow(
                heightPt = 24.0,
                cells = listOf(
                    XlsxWorkbookBuilder.CellSpec(0, "واحد سازمانی:", XlsxWorkbookBuilder.STYLE_META_LABEL, mergeAcross = 1),
                    XlsxWorkbookBuilder.CellSpec(2, employee.defaultLocation.ifBlank { "---" }, XlsxWorkbookBuilder.STYLE_META_VALUE, mergeAcross = 1),
                    XlsxWorkbookBuilder.CellSpec(4, "سمت سازمانی:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                    XlsxWorkbookBuilder.CellSpec(5, employee.roleTitle.ifBlank { "---" }, XlsxWorkbookBuilder.STYLE_META_VALUE),
                    XlsxWorkbookBuilder.CellSpec(6, "تعداد اقلام تحویلی:", XlsxWorkbookBuilder.STYLE_META_LABEL),
                    XlsxWorkbookBuilder.CellSpec(7, "${DateUtils.formatNumber(assets.size)} قلم تجهیز", XlsxWorkbookBuilder.STYLE_META_VALUE, mergeAcross = 1)
                )
            )
            builder.addBlankRow(8.0)

            builder.addSimpleRow(
                values = listOf("ردیف", "کد اموال", "نوع تجهیز", "برند و مدل / کیس", "مشخصات فنی", "شماره سریال", "نود شبکه", "آدرس IP", "وضعیت"),
                styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
                heightPt = 28.0
            )

            if (assets.isEmpty()) {
                builder.addMergedBannerRow("هیچ تجهیزی در حال حاضر به نام این همکار ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 28.0)
            } else {
                assets.forEachIndexed { idx, asset ->
                    val isOdd = idx % 2 == 1
                    val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
                    val titleStr = if (isPcCase) {
                        listOfNotNull(
                            asset.caseName.takeIf { it.isNotBlank() }?.let { "کیس $it" },
                            asset.motherboard.takeIf { it.isNotBlank() }
                        ).joinToString(" | ").ifBlank { "کیس کامپیوتر" }
                    } else {
                        "${asset.brand} ${asset.model}".trim().ifBlank { "---" }
                    }
                    val specs = formatAssetSpecsForExport(asset).ifBlank { "---" }
                    val categoryLabel = if (asset.computerType.isNotBlank()) "${asset.category} | ${asset.computerType}" else asset.category

                    val effectiveSecondaryIp = if (BranchPresets.supportsDualIp(asset.category, asset.computerType)) {
                        asset.secondaryIpAddress
                    } else {
                        ""
                    }
                    builder.addSimpleRow(
                        values = listOf(
                            DateUtils.formatNumber(idx + 1),
                            if (asset.hasAssetTag) asset.assetCode else "${asset.assetCode} (فاقد برچسب)",
                            categoryLabel,
                            titleStr,
                            specs,
                            asset.serialNumber.ifBlank { "---" },
                            asset.networkNode.ifBlank { "---" },
                            listOf(asset.ipAddress, effectiveSecondaryIp)
                                .filter { it.isNotBlank() }
                                .joinToString(" / ")
                                .ifBlank { "---" },
                            asset.status
                        ),
                        styleForCol = { col ->
                            if (col in listOf(1, 5, 6, 7)) {
                                if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                            } else {
                                if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                            }
                        },
                        heightPt = 26.0
                    )
                }
            }

            builder.addBlankRow(10.0)
            builder.addMergedBannerRow(
                "اینجانب ${employee.fullName} با شماره پرسنلی ${DateUtils.toPersianDigits(employee.personnelNumber.ifBlank { "---" })} کلیه اقلام مشروحه فوق را به صورت سالم و کامل تحویل گرفته و متعهد به حفظ، نگهداری و استفاده صحیح اداری از آن‌ها می‌باشم.",
                XlsxWorkbookBuilder.STYLE_PLEDGE,
                38.0
            )
            builder.addBlankRow(10.0)
            builder.addRow(
                heightPt = 74.0,
                cells = listOf(
                    XlsxWorkbookBuilder.CellSpec(0, "امضاء تحویل‌گیرنده\n${employee.fullName}\nتاریخ: $todayShamsi", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 2),
                    XlsxWorkbookBuilder.CellSpec(3, "امضاء مسئول فناوری اطلاعات شعبه\n$itOfficer\nتاریخ: $todayShamsi", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 2),
                    XlsxWorkbookBuilder.CellSpec(6, "تأیید رئیس / معاون شعبه\n$branchTitle\nمهر و امضاء", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 2)
                )
            )

            builder.writeToFile(file)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 3. Maintenance & Repairs Report (.xlsx, RTL, A4 Landscape, Print-Ready)
     */
    fun exportMaintenanceLogToExcel(
        context: Context,
        branch: BranchEntity?,
        tickets: List<MaintenanceTicketEntity>
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_Maintenance_${branch?.branchCode ?: "Branch"}")
            val builder = buildMaintenanceSheet(branch, tickets, sheetName = "گزارش تعمیرات و خرابی")
            builder.writeToFile(file)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 4. Network Nodes, Patch Panels & Static IP Map (.xlsx, RTL, A4 Landscape, Print-Ready)
     */
    fun exportNetworkNodesToExcel(
        context: Context,
        branch: BranchEntity?,
        nodes: List<NetworkNodeEntity>
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_Network_${branch?.branchCode ?: "Branch"}")
            val builder = buildNetworkSheet(branch, nodes, sheetName = "نقشه شبکه و پچ‌پنل")
            builder.writeToFile(file)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 5. Serial-Tracked Consumables Inventory Report (.xlsx, RTL, A4 Landscape, Print-Ready)
     */
    fun exportConsumablesToExcel(
        context: Context,
        branch: BranchEntity?,
        items: List<ConsumableEntity>,
        issues: List<ConsumableIssueEntity> = emptyList()
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_Consumables_${branch?.branchCode ?: "Branch"}")
            val builder = buildConsumablesSheet(branch, items, issues, sheetName = "انبار قطعات مصرفی", includeIssuesSection = false)
            builder.writeToFile(file)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun buildConsumableIssuesSheet(
        branch: BranchEntity?,
        issues: List<ConsumableIssueEntity>,
        reportTitle: String = "گزارش سوابق تحویل و گردش سریال قطعات مصرفی",
        sheetName: String = "سوابق تحویل اقلام مصرفی"
    ): XlsxWorkbookBuilder {
        val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
        val branchTitle = branch?.branchName ?: "شعبه"
        val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
        val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
        val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())

        val builder = XlsxWorkbookBuilder(
            sheetName = sheetName,
            columnWidths = listOf(6.5, 13.5, 17.0, 21.0, 12.5, 16.0, 17.0, 17.0, 15.5, 14.0, 20.0, 22.0),
            landscape = true,
            repeatHeaderEndRow = 4,
            freezeTopRows = 4
        )

        builder.addMergedBannerRow("$orgTitle | $reportTitle", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
        builder.addMergedBannerRow(
            "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  مسئول فناوری اطلاعات: $itOfficer  |  تاریخ گزارش: $todayShamsi  |  تعداد رخداد: ${DateUtils.formatNumber(issues.size)} نوبت",
            XlsxWorkbookBuilder.STYLE_SUB_BANNER,
            25.0
        )
        builder.addBlankRow(8.0)

        builder.addSimpleRow(
            values = listOf(
                "ردیف", "تاریخ عملیات", "شماره سریال", "نام کالای مصرفی", "نوع کالا",
                "نوع عملیات", "مبدأ / تحویل‌دهنده", "تحویل‌گیرنده", "واحد سازمانی", "کد اموال دستگاه", "دستگاه مرتبط", "توضیحات"
            ),
            styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
            heightPt = 28.0
        )

        if (issues.isEmpty()) {
            builder.addMergedBannerRow("هیچ سابقه تحویل کالای مصرفی در این بازه ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 28.0)
        } else {
            issues.forEachIndexed { idx, issue ->
                val isOdd = idx % 2 == 1
                builder.addSimpleRow(
                    values = listOf(
                        DateUtils.formatNumber(idx + 1),
                        DateUtils.formatShamsiDate(issue.issuedAt),
                        issue.serialNumber.ifBlank { "---" },
                        issue.consumableName,
                        issue.category.ifBlank { "---" },
                        issue.actionType.ifBlank { "تحویل اولیه" },
                        issue.fromEmployeeName.ifBlank { "انبار فناوری اطلاعات" },
                        issue.employeeName.ifBlank { "---" },
                        issue.locationName.ifBlank { "---" },
                        issue.assetCode.ifBlank { "---" },
                        issue.assetTitle.ifBlank { "---" },
                        issue.notes.ifBlank { "---" }
                    ),
                    styleForCol = { col ->
                        when {
                            col in listOf(2, 9) -> if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                            else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                        }
                    },
                    heightPt = 25.0
                )
            }
        }

        builder.addBlankRow(10.0)
        builder.addRow(
            heightPt = 58.0,
            cells = listOf(
                XlsxWorkbookBuilder.CellSpec(0, "تهیه و تنظیم (فناوری اطلاعات)\n$itOfficer\nتاریخ: $todayShamsi", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 5),
                XlsxWorkbookBuilder.CellSpec(6, "تأیید و امضای ریاست / معاونت شعبه\n$branchTitle\nمهر و امضاء", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 5)
            )
        )
        return builder
    }

    /**
     * 6. Consumable Issuance & Serial Movement Timeline Report (.xlsx, RTL, A4 Landscape, Print-Ready)
     */
    fun exportConsumableIssuesToExcel(
        context: Context,
        branch: BranchEntity?,
        issues: List<ConsumableIssueEntity>,
        reportTitle: String = "گزارش سوابق تحویل و گردش سریال قطعات مصرفی"
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_ConsumableIssues_${branch?.branchCode ?: "Branch"}")
            val builder = buildConsumableIssuesSheet(branch, issues, reportTitle = reportTitle)
            builder.writeToFile(file)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun shareExportedFile(context: Context, file: File, subject: String = "خروجی اکسل تأمین نت") {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val ext = file.extension.lowercase()
            val mimeType = when (ext) {
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "xls" -> "application/vnd.ms-excel"
                "csv" -> "text/csv"
                else -> "application/octet-stream"
            }

            val isCsv = ext == "csv"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(
                    Intent.EXTRA_TEXT,
                    if (isCsv) "فایل جدول CSV $subject پیوست شد." else "فایل اکسل $subject با فرمت راست‌چین و آماده چاپ پیوست شد."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(
                shareIntent,
                if (isCsv) "ارسال یا ذخیره فایل CSV (.csv)" else "ارسال یا ذخیره فایل اکسل (.xlsx)"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
