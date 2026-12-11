package com.example.utils

import android.content.Context
import com.example.data.local.entities.EmployeeEntity
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

data class EmployeeImportResult(
    val employees: List<EmployeeEntity>,
    val updatedEmployees: List<EmployeeEntity> = emptyList(),
    val skippedDuplicates: Int = 0,
    val skippedEmpty: Int = 0
)

/**
 * Bulk Employee Import from real Excel (.xlsx) as well as CSV / TSV / Excel SpreadsheetML (.xls).
 * Supports Upsert matching by personnelNumber -> nationalCode -> fullName.
 */
object EmployeeImportHelper {

    fun generateEmployeeTemplateFile(
        context: Context,
        branchLocations: List<String> = emptyList(),
        jobRoles: List<String> = emptyList()
    ): File? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()
            val file = File(exportDir, "TaminNet_Personnel_Template.xlsx")
            if (file.exists()) file.delete()

            val unitList = branchLocations
                .map { it.trim() }
                .filter { it.isNotBlank() && !BranchPresets.isNonPersonnelLocation(it) }
                .distinct()
                .ifEmpty {
                    BranchPresets.standardBranchLocations(0L)
                        .filter { !BranchPresets.isNonPersonnelLocation(it) }
                        .map { it.name }
                }

            val roleList = jobRoles
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .ifEmpty { BranchPresets.jobRoleGroups.flatMap { it.second }.distinct() }

            val mainSheet = XlsxWorkbookBuilder(
                sheetName = "لیست پرسنل",
                columnWidths = listOf(16.0, 20.0, 16.0, 16.0, 16.0, 24.0, 26.0, 13.0),
                landscape = true,
                repeatHeaderEndRow = 1,
                freezeTopRows = 1
            )
            mainSheet.addSimpleRow(
                values = listOf(
                    "نام",
                    "نام خانوادگی",
                    "شماره پرسنلی",
                    "کد ملی",
                    "شماره موبایل",
                    "واحد سازمانی",
                    "سمت سازمانی",
                    "داخلی تلفن"
                ),
                styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
                heightPt = 28.0
            )
            mainSheet.addSimpleRow(
                values = listOf(
                    "علی",
                    "رضایی",
                    "1001",
                    "4430000001",
                    "09131510000",
                    unitList.firstOrNull().orEmpty(),
                    roleList.firstOrNull().orEmpty(),
                    "101"
                ),
                styleForCol = { col ->
                    if (col in listOf(2, 3, 4, 7)) XlsxWorkbookBuilder.STYLE_TEXT_CODE else XlsxWorkbookBuilder.STYLE_DATA_EVEN
                },
                heightPt = 25.0
            )
            // Pre-format 20 ready-to-type rows so text formatting (@) preserves leading zeros on mobile/nationalCode
            val emptyRow = List(8) { "" }
            for (idx in 0 until 20) {
                val isEven = idx % 2 == 1
                mainSheet.addSimpleRow(
                    values = emptyRow,
                    styleForCol = { col ->
                        when {
                            col in listOf(2, 3, 4, 7) -> XlsxWorkbookBuilder.STYLE_TEXT_CODE
                            isEven -> XlsxWorkbookBuilder.STYLE_DATA_EVEN
                            else -> XlsxWorkbookBuilder.STYLE_DATA_ODD
                        }
                    },
                    heightPt = 24.0
                )
            }
            mainSheet.addListValidation(
                sqref = "F2:F500",
                formula1 = "Lists!\$A\$2:\$A\$${unitList.size + 1}",
                promptTitle = "واحد سازمانی",
                prompt = "از فهرست واحدهای پرسنلی شعبه انتخاب کنید یا نام واحد جدید را وارد نمایید."
            )
            mainSheet.addListValidation(
                sqref = "G2:G500",
                formula1 = "Lists!\$B\$2:\$B\$${roleList.size + 1}",
                promptTitle = "سمت سازمانی",
                prompt = "از فهرست سمت‌های تعریف‌شده انتخاب کنید یا سمت دلخواه وارد نمایید."
            )

            val listsSheet = XlsxWorkbookBuilder(
                sheetName = "Lists",
                columnWidths = listOf(28.0, 30.0),
                landscape = false,
                repeatHeaderEndRow = 0,
                freezeTopRows = 0,
                hidden = true
            )
            listsSheet.addSimpleRow(
                values = listOf("واحدهای پرسنلی شعبه", "سمت‌های سازمانی"),
                styleForCol = { XlsxWorkbookBuilder.STYLE_TABLE_HEADER },
                heightPt = 24.0
            )
            val maxRows = maxOf(unitList.size, roleList.size)
            for (i in 0 until maxRows) {
                listsSheet.addSimpleRow(
                    values = listOf(unitList.getOrNull(i).orEmpty(), roleList.getOrNull(i).orEmpty()),
                    styleForCol = { XlsxWorkbookBuilder.STYLE_DATA_EVEN },
                    heightPt = 22.0
                )
            }

            XlsxWorkbookBuilder.writeMultiSheetWorkbook(file, listOf(mainSheet, listsSheet))
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun generateEmployeeCsvTemplateFile(
        context: Context,
        branchLocations: List<String> = emptyList(),
        jobRoles: List<String> = emptyList()
    ): File? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()
            val file = File(exportDir, "TaminNet_Personnel_Template.csv")
            if (file.exists()) file.delete()
            val sampleUnit = branchLocations
                .firstOrNull { it.isNotBlank() && !BranchPresets.isNonPersonnelLocation(it) }
                ?.trim()
                ?: "وصول حق بیمه"
            val sampleRole = jobRoles.firstOrNull { it.isNotBlank() }?.trim() ?: "کارشناس وصول حق بیمه"
            val csvContent = buildString {
                append("\uFEFF") // UTF-8 BOM so Microsoft Excel opens Persian characters cleanly
                appendLine("نام,نام خانوادگی,شماره پرسنلی,کد ملی,شماره موبایل,واحد سازمانی,سمت سازمانی,داخلی تلفن")
                appendLine("علی,رضایی,1001,4430000001,09131510000,$sampleUnit,$sampleRole,101")
            }
            file.writeText(csvContent, StandardCharsets.UTF_8)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun isXlsxZipBytes(rawBytes: ByteArray): Boolean {
        return rawBytes.size >= 4 &&
            rawBytes[0] == 0x50.toByte() &&
            rawBytes[1] == 0x4B.toByte() &&
            rawBytes[2] == 0x03.toByte() &&
            rawBytes[3] == 0x04.toByte()
    }

    fun parseEmployeesFromBytes(
        branchId: Long,
        rawBytes: ByteArray,
        existingEmployees: List<EmployeeEntity> = emptyList()
    ): EmployeeImportResult {
        if (rawBytes.isEmpty()) return EmployeeImportResult(emptyList())

        val rows: List<List<String>> = if (isXlsxZipBytes(rawBytes)) {
            parseXlsxRows(rawBytes)
        } else {
            val text = decodeTextSmartly(rawBytes)
            if (text.contains("<Workbook") && text.contains("<Row")) {
                parseSpreadsheetMlRows(text)
            } else {
                parseDelimitedRows(text)
            }
        }

        if (rows.isEmpty()) return EmployeeImportResult(emptyList())

        val headerRowIdx = rows.indexOfFirst { row ->
            val norm = row.map { normalizeHeader(it) }
            norm.any { h ->
                h.contains("نام") || h.contains("پرسنل") || h.contains("ملی") || h.contains("موبایل") ||
                    h.contains("name") || h.contains("personnel") || h.contains("mobile") || h.contains("national")
            }
        }
        val hasHeader = headerRowIdx >= 0

        val colMap = if (hasHeader) {
            detectColumns(rows[headerRowIdx].map { normalizeHeader(it) })
        } else if (rows.first().size >= 8) {
            ColumnMapping(
                fullNameIdx = -1,
                firstNameIdx = 0,
                lastNameIdx = 1,
                personnelIdx = 2,
                nationalCodeIdx = 3,
                mobileIdx = 4,
                locationIdx = 5,
                roleIdx = 6,
                extensionIdx = 7
            )
        } else {
            ColumnMapping(
                fullNameIdx = 0,
                firstNameIdx = -1,
                lastNameIdx = -1,
                personnelIdx = 1,
                nationalCodeIdx = 2,
                mobileIdx = 3,
                locationIdx = 4,
                roleIdx = 5,
                extensionIdx = 6
            )
        }

        val dataRows = if (hasHeader) rows.drop(headerRowIdx + 1) else rows

        // Maps for Upsert matching against existing DB employees
        val existingByPersonnel = mutableMapOf<String, EmployeeEntity>()
        val existingByNational = mutableMapOf<String, EmployeeEntity>()
        val existingByName = mutableMapOf<String, EmployeeEntity>()
        existingEmployees.forEach { emp ->
            val p = DateUtils.toEnglishDigits(emp.personnelNumber).trim()
            val n = DateUtils.toEnglishDigits(emp.nationalCode).trim()
            val name = emp.fullName.trim()
            if (p.isNotBlank()) existingByPersonnel[p] = emp
            if (n.isNotBlank()) existingByNational[n] = emp
            if (name.isNotBlank()) existingByName[name] = emp
        }

        // Track newly parsed rows in this file to prevent intra-file duplicates
        val newByPersonnel = mutableSetOf<String>()
        val newByNational = mutableSetOf<String>()
        val newByName = mutableSetOf<String>()
        val updatedById = linkedMapOf<Long, EmployeeEntity>()

        val parsedNew = mutableListOf<EmployeeEntity>()
        var skippedDuplicates = 0
        var skippedEmpty = 0

        dataRows.forEach { cols ->
            val rawName = when {
                colMap.fullNameIdx >= 0 -> cols.getOrNull(colMap.fullNameIdx).orEmpty().trim()
                colMap.firstNameIdx >= 0 || colMap.lastNameIdx >= 0 -> {
                    val f = cols.getOrNull(colMap.firstNameIdx).orEmpty().trim()
                    val l = cols.getOrNull(colMap.lastNameIdx).orEmpty().trim()
                    "$f $l".trim()
                }
                else -> cols.firstOrNull().orEmpty().trim()
            }

            if (rawName.isBlank() || rawName.startsWith("نمونه:")) {
                skippedEmpty++
                return@forEach
            }

            val personnel = cleanNumericIdString(DateUtils.toEnglishDigits(cols.getOrNull(colMap.personnelIdx).orEmpty()).trim())
            val national = cleanNumericIdString(DateUtils.toEnglishDigits(cols.getOrNull(colMap.nationalCodeIdx).orEmpty()).trim())
            val mobile = cleanNumericIdString(DateUtils.toEnglishDigits(cols.getOrNull(colMap.mobileIdx).orEmpty()).trim())
            val location = cols.getOrNull(colMap.locationIdx).orEmpty().trim()
            val role = cols.getOrNull(colMap.roleIdx).orEmpty().trim()
            val ext = cleanNumericIdString(DateUtils.toEnglishDigits(cols.getOrNull(colMap.extensionIdx).orEmpty()).trim())

            // Ignore untouched template sample row if user forgot to clear it
            if (rawName == "علی رضایی" && personnel == "1001" && national == "4430000001") {
                skippedEmpty++
                return@forEach
            }

            // 1. Check for existing DB employee (Upsert match order: personnelNumber -> nationalCode -> fullName)
            val matchedExisting = (personnel.takeIf { it.isNotBlank() }?.let { existingByPersonnel[it] })
                ?: (national.takeIf { it.isNotBlank() }?.let { existingByNational[it] })
                ?: existingByName[rawName]

            if (matchedExisting != null) {
                val base = updatedById[matchedExisting.id] ?: matchedExisting
                val merged = base.copy(
                    fullName = rawName.ifBlank { base.fullName },
                    personnelNumber = personnel.ifBlank { base.personnelNumber },
                    nationalCode = national.ifBlank { base.nationalCode },
                    phoneNumber = mobile.ifBlank { base.phoneNumber },
                    defaultLocation = location.ifBlank { base.defaultLocation },
                    roleTitle = role.ifBlank { base.roleTitle },
                    extensionNumber = ext.ifBlank { base.extensionNumber }
                )
                if (merged != matchedExisting) {
                    updatedById[matchedExisting.id] = merged
                    if (merged.personnelNumber.isNotBlank()) existingByPersonnel[DateUtils.toEnglishDigits(merged.personnelNumber).trim()] = merged
                    if (merged.nationalCode.isNotBlank()) existingByNational[DateUtils.toEnglishDigits(merged.nationalCode).trim()] = merged
                    existingByName[merged.fullName.trim()] = merged
                } else {
                    skippedDuplicates++
                }
                return@forEach
            }

            // 2. Prevent duplicates within the same file
            val isIntraFileDup = (personnel.isNotBlank() && personnel in newByPersonnel) ||
                (national.isNotBlank() && national in newByNational) ||
                (personnel.isBlank() && national.isBlank() && rawName in newByName)

            if (isIntraFileDup) {
                skippedDuplicates++
                return@forEach
            }

            if (personnel.isNotBlank()) newByPersonnel.add(personnel)
            if (national.isNotBlank()) newByNational.add(national)
            newByName.add(rawName)

            parsedNew.add(
                EmployeeEntity(
                    branchId = branchId,
                    fullName = rawName,
                    personnelNumber = personnel,
                    nationalCode = national,
                    phoneNumber = mobile,
                    defaultLocation = location,
                    roleTitle = role,
                    extensionNumber = ext
                )
            )
        }

        return EmployeeImportResult(
            employees = parsedNew,
            updatedEmployees = updatedById.values.toList(),
            skippedDuplicates = skippedDuplicates,
            skippedEmpty = skippedEmpty
        )
    }

    fun parseEmployeesFromStream(
        branchId: Long,
        inputStream: InputStream,
        existingEmployees: List<EmployeeEntity> = emptyList()
    ): EmployeeImportResult {
        val bytes = inputStream.readBytes()
        return parseEmployeesFromBytes(branchId, bytes, existingEmployees)
    }

    private fun cleanNumericIdString(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.endsWith(".0") && trimmed.dropLast(2).all { it.isDigit() }) {
            trimmed.dropLast(2)
        } else {
            trimmed
        }
    }

    private fun parseXlsxRows(rawBytes: ByteArray): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var firstSheetBytes: ByteArray? = null
        var sheet1Bytes: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val entryName = entry.name.replace('\\', '/')
                when {
                    entryName.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                        sharedStringsBytes = zis.readBytes()
                    }
                    entryName.equals("xl/worksheets/sheet1.xml", ignoreCase = true) -> {
                        sheet1Bytes = zis.readBytes()
                    }
                    firstSheetBytes == null &&
                        entryName.startsWith("xl/worksheets/sheet", ignoreCase = true) &&
                        entryName.endsWith(".xml", ignoreCase = true) -> {
                        firstSheetBytes = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val targetSheet = sheet1Bytes ?: firstSheetBytes ?: return emptyList()
        val sharedStrings = sharedStringsBytes?.let { parseSharedStringsXml(it) } ?: emptyList()
        return parseWorksheetXml(targetSheet, sharedStrings)
    }

    private fun parseSharedStringsXml(xmlBytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var inSi = false
        val currentText = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTagName(parser.name)) {
                        "si" -> {
                            inSi = true
                            currentText.clear()
                        }
                        "t" -> if (inSi) {
                            currentText.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (localTagName(parser.name) == "si" && inSi) {
                        result.add(currentText.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var inRow = false
        var currentRowCells = mutableMapOf<Int, String>()
        var nextAutoCol = 0

        var inCell = false
        var currentColIdx = 0
        var currentCellType = ""
        val currentCellValue = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTagName(parser.name)) {
                        "row" -> {
                            inRow = true
                            currentRowCells = mutableMapOf()
                            nextAutoCol = 0
                        }
                        "c" -> if (inRow) {
                            inCell = true
                            currentCellValue.clear()
                            val ref = parser.getAttributeValue(null, "r").orEmpty()
                            currentColIdx = parseColIndexFromRef(ref) ?: nextAutoCol
                            nextAutoCol = currentColIdx + 1
                            currentCellType = parser.getAttributeValue(null, "t").orEmpty()
                        }
                        "v" -> if (inCell) {
                            currentCellValue.append(parser.nextText())
                        }
                        "t" -> if (inCell) {
                            currentCellValue.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localTagName(parser.name)) {
                        "c" -> if (inCell) {
                            val rawVal = currentCellValue.toString()
                            val resolved = when (currentCellType) {
                                "s" -> rawVal.trim().toIntOrNull()?.let { idx -> sharedStrings.getOrNull(idx) }.orEmpty()
                                "inlineStr", "str" -> rawVal
                                else -> cleanNumericIdString(rawVal)
                            }.trim()
                            currentRowCells[currentColIdx] = resolved
                            inCell = false
                        }
                        "row" -> if (inRow) {
                            val maxCol = currentRowCells.keys.maxOrNull() ?: -1
                            if (maxCol >= 0) {
                                val rowList = (0..maxCol).map { col -> currentRowCells[col].orEmpty() }
                                if (rowList.any { it.isNotBlank() }) {
                                    rows.add(rowList)
                                }
                            }
                            inRow = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun localTagName(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val colon = raw.indexOf(':')
        return if (colon >= 0) raw.substring(colon + 1) else raw
    }

    private fun parseColIndexFromRef(cellRef: String): Int? {
        if (cellRef.isBlank()) return null
        val letters = cellRef.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return null
        var col = 0
        for (ch in letters) {
            col = col * 26 + (ch.code - 'A'.code + 1)
        }
        return col - 1
    }

    private data class ColumnMapping(
        val fullNameIdx: Int,
        val firstNameIdx: Int,
        val lastNameIdx: Int,
        val personnelIdx: Int,
        val nationalCodeIdx: Int,
        val mobileIdx: Int,
        val locationIdx: Int,
        val roleIdx: Int,
        val extensionIdx: Int
    )

    private fun normalizeHeader(raw: String): String {
        return raw.replace("\uFEFF", "")
            .replace("ي", "ی")
            .replace("ك", "ک")
            .replace("‌", " ")
            .trim()
            .lowercase()
    }

    private fun detectColumns(headers: List<String>): ColumnMapping {
        var fullNameIdx = -1
        var firstNameIdx = -1
        var lastNameIdx = -1
        var personnelIdx = -1
        var nationalCodeIdx = -1
        var mobileIdx = -1
        var locationIdx = -1
        var roleIdx = -1
        var extensionIdx = -1

        headers.forEachIndexed { idx, h ->
            when {
                personnelIdx == -1 && (h.contains("پرسنل") || h.contains("personnel") || h.contains("emp_id")) ->
                    personnelIdx = idx
                nationalCodeIdx == -1 && (h.contains("ملی") || h.contains("national") || h.contains("کدملی")) ->
                    nationalCodeIdx = idx
                extensionIdx == -1 && (h.contains("داخلی") || h.contains("ext")) ->
                    extensionIdx = idx
                mobileIdx == -1 && (h.contains("موبایل") || h.contains("همراه") || h.contains("تلفن") || h.contains("mobile") || h.contains("phone")) && !h.contains("داخلی") ->
                    mobileIdx = idx
                locationIdx == -1 && (h.contains("واحد") || h.contains("بخش") || h.contains("اتاق") || h.contains("اداره") || h.contains("unit") || h.contains("department")) ->
                    locationIdx = idx
                roleIdx == -1 && (h.contains("سمت") || h.contains("پست") || h.contains("شغل") || h.contains("role") || h.contains("title")) ->
                    roleIdx = idx
                fullNameIdx == -1 && (h.contains("نام و نام خانوادگی") || h.contains("نام کامل") || h.contains("full name") || h.contains("fullname")) ->
                    fullNameIdx = idx
                lastNameIdx == -1 && (h.contains("نام خانوادگی") || h.contains("فامیل") || h.contains("last name") || h.contains("lastname")) ->
                    lastNameIdx = idx
                firstNameIdx == -1 && (h == "نام" || h == "نام کوچک" || h == "first name" || h == "firstname" || h == "name") ->
                    firstNameIdx = idx
            }
        }

        if (fullNameIdx == -1 && firstNameIdx == -1 && lastNameIdx == -1) {
            fullNameIdx = headers.indexOfFirst { it.contains("نام") || it.contains("name") }.takeIf { it >= 0 } ?: 0
        }

        return ColumnMapping(
            fullNameIdx = fullNameIdx,
            firstNameIdx = firstNameIdx,
            lastNameIdx = lastNameIdx,
            personnelIdx = personnelIdx,
            nationalCodeIdx = nationalCodeIdx,
            mobileIdx = mobileIdx,
            locationIdx = locationIdx,
            roleIdx = roleIdx,
            extensionIdx = extensionIdx
        )
    }

    private fun decodeTextSmartly(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, StandardCharsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16BE)
        }
        val utf8 = String(bytes, StandardCharsets.UTF_8)
        return if (utf8.contains('\uFFFD')) {
            try {
                String(bytes, Charset.forName("windows-1256"))
            } catch (_: Exception) {
                utf8
            }
        } else {
            utf8
        }
    }

    private fun parseDelimitedRows(text: String): List<List<String>> {
        val lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n").filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val firstLine = lines.first()
        val delimiter = when {
            firstLine.count { it == '\t' } >= firstLine.count { it == ',' } && firstLine.contains('\t') -> '\t'
            firstLine.count { it == ';' } > firstLine.count { it == ',' } -> ';'
            else -> ','
        }
        return lines.map { parseCsvLine(it, delimiter) }
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    private fun parseSpreadsheetMlRows(xml: String): List<List<String>> {
        val rowRegex = Regex("""<Row[^>]*>(.*?)</Row>""", RegexOption.DOT_MATCHES_ALL)
        val cellRegex = Regex("""<Data[^>]*>(.*?)</Data>""", RegexOption.DOT_MATCHES_ALL)
        return rowRegex.findAll(xml).mapNotNull { rowMatch ->
            val cells = cellRegex.findAll(rowMatch.groupValues[1]).map { m ->
                m.groupValues[1]
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&apos;", "'")
                    .trim()
            }.toList()
            if (cells.isEmpty()) null else cells
        }.toList()
    }
}
