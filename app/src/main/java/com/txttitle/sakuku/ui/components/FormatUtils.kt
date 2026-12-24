package com.txttitle.sakuku.ui.components

import com.txttitle.sakuku.data.local.TransactionEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PeriodOption(
    val key: String, // "ALL" or "YYYY-MM"
    val label: String,
    val shortLabel: String,
    val year: Int? = null,
    val month: Int? = null, // 0..11
)

object FormatUtils {
    private val idLocale = Locale.forLanguageTag("id-ID")
    private val intFormatter: NumberFormat
        get() = NumberFormat.getNumberInstance(idLocale).apply { maximumFractionDigits = 0 }
    private val percentFormatter: NumberFormat
        get() = NumberFormat.getNumberInstance(idLocale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }

    fun formatDigits(value: Long): String = intFormatter.format(kotlin.math.abs(value))
    fun formatRp(value: Long): String = if (value < 0L) "-Rp ${formatDigits(value)}" else "Rp ${formatDigits(value)}"
    fun formatSignedRp(value: Long, tipe: String): String =
        if (tipe == "PEMASUKAN") "+Rp ${formatDigits(value)}" else "-Rp ${formatDigits(value)}"

    fun formatPercent(value: Double): String = "${percentFormatter.format(value)}%"

    fun formatDateTime(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)
        return sdf.format(Date(epochMs))
    }

    fun formatDateShort(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", idLocale)
        return sdf.format(Date(epochMs))
    }

    fun formatInputDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }.take(12)
        val number = digits.toLongOrNull() ?: return ""
        return formatDigits(number)
    }

    fun parseInputDigits(formatted: String): Long {
        val digits = formatted.filter { it.isDigit() }.take(12)
        return digits.toLongOrNull() ?: 0L
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "SK"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }

    fun recentPeriods(): List<PeriodOption> {
        val cal = Calendar.getInstance()
        val fullFmt = SimpleDateFormat("MMMM yyyy", idLocale)
        val shortFmt = SimpleDateFormat("MMM yyyy", idLocale)
        val options = mutableListOf<PeriodOption>()
        repeat(6) {
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val key = "%04d-%02d".format(y, m + 1)
            options.add(
                PeriodOption(
                    key = key,
                    label = fullFmt.format(cal.time).replaceFirstChar { it.uppercase() },
                    shortLabel = shortFmt.format(cal.time).replaceFirstChar { it.uppercase() },
                    year = y,
                    month = m,
                ),
            )
            cal.add(Calendar.MONTH, -1)
        }
        options.add(PeriodOption(key = "ALL", label = "Semua Waktu", shortLabel = "Semua"))
        return options
    }

    fun filterByPeriod(list: List<TransactionEntity>, period: PeriodOption): List<TransactionEntity> {
        if (period.key == "ALL" || period.year == null || period.month == null) return list
        val cal = Calendar.getInstance()
        return list.filter { tx ->
            cal.timeInMillis = tx.tanggalEpochMs
            cal.get(Calendar.YEAR) == period.year && cal.get(Calendar.MONTH) == period.month
        }
    }
}
