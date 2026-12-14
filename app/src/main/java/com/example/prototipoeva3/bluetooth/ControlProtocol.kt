package com.example.prototipoeva3.bluetooth

// ============================================================================
// PROTOCOLO DE TRAMAS BLE (EVALUACIÓN 4 - COMUNICACIÓN ARDUINO <> ANDROID)
// ============================================================================
// Formato fijo de 4 Bytes: [0xA5] [Comando/Tipo] [Valor/Distancia] [Checksum XOR]

const val CONTROL_FRAME_HEADER = 0xA5
const val CONTROL_COMMAND_POWER = 0x10
const val CONTROL_COMMAND_EFFECT = 0x11
const val CONTROL_VALUE_FIRST = 0x01
const val CONTROL_VALUE_SECOND = 0x02
const val CONTROL_FRAME_SIZE = 4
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

/** 3. Calcula la firma de integridad (Checksum) utilizando XOR entre comando y valor. */
fun calculateChecksum(command: Int, value: Int): Int = (command xor value) and 0xFF

/** 4. Mapea la combinación de comando y valor a la operación correspondiente. */
fun operationFor(command: Int, value: Int): ControlOperation? = when {
    command == CONTROL_COMMAND_POWER && value == CONTROL_VALUE_FIRST -> ControlOperation.PowerOn
    command == CONTROL_COMMAND_POWER && value == CONTROL_VALUE_SECOND -> ControlOperation.PowerOff
    command == CONTROL_COMMAND_EFFECT && value == CONTROL_VALUE_FIRST -> ControlOperation.BlinkLeds
    command == CONTROL_COMMAND_EFFECT && value == CONTROL_VALUE_SECOND -> ControlOperation.Buzzer
    else -> null
}

/** 5. Convierte cadenas en texto hexadecimal a valores numéricos entre 0x00 y 0xFF. */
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

/** 6. Construye la trama de 4 bytes formateada para enviar al Arduino: (Cabecera A5, Comando, Valor, Checksum). */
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

/** 7. Parsea entradas hexadecimales de la UI y devuelve la trama armada en ByteArray. */
fun buildControlFrameFromHex(commandInput: String, valueInput: String): Result<ByteArray> {
    val command = parseHexByte(commandInput).getOrElse { return Result.failure(it) }
    val value = parseHexByte(valueInput).getOrElse { return Result.failure(it) }
    return buildControlFrame(command, value)
}

/** 8. Obtiene la operación correspondiente desde entradas hexadecimales de la UI. */
fun operationForHex(commandInput: String, valueInput: String): ControlOperation? {
    val command = parseHexByte(commandInput).getOrNull() ?: return null
    val value = parseHexByte(valueInput).getOrNull() ?: return null
    return operationFor(command, value)
}

/** 9. Formatea un arreglo de bytes a una cadena legible en hexadecimal (ej: "A5 10 01 11"). */
fun frameToHex(frame: ByteArray): String = frame.joinToString(" ") {
    "%02X".format(it.toInt() and 0xFF)
}

/** 10. Procesa y valida las tramas entrantes del sensor notificadas desde el Arduino. */
fun parseIncomingSensorFrame(frame: ByteArray): Result<Int> {
    if (frame.size != CONTROL_FRAME_SIZE) {
        return Result.failure(IllegalArgumentException("La trama debe tener exactamente $CONTROL_FRAME_SIZE bytes."))
    }
    val header = frame[0].toInt() and 0xFF
    if (header != CONTROL_FRAME_HEADER) {
        return Result.failure(IllegalArgumentException("Cabecera no válida."))
    }
    val command = frame[1].toInt() and 0xFF
    val value = frame[2].toInt() and 0xFF
    val checksum = frame[3].toInt() and 0xFF
    val expectedChecksum = calculateChecksum(command, value)
    if (checksum != expectedChecksum) {
        return Result.failure(IllegalArgumentException("Firma XOR no coincide."))
    }
    return Result.success(value)
}
