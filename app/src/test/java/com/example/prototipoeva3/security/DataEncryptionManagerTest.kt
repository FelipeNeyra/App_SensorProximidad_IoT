package com.example.prototipoeva3.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataEncryptionManagerTest {
    @Test
    fun encryptsStringWithPrefix() {
        val plainText = "+56912345678"
        val encrypted = DataEncryptionManager.encrypt(plainText)

        assertTrue(DataEncryptionManager.isEncrypted(encrypted))
        assertTrue(encrypted.startsWith(DataEncryptionManager.ENCRYPTION_PREFIX))
        assertNotEquals(plainText, encrypted)
    }

    @Test
    fun decryptsEncryptedStringBackToOriginal() {
        val original = "usuario.seguridad@eva3.cl"
        val encrypted = DataEncryptionManager.encrypt(original)
        val decrypted = DataEncryptionManager.decrypt(encrypted)

        assertEquals(original, decrypted)
    }

    @Test
    fun handlesUnencryptedFallbackGracefully() {
        val plainText = "texto_sin_encriptar@ejemplo.cl"
        assertFalse(DataEncryptionManager.isEncrypted(plainText))
        assertEquals(plainText, DataEncryptionManager.decrypt(plainText))
    }

    @Test
    fun handlesEmptyOrAlreadyEncryptedStrings() {
        assertEquals("", DataEncryptionManager.encrypt(""))
        val encrypted = DataEncryptionManager.encrypt("dato_sensible")
        val reEncrypted = DataEncryptionManager.encrypt(encrypted)
        assertEquals(encrypted, reEncrypted)
    }

    @Test
    fun doesNotExposeCiphertextFailureAsPlaintext() {
        assertEquals("", DataEncryptionManager.decrypt("ENC:not-valid-ciphertext"))
    }
}
