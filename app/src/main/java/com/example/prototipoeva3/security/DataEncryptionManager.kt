package com.example.prototipoeva3.security

import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Servicio de encriptación simétrica AES-256 para datos sensibles del usuario (Normas ISO 27001 / ISO 27400).
 * Encripta información confidencial (teléfonos, correos de contacto, credenciales) antes de almacenarla.
 */
object DataEncryptionManager {
    private const val ALGORITHM = "AES"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128
    const val ENCRYPTION_PREFIX = "ENC:"

    // Clave Maestra AES-256 derivada con SHA-256 (32 bytes)
    private const val MASTER_SEED = "EVA3_IoT_User_Security_MasterKey_ISO27001_v1.0"

    private val secretKeySpec: SecretKeySpec by lazy {
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest(MASTER_SEED.toByteArray(Charsets.UTF_8))
        SecretKeySpec(keyBytes, ALGORITHM)
    }

    /**
     * Encripta una cadena de texto plano con AES-256-GCM y devuelve la representación Base64.
     */
    fun encrypt(plainText: String): String {
        if (plainText.isEmpty() || isEncrypted(plainText)) return plainText

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)

            ENCRYPTION_PREFIX + encodeBase64(combined)
        } catch (_: Exception) {
            plainText
        }
    }

    /**
     * Desencripta una cadena cifrada con prefijo "ENC:". Si no está cifrada, la devuelve sin modificar.
     */
    fun decrypt(encryptedText: String): String {
        if (!isEncrypted(encryptedText)) return encryptedText

        return try {
            val base64Data = encryptedText.removePrefix(ENCRYPTION_PREFIX)
            val combined = decodeBase64(base64Data)

            val ivSize = 12
            if (combined.size <= ivSize) return encryptedText

            val iv = ByteArray(ivSize)
            val cipherBytes = ByteArray(combined.size - ivSize)
            System.arraycopy(combined, 0, iv, 0, ivSize)
            System.arraycopy(combined, ivSize, cipherBytes, 0, cipherBytes.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, gcmSpec)

            val decryptedBytes = cipher.doFinal(cipherBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (_: Exception) {
            encryptedText
        }
    }

    /** Comprueba si una cadena de texto está encriptada con el prefijo "ENC:". */
    fun isEncrypted(text: String): Boolean = text.startsWith(ENCRYPTION_PREFIX)

    private fun encodeBase64(bytes: ByteArray): String {
        return try {
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        } catch (_: Throwable) {
            java.util.Base64.getEncoder().encodeToString(bytes)
        }
    }

    private fun decodeBase64(input: String): ByteArray {
        return try {
            android.util.Base64.decode(input, android.util.Base64.NO_WRAP)
        } catch (_: Throwable) {
            java.util.Base64.getDecoder().decode(input)
        }
    }
}
