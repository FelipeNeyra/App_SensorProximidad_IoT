package com.example.prototipoeva3.storage

import com.example.prototipoeva3.parking.categorizeDistanceState

data class DistanceSample(
    val distanceCm: Int,
    val capturedAtMs: Long,
)

data class SuddenChangeDetection(
    val initialDistanceCm: Int,
    val finalDistanceCm: Int,
    val variationCm: Int,
    val timeDeltaMs: Long,
)

/** Creates a deterministic ID for a sample so retries cannot duplicate it. */
fun createStableRecordId(source: String, capturedAtMs: Long, sequence: Int): String =
    "sensor_${source.trim().ifBlank { "arduino" }}_${capturedAtMs}_$sequence"

/** Reuses the parking thresholds without depending on Compose or Android. */
fun evaluateDistanceState(distanceCm: Int): String =
    categorizeDistanceState(distanceCm.toFloat())

fun detectSuddenChange(
    previous: DistanceSample,
    current: DistanceSample,
    minimumVariationCm: Int = 20,
    maximumTimeDeltaMs: Long = 1_000L,
): SuddenChangeDetection? {
    val variation = previous.distanceCm - current.distanceCm
    val timeDelta = current.capturedAtMs - previous.capturedAtMs
    return if (variation >= minimumVariationCm && timeDelta in 1..maximumTimeDeltaMs) {
        SuddenChangeDetection(
            initialDistanceCm = previous.distanceCm,
            finalDistanceCm = current.distanceCm,
            variationCm = variation,
            timeDeltaMs = timeDelta,
        )
    } else {
        null
    }
}

fun mapDistanceSequenceToPendingRecords(
    source: String,
    distancesCm: List<Int>,
    capturedAtMs: Long,
): List<PendingRecord> = distancesCm.mapIndexed { index, distance ->
    PendingRecord(
        id = createStableRecordId(source, capturedAtMs, index),
        recordType = "APARCAMIENTO",
        distanceCm = distance.coerceAtLeast(0),
        capturedAtMs = capturedAtMs + index,
    )
}

fun isDuplicatePendingId(existingIds: Set<String>, id: String): Boolean = id in existingIds
