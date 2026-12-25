package com.txttitle.sakuku.data.security

import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtils {
    private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val GROUP_COUNT = 3
    private const val GROUP_LEN = 4

    fun generateRecoveryCode(random: SecureRandom = SecureRandom()): String {
        val sb = StringBuilder("SKK")
        repeat(GROUP_COUNT) {
            sb.append('-')
            repeat(GROUP_LEN) {
                sb.append(RECOVERY_ALPHABET[random.nextInt(RECOVERY_ALPHABET.length)])
            }
        }
        return sb.toString()
    }

    fun normalizeRecoveryCode(raw: String): String =
        raw.uppercase().filter { it.isLetterOrDigit() }

    fun isValidRecoveryCodeFormat(raw: String): Boolean {
        val clean = normalizeRecoveryCode(raw)
        return clean.length == 15 && clean.startsWith("SKK")
    }

    fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                append(((b.toInt() ushr 4) and 0xF).toString(16))
                append((b.toInt() and 0xF).toString(16))
            }
        }
    }

    fun validateNewPassword(newPassword: String, confirmPassword: String): String? = when {
        newPassword.length !in 6..72 -> "Password baru harus 6 sampai 72 karakter."
        newPassword != confirmPassword -> "Konfirmasi password baru tidak sama."
        else -> null
    }
}
