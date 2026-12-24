package com.txttitle.sakuku

import com.txttitle.sakuku.data.parser.NotificationParser
import com.txttitle.sakuku.data.parser.ReceiptTextParser
import com.txttitle.sakuku.data.parser.VoiceTextParser
import com.txttitle.sakuku.data.repository.SakuKuRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParserUnitTest {

    @Test
    fun voiceParser_parsesExampleAndSlang() {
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
    }

    @Test
    fun receiptParser_parsesIndonesianReceipt() {
        val ocr = """
            INDOMARET SUDIRMAN
            Jl. Sudirman No 10
            Roti Tawar 1 x 18000 18.000
            Susu UHT 2 x 12000 24.000
            TOTAL BAYAR Rp 42.000
            BAYAR GOPAY Rp 42.000
        """.trimIndent()
        val parsed = ReceiptTextParser.parse(ocr, "Tunai")
        assertEquals("INDOMARET SUDIRMAN", parsed.judul)
        assertEquals(42_000L, parsed.nominal)
        assertEquals("PENGELUARAN", parsed.tipe)
        assertEquals("GoPay", parsed.kantong)
    }

    @Test
    fun notificationParser_detectsPaymentAndIgnoresOtpPromo() {
        val allowed = setOf("com.bca", "com.gojek.app")
        val now = 1_765_000_000_000L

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
}
