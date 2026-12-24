package com.txttitle.sakuku.data.parser

import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.remote.ParsedReceiptDto
import com.txttitle.sakuku.data.remote.ParsedReceiptItemDto

object ReceiptTextParser {
    private val totalRegex = Regex(
        """(grand\s*total|total\s*bayar|total\s*belanja|total\s*tagihan|jumlah\s*bayar|total|dibayar|bayar)[^\d]{0,18}(?:rp\.?\s*)?([\d.,]{3,})""",
        RegexOption.IGNORE_CASE,
    )
    private val currencyRegex = Regex("""(?:rp\.?\s*)?(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?)""", RegexOption.IGNORE_CASE)
    private val itemRegex = Regex("""^([a-zA-Z0-9\s.&/\-]{3,40})\s+(\d+)\s*[xX*]?\s+[\d.,]+\s+(?:rp\.?\s*)?([\d.,]{3,})$""")

    fun parse(ocrText: String, defaultKantong: String = "Tunai"): ParsedReceiptDto {
        val lines = ocrText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        var judul = "Struk Belanja"
        for (line in lines.take(6)) {
            if (line.length >= 3 && !Regex("""^(npwp|jl\.|jalan|telp|no\.|tanggal|tgl|nota|struk|===|---|\d+$)""", RegexOption.IGNORE_CASE).containsMatchIn(line)) {
                judul = line.take(80)
                break
            }
        }

        var nominal = 0L
        for (line in lines.asReversed()) {
            val match = totalRegex.find(line)
            if (match != null) {
                val parsed = parseIndoAmount(match.groupValues[2])
                if (parsed >= 500L) {
                    nominal = parsed
                    break
                }
            }
        }

        if (nominal == 0L) {
            for (match in currencyRegex.findAll(ocrText)) {
                val parsed = parseIndoAmount(match.groupValues[1])
                if (parsed in (nominal + 1)..999_999_999_999L) {
                    nominal = parsed
                }
            }
        }

        val low = ocrText.lowercase()
        val tipe = if (Regex("""(transfer masuk|dana masuk|kredit|gaji|payroll|cashback)""").containsMatchIn(low)) {
            "PEMASUKAN"
        } else {
            "PENGELUARAN"
        }

        val kategori = detectKategori(ocrText, tipe)
        val kantong = detectKantong(ocrText, defaultKantong)

        val items = mutableListOf<ParsedReceiptItemDto>()
        for (line in lines) {
            if (Regex("""(total|subtotal|ppn|tax|tunai|kembali|kembalian|diskon|discount|change|bayar|saldo)""", RegexOption.IGNORE_CASE).containsMatchIn(line)) {
                continue
            }
            val m = itemRegex.find(line)
            if (m != null) {
                val qty = (m.groupValues[2].toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                val subtotal = parseIndoAmount(m.groupValues[3])
                if (subtotal in 100L..(if (nominal > 0L) nominal * 2L else Long.MAX_VALUE)) {
                    items.add(
                        ParsedReceiptItemDto(
                            nama = m.groupValues[1].trim().take(60),
                            qty = qty,
                            harga = (subtotal / qty).toLong(),
                            subtotal = subtotal,
                        ),
                    )
                }
            }
        }

        return ParsedReceiptDto(
            judul = judul,
            nominal = nominal,
            tipe = tipe,
            kategori = kategori,
            kantong = kantong,
            tanggalIso = null,
            catatan = if (ocrText.isNotBlank()) "Hasil scan struk" else "",
            isPrioritas = tipe == "PENGELUARAN" && (kategori == "Tagihan" || kategori == "Kesehatan"),
            items = items.take(20),
        )
    }

    fun parseIndoAmount(raw: String): Long {
        val cleaned = raw.replace(Regex("[^0-9.,]"), "")
        if (cleaned.isEmpty()) return 0L
        if (Regex(""",(\d{2})$""").containsMatchIn(cleaned)) {
            val intPart = cleaned.replace(Regex(""",\d{2}$"""), "").replace(Regex("[.,]"), "")
            return (intPart.toLongOrNull() ?: 0L).coerceAtLeast(0L)
        }
        val dotParts = cleaned.split('.')
        if (dotParts.size >= 2 && dotParts.last().length == 2 && cleaned.length > 4) {
            val intPart = dotParts.dropLast(1).joinToString("").replace(Regex("[.,]"), "")
            return (intPart.toLongOrNull() ?: 0L).coerceAtLeast(0L)
        }
        return (cleaned.replace(Regex("[.,]"), "").toLongOrNull() ?: 0L).coerceAtLeast(0L)
    }

    fun detectKantong(text: String, fallback: String): String {
        val low = text.lowercase()
        return when {
            low.contains("gopay") || low.contains("go-pay") || low.contains("gojek") -> "GoPay"
            low.contains("shopeepay") || low.contains("shopee pay") || low.contains("spay") -> "ShopeePay"
            low.contains("ovo") -> "OVO"
            low.contains("bca") || low.contains("debit") || low.contains("transfer") || low.contains("m-bca") -> "Bank BCA"
            low.contains("tunai") || low.contains("cash") -> "Tunai"
            fallback in KANTONG_LIST -> fallback
            else -> "Tunai"
        }
    }

    fun detectKategori(text: String, tipe: String): String {
        val low = text.lowercase()
        if (tipe == "PEMASUKAN") {
            return when {
                Regex("""(gaji|payroll|salary)""").containsMatchIn(low) -> "Gaji"
                Regex("""(bonus|cashback|reward|hadiah|thr)""").containsMatchIn(low) -> "Bonus"
                else -> "Lainnya"
            }
        }
        return when {
            Regex("""(kopi|cafe|resto|warung|makan|nasi|mie|ayam|bakso|drink|food|starbucks|kfc|mcd|bakery|roti|minum|tea|boba|jajan|snack|sarapan)""").containsMatchIn(low) -> "Makan & Minum"
            Regex("""(gojek|grab|goride|gocar|uber|taxi|parkir|tol|pertamina|shell|bensin|bbm|kereta|krl|mrt|tiket|ojek)""").containsMatchIn(low) -> "Transportasi"
            Regex("""(pln|listrik|token|pdam|wifi|indihome|biznet|telkom|bpjs|pulsa|paket data|kuota|tagihan|internet|sewa|kos)""").containsMatchIn(low) -> "Tagihan"
            Regex("""(apotek|kimia farma|halodoc|klinik|dokter|rumah sakit|obat|vitamin|medis)""").containsMatchIn(low) -> "Kesehatan"
            Regex("""(indomaret|alfamart|alfamidi|superindo|hypermart|transmart|shopee|tokopedia|lazada|uniqlo|gramedia|mall|mart|belanja)""").containsMatchIn(low) -> "Belanja"
            else -> "Lainnya"
        }
    }
}
