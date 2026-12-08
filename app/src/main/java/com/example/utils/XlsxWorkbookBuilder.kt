package com.example.utils

import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin OOXML (.xlsx) Excel Workbook Generator engineered specifically for official Persian RTL reports.
 *
 * Features built into every generated .xlsx file:
 * - Native Excel Right-to-Left worksheet layout (`rightToLeft="1"`)
 * - Persian official typography (`B Nazanin` for Persian text, `Tahoma` bold for LTR asset codes/IPs/serials)
 * - Branded Tamin Cobalt title banner, teal subtitle bar, styled headers, alternating zebra rows, status colors & crisp borders
 * - Complete print-ready A4 page setup (`paperSize="9"`, Landscape/Portrait, `fitToPage="1"`, `fitToWidth="1"`, `fitToHeight="0"`,
 *   horizontal centering, balanced margins, repeating print title rows `_xlnm.Print_Titles`, and Persian page number footer)
 * - Zero third-party library bloat (uses standard JVM ZipOutputStream)
 */
class XlsxWorkbookBuilder(
    private val sheetName: String,
    private val columnWidths: List<Double>,
    private val landscape: Boolean = true,
    private val repeatHeaderEndRow: Int = 0,
    private val freezeTopRows: Int = 0,
    private val hidden: Boolean = false
) {
    companion object {
        const val STYLE_DEFAULT = 0
        const val STYLE_TITLE_BANNER = 1
        const val STYLE_SUB_BANNER = 2
        const val STYLE_META_LABEL = 3
        const val STYLE_META_VALUE = 4
        const val STYLE_TABLE_HEADER = 5
        const val STYLE_DATA_EVEN = 6
        const val STYLE_DATA_ODD = 7
        const val STYLE_CODE_EVEN = 8
        const val STYLE_CODE_ODD = 9
        const val STYLE_ALERT = 10
        const val STYLE_SUCCESS = 11
        const val STYLE_PLEDGE = 12
        const val STYLE_SIGNATURE = 13
        const val STYLE_TEXT_CODE = 14

        fun colLetter(zeroBasedCol: Int): String {
            var n = zeroBasedCol + 1
            val sb = StringBuilder()
            while (n > 0) {
                val rem = (n - 1) % 26
                sb.append(('A'.code + rem).toChar())
                n = (n - 1) / 26
            }
            return sb.reverse().toString()
        }

        private fun xmlEscape(text: String): String {
            val sb = StringBuilder(text.length + 16)
            for (ch in text) {
                when (ch) {
                    '&' -> sb.append("&amp;")
                    '<' -> sb.append("&lt;")
                    '>' -> sb.append("&gt;")
                    '"' -> sb.append("&quot;")
                    '\'' -> sb.append("&apos;")
                    '\r' -> Unit
                    else -> {
                        // Strip invalid XML 1.0 control chars except \t and \n
                        if (ch == '\t' || ch == '\n' || ch.code >= 0x20) {
                            sb.append(ch)
                        }
                    }
                }
            }
            return sb.toString()
        }
        fun sanitizeSheetName(raw: String, fallbackIndex: Int = 1): String {
            return raw
                .replace(Regex("""[\\/*?:\[\]]"""), " ")
                .trim()
                .take(31)
                .ifBlank { "گزارش $fallbackIndex" }
        }

        fun writeMultiSheetWorkbook(outputFile: File, sheets: List<XlsxWorkbookBuilder>) {
            require(sheets.isNotEmpty()) { "At least one sheet is required." }
            val usedNames = mutableSetOf<String>()
            val resolvedNames = sheets.mapIndexed { idx, sheet ->
                val base = sanitizeSheetName(sheet.sheetName, idx + 1)
                var candidate = base
                var suffix = 2
                while (!usedNames.add(candidate)) {
                    val tag = " $suffix"
                    candidate = base.take((31 - tag.length).coerceAtLeast(1)) + tag
                    suffix++
                }
                candidate
            }

            ZipOutputStream(FileOutputStream(outputFile)).use { zip ->
                writeZipEntry(zip, "[Content_Types].xml", buildContentTypesXml(sheets.size))
                writeZipEntry(zip, "_rels/.rels", buildRootRelsXml())
                writeZipEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets, resolvedNames))
                writeZipEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
                writeZipEntry(zip, "xl/styles.xml", buildStylesXml())
                sheets.forEachIndexed { idx, sheet ->
                    writeZipEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", sheet.buildSheetXml(tabSelected = idx == 0))
                }
            }
        }

        private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content.toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()
        }

        private fun buildContentTypesXml(sheetCount: Int): String = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            appendLine("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            appendLine("""  <Default Extension="xml" ContentType="application/xml"/>""")
            appendLine("""  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
            for (i in 1..sheetCount) {
                appendLine("""  <Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
            }
            appendLine("""  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
            append("""</Types>""")
        }

        private fun buildRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
            for (i in 1..sheetCount) {
                appendLine("""  <Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
            }
            appendLine("""  <Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
            append("""</Relationships>""")
        }

        private fun buildWorkbookXml(
            sheets: List<XlsxWorkbookBuilder>,
            resolvedNames: List<String>
        ): String = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
            appendLine("""  <bookViews>""")
            appendLine("""    <workbookView xWindow="0" yWindow="0" windowWidth="24000" windowHeight="14000"/>""")
            appendLine("""  </bookViews>""")
            appendLine("""  <sheets>""")
            sheets.forEachIndexed { idx, sheet ->
                val escapedName = xmlEscape(resolvedNames[idx])
                val stateAttr = if (sheet.hidden) """ state="hidden"""" else ""
                appendLine("""    <sheet name="$escapedName" sheetId="${idx + 1}"$stateAttr r:id="rId${idx + 1}"/>""")
            }
            appendLine("""  </sheets>""")
            val printTitleEntries = sheets.mapIndexedNotNull { idx, sheet ->
                if (sheet.repeatHeaderEndRow > 0) {
                    val escapedName = xmlEscape(resolvedNames[idx]).replace("'", "''")
                    """    <definedName name="_xlnm.Print_Titles" localSheetId="$idx">'$escapedName'!${'$'}1:${'$'}${sheet.repeatHeaderEndRow}</definedName>"""
                } else null
            }
            if (printTitleEntries.isNotEmpty()) {
                appendLine("""  <definedNames>""")
                printTitleEntries.forEach { appendLine(it) }
                appendLine("""  </definedNames>""")
            }
            append("""</workbook>""")
        }

        private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="9">
    <font><sz val="11"/><color rgb="FF0F172A"/><name val="B Nazanin"/><charset val="178"/></font>
    <font><b/><sz val="15"/><color rgb="FFFFFFFF"/><name val="B Nazanin"/><charset val="178"/></font>
    <font><b/><sz val="12"/><color rgb="FF053D70"/><name val="B Nazanin"/><charset val="178"/></font>
    <font><b/><sz val="11"/><color rgb="FF053D70"/><name val="B Nazanin"/><charset val="178"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="B Nazanin"/><charset val="178"/></font>
    <font><b/><sz val="10"/><color rgb="FF053D70"/><name val="Tahoma"/></font>
    <font><b/><sz val="11"/><color rgb="FFB91C1C"/><name val="B Nazanin"/><charset val="178"/></font>
    <font><b/><sz val="11"/><color rgb="FF047857"/><name val="B Nazanin"/><charset val="178"/></font>
    <font><b/><sz val="11"/><color rgb="FF1E293B"/><name val="B Nazanin"/><charset val="178"/></font>
  </fonts>
  <fills count="9">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF053D70"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE0F4F8"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0A5A9C"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF8FAFC"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFEF2F2"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFECFDF5"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="7">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border><left/><right/><top/><bottom style="medium"><color rgb="FF00838F"/></bottom><diagonal/></border>
    <border><left style="thin"><color rgb="FFCBD5E1"/></left><right style="thin"><color rgb="FFCBD5E1"/></right><top style="thin"><color rgb="FFCBD5E1"/></top><bottom style="thin"><color rgb="FFCBD5E1"/></bottom><diagonal/></border>
    <border><left style="thin"><color rgb="FFFFFFFF"/></left><right style="thin"><color rgb="FFFFFFFF"/></right><top style="thin"><color rgb="FF053D70"/></top><bottom style="medium"><color rgb="FF053D70"/></bottom><diagonal/></border>
    <border><left style="thin"><color rgb="FF94A3B8"/></left><right style="thin"><color rgb="FF94A3B8"/></right><top style="thin"><color rgb="FF94A3B8"/></top><bottom style="thin"><color rgb="FF94A3B8"/></bottom><diagonal/></border>
    <border><left style="thin"><color rgb="FF64748B"/></left><right style="thin"><color rgb="FF64748B"/></right><top style="thin"><color rgb="FF64748B"/></top><bottom style="thin"><color rgb="FF64748B"/></bottom><diagonal/></border>
    <border><left style="thin"><color rgb="FFFCA5A5"/></left><right style="thin"><color rgb="FFFCA5A5"/></right><top style="thin"><color rgb="FFFCA5A5"/></top><bottom style="thin"><color rgb="FFFCA5A5"/></bottom><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="15">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0" applyAlignment="1"><alignment horizontal="right" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="3" fillId="4" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="2" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="3" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="4" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="0" fillId="6" borderId="4" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="5" fillId="0" borderId="4" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="1"/></xf>
    <xf numFmtId="0" fontId="5" fillId="6" borderId="4" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="1"/></xf>
    <xf numFmtId="0" fontId="6" fillId="7" borderId="6" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="7" fillId="8" borderId="4" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="8" fillId="4" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="3" fillId="0" borderId="5" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="top" wrapText="1" readingOrder="2"/></xf>
    <xf numFmtId="49" fontId="5" fillId="0" borderId="4" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="1"/></xf>
  </cellXfs>
</styleSheet>"""
    }

    data class CellSpec(
        val colIndex: Int,
        val text: String,
        val styleId: Int,
        val mergeAcross: Int = 0
    )

    private data class RowSpec(
        val rowNum1Based: Int,
        val heightPt: Double,
        val cells: List<CellSpec>
    )

    data class DataValidationSpec(
        val sqref: String,
        val formula1: String,
        val allowBlank: Boolean = true,
        val showErrorMessage: Boolean = false,
        val promptTitle: String = "",
        val prompt: String = ""
    )

    private val rows = mutableListOf<RowSpec>()
    private val merges = mutableListOf<String>()
    private val dataValidations = mutableListOf<DataValidationSpec>()

    fun addListValidation(
        sqref: String,
        formula1: String,
        promptTitle: String = "",
        prompt: String = ""
    ) {
        dataValidations.add(
            DataValidationSpec(
                sqref = sqref,
                formula1 = formula1,
                allowBlank = true,
                showErrorMessage = false,
                promptTitle = promptTitle,
                prompt = prompt
            )
        )
    }

    fun currentRowCount(): Int = rows.size

    fun addMergedBannerRow(text: String, styleId: Int, heightPt: Double = 30.0) {
        val lastCol = (columnWidths.size - 1).coerceAtLeast(0)
        addRow(
            heightPt = heightPt,
            cells = listOf(CellSpec(colIndex = 0, text = text, styleId = styleId, mergeAcross = lastCol))
        )
    }

    fun addBlankRow(heightPt: Double = 8.0) {
        val rowNum = rows.size + 1
        rows.add(RowSpec(rowNum, heightPt, emptyList()))
    }

    fun addRow(heightPt: Double = 24.0, cells: List<CellSpec>) {
        val rowNum = rows.size + 1
        val expanded = mutableListOf<CellSpec>()
        cells.forEach { cell ->
            expanded.add(cell)
            if (cell.mergeAcross > 0) {
                val startRef = "${colLetter(cell.colIndex)}$rowNum"
                val endRef = "${colLetter(cell.colIndex + cell.mergeAcross)}$rowNum"
                merges.add("$startRef:$endRef")
                // Add styled empty placeholder cells across merged span so borders render completely in Excel
                for (offset in 1..cell.mergeAcross) {
                    expanded.add(CellSpec(colIndex = cell.colIndex + offset, text = "", styleId = cell.styleId, mergeAcross = 0))
                }
            }
        }
        rows.add(RowSpec(rowNum, heightPt, expanded.sortedBy { it.colIndex }))
    }

    fun addSimpleRow(values: List<String>, styleForCol: (Int) -> Int, heightPt: Double = 24.0) {
        addRow(
            heightPt = heightPt,
            cells = values.mapIndexed { idx, value ->
                CellSpec(colIndex = idx, text = value, styleId = styleForCol(idx))
            }
        )
    }

    fun writeToFile(outputFile: File) {
        writeMultiSheetWorkbook(outputFile, listOf(this))
    }

    private fun buildSheetXml(tabSelected: Boolean = true): String = buildString {
        val tabSelectedAttr = if (tabSelected) """ tabSelected="1"""" else ""
        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        appendLine("""  <sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>""")
        appendLine("""  <sheetViews>""")
        if (freezeTopRows > 0) {
            appendLine("""    <sheetView$tabSelectedAttr rightToLeft="1" workbookViewId="0">""")
            appendLine("""      <pane ySplit="$freezeTopRows" topLeftCell="A${freezeTopRows + 1}" activePane="bottomLeft" state="frozen"/>""")
            appendLine("""    </sheetView>""")
        } else {
            appendLine("""    <sheetView$tabSelectedAttr rightToLeft="1" workbookViewId="0"/>""")
        }
        appendLine("""  </sheetViews>""")
        appendLine("""  <sheetFormatPr defaultRowHeight="22"/>""")

        // Columns
        appendLine("""  <cols>""")
        columnWidths.forEachIndexed { idx, width ->
            val col1 = idx + 1
            appendLine("""    <col min="$col1" max="$col1" width="$width" customWidth="1"/>""")
        }
        appendLine("""  </cols>""")

        // Sheet data
        appendLine("""  <sheetData>""")
        rows.forEach { row ->
            appendLine("""    <row r="${row.rowNum1Based}" ht="${row.heightPt}" customHeight="1">""")
            row.cells.forEach { cell ->
                val ref = "${colLetter(cell.colIndex)}${row.rowNum1Based}"
                if (cell.text.isEmpty()) {
                    appendLine("""      <c r="$ref" s="${cell.styleId}"/>""")
                } else {
                    appendLine("""      <c r="$ref" s="${cell.styleId}" t="inlineStr"><is><t xml:space="preserve">${xmlEscape(cell.text)}</t></is></c>""")
                }
            }
            appendLine("""    </row>""")
        }
        appendLine("""  </sheetData>""")

        // Merged cells
        if (merges.isNotEmpty()) {
            appendLine("""  <mergeCells count="${merges.size}">""")
            merges.forEach { m ->
                appendLine("""    <mergeCell ref="$m"/>""")
            }
            appendLine("""  </mergeCells>""")
        }

        // Data validations (must appear after mergeCells and before printOptions per OOXML schema)
        if (dataValidations.isNotEmpty()) {
            appendLine("""  <dataValidations count="${dataValidations.size}">""")
            dataValidations.forEach { dv ->
                val promptAttrs = buildString {
                    if (dv.promptTitle.isNotBlank() || dv.prompt.isNotBlank()) {
                        append(""" showInputMessage="1"""")
                        if (dv.promptTitle.isNotBlank()) append(""" promptTitle="${xmlEscape(dv.promptTitle)}"""")
                        if (dv.prompt.isNotBlank()) append(""" prompt="${xmlEscape(dv.prompt)}"""")
                    }
                }
                appendLine(
                    """    <dataValidation type="list" allowBlank="${if (dv.allowBlank) 1 else 0}" showDropDown="0" showErrorMessage="${if (dv.showErrorMessage) 1 else 0}"$promptAttrs sqref="${xmlEscape(dv.sqref)}">"""
                )
                appendLine("""      <formula1>${xmlEscape(dv.formula1)}</formula1>""")
                appendLine("""    </dataValidation>""")
            }
            appendLine("""  </dataValidations>""")
        }

        // Complete Print Setup (A4, Fit all columns to 1 page wide, horizontal centered, page number footer)
        val orientation = if (landscape) "landscape" else "portrait"
        appendLine("""  <printOptions horizontalCentered="1" gridLines="0"/>""")
        appendLine("""  <pageMargins left="0.35" right="0.35" top="0.45" bottom="0.55" header="0.25" footer="0.25"/>""")
        appendLine("""  <pageSetup paperSize="9" orientation="$orientation" fitToWidth="1" fitToHeight="0"/>""")
        appendLine("""  <headerFooter>""")
        appendLine("""    <oddFooter>&amp;Lسامانه مدیریت اموال تأمین نت&amp;Cصفحه &amp;P از &amp;N&amp;Rچاپ رسمی شعبه</oddFooter>""")
        appendLine("""  </headerFooter>""")
        appendLine("""</worksheet>""")
    }
}
