package com.example.prototipoeva3.storage

import kotlinx.serialization.Serializable

/** Registro de sensor que puede permanecer localmente antes de sincronizarse. */
@Serializable
data class PendingRecord(
    val id: String,
    val recordType: String,
    val distanceCm: Int,
    val initialDistanceCm: Int? = null,
    val finalDistanceCm: Int? = null,
    val variationCm: Int? = null,
    val timeDeltaMs: Long? = null,
    val sensorLocation: String = "Frontal",
    val note: String = "",
    val capturedAtMs: Long,
    val synchronized: Boolean = false,
)
