package com.example.prototipoeva3.bluetooth

// ============================================================================
// PROTOCOLO DE TRAMAS BLE PROTEGIDO Y ACK (RUBRICA 3.1.1.1 Y 3.1.2.5 - CONFIRMACIÓN ACK)
// ============================================================================
// Formato Seguro de 5 Bytes: [0xA5] [Comando] [Valor] [Secuencia Dinámica] [Checksum Protegido]
// Formato ACK de Confirmación de Arduino: [0xA5] [0x06 (ACK)] [Comando Ejecutado] [Estado: 0x00=OK / 0xFF=Error] [Checksum ACK]

const val CONTROL_FRAME_HEADER = 0xA5
const val CONTROL_ACK_HEADER = 0x06 // Identificador de trama de confirmación ACK
const val CONTROL_COMMAND_POWER = 0x10
const val CONTROL_COMMAND_EFFECT = 0x11
const val CONTROL_VALUE_FIRST = 0x01
const val CONTROL_VALUE_SECOND = 0x02
const val CONTROL_FRAME_SIZE = 4
const val CONTROL_SECURE_FRAME_SIZE = 5
const val CONTROL_PAIRING_KEY = 0x2A // Clave secreta de emparejamiento con Arduino (42)
const val CONTROL_WRITE_CHARACTERISTIC_UUID = ARDUINO_COMMAND_CHARACTERISTIC_UUID

/** Operaciones remotas soportadas en el circuito Arduino. */
enum class ControlOperation {
    PowerOn,    // 0x10 0x01 (Encender circuito)
    PowerOff,   // 0x10 0x02 (Apagar circuito)
    BlinkLeds,  // 0x11 0x01 (Parpadear LEDs)
    Buzzer,     // 0x11 0x02 (Emitir pitido)
}

enum class ControlProtocolError {
    InvalidByteRange,
    UnsupportedCommand,
    UnsupportedValue,
    InvalidHexFormat,
}

data class ControlAckResult(
    val command: Int,
    val isSuccess: Boolean,
)

class ControlProtocolException(
    val error: ControlProtocolError,
) : IllegalArgumentException(error.name)

/** 1. Verifica si el comando ingresado está definido en el protocolo. */
fun isSupportedCommand(command: Int): Boolean = command == CONTROL_COMMAND_POWER ||
    command == CONTROL_COMMAND_EFFECT

/** 2. Verifica si la combinación de comando y valor es válida. */
fun isSupportedValue(command: Int, value: Int): Boolean = when (command) {
    CONTROL_COMMAND_POWER,
    CONTROL_COMMAND_EFFECT -> value == CONTROL_VALUE_FIRST || value == CONTROL_VALUE_SECOND
    else -> false
}

/** 3. Calcula el Checksum estándar utilizando XOR entre comando y valor. */
fun calculateChecksum(command: Int, value: Int): Int = (command xor value) and 0xFF

/** 4. Calcula la firma de seguridad dinámica (Checksum seguro con Clave de Emparejamiento y Secuencia Anti-Repetición). */
fun calculateSecureChecksum(
    command: Int,
    value: Int,
    sequence: Int,
    pairingKey: Int = CONTROL_PAIRING_KEY,
): Int = (command xor value xor sequence xor pairingKey) and 0xFF

/** 5. Mapea la combinación de comando y valor a la operación correspondiente. */
fun operationFor(command: Int, value: Int): ControlOperation? = when {
    command == CONTROL_COMMAND_POWER && value == CONTROL_VALUE_FIRST -> ControlOperation.PowerOn
    command == CONTROL_COMMAND_POWER && value == CONTROL_VALUE_SECOND -> ControlOperation.PowerOff
    command == CONTROL_COMMAND_EFFECT && value == CONTROL_VALUE_FIRST -> ControlOperation.BlinkLeds
    command == CONTROL_COMMAND_EFFECT && value == CONTROL_VALUE_SECOND -> ControlOperation.Buzzer
    else -> null
}

/** 6. Convierte cadenas en texto hexadecimal a valores numéricos entre 0x00 y 0xFF. */
fun parseHexByte(input: String): Result<Int> {
    val normalized = input.trim()
    if (normalized.isEmpty() || normalized.length > 2 ||
        normalized.any { it !in "0123456789abcdefABCDEF" }
    ) {
        return Result.failure(ControlProtocolException(ControlProtocolError.InvalidHexFormat))
    }

    val value = normalized.toIntOrNull(16)
        ?: return Result.failure(ControlProtocolException(ControlProtocolError.InvalidHexFormat))
    return if (value in 0..0xFF) {
        Result.success(value)
    } else {
        Result.failure(ControlProtocolException(ControlProtocolError.InvalidByteRange))
    }
}

/** 7. Construye la trama estándar de 4 bytes: (Cabecera A5, Comando, Valor, Checksum). */
fun buildControlFrame(command: Int, value: Int): Result<ByteArray> {
    if (command !in 0..0xFF || value !in 0..0xFF) {
        return Result.failure(ControlProtocolException(ControlProtocolError.InvalidByteRange))
    }
    if (!isSupportedCommand(command)) {
        return Result.failure(ControlProtocolException(ControlProtocolError.UnsupportedCommand))
    }
    if (!isSupportedValue(command, value)) {
        return Result.failure(ControlProtocolException(ControlProtocolError.UnsupportedValue))
    }

    return Result.success(
        byteArrayOf(
            CONTROL_FRAME_HEADER.toByte(),
            command.toByte(),
            value.toByte(),
            calculateChecksum(command, value).toByte(),
        ),
    )
}

/** 8. Construye la trama segura de 5 bytes con contador de secuencia anti-repetición y clave de emparejamiento. */
fun buildSecureControlFrame(
    command: Int,
    value: Int,
    sequenceNumber: Int,
    pairingKey: Int = CONTROL_PAIRING_KEY,
): Result<ByteArray> {
    if (command !in 0..0xFF || value !in 0..0xFF || sequenceNumber !in 0..0xFF) {
        return Result.failure(ControlProtocolException(ControlProtocolError.InvalidByteRange))
    }
    if (!isSupportedCommand(command)) {
        return Result.failure(ControlProtocolException(ControlProtocolError.UnsupportedCommand))
    }
    if (!isSupportedValue(command, value)) {
        return Result.failure(ControlProtocolException(ControlProtocolError.UnsupportedValue))
    }

    val checksum = calculateSecureChecksum(command, value, sequenceNumber, pairingKey)
    return Result.success(
        byteArrayOf(
            CONTROL_FRAME_HEADER.toByte(),
            command.toByte(),
            value.toByte(),
            sequenceNumber.toByte(),
            checksum.toByte(),
        ),
    )
}

/** 9. Parsea entradas hexadecimales de la UI y devuelve la trama armada en ByteArray. */
fun buildControlFrameFromHex(commandInput: String, valueInput: String): Result<ByteArray> {
    val command = parseHexByte(commandInput).getOrElse { return Result.failure(it) }
    val value = parseHexByte(valueInput).getOrElse { return Result.failure(it) }
    return buildControlFrame(command, value)
}

/** 10. Obtiene la operación correspondiente desde entradas hexadecimales de la UI. */
fun operationForHex(commandInput: String, valueInput: String): ControlOperation? {
    val command = parseHexByte(commandInput).getOrNull() ?: return null
    val value = parseHexByte(valueInput).getOrNull() ?: return null
    return operationFor(command, value)
}

/** 11. Formatea un arreglo de bytes a una cadena legible en hexadecimal (ej: "A5 10 01 2A 11"). */
fun frameToHex(frame: ByteArray): String = frame.joinToString(" ") {
    "%02X".format(it.toInt() and 0xFF)
}

/** 12. Procesa y valida las tramas entrantes del sensor notificadas desde el Arduino. */
fun parseIncomingSensorFrame(frame: ByteArray): Result<Int> {
    if (frame.size != CONTROL_FRAME_SIZE && frame.size != CONTROL_SECURE_FRAME_SIZE) {
        return Result.failure(IllegalArgumentException("Largo de trama no válido (${frame.size} bytes)."))
    }
    val header = frame[0].toInt() and 0xFF
    if (header != CONTROL_FRAME_HEADER) {
        return Result.failure(IllegalArgumentException("Cabecera no válida."))
    }
    val command = frame[1].toInt() and 0xFF
    val value = frame[2].toInt() and 0xFF

    if (frame.size == CONTROL_SECURE_FRAME_SIZE) {
        val sequence = frame[3].toInt() and 0xFF
        val checksum = frame[4].toInt() and 0xFF
        val expectedChecksum = calculateSecureChecksum(command, value, sequence)
        if (checksum != expectedChecksum) {
            return Result.failure(IllegalArgumentException("Firma de seguridad XOR o Clave de emparejamiento no coincide."))
        }
    } else {
        val checksum = frame[3].toInt() and 0xFF
        val expectedChecksum = calculateChecksum(command, value)
        if (checksum != expectedChecksum) {
            return Result.failure(IllegalArgumentException("Firma XOR no coincide."))
        }
    }
    return Result.success(value)
}

/** 13. Parsea una trama de confirmación ACK enviada desde el Arduino (Rúbrica 3.1.2.5). */
fun parseIncomingAckFrame(frame: ByteArray): Result<ControlAckResult> {
    if (frame.size < 4) {
        return Result.failure(IllegalArgumentException("Trama ACK incompleta."))
    }
    val header = frame[0].toInt() and 0xFF
    if (header != CONTROL_FRAME_HEADER) {
        return Result.failure(IllegalArgumentException("Cabecera ACK no válida."))
    }
    val ackCmd = frame[1].toInt() and 0xFF
    if (ackCmd != CONTROL_ACK_HEADER) {
        return Result.failure(IllegalArgumentException("No es una trama de confirmación ACK."))
    }
    val executedCommand = frame[2].toInt() and 0xFF
    val ackStatus = frame[3].toInt() and 0xFF
    val isSuccess = ackStatus == 0x00
    return Result.success(ControlAckResult(executedCommand, isSuccess))
}
