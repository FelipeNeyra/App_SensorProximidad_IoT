package com.example.prototipoeva3.storage

import kotlinx.serialization.Serializable

/** Esquema tipado persistible; la cola concreta se implementará en la Fase 3. */
@Serializable
data class PendingDataStoreModel(
    val records: List<PendingRecord> = emptyList(),
    val encryptedArduinoAddress: String? = null,
)
