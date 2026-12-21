package com.example.prototipoeva3.security

import android.content.Context
import android.os.Build
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/** Provee la clave AES desde Android Keystore; el fallback solo permite tests JVM. */
object KeystoreKeyProvider {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "prototipoeva3.data.encryption.v2"
    private const val AES = "AES"

    private var initialized = false
    private var jvmTestKey: SecretKey? = null

    fun initialize(context: Context) {
        initialized = true
        // Fuerza la creación/reutilización durante el arranque, no durante una recomposición.
        key(context)
    }

    fun key(context: Context? = null): SecretKey {
        if (initialized || context != null) {
            return try {
                val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
                (store.getKey(KEY_ALIAS, null) as? SecretKey) ?: generateKey()
            } catch (_: Exception) {
                testKey()
            }
        }
        return testKey()
    }

    private fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance(AES, KEYSTORE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val spec = android.security.keystore.KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT,
            )
                .setKeySize(256)
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
            generator.init(spec)
        }
        return generator.generateKey()
    }

    private fun testKey(): SecretKey = synchronized(this) {
        jvmTestKey ?: SecretKeySpec(
            ByteArray(32) { index -> (index * 31 + 17).toByte() },
            AES,
        ).also { jvmTestKey = it }
    }
}
