package com.example.prototipoeva3.storage

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

/** Serializer interno para Typed DataStore, sin exponer archivos al usuario. */
object PendingDataStoreSerializer : Serializer<PendingDataStoreModel> {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val defaultValue: PendingDataStoreModel = PendingDataStoreModel()

    override suspend fun readFrom(input: InputStream): PendingDataStoreModel =
        json.decodeFromString(input.readBytes().decodeToString())

    override suspend fun writeTo(t: PendingDataStoreModel, output: OutputStream) {
        output.write(json.encodeToString(t).encodeToByteArray())
    }
}
