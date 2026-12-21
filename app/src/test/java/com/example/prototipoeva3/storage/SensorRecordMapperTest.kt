package com.example.prototipoeva3.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorRecordMapperTest {
    @Test
    fun createsStableIdsAndMapsAllDistancesInOrder() {
        val records = mapDistanceSequenceToPendingRecords("arduino", listOf(30, 20, 10, 5), 1000L)

        assertEquals(4, records.size)
        assertEquals(listOf(30, 20, 10, 5), records.map { it.distanceCm })
        assertEquals(records.map { it.id }.toSet().size, records.size)
        assertEquals(records[0].id, createStableRecordId("arduino", 1000L, 0))
    }

    @Test
    fun evaluatesExistingParkingStates() {
        assertEquals("PELIGRO", evaluateDistanceState(10))
        assertEquals("ADVERTENCIA", evaluateDistanceState(50))
        assertEquals("SEGURO", evaluateDistanceState(51))
    }

    @Test
    fun detectsOnlyRapidDropsOfAtLeastTwentyCentimeters() {
        val previous = DistanceSample(60, 1_000L)
        val current = DistanceSample(35, 1_500L)

        assertNotNull(detectSuddenChange(previous, current))
        assertNull(detectSuddenChange(previous, DistanceSample(35, 2_100L)))
        assertNull(detectSuddenChange(previous, DistanceSample(45, 1_500L)))
    }

    @Test
    fun detectsDuplicatePendingIds() {
        assertTrue(isDuplicatePendingId(setOf("sensor_arduino_1000_0"), "sensor_arduino_1000_0"))
    }

    @Test
    fun preservesTypedDataStoreModelFields() {
        val original = PendingRecord(
            id = "id-1",
            recordType = "APARCAMIENTO",
            distanceCm = 42,
            capturedAtMs = 1234L,
        )

        val model = PendingDataStoreModel(listOf(original))

        assertEquals(original, model.records.single())
    }
}
