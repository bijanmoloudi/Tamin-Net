package com.example.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {

    fun toPersianDigits(text: String): String {
        val persianDigits = arrayOf("۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹")
        var result = text
        for (i in 0..9) {
            result = result.replace(i.toString(), persianDigits[i])
        }
        return result
    }

    fun formatNumber(number: Number): String {
        return toPersianDigits(number.toString())
    }

    fun formatNumber(text: String): String {
        return toPersianDigits(text)
    }

    fun formatShamsiDate(timestamp: Long): String {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        // Simple approximate Persian conversion for offline display
        val shamsiYear = if (month > 3 || (month == 3 && day >= 21)) year - 621 else year - 622
        val shamsiMonth = when (month) {
            1 -> if (day < 21) 10 else 11
            2 -> if (day < 20) 11 else 12
            3 -> if (day < 21) 12 else 1
            4 -> if (day < 21) 1 else 2
            5 -> if (day < 22) 2 else 3
            6 -> if (day < 22) 3 else 4
            7 -> if (day < 23) 4 else 5
            8 -> if (day < 23) 5 else 6
            9 -> if (day < 23) 6 else 7
            10 -> if (day < 23) 7 else 8
            11 -> if (day < 22) 8 else 9
            else -> if (day < 22) 9 else 10
        }
        val shamsiDay = ((day + 9) % 30) + 1

        val dateStr = String.format("%04d/%02d/%02d", shamsiYear, shamsiMonth, shamsiDay)
        return toPersianDigits(dateStr)
    }

    fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return toPersianDigits(sdf.format(Date(timestamp)))
    }

    fun formatRelativeTime(timestamp: Long): String {
        val diff = System.currentTimeMillis() - timestamp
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
