package com.example.prototipoeva3.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.dataStoreFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

private const val PENDING_DATASTORE_FILE = "pending_sensor_data.json"

interface PendingRecordStore {
    val records: Flow<List<PendingRecord>>

    suspend fun enqueue(record: PendingRecord): Boolean
    suspend fun remove(id: String)
    suspend fun markSynchronized(id: String)
    suspend fun snapshot(): List<PendingRecord>
}

class PendingDataStore(
    context: Context,
) : PendingRecordStore {
    private val store: DataStore<PendingDataStoreModel> = DataStoreFactory.create(
        serializer = PendingDataStoreSerializer,
        produceFile = { context.applicationContext.dataStoreFile(PENDING_DATASTORE_FILE) },
    )

    override val records: Flow<List<PendingRecord>> = store.data.map { it.records }

    override suspend fun enqueue(record: PendingRecord): Boolean {
        var inserted = false
        store.updateData { current ->
            if (current.records.any { it.id == record.id }) {
                current
            } else {
                inserted = true
                current.copy(records = current.records + record.copy(synchronized = false))
            }
        }
        return inserted
    }

    override suspend fun remove(id: String) {
        store.updateData { current ->
            current.copy(records = current.records.filterNot { it.id == id })
        }
    }

    override suspend fun markSynchronized(id: String) {
        store.updateData { current ->
            current.copy(
                records = current.records.map { record ->
                    if (record.id == id) record.copy(synchronized = true) else record
                },
            )
        }
    }

    override suspend fun snapshot(): List<PendingRecord> = records.first()

    suspend fun saveEncryptedArduinoAddress(value: String) {
        store.updateData { it.copy(encryptedArduinoAddress = value) }
    }

    suspend fun readEncryptedArduinoAddress(): String? = store.data.first().encryptedArduinoAddress
}
