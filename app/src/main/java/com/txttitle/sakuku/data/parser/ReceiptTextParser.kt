package com.txttitle.sakuku.data.parser

import com.txttitle.sakuku.data.local.KANTONG_LIST
import com.txttitle.sakuku.data.remote.ParsedReceiptDto
import com.txttitle.sakuku.data.remote.ParsedReceiptItemDto

object ReceiptTextParser {
    // Tier 1: unambiguous final total labels
    private val strongTotalRegex = Regex(
        """(grand\s*total|total\s*bayar|total\s*pembayaran|total\s*belanja|total\s*tagihan|jumlah\s*bayar|total\s*akhir|amount\s*due|net\s*total|total\s*harga|total\s*keseluruhan|total\s*transaksi|harga\s*jual\s*total|total\s*rp|tot\.?\s*bayar|tot\.?\s*belanja)""",
        RegexOption.IGNORE_CASE,
    )
    // Tier 2: exact total (preferred over subtotal so discounted receipts pick final Total)
    private val exactTotalRegex = Regex(
        """\b(total|jumlah|tagihan|bayar\s*sekarang)\b""",
        RegexOption.IGNORE_CASE,
    )
    // Tier 2.5: subtotal (only when no explicit Total exists)
    private val subtotalRegex = Regex(
        """\b(subtotal|sub\s*total)\b""",
        RegexOption.IGNORE_CASE,
    )
    // Tier 3: last-resort paid/cash labels (avoided if total exists so tendered cash never beats total)
    private val paidFallbackRegex = Regex(
        """\b(dibayar|tunai|cash|debit|qris|kartu)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val ignoreTotalLineRegex = Regex(
        """\b(total\s*item|total\s*qty|total\s*barang|total\s*produk|total\s*diskon|total\s*hemat|subtotal\s*diskon|anda\s*hemat|hemat|diskon|disc\.?|discount|a-?poin|poin|point|kembali|kembalian|change|bonus|voucher|cashback|biaya\s*pengiriman|ongkir|sudah\s*termasuk\s*ppn)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val amountTokenRegex = Regex("""(?<![\-])\b(?:rp\.?\s*|idr\s*)?(\d+(?:[.,]\d{1,3})*)\b""", RegexOption.IGNORE_CASE)
    private val currencyRegex = Regex("""(?:rp\.?\s*|idr\s*)(\d+(?:[.,]\d{1,3})*)""", RegexOption.IGNORE_CASE)
    private val formattedThousandsRegex = Regex("""(?<!-)\b(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?)\b""")
    // Single-line item: "Name  2  4,400  8,800" or "Name  1 x 18000  18.000"
    private val itemSingleLineRegex = Regex(
        """^([a-zA-Z][a-zA-Z0-9\s.&/\-(),+]{2,72}?)\s+(\d+(?:[.,]\d+)?)\s*(?:[xX*]\s*)?([\d.,]+)\s+(?:rp\.?\s*)?([\d.,]+)$""",
    )
    // Continuation qty/price line for 2-line thermal items: "1x  23.400  23.400" or "2  6,300  12,600" or "2 x 15.000"
    private val qtyPriceTwoNumsRegex = Regex(
        """^(\d+(?:[.,]\d+)?)\s*[xX*]?\s+(?:rp\.?\s*)?([\d.,]{3,})\s+(?:rp\.?\s*)?([\d.,]{3,})$""",
        RegexOption.IGNORE_CASE,
    )
    private val qtyPriceOneNumRegex = Regex(
        """^(\d+(?:[.,]\d+)?)\s*[xX*]\s*(?:rp\.?\s*)?([\d.,]{3,})$""",
        RegexOption.IGNORE_CASE,
    )
    private val negativeDiscountLineRegex = Regex(
        """\b(total\s*diskon|diskon|disc\.?|discount|voucher|a-?poin|poin|potongan|cashback)\b.*?(?:-\s*(?:rp\.?\s*)?([\d.,]{3,}))""",
        RegexOption.IGNORE_CASE,
    )

    private val nonItemLineRegex = Regex(
        """\b(total|subtotal|sub\s*total|ppn|pajak|tax|tunai|cash|kembali|kembalian|diskon|disc\.?|discount|voucher|a-?poin|poin|point|change|bayar|saldo|ongkir|biaya\s*layanan|biaya\s*pengiriman|pembayaran|tipe\s*pesanan|metode|no\.?\s*pesanan|order\s*(id|no)|kode|waktu|tanggal|pelanggan|customer|status\s*order|maks\s*kirim|ref\.?|kondimen|catatan|tanpa\s*alat\s*makan|harga\s*yang\s*tertera|lunas|kritik|saran|email|terima\s*kasih|thank\s*you|gofood|grabfood|shopeefood|delivered\s*at|gopay|ovo|dana|shopeepay|qris|debit|kredit)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val metaOrAddressLineRegex = Regex(
        """^(delivered\s*at|maks\s*kirim|status\s*order|ship\s*to|send\s*to|bill\s*to|order\s*(id|no|number|#)|no\.?\s*pesanan|kode\b|waktu\b|pelanggan|invoice|receipt|struk|nota|npwp|ref\.?\b|jl\.?|jalan|jln\.?|kec\.?|kab\.?|kota\b|blok\b|rt/rw|kode\s*pos|alamat|address|telp|phone|hp|no\.?|nomor|tanggal|tgl|date|time|kasir|cashier|customer|nama|status|berhasil|sukses|success|selesai|paid|metode|payment|pembayaran|tipe\s*pesanan|terima\s*kasih|thank\s*you|qty|item|produk|harga|===|---|___|\*+|\d+[\d\s\-/:.,]*)$""",
        RegexOption.IGNORE_CASE,
    )
    private val nonReceiptNoiseRegex = Regex(
        """\b(ocean|pacific|atlantic|indian\s+ocean|arctic|continent|equator|latitude|longitude|meridian|hemisphere|international\s+date|guinea|dateline|australia|alice\s+springs|philippine\s+sea|south\s+china|shanghai|hong\s+kong|malaysia|new\s+guinea|great\s+australian|eatward|acrass|sea)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val receiptKeywordRegex = Regex(
        """\b(total|subtotal|sub\s*total|grand\s*total|bayar|tunai|cash|kembali|kembalian|diskon|disc\.?|discount|kasir|cashier|struk|nota|invoice|receipt|pesanan|order\s*(id|no)|ref\.?|ppn|pajak|tax|pembayaran|qris|gopay|ovo|dana|shopeepay|debit|kredit|indomaret|alfamart|alfamidi|superindo|gofood|grabfood|shopeefood|delivered\s*at|status\s*order|kopi\s*kenangan|starbucks|mcd|kfc)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val anchorHeaderCueRegex = Regex(
        """^(?:j[li1]\.?|jalan|jln\.?|no\.?\s*pesanan|order\s*(?:id|no)|telp|phone|hp|ref\.?|waktu|tanggal|tgl|kasir|pelanggan|kode\b|\+?62\d{7,}|08\d{7,})""",
        RegexOption.IGNORE_CASE,
    )
    private val addressFragmentRegex = Regex(
        """\b(?:j[li1][\.,]|jalan|kec[\.,\s]|kab[\.,\s]|kel[\.,\s]|kota\b|blok\s+[a-z0-9]|rt\s*/\s*rw|kode\s*pos|jawa\s+(?:timur|barat|tengah)|indonesia|indonesi)\b""",
        RegexOption.IGNORE_CASE,
    )

    // Store & restaurant brands checked first (delivery platforms checked only as last resort)
    private val storeMerchants = listOf(
        "Indomaret", "Alfamart", "Alfamidi", "Superindo", "Hypermart", "Transmart", "FamilyMart", "Lawson",
        "Kopi Kenangan", "Fore Coffee", "Starbucks", "Janji Jiwa", "Point Coffee", "Tuku", "Mixue",
        "McDonald's", "KFC", "HokBen", "Solaria", "Mie Gacoan", "Marugame", "Richeese", "Burger King",
        "Chatime", "Es Teh", "Pizza Hut", "Domino's",
        "Blue Bird", "KAI", "Pertamina", "Shell", "BP",
        "Apotek", "Kimia Farma", "K-24", "Guardian", "Watsons", "Halodoc",
        "Tokopedia", "Shopee", "Lazada", "Blibli", "Uniqlo", "Gramedia", "IKEA", "Miniso", "MR.DIY", "Ace Hardware",
        "PLN", "PDAM", "IndiHome", "Biznet", "Telkomsel", "XL Axiata", "Indosat",
    )
    private val deliveryPlatforms = listOf("GoFood", "GrabFood", "ShopeeFood", "Gojek", "Grab")

    private fun normalizeOcrLine(raw: String): String {
        return raw
            .trim()
            .replace(Regex("""\s+"""), " ")
            // Fix leading OCR typo "Ix " / "lx " / "|x " -> "1x "
            .replace(Regex("""^[Il|]\s*[xX]\s+(?=\d)"""), "1x ")
            // Collapse OCR spaces inside numbers like "45 . 000" or "23. 400"
            .replace(Regex("""(\d)\s*([.,])\s*(\d)"""), "$1$2$3")
            // Replace letter O/o directly adjacent to digits/separators inside currency numbers
            .replace(Regex("""(?<=\d[.,])[oO](?=[oO\d]|$)"""), "0")
            .replace(Regex("""(?<=\d)[oO](?=[\d.,]|$)"""), "0")
            .replace(Regex("""(?<=\d)[oO](?=\d)"""), "0")
    }

    private fun extractBestAmountOnLine(line: String, afterIndex: Int = 0): Long {
        val slice = if (afterIndex in line.indices) line.substring(afterIndex) else line
        var best = 0L
        // Prefer explicitly formatted amounts (Rp / thousands separator)
        for (m in currencyRegex.findAll(slice)) {
            val v = parseIndoAmount(m.groupValues[1])
            if (v in 100L..999_999_999_999L) best = v
        }
        if (best > 0L) return best
        for (m in formattedThousandsRegex.findAll(slice)) {
            val v = parseIndoAmount(m.groupValues[1])
            if (v in 100L..999_999_999_999L) best = v
        }
        if (best > 0L) return best
        // Otherwise take last plausible plain integer >= 100 (skipping 1..99 item counts/dates)
        for (m in amountTokenRegex.findAll(slice)) {
            val v = parseIndoAmount(m.groupValues[1])
            if (v in 100L..999_999_999_999L) best = v
        }
        return best
    }

    private fun findTotalByRegex(lines: List<String>, labelRegex: Regex): Long {
        for (i in lines.indices.reversed()) {
            val line = lines[i]
            if (ignoreTotalLineRegex.containsMatchIn(line)) continue
            val match = labelRegex.find(line) ?: continue
            // 1. Amount on the same line right after the label
            val sameLine = extractBestAmountOnLine(line, match.range.last + 1)
            if (sameLine >= 100L) return sameLine
            // 2. ML Kit often places the right-aligned total on the next 1-2 lines
            // Stop lookahead at tendered cash/change/cashier boundaries so TUNAI never beats TOTAL
            for (look in 1..2) {
                val nextLine = lines.getOrNull(i + look) ?: break
                if (ignoreTotalLineRegex.containsMatchIn(nextLine)) continue
                if (labelRegex !== paidFallbackRegex && Regex("""\b(tunai|cash|kasir|cashier|kembali|kembalian|pembayaran)\b""", RegexOption.IGNORE_CASE).containsMatchIn(nextLine)) {
                    break
                }
                val nextVal = extractBestAmountOnLine(nextLine)
                if (nextVal >= 100L) return nextVal
            }
        }
        return 0L
    }

    fun parse(ocrText: String, defaultKantong: String = "Tunai"): ParsedReceiptDto {
        val lines = ocrText.lines()
            .map(::normalizeOcrLine)
            .filter { it.isNotEmpty() }
        val normalizedFull = lines.joinToString("\n")

        val judul = extractMerchantTitle(lines)

        val subtotalHint = findTotalByRegex(lines, subtotalRegex)
        // Sum explicit negative summary deductions (avoid double-counting per-item "Disc.")
        val summaryDiscountSum = lines
            .filter { Regex("""\b(total\s*diskon|voucher|a-?poin|potongan)\b""", RegexOption.IGNORE_CASE).containsMatchIn(it) }
            .sumOf { line ->
                negativeDiscountLineRegex.find(line)?.groupValues?.getOrNull(2)?.let(::parseIndoAmount) ?: 0L
            }

        var nominal = findTotalByRegex(lines, strongTotalRegex)
        if (nominal == 0L) {
            nominal = findTotalByRegex(lines, exactTotalRegex)
        }
        // If explicit Total was missed or still equals Subtotal despite voucher/discount deductions, compute net total
        if (subtotalHint > 0L && summaryDiscountSum in 1L until subtotalHint && (nominal == 0L || nominal == subtotalHint)) {
            nominal = subtotalHint - summaryDiscountSum
        }
        if (nominal == 0L) {
            nominal = subtotalHint
        }
        if (nominal == 0L) {
            nominal = findTotalByRegex(lines, paidFallbackRegex)
        }

        if (nominal == 0L) {
            for (match in currencyRegex.findAll(normalizedFull)) {
                val parsed = parseIndoAmount(match.groupValues[1])
                if (parsed in (nominal + 1)..999_999_999_999L) {
                    nominal = parsed
                }
            }
        }
        if (nominal == 0L) {
            for (match in formattedThousandsRegex.findAll(normalizedFull)) {
                val parsed = parseIndoAmount(match.groupValues[1])
                if (parsed in (nominal + 1)..999_999_999_999L) {
                    nominal = parsed
                }
            }
        }

        val low = normalizedFull.lowercase()
        val tipe = if (Regex("""\b(transfer masuk|dana masuk|uang masuk|gaji|payroll|cashback diterima|refund berhasil)\b""").containsMatchIn(low) &&
            !Regex("""\b(kartu\s+kredit|kredit\s+bca|total\s+belanja|struk\s+belanja)\b""").containsMatchIn(low)
        ) {
            "PEMASUKAN"
        } else {
            "PENGELUARAN"
        }

        // Base max plausible item price on max(nominal, subtotalHint) so heavily discounted/voucher receipts
        // (e.g. Subtotal 61.000 - Voucher 50.000 = Total 1.200) keep all real line items!
        val maxPlausibleItem = maxOf(nominal, subtotalHint)
            .takeIf { it > 0L }
            ?.let { it * 2L }
            ?: 999_999_999L
        val items = mutableListOf<ParsedReceiptItemDto>()
        var idx = 0
        while (idx < lines.size) {
            val line = lines[idx]
            // Stop parsing line items once we hit summary totals
            if (strongTotalRegex.containsMatchIn(line) || subtotalRegex.containsMatchIn(line) ||
                (exactTotalRegex.containsMatchIn(line) && !ignoreTotalLineRegex.containsMatchIn(line) && extractBestAmountOnLine(line) >= 100L)
            ) {
                break
            }

            if (nonItemLineRegex.containsMatchIn(line)) {
                idx++
                continue
            }

            // Pattern A: single-line "Name  2  4,400  8,800"
            val mSingle = itemSingleLineRegex.find(line)
            if (mSingle != null) {
                val name = mSingle.groupValues[1].trim()
                val rawQty = (mSingle.groupValues[2].replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                val unit = parseIndoAmount(mSingle.groupValues[3])
                val subtotal = parseIndoAmount(mSingle.groupValues[4])
                if (isCleanItemName(name) && subtotal in 100L..maxPlausibleItem) {
                    val qty = reconcileQty(rawQty, unit, subtotal)
                    val price = if (unit in 100L..subtotal) unit else (subtotal / qty).toLong()
                    items.add(
                        ParsedReceiptItemDto(
                            nama = name.take(64),
                            qty = qty,
                            harga = price,
                            subtotal = subtotal,
                        ),
                    )
                    idx++
                    continue
                }
            }

            // Pattern B: 2-line (or 3-line wrapped name) thermal/digital item where qty/price sits on idx+1 or idx+2
            if (isCleanItemName(line)) {
                var matchedOffset = 0
                var parsedItem: ParsedReceiptItemDto? = null
                for (offset in 1..2) {
                    val candidate = lines.getOrNull(idx + offset) ?: break
                    if (offset == 2) {
                        // Only bridge across idx+1 if idx+1 looks like a wrapped continuation fragment (not another item price/summary)
                        val mid = lines[idx + 1]
                        if (nonItemLineRegex.containsMatchIn(mid) || qtyPriceTwoNumsRegex.containsMatchIn(mid) || qtyPriceOneNumRegex.containsMatchIn(mid) || itemSingleLineRegex.containsMatchIn(mid)) {
                            break
                        }
                    }
                    val mTwo = qtyPriceTwoNumsRegex.find(candidate)
                    if (mTwo != null) {
                        val rawQty = (mTwo.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                        val unit = parseIndoAmount(mTwo.groupValues[2])
                        val subtotal = parseIndoAmount(mTwo.groupValues[3])
                        if (subtotal in 100L..maxPlausibleItem) {
                            val qty = reconcileQty(rawQty, unit, subtotal)
                            val price = if (unit in 100L..subtotal) unit else (subtotal / qty).toLong()
                            parsedItem = ParsedReceiptItemDto(
                                nama = line.take(64),
                                qty = qty,
                                harga = price,
                                subtotal = subtotal,
                            )
                            matchedOffset = offset
                            break
                        }
                    }
                    val mOne = qtyPriceOneNumRegex.find(candidate)
                    if (mOne != null) {
                        val qty = (mOne.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                        val amount = parseIndoAmount(mOne.groupValues[2])
                        if (amount in 100L..maxPlausibleItem) {
                            parsedItem = ParsedReceiptItemDto(
                                nama = line.take(64),
                                qty = qty,
                                harga = (amount / qty).toLong(),
                                subtotal = amount,
                            )
                            matchedOffset = offset
                            break
                        }
                    }
                }
                if (parsedItem != null) {
                    items.add(parsedItem)
                    idx += matchedOffset + 1
                    continue
                }
            }
            idx++
        }

        if (nominal == 0L && items.isNotEmpty()) {
            nominal = items.sumOf { it.subtotal }
        }

        val combinedForCategory = "${items.joinToString(" ") { it.nama }} $normalizedFull"
        val merchantKategori = if (judul != "Struk Belanja") detectKategori(judul, tipe) else "Lainnya"
        val kategori = if (merchantKategori != "Lainnya") merchantKategori else detectKategori(combinedForCategory, tipe)
        val kantong = detectKantong(normalizedFull, defaultKantong)

        return ParsedReceiptDto(
            judul = judul,
            nominal = nominal,
            tipe = tipe,
            kategori = kategori,
            kantong = kantong,
            tanggalIso = null,
            catatan = if (ocrText.isNotBlank()) "Hasil scan struk" else "",
            isPrioritas = tipe == "PENGELUARAN" && (kategori == "Tagihan" || kategori == "Kesehatan" || kategori == "Pendidikan"),
            items = items.take(20),
        )
    }

    private fun isCleanItemName(line: String): Boolean {
        val cleaned = line.trim()
        if (cleaned.length < 3 || cleaned.length > 64) return false
        if (cleaned.endsWith(":") || cleaned.contains(":")) return false
        if (nonItemLineRegex.containsMatchIn(cleaned)) return false
        if (metaOrAddressLineRegex.containsMatchIn(cleaned)) return false
        if (trailingUnitOnlyRegex.containsMatchIn(cleaned)) return false
        if (Regex("""^(?:jl\.|kec\.|kab\.|kota|jawa|indonesia|blok)\b""", RegexOption.IGNORE_CASE).containsMatchIn(cleaned)) return false
        if (Regex("""\d{6,}""").containsMatchIn(cleaned)) return false
        return cleaned.count { it.isLetter() } >= 3
    }

    private val trailingUnitOnlyRegex = Regex("""^(?:\d+(?:[.,]\d+)?\s*(?:g|gr|gram|kg|ml|l|ltr|pcs|pack)|[a-zA-Z\s]+\d+\s*(?:g|gr|ml))$""", RegexOption.IGNORE_CASE)

    fun isLikelyReceipt(ocrText: String, parsed: ParsedReceiptDto = parse(ocrText)): Boolean {
        val cleaned = ocrText.trim()
        if (cleaned.length < 6) return false
        val low = cleaned.lowercase()
        val hasKeyword = receiptKeywordRegex.containsMatchIn(low)
        val hasExplicitCurrency = Regex("""(?:rp\.?\s*|idr\s*)\d""", RegexOption.IGNORE_CASE).containsMatchIn(low)
        val priceTokenCount = formattedThousandsRegex.findAll(cleaned).count {
            parseIndoAmount(it.groupValues[1]) >= 100L
        }
        val hasItems = parsed.items.isNotEmpty()
        val hasNominal = parsed.nominal >= 100L

        return when {
            hasNominal && (hasKeyword || hasItems || hasExplicitCurrency || priceTokenCount >= 2) -> true
            hasItems && priceTokenCount >= 1 -> true
            else -> false
        }
    }

    /**
     * Self-heals minor OCR digit mistakes in qty (e.g. "2" misread as "3")
     * when unit price divides subtotal evenly (e.g. 6800 / 3400 = 2).
     */
    private fun reconcileQty(rawQty: Double, unitPrice: Long, subtotal: Long): Double {
        if (unitPrice in 100L..subtotal && subtotal % unitPrice == 0L) {
            val inferred = subtotal / unitPrice
            if (inferred in 1L..99L) return inferred.toDouble()
        }
        return rawQty
    }

    private fun extractMerchantTitle(lines: List<String>): String {
        val headerWindow = lines.take(10)
        val headerLow = headerWindow.joinToString("\n").lowercase()

        // 1. Prefer known store/restaurant brands in top header lines using word boundaries
        val matchedStore = storeMerchants.firstOrNull { brand ->
            Regex("""\b${Regex.escape(brand)}\b""", RegexOption.IGNORE_CASE).containsMatchIn(headerLow)
        }
        if (matchedStore != null) return matchedStore

        fun isValidMerchantCandidate(rawLine: String): Boolean {
            val cleaned = rawLine.trimEnd(':', '-', ',', '.', ';').trim()
            if (cleaned.length < 3 || cleaned.length > 60) return false
            if (rawLine.endsWith(":") || rawLine.contains(":")) return false
            // Reject mid-word lowercase wrapped continuations like "ungkut Kidul..." or "baya, Jawa Timur..."
            if (cleaned.first().isLowerCase()) return false
            if (nonReceiptNoiseRegex.containsMatchIn(cleaned)) return false
            if (metaOrAddressLineRegex.containsMatchIn(cleaned)) return false
            if (addressFragmentRegex.containsMatchIn(cleaned)) return false
            if (Regex("""^(delivered|ordered|shipped|billed|printed|total|subtotal|tanggal|date|time|waktu|no\.|kode|pelanggan|maks\s*kirim|status\s*order|selesai|id|ref|j[li1]\.?|jalan|jln\.|kota|kec|kel|kab|blok|rt/rw|kode pos|jawa\s+|indonesia)\b""", RegexOption.IGNORE_CASE).containsMatchIn(cleaned)) {
                return false
            }
            if (Regex("""\b(?:senin|selasa|rabu|kamis|jumat|sabtu|minggu)\b""", RegexOption.IGNORE_CASE).containsMatchIn(cleaned)) {
                return false
            }
            if (Regex("""\d{5,}""").containsMatchIn(cleaned)) return false
            val letterCount = cleaned.count { it.isLetter() }
            val digitCount = cleaned.count { it.isDigit() }
            return letterCount >= 3 && digitCount * 2 < letterCount
        }

        // 2. Check the earliest address/order cue in the header and take the valid merchant line directly above it
        val firstCueIdx = headerWindow.indexOfFirst { anchorHeaderCueRegex.containsMatchIn(it.trim()) }
        if (firstCueIdx >= 1) {
            for (back in (firstCueIdx - 1) downTo 0) {
                val cand = headerWindow[back].trimEnd(':', '-', ',', '.', ';').trim()
                if (isValidMerchantCandidate(headerWindow[back])) {
                    return cand.take(60)
                }
            }
        }

        // 3. Otherwise pick the first clean store/restaurant header line (never delivery platform footers!)
        for (line in headerWindow) {
            val cleaned = line.trimEnd(':', '-', ',', '.', ';').trim()
            if (isValidMerchantCandidate(line)) {
                return cleaned.take(60)
            }
        }

        // 4. Last resort: check delivery platforms anywhere on the receipt
        val fullLow = lines.joinToString("\n").lowercase()
        deliveryPlatforms.firstOrNull { fullLow.contains(it.lowercase()) }?.let { return it }

        return "Struk Belanja"
    }

    /**
     * Parses Indonesian & bank notification currency strings accurately:
     * "1" -> 1, "1,00" -> 1, "1.00" -> 1, "10.00" -> 10, "1.000" -> 1000,
     * "1.250,00" -> 1250, "1,250.00" -> 1250, "50.000" -> 50000.
     */
    fun parseIndoAmount(raw: String): Long {
        val cleaned = raw.replace(Regex("[^0-9.,]"), "").trim('.', ',')
        if (cleaned.isEmpty()) return 0L

        // Exact 1-2 digit decimal suffix with comma: e.g. "1,00", "1.250,00", "50.000,5"
        if (Regex(""",\d{1,2}$""").containsMatchIn(cleaned)) {
            val intPart = cleaned.replace(Regex(""",\d{1,2}$"""), "").replace(Regex("[.,]"), "")
            return (intPart.toLongOrNull() ?: 0L).coerceAtLeast(0L)
        }

        // Exact 1-2 digit decimal suffix with dot: e.g. "1.00", "25.50", "12.5", "1,250.00"
        if (Regex("""\.\d{1,2}$""").containsMatchIn(cleaned)) {
            val intPart = cleaned.replace(Regex("""\.\d{1,2}$"""), "").replace(Regex("[.,]"), "")
            return (intPart.toLongOrNull() ?: 0L).coerceAtLeast(0L)
        }

        return (cleaned.replace(Regex("[.,]"), "").toLongOrNull() ?: 0L).coerceAtLeast(0L)
    }

    fun detectKantong(text: String, fallback: String): String {
        val low = text.lowercase()
        return when {
            Regex("""\b(gopay|go-pay|gojek|go\s*pay)\b""").containsMatchIn(low) -> "GoPay"
            Regex("""\b(shopeepay|shopee\s*pay|spay)\b""").containsMatchIn(low) -> "ShopeePay"
            Regex("""\bovo\b""").containsMatchIn(low) -> "OVO"
            Regex("""\bdana\b""").containsMatchIn(low) -> "DANA"
            Regex("""\b(seabank|sea\s*bank)\b""").containsMatchIn(low) -> "SeaBank"
            Regex("""\b(bank\s*jago|jago)\b""").containsMatchIn(low) -> "Jago"
            Regex("""\b(mandiri|livin)\b""").containsMatchIn(low) -> "Mandiri"
            Regex("""\b(brimo|bri)\b""").containsMatchIn(low) -> "BRI"
            Regex("""\b(bni|wondr)\b""").containsMatchIn(low) -> "BNI"
            Regex("""\b(bca|mybca|m-bca|debit\s*bca)\b""").containsMatchIn(low) -> "Bank BCA"
            Regex("""\b(tunai|cash|uang\s*tunai|kontan)\b""").containsMatchIn(low) -> "Tunai"
            fallback in KANTONG_LIST -> fallback
            else -> "Tunai"
        }
    }

    fun detectKategori(text: String, tipe: String): String {
        val low = text.lowercase()
        if (tipe == "PEMASUKAN") {
            return when {
                Regex("""\b(gaji|payroll|salary|upah|honor)\b""").containsMatchIn(low) -> "Gaji"
                Regex("""\b(bonus|thr|insentif|komisi|tip)\b""").containsMatchIn(low) -> "Bonus"
                Regex("""\b(bisnis|usaha|jualan|omzet|toko|dagang|penjualan|profit|laba)\b""").containsMatchIn(low) -> "Bisnis & Usaha"
                Regex("""\b(freelance|proyek|project|jasa|desain|coding|fee|konsultasi)\b""").containsMatchIn(low) -> "Freelance"
                Regex("""\b(investasi|dividen|saham|reksadana|deposito|bunga|crypto|profit trading|return)\b""").containsMatchIn(low) -> "Investasi"
                Regex("""\b(refund|cashback|kembalian|reimburse|reimbursement|retur)\b""").containsMatchIn(low) -> "Refund & Cashback"
                Regex("""\b(hadiah|gift|angpao|dikasih|orang tua|kiriman|transfer masuk|dana masuk|uang masuk)\b""").containsMatchIn(low) -> "Hadiah & Transfer"
                else -> "Lainnya"
            }
        }
        return when {
            Regex("""\b(kesehatan|obat|apotek|kimia\s*farma|k-24|halodoc|klinik|dokter|rumah\s*sakit|rs|vitamin|medis|berobat|cek\s*darah|gigi|dentist|lab)\b""").containsMatchIn(low) -> "Kesehatan"
            Regex("""\b(pendidikan|kuliah|ukt|spp|sekolah|kursus|les|buku|modul|kampus|seminar|bootcamp|ujian|alat\s*tulis|fotokopi|print|skripsi|gramedia)\b""").containsMatchIn(low) -> "Pendidikan"
            Regex("""\b(donasi|sedekah|zakat|infaq|infak|amal|sumbangan|bantuan|sosial|kado|patungan|condolence|kondangan)\b""").containsMatchIn(low) -> "Donasi & Sosial"
            Regex("""\b(cicilan|utang|hutang|kpr|paylater|kredit|pinjaman|angsuran|leasing|kartu\s*kredit)\b""").containsMatchIn(low) -> "Cicilan & Utang"
            Regex("""\b(hiburan|nonton|bioskop|cgv|xxi|netflix|spotify|youtube|disney|game|steam|mobile\s*legends|valorant|top\s*up\s*game|konser|karaoke|main|healing|liburan|wisata|hotel)\b""").containsMatchIn(low) -> "Hiburan"
            Regex("""\b(perawatan|skincare|salon|barber|pangkas|cukur|spa|kosmetik|parfum|body\s*care|watsons|guardian|laundry|baju|celana|sepatu)\b""").containsMatchIn(low) -> "Perawatan"
            Regex("""\b(rumah\s*tangga|galon|gas|elpiji|sabun|deterjen|tisu|pel|sapu|perabot|ikea|furniture|dapur|beras|minyak\s*goreng|sembako|kontrakan)\b""").containsMatchIn(low) -> "Rumah Tangga"
            Regex("""\b(pln|listrik|token|pdam|(?:tagihan|bayar|rekening)\s*air|air\s*pdam|wifi|indihome|biznet|telkom|bpjs|pulsa|paket\s*data|kuota|tagihan|internet|sewa|kos|kost|iuran|pajak\s+(?:bumi|kendaraan|tahunan|pbb|motor|mobil)|stnk)\b""").containsMatchIn(low) -> "Tagihan"
            Regex("""\b(gojek|grab|goride|gocar|grabbike|grabcar|blue\s*bird|taxi|taksi|parkir|tol|pertamina|shell|bensin|bbm|pertalite|pertamax|kereta|krl|mrt|lrt|transjakarta|tiket|ojek|ojol|bus|travel|servis\s*motor|tambal\s*ban|cuci\s*mobil)\b""").containsMatchIn(low) -> "Transportasi"
            Regex("""\b(kopi|coffee|cafe|kafe|resto|restoran|warung|warteg|makan|nasi|mie|bakmi|ayam|bakso|soto|sate|ramen|udon|sushi|dimsum|bento|katsu|pizza|burger|pasta|martabak|seblak|geprek|drink|food|gofood|grabfood|shopeefood|starbucks|kfc|mcd|hokben|solaria|mixue|gacoan|bakery|roti|minum|tea|teh|boba|jajan|snack|sarapan|cemilan|dinner|lunch|makan\s*siang|makan\s*malam|kopi\s*kenangan|fore)\b""").containsMatchIn(low) -> "Makan & Minum"
            Regex("""\b(indomaret|alfamart|alfamidi|superindo|hypermart|transmart|familymart|lawson|shopee|tokopedia|lazada|blibli|uniqlo|mall|mart|belanja|beli|checkout|miniso|mr\.?diy|ace\s*hardware)\b""").containsMatchIn(low) -> "Belanja"
            Regex("""\b(transfer|tf|kirim\s*uang|kirim\s*dana)\b""").containsMatchIn(low) -> "Transfer"
            else -> "Lainnya"
        }
    }
}
