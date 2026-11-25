package com.example.utils

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {

    private val persianDigits = arrayOf("۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹")

    fun toPersianDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatNumber(number: Number): String = toPersianDigits(number.toString())

    fun formatNumber(text: String): String = toPersianDigits(text)

    fun formatCurrency(amount: Long): String {
        val formatted = DecimalFormat("#,###").format(amount)
        return "${toPersianDigits(formatted)} تومان"
    }

    /**
     * Exact Gregorian to Jalali (Shamsi) conversion algorithm (Kazimierz M. Borkowski / JDF standard).
     * Returns Triple(jalaliYear, jalaliMonth, jalaliDay).
     */
    fun gregorianToJalali(gYear: Int, gMonth: Int, gDay: Int): Triple<Int, Int, Int> {
        val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var gy = gYear
        val jyBase = if (gy > 1600) {
            gy -= 1600
            979
        } else {
            gy -= 621
            0
        }
        val gy2 = if (gMonth > 2) gy + 1 else gy
        var days = (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) - 80 +
            gDay + gDaysInMonth[gMonth - 1]
        var jy = jyBase + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
        val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)
        return Triple(jy, jm, jd)
    }

    fun formatShamsiDate(timestamp: Long): String {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        val (jy, jm, jd) = gregorianToJalali(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        val dateStr = String.format(Locale.US, "%04d/%02d/%02d", jy, jm, jd)
        return toPersianDigits(dateStr)
    }

    fun formatShamsiDateTime(timestamp: Long): String {
        return "${formatShamsiDate(timestamp)} - ${formatTime(timestamp)}"
    }

    fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        return toPersianDigits(sdf.format(Date(timestamp)))
    }

    fun formatRelativeTime(timestamp: Long): String {
        val diff = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
        val minutes = diff / (60 * 1000)
        val hours = diff / (60 * 60 * 1000)
        val days = diff / (24 * 60 * 60 * 1000)

        return when {
            minutes < 2 -> "لحظاتی پیش"
            minutes < 60 -> "${toPersianDigits(minutes.toString())} دقیقه پیش"
            hours < 24 -> "${toPersianDigits(hours.toString())} ساعت پیش"
            days == 1L -> "دیروز"
            days < 30 -> "${toPersianDigits(days.toString())} روز پیش"
            else -> formatShamsiDate(timestamp)
        }
    }
}
