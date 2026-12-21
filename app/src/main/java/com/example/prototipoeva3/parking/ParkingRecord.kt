package com.example.prototipoeva3.parking

import com.google.firebase.Timestamp

data class ParkingRecord(
    val id: String,
    val userId: String,
    val userEmail: String,
    val distancia: Int,
    val estado: String,
    val ubicacionModo: String,
    val nota: String,
    val timestamp: Timestamp,
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "userId" to userId,
            "userEmail" to userEmail,
            "distancia" to distancia,
            "estado" to estado,
            "ubicacionModo" to ubicacionModo,
            "nota" to nota,
            "timestamp" to timestamp,
        )
    }
}

fun generateParkingDocumentId(userId: String, timestampMs: Long, stableId: String? = null): String {
    if (!stableId.isNullOrBlank()) return stableId
    val cleanUserId = userId.ifBlank { "anonimo" }
        .replace(Regex("[^a-zA-Z0-9_]"), "_")
    return "aparcamiento_${cleanUserId}_$timestampMs"
}

fun categorizeDistanceState(distanceCm: Float): String {
    return when {
        distanceCm <= 10f -> "PELIGRO"
        distanceCm <= 50f -> "ADVERTENCIA"
        else -> "SEGURO"
    }
}
