package com.txttitle.sakuku.data.parser

import com.txttitle.sakuku.data.local.KATEGORI_PEMASUKAN
import com.txttitle.sakuku.data.local.KATEGORI_PENGELUARAN
import com.txttitle.sakuku.data.remote.ParsedVoiceTxDto

data class VoiceParseFeedback(
    val transactions: List<ParsedVoiceTxDto>,
    val warning: String? = null,
)

object VoiceTextParser {
    private val splitRegex = Regex("""\b(?:dan|sama|lalu|kemudian|serta)\b|;|,""", RegexOption.IGNORE_CASE)
    private val multRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(juta|jt|ribu|rb|k)\b""", RegexOption.IGNORE_CASE)
    private val plainNumRegex = Regex("""\b(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?|\d+)\b""")

    private val financeVerbRegex = Regex(
        """\b(beli|bayar|makan|minum|jajan|pengeluaran|pemasukan|catat|tambah|keluar|masuk|transfer|tf|kirim|terima|dapat|gaji|bonus|thr|ongkos|parkir|bensin|obat|kuliah|spp|tagihan|listrik|pulsa|kuota|cicilan|donasi|sedekah|zakat|nonton|belanja|checkout|top\s*up|topup|refund|cashback|dikasih|jual|jualan|freelance|investasi)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val greetingRegex = Regex(
        """^(halo|hai|hi|hello|tes|test|testing|cek|p|permisi|selamat\s+(pagi|siang|sore|malam)|apa\s*kabar|cuaca|terima\s*kasih|makasih|ok|oke|siap)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val explicitCategoryRegex = Regex("""\bkategori\s+([a-zA-Z&\s]{3,24})""", RegexOption.IGNORE_CASE)
    private val incomeKeywords = Regex("""\b(pemasukan|masuk|terima|dapat|gaji|bonus|dikasih|thr|cashback|refund|dividen|omzet|jualan|freelance|kiriman|honor|komisi|upah)\b""", RegexOption.IGNORE_CASE)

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

            val cleanedTitle = part
                .replace(Regex("""\bkategori\s+([a-zA-Z&\s]{3,20})?""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\b(pengeluaran|pemasukan|catat|catatkan|tambah|tambahkan|tolong|dong|nih|ya|pakai|pake|via|lewat|dari|dengan|menggunakan|untuk|buat|sebesar|nominal|judul|rp|rupiah|uang|dana|saldo)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\b(gopay|go-pay|shopeepay|spay|shopee pay|ovo|dana|seabank|sea bank|jago|mandiri|livin|bri|brimo|bni|wondr|bca|bank bca|bank|tunai|cash|kontan)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\b(setengah\s+juta|sejuta|gocap|cepek|seceng|goceng|ceban|noban|gopek|seratus\s+ribu|lima\s+puluh\s+ribu|dua\s+ratus\s+ribu|satu\s+juta)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\d+(?:[.,]\d+)?\s*(juta|jt|ribu|rb|k)?""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""[.,:;!?"']+"""), " ")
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
        return when {
            Regex("""\bsetengah\s+juta\b""").containsMatchIn(low) -> 500_000L
            Regex("""\bdua\s+ratus\s+ribu\b""").containsMatchIn(low) -> 200_000L
            Regex("""\bseratus\s+ribu\b""").containsMatchIn(low) -> 100_000L
            Regex("""\blima\s+puluh\s+ribu\b""").containsMatchIn(low) -> 50_000L
            Regex("""\bsatu\s+juta\b|\bsejuta\b""").containsMatchIn(low) -> 1_000_000L
            Regex("""\bcepek\b""").containsMatchIn(low) -> 100_000L
            Regex("""\bgocap\b""").containsMatchIn(low) -> 50_000L
            Regex("""\bnoban\b""").containsMatchIn(low) -> 20_000L
            Regex("""\bceban\b""").containsMatchIn(low) -> 10_000L
            Regex("""\bgoceng\b""").containsMatchIn(low) -> 5_000L
            Regex("""\bseceng\b""").containsMatchIn(low) -> 1_000L
            Regex("""\bgopek\b""").containsMatchIn(low) -> 500L
            else -> {
                val mult = multRegex.find(low)
                if (mult != null) {
                    val base = mult.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
                    val unit = mult.groupValues[2]
                    if (unit == "juta" || unit == "jt") {
                        (base * 1_000_000.0).toLong()
                    } else {
                        (base * 1_000.0).toLong()
                    }
                } else {
                    val plain = plainNumRegex.find(low)
                    if (plain != null) ReceiptTextParser.parseIndoAmount(plain.groupValues[1]) else 0L
                }
            }
        }
    }
}
