package com.txttitle.sakuku

import com.txttitle.sakuku.data.parser.NotificationParser
import com.txttitle.sakuku.data.parser.ReceiptTextParser
import com.txttitle.sakuku.data.parser.VoiceTextParser
import com.txttitle.sakuku.data.repository.SakuKuRepository
import com.txttitle.sakuku.data.security.SecurityUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParserUnitTest {

    @Test
    fun parseIndoAmount_handlesSingleRupiahAndDecimals() {
        assertEquals(1L, ReceiptTextParser.parseIndoAmount("1"))
        assertEquals(1L, ReceiptTextParser.parseIndoAmount("1.00"))
        assertEquals(1L, ReceiptTextParser.parseIndoAmount("1,00"))
        assertEquals(10L, ReceiptTextParser.parseIndoAmount("10.00"))
        assertEquals(1_000L, ReceiptTextParser.parseIndoAmount("1.000"))
        assertEquals(15_500L, ReceiptTextParser.parseIndoAmount("15.500,00"))
        assertEquals(1_250L, ReceiptTextParser.parseIndoAmount("1,250.00"))
    }

    @Test
    fun voiceParser_parsesExampleSlangAndCategories() {
        val single = VoiceTextParser.parse("pengeluaran 50 ribu gopay")
        assertEquals(1, single.size)
        assertEquals(50_000L, single[0].nominal)
        assertEquals("PENGELUARAN", single[0].tipe)
        assertEquals("GoPay", single[0].kantong)

        val multi = VoiceTextParser.parse("makan gocap tunai dan parkir 5 ribu")
        assertEquals(2, multi.size)
        assertEquals(50_000L, multi[0].nominal)
        assertEquals("Makan & Minum", multi[0].kategori)
        assertEquals("Tunai", multi[0].kantong)
        assertEquals(5_000L, multi[1].nominal)
        assertEquals("Transportasi", multi[1].kategori)

        val income = VoiceTextParser.parse("pemasukan gaji 3 juta bca")
        assertEquals(1, income.size)
        assertEquals(3_000_000L, income[0].nominal)
        assertEquals("PEMASUKAN", income[0].tipe)
        assertEquals("Gaji", income[0].kategori)
        assertEquals("Bank BCA", income[0].kantong)

        val explicitCat = VoiceTextParser.parse("beli obat 500 ribu kategori kesehatan uang tunai.")
        assertEquals(1, explicitCat.size)
        assertEquals(500_000L, explicitCat[0].nominal)
        assertEquals("Kesehatan", explicitCat[0].kategori)
        assertEquals("Tunai", explicitCat[0].kantong)
        assertFalse(explicitCat[0].judul.contains("kategori", ignoreCase = true))
        assertFalse(explicitCat[0].judul.contains("tunai", ignoreCase = true))
    }

    @Test
    fun voiceParser_warnsOnOffTopicOrMissingAmount() {
        val greeting = VoiceTextParser.parseWithFeedback("halo apa kabar")
        assertTrue(greeting.transactions.isEmpty())
        assertNotNull(greeting.warning)
        assertTrue(greeting.warning!!.contains("bukan catatan keuangan", ignoreCase = true))

        val missingAmount = VoiceTextParser.parseWithFeedback("beli kopi gopay")
        assertTrue(missingAmount.transactions.isEmpty())
        assertNotNull(missingAmount.warning)
    }

    @Test
    fun receiptParser_parsesIndonesianReceiptAndSkipsJunkHeaders() {
        val ocr = """
            Delivered at:
            Order ID: 987654321
            KOPI KENANGAN SUDIRMAN
            Es Kopi Susu 1 x 18000 18.000
            Roti Coklat 1 x 18100 18.100
            TOTAL BAYAR Rp 36.100
            BAYAR GOPAY Rp 36.100
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(ocr, "Tunai")
        assertFalse(parsed.judul.contains("Delivered", ignoreCase = true))
        assertTrue(parsed.judul.contains("Kopi Kenangan", ignoreCase = true))
        assertEquals(36_100L, parsed.nominal)
        assertEquals("PENGELUARAN", parsed.tipe)
        assertEquals("Makan & Minum", parsed.kategori)
        assertEquals("GoPay", parsed.kantong)
    }

    @Test
    fun notificationParser_detectsOneRupiahPaymentAndIgnoresOtpPromo() {
        val allowed = setOf("com.bca", "com.gojek.app", "id.dana")
        val now = 1_765_000_000_000L

        val oneRpDot = NotificationParser.parse(
            packageName = "com.bca",
            title = "myBCA",
            body = "Transfer ke Warung sebesar IDR 1.00 berhasil",
            postTimeMs = now,
            allowedPackages = allowed,
        )
        assertNotNull(oneRpDot)
        assertEquals(1L, oneRpDot!!.nominal)
        assertEquals("PENGELUARAN", oneRpDot.tipe)
        assertEquals("Bank BCA", oneRpDot.kantong)
        assertEquals(64, oneRpDot.hash.length)
        assertFalse(oneRpDot.catatan.contains("1.00"))

        val oneRpComma = NotificationParser.parse(
            packageName = "id.dana",
            title = "DANA",
            body = "Transfer ke Toko sebesar Rp 1,00 berhasil",
            postTimeMs = now + 180_000L,
            allowedPackages = allowed,
        )
        assertNotNull(oneRpComma)
        assertEquals(1L, oneRpComma!!.nominal)
        assertEquals("DANA", oneRpComma.kantong)

        val tx = NotificationParser.parse(
            packageName = "com.bca",
            title = "m-BCA",
            body = "Pembayaran QRIS di Kopi Kenangan sebesar Rp 28.000 berhasil",
            postTimeMs = now,
            allowedPackages = allowed,
        )
        assertNotNull(tx)
        assertEquals(28_000L, tx!!.nominal)
        assertEquals("PENGELUARAN", tx.tipe)
        assertEquals("Bank BCA", tx.kantong)

        // Same transaction within 2-minute bucket produces identical dedup hash
        val dup = NotificationParser.parse(
            packageName = "com.bca",
            title = "m-BCA",
            body = "Pembayaran QRIS di Kopi Kenangan sebesar Rp 28.000 berhasil",
            postTimeMs = now + 30_000L,
            allowedPackages = allowed,
        )
        assertNotNull(dup)
        assertEquals(tx.hash, dup!!.hash)

        // OTP & promo ignored
        assertNull(
            NotificationParser.parse(
                packageName = "com.bca",
                title = "m-BCA",
                body = "Kode OTP verifikasi Anda 123456. Rp 0",
                postTimeMs = now,
                allowedPackages = allowed,
            ),
        )
        assertNull(
            NotificationParser.parse(
                packageName = "com.gojek.app",
                title = "GoPay Promo",
                body = "Voucher diskon Rp 50.000 menanti Anda!",
                postTimeMs = now,
                allowedPackages = allowed,
            ),
        )
        // Non-whitelisted package ignored
        assertTrue(
            NotificationParser.parse(
                packageName = "com.whatsapp",
                title = "Chat",
                body = "Transfer ke Warung Rp 25.000",
                postTimeMs = now,
                allowedPackages = allowed,
            ) == null,
        )
    }

    @Test
    fun friendlyErrorMessage_hidesRawSupabaseDetails() {
        val rawRateLimit = RuntimeException(
            "over_email_send_rate_limit email rate limit exceeded URL: https://cx.supabase.co/auth/v1/signup Headers: {Authorization=[Bearer sb_xxx]}",
        )
        val friendly = SakuKuRepository.friendlyErrorMessage(rawRateLimit)
        assertFalse(friendly.contains("https://"))
        assertFalse(friendly.contains("Headers"))
        assertFalse(friendly.contains("over_email_send_rate_limit"))
        assertTrue(friendly.contains("Coba lagi"))

        val unknownErr = RuntimeException("Internal dump token=abc123")
        val safeFallback = SakuKuRepository.friendlyErrorMessage(unknownErr, "Tidak dapat masuk.")
        assertEquals("Tidak dapat masuk.", safeFallback)
    }

    @Test
    fun receiptParser_handlesSplitLineTotalOcrTypoAndCashTrap() {
        val splitOcr = """
            INDOMARET POINT
            Roti Sari 1 x 15000 15.000
            Air Mineral 2 x 5000 10.000
            TOTAL BELANJA
            Rp 25 . 000
            TUNAI
            Rp 50.000
            KEMBALIAN Rp 25.000
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(splitOcr, "Tunai")
        assertEquals("Indomaret", parsed.judul)
        assertEquals(25_000L, parsed.nominal)
        assertEquals("PENGELUARAN", parsed.tipe)
        assertEquals("Belanja", parsed.kategori)
    }

    @Test
    fun voiceParser_stripsStandaloneBankWordFromTitle() {
        val res = VoiceTextParser.parse("pemasukan 117.488 Bank BCA")
        assertEquals(1, res.size)
        assertEquals(117_488L, res[0].nominal)
        assertEquals("PEMASUKAN", res[0].tipe)
        assertEquals("Bank BCA", res[0].kantong)
        assertFalse(res[0].judul.equals("Bank", ignoreCase = true))
    }

    @Test
    fun voiceParser_handlesCurrencyPrefixWithoutSpaceAndCommaAmounts() {
        val gopay = VoiceTextParser.parseWithFeedback("beli makan Rp500.000 pakai go-pay")
        assertNull(gopay.warning)
        assertEquals(1, gopay.transactions.size)
        assertEquals(500_000L, gopay.transactions[0].nominal)
        assertEquals("PENGELUARAN", gopay.transactions[0].tipe)
        assertEquals("Makan & Minum", gopay.transactions[0].kategori)
        assertEquals("GoPay", gopay.transactions[0].kantong)
        assertEquals("Beli makan", gopay.transactions[0].judul)

        val dotAndDash = VoiceTextParser.parse("bayar kos Rp.1.500.000,- bca")
        assertEquals(1, dotAndDash.size)
        assertEquals(1_500_000L, dotAndDash[0].nominal)
        assertEquals("Bank BCA", dotAndDash[0].kantong)

        val rpShort = VoiceTextParser.parse("jajan Rp25rb ovo")
        assertEquals(1, rpShort.size)
        assertEquals(25_000L, rpShort[0].nominal)
        assertEquals("OVO", rpShort[0].kantong)

        val commaDecimalJt = VoiceTextParser.parse("gaji Rp3,5jt mandiri")
        assertEquals(1, commaDecimalJt.size)
        assertEquals(3_500_000L, commaDecimalJt[0].nominal)
        assertEquals("PEMASUKAN", commaDecimalJt[0].tipe)
        assertEquals("Mandiri", commaDecimalJt[0].kantong)

        val commaThousands = VoiceTextParser.parse("beli makan Rp15,000 go-pay")
        assertEquals(1, commaThousands.size)
        assertEquals(15_000L, commaThousands[0].nominal)
        assertEquals("GoPay", commaThousands[0].kantong)

        val idrDecimals = VoiceTextParser.parse("terima transfer IDR500.000,00 seabank")
        assertEquals(1, idrDecimals.size)
        assertEquals(500_000L, idrDecimals[0].nominal)
        assertEquals("PEMASUKAN", idrDecimals[0].tipe)
        assertEquals("SeaBank", idrDecimals[0].kantong)
    }

    @Test
    fun receiptParser_parsesPhysicalThermalTwoLineItemsAndIgnoresGoFoodFooter() {
        val thermal = """
            MIRAI Ramen dan Udon
            Jl. Rungkut Asri Tengah No.21, R
            ungkut Kidul, Kec. Rungkut, Sura
            baya, Jawa Timur 60293, Indonesi
            a
            No. pesanan F-3478892951
            Kode 2123
            Waktu 10:55, 25 Des
            Pelanggan Michael Jaya
            Udon Toribaitan/Hajime No Ippo
            1x 23.400 23.400
            Ramen Komorebi Shoyu
            1x 19.000 19.000
            Kondimen : Bawang Putih Goreng
            Tanpa alat makan/sedotan
            Total 42.400
            Pembayaran GoPay, Cash
            Tipe Pesanan GoFood
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(thermal, "Tunai")
        assertEquals("MIRAI Ramen dan Udon", parsed.judul)
        assertEquals(42_400L, parsed.nominal)
        assertEquals("Makan & Minum", parsed.kategori)
        assertEquals("GoPay", parsed.kantong)
        assertEquals(2, parsed.items.size)
        assertEquals("Udon Toribaitan/Hajime No Ippo", parsed.items[0].nama)
        assertEquals(23_400L, parsed.items[0].subtotal)
        assertEquals("Ramen Komorebi Shoyu", parsed.items[1].nama)
        assertEquals(19_000L, parsed.items[1].subtotal)
    }

    @Test
    fun receiptParser_parsesDigitalDiscountedReceiptTotalNotSubtotal() {
        val digital = """
            Maks Kirim : Selasa, 15 Desember 2026
            07:00 - 22:00
            Status Order : Selesai
            DS TENGGILIS SBY
            081130776621
            KALI RUNGKUT, RUNGKUT
            JL. RUNGKUT MEJOYO NO.30 BLOK AJ-2
            Ref. S-261215-AGDMKWF
            Indomie Mi Instan Goreng Jumbo 2 4,400 8,800
            129 g
            Indomie Mi Instan Goreng Aceh 2 3,400 6,800
            90 g
            Indomie Mi Instan Goreng Jumbo 2 4,400 8,800
            Ayam Panggang 127 g
            Good Time Choco Dip Cookies 1 11,700 11,700
            Chocochips 71 g
            Disc. -4,200
            Subtotal 7 36,100
            Total Diskon -4,200
            A-Poin -900
            Biaya Pengiriman 0
            Total 31,000
            *Harga yang tertera sudah termasuk PPN
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(digital, "Tunai")
        assertEquals("DS TENGGILIS SBY", parsed.judul)
        assertEquals(31_000L, parsed.nominal)
        assertEquals(4, parsed.items.size)
        assertEquals(8_800L, parsed.items[0].subtotal)
        assertEquals(11_700L, parsed.items[3].subtotal)
        assertTrue(ReceiptTextParser.isLikelyReceipt(digital, parsed))
    }

    @Test
    fun receiptParser_rejectsNonReceiptPhotosAndIgnoresDeskmatNoise() {
        val blank = ""
        assertFalse(ReceiptTextParser.isLikelyReceipt(blank))

        val deskmat = "NORTH PACIFIC OCEAN\nEatward acrass Date Line\nGUINEA"
        assertFalse(ReceiptTextParser.isLikelyReceipt(deskmat))

        val bookPage = "Chapter 3 History of 1945 and 2020 in Southeast Asia"
        assertFalse(ReceiptTextParser.isLikelyReceipt(bookPage))

        val noisyHeader = """
            AUSTRALIA Philippine Sea
            NORTH PACIFIC OCEAN Eatward acrass Date I
            MIRAI Ramen dan Udon
            JI. Rungkut Asri Tengah No.21, R
            ungkut Kidul, Kec, Rungkut, Sura
            baya, Jawa Timur 60293, Indonesi
            a
            No. pesanan F-3478892951
            Udon Toribaitan/Hajime No Ippo
            1x 23.400 23.400
            Total 23.400
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(noisyHeader, "Tunai")
        assertEquals("MIRAI Ramen dan Udon", parsed.judul)
        assertTrue(ReceiptTextParser.isLikelyReceipt(noisyHeader, parsed))
    }

    @Test
    fun receiptParser_reconcilesOcrQtyFromUnitAndSubtotal() {
        val text = """
            Alfamart
            Indomie Mi Instan Goreng Aceh 3 3,400 6,800
            Subtotal 2 6,800
            Total 6,800
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(text, "Tunai")
        assertEquals(1, parsed.items.size)
        assertEquals(2.0, parsed.items[0].qty, 0.001)
        assertEquals(6_800L, parsed.items[0].subtotal)
    }

    @Test
    fun receiptParser_keepsAllItemsOnHeavilyDiscountedLongAlfamartReceipt() {
        val longAlfamart = """
            Alfamart
            Delivered at : Michael Jaya
            No. 22 [Jl. Rungkut Mejoyo Sel. II No.22, Kali
            Rungkut, Kec. Rungkut, Surabaya, Jawa Timur
            60293, Indonesia]
            Maks Kirim : Selasa, 27 Oktober 2026
            07:00 - 22:00
            Status Order : Selesai
            DS TENGGILIS SBY
            081130776621
            KALI RUNGKUT, RUNGKUT
            JL. RUNGKUT MEJOYO NO.30 BLOK AJ-2
            Ref. S-261027-AGGMHVK
            Sedaap Tasty Mi Instan Bakmi 2 6,300 12,600
            Ayam 129 g
            Disc. -1,200
            Indomie Mi Instan Goreng Jumbo 2 4,400 8,800
            129 g
            Indomie Mi Instan Goreng Jumbo 2 4,400 8,800
            Ayam Panggang 127 g
            TOP Coffee Kopi Cappuccino 1 15,500 15,500
            Sachet 6+3 x 25 g
            Disc. -4,700
            Dua Kelinci Tic Tac Pilus Sapi 1 7,900 7,900
            Panggang 80 g
            Disc. -2,200
            Dua Kelinci Tic Tac Kacang 1 7,400 7,400
            Pilus Mie Goreng 80 g
            Disc. -1,700
            Subtotal 9 61,000
            Total Diskon -9,800
            Voucher -50,000
            Biaya Pengiriman 0
            Total 1,200
            *Harga yang tertera sudah termasuk PPN
            LUNAS
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(longAlfamart, "Tunai")
        assertEquals("Alfamart", parsed.judul)
        assertEquals(1_200L, parsed.nominal)
        assertEquals("Belanja", parsed.kategori)
        assertEquals(6, parsed.items.size)
        assertEquals(12_600L, parsed.items[0].subtotal)
        assertEquals(15_500L, parsed.items[3].subtotal)
        assertEquals(7_400L, parsed.items[5].subtotal)
        assertTrue(ReceiptTextParser.isLikelyReceipt(longAlfamart, parsed))
    }

    @Test
    fun receiptParser_infersNetTotalWhenTotalLineMissingAndKeepsWrappedItems() {
        val wrapped = """
            Alfamart
            Sedaap Tasty Mi Instan Bakmi
            Ayam 129 g
            2 6,300 12,600
            TOP Coffee Kopi Cappuccino
            Sachet 6+3 x 25 g
            1 15,500 15,500
            Subtotal 3 28,100
            Total Diskon -5,000
            Voucher -20,000
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(wrapped, "Tunai")
        assertEquals(3_100L, parsed.nominal)
        assertEquals(2, parsed.items.size)
        assertEquals(12_600L, parsed.items[0].subtotal)
        assertEquals(15_500L, parsed.items[1].subtotal)
    }

    @Test
    fun securityUtils_generatesValidRecoveryCodeHashesAndValidatesPasswords() {
        val code1 = SecurityUtils.generateRecoveryCode()
        val code2 = SecurityUtils.generateRecoveryCode()
        assertTrue(code1.startsWith("SKK-"))
        assertEquals(18, code1.length)
        assertTrue(SecurityUtils.isValidRecoveryCodeFormat(code1))
        assertTrue(SecurityUtils.isValidRecoveryCodeFormat(code1.lowercase().replace("-", " ")))
        assertFalse(SecurityUtils.isValidRecoveryCodeFormat("SKK-1234"))
        assertFalse(code1 == code2)

        val h1 = SecurityUtils.sha256Hex(SecurityUtils.normalizeRecoveryCode(code1))
        val h2 = SecurityUtils.sha256Hex(SecurityUtils.normalizeRecoveryCode(code1.lowercase().replace("-", "")))
        assertEquals(64, h1.length)
        assertEquals(h1, h2)

        assertNotNull(SecurityUtils.validateNewPassword("12345", "12345"))
        assertNotNull(SecurityUtils.validateNewPassword("abcdef", "abcdeg"))
        assertNull(SecurityUtils.validateNewPassword("rahasia123", "rahasia123"))
    }

    @Test
    fun notificationParser_filtersFailedPendingAndPrioritizesTxAmountOverBalance() {
        val allowed = setOf("com.bca", "com.gojek.app", "id.dana")
        val now = 1_765_000_000_000L

        assertNull(
            NotificationParser.parse(
                packageName = "com.bca",
                title = "myBCA",
                body = "Pembayaran QRIS Rp 150.000 gagal karena saldo kurang",
                postTimeMs = now,
                allowedPackages = allowed,
            ),
        )
        assertNull(
            NotificationParser.parse(
                packageName = "id.dana",
                title = "DANA",
                body = "Pembayaran Rp 75.000 menunggu pembayaran sebelum jatuh tempo",
                postTimeMs = now,
                allowedPackages = allowed,
            ),
        )

        val withBalance = NotificationParser.parse(
            packageName = "com.bca",
            title = "m-BCA",
            body = "Sisa saldo Rp 2.000.000 setelah bayar Rp 50.000 berhasil di Warteg",
            postTimeMs = now,
            allowedPackages = allowed,
        )
        assertNotNull(withBalance)
        assertEquals(50_000L, withBalance!!.nominal)
        assertEquals("PENGELUARAN", withBalance.tipe)

        val refundTx = NotificationParser.parse(
            packageName = "com.gojek.app",
            title = "GoPay",
            body = "Refund pembayaran QRIS Rp 35.000 diterima",
            postTimeMs = now,
            allowedPackages = allowed,
        )
        assertNotNull(refundTx)
        assertEquals("PEMASUKAN", refundTx!!.tipe)
        assertEquals(35_000L, refundTx.nominal)

        val discountPaid = NotificationParser.parse(
            packageName = "com.gojek.app",
            title = "GoPay",
            body = "Pembayaran Rp 45.000 dengan diskon Rp 5.000 berhasil di Kopi",
            postTimeMs = now + 180_000L,
            allowedPackages = allowed,
        )
        assertNotNull(discountPaid)
        assertEquals(45_000L, discountPaid!!.nominal)
        assertEquals("PENGELUARAN", discountPaid.tipe)
    }

    @Test
    fun voiceParser_handlesQuantitiesAndCompoundSpokenAmounts() {
        val qtyAndPrice = VoiceTextParser.parse("beli 2 ayam geprek 30.000 gopay")
        assertEquals(1, qtyAndPrice.size)
        assertEquals(30_000L, qtyAndPrice[0].nominal)
        assertEquals("Makan & Minum", qtyAndPrice[0].kategori)
        assertEquals("GoPay", qtyAndPrice[0].kantong)

        val qtyAndRp = VoiceTextParser.parse("beli 3 tiket Rp 150.000 bca")
        assertEquals(1, qtyAndRp.size)
        assertEquals(150_000L, qtyAndRp[0].nominal)
        assertEquals("Bank BCA", qtyAndRp[0].kantong)

        val compound1 = VoiceTextParser.parse("belanja seratus lima puluh ribu tunai")
        assertEquals(1, compound1.size)
        assertEquals(150_000L, compound1[0].nominal)

        val compound2 = VoiceTextParser.parse("gaji satu juta lima ratus ribu mandiri")
        assertEquals(1, compound2.size)
        assertEquals(1_500_000L, compound2[0].nominal)
        assertEquals("PEMASUKAN", compound2[0].tipe)
        assertEquals("Mandiri", compound2[0].kantong)
    }

    @Test
    fun receiptParser_handlesOneDigitDecimalsWordBoundariesAndVolumeUnits() {
        assertEquals(50_000L, ReceiptTextParser.parseIndoAmount("50.000,5"))
        assertEquals(12L, ReceiptTextParser.parseIndoAmount("12.5"))

        val aqua = ReceiptTextParser.parse(
            """
            WARUNG BERKAH
            Aqua 600 ml 1 x 5000 5.000
            Pajak 10% 500
            Total 5.500
            Bayar Kartu Kredit 5.500
            """.trimIndent(),
            "Tunai",
        )
        assertEquals("PENGELUARAN", aqua.tipe)
        assertFalse(aqua.kategori == "Hiburan")
        assertFalse(aqua.kategori == "Tagihan")
        assertFalse(aqua.isPrioritas)
        assertEquals(5_500L, aqua.nominal)

        val pakaian = ReceiptTextParser.parse(
            """
            Toko Pakaian Anak BPJS
            Kaos XL 1 x 50000 50.000
            Total 50.000
            """.trimIndent(),
            "Tunai",
        )
        assertFalse(pakaian.judul.equals("KAI", ignoreCase = true))
        assertFalse(pakaian.judul.equals("BP", ignoreCase = true))
        assertFalse(pakaian.judul.equals("XL", ignoreCase = true))
    }

    @Test
    fun formatUtils_cleanInputDigitsAndPasswordByteLimit() {
        assertEquals("150000", com.txttitle.sakuku.ui.components.FormatUtils.cleanInputDigits("150.000,00"))
        assertEquals("50", com.txttitle.sakuku.ui.components.FormatUtils.cleanInputDigits("50.00"))
        assertEquals("25000", com.txttitle.sakuku.ui.components.FormatUtils.cleanInputDigits("Rp 25.000"))

        val emojiLongPass = "a".repeat(60) + "😀".repeat(4) // 68 chars, 76 UTF-8 bytes
        assertNotNull(SecurityUtils.validateNewPassword(emojiLongPass, emojiLongPass))
    }

    @Test
    fun formatUtils_periodsForTransactionsShowsOnlyActiveMonths() {
        val current = com.txttitle.sakuku.ui.components.FormatUtils.currentMonthPeriod()
        val onlyCurrent = com.txttitle.sakuku.ui.components.FormatUtils.periodsForTransactions(emptyList())
        assertEquals(1, onlyCurrent.size)
        assertEquals(current.key, onlyCurrent[0].key)

        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.OCTOBER, 12, 10, 0, 0)
        }
        val oldTx = com.txttitle.sakuku.data.local.TransactionEntity(
            id = "tx-1",
            judul = "Kopi",
            nominal = 25_000L,
            tipe = "PENGELUARAN",
            kategori = "Makan & Minum",
            kantong = "Tunai",
            tanggalEpochMs = cal.timeInMillis,
        )
        val withOld = com.txttitle.sakuku.ui.components.FormatUtils.periodsForTransactions(listOf(oldTx))
        assertTrue(withOld.any { it.key == current.key })
        assertTrue(withOld.any { it.key == "2026-10" })
        assertTrue(withOld.any { it.key == "ALL" })
        assertFalse(withOld.any { it.key == "2026-11" })
        assertFalse(withOld.any { it.key == "2026-09" })
    }
}
