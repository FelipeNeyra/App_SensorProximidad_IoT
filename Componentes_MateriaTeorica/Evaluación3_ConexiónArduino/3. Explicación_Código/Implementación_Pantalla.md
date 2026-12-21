# Implementación de la pantalla `ValuesScreen.kt`

## 1. Papel de la pantalla

`ValuesScreen` es la pantalla donde se visualiza la distancia, se buscan dispositivos
BLE, se selecciona el Arduino, se establece GATT y se envían órdenes a sus actuadores.
También conserva la funcionalidad previa de simulación, seguimiento y almacenamiento de
registros de aparcamiento.

La pantalla no implementa directamente Bluetooth. Recibe dos dependencias por parámetro:

```kotlin
bleScanner: BleScanner
bleIoT: BleIoT
```

Esto permite sustituir los adaptadores reales por dobles en las pruebas y mantiene la
interfaz separada de la API Android.

## 2. Creación desde `MainActivity.kt`

En `MainActivity`, dentro del contenido Compose, se crean una sola vez los adaptadores:

```kotlin
val bleScanner = remember { AndroidBleScanner(this) }
val bleIoT = remember { AndroidBleIoT(this) }
```

Cuando la navegación llega a `AppScreen.VALUES`, se invoca `ValuesScreen` con `onBack`,
`bleScanner` y `bleIoT`. `MainActivity` no compone tramas ni llama directamente a
`BluetoothGatt`: coordina autenticación, permisos, navegación e inyección de las
implementaciones Bluetooth.

## 3. Estados iniciales

La pantalla conserva estados Compose para el UUID, búsqueda, dispositivo seleccionado,
estado GATT, estado del envío, comando/valor hexadecimal, distancia, seguimiento,
autoguardado, ubicación y nota. Solo `BleGattState.Ready` habilita los campos de control
y el botón de envío.

## 4. Inicio y finalización del escaneo

El botón de búsqueda llama a `bleScanner.startScan(serviceUuid)`. `AndroidBleScanner`
comprueba permisos y Bluetooth, normaliza el UUID, crea un `ScanFilter` por servicio y
emite eventos. `reduceScanState` transforma esos eventos en estados de Compose:

```text
Started → Scanning → DeviceFound
SearchCompleted → DeviceFound o NoResults
SearchExpired → Expired
```

`addUniqueDevice` evita repetir direcciones. Al abandonar la pantalla, `DisposableEffect`
ejecuta `bleScanner.stopScan()` y `bleIoT.close()`.

## 5. Selección y conexión GATT

Al seleccionar un `FoundBleDevice`, la pantalla llama:

```kotlin
bleIoT.connect(device.address, bleListener)
```

`AndroidBleIoT.connect` valida permiso, Bluetooth y dirección, y luego inicia `connectGatt`.
Sus callbacks avanzan por conexión, descubrimiento de servicios y búsqueda de las
características de escritura y notificación. El listener de `ValuesScreen` recibe
`onStateChanged`, actualiza `gattState` y sincroniza `sendState` mediante
`reduceSendState`. `onError` produce un mensaje de fallo.

## 6. Composición de órdenes

La pantalla valida las entradas con `buildControlFrameFromHex` y genera una vista previa
con `frameToHex`. `operationForHex` identifica la operación. Los botones predefinidos
usan el mismo flujo:

```text
10 / 01 → encender
10 / 02 → apagar
11 / 01 → parpadear LEDs
11 / 02 → buzzer
```

`buildControlFrame` compone `A5 | comando | valor | XOR`. Si hay un error,
`ControlSendFlow` genera `InvalidFrame` y no se llama al adaptador BLE.

## 7. Envío y respuesta

`sendFrameAction` llama a `canSend` con conexión, validación y estado ocupado. Si resulta
`Allowed`, registra `SendStarted` e invoca `bleIoT.sendBytes(frame)`.

`AndroidBleIoT.sendBytes` verifica GATT listo, característica disponible, trama no vacía
y ausencia de otro envío. Cuando Android ejecuta `onCharacteristicWrite`, el listener
envía `SendSucceeded` o `SendFailed`; el éxito se muestra únicamente después de la
confirmación BLE.

## 8. Recepción de lecturas

`BleIoTListener.onDataReceived` recibe un `ByteArray` desde la característica notificable.
`ValuesScreen` llama a `parseIncomingSensorFrame`; si el tamaño, cabecera y XOR son
correctos, actualiza `distance` y limita el valor a 0–100 cm.

El receptor Android está preparado, pero el sketch actual debe publicar la característica
`19b10002...` y notificar la distancia para completar el flujo físico Arduino → Android.

## 9. Visualización y `parking`

La distancia activa los indicadores visuales: hasta 33 cm rojo, hasta 66 cm amarillo y
por encima verde. Estos umbrales de interfaz son independientes de los umbrales físicos
del Arduino.

`ValuesScreen` recibe un `ParkingRepository`, por defecto `FirebaseParkingRepository`.
Al terminar el slider, `saveParkingRecord` puede guardar distancia, ubicación y nota.
Si la distancia cae al menos 20 cm en menos de un segundo, llama a
`saveSuddenChangeRecord`. El repositorio categoriza el estado, guarda en Firestore y
puede generar `AlertRecord`.

Estos métodos almacenan datos de Android/Firestore; no envían órdenes a los actuadores.
Las órdenes físicas solo salen mediante `ControlProtocol` y `BleIoT`.

## 10. Flujo completo

```text
MainActivity crea adaptadores
→ ValuesScreen inicia escaneo
→ selección del Arduino
→ connect → discoverServices → Ready
→ ControlProtocol compone trama
→ ControlSendFlow autoriza
→ BleIoT.sendBytes → callback de escritura
→ Arduino valida y acciona LEDs/buzzer
```

En sentido inverso: `Arduino notifica lectura → AndroidBleIoT → onDataReceived →
parseIncomingSensorFrame → distance → opcionalmente ParkingRepository`.
