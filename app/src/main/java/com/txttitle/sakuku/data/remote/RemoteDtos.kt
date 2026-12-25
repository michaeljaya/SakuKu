package com.txttitle.sakuku.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteProfileDto(
    val id: String,
    @SerialName("display_name") val displayName: String = "",
    val username: String? = null,
    @SerialName("avatar_path") val avatarPath: String? = null,
    @SerialName("default_kantong") val defaultKantong: String = "Tunai",
    @SerialName("batas_pengeluaran") val batasPengeluaran: Long = 0L,
    @SerialName("dark_mode") val darkMode: Boolean = false,
    @SerialName("hide_balance") val hideBalance: Boolean = false,
    @SerialName("notif_reader_enabled") val notifReaderEnabled: Boolean = false,
)

@Serializable
data class AuthUsernameRequest(
    val action: String, // "signup"
    val username: String,
    val password: String,
    @SerialName("display_name") val displayName: String = "",
)

@Serializable
data class AuthUsernameResponse(
    val ok: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val email: String? = null,
    @SerialName("recovery_stored") val recoveryStored: Boolean = false,
)

@Serializable
data class RemoteTransactionDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val judul: String,
    val nominal: Long,
    val tipe: String,
    val kategori: String,
    val kantong: String,
    val tanggal: String,
    val catatan: String? = null,
    @SerialName("is_prioritas") val isPrioritas: Boolean = false,
    val source: String = "MANUAL",
    @SerialName("receipt_path") val receiptPath: String? = null,
    @SerialName("notification_hash") val notificationHash: String? = null,
)

@Serializable
data class RemoteTransactionItemDto(
    val id: String,
    @SerialName("transaction_id") val transactionId: String,
    @SerialName("user_id") val userId: String,
    val nama: String,
    val qty: Double = 1.0,
    val harga: Long = 0L,
    val subtotal: Long = 0L,
)

@Serializable
data class ParseReceiptRequest(
    @SerialName("image_base64") val imageBase64: String = "",
    @SerialName("mime_type") val mimeType: String = "image/jpeg",
    @SerialName("ocr_text") val ocrText: String = "",
    @SerialName("default_kantong") val defaultKantong: String = "Tunai",
)

@Serializable
data class ParsedReceiptItemDto(
    val nama: String = "Item",
    val qty: Double = 1.0,
    val harga: Long = 0L,
    val subtotal: Long = 0L,
)

@Serializable
data class ParsedReceiptDto(
    val judul: String = "Struk Belanja",
    val nominal: Long = 0L,
    val tipe: String = "PENGELUARAN",
    val kategori: String = "Lainnya",
    val kantong: String = "Tunai",
    @SerialName("tanggal_iso") val tanggalIso: String? = null,
    val catatan: String = "",
    @SerialName("is_prioritas") val isPrioritas: Boolean = false,
    val items: List<ParsedReceiptItemDto> = emptyList(),
)

@Serializable
data class ParseReceiptResponse(
    val mode: String = "fallback",
    val warning: String? = null,
    val receipt: ParsedReceiptDto? = null,
)

@Serializable
data class ParseVoiceRequest(
    val transcript: String,
    @SerialName("default_kantong") val defaultKantong: String = "Tunai",
)

@Serializable
data class ParsedVoiceTxDto(
    val judul: String = "Transaksi Suara",
    val nominal: Long = 0L,
    val tipe: String = "PENGELUARAN",
    val kategori: String = "Lainnya",
    val kantong: String = "Tunai",
    val catatan: String = "",
    @SerialName("is_prioritas") val isPrioritas: Boolean = false,
)

@Serializable
data class ParseVoiceResponse(
    val mode: String = "fallback",
    val warning: String? = null,
    val transactions: List<ParsedVoiceTxDto> = emptyList(),
)
