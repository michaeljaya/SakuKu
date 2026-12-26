package com.txttitle.sakuku.data.parser

import com.txttitle.sakuku.data.local.KATEGORI_PEMASUKAN
import com.txttitle.sakuku.data.local.KATEGORI_PENGELUARAN
import com.txttitle.sakuku.data.remote.ParsedVoiceTxDto

data class VoiceParseFeedback(
    val transactions: List<ParsedVoiceTxDto>,
    val warning: String? = null,
)

object VoiceTextParser {
    private val splitRegex = Regex("""\b(?:dan|sama|lalu|kemudian|serta)\b|;|(?<!\d),(?!\d)""", RegexOption.IGNORE_CASE)
    private val currencyPrefix = """(?:(?:\brp\.?|\bidr\.?)\s*|(?<![\p{L}\p{N}]))"""
    private val multRegex = Regex("""$currencyPrefix(\d+(?:[.,]\d+)?)\s*(juta|jt|ribu|rb|k)\b""", RegexOption.IGNORE_CASE)
    private val plainNumRegex = Regex("""$currencyPrefix(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?|\d+)(?:\s*,-)?(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)

    private val financeVerbRegex = Regex(
        """\b(beli|bayar|makan|minum|jajan|pengeluaran|pemasukan|catat|tambah|keluar|masuk|transfer|tf|kirim|terima|dapat|gaji|bonus|thr|ongkos|parkir|bensin|obat|kuliah|spp|tagihan|listrik|pulsa|kuota|cicilan|donasi|sedekah|zakat|nonton|belanja|checkout|top\s*up|topup|refund|cashback|dikasih|jual|jualan|freelance|investasi)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val greetingRegex = Regex(
        """^(halo|hai|hi|hello|tes|test|testing|cek|p|permisi|selamat\s+(pagi|siang|sore|malam)|apa\s*kabar|cuaca|terima\s*kasih|makasih|ok|oke|siap)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val explicitCategoryRegex = Regex("""\bkategori\s+([a-zA-Z&\s]{3,24})""", RegexOption.IGNORE_CASE)
    private val currencyAmountRegex = Regex("""(?:\brp\.?|\bidr\.?)\s*(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{1,2})?|\d+)(?:\s*,-)?(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
    private val thousandsAmountRegex = Regex("""(?<![\p{L}\p{N}])(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{1,2})?)(?:\s*,-)?(?![\p{L}\p{N}])""")
    private val incomeKeywords = Regex("""\b(pemasukan|masuk|terima|dapat|gaji|bonus|dikasih|thr|cashback|refund|dividen|omzet|jualan|freelance|kiriman|honor|komisi|upah)\b""", RegexOption.IGNORE_CASE)
    private val spokenUnitWords = mapOf(
        "se" to 1L,
        "satu" to 1L,
        "dua" to 2L,
        "tiga" to 3L,
        "empat" to 4L,
        "lima" to 5L,
        "enam" to 6L,
        "tujuh" to 7L,
        "delapan" to 8L,
        "sembilan" to 9L,
    )

    fun parse(transcript: String, defaultKantong: String = "Tunai"): List<ParsedVoiceTxDto> {
        return parseWithFeedback(transcript, defaultKantong).transactions
    }

    fun parseWithFeedback(transcript: String, defaultKantong: String = "Tunai"): VoiceParseFeedback {
        val raw = transcript.trim()
        if (raw.isEmpty()) {
            return VoiceParseFeedback(
                transactions = emptyList(),
                warning = "Ucapkan atau ketik transaksi dulu. Contoh: \"makan siang 25 ribu gopay\".",
            )
        }

        val lowRaw = raw.lowercase()
        val looksLikeGreetingOnly = greetingRegex.containsMatchIn(lowRaw) &&
            !financeVerbRegex.containsMatchIn(lowRaw) &&
            parseSpokenAmount(lowRaw) == 0L

        if (looksLikeGreetingOnly) {
            return VoiceParseFeedback(
                transactions = emptyList(),
                warning = "Itu bukan catatan keuangan. Contoh: \"beli kopi 25 ribu gopay\" atau \"gaji 3 juta bca\".",
            )
        }

        val parts = splitRegex.split(raw).map { it.trim() }.filter { it.isNotEmpty() }
        val candidates = if (parts.isNotEmpty()) parts else listOf(raw)
        val out = mutableListOf<ParsedVoiceTxDto>()
        var skippedMissingAmount = 0

        for (part in candidates) {
            val nominal = parseSpokenAmount(part)
            if (nominal <= 0L) {
                if (financeVerbRegex.containsMatchIn(part)) skippedMissingAmount++
                continue
            }

            val low = part.lowercase()
            val tipe = if (incomeKeywords.containsMatchIn(low)) "PEMASUKAN" else "PENGELUARAN"
            val kantong = ReceiptTextParser.detectKantong(part, defaultKantong)

            val explicitCatMatch = explicitCategoryRegex.find(part)
            val explicitCatText = explicitCatMatch?.groupValues?.get(1).orEmpty().trim()
            val kategori = matchExplicitCategory(explicitCatText, tipe)
                ?: ReceiptTextParser.detectKategori(part, tipe)

            val allKnownCats = (KATEGORI_PEMASUKAN + KATEGORI_PENGELUARAN).sortedByDescending { it.length }
            val catStripPattern = Regex(
                """\bkategori\s+(?:${allKnownCats.joinToString("|") { Regex.escape(it) }})\b""",
                RegexOption.IGNORE_CASE,
            )

            val cleanedTitle = part
                .replace(catStripPattern, " ")
                .replace(Regex("""\bkategori\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\b(?:rp\.?|idr\.?)\s*\d+(?:[.,]\d+)*(?:\s*,-)?\s*(?:juta|jt|ribu|rb|k)?\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\b(pengeluaran|pemasukan|catat|catatkan|tambah|tambahkan|tolong|dong|nih|ya|pakai|pake|via|lewat|dari|dengan|menggunakan|untuk|buat|sebesar|nominal|judul|rp|rupiah|idr|uang|dana|saldo)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\b(gopay|go-pay|shopeepay|spay|shopee pay|ovo|dana|seabank|sea bank|jago|mandiri|livin|bri|brimo|bni|wondr|bca|bank bca|bank|tunai|cash|kontan)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\b(setengah\s+juta|sejuta|seribu|gocap|cepek|seceng|goceng|ceban|noban|gopek|juta|jt|ribu|rb|ratus|puluh|belas|miliar|satu|dua|tiga|empat|lima|enam|tujuh|delapan|sembilan|sepuluh|sebelas|seratus)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{1,2})?(?:\s*,-)?|\d+(?:[.,]\d+)?\s*(?:juta|jt|ribu|rb|k)?""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""[.,:;!?"'-]+"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()

            val judul = when {
                cleanedTitle.length >= 2 -> cleanedTitle.replaceFirstChar { it.uppercase() }.take(80)
                explicitCatText.isNotBlank() && kategori != "Lainnya" -> kategori
                tipe == "PEMASUKAN" -> if (kategori != "Lainnya") kategori else "Pemasukan"
                else -> if (kategori != "Lainnya") kategori else "Pengeluaran"
            }

            // Warn if single bare number has zero context
            if (cleanedTitle.isEmpty() && kategori == "Lainnya" && !financeVerbRegex.containsMatchIn(low)) {
                return VoiceParseFeedback(
                    transactions = emptyList(),
                    warning = "Konteks transaksi belum jelas. Sebutkan keperluan, misalnya \"pengeluaran 50 ribu makan\".",
                )
            }

            out.add(
                ParsedVoiceTxDto(
                    judul = judul,
                    nominal = nominal.coerceAtMost(999_999_999_999L),
                    tipe = tipe,
                    kategori = kategori,
                    kantong = kantong,
                    catatan = "Catatan suara: \"${raw.take(120)}\"",
                    isPrioritas = tipe == "PENGELUARAN" && (kategori == "Tagihan" || kategori == "Kesehatan" || kategori == "Pendidikan"),
                ),
            )
        }

        if (out.isEmpty()) {
            val hasFinanceContext = financeVerbRegex.containsMatchIn(lowRaw)
            val msg = if (hasFinanceContext) {
                "Nominal belum disebutkan. Coba tambahkan angkanya, contoh: \"beli obat 25 ribu tunai\"."
            } else {
                "Kalimat belum sesuai konteks pencatatan keuangan. Contoh: \"pengeluaran 50 ribu gopay\"."
            }
            return VoiceParseFeedback(emptyList(), msg)
        }

        val partialWarn = if (skippedMissingAmount > 0) {
            "Sebagian kalimat dilewati karena nominalnya belum disebutkan."
        } else {
            null
        }
        return VoiceParseFeedback(out, partialWarn)
    }

    private fun matchExplicitCategory(text: String, tipe: String): String? {
        if (text.isBlank()) return null
        val allowed = if (tipe == "PEMASUKAN") KATEGORI_PEMASUKAN else KATEGORI_PENGELUARAN
        val low = text.lowercase()
        allowed.firstOrNull { low.contains(it.lowercase()) }?.let { return it }
        val detected = ReceiptTextParser.detectKategori(low, tipe)
        return if (detected != "Lainnya") detected else null
    }

    private fun parseSpokenAmount(text: String): Long {
        val low = text.lowercase()
        // 1. Explicit currency prefix or formatted thousands always beat bare quantities like "beli 2 ayam Rp 30.000"
        currencyAmountRegex.findAll(low)
            .map { ReceiptTextParser.parseIndoAmount(it.groupValues[1]) }
            .firstOrNull { it > 0L }
            ?.let { cur ->
                // Check if a multiplier directly follows currency amount (e.g. "Rp3,5jt" handled below if multRegex matches)
                val mult = multRegex.find(low)
                if (mult != null) {
                    val base = mult.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
                    val unit = mult.groupValues[2]
                    val multVal = if (unit == "juta" || unit == "jt") (base * 1_000_000.0).toLong() else (base * 1_000.0).toLong()
                    if (multVal > cur) return multVal
                }
                return cur
            }

        // 2. Numeric multiplier (e.g. "50 ribu", "3,5 jt", "25k")
        multRegex.find(low)?.let { mult ->
            val base = mult.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
            val unit = mult.groupValues[2]
            val valLong = if (unit == "juta" || unit == "jt") (base * 1_000_000.0).toLong() else (base * 1_000.0).toLong()
            if (valLong > 0L) return valLong
        }

        // 3. Formatted thousands without Rp (e.g. "30.000", "150,000")
        thousandsAmountRegex.findAll(low)
            .map { ReceiptTextParser.parseIndoAmount(it.groupValues[1]) }
            .maxOrNull()
            ?.takeIf { it > 0L }
            ?.let { return it }

        // 4. Slang & compound Indonesian number words (e.g. "seratus lima puluh ribu", "satu juta lima ratus ribu")
        if (Regex("""\bsetengah\s+juta\b""").containsMatchIn(low)) return 500_000L
        parseIndonesianWordAmount(low).takeIf { it > 0L }?.let { return it }
        when {
            Regex("""\bcepek\b""").containsMatchIn(low) -> return 100_000L
            Regex("""\bgocap\b""").containsMatchIn(low) -> return 50_000L
            Regex("""\bnoban\b""").containsMatchIn(low) -> return 20_000L
            Regex("""\bceban\b""").containsMatchIn(low) -> return 10_000L
            Regex("""\bgoceng\b""").containsMatchIn(low) -> return 5_000L
            Regex("""\bseceng\b""").containsMatchIn(low) -> return 1_000L
            Regex("""\bgopek\b""").containsMatchIn(low) -> return 500L
        }

        // 5. Fallback plain digits: pick the largest value so "beli 2 kopi 15000" chooses 15000 instead of 2
        return plainNumRegex.findAll(low)
            .map { ReceiptTextParser.parseIndoAmount(it.groupValues[1]) }
            .maxOrNull() ?: 0L
    }

    private fun parseIndonesianWordAmount(low: String): Long {
        val tokens = low.replace(Regex("""[^a-z\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotEmpty() }
        var total = 0L
        var current = 0L
        var pending = 0L
        var seenScale = false
        for (tok in tokens) {
            when (tok) {
                "sejuta" -> {
                    total += 1_000_000L
                    current = 0L
                    pending = 0L
                    seenScale = true
                }
                "seribu" -> {
                    total += 1_000L
                    current = 0L
                    pending = 0L
                    seenScale = true
                }
                "seratus" -> {
                    current += 100L
                    pending = 0L
                    seenScale = true
                }
                "sepuluh" -> {
                    current += 10L
                    pending = 0L
                    seenScale = true
                }
                "sebelas" -> {
                    current += 11L
                    pending = 0L
                    seenScale = true
                }
                "belas" -> {
                    current += (if (pending == 0L) 1L else pending) + 10L
                    pending = 0L
                    seenScale = true
                }
                "puluh" -> {
                    current += (if (pending == 0L) 1L else pending) * 10L
                    pending = 0L
                    seenScale = true
                }
                "ratus" -> {
                    current += (if (pending == 0L) 1L else pending) * 100L
                    pending = 0L
                    seenScale = true
                }
                "ribu", "rb" -> {
                    val group = current + pending
                    total += (if (group == 0L) 1L else group) * 1_000L
                    current = 0L
                    pending = 0L
                    seenScale = true
                }
                "juta", "jt" -> {
                    val group = current + pending
                    total += (if (group == 0L) 1L else group) * 1_000_000L
                    current = 0L
                    pending = 0L
                    seenScale = true
                }
                "miliar" -> {
                    val group = current + pending
                    total += (if (group == 0L) 1L else group) * 1_000_000_000L
                    current = 0L
                    pending = 0L
                    seenScale = true
                }
                else -> {
                    val v = spokenUnitWords[tok]
                    if (v != null) {
                        pending = v
                    }
                }
            }
        }
        return if (seenScale) total + current + pending else 0L
    }
}
