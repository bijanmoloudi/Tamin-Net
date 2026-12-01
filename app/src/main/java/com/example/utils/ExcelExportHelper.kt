package com.example.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.entities.*
import java.io.File

/**
 * Generates genuine, print-ready, Right-to-Left Persian Microsoft Excel (.xlsx) reports
 * across all modules (Assets, Employee Handover Receipt, Maintenance, Network Map, Consumables).
 */
object ExcelExportHelper {

    private fun prepareFile(context: Context, prefix: String): File {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()
        val fileName = "${prefix}_${System.currentTimeMillis() % 100000}.xlsx"
        return File(exportDir, fileName)
    }

    fun formatAssetSpecsForExport(asset: AssetEntity): String {
        return when (asset.category) {
            "کامپیوتر", "تبلت و لپ‌تاپ" -> listOfNotNull(
                asset.caseName.takeIf { it.isNotBlank() }?.let { "کیس: $it" },
                asset.motherboard.takeIf { it.isNotBlank() }?.let { "مادربورد: $it" },
                listOf(asset.cpuType, asset.cpuSeries).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() }?.let { "CPU: $it" },
                asset.ramSize.takeIf { it.isNotBlank() }?.let { "RAM: $it" },
                asset.storageDetails.takeIf { it.isNotBlank() }?.let { "حافظه: $it" }
            ).joinToString(" | ")
            "مانیتور" -> asset.screenSize.takeIf { it.isNotBlank() }?.let { "سایز: $it" }.orEmpty()
            "UPS" -> asset.powerRating.takeIf { it.isNotBlank() }?.let { "توان: $it" }.orEmpty()
            "تلفن VoIP" -> asset.voipExtension.takeIf { it.isNotBlank() }?.let { "داخلی: $it" }.orEmpty()
            else -> asset.computerType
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
            val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
            val branchTitle = branch?.branchName ?: "شعبه"
            val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
            val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
            val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())

            val hasDualIp = !branch?.secondarySubnetPrefix.isNullOrBlank() || assets.any { it.secondaryIpAddress.isNotBlank() }

            val colWidths = if (hasDualIp) {
                listOf(6.0, 14.0, 13.0, 13.0, 15.0, 15.0, 26.0, 17.0, 10.0, 14.5, 14.5, 10.0, 17.0, 17.0, 13.0, 20.0)
            } else {
                listOf(7.0, 15.0, 14.0, 14.0, 16.0, 16.0, 28.0, 18.0, 11.0, 15.0, 11.0, 18.0, 18.0, 14.0, 22.0)
            }

            val builder = XlsxWorkbookBuilder(
                sheetName = "فهرست اموال شعبه",
                columnWidths = colWidths,
                landscape = true,
                repeatHeaderEndRow = 5,
                freezeTopRows = 5
            )

            builder.addMergedBannerRow("$orgTitle | $reportTitle", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
            builder.addMergedBannerRow(
                "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  مسئول فناوری اطلاعات: $itOfficer  |  تاریخ گزارش: $todayShamsi  |  تعداد کل: ${DateUtils.formatNumber(assets.size)} قلم",
                XlsxWorkbookBuilder.STYLE_SUB_BANNER,
                25.0
            )
            builder.addBlankRow(8.0)

            val headers = if (hasDualIp) {
                listOf(
                    "ردیف", "کد اموال", "دسته‌بندی", "زیرنوع", "برند / نام کیس", "مدل / مادربورد",
                    "مشخصات فنی", "شماره سریال", "نود شبکه", "آدرس IP اول", "آدرس IP دوم", "داخلی VoIP",
                    "تحویل‌گیرنده", "محل استقرار", "وضعیت", "توضیحات"
                )
            } else {
                listOf(
                    "ردیف", "کد اموال", "دسته‌بندی", "زیرنوع", "برند / نام کیس", "مدل / مادربورد",
                    "مشخصات فنی", "شماره سریال", "نود شبکه", "آدرس IP", "داخلی VoIP",
                    "تحویل‌گیرنده", "محل استقرار", "وضعیت", "توضیحات"
                )
            }
            builder.addSimpleRow(headers, { XlsxWorkbookBuilder.STYLE_TABLE_HEADER }, heightPt = 28.0)

            if (assets.isEmpty()) {
                builder.addMergedBannerRow("هیچ تجهیزی برای نمایش در این گزارش ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 28.0)
            } else {
                val codeCols = if (hasDualIp) listOf(1, 7, 8, 9, 10, 11) else listOf(1, 7, 8, 9, 10)
                val statusCol = if (hasDualIp) 14 else 13
                assets.forEachIndexed { idx, asset ->
                    val isOdd = idx % 2 == 1
                    val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
                    val displayBrand = if (isPcCase) asset.caseName.ifBlank { "کیس اسمبل‌شده" } else asset.brand
                    val displayModel = if (isPcCase) asset.motherboard else asset.model
                    val specs = formatAssetSpecsForExport(asset).ifBlank { "---" }

                    val values = buildList {
                        add(DateUtils.formatNumber(idx + 1))
                        add(asset.assetCode)
                        add(asset.category)
                        add(asset.computerType.ifBlank { "---" })
                        add(displayBrand.ifBlank { "---" })
                        add(displayModel.ifBlank { "---" })
                        add(specs)
                        add(asset.serialNumber.ifBlank { "---" })
                        add(asset.networkNode.ifBlank { "---" })
                        add(asset.ipAddress.ifBlank { "---" })
                        if (hasDualIp) add(asset.secondaryIpAddress.ifBlank { "---" })
                        add(asset.voipExtension.ifBlank { "---" })
                        add(asset.currentEmployeeName.ifBlank { "انبار / بدون تخصیص" })
                        add(asset.currentLocationName.ifBlank { "---" })
                        add(asset.status)
                        add(asset.notes.ifBlank { "---" })
                    }
                    builder.addSimpleRow(
                        values = values,
                        styleForCol = { col ->
                            when {
                                col in codeCols -> if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                                col == statusCol && asset.status.contains("تعمیر") -> XlsxWorkbookBuilder.STYLE_ALERT
                                col == statusCol && asset.status.contains("فعال") -> XlsxWorkbookBuilder.STYLE_SUCCESS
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
                    XlsxWorkbookBuilder.CellSpec(0, "تهیه و تنظیم (فناوری اطلاعات)\n$itOfficer\nتاریخ: $todayShamsi", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = if (hasDualIp) 7 else 6),
                    XlsxWorkbookBuilder.CellSpec(if (hasDualIp) 8 else 7, "تأیید و امضای ریاست / معاونت شعبه\n$branchTitle\nمهر و امضاء", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 7)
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

                    builder.addSimpleRow(
                        values = listOf(
                            DateUtils.formatNumber(idx + 1),
                            asset.assetCode,
                            categoryLabel,
                            titleStr,
                            specs,
                            asset.serialNumber.ifBlank { "---" },
                            asset.networkNode.ifBlank { "---" },
                            listOf(asset.ipAddress, asset.secondaryIpAddress)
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
            val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
            val branchTitle = branch?.branchName ?: "شعبه"
            val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
            val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
            val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())
            val totalCost = tickets.sumOf { it.costAmount }

            val builder = XlsxWorkbookBuilder(
                sheetName = "گزارش تعمیرات و خرابی",
                columnWidths = listOf(7.0, 14.0, 14.0, 20.0, 20.0, 26.0, 14.0, 14.0, 18.0, 11.0, 13.0, 13.0, 13.0, 15.0, 24.0),
                landscape = true,
                repeatHeaderEndRow = 5,
                freezeTopRows = 5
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
                                col == 10 && t.status == "تکمیل شده" -> XlsxWorkbookBuilder.STYLE_SUCCESS
                                col == 10 && t.priority == "فوری" -> XlsxWorkbookBuilder.STYLE_ALERT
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
            val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
            val branchTitle = branch?.branchName ?: "شعبه"
            val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
            val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())
            val activeCount = nodes.count { it.status == "active" }

            val hasDualIp = !branch?.secondarySubnetPrefix.isNullOrBlank() || nodes.any { it.secondaryIpAddress.isNotBlank() }
            val nodeColWidths = if (hasDualIp) {
                listOf(6.0, 11.0, 10.0, 10.0, 14.0, 24.0, 15.0, 15.0, 20.0, 18.0)
            } else {
                listOf(8.0, 12.0, 11.0, 11.0, 16.0, 26.0, 17.0, 22.0, 20.0)
            }

            val builder = XlsxWorkbookBuilder(
                sheetName = "نقشه شبکه و پچ‌پنل",
                columnWidths = nodeColWidths,
                landscape = true,
                repeatHeaderEndRow = 5,
                freezeTopRows = 5
            )

            builder.addMergedBannerRow("$orgTitle | نقشه نودهای شبکه، پچ‌پنل و آدرس‌های IP استاتیک", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
            builder.addMergedBannerRow(
                "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  تاریخ گزارش: $todayShamsi  |  پورت‌های فعال: ${DateUtils.formatNumber(activeCount)} از ${DateUtils.formatNumber(nodes.size)}",
                XlsxWorkbookBuilder.STYLE_SUB_BANNER,
                25.0
            )
            builder.addBlankRow(8.0)

            val nodeHeaders = if (hasDualIp) {
                listOf("ردیف", "کد نود", "پچ‌پنل", "شماره پورت", "وضعیت پورت", "دستگاه متصل", "آدرس IP اول", "آدرس IP دوم", "کاربر / واحد", "موقعیت رک")
            } else {
                listOf("ردیف", "کد نود", "پچ‌پنل", "شماره پورت", "وضعیت پورت", "دستگاه متصل", "آدرس IP", "کاربر / واحد", "موقعیت رک")
            }
            builder.addSimpleRow(
                values = nodeHeaders,
                styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
                heightPt = 28.0
            )

            val nodeCodeCols = if (hasDualIp) listOf(1, 2, 6, 7) else listOf(1, 2, 6)
            nodes.forEachIndexed { idx, n ->
                val isOdd = idx % 2 == 1
                val statusLabel = when (n.status) {
                    "active" -> "متصل و فعال"
                    "reserved" -> "رزرو / بررسی"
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
                            else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                        }
                    },
                    heightPt = 24.0
                )
            }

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
            val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
            val branchTitle = branch?.branchName ?: "شعبه"
            val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
            val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())
            val inStockCount = items.count { it.status == "موجود در انبار" }
            val assignedCount = items.count { it.status == "تحویل به همکار" }

            val builder = XlsxWorkbookBuilder(
                sheetName = "انبار قطعات مصرفی",
                columnWidths = listOf(7.0, 22.0, 13.0, 18.0, 18.0, 12.0, 22.0, 15.0, 18.0, 14.0, 22.0),
                landscape = true,
                repeatHeaderEndRow = 5,
                freezeTopRows = 5
            )

            builder.addMergedBannerRow("$orgTitle | گزارش انبارداری قطعات مصرفی و اقلام سریال‌دار فناوری اطلاعات", XlsxWorkbookBuilder.STYLE_TITLE_BANNER, 34.0)
            builder.addMergedBannerRow(
                "شعبه: $branchTitle  |  کد شعبه: $branchCode  |  تاریخ گزارش: $todayShamsi  |  کل اقلام: ${DateUtils.formatNumber(items.size)}  |  موجود در انبار: ${DateUtils.formatNumber(inStockCount)}  |  تحویل‌شده: ${DateUtils.formatNumber(assignedCount)}",
                XlsxWorkbookBuilder.STYLE_SUB_BANNER,
                25.0
            )
            builder.addBlankRow(8.0)

            builder.addSimpleRow(
                values = listOf(
                    "ردیف", "نام کالا", "نوع کالا", "شماره سریال", "برند / مدل",
                    "نوع اتصال", "چاپگرهای سازگار", "وضعیت فعلی",
                    "تحویل‌گیرنده فعلی", "تاریخ آخرین تغییر", "توضیحات"
                ),
                styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
                heightPt = 28.0
            )

            if (items.isEmpty()) {
                builder.addMergedBannerRow("هیچ کالای مصرفی در انبار شعبه ثبت نشده است.", XlsxWorkbookBuilder.STYLE_DATA_EVEN, 28.0)
            } else {
                items.forEachIndexed { idx, item ->
                    val isOdd = idx % 2 == 1
                    val brandModel = listOf(item.brand, item.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "---" }
                    val lastIssue = issues
                        .filter {
                            (item.serialNumber.isNotBlank() && it.serialNumber.equals(item.serialNumber, ignoreCase = true)) ||
                                (it.consumableId > 0L && it.consumableId == item.id)
                        }
                        .maxByOrNull { it.issuedAt }
                    val holderDisplay = item.currentEmployeeName.ifBlank {
                        if (item.status == "موجود در انبار") "انبار IT" else lastIssue?.employeeName.orEmpty().ifBlank { "---" }
                    }
                    val lastDate = DateUtils.formatShamsiDate(lastIssue?.issuedAt ?: item.updatedAt)

                    builder.addSimpleRow(
                        values = listOf(
                            DateUtils.formatNumber(idx + 1),
                            item.name,
                            item.category,
                            item.serialNumber.ifBlank { "---" },
                            brandModel,
                            item.connectionType.ifBlank { "---" },
                            item.compatibleModel.ifBlank { "---" },
                            item.status,
                            holderDisplay,
                            lastDate,
                            item.notes.ifBlank { "---" }
                        ),
                        styleForCol = { col ->
                            when {
                                col == 3 -> if (isOdd) XlsxWorkbookBuilder.STYLE_CODE_ODD else XlsxWorkbookBuilder.STYLE_CODE_EVEN
                                col == 7 && item.status == "موجود در انبار" -> XlsxWorkbookBuilder.STYLE_SUCCESS
                                col == 7 && item.status.contains("اسقاط") -> XlsxWorkbookBuilder.STYLE_ALERT
                                else -> if (isOdd) XlsxWorkbookBuilder.STYLE_DATA_ODD else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                            }
                        },
                        heightPt = 25.0
                    )
                }
            }

            builder.writeToFile(file)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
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
            val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
            val branchTitle = branch?.branchName ?: "شعبه"
            val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
            val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
            val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())

            val builder = XlsxWorkbookBuilder(
                sheetName = "سوابق تحویل اقلام مصرفی",
                columnWidths = listOf(7.0, 14.0, 18.0, 22.0, 13.0, 16.0, 18.0, 18.0, 16.0, 14.0, 22.0),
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
                    "نوع عملیات", "مبدأ / تحویل‌دهنده", "تحویل‌گیرنده", "واحد سازمانی", "کد اموال دستگاه", "توضیحات"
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
                            issue.actionType.ifBlank { "تحویل به همکار" },
                            issue.fromEmployeeName.ifBlank { "انبار IT" },
                            issue.employeeName.ifBlank { "---" },
                            issue.locationName.ifBlank { "---" },
                            issue.assetCode.ifBlank { "---" },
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
                    XlsxWorkbookBuilder.CellSpec(0, "تهیه و تنظیم (فناوری اطلاعات)\n$itOfficer\nتاریخ: $todayShamsi", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 4),
                    XlsxWorkbookBuilder.CellSpec(5, "تأیید و امضای ریاست / معاونت شعبه\n$branchTitle\nمهر و امضاء", XlsxWorkbookBuilder.STYLE_SIGNATURE, mergeAcross = 5)
                )
            )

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

            val mimeType = when (file.extension.lowercase()) {
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "xls" -> "application/vnd.ms-excel"
                else -> "application/octet-stream"
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, "فایل اکسل $subject با فرمت راست‌چین و آماده چاپ پیوست شد.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, "ارسال یا ذخیره فایل اکسل (.xlsx)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
