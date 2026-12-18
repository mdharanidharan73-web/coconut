package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FormatUtils {

    private val indianLocale = Locale("en", "IN")

    fun formatCurrency(
        amount: Double,
        currencySymbol: String = "₹",
        includeDecimals: Boolean = false
    ): String {
        val formatter = NumberFormat.getNumberInstance(indianLocale)
        if (includeDecimals) {
            formatter.minimumFractionDigits = 2
            formatter.maximumFractionDigits = 2
        } else {
            val hasFraction = kotlin.math.abs(amount % 1.0) > 0.009
            formatter.minimumFractionDigits = if (hasFraction) 2 else 0
            formatter.maximumFractionDigits = 2
        }
        val sym = currencySymbol.ifBlank { "₹" }
        val sign = if (amount < 0) "-" else ""
        return "$sign$sym${formatter.format(kotlin.math.abs(amount))}"
    }

    fun formatCurrencyCompact(amount: Double, currencySymbol: String = "₹"): String {
        return formatCurrency(amount, currencySymbol = currencySymbol, includeDecimals = false)
    }

    fun formatNumber(value: Int): String {
        return NumberFormat.getIntegerInstance(indianLocale).format(value)
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatDayShort(millis: Long): String {
        val sdf = SimpleDateFormat("EEE", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatDateShort(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun isSameDay(millisA: Long, millisB: Long): Boolean {
        val calA = Calendar.getInstance().apply { timeInMillis = millisA }
        val calB = Calendar.getInstance().apply { timeInMillis = millisB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    fun isSameWeek(millisA: Long, millisB: Long): Boolean {
        val calA = Calendar.getInstance().apply { timeInMillis = millisA }
        val calB = Calendar.getInstance().apply { timeInMillis = millisB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.WEEK_OF_YEAR) == calB.get(Calendar.WEEK_OF_YEAR)
    }

    fun isSameMonth(millisA: Long, millisB: Long): Boolean {
        val calA = Calendar.getInstance().apply { timeInMillis = millisA }
        val calB = Calendar.getInstance().apply { timeInMillis = millisB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.MONTH) == calB.get(Calendar.MONTH)
    }

    fun isWithinDayRange(targetMillis: Long, startMillis: Long, endMillis: Long): Boolean {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = minOf(startMillis, endMillis)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = maxOf(startMillis, endMillis)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return targetMillis in startCal.timeInMillis..endCal.timeInMillis
    }

    fun generateInvoiceNumber(prefix: String, sequence: Int): String {
        val cleanPrefix = prefix.trim().ifEmpty { "MTC" }.uppercase(Locale.ENGLISH)
        val year = Calendar.getInstance().get(Calendar.YEAR)
        return "$cleanPrefix-$year-${sequence.toString().padStart(4, '0')}"
    }
}
