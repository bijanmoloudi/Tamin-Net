package com.example.utils

import android.content.Context
import com.example.data.local.entities.EmployeeEntity
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStreamWriter
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

data class EmployeeImportResult(
    val employees: List<EmployeeEntity>,
    val skippedDuplicates: Int = 0,
    val skippedEmpty: Int = 0
)

/**
 * #24: Bulk Employee Import from Excel (CSV / TSV / Excel SpreadsheetML .xls)
 * Designed for easily importing 200+ Social Security branch staff with core columns:
 * نام و نام خانوادگی (یا نام + نام خانوادگی)، شماره پرسنلی، کد ملی، شماره موبایل، و فیلدهای اختیاری (واحد، سمت، داخلی).
 */
object EmployeeImportHelper {

    fun generateEmployeeTemplateFile(context: Context): File? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()
            val file = File(exportDir, "TaminNet_Personnel_Template.csv")
            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write("\uFEFF")
                    writer.write("نام و نام خانوادگی,شماره پرسنلی,کد ملی,شماره موبایل,واحد سازمانی,سمت سازمانی,داخلی تلفن\n")
                    writer.write("نمونه: علی رضایی,123456,0012345678,09120000000,وصول حق بیمه,کارشناس وصول حق بیمه,201\n")
                }
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun parseEmployeesFromBytes(
        branchId: Long,
        rawBytes: ByteArray,
        existingEmployees: List<EmployeeEntity> = emptyList()
    ): EmployeeImportResult {
        if (rawBytes.isEmpty()) return EmployeeImportResult(emptyList())

        val text = decodeTextSmartly(rawBytes)
        val rows: List<List<String>> = if (text.contains("<Workbook") && text.contains("<Row")) {
            parseSpreadsheetMlRows(text)
        } else {
            parseDelimitedRows(text)
        }

        if (rows.isEmpty()) return EmployeeImportResult(emptyList())

        val headerRow = rows.first().map { normalizeHeader(it) }
        val hasHeader = headerRow.any { h ->
            h.contains("نام") || h.contains("پرسنل") || h.contains("ملی") || h.contains("موبایل") ||
                h.contains("name") || h.contains("personnel") || h.contains("mobile") || h.contains("national")
        }

        val colMap = if (hasHeader) detectColumns(headerRow) else ColumnMapping(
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

        val dataRows = if (hasHeader) rows.drop(1) else rows

        val existingPersonnel = existingEmployees
            .map { DateUtils.toEnglishDigits(it.personnelNumber).trim() }
            .filter { it.isNotBlank() }
            .toMutableSet()
        val existingNational = existingEmployees
            .map { DateUtils.toEnglishDigits(it.nationalCode).trim() }
            .filter { it.isNotBlank() }
            .toMutableSet()
        val existingNames = existingEmployees
            .map { it.fullName.trim() }
            .filter { it.isNotBlank() }
            .toMutableSet()

        val parsed = mutableListOf<EmployeeEntity>()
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

            val personnel = DateUtils.toEnglishDigits(cols.getOrNull(colMap.personnelIdx).orEmpty()).trim()
            val national = DateUtils.toEnglishDigits(cols.getOrNull(colMap.nationalCodeIdx).orEmpty()).trim()
            val mobile = DateUtils.toEnglishDigits(cols.getOrNull(colMap.mobileIdx).orEmpty()).trim()
            val location = cols.getOrNull(colMap.locationIdx).orEmpty().trim()
            val role = cols.getOrNull(colMap.roleIdx).orEmpty().trim()
            val ext = DateUtils.toEnglishDigits(cols.getOrNull(colMap.extensionIdx).orEmpty()).trim()

            val isDuplicate = (personnel.isNotBlank() && personnel in existingPersonnel) ||
                (national.isNotBlank() && national in existingNational) ||
                (personnel.isBlank() && national.isBlank() && rawName in existingNames)

            if (isDuplicate) {
                skippedDuplicates++
                return@forEach
            }

            if (personnel.isNotBlank()) existingPersonnel.add(personnel)
            if (national.isNotBlank()) existingNational.add(national)
            existingNames.add(rawName)

            parsed.add(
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
            employees = parsed,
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
                fullNameIdx == -1 && (h.contains("نام و نام خانوادگی") || h == "نام کامل" || h == "fullname" || h == "full name") ->
                    fullNameIdx = idx
                lastNameIdx == -1 && (h.contains("نام خانوادگی") || h.contains("فامیل") || h.contains("lastname") || h.contains("last name")) ->
                    lastNameIdx = idx
                firstNameIdx == -1 && (h == "نام" || h == "firstname" || h == "first name") ->
                    firstNameIdx = idx
                personnelIdx == -1 && (h.contains("پرسنل") || h.contains("personnel") || h.contains("emp_id")) ->
                    personnelIdx = idx
                nationalCodeIdx == -1 && (h.contains("ملی") || h.contains("national") || h.contains("کدملی")) ->
                    nationalCodeIdx = idx
                mobileIdx == -1 && (h.contains("موبایل") || h.contains("همراه") || h.contains("تلفن") || h.contains("mobile") || h.contains("phone")) && !h.contains("داخلی") ->
                    mobileIdx = idx
                locationIdx == -1 && (h.contains("واحد") || h.contains("اتاق") || h.contains("اداره") || h.contains("unit") || h.contains("department")) ->
                    locationIdx = idx
                roleIdx == -1 && (h.contains("سمت") || h.contains("پست") || h.contains("شغل") || h.contains("role") || h.contains("title")) ->
                    roleIdx = idx
                extensionIdx == -1 && (h.contains("داخلی") || h.contains("ext")) ->
                    extensionIdx = idx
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
        // UTF-8 BOM
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, StandardCharsets.UTF_8)
        }
        // UTF-16 LE / BE BOM
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16BE)
        }
        val utf8 = String(bytes, StandardCharsets.UTF_8)
        // If replacement char appears, fallback to Windows-1256 (common Iranian Excel ANSI CSV export!)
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
