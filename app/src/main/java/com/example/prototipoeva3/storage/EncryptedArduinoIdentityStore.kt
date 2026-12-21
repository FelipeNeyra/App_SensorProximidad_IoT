package com.example.prototipoeva3.storage

import com.example.prototipoeva3.security.DataEncryptionManager

/** Encapsula la identidad persistida del Arduino para que no quede en texto visible. */
class EncryptedArduinoIdentityStore(
    private val dataStore: PendingDataStore,
) {
    suspend fun saveAddress(address: String) {
        dataStore.saveEncryptedArduinoAddress(DataEncryptionManager.encrypt(address.trim()))
    }

    suspend fun loadAddress(): String? {
        return dataStore.readEncryptedArduinoAddress()
            ?.let(DataEncryptionManager::decrypt)
            ?.takeIf { it.isNotBlank() }
    }
}
