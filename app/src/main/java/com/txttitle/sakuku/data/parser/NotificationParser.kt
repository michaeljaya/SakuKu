package com.txttitle.sakuku.data.parser

import java.security.MessageDigest

data class ParsedNotificationTx(
    val judul: String,
    val nominal: Long,
    val tipe: String,
    val kategori: String,
    val kantong: String,
    val catatan: String,
    val hash: String,
)

object NotificationParser {
    private val supportedApps = mapOf(
        "com.bca" to "Bank BCA",
        "com.bca.mybca.omni.android" to "Bank BCA",
        "id.bmri.livin" to "Mandiri",
        "id.co.bri.brimo" to "BRI",
        "src.com.bni" to "BNI",
        "id.co.bni.wondr" to "BNI",
        "com.gojek.app" to "GoPay",
        "com.gojek.gopay" to "GoPay",
        "ovo.id" to "OVO",
        "com.shopee.id" to "ShopeePay",
        "com.shopeepay.id" to "ShopeePay",
        "id.dana" to "DANA",
        "id.co.bankbkemobile.digitalbank" to "SeaBank",
        "com.jago.digitalBanking" to "Jago",
    )

    val appLabels = listOf(
        "com.bca" to "BCA Mobile",
        "com.bca.mybca.omni.android" to "myBCA",
        "id.bmri.livin" to "Livin' by Mandiri",
        "id.co.bri.brimo" to "BRImo",
        "src.com.bni" to "BNI Mobile",
        "id.co.bni.wondr" to "wondr by BNI",
        "com.gojek.app" to "Gojek / GoPay",
        "com.gojek.gopay" to "GoPay",
        "ovo.id" to "OVO",
        "com.shopee.id" to "Shopee / ShopeePay",
        "com.shopeepay.id" to "ShopeePay",
        "id.dana" to "DANA",
        "id.co.bankbkemobile.digitalbank" to "SeaBank",
        "com.jago.digitalBanking" to "Bank Jago",
    )

    // Allow single-digit amounts such as "Rp 1", "IDR 1.00", "Rp1,00"
    private val amountRegex = Regex("""(?:rp\.?|idr\.?)\s*([\d.,]+)""", RegexOption.IGNORE_CASE)
    private val merchantRegex = Regex(
        """\b(?:di|ke|at|kepada|merchant|pembayaran\s+ke|bayar\s+ke|transfer\s+ke)\s+([A-Za-z0-9\s.&'\-]{2,42})""",
        RegexOption.IGNORE_CASE,
    )
    private val ignoreKeywords = Regex(
        """\b(otp|kode\s+verifikasi|pin\s+verifikasi|gagal|dibatalkan|batal|ditolak|tidak\s+berhasil|pending|menunggu\s+pembayaran|jatuh\s+tempo|tagihan\s+akan|promo|flash\s+sale|cashback\s+hingga|klaim\s+voucher|voucher\s+gratis|menang\s+hadiah|pinjaman|penawaran|diskon\s+hingga|gratis\s+ongkir)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val balanceContextRegex = Regex("""(?:sisa\s+saldo|saldo\s+(?:anda|akhir|rekening|saat\s+ini|tersedia|wallet|sekarang))\s*:?\s*$""", RegexOption.IGNORE_CASE)
    private val txAmountContextRegex = Regex("""(?:sebesar|nominal|total|bayar|pembayaran|transfer|kirim|debit|kredit|terpotong|diterima|masuk|qris|senilai|jumlah)\s*:?\s*$""", RegexOption.IGNORE_CASE)
    private val strongIncomeKeywords = Regex(
        """\b(refund|cashback|transfer\s+masuk|dana\s+masuk|saldo\s+masuk|uang\s+masuk|berhasil\s+menerima|top\s*up\s+berhasil|topup\s+berhasil|masuk\s+sebesar|gaji|payroll)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val incomeKeywords = Regex("""\b(transfer\s+masuk|dana\s+masuk|saldo\s+masuk|uang\s+masuk|berhasil\s+menerima|diterima|top\s*up\s+berhasil|topup\s+berhasil|cashback|refund|kredit|masuk\s+sebesar)\b""", RegexOption.IGNORE_CASE)
    private val expenseKeywords = Regex("""\b(pembayaran|bayar|debit|transfer\s+ke|transfer\s+sebesar|berhasil\s+dikirim|keluar|qris|transaksi\s+sebesar|pembelian|pengeluaran|terpotong|autodebet)\b""", RegexOption.IGNORE_CASE)
    private val promoOnlyRegex = Regex("""\b(promo|voucher|diskon|gratis)\b""", RegexOption.IGNORE_CASE)
    private val successTxProofRegex = Regex("""\b(berhasil|sukses|success|lunas|terbayar|diterima|dikirim|terpotong|debit)\b""", RegexOption.IGNORE_CASE)

    fun parse(
        packageName: String,
        title: String,
        body: String,
        postTimeMs: Long,
        allowedPackages: Set<String>,
    ): ParsedNotificationTx? {
        if (packageName !in allowedPackages) return null
        val full = "$title $body".replace(Regex("""\s+"""), " ").trim()
        if (full.length < 8) return null
        if (ignoreKeywords.containsMatchIn(full)) return null

        val isStrongIncome = strongIncomeKeywords.containsMatchIn(full)
        val isIncome = isStrongIncome || incomeKeywords.containsMatchIn(full)
        val isExpense = expenseKeywords.containsMatchIn(full)
        if (!isIncome && !isExpense) return null
        // Drop promo/voucher ads that mention "diskon/voucher/gratis" without a completed transaction signal
        if (promoOnlyRegex.containsMatchIn(full) && !successTxProofRegex.containsMatchIn(full)) return null

        val amountMatches = amountRegex.findAll(full).toList()
        if (amountMatches.isEmpty()) return null
        val bestAmountMatch = amountMatches.maxByOrNull { m ->
            val before = full.substring((m.range.first - 36).coerceAtLeast(0), m.range.first)
            when {
                balanceContextRegex.containsMatchIn(before) -> 0
                txAmountContextRegex.containsMatchIn(before) -> 3
                else -> 2
            }
        } ?: return null
        val nominal = ReceiptTextParser.parseIndoAmount(bestAmountMatch.groupValues[1])
        if (nominal < 1L || nominal > 999_999_999_999L) return null

        val tipe = when {
            isStrongIncome -> "PEMASUKAN"
            isIncome && !Regex("""\b(pembayaran|qris|debit|pembelian|transfer\s+ke)\b""", RegexOption.IGNORE_CASE).containsMatchIn(full) -> "PEMASUKAN"
            else -> "PENGELUARAN"
        }

        val appName = appLabels.firstOrNull { it.first == packageName }?.second ?: packageName
        val kantong = supportedApps[packageName] ?: ReceiptTextParser.detectKantong(full, "Bank BCA")

        val merchant = merchantRegex.find(full)?.groupValues?.get(1)
            ?.replace(Regex("""\s+(sebesar|rp|idr|berhasil|sukses|pada|tgl).*$""", RegexOption.IGNORE_CASE), "")
            ?.replace(Regex("""\d{6,}"""), "")
            ?.trim()
            ?.take(60)
            ?.takeIf { it.length >= 2 }

        val judul = merchant ?: if (tipe == "PEMASUKAN") "Uang Masuk $appName" else "Transaksi $appName"
        val kategori = ReceiptTextParser.detectKategori("$judul $full", tipe)

        // Full 256-bit SHA-256 deduplication hash bucketed to 2 minutes
        val timeBucket = postTimeMs / 120_000L
        val hash = sha256("$packageName|$tipe|$nominal|${judul.lowercase()}|$timeBucket")

        // Redact long digit sequences (account/card numbers) to avoid persisting sensitive banking IDs
        val safeNote = "Otomatis dari $appName"

        return ParsedNotificationTx(
            judul = judul,
            nominal = nominal,
            tipe = tipe,
            kategori = kategori,
            kantong = kantong,
            catatan = safeNote,
            hash = hash,
        )
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
