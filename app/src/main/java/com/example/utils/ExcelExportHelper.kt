package com.example.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.data.local.entities.MaintenanceTicketEntity
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

object ExcelExportHelper {

    fun exportAssetsToExcel(
        context: Context,
        assets: List<AssetEntity>,
        reportTitle: String = "فهرست اموال و دارایی‌های شعبه"
    ): File? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val fileName = "NetTamin_Assets_${System.currentTimeMillis() % 100000}.csv"
            val file = File(exportDir, fileName)

            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    // UTF-8 BOM for Microsoft Excel compatibility
                    writer.write("\uFEFF")

                    // Header row
                    writer.write("ردیف,کد اموال,دسته‌بندی,نوع,برند,مدل,مشخصات فنی,سریال دستگاه,نود شبکه,IP استاتیک شعبه ۱,IP استاتیک شعبه ۲,تحویل گیرنده,محل استقرار,وضعیت,توضیحات\n")

                    assets.forEachIndexed { index, asset ->
                        val specs = buildString {
                            if (asset.screenSize.isNotBlank()) append("سایز: ${asset.screenSize} | ")
                            if (asset.cpuType.isNotBlank()) append("پردازنده: ${asset.cpuType} ${asset.cpuSeries} | ")
                            if (asset.ramSize.isNotBlank()) append("رم: ${asset.ramSize} | ")
                            if (asset.storageDetails.isNotBlank()) append("حافظه: ${asset.storageDetails}")
                        }.trimEnd(' ', '|')

                        val row = listOf(
                            (index + 1).toString(),
                            escapeCsv(asset.assetCode),
                            escapeCsv(asset.category),
                            escapeCsv(asset.computerType),
                            escapeCsv(asset.brand),
                            escapeCsv(asset.model),
                            escapeCsv(specs),
                            escapeCsv(asset.serialNumber),
                            escapeCsv(asset.networkNode),
                            escapeCsv(asset.ipBranch1),
                            escapeCsv(asset.ipBranch2),
                            escapeCsv(asset.currentEmployeeName.ifBlank { "فاقد تخصیص" }),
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

    fun exportEmployeeAssetsToExcel(
        context: Context,
        employee: EmployeeEntity,
        assets: List<AssetEntity>
    ): File? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val fileName = "Tahvil_${employee.personnelNumber}_${System.currentTimeMillis() % 10000}.csv"
            val file = File(exportDir, fileName)

            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write("\uFEFF")
                    writer.write("صورتجلسه تحویل اموال و تجهیزات الکترونیکی\n")
                    writer.write("نام کارمند:,${escapeCsv(employee.fullName)},شماره پرسنلی:,${escapeCsv(employee.personnelNumber)},کد ملی:,${escapeCsv(employee.nationalCode)}\n")
                    writer.write("واحد سازمانی:,${escapeCsv(employee.defaultLocation)},سمت سازمانی:,${escapeCsv(employee.roleTitle)},تاریخ تنظیم:,${DateUtils.formatShamsiDate(System.currentTimeMillis())}\n\n")

                    writer.write("ردیف,کد اموال,دسته‌بندی,برند و مدل,مشخصات فنی,شماره سریال,نود شبکه,IP استاتیک,وضعیت ظاهری\n")

                    assets.forEachIndexed { index, asset ->
                        val specs = "${asset.cpuType} ${asset.cpuSeries} ${asset.ramSize} ${asset.screenSize}".trim()
                        val row = listOf(
                            (index + 1).toString(),
                            escapeCsv(asset.assetCode),
                            escapeCsv(asset.category),
                            escapeCsv("${asset.brand} ${asset.model}"),
                            escapeCsv(specs),
                            escapeCsv(asset.serialNumber),
                            escapeCsv(asset.networkNode),
                            escapeCsv(asset.ipBranch1),
                            "سالم و در حال کار"
                        ).joinToString(",")

                        writer.write(row + "\n")
                    }

                    writer.write("\nاینجانب ${escapeCsv(employee.fullName)} صحت اقلام فوق را تایید نموده و مسئولیت نگهداری آن را می‌پذیرم.\n")
                    writer.write("امضاء تحویل گیرنده:,,,,امضاء مسئول فناوری اطلاعات شعبه:\n")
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
        tickets: List<MaintenanceTicketEntity>
    ): File? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val fileName = "NetTamin_Maintenance_${System.currentTimeMillis() % 100000}.csv"
            val file = File(exportDir, fileName)

            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write("\uFEFF")
                    writer.write("شماره تیکت,کد اموال,عنوان تجهیز,کاربر/واحد,شرح ایراد و نقص,نوع تعمیر,محل تعمیر,اولویت,وضعیت,تاریخ ارسال,اقدامات انجام شده\n")

                    tickets.forEach { t ->
                        val row = listOf(
                            escapeCsv(t.ticketNumber),
                            escapeCsv(t.assetCode),
                            escapeCsv(t.assetTitle),
                            escapeCsv("${t.employeeName} (${t.locationName})"),
                            escapeCsv(t.issueDescription),
                            escapeCsv(t.repairType),
                            escapeCsv(t.repairLocation),
                            escapeCsv(t.priority),
                            escapeCsv(t.status),
                            escapeCsv(DateUtils.formatShamsiDate(t.sentDate)),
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

    fun shareExportedFile(context: Context, file: File, subject: String = "خروجی اکسل نت تأمین") {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, "فایل خروجی داده‌های اموال نت تأمین پیوست شد.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, "ارسال و اشتراک‌گذاری فایل اکسل"))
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
