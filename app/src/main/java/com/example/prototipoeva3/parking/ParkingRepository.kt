package com.example.prototipoeva3.parking

import com.example.prototipoeva3.auth.FirebaseAuthRepository
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import com.example.prototipoeva3.storage.PendingRecord

interface ParkingRepository {
    suspend fun saveParkingRecord(
        distanceCm: Float,
        ubicacionModo: String,
        nota: String,
    ): Result<ParkingRecord>

    suspend fun saveSuddenChangeRecord(
        initialDistanceCm: Float,
        finalDistanceCm: Float,
        timeDeltaMs: Long,
        ubicacionModo: String,
        nota: String,
    ): Result<SuddenChangeRecord>

    suspend fun saveAlertRecord(
        referenceDocumentId: String,
        referenceCollection: String,
        securityUserEmail: String,
        customMessage: String = DEFAULT_ALERT_MESSAGE,
        documentId: String? = null,
    ): Result<AlertRecord>

    suspend fun getRecentAlerts(): Result<List<AlertRecord>>

    suspend fun getRecentParkingRecords(): Result<List<ParkingRecord>>

    suspend fun saveSecurityLink(securityEmail: String, securityPhone: String): Result<Unit>

    suspend fun savePendingRecord(record: PendingRecord): Result<Unit>
}

class FirebaseParkingRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) : ParkingRepository {

    override suspend fun saveParkingRecord(
        distanceCm: Float,
        ubicacionModo: String,
        nota: String,
    ): Result<ParkingRecord> {
        return try {
            val user = auth.currentUser
            val userId = user?.uid ?: "anonimo"
            val userEmail = user?.email ?: "no_email"
            val currentTimestamp = Timestamp.now()
            val timestampMs = currentTimestamp.toDate().time
            val documentId = generateParkingDocumentId(userId, timestampMs)
            val estado = categorizeDistanceState(distanceCm)

            val record = ParkingRecord(
                id = documentId,
                userId = userId,
                userEmail = userEmail,
                distancia = distanceCm.toInt(),
                estado = estado,
                ubicacionModo = ubicacionModo,
                nota = nota.trim(),
                timestamp = currentTimestamp,
            )

            firestore.collection("Aparcamiento")
                .document(documentId)
                .set(record.toMap())
                .await()

            if (estado == "ADVERTENCIA" || estado == "PELIGRO") {
                val securityEmail = FirebaseAuthRepository.linkedSecurityUserEmail ?: "no_vinculado"
                saveAlertRecord(
                    referenceDocumentId = documentId,
                    referenceCollection = "Aparcamiento",
                    securityUserEmail = securityEmail,
                    customMessage = "Alerta de proximidad [$estado]: Distancia ${distanceCm.toInt()} cm en modo $ubicacionModo",
                )
            }

            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveSuddenChangeRecord(
        initialDistanceCm: Float,
        finalDistanceCm: Float,
        timeDeltaMs: Long,
        ubicacionModo: String,
        nota: String,
    ): Result<SuddenChangeRecord> {
        return try {
            val user = auth.currentUser
            val userId = user?.uid ?: "anonimo"
            val userEmail = user?.email ?: "no_email"
            val currentTimestamp = Timestamp.now()
            val timestampMs = currentTimestamp.toDate().time
            val documentId = generateSuddenChangeDocumentId(userId, timestampMs)
            val estado = categorizeDistanceState(finalDistanceCm)
            val variationCm = (initialDistanceCm - finalDistanceCm).coerceAtLeast(0f).toInt()

            val record = SuddenChangeRecord(
                id = documentId,
                userId = userId,
                userEmail = userEmail,
                distanciaInicial = initialDistanceCm.toInt(),
                distanciaFinal = finalDistanceCm.toInt(),
                variacionDistancia = variationCm,
                tiempoMs = timeDeltaMs,
                estado = estado,
                ubicacionModo = ubicacionModo,
                nota = nota.trim(),
                timestamp = currentTimestamp,
            )

            firestore.collection("Cambio_Brusco")
                .document(documentId)
                .set(record.toMap())
                .await()

            val securityEmail = FirebaseAuthRepository.linkedSecurityUserEmail ?: "no_vinculado"
            saveAlertRecord(
                referenceDocumentId = documentId,
                referenceCollection = "Cambio_Brusco",
                securityUserEmail = securityEmail,
                customMessage = "¡CAMBIO BRUSCO DETECTADO! Variación de $variationCm cm en $timeDeltaMs ms.",
            )

            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveAlertRecord(
        referenceDocumentId: String,
        referenceCollection: String,
        securityUserEmail: String,
        customMessage: String,
        documentId: String?,
    ): Result<AlertRecord> {
        return try {
            val user = auth.currentUser
            val userId = user?.uid ?: "anonimo"
            val currentTimestamp = Timestamp.now()
            val timestampMs = currentTimestamp.toDate().time
            val alertDocumentId = generateAlertDocumentId(userId, timestampMs, documentId)

            val alert = AlertRecord(
                id = alertDocumentId,
                userId = userId,
                securityUserEmail = securityUserEmail,
                referenceDocumentId = referenceDocumentId,
                referenceCollection = referenceCollection,
                estado = "ADVERTENCIA",
                mensaje = customMessage,
                timestamp = currentTimestamp,
            )

            firestore.collection("Alerta")
                .document(alertDocumentId)
                .set(alert.toMap())
                .await()

            Result.success(alert)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun savePendingRecord(record: PendingRecord): Result<Unit> {
        return try {
            val user = auth.currentUser
            val userId = user?.uid ?: "anonimo"
            val userEmail = user?.email ?: "no_email"
            val timestamp = Timestamp(java.util.Date(record.capturedAtMs))
            val state = categorizeDistanceState(record.distanceCm.toFloat())

            if (record.recordType == "CAMBIO_BRUSCO" &&
                record.initialDistanceCm != null &&
                record.finalDistanceCm != null &&
                record.variationCm != null &&
                record.timeDeltaMs != null
            ) {
                val suddenRecord = SuddenChangeRecord(
                    id = generateSuddenChangeDocumentId(userId, record.capturedAtMs, record.id),
                    userId = userId,
                    userEmail = userEmail,
                    distanciaInicial = record.initialDistanceCm,
                    distanciaFinal = record.finalDistanceCm,
                    variacionDistancia = record.variationCm,
                    tiempoMs = record.timeDeltaMs,
                    estado = state,
                    ubicacionModo = record.sensorLocation,
                    nota = record.note.trim(),
                    timestamp = timestamp,
                )
                firestore.collection("Cambio_Brusco")
                    .document(suddenRecord.id)
                    .set(suddenRecord.toMap())
                    .await()
                val alertResult = saveAlertRecord(
                    referenceDocumentId = suddenRecord.id,
                    referenceCollection = "Cambio_Brusco",
                    securityUserEmail = FirebaseAuthRepository.linkedSecurityUserEmail ?: "no_vinculado",
                    customMessage = "¡CAMBIO BRUSCO DETECTADO! Variación de ${record.variationCm} cm en ${record.timeDeltaMs} ms.",
                    documentId = "${record.id}_alerta",
                )
                alertResult.map { Unit }.getOrThrow()
            } else {
                val parkingRecord = ParkingRecord(
                    id = generateParkingDocumentId(userId, record.capturedAtMs, record.id),
                    userId = userId,
                    userEmail = userEmail,
                    distancia = record.distanceCm,
                    estado = state,
                    ubicacionModo = record.sensorLocation,
                    nota = record.note.trim(),
                    timestamp = timestamp,
                )
                firestore.collection("Aparcamiento")
                    .document(parkingRecord.id)
                    .set(parkingRecord.toMap())
                    .await()

                if (state == "ADVERTENCIA" || state == "PELIGRO") {
                    val alertResult = saveAlertRecord(
                        referenceDocumentId = parkingRecord.id,
                        referenceCollection = "Aparcamiento",
                        securityUserEmail = FirebaseAuthRepository.linkedSecurityUserEmail ?: "no_vinculado",
                        customMessage = "Alerta de proximidad [$state]: Distancia ${record.distanceCm} cm en modo ${record.sensorLocation}",
                        documentId = "${record.id}_alerta",
                    )
                    alertResult.getOrThrow()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getRecentAlerts(): Result<List<AlertRecord>> {
        return try {
            val snapshot = firestore.collection("Alerta")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(15)
                .get()
                .await()

            val alerts = snapshot.documents.mapNotNull { doc ->
                val id = doc.getString("id") ?: doc.id
                val userId = doc.getString("userId") ?: ""
                val securityUserEmail = doc.getString("securityUserEmail") ?: ""
                val referenceDocumentId = doc.getString("referenceDocumentId") ?: ""
                val referenceCollection = doc.getString("referenceCollection") ?: ""
                val estado = doc.getString("estado") ?: ""
                val mensaje = doc.getString("mensaje") ?: ""
                val timestamp = doc.getTimestamp("timestamp") ?: Timestamp.now()
                AlertRecord(id, userId, securityUserEmail, referenceDocumentId, referenceCollection, estado, mensaje, timestamp)
            }
            Result.success(alerts)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getRecentParkingRecords(): Result<List<ParkingRecord>> {
        return try {
            val snapshot = firestore.collection("Aparcamiento")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(15)
                .get()
                .await()

            val records = snapshot.documents.mapNotNull { doc ->
                val id = doc.getString("id") ?: doc.id
                val userId = doc.getString("userId") ?: ""
                val userEmail = doc.getString("userEmail") ?: ""
                val distancia = doc.getLong("distancia")?.toInt() ?: 0
                val estado = doc.getString("estado") ?: ""
                val ubicacionModo = doc.getString("ubicacionModo") ?: ""
                val nota = doc.getString("nota") ?: ""
                val timestamp = doc.getTimestamp("timestamp") ?: Timestamp.now()
                ParkingRecord(id, userId, userEmail, distancia, estado, ubicacionModo, nota, timestamp)
            }
            Result.success(records)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveSecurityLink(securityEmail: String, securityPhone: String): Result<Unit> {
        return try {
            val user = auth.currentUser
            val userId = user?.uid ?: "anonimo"
            val driverEmail = user?.email ?: "no_email"
            val data = mapOf(
                "driverEmail" to driverEmail,
                "securityUserEmail" to securityEmail.trim(),
                "securityUserPhone" to securityPhone.trim(),
                "timestamp" to Timestamp.now()
            )
            firestore.collection("Configuracion")
                .document(userId)
                .set(data)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
