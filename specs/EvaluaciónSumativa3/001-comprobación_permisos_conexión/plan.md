# Plan — Comprobación de permisos y búsqueda BLE de Arduino

## Contexto vinculante

Este plan se basa en la constitución vigente y en la spec activa. El Arduino objetivo es
**Arduino UNO R4 WiFi**, que anuncia un servicio BLE y una característica GATT. En esta
spec se comprobarán permisos y se ejecutará la búsqueda BLE por UUID; la conexión GATT
efectiva y el envío/recepción de datos quedan fuera de alcance, tal como indica la spec.

La búsqueda debe ser explícita, iniciada con consentimiento del usuario, finalizar como
máximo al minuto y no impedir que la aplicación continúe funcionando cuando no exista un
Arduino o cuando el usuario deniegue permisos.

UUID definidos por el material de la asignatura:

- Servicio Arduino: `19b10000-e8f2-537e-4f6c-d104768a1214`.
- Característica de comando: `19b10001-e8f2-537e-4f6c-d104768a1214`.

## Archivos a crear

### `app/src/main/java/com/example/prototipoeva3/bluetooth/BleConnectionFlow.kt`

Contendrá la lógica pura e independiente de Android para:

- Representar los estados de búsqueda: inactivo, buscando, dispositivo encontrado,
  sin resultados, permisos faltantes, Bluetooth no disponible y búsqueda cancelada o
  expirada.
- Validar y normalizar el UUID ingresado por el usuario.
- Determinar si una búsqueda puede comenzar según permisos, UUID y disponibilidad BLE.
- Calcular la expiración de la búsqueda a partir de un reloj inyectado.
- Incorporar resultados sin duplicar dispositivos por dirección.
- Convertir el resultado técnico en un estado visible para la interfaz.

Esta lógica no accederá a `Context`, `BluetoothAdapter`, Compose, Firebase ni a la vista.
Cubre principalmente **RF-4**, **RF-5** y **RF-6**, y permite probar los estados de
**RF-1** y **RF-3** sin Android.

### `app/src/main/java/com/example/prototipoeva3/bluetooth/AndroidBleScanner.kt`

Adaptador Android responsable de:

- Comprobar si el dispositivo posee BLE y si el adaptador está habilitado.
- Crear el `ScanFilter` con el UUID de servicio proporcionado.
- Ejecutar `BluetoothLeScanner.startScan`/`stopScan` mediante la API disponible.
- Traducir `ScanCallback` a eventos consumibles por la lógica pura y la interfaz.
- Detener siempre el escaneo cuando expire el minuto, al cancelar o al abandonar la
  pantalla.

El método público de inicio será el equivalente de `scanner.StartScan` exigido por la
spec. No abrirá pantallas, no solicitará permisos por sí mismo y no realizará conexión
GATT. Cubre **RF-4** y la comprobación operativa de **RF-5**.

### `app/src/test/java/com/example/prototipoeva3/bluetooth/BleConnectionFlowTest.kt`

Pruebas unitarias de las funciones puras y de las transiciones de estado. Cubre
**RF-4**, **RF-5** y **RF-6**.

## Archivos a modificar

### `app/src/main/AndroidManifest.xml`

- Mantener los permisos BLE necesarios para el modelo UNO R4 WiFi:
  `BLUETOOTH_SCAN` y `BLUETOOTH_CONNECT` en API 31+.
- Mantener los permisos heredados de Bluetooth y ubicación solo en los rangos de API
  donde correspondan.
- Declarar `NEARBY_WIFI_DEVICES` con `neverForLocation`, conforme a la decisión de la
  spec, sin confundirlo con los permisos BLE.

Cubre **RF-2** y sirve de base para **RF-1**.

### `app/src/main/java/com/example/prototipoeva3/MainActivity.kt`

- Conservar el flujo existente de solicitud, reintento y bloqueo de permisos.
- Asegurar que los mensajes y la evaluación de permisos indiquen Bluetooth BLE además
  de Wi-Fi cuando corresponda.
- Mantener `PermissionBlockedScreen` como puerta de entrada mientras falte un permiso,
  sin cerrar la aplicación.
- Pasar a `ValuesScreen` el adaptador BLE y los permisos/estado necesarios, sin mover
  lógica de escaneo a la actividad.
- Mantener el estado de navegación `CONFIGURATION -> VALUES -> CONFIGURATION`.

Cubre **RF-1**, **RF-2**, **RF-3** y **RF-6**.

### `app/src/main/java/com/example/prototipoeva3/ui/screens/ValuesScreen.kt`

- Añadir un bloque visible para ingresar el UUID del servicio Arduino.
- Mostrar el UUID normalizado o un mensaje de formato inválido en español.
- Añadir una acción explícita para comenzar la búsqueda.
- Mostrar estado de permisos, Bluetooth apagado/no disponible, búsqueda activa,
  dispositivos encontrados, búsqueda expirada y ausencia de resultados.
- Mostrar de forma inequívoca que en esta spec el dispositivo fue encontrado, pero que
  la conexión GATT efectiva no se valida todavía.
- Cancelar la búsqueda y liberar recursos en `DisposableEffect`/`onDispose`.
- Mantener el contenido existente de simulación y Firestore sin conectarlo al escaneo,
  porque RF-5 solo incorpora la entrada UUID y la búsqueda.

Cubre **RF-4**, **RF-5**, **RF-6**, además de **RNF-1** y **RNF-2**.

### `app/src/main/res/values/strings.xml`

Agregar todos los textos visibles necesarios, en español:

- Solicitud y denegación de permisos BLE.
- Bluetooth no disponible o desactivado.
- Etiqueta, ayuda y error del UUID.
- Inicio, progreso, expiración y cancelación de búsqueda.
- Arduino encontrado, no encontrado y conexión GATT aún no comprobada.

Cubre **RF-1**, **RF-3**, **RF-4**, **RF-5**, además de **RNF-1** y **RNF-2**.

### `app/src/main/java/com/example/prototipoeva3/ui/screens/PermissionBlockedScreen.kt`

Modificar únicamente la presentación para que el bloqueo explique qué permiso BLE fue
denegado, por qué es necesario para encontrar el Arduino y qué acción puede realizar el
usuario. Se conservarán el reintento recuperable y el acceso a ajustes para denegación
permanente.

Cubre **RF-1** y **RF-3**.

### Archivos de reglas y persistencia Firestore

No se modificarán `firestore.rules`, `ParkingRepository.kt` ni las colecciones existentes.
Esta spec no almacena resultados de escaneo y la seguridad de Firestore debe permanecer
restringida a usuarios autenticados, conforme a **RNF-3** y al fuera de alcance de la
spec.

## Funciones puras de lógica requeridas

Las firmas definitivas podrán ajustarse durante la implementación, pero deberán cubrir
como mínimo:

- `normalizeServiceUuid(input: String): Result<String>`: valida formato UUID y elimina
  espacios superfluos.
- `canStartBleScan(permissionState, bluetoothAvailable, uuid): ScanValidation`:
  determina por qué una búsqueda puede o no comenzar.
- `scanDeadline(startMillis: Long, durationMillis: Long = 60_000L): Long`:
  calcula el límite de un minuto de **RF-4**.
- `hasScanExpired(nowMillis: Long, deadlineMillis: Long): Boolean`:
  permite probar el límite sin `System.currentTimeMillis()`.
- `addUniqueDevice(devices, device): List<FoundBleDevice>`:
  conserva un único resultado por dirección BLE.
- `reduceScanState(state, event): BleScanState`:
  transforma inicio, resultado, expiración, cancelación, error y permisos en estados
  renderizables por Compose.
- `visibleConnectionMessage(state): ConnectionMessageKey`:
  selecciona mensajes de interfaz sin construir textos dentro de la lógica.

No se considerará pura ninguna función que invoque APIs Android, callbacks, Firebase,
Compose o credenciales.

## Interacción y funcionamiento con la interfaz

1. El usuario supera el flujo de autenticación y permisos existente (**RF-1**, **RF-2**,
   **RF-3**).
2. Desde configuración entra a valores mediante la navegación existente (**RF-6**).
3. `ValuesScreen` presenta el campo UUID con el UUID de servicio del material como
   ayuda, sin imponerlo como único dispositivo posible (**RF-5**).
4. El usuario pulsa “Buscar Arduino”.
5. Se valida el UUID y el estado BLE mediante funciones puras. Si falla, se muestra el
   motivo sin iniciar escaneo (**RF-5**).
6. El adaptador ejecuta `scanner.StartScan` con `ScanFilter` por UUID de servicio.
7. Mientras busca, la interfaz muestra progreso y el límite de 60 segundos (**RF-4**).
8. Cada resultado se incorpora sin duplicados y se muestra nombre/dirección disponible.
9. Al encontrar un dispositivo, se muestra “Arduino encontrado; conexión GATT no
   validada en esta evaluación”. Si no hay resultados al minuto, se informa “Arduino no
   encontrado” y se permite volver a intentar (**RF-4**, **RF-5**).
10. Al regresar a configuración o destruir la pantalla, se detiene el scanner (**RF-6**).
11. La denegación de permisos no deja la pantalla en un estado roto: permanece el
    bloqueo explicativo existente y la aplicación conserva su funcionamiento general
    según la constitución (**RF-3**).

## Decisiones técnicas y alternativas descartadas

### Escaneo BLE nativo de Android

**Decisión:** utilizar `BluetoothLeScanner`, `ScanFilter`, `ScanCallback` y
`BluetoothGatt` solo como conceptos de la materia, implementando en esta spec únicamente
el escaneo.

**Alternativas descartadas:**

- Librerías de terceros: descartadas porque la spec prohíbe agregar dependencias y la
  materia cubre las APIs nativas.
- Bluetooth clásico/`BluetoothSocket`: descartado porque el UNO R4 WiFi usa BLE/GATT,
  no el modelo SPP de HC-05.
- Selección por nombre: descartada porque el nombre anunciado no identifica de forma
  segura al dispositivo; se utilizará UUID de servicio (**RF-5**).

### Estado puro separado del adaptador Android

**Decisión:** mantener eventos y estados BLE en un archivo puro y dejar APIs Android en
un adaptador.

**Alternativa descartada:** implementar todo en `ValuesScreen.kt`, porque mezclaría
callbacks, permisos, reloj y UI, incumpliría la separación de lógica e impediría pruebas
unitarias confiables.

### Límite de búsqueda de un minuto

**Decisión:** usar un límite de 60.000 ms controlado por la capa coordinadora y detener
explícitamente el scanner.

**Alternativa descartada:** escaneo indefinido o solo detener al abandonar la pantalla,
porque incumpliría **RF-4**, consumiría batería y podría dejar callbacks activos.

### Alcance de conexión

**Decisión:** en esta spec se comprueba la búsqueda y presencia del Arduino; no se ejecuta
`connectGatt`, descubrimiento GATT ni escritura.

**Alternativa descartada:** implementar el canal completo ahora, porque está expresamente
fuera de alcance y no debe adelantarse trabajo no definido por la spec. La interfaz
deberá distinguir “encontrado” de “conectado” para no afirmar una validación inexistente.

### Permisos y denegación

**Decisión:** conservar la puerta de permisos centralizada en `MainActivity` y ampliar
mensajes para BLE.

**Alternativa descartada:** pedir permisos al pulsar directamente “Buscar Arduino”,
porque rompería el flujo de solicitud/bloqueo confirmado y permitiría llegar a la pantalla
sin la información explicativa de **RF-1** y **RF-3**.

## Estrategia de tests próximos

### Tests unitarios de lógica pura

En `BleConnectionFlowTest.kt` se comprobará:

- UUID válido, UUID inválido, espacios y entrada vacía (**RF-5**).
- Inicio permitido con todos los permisos y bloqueo cuando falta uno (**RF-1**, **RF-2**,
  **RF-3**).
- Cálculo exacto del vencimiento a 60 segundos (**RF-4**).
- Búsqueda activa antes del límite y expirada al alcanzarlo (**RF-4**).
- Resultados únicos por dirección y conservación de múltiples dispositivos (**RF-5**).
- Estados de encontrado, sin resultados, cancelado, Bluetooth no disponible y permiso
  faltante (**RF-1** a **RF-5**).
- No comenzar una segunda búsqueda mientras exista una activa (**RF-4**).

### Tests del flujo existente

Mantener y ejecutar `PermissionFlowTest` para verificar que:

- Los permisos faltantes se solicitan.
- La denegación mantiene el bloqueo recuperable o permanente.
- Solo `Ready` permite navegar (**RF-1**, **RF-2**, **RF-3**, **RF-6**).

### Tests de integración/UI posteriores

Cuando exista infraestructura Android de pruebas, agregar comprobaciones de:

- Visibilidad del campo UUID y del botón de búsqueda (**RF-5**).
- Mensajes en español y actualización de estados (**RNF-1**, **RNF-2**).
- Conservación de navegación hacia y desde valores (**RF-6**).
- Detención del scanner al expirar o abandonar la pantalla (**RF-4**, **RF-6**).

### Comprobación manual con hardware

Con un UNO R4 WiFi configurado según el material:

1. Conceder permisos BLE y confirmar el mensaje de estado.
2. Introducir el UUID de servicio indicado.
3. Confirmar que el Arduino aparece antes de un minuto.
4. Repetir con UUID inválido y sin dispositivo anunciado.
5. Denegar permisos y confirmar el bloqueo explicativo.

No se validará todavía escritura de `1`/`0`, recepción de sensores ni persistencia de
datos Arduino, porque pertenecen a futuras specs o están fuera de alcance.

## Puerta de calidad

Antes de considerar terminado el plan implementado deberán pasar los tests unitarios,
los tests existentes y la compilación debug. No se avanzará con fallas activas o tests
en rojo, conforme a la constitución.
