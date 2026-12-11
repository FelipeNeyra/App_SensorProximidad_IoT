# Explicación de los datos entre Arduino, sensores, actuadores y la aplicación

## Dos sentidos de comunicación

El diseño contempla dos flujos:

```text
Aplicación Android ── trama de control ──> Arduino
Aplicación Android <─ notificación BLE ─── Arduino / sensor
```

El primer flujo controla actuadores. El segundo permite mostrar lecturas del sensor.
Ambos usan BLE, pero cada uno tiene una característica y un propósito distinto.

## Componentes del circuito

El sketch usa un sensor ultrasónico HC-SR04 (TRIG en D7 y ECHO en D6), LEDs verde,
amarillo y rojo en D2, D3 y D4, y buzzer en D5. La distancia se calcula con el tiempo
del eco y se compara con los umbrales del circuito: zona segura sobre 20 cm,
precaución entre 8 y 20 cm y peligro a 7 cm o menos.

## Tramas que salen de la aplicación

`ControlProtocol.kt` evita enviar texto libre. La composición es:

```text
A5 | comando | valor | comando XOR valor
```

| Trama | Operación |
|---|---|
| `A5 10 01 11` | Encender circuito |
| `A5 10 02 12` | Apagar circuito |
| `A5 11 01 10` | Parpadear LEDs |
| `A5 11 02 13` | Emitir pitido |

`parseHexByte` valida el formato hexadecimal, `buildControlFrame` limita comandos y
valores permitidos y `calculateChecksum` calcula la firma XOR. `ControlSendFlow.kt`
impide enviar sin conexión o comenzar otro envío mientras el anterior está pendiente.

`AndroidBleIoT.sendBytes` escribe el `ByteArray` en la característica
`19b10001-e8f2-537e-4f6c-d104768a1214`. `onCharacteristicWrite` confirma el transporte;
la respuesta física se observa en LEDs, buzzer y Monitor Serie.

## Procesamiento en Arduino

En `Sensor_Proximidad_Comentado.ino`, `written()` detecta la escritura, `valueLength()`
verifica cuatro bytes y `readValue()` copia la trama. `comprobarTrama()` valida longitud,
cabecera `A5`, XOR y combinaciones permitidas. Solo después `procesarTrama()` ejecuta
encendido, apagado, parpadeo o pitido. Una trama inválida no acciona el circuito.

Al desconectarse el teléfono, el sketch apaga los actuadores. Esta decisión evita que una
pérdida de comunicación deje una salida física en estado indefinido.

## Lecturas hacia la aplicación

El lado Android incorpora el UUID
`19b10002-e8f2-537e-4f6c-d104768a1214`, la suscripción a notificaciones GATT,
`onDataReceived` y el análisis de tramas entrantes. La app descarta una lectura con
longitud, cabecera o XOR incorrectos antes de actualizar la distancia mostrada.

La forma prevista es nuevamente una trama de cuatro bytes:

```text
A5 | tipo | valor | tipo XOR valor
```

Actualmente el sketch Arduino no declara esa característica, no habilita `BLENotify` ni
publica periódicamente la distancia. Por tanto, el receptor Kotlin está preparado, pero
la recepción física de extremo a extremo requiere completar la publicación desde
Arduino. No debe confundirse la preparación del receptor con una comunicación ya activa.

## Relación con TI3042

La composición demuestra control de actuadores, validación de datos, comunicación BLE y
separación entre interfaz, protocolo y adaptador. También conserva el alcance de la
spec: no almacena las lecturas del Arduino en Firestore ni implementa una evaluación
automática del estado del sensor.

## Métodos de `bluetooth` y `parking`

En `bluetooth/BleConnectionFlow.kt`, `normalizeServiceUuid` normaliza el UUID,
`canStartBleScan` comprueba permisos, Bluetooth y formato, `scanDeadline` limita la
búsqueda y `addUniqueDevice` evita duplicar direcciones. `reduceScanState` convierte los
eventos del scanner en estados representables por Compose.

`AndroidBleScanner.startScan` crea el filtro por UUID y recibe dispositivos; su callback
emite `DeviceReported` y detiene el proceso al expirar el minuto. `stopScan` cancela el
callback y el temporizador.

En `ControlProtocol.kt`, `parseHexByte` valida entradas, `buildControlFrame` compone la
trama, `operationFor` identifica la operación, `frameToHex` genera la vista previa y
`parseIncomingSensorFrame` valida las lecturas recibidas. `ControlSendFlow.kt` usa
`canSend` y `reduceSendState` para impedir envíos sin conexión, inválidos o simultáneos.

`BleIoT.kt` implementa `connect`, descubrimiento GATT, `sendBytes`, confirmación de
escritura, notificaciones y `close`. El canal BLE es el único que envía instrucciones a
los actuadores Arduino.

El paquete `parking` tiene otra responsabilidad. `ParkingRepository` define operaciones
suspendidas para guardar registros, cambios bruscos, alertas y consultar historiales.
`FirebaseParkingRepository.saveParkingRecord` categoriza la distancia, crea un
`ParkingRecord` y lo guarda en `Aparcamiento`; si el estado es advertencia o peligro,
llama a `saveAlertRecord`. `saveSuddenChangeRecord` guarda distancia inicial, final,
variación y tiempo en `Cambio_Brusco`, y genera una alerta.

`ParkingRecord.toMap`, `SuddenChangeRecord.toMap` y `AlertRecord.toMap` preparan los
objetos para Firestore. `generate*DocumentId` genera identificadores por usuario y
timestamp; `categorizeDistanceState` devuelve `PELIGRO`, `ADVERTENCIA` o `SEGURO`.

Estos métodos no envían datos a los actuadores. Persisten datos obtenidos desde la
interfaz; la orden física continúa siendo la trama BLE de cuatro bytes.
