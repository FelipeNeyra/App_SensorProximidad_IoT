package com.example.prototipoeva3.storage

import com.example.prototipoeva3.parking.ParkingRepository

data class PendingSyncResult(
    val synchronizedCount: Int,
    val remainingCount: Int,
    val failedId: String? = null,
)

class PendingSyncCoordinator(
    private val dataStore: PendingRecordStore,
    private val parkingRepository: ParkingRepository,
) {
    suspend fun synchronize(): PendingSyncResult {
        val pending = dataStore.snapshot().filterNot { it.synchronized }
        var synchronizedCount = 0
        var failedId: String? = null

        for (record in pending) {
            val result = parkingRepository.savePendingRecord(record)
            if (result.isSuccess) {
                dataStore.remove(record.id)
                synchronizedCount++
            } else {
                failedId = record.id
                break
            }
        }

        return PendingSyncResult(
            synchronizedCount = synchronizedCount,
            remainingCount = dataStore.snapshot().count { !it.synchronized },
            failedId = failedId,
        )
    }
}
