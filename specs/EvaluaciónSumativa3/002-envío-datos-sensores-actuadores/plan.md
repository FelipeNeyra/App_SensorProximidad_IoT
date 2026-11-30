# Plan — Envío de tramas de control a sensores y actuadores

## Contexto vinculante

La constitución vigente establece como objetivo el **Arduino UNO R4 WiFi**, la recepción
y el envío desde la pantalla de valores, la separación entre lógica e interfaz, y el
funcionamiento seguro con autenticación y permisos. Esta spec implementa únicamente el
camino **Android → Arduino**: construir, validar y escribir tramas BLE. La recepción de
datos desde Arduino, Firestore y la evaluación de lecturas quedan fuera de alcance.

El circuito objetivo del material es el sistema de proximidad con:

- HC-SR04: TRIG en D7 y ECHO en D6.
- LED verde, amarillo y rojo en D2, D3 y D4.
- Buzzer en D5.
- Servicio BLE: `19b10000-e8f2-537e-4f6c-d104768a1214`.
- Característica de escritura: `19b10001-e8f2-537e-4f6c-d104768a1214`.

## Protocolo adoptado para esta spec

La tabla del punto 8b de `Grupo_FelipeConiLeandro(EnviarAndroid).md` define las
operaciones del proyecto:

| Trama | Operación |
|---|---|
| `A5 10 00 01` | Encender el circuito |
| `A5 10 00 02` | Apagar el circuito |
| `A5 11 00 01` | Hacer parpadear los LEDs |
| `A5 11 00 02` | Emitir un pitido de un segundo |

La estructura será siempre de cuatro bytes:

```text
cabecera | comando | valor | firma
   A5    |    C    |   V   | C XOR V
```

El punto 8b es la fuente específica del proyecto frente a los comandos genéricos de la
caja negra de la materia. Si el docente proporciona una tabla distinta, se deberá
detener la implementación y actualizar esta spec antes de modificar el protocolo.

## Archivos a crear

### `app/src/main/java/com/example/prototipoeva3/bluetooth/ControlProtocol.kt`

Contendrá exclusivamente lógica pura para:

- Definir cabecera, comandos, valores y tamaños de trama.
- Calcular la firma `comando xor valor`.
- Validar comando, valor y combinación comando/valor.
- Construir una trama `ByteArray` de cuatro bytes.
- Interpretar texto hexadecimal de comando y valor.
- Convertir una trama a texto hexadecimal para mostrarla.
- Devolver errores tipados, sin acceder a Android, BLE, Compose, Firebase ni al DOM.

Cubre **RF-5** y **RF-6**, y permite verificar las operaciones de **RF-3**.

### `app/src/main/java/com/example/prototipoeva3/bluetooth/ControlSendFlow.kt`

Contendrá la máquina de estados pura del envío:

- Desconectado.
- Listo para enviar.
- Trama inválida.
- Enviando.
- Envío confirmado.
- Error de envío.

Impedirá aceptar una segunda operación durante un envío y seleccionará claves de mensajes
para la interfaz. Cubre **RF-1**, **RF-2**, **RF-3**, **RF-4** y **RF-6**.

### `app/src/main/java/com/example/prototipoeva3/bluetooth/BleIoT.kt`

Será el adaptador Android/GATT que:

- Reciba la dirección del dispositivo encontrado por `AndroidBleScanner`.
- Ejecute `connectGatt` con transporte LE.
- Informe estados de conexión.
- Ejecute `discoverServices` al conectarse.
- Localice el servicio y la característica de escritura definidos arriba.
- Exponga `sendBytes`/`sendFrame` solo cuando GATT y la característica estén listas.
- Use la API nueva de `writeCharacteristic` desde Android 13 y la API compatible en
  versiones anteriores.
- Informe el resultado mediante `onCharacteristicWrite`.
- Cierre GATT al desconectar, cancelar o destruir la pantalla.

El callback de escritura se tratará como confirmación de transporte BLE y se mostrará
como operación aceptada por el Arduino. No se afirmará recepción de sensores ni se
implementará un canal de respuesta, porque la spec excluye recepción desde Arduino.
Cubre **RF-1**, **RF-2**, **RF-3**, **RF-4** y **RNF-2**.

### `app/src/test/java/com/example/prototipoeva3/bluetooth/ControlProtocolTest.kt`

Pruebas unitarias de composición, firma, comandos, valores, formato hexadecimal y
rechazo de entradas inválidas. Cubre **RF-5** y **RF-6**.

### `app/src/test/java/com/example/prototipoeva3/bluetooth/ControlSendFlowTest.kt`

Pruebas unitarias de estados de conexión, envío en curso, bloqueo de segundo envío,
confirmación y error. Cubre **RF-1**, **RF-2**, **RF-3**, **RF-4** y **RF-6**.

## Archivos a modificar

### `app/src/main/java/com/example/prototipoeva3/bluetooth/AndroidBleScanner.kt`

- Mantener la búsqueda filtrada por UUID.
- Conservar `FoundBleDevice.address` como identificador para crear el GATT.
- Notificar explícitamente que encontrar un dispositivo no equivale aún a estar listo
  para escribir.

Cubre la precondición de conexión de **RF-1** y **RF-4**.

### `app/src/main/java/com/example/prototipoeva3/MainActivity.kt`

- Crear una instancia compartida de `BleIoT` junto al scanner existente.
- Inyectarla en `ValuesScreen`.
- Conservar el bloqueo por permisos y el flujo `Login → Configuration → Values`.
- No mover composición de tramas ni callbacks GATT a la actividad.

Cubre **RF-1**, **RF-4** y **RF-6**.

### `app/src/main/java/com/example/prototipoeva3/ui/screens/ValuesScreen.kt`

Agregar, separado del simulador y del repositorio `/parking`:

- Estado visible de Arduino no encontrado, encontrado, conectando, conectado/listo,
  desconectado y error.
- Acción para seleccionar un dispositivo encontrado y conectarse mediante GATT.
- Panel de control con campos hexadecimales de comando y valor, o selección equivalente
  de las cuatro operaciones definidas.
- Vista previa de la trama completa.
- Validación antes de llamar a BLE.
- Botón deshabilitado si no hay conexión lista, la trama es inválida o hay un envío en
  curso.
- Mensaje breve durante el envío.
- Mensaje de la función confirmada después de `onCharacteristicWrite`.
- Mensaje de error sin cerrar la aplicación.
- Cierre de `BleIoT` en `DisposableEffect`.

Cubre **RF-1**, **RF-2**, **RF-3**, **RF-4**, **RF-5**, **RF-6**, **RNF-1**, **RNF-2** y
**RNF-3** por mantener separada la lógica de Firestore.

### `app/src/main/res/values/strings.xml`

Agregar textos en español para:

- Arduino no conectado, conectando y listo.
- Campo de comando y valor hexadecimal.
- Trama inválida y motivo de rechazo.
- Envío en curso.
- Envío confirmado y operación ejecutada.
- Error de conexión o escritura.
- Segundo envío bloqueado mientras el primero está en curso.

Cubre **RF-1**, **RF-2**, **RF-3**, **RF-4**, **RF-6** y **RNF-1**.

### `Componentes_MateriaTeorica/Evaluación3_ConexiónArduino/Materia Evaluativa/Sensor_Proximidad_Comentado.ino`

Adaptar el sketch del circuito para:

- Mantener el servicio y la característica BLE indicados por el material.
- Recibir cuatro bytes en la característica de escritura.
- Ejecutar validación en el orden: largo, cabecera, firma, comando y valor.
- Aceptar únicamente las cuatro combinaciones de la tabla 8b.
- Encender/apagar el sistema, parpadear LEDs o activar el buzzer según la trama.
- Informar por Monitor Serie la aceptación o el motivo del rechazo.
- Apagar actuadores ante desconexión para conservar el comportamiento seguro existente.

Cubre la ejecución física de **RF-3**, la validación de **RF-5** y la seguridad operativa
de **RF-6**. No añadirá una característica de respuesta, porque la recepción Android está
fuera de alcance.

### Archivos que no deben modificarse

No se modificarán `firestore.rules`, `ParkingRepository.kt`, las colecciones Firestore,
ni la lógica de evaluación de distancia. Esta spec no almacena tramas y mantiene las
reglas de seguridad para usuarios autenticados conforme a **RNF-3**.

## Funciones puras de lógica requeridas

Las firmas pueden ajustarse durante la implementación, pero deberán existir equivalentes
a las siguientes:

- `isSupportedCommand(command: Int): Boolean` — reconoce `0x10` y `0x11` (**RF-5**).
- `isSupportedValue(command: Int, value: Int): Boolean` — valida las combinaciones
  `0x10/0x01`, `0x10/0x02`, `0x11/0x01` y `0x11/0x02` (**RF-5**, **RF-6**).
- `calculateChecksum(command: Int, value: Int): Int` — calcula `command xor value`
  (**RF-5**).
- `buildControlFrame(command: Int, value: Int): Result<ByteArray>` — compone los cuatro
  bytes o devuelve un error (**RF-5**, **RF-6**).
- `parseHexByte(input: String): Result<Int>` — acepta un byte hexadecimal entre `00` y
  `FF`, rechazando texto, rango y formato inválidos (**RF-5**, **RF-6**).
- `frameToHex(frame: ByteArray): String` — representa la trama para la interfaz (**RF-2**).
- `canSend(connectionState, frameValidation, sending): SendValidation` — bloquea envíos
  sin conexión, con trama inválida o mientras exista otro envío (**RF-1**, **RF-4**).
- `reduceSendState(state, event): SendState` — produce estados deterministas de envío y
  claves de mensajes sin tocar Android (**RF-2**, **RF-3**, **RF-4**).
- `operationFor(command: Int, value: Int): ControlOperation?` — traduce la combinación a
  la función física que se informará al usuario (**RF-3**).

Las funciones puras no tendrán acceso a `BluetoothGatt`, `Context`, Compose, Firestore,
credenciales ni relojes globales.

## Interacción y funcionamiento con la interfaz

1. El usuario inicia sesión y supera el flujo de permisos existente (**RF-1**, **RF-6**).
2. Entra a `ValuesScreen` mediante la navegación vigente (**RF-6**).
3. La pantalla conserva el resultado de búsqueda de la spec 001 y permite seleccionar el
   Arduino encontrado (**RF-1**).
4. El usuario pulsa “Conectar Arduino”; la app ejecuta GATT y muestra conexión,
   descubrimiento y estado listo (**RF-1**, **RF-2**).
5. Mientras no exista estado listo, los campos y el botón de envío permanecen bloqueados
   (**RF-1**).
6. El usuario introduce comando y valor hexadecimal. La app valida y muestra la trama
   completa antes de enviarla (**RF-5**, **RF-6**).
7. Si la combinación es inválida, se muestra el motivo y no se escribe ningún byte
   (**RF-5**, **RF-6**).
8. Al pulsar enviar, la app cambia a `Sending`, deshabilita el botón y muestra un mensaje
   corto de progreso (**RF-2**, **RF-4**).
9. `BleIoT` escribe los cuatro bytes en la característica `19b10001...`.
10. `onCharacteristicWrite` cambia el estado a confirmado y muestra la operación
    correspondiente: encender, apagar, parpadear LEDs o emitir pitido (**RF-3**).
11. Si falla la conexión o escritura, se muestra el error y se habilita un nuevo intento
    solo cuando sea seguro (**RF-2**, **RF-4**).
12. Al volver a configuración, salir de la pantalla o destruir la composición, se cierra
    el GATT y no quedan callbacks activos (**RF-1**, **RF-6**, **RNF-2**).

## Decisiones técnicas y alternativas descartadas

### Protocolo de cuatro bytes del punto 8b

**Decisión:** usar `A5 | comando | valor | comando xor valor`, con las cuatro operaciones
definidas para el proyecto. Esto coincide con el material de tramas, la función
`comprobarTrama()` descrita y la tabla específica del circuito.

**Alternativas descartadas:**

- Enviar solo `1` o `0`: descartado porque corresponde al sketch anterior y no permite
  identificar las cuatro operaciones del circuito.
- Enviar texto ASCII o JSON: descartado porque no corresponde a la trama fija de cuatro
  bytes del material.
- Aceptar cualquier valor de `00` a `FF`: descartado porque RF-5 y RF-6 exigen validar
  las combinaciones permitidas.

### Escritura GATT nativa sin dependencias nuevas

**Decisión:** usar `BluetoothGatt`, `BluetoothGattCallback` y las APIs de escritura
nativas, manteniendo `minSdk 24` y la bifurcación para Android 13.

**Alternativas descartadas:**

- Librerías BLE externas: descartadas por la constitución, la spec y la restricción de
  no agregar dependencias.
- Bluetooth clásico/`BluetoothSocket`: descartado porque el UNO R4 WiFi usa BLE/GATT.
- Escribir inmediatamente después de `connectGatt`: descartado porque la materia exige
  esperar `onServicesDiscovered`.

### Confirmación del envío

**Decisión:** considerar `onCharacteristicWrite` como confirmación de transporte BLE y
mostrar la operación asociada. El Arduino también informará por Monitor Serie y ejecutará
la función después de validar la trama.

**Alternativa descartada:** agregar una característica de respuesta o notificación,
porque implicaría recepción de datos desde Arduino, expresamente fuera de alcance.

### Control de eficiencia

**Decisión:** no enviar periódicamente; solo escribir tras una acción explícita del
usuario, cerrar GATT al salir y no mantener escaneo paralelo durante la conexión.

**Alternativa descartada:** reintentos automáticos o escritura continua, porque aumentarían
consumo, podrían duplicar funciones y contradicen **RNF-2**.

### Separación de `/parking`

**Decisión:** mantener `ControlProtocol`, `ControlSendFlow` y `BleIoT` fuera del paquete
`parking`; `ValuesScreen` solo coordinará estados y eventos.

**Alternativa descartada:** reutilizar `ParkingRepository` para enviar tramas, porque
mezclaría BLE con Firestore y violaría **RNF-3**.

## Estrategia de tests próximos

### Tests unitarios del protocolo

En `ControlProtocolTest.kt` se comprobará:

- Cabecera `A5` y longitud exacta de cuatro bytes (**RF-5**).
- Firma XOR para las cuatro operaciones (**RF-5**).
- Tramas esperadas para encender, apagar, parpadear y buzzer (**RF-3**, **RF-5**).
- Rechazo de comandos no soportados (**RF-6**).
- Rechazo de valores y combinaciones no permitidas (**RF-5**, **RF-6**).
- Rechazo de texto no hexadecimal, vacío, negativo o mayor que `FF` (**RF-6**).
- Formato hexadecimal visible (**RF-2**).

### Tests unitarios del estado de envío

En `ControlSendFlowTest.kt` se comprobará:

- Un envío sin conexión produce `NotConnected` y no puede comenzar (**RF-1**).
- Un envío válido pasa a `Sending` (**RF-2**).
- Un segundo envío durante `Sending` se rechaza (**RF-4**).
- Éxito produce mensaje de operación realizada (**RF-3**).
- Error vuelve a un estado recuperable con mensaje (**RF-2**, **RF-4**).
- Trama inválida nunca produce un evento de escritura (**RF-5**, **RF-6**).

### Tests del adaptador BLE

Con dobles o fakes se verificará:

- No escribir antes de descubrir servicio y característica (**RF-1**).
- Uso del UUID correcto de servicio y característica (**RF-1**).
- Uso de la API adecuada por versión Android (**RNF-2**).
- Propagación de `onCharacteristicWrite`, error y desconexión (**RF-2**, **RF-3**).
- Cierre de GATT ante cancelación y destrucción (**RF-1**, **RNF-2**).

### Tests de interfaz y navegación

Cuando exista infraestructura Compose/UI se comprobará:

- Campos y botón bloqueados sin conexión (**RF-1**).
- Mensajes en español de progreso, éxito, invalidez y error (**RF-2**, **RF-3**, **RF-6**,
  **RNF-1**).
- Botón bloqueado durante envío (**RF-4**).
- Navegación de ida y vuelta sin perder el estado de permisos (**RF-1**, **RF-6**).
- Separación visual del panel BLE respecto del simulador y Firestore (**RNF-3**).

### Validación con Arduino

Con el UNO R4 WiFi conectado y el sketch actualizado se comprobarán las cuatro tramas,
el Monitor Serie, el comportamiento de LEDs/buzzer y el rechazo de tramas inválidas.
La evidencia deberá incluir que no se envía una trama sin conexión y que un segundo
envío queda bloqueado mientras el anterior está en proceso.

## Puerta de calidad

No se considerará terminada la spec mientras existan tests rojos o fallas de compilación.
Se deberá ejecutar la suite unitaria y la compilación debug antes de la validación física.
La validación física deberá comprobar `enviarBytes()` y `comprobarTrama()` con el Arduino
real, sin ampliar el alcance a recepción de lecturas o almacenamiento Firestore.
