# Plan de implementación — Corrección de puntos de rúbrica

## 1. Alcance y contexto actual

Este plan implementará únicamente los requisitos de
`specs/EvaluaciónSumativa4/001-corección-puntos-gestionados-rubrica/spec.md`, respetando
`docs/EvaluaciónSumativa3/constitution.md`. El objetivo es corregir los criterios
`3.1.1.3`, `3.1.1.4`, `3.1.2.7` y `3.1.4.11` de la rúbrica de Evaluación Sumativa N°3,
sin romper autenticación Firebase, navegación, permisos, Firestore, BLE nativo ni la
separación de `/parking`.

El flujo actual, según los últimos cambios del repositorio, es:

1. `MainActivity` crea `AndroidBleScanner` y `AndroidBleIoT` y entrega ambos a
   `ValuesScreen`.
2. `ValuesScreen` busca el servicio BLE del UNO R4 WiFi, identifica
   `ALARMA_DISTANCIA`, conecta GATT y se suscribe a la característica de notificación.
3. `ControlProtocol` compone y valida tramas de cuatro bytes; `BleIoT` las escribe y
   recibe notificaciones.
4. `ValuesScreen` procesa la distancia, aplica su lógica de actualización y llama a
   `ParkingRepository`, que actualmente escribe directamente en Firestore.
5. El sketch Arduino calcula `distancia`, la notifica en tiempo real y controla LEDs y
   buzzer, pero no conserva mediciones mientras no existe conexión.

Las brechas observadas son: reconexión insuficiente tras una pérdida de enlace ya
establecido, ausencia de buffer Arduino, ausencia de cola temporal Android y uso de
`MASTER_SEED` fijo para AES-GCM. La solución no agregará cifrado de tramas BLE ni
evaluación de ahorro energético, porque están fuera de alcance.

## 2. Archivos que se modificarán

### 2.1 Bluetooth y reconexión

| Archivo | Responsabilidad prevista | RF |
|---|---|---|
| `app/src/main/java/com/example/prototipoeva3/bluetooth/BleConnectionFlow.kt` | Mantener UUID y estados existentes; incorporar decisiones puras de reconexión, máximo de intentos, espera creciente, identidad conocida y resultado de cada reintento. La búsqueda inicial y la reconexión de un enlace perdido se distinguirán para no reiniciar el flujo de forma infinita. | RF-1, RNF-2 |
| `app/src/main/java/com/example/prototipoeva3/bluetooth/BleIoT.kt` | Asegurar que la pérdida GATT notifique una transición inequívoca a `Disconnected`/`Error`, cierre el recurso anterior y permita una nueva llamada a `connect` sin escrituras pendientes. Se limpiará la duplicación de retorno existente y se conservarán las APIs nativas compatibles con `minSdk 24`. | RF-1, RNF-5 |
| `app/src/main/java/com/example/prototipoeva3/bluetooth/BleReconnectFlow.kt` | Nuevo módulo de lógica pura para calcular `nextReconnectDelay`, validar `shouldRetryConnection`, reducir estados de reconexión y conservar el motivo visible. La espera prevista será creciente, por ejemplo 5 s, 10 s y 20 s, con un máximo de tres intentos por interrupción. | RF-1, RNF-2 |
| `app/src/main/java/com/example/prototipoeva3/bluetooth/ControlProtocol.kt` | Mantener la validación de la trama vigente y añadir, solo si resulta necesario para el lote de distancias, el parseo de una secuencia de tramas sensor sin cifrarla ni cambiar el contrato de control. Una distancia inválida no ingresará a la cola. | RF-2, RF-3, RF-4 |

La dirección BLE o identidad aprendida del Arduino se conservará como dato de
reconexión local protegido. El UUID público de descubrimiento seguirá siendo el ya
definido, porque es necesario para encontrar el dispositivo y no representa por sí solo
una credencial secreta.

### 2.2 Pantalla y ciclo de datos

| Archivo | Responsabilidad prevista | RF |
|---|---|---|
| `app/src/main/java/com/example/prototipoeva3/ui/screens/ValuesScreen.kt` | Mantener el flujo visual actual y conectar el listener BLE con la cola temporal. Al recibir una medición o un lote, validará, asignará un ID estable, evaluará cada valor con la misma lógica de distancia y encolará antes de intentar Firestore. También conservará el estado visible de conexión, reintento, sincronización y error, sin invadir la lógica pura. | RF-1, RF-4, RF-5, RNF-1, RNF-2 |
| `app/src/main/java/com/example/prototipoeva3/MainActivity.kt` | Inyectar los nuevos repositorios/coordinadores de reconexión y DataStore con `remember` estable, sin mover autenticación ni permisos a la pantalla de valores. | RF-1, RF-5, RNF-2 |
| `app/src/main/res/values/strings.xml` | Incorporar textos en español para `Reintentando`, motivo de desconexión, intento agotado, datos pendientes, sincronización y error recuperable. No se introducirán textos BLE directamente en composables. | RF-1, RF-5, RNF-1 |

La pantalla no almacenará directamente en Firestore desde cada callback. Primero deberá
persistir la operación pendiente en DataStore y luego sincronizarla; de esta forma una
recomposición, una desconexión o el cierre de la app no elimina el dato.

### 2.3 Almacenamiento temporal Typed DataStore

| Archivo | Responsabilidad prevista | RF |
|---|---|---|
| `app/src/main/java/com/example/prototipoeva3/storage/PendingDataStoreModel.kt` | Definir el esquema tipado de la cola mediante Kotlin Serialization: ID estable, tipo de registro, distancia, distancia inicial/final, variación, tiempo, ubicación, nota, timestamp y estado de sincronización. La decisión Typed DataStore evita una incompatibilidad del plugin protobuf con AGP 9.5.3 y está permitida por la spec. | RF-5, RNF-4 |
| `app/src/main/java/com/example/prototipoeva3/storage/PendingDataStore.kt` | Adaptar Typed DataStore a operaciones de lectura, inserción idempotente, actualización de sincronizado y eliminación únicamente después de confirmar Firestore. El archivo será el único acceso a la persistencia temporal. | RF-5, RNF-4, RNF-5 |
| `app/src/main/java/com/example/prototipoeva3/storage/PendingRecord.kt` | Modelo de dominio inmutable para datos pendientes mediante Kotlin Serialization. No expondrá el archivo interno al usuario. | RF-4, RF-5 |
| `app/src/main/java/com/example/prototipoeva3/storage/PendingSyncCoordinator.kt` | Orquestar la cola: recuperar pendientes, enviar en orden, conservar fallos, evitar duplicados por ID y reintentar cuando exista conectividad. La eliminación será transaccional desde el punto de vista de la cola: éxito confirmado mantiene el registro como sincronizado o lo retira; fallo lo conserva. | RF-4, RF-5, RNF-5 |
| `app/src/main/java/com/example/prototipoeva3/storage/SensorRecordMapper.kt` | Funciones puras que convierten una distancia o una secuencia de distancias en `ParkingRecord`, `SuddenChangeRecord` y `AlertRecord`, reutilizando los criterios actuales de estado y cambio brusco. | RF-4, RF-5 |

La cola tendrá una política explícita: los registros se conservarán hasta recibir un
resultado exitoso para su ID. Si el dispositivo queda sin espacio, se informará el error
y no se descartarán silenciosamente los datos. Se evitará el uso de almacenamiento
visible o preferencias planas para credenciales.

### 2.4 Persistencia Firestore y `/parking`

| Archivo | Responsabilidad prevista | RF |
|---|---|---|
| `app/src/main/java/com/example/prototipoeva3/parking/ParkingRepository.kt` | Ampliar el contrato para aceptar un ID estable o una operación de sincronización idempotente, sin eliminar los métodos actuales usados por la app. | RF-4, RF-5 |
| `app/src/main/java/com/example/prototipoeva3/parking/ParkingRecord.kt` | Mantener `categorizeDistanceState` como función pura y permitir construir un registro con el ID procedente de la cola. | RF-4 |
| `app/src/main/java/com/example/prototipoeva3/parking/SuddenChangeRecord.kt` | Mantener el cálculo de variación y admitir el ID estable de sincronización. | RF-4 |
| `app/src/main/java/com/example/prototipoeva3/parking/AlertRecord.kt` | Mantener la referencia al documento origen y su ID estable para evitar alertas duplicadas. | RF-4 |
| `app/src/main/java/com/example/prototipoeva3/parking/FirebaseParkingRepository.kt` | Cambiar la escritura directa por operaciones idempotentes mediante `.document(id).set(...)`, conservando la generación de alertas para `ADVERTENCIA`/`PELIGRO` y el esquema de `Aparcamiento`, `Cambio_Brusco` y `Alerta`. | RF-4, RF-5, RNF-5 |

`parking` seguirá siendo responsable de persistencia y de los mismos métodos de
verificación. No enviará comandos a actuadores ni conocerá `BluetoothGatt`. Los datos
Arduino pasarán por la cola y se almacenarán en las colecciones existentes con la misma
estructura, agregando únicamente los campos necesarios para idempotencia si la spec lo
requiere.

### 2.5 Arduino UNO R4 WiFi

| Archivo | Responsabilidad prevista | RF |
|---|---|---|
| `Componentes_MateriaTeorica/Evaluación3_ConexiónArduino/Materia Evaluativa/Sensor_Proximidad_Comentado.ino` | Añadir un buffer circular de al menos cuatro `int`, almacenar cada `distancia` aunque no exista central BLE, detectar la transición de conectado a desconectado, mantener una marca de datos pendientes y enviar el lote en orden al reconectar. El buffer sobrescribirá el dato más antiguo cuando se llene. | RF-2, RF-3 |

El protocolo de transporte conservará las tramas de cuatro bytes ya existentes para no
romper `parseIncomingSensorFrame`: al reconectar, el arreglo se entregará como una
secuencia ordenada de tramas de distancia, con una notificación por elemento. La
capacidad mínima será cuatro valores y el sketch documentará la política FIFO de
sobrescritura. No se añadirán ciclos de ahorro energético ni cifrado de tramas, porque
están fuera de alcance.

## 3. Android Keystore y credenciales Arduino

| Archivo | Responsabilidad prevista | RF |
|---|---|---|
| `app/src/main/java/com/example/prototipoeva3/security/KeystoreKeyProvider.kt` | Nuevo proveedor de clave AES-256 en `AndroidKeyStore`, con alias estable, generación bajo demanda y clave no exportable. La clave nunca se derivará de una constante de texto. | RF-6, RNF-3, RNF-4 |
| `app/src/main/java/com/example/prototipoeva3/security/DataEncryptionManager.kt` | Sustituir `MASTER_SEED` por el proveedor Keystore, conservar AES/GCM e IV por dato, y devolver errores controlados en lugar de degradar silenciosamente a texto plano. | RF-6, RNF-3, RNF-4 |
| `app/src/main/java/com/example/prototipoeva3/security/EncryptedArduinoIdentityStore.kt` | Nuevo adaptador que cifrará la dirección/identidad reconocida del Arduino antes de escribirla en DataStore y la descifrará solo en memoria durante el flujo de reconexión. | RF-1, RF-6, RNF-4 |
| `app/src/main/java/com/example/prototipoeva3/bluetooth/BleConnectionFlow.kt` | Consumir la identidad protegida para reconectar al dispositivo previamente conocido; los UUID constantes seguirán siendo públicos para el descubrimiento BLE. | RF-1, RF-6 |
| `app/src/main/AndroidManifest.xml` | Desactivar `allowBackup` para evitar exportar temporalmente cola o credenciales protegidas desde copias de seguridad del sistema. | RF-6, RNF-3, RNF-4 |
| `app/src/main/res/xml/backup_rules.xml` | Excluir DataStore y cualquier archivo de identidad/cola de Auto Backup en versiones antiguas. | RF-6, RNF-4 |
| `app/src/main/res/xml/data_extraction_rules.xml` | Excluir los mismos datos de cloud backup y device transfer en Android 12+. | RF-6, RNF-4 |

La migración de valores antiguos generados con `MASTER_SEED` no expondrá la clave ni
mantendrá una segunda clave fija en producción. Los datos que no puedan descifrarse con
la nueva clave se tratarán como legado no recuperable y se solicitará volver a vincular
el contacto; no se mostrará texto cifrado como si fuera texto plano.

## 4. Dependencias y configuración prevista

| Archivo | Cambio previsto | RF |
|---|---|---|
| `gradle/libs.versions.toml` | Declarar una versión compatible de Typed DataStore, manteniendo `minSdk 24`, `targetSdk 37` y la configuración Compose actual. | RF-5, RNF-5 |
| `app/build.gradle.kts` | Añadir DataStore y conservar Kotlin Serialization para el serializer tipado. No se añadirá una librería BLE externa ni un plugin protobuf incompatible con AGP 9.5.3. | RF-5, RF-6, RNF-5 |

La API Android Keystore es del sistema; Typed DataStore será la única dependencia nueva
de persistencia. Antes de implementar se verificará que las versiones seleccionadas sean
compatibles con `minSdk 24`.

## 5. Funciones puras que se modificarán o implementarán

### Reconexión

- `nextReconnectDelay(attempt)`: calcula la espera creciente y acotada.
- `shouldRetryConnection(state, attempt, maxAttempts)`: impide reconectar cuando el
  GATT está listo, no quedan intentos o faltan permisos.
- `reduceReconnectState(state, event)`: conserva intento, motivo y estado visible sin
  efectos Android.
- `connectionIdentityForRetry(...)`: decide si la dirección conocida sigue siendo
  válida o si debe volver a escanear.

### Datos temporales y sincronización

- `createStableRecordId(...)`: crea un ID determinista a partir de dispositivo, timestamp
  y secuencia local.
- `mapDistanceSequenceToPendingRecords(...)`: transforma el lote Arduino en registros
  ordenados sin escribir en Firestore.
- `evaluateDistanceState(distance)`: reutiliza `categorizeDistanceState` y mantiene los
  mismos estados `SEGURO`, `ADVERTENCIA` y `PELIGRO`.
- `detectSuddenChange(previous, current, deltaMs)`: conserva el criterio existente para
  `Cambio_Brusco`.
- `reducePendingSyncState(state, event)`: marca sincronización exitosa, pendiente o
  fallida sin perder registros.
- `isDuplicatePendingId(existingIds, id)`: evita insertar dos veces el mismo evento.

### Protocolo

- `parseIncomingSensorFrame` se mantendrá como validador de una trama.
- Si se requiere distinguir el final del lote, se agregará una función pura de
  agrupación/reconstrucción sin cifrar ni cambiar el formato de las tramas de control.
- La validación seguirá rechazando longitud, cabecera o XOR inválidos antes de persistir.

### Arduino

Se mantendrán pequeñas funciones separadas para `guardarDistancia`, obtener el snapshot
FIFO y `enviarDistanciasPendientes`. Las funciones de almacenamiento pueden operar sin
Bluetooth; únicamente la emisión depende de la conexión. El `int distancia` original
seguirá siendo la fuente de cada entrada, sin introducir objetos complejos en el sketch.

## 6. Estrategia de tests de verificación

### Tests unitarios JVM

Se crearán o ampliarán tests en `app/src/test/java` para:

1. **Reconexión (`BleReconnectFlowTest`)**
   - 5/10/20 segundos y límite máximo.
   - No reconectar con estado `Ready`.
   - Reiniciar el ciclo solo después de una desconexión real.
   - Conservar motivo e intento visible.
2. **Cola Proto (`PendingDataStoreTest` y `PendingSyncCoordinatorTest`)**
   - Inserción y recuperación en orden.
   - ID duplicado no crea segundo registro.
   - Error de Firestore conserva el pendiente.
   - Éxito elimina o marca únicamente el ID confirmado.
3. **Mapeo de sensores (`SensorRecordMapperTest`)**
   - Cuatro distancias producen cuatro registros.
   - Estados y cambio brusco coinciden con los métodos existentes.
   - Timestamp/ID estable se conserva al reintentar.
4. **Protocolo (`ControlProtocolTest`)**
   - Tramas válidas de distancia se aceptan.
   - Tramas truncadas, cabecera inválida o XOR incorrecto no se encolan.
5. **Keystore mediante abstracción (`DataEncryptionManagerTest`)**
   - AES/GCM cifra y descifra con un proveedor de clave inyectable.
   - La clave no se exporta ni aparece en el texto fuente como `MASTER_SEED`.
   - Fallo de cifrado no devuelve silenciosamente el texto plano.

### Tests Android/instrumentados

- Persistencia real de Typed DataStore en almacenamiento interno.
- Generación y reutilización de la clave Android Keystore.
- Exclusión de cola e identidad en reglas de backup.
- Integración del coordinador con un repositorio Firestore falso o emulador, verificando
  que un mismo ID produce una sola escritura lógica.

### Tests de contrato BLE

Se ampliarán los dobles de `BleIoT` para simular `Ready`, pérdida de GATT, reconexión,
fallo de descubrimiento y notificaciones de cuatro mediciones. Se comprobará que la
reconexión no inicia dos conexiones simultáneas y que la cola recibe las mediciones sin
depender de Compose.

### Validación Arduino y móvil

1. Compilar el sketch para UNO R4 WiFi con Arduino IDE/CLI.
2. Medir cuatro lecturas sin teléfono conectado y comprobar FIFO y sobrescritura.
3. Conectar después y confirmar la recepción de las lecturas pendientes en orden.
4. Cortar el Arduino durante una conexión estable y comprobar reconexión con espera
   creciente y mensaje visible.
5. Desactivar red, generar registros, verificar cola local y restaurar red para comprobar
   sincronización sin duplicados en `Aparcamiento`, `Cambio_Brusco` y `Alerta`.
6. Ejecutar `testDebugUnitTest` y `assembleDebug` como puerta obligatoria; no avanzar con
   tests rojos.

## 7. Matriz final de cobertura

| Requisito | Implementación principal | Evidencia |
|---|---|---|
| RF-1 | `BleReconnectFlow`, `BleConnectionFlow`, `BleIoT`, `ValuesScreen` | Test de backoff, doble GATT y prueba física de corte/reconexión |
| RF-2 | `Sensor_Proximidad_Comentado.ino` con buffer circular de cuatro `int` | Test/inspección del FIFO y prueba sin conexión |
| RF-3 | Detección de transición BLE y envío ordenado al reconectar | Test de estado Arduino y prueba de reconexión |
| RF-4 | `SensorRecordMapper`, `ParkingRepository`, `FirebaseParkingRepository` | Tests de mapeo, ID idempotente y colecciones Firestore |
| RF-5 | Typed DataStore, `PendingSyncCoordinator`, `ValuesScreen` | Tests de persistencia, fallo y reanudación |
| RF-6 | `KeystoreKeyProvider`, `DataEncryptionManager`, identidad Arduino protegida | Tests Keystore/AES-GCM, reglas de backup e inspección de ausencia de `MASTER_SEED` |
| RNF-1 | `strings.xml` y mensajes de estados | Revisión de idioma y test/UI cuando corresponda |
| RNF-2 | Inyección en `MainActivity` y continuidad de `ValuesScreen` | Smoke test de navegación y conexión |
| RNF-3/RNF-4 | Keystore, DataStore interno, reglas de backup y Firestore | Test instrumentado y revisión de seguridad |
| RNF-5 | Módulos separados, APIs persistentes y dependencias mínimas | Build, tests y revisión arquitectónica |
