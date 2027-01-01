package org.clairsante.app

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** A backup file: a marker, a random salt and start value, then the records locked with the password. */
object Backup {
    const val MINIMUM_PASSWORD = 8
    private val marker = "CLSB1".toByteArray()

    fun lock(content: String, password: String): ByteArray {
        require(password.length >= MINIMUM_PASSWORD)
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        return marker + salt + iv + cipher(Cipher.ENCRYPT_MODE, password, salt, iv).doFinal(content.toByteArray())
    }

    /** Fails for a wrong password, another kind of file or a changed one. */
    fun open(file: ByteArray, password: String): String {
        require(file.size > marker.size + 28 && file.copyOf(marker.size).contentEquals(marker)) { "Not a backup" }
        val salt = file.copyOfRange(marker.size, marker.size + 16)
        val iv = file.copyOfRange(marker.size + 16, marker.size + 28)
        val locked = file.copyOfRange(marker.size + 28, file.size)
        return String(cipher(Cipher.DECRYPT_MODE, password, salt, iv).doFinal(locked))
    }

    private fun cipher(mode: Int, password: String, salt: ByteArray, iv: ByteArray): Cipher {
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(password.toCharArray(), salt, 210_000, 256)).encoded
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        }
    }
}
