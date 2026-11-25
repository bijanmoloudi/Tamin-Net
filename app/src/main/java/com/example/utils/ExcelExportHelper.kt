package com.example.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.entities.*
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

object ExcelExportHelper {

    private fun prepareFile(context: Context, prefix: String, extension: String = "csv"): File {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()
        val fileName = "${prefix}_${System.currentTimeMillis() % 100000}.$extension"
        return File(exportDir, fileName)
    }

    private fun xmlEscape(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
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

    fun exportAssetsToExcel(
        context: Context,
        branch: BranchEntity?,
        assets: List<AssetEntity>,
        reportTitle: String = "فهرست اموال و دارایی‌های شعبه"
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_Assets_${branch?.branchCode ?: "Branch"}", "csv")
            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write("\uFEFF")
                    writer.write("${escapeCsv(reportTitle)} - ${escapeCsv(branch?.branchName ?: "")} (کد شعبه: ${escapeCsv(branch?.branchCode ?: "-")})\n")
                    writer.write("مسئول فناوری اطلاعات:,${escapeCsv(branch?.itOfficerName ?: "-")},تاریخ گزارش:,${DateUtils.formatShamsiDate(System.currentTimeMillis())},تعداد کل:,${assets.size}\n\n")
                    writer.write("ردیف,کد اموال,دسته‌بندی,زیرنوع,برند,مدل,مشخصات فنی,شماره سریال,نود شبکه,آدرس IP,داخلی VoIP,تحویل‌گیرنده,محل استقرار,وضعیت,توضیحات\n")

                    assets.forEachIndexed { index, asset ->
                        val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
                        val displayBrand = if (isPcCase) asset.caseName.ifBlank { "کیس اسمبل‌شده" } else asset.brand
                        val displayModel = if (isPcCase) asset.motherboard else asset.model
                        val specs = formatAssetSpecsForExport(asset)

                        val row = listOf(
                            (index + 1).toString(),
                            escapeCsv(asset.assetCode),
                            escapeCsv(asset.category),
                            escapeCsv(asset.computerType),
                            escapeCsv(displayBrand),
                            escapeCsv(displayModel),
                            escapeCsv(specs),
                            escapeCsv(asset.serialNumber),
                            escapeCsv(asset.networkNode),
                            escapeCsv(asset.ipAddress),
                            escapeCsv(asset.voipExtension),
                            escapeCsv(asset.currentEmployeeName.ifBlank { "انبار / بدون تخصیص" }),
                            escapeCsv(asset.currentLocationName),
                            escapeCsv(asset.status),
                            escapeCsv(asset.notes)
                        ).joinToString(",")
                        writer.write(row + "\n")
                    }
                }
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * #6: Official Right-to-Left (RTL) Persian Excel Handover Receipt (صورتجلسه تحویل اموال)
     * Uses native Excel SpreadsheetML (.xls) with DisplayRightToLeft, Persian font (B Nazanin / Tahoma),
     * official Tamin Cobalt header styling, bordered asset table, and 3-column signature block.
     */
    fun exportEmployeeAssetsToExcel(
        context: Context,
        branch: BranchEntity?,
        employee: EmployeeEntity,
        assets: List<AssetEntity>
    ): File? {
        return try {
            val safeId = employee.personnelNumber.ifBlank { employee.id.toString() }
            val file = prepareFile(context, "Tahvil_${safeId}", "xls")
            val orgTitle = branch?.orgTitle?.ifBlank { "سازمان تأمین اجتماعی" } ?: "سازمان تأمین اجتماعی"
            val branchTitle = branch?.branchName ?: "شعبه"
            val branchCode = DateUtils.toPersianDigits(branch?.branchCode.orEmpty().ifBlank { "---" })
            val itOfficer = branch?.itOfficerName?.ifBlank { "مسئول فناوری اطلاعات" } ?: "مسئول فناوری اطلاعات"
            val todayShamsi = DateUtils.formatShamsiDate(System.currentTimeMillis())

            val xml = buildString {
                appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
                appendLine("""<?mso-application progid="Excel.Sheet"?>""")
                appendLine(
                    """<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:o="urn:schemas-microsoft-com:office:office"
 xmlns:x="urn:schemas-microsoft-com:office:excel"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:html="http://www.w3.org/TR/REC-html40">"""
                )
                appendLine(""" <Styles>""")
                appendLine("""  <Style ss:ID="Default" ss:Name="Normal">""")
                appendLine("""   <Alignment ss:Horizontal="Right" ss:Vertical="Center" ss:ReadingOrder="RightToLeft" ss:WrapText="1"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="12" ss:Color="#0F172A"/>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="TitleBanner">""")
                appendLine("""   <Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:ReadingOrder="RightToLeft" ss:WrapText="1"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="16" ss:Bold="1" ss:Color="#FFFFFF"/>""")
                appendLine("""   <Interior ss:Color="#053D70" ss:Pattern="Solid"/>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="SubBanner">""")
                appendLine("""   <Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:ReadingOrder="RightToLeft"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="13" ss:Bold="1" ss:Color="#053D70"/>""")
                appendLine("""   <Interior ss:Color="#E0F4F8" ss:Pattern="Solid"/>""")
                appendLine("""   <Borders><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="2" ss:Color="#00838F"/></Borders>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="MetaLabel">""")
                appendLine("""   <Alignment ss:Horizontal="Right" ss:Vertical="Center" ss:ReadingOrder="RightToLeft"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="12" ss:Bold="1" ss:Color="#053D70"/>""")
                appendLine("""   <Interior ss:Color="#F1F5F9" ss:Pattern="Solid"/>""")
                appendLine("""   <Borders><Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/></Borders>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="MetaValue">""")
                appendLine("""   <Alignment ss:Horizontal="Right" ss:Vertical="Center" ss:ReadingOrder="RightToLeft"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="12" ss:Color="#0F172A"/>""")
                appendLine("""   <Borders><Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/></Borders>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="TableHeader">""")
                appendLine("""   <Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:ReadingOrder="RightToLeft" ss:WrapText="1"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="12" ss:Bold="1" ss:Color="#FFFFFF"/>""")
                appendLine("""   <Interior ss:Color="#0A5A9C" ss:Pattern="Solid"/>""")
                appendLine("""   <Borders><Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#FFFFFF"/><Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#FFFFFF"/><Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#053D70"/><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="2" ss:Color="#053D70"/></Borders>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="DataCell">""")
                appendLine("""   <Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:ReadingOrder="RightToLeft" ss:WrapText="1"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="11" ss:Color="#0F172A"/>""")
                appendLine("""   <Borders><Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/><Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/><Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/></Borders>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="DataCellMono">""")
                appendLine("""   <Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:ReadingOrder="LeftToRight" ss:WrapText="1"/>""")
                appendLine("""   <Font ss:FontName="Tahoma" ss:Size="10" ss:Bold="1" ss:Color="#053D70"/>""")
                appendLine("""   <Borders><Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/><Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/><Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/></Borders>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="Pledge">""")
                appendLine("""   <Alignment ss:Horizontal="Right" ss:Vertical="Center" ss:ReadingOrder="RightToLeft" ss:WrapText="1"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="12" ss:Bold="1" ss:Color="#1E293B"/>""")
                appendLine("""   <Interior ss:Color="#F8FAFC" ss:Pattern="Solid"/>""")
                appendLine("""   <Borders><Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#CBD5E1"/></Borders>""")
                appendLine("""  </Style>""")
                appendLine("""  <Style ss:ID="SignatureBox">""")
                appendLine("""   <Alignment ss:Horizontal="Center" ss:Vertical="Top" ss:ReadingOrder="RightToLeft" ss:WrapText="1"/>""")
                appendLine("""   <Font ss:FontName="B Nazanin" ss:Size="12" ss:Bold="1" ss:Color="#053D70"/>""")
                appendLine("""   <Borders><Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#64748B"/><Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#64748B"/><Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#64748B"/><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#64748B"/></Borders>""")
                appendLine("""  </Style>""")
                appendLine(""" </Styles>""")

                appendLine(""" <Worksheet ss:Name="صورتجلسه تحویل اموال">""")
                appendLine("""  <Table>""")
                // Column widths
                appendLine("""   <Column ss:Width="42"/>""")   // ردیف
                appendLine("""   <Column ss:Width="95"/>""")   // کد اموال
                appendLine("""   <Column ss:Width="95"/>""")   // نوع تجهیز
                appendLine("""   <Column ss:Width="135"/>""")  // برند و مدل / نام کیس
                appendLine("""   <Column ss:Width="185"/>""")  // مشخصات فنی
                appendLine("""   <Column ss:Width="115"/>""")  // شماره سریال
                appendLine("""   <Column ss:Width="75"/>""")   // نود شبکه
                appendLine("""   <Column ss:Width="95"/>""")   // آدرس IP
                appendLine("""   <Column ss:Width="85"/>""")   // وضعیت

                // Row 1: Official Header
                appendLine("""   <Row ss:Height="34">""")
                appendLine("""    <Cell ss:MergeAcross="8" ss:StyleID="TitleBanner"><Data ss:Type="String">${xmlEscape("$orgTitle | صورتجلسه رسمی تحویل اموال و تجهیزات فناوری اطلاعات")}</Data></Cell>""")
                appendLine("""   </Row>""")

                // Row 2: Branch Subheader
                appendLine("""   <Row ss:Height="26">""")
                appendLine("""    <Cell ss:MergeAcross="8" ss:StyleID="SubBanner"><Data ss:Type="String">${xmlEscape("شعبه: $branchTitle  |  کد شعبه: $branchCode  |  تاریخ تنظیم: $todayShamsi")}</Data></Cell>""")
                appendLine("""   </Row>""")

                // Row 3: Employee Info Row 1
                appendLine("""   <Row ss:Height="24">""")
                appendLine("""    <Cell ss:MergeAcross="1" ss:StyleID="MetaLabel"><Data ss:Type="String">نام و نام خانوادگی تحویل‌گیرنده:</Data></Cell>""")
                appendLine("""    <Cell ss:MergeAcross="1" ss:StyleID="MetaValue"><Data ss:Type="String">${xmlEscape(employee.fullName)}</Data></Cell>""")
                appendLine("""    <Cell ss:StyleID="MetaLabel"><Data ss:Type="String">شماره پرسنلی:</Data></Cell>""")
                appendLine("""    <Cell ss:StyleID="MetaValue"><Data ss:Type="String">${xmlEscape(DateUtils.toPersianDigits(employee.personnelNumber.ifBlank { "---" }))}</Data></Cell>""")
                appendLine("""    <Cell ss:StyleID="MetaLabel"><Data ss:Type="String">کد ملی:</Data></Cell>""")
                appendLine("""    <Cell ss:MergeAcross="1" ss:StyleID="MetaValue"><Data ss:Type="String">${xmlEscape(DateUtils.toPersianDigits(employee.nationalCode.ifBlank { "---" }))}</Data></Cell>""")
                appendLine("""   </Row>""")

                // Row 4: Employee Info Row 2
                appendLine("""   <Row ss:Height="24">""")
                appendLine("""    <Cell ss:MergeAcross="1" ss:StyleID="MetaLabel"><Data ss:Type="String">واحد سازمانی:</Data></Cell>""")
                appendLine("""    <Cell ss:MergeAcross="1" ss:StyleID="MetaValue"><Data ss:Type="String">${xmlEscape(employee.defaultLocation.ifBlank { "---" })}</Data></Cell>""")
                appendLine("""    <Cell ss:StyleID="MetaLabel"><Data ss:Type="String">سمت سازمانی:</Data></Cell>""")
                appendLine("""    <Cell ss:StyleID="MetaValue"><Data ss:Type="String">${xmlEscape(employee.roleTitle.ifBlank { "---" })}</Data></Cell>""")
                appendLine("""    <Cell ss:StyleID="MetaLabel"><Data ss:Type="String">تعداد اقلام تحویلی:</Data></Cell>""")
                appendLine("""    <Cell ss:MergeAcross="1" ss:StyleID="MetaValue"><Data ss:Type="String">${xmlEscape("${DateUtils.formatNumber(assets.size)} قلم تجهیز")}</Data></Cell>""")
                appendLine("""   </Row>""")

                // Blank Spacer Row
                appendLine("""   <Row ss:Height="10"/>""")

                // Table Headers
                appendLine("""   <Row ss:Height="28">""")
                listOf("ردیف", "کد اموال", "نوع تجهیز", "برند و مدل / کیس", "مشخصات فنی", "شماره سریال", "نود شبکه", "آدرس IP", "وضعیت").forEach { col ->
                    appendLine("""    <Cell ss:StyleID="TableHeader"><Data ss:Type="String">${xmlEscape(col)}</Data></Cell>""")
                }
                appendLine("""   </Row>""")

                if (assets.isEmpty()) {
                    appendLine("""   <Row ss:Height="28">""")
                    appendLine("""    <Cell ss:MergeAcross="8" ss:StyleID="DataCell"><Data ss:Type="String">هیچ تجهیزی در حال حاضر به نام این همکار ثبت نشده است.</Data></Cell>""")
                    appendLine("""   </Row>""")
                } else {
                    assets.forEachIndexed { index, asset ->
                        val isPcCase = asset.category == "کامپیوتر" && asset.computerType == "کیس"
                        val titleStr = if (isPcCase) {
                            listOfNotNull(
                                asset.caseName.takeIf { it.isNotBlank() }?.let { "کیس $it" },
                                asset.motherboard.takeIf { it.isNotBlank() }
                            ).joinToString(" | ").ifBlank { "کیس کامپیوتر" }
                        } else {
                            "${asset.brand} ${asset.model}".trim()
                        }
                        val specs = formatAssetSpecsForExport(asset).ifBlank { "---" }

                        appendLine("""   <Row ss:Height="26">""")
                        appendLine("""    <Cell ss:StyleID="DataCell"><Data ss:Type="String">${xmlEscape(DateUtils.formatNumber(index + 1))}</Data></Cell>""")
                        appendLine("""    <Cell ss:StyleID="DataCellMono"><Data ss:Type="String">${xmlEscape(asset.assetCode)}</Data></Cell>""")
                        appendLine("""    <Cell ss:StyleID="DataCell"><Data ss:Type="String">${xmlEscape(if (asset.computerType.isNotBlank()) "${asset.category} (${asset.computerType})" else asset.category)}</Data></Cell>""")
                        appendLine("""    <Cell ss:StyleID="DataCell"><Data ss:Type="String">${xmlEscape(titleStr)}</Data></Cell>""")
                        appendLine("""    <Cell ss:StyleID="DataCell"><Data ss:Type="String">${xmlEscape(specs)}</Data></Cell>""")
                        appendLine("""    <Cell ss:StyleID="DataCellMono"><Data ss:Type="String">${xmlEscape(asset.serialNumber.ifBlank { "---" })}</Data></Cell>""")
                        appendLine("""    <Cell ss:StyleID="DataCellMono"><Data ss:Type="String">${xmlEscape(asset.networkNode.ifBlank { "---" })}</Data></Cell>""")
                        appendLine("""    <Cell ss:StyleID="DataCellMono"><Data ss:Type="String">${xmlEscape(asset.ipAddress.ifBlank { "---" })}</Data></Cell>""")
                        appendLine("""    <Cell ss:StyleID="DataCell"><Data ss:Type="String">${xmlEscape(asset.status)}</Data></Cell>""")
                        appendLine("""   </Row>""")
                    }
                }

                // Spacer
                appendLine("""   <Row ss:Height="12"/>""")

                // Official Commitment / Pledge Paragraph
                appendLine("""   <Row ss:Height="38">""")
                appendLine("""    <Cell ss:MergeAcross="8" ss:StyleID="Pledge"><Data ss:Type="String">${xmlEscape("اینجانب ${employee.fullName} با شماره پرسنلی ${DateUtils.toPersianDigits(employee.personnelNumber.ifBlank { "---" })} کلیه اقلام مشروحه فوق را به صورت سالم و کامل تحویل گرفته و متعهد به حفظ، نگهداری و استفاده صحیح اداری از آن‌ها می‌باشم.")}</Data></Cell>""")
                appendLine("""   </Row>""")

                // Spacer
                appendLine("""   <Row ss:Height="12"/>""")

                // 3-Column Official Signature Block
                appendLine("""   <Row ss:Height="78">""")
                appendLine("""    <Cell ss:MergeAcross="2" ss:StyleID="SignatureBox"><Data ss:Type="String">${xmlEscape("امضاء تحویل‌گیرنده\n${employee.fullName}\nتاریخ: $todayShamsi")}</Data></Cell>""")
                appendLine("""    <Cell ss:MergeAcross="2" ss:StyleID="SignatureBox"><Data ss:Type="String">${xmlEscape("امضاء مسئول فناوری اطلاعات شعبه\n$itOfficer\nتاریخ: $todayShamsi")}</Data></Cell>""")
                appendLine("""    <Cell ss:MergeAcross="2" ss:StyleID="SignatureBox"><Data ss:Type="String">${xmlEscape("تایید رئیس / معاون شعبه\n$branchTitle\nمهر و امضاء")}</Data></Cell>""")
                appendLine("""   </Row>""")

                appendLine("""  </Table>""")
                appendLine("""  <WorksheetOptions xmlns="urn:schemas-microsoft-com:office:excel">""")
                appendLine("""   <DisplayRightToLeft/>""")
                appendLine("""   <PageSetup>""")
                appendLine("""    <Layout x:Orientation="Landscape"/>""")
                appendLine("""    <PageMargins x:Bottom="0.5" x:Left="0.4" x:Right="0.4" x:Top="0.5"/>""")
                appendLine("""   </PageSetup>""")
                appendLine("""   <FitToPage/>""")
                appendLine("""   <Print><FitWidth>1</FitWidth><FitHeight>0</FitHeight></Print>""")
                appendLine("""  </WorksheetOptions>""")
                appendLine(""" </Worksheet>""")
                appendLine("""</Workbook>""")
            }

            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write(xml)
                }
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportMaintenanceLogToExcel(
        context: Context,
        branch: BranchEntity?,
        tickets: List<MaintenanceTicketEntity>
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_Maintenance_${branch?.branchCode ?: "Branch"}", "csv")
            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write("\uFEFF")
                    writer.write("گزارش سوابق نگهداری و تعمیرات - ${escapeCsv(branch?.branchName ?: "")} | تاریخ: ${DateUtils.formatShamsiDate(System.currentTimeMillis())}\n\n")
                    writer.write("شماره تیکت,کد اموال,عنوان تجهیز,کاربر/واحد,شرح نقص فنی,نوع تعمیر,محل تعمیر,تعمیرکار/پیمانکار,اولویت,وضعیت,تاریخ ثبت,تاریخ تکمیل,هزینه (تومان),اقدامات انجام‌شده\n")

                    tickets.forEach { t ->
                        val row = listOf(
                            escapeCsv(t.ticketNumber),
                            escapeCsv(t.assetCode),
                            escapeCsv(t.assetTitle),
                            escapeCsv("${t.employeeName} (${t.locationName})"),
                            escapeCsv(t.issueDescription),
                            escapeCsv(t.repairType),
                            escapeCsv(t.repairLocation),
                            escapeCsv(t.vendorOrServiceCenter),
                            escapeCsv(t.priority),
                            escapeCsv(t.status),
                            escapeCsv(DateUtils.formatShamsiDate(t.sentDate)),
                            escapeCsv(t.returnDate?.let { DateUtils.formatShamsiDate(it) } ?: "-"),
                            t.costAmount.toString(),
                            escapeCsv(t.solutionNotes)
                        ).joinToString(",")
                        writer.write(row + "\n")
                    }
                }
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * #22: VLAN and Switch Port columns removed per branch IT requirement.
     */
    fun exportNetworkNodesToExcel(
        context: Context,
        branch: BranchEntity?,
        nodes: List<NetworkNodeEntity>
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_Network_${branch?.branchCode ?: "Branch"}", "csv")
            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write("\uFEFF")
                    writer.write("نقشه نودهای شبکه، پچ‌پنل و IP استاتیک - ${escapeCsv(branch?.branchName ?: "")} | تاریخ: ${DateUtils.formatShamsiDate(System.currentTimeMillis())}\n\n")
                    writer.write("کد نود,پچ‌پنل,شماره پورت,وضعیت,دستگاه متصل,آدرس IP,کاربر / واحد,موقعیت رک\n")

                    nodes.forEach { n ->
                        val statusLabel = when (n.status) {
                            "active" -> "متصل و فعال"
                            "reserved" -> "رزرو / بررسی"
                            else -> "آزاد"
                        }
                        val row = listOf(
                            escapeCsv(n.nodeCode),
                            escapeCsv(n.patchPanel),
                            n.portNumber.toString(),
                            escapeCsv(statusLabel),
                            escapeCsv(n.connectedDeviceTitle.ifBlank { "-" }),
                            escapeCsv(n.ipAddress.ifBlank { "-" }),
                            escapeCsv(n.locationOrUser.ifBlank { "-" }),
                            escapeCsv(n.rackLocation)
                        ).joinToString(",")
                        writer.write(row + "\n")
                    }
                }
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportConsumablesToExcel(
        context: Context,
        branch: BranchEntity?,
        items: List<ConsumableEntity>
    ): File? {
        return try {
            val file = prepareFile(context, "TaminNet_Consumables_${branch?.branchCode ?: "Branch"}", "csv")
            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write("\uFEFF")
                    writer.write("گزارش موجودی قطعات یدکی و مصرفی IT - ${escapeCsv(branch?.branchName ?: "")} | تاریخ: ${DateUtils.formatShamsiDate(System.currentTimeMillis())}\n\n")
                    writer.write("ردیف,نام قطعه/کارتریج,دسته‌بندی,سازگاری,موجودی فعلی,واحد,حداقل آستانه هشدار,وضعیت موجودی,توضیحات\n")

                    items.forEachIndexed { idx, item ->
                        val status = if (item.quantity <= item.minThreshold) "نیازمند تأمین" else "کافی"
                        val row = listOf(
                            (idx + 1).toString(),
                            escapeCsv(item.name),
                            escapeCsv(item.category),
                            escapeCsv(item.compatibleModel),
                            item.quantity.toString(),
                            escapeCsv(item.unit),
                            item.minThreshold.toString(),
                            escapeCsv(status),
                            escapeCsv(item.notes)
                        ).joinToString(",")
                        writer.write(row + "\n")
                    }
                }
            }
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
                "xls" -> "application/vnd.ms-excel"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                else -> "text/csv"
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, "فایل گزارش $subject پیوست شد.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(shareIntent, "ارسال و اشتراک‌گذاری فایل اکسل").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}
