package com.example.prototipoeva3.storage

import com.example.prototipoeva3.parking.AlertRecord
import com.example.prototipoeva3.parking.ParkingRecord
import com.example.prototipoeva3.parking.ParkingRepository
import com.example.prototipoeva3.parking.SuddenChangeRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class PendingSyncCoordinatorTest {
    @Test
    fun successfulRecordIsRemovedAfterRepositoryConfirms() = runBlocking {
        val store = FakePendingStore(
            listOf(PendingRecord("id-1", "APARCAMIENTO", 20, capturedAtMs = 100L)),
        )
        val repository = FakeParkingRepository()

        val result = PendingSyncCoordinator(store, repository).synchronize()

        assertEquals(1, result.synchronizedCount)
        assertEquals(0, store.snapshot().size)
        assertEquals(listOf("id-1"), repository.savedIds)
    }

    @Test
    fun failedRecordRemainsForALaterRetry() = runBlocking {
        val store = FakePendingStore(
            listOf(PendingRecord("id-2", "APARCAMIENTO", 20, capturedAtMs = 200L)),
        )
        val repository = FakeParkingRepository(fail = true)

        val result = PendingSyncCoordinator(store, repository).synchronize()

        assertEquals(0, result.synchronizedCount)
        assertEquals("id-2", result.failedId)
        assertNotNull(store.snapshot().singleOrNull { it.id == "id-2" })
    }

    private class FakePendingStore(initial: List<PendingRecord>) : PendingRecordStore {
        private val state = MutableStateFlow(initial)
        override val records: Flow<List<PendingRecord>> = state

        override suspend fun enqueue(record: PendingRecord): Boolean {
            if (state.value.any { it.id == record.id }) return false
            state.value = state.value + record
            return true
        }

        override suspend fun remove(id: String) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun markSynchronized(id: String) = Unit
        override suspend fun snapshot(): List<PendingRecord> = state.value
    }

    private class FakeParkingRepository(
        private val fail: Boolean = false,
    ) : ParkingRepository {
        val savedIds = mutableListOf<String>()

        override suspend fun savePendingRecord(record: PendingRecord): Result<Unit> {
            if (fail) return Result.failure(IllegalStateException("sin red"))
            savedIds += record.id
            return Result.success(Unit)
        }

        override suspend fun saveParkingRecord(distanceCm: Float, ubicacionModo: String, nota: String) =
            Result.failure<ParkingRecord>(UnsupportedOperationException())

        override suspend fun saveSuddenChangeRecord(
            initialDistanceCm: Float,
            finalDistanceCm: Float,
            timeDeltaMs: Long,
            ubicacionModo: String,
            nota: String,
        ) = Result.failure<SuddenChangeRecord>(UnsupportedOperationException())

        override suspend fun saveAlertRecord(
            referenceDocumentId: String,
            referenceCollection: String,
            securityUserEmail: String,
            customMessage: String,
            documentId: String?,
        ) = Result.failure<AlertRecord>(UnsupportedOperationException())

        override suspend fun getRecentAlerts() = Result.success(emptyList<AlertRecord>())
        override suspend fun getRecentParkingRecords() = Result.success(emptyList<ParkingRecord>())
        override suspend fun saveSecurityLink(securityEmail: String, securityPhone: String) = Result.success(Unit)
    }
}
