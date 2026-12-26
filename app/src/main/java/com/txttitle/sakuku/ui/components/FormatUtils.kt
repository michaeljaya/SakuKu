package com.txttitle.sakuku.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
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

    // Cached ThreadLocal formatters eliminate per-frame allocations inside LazyColumn rows
    private val intFormatterTL = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(idLocale).apply { maximumFractionDigits = 0 }
    }
    private val percentFormatterTL = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(idLocale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
    }
    private val dateTimeFormatterTL = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)
    }
    private val dateShortFormatterTL = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy", idLocale)
    }
    private val monthFullFormatterTL = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", idLocale)
    }
    private val monthShortFormatterTL = ThreadLocal.withInitial {
        SimpleDateFormat("MMM yyyy", idLocale)
    }

    fun formatDigits(value: Long): String = intFormatterTL.get()!!.format(kotlin.math.abs(value))
    fun formatRp(value: Long): String = if (value < 0L) "-Rp ${formatDigits(value)}" else "Rp ${formatDigits(value)}"
    fun formatSignedRp(value: Long, tipe: String): String =
        if (tipe == "PEMASUKAN") "+Rp ${formatDigits(value)}" else "-Rp ${formatDigits(value)}"

    fun formatPercent(value: Double): String = "${percentFormatterTL.get()!!.format(value)}%"

    fun formatDateTime(epochMs: Long): String = dateTimeFormatterTL.get()!!.format(Date(epochMs))
    fun formatDateShort(epochMs: Long): String = dateShortFormatterTL.get()!!.format(Date(epochMs))

    fun formatInputDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }.take(12)
        val number = digits.toLongOrNull() ?: return ""
        return formatDigits(number)
    }

    fun cleanInputDigits(raw: String): String {
        val trimmed = raw.trim()
        // Strip pasted currency decimal suffix like "150.000,00" or "50.00" so values don't inflate 100x
        val withoutDecimals = trimmed
            .replace(Regex(""",\d{1,2}$"""), "")
            .replace(Regex("""\.\d{1,2}$"""), "")
        return withoutDecimals.filter { it.isDigit() }.trimStart('0').take(12)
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
        val fullFmt = monthFullFormatterTL.get()!!
        val shortFmt = monthShortFormatterTL.get()!!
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

    /**
     * Returns only the current month plus months that actually contain user transactions
     * (newest first), adding "Semua Waktu" only when more than one month has data.
     */
    fun periodsForTransactions(transactions: List<TransactionEntity>): List<PeriodOption> {
        val cal = Calendar.getInstance()
        val nowYear = cal.get(Calendar.YEAR)
        val nowMonth = cal.get(Calendar.MONTH)
        val monthPairs = linkedSetOf(nowYear to nowMonth)
        for (tx in transactions) {
            cal.timeInMillis = tx.tanggalEpochMs
            monthPairs.add(cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH))
        }
        val sorted = monthPairs.sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
        val fullFmt = monthFullFormatterTL.get()!!
        val shortFmt = monthShortFormatterTL.get()!!
        val options = sorted.map { (y, m) ->
            cal.set(y, m, 1, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            PeriodOption(
                key = "%04d-%02d".format(y, m + 1),
                label = fullFmt.format(cal.time).replaceFirstChar { it.uppercase() },
                shortLabel = shortFmt.format(cal.time).replaceFirstChar { it.uppercase() },
                year = y,
                month = m,
            )
        }.toMutableList()
        if (options.size > 1) {
            options.add(PeriodOption(key = "ALL", label = "Semua Waktu", shortLabel = "Semua"))
        }
        return options
    }

    fun currentMonthPeriod(): PeriodOption {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH)
        val fullFmt = monthFullFormatterTL.get()!!
        val shortFmt = monthShortFormatterTL.get()!!
        return PeriodOption(
            key = "%04d-%02d".format(y, m + 1),
            label = fullFmt.format(cal.time).replaceFirstChar { it.uppercase() },
            shortLabel = shortFmt.format(cal.time).replaceFirstChar { it.uppercase() },
            year = y,
            month = m,
        )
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

/**
 * Formats pure-digit Rupiah strings visually with Indonesian thousand dots ('.')
 * while keeping cursor position accurate during typing, deleting, and pasting.
 */
class RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (original.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val sb = StringBuilder()
        val origToTrans = IntArray(original.length + 1)
        var groupIdx = 0
        for (i in original.indices) {
            val remaining = original.length - i
            origToTrans[i] = sb.length
            sb.append(original[i])
            groupIdx++
            if (remaining > 1 && (remaining - 1) % 3 == 0) {
                sb.append('.')
            }
        }
        origToTrans[original.length] = sb.length
        val transformed = sb.toString()

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, original.length)
                return origToTrans[safe]
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, transformed.length)
                var digitsBefore = 0
                for (i in 0 until safe) {
                    if (transformed[i].isDigit()) digitsBefore++
                }
                return digitsBefore.coerceIn(0, original.length)
            }
        }
        return TransformedText(AnnotatedString(transformed), mapping)
    }
}
