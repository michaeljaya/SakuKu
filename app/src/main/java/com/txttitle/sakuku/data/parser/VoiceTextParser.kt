package com.txttitle.sakuku.data.parser

import com.txttitle.sakuku.data.remote.ParsedVoiceTxDto

object VoiceTextParser {
    private val splitRegex = Regex("""\b(?:dan|sama|lalu|kemudian|serta)\b|,""", RegexOption.IGNORE_CASE)
    private val multRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(juta|jt|ribu|rb|k)\b""", RegexOption.IGNORE_CASE)
    private val plainNumRegex = Regex("""\b(\d{1,3}(?:[.,]\d{3})+|\d{3,})\b""")

    fun parse(transcript: String, defaultKantong: String = "Tunai"): List<ParsedVoiceTxDto> {
        val raw = transcript.trim()
        if (raw.isEmpty()) return emptyList()

        val parts = splitRegex.split(raw).map { it.trim() }.filter { it.isNotEmpty() }
        val candidates = if (parts.isNotEmpty()) parts else listOf(raw)
        val out = mutableListOf<ParsedVoiceTxDto>()

        for (part in candidates) {
            val nominal = parseSpokenAmount(part)
            if (nominal <= 0L) continue

            val low = part.lowercase()
            val tipe = if (Regex("""\b(pemasukan|masuk|terima|dapat|gaji|bonus|dikasih|thr|cashback)\b""").containsMatchIn(low)) {
                "PEMASUKAN"
            } else {
                "PENGELUARAN"
            }
            val kantong = ReceiptTextParser.detectKantong(part, defaultKantong)
            val kategori = ReceiptTextParser.detectKategori(part, tipe)

            val cleanedTitle = part
                .replace(Regex("""\b(pengeluaran|pemasukan|catat|tambah|pakai|pake|via|lewat|dari|dengan|rp|rupiah|uang|sebesar)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\b(gopay|go-pay|shopeepay|spay|shopee pay|ovo|bca|bank bca|tunai|cash|gocap|cepek|seceng|setengah juta)\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\d+(?:[.,]\d+)?\s*(juta|jt|ribu|rb|k)?""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()

            val judul = when {
                cleanedTitle.length >= 2 -> cleanedTitle.replaceFirstChar { it.uppercase() }.take(80)
                tipe == "PEMASUKAN" -> "Pemasukan ($kategori)"
                else -> "Pengeluaran ($kategori)"
            }

            out.add(
                ParsedVoiceTxDto(
                    judul = judul,
                    nominal = nominal.coerceAtMost(999_999_999_999L),
                    tipe = tipe,
                    kategori = kategori,
                    kantong = kantong,
                    catatan = "Catatan suara: \"${raw.take(120)}\"",
                    isPrioritas = tipe == "PENGELUARAN" && (kategori == "Tagihan" || kategori == "Kesehatan"),
                ),
            )
        }
        return out
    }

    private fun parseSpokenAmount(text: String): Long {
        val low = text.lowercase()
        return when {
            Regex("""\bsetengah\s+juta\b""").containsMatchIn(low) -> 500_000L
            Regex("""\bgocap\b""").containsMatchIn(low) -> 50_000L
            Regex("""\bcepek\b""").containsMatchIn(low) -> 100_000L
            Regex("""\bseceng\b""").containsMatchIn(low) -> 1_000L
            Regex("""\bsejuta\b""").containsMatchIn(low) -> 1_000_000L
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
