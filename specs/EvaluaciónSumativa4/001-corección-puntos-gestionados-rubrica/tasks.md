# Tareas — Corrección de puntos gestionados por rúbrica

## Fase 1 — Contratos y base técnica

- [x] **T1. Confirmar contratos de protocolo y alcance** — Revisar UUID, trama de cuatro bytes, formato de distancia, límites de RF-1 a RF-6 y exclusiones de la spec antes de modificar código.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5, RF-6.
  **Hecho cuando:** Existe una nota técnica en el plan o código que confirma que no se cifrarán tramas BLE, que la distancia se transportará mediante el formato vigente y que el lote Arduino tendrá al menos cuatro valores.

- [x] **T2. Incorporar dependencias de Typed DataStore** — Añadir DataStore y Kotlin Serialization compatibles con `minSdk 24` y `targetSdk 37`, sin incorporar una librería BLE externa. Se usa Typed DataStore porque el plugin protobuf no es compatible con el AGP 9.5.3 vigente.
  **RF:** RF-5.
  **Hecho cuando:** Gradle reconoce las dependencias y `assembleDebug` puede resolverlas sin errores.

- [x] **T3. Definir el esquema tipado de datos pendientes** — Crear `PendingDataStoreModel` y `PendingRecord` con Kotlin Serialization, incluyendo ID estable, tipo, distancias, variación, tiempo, ubicación, nota, timestamp y estado de sincronización.
  **RF:** RF-5, RNF-4.
  **Hecho cuando:** El esquema genera sus clases y contiene todos los campos necesarios para `Aparcamiento`, `Cambio_Brusco` y `Alerta`.

- [x] **T4. Crear el modelo de dominio pendiente** — Implementar `PendingRecord.kt` y el serializer tipado de almacenamiento para conservar un modelo Kotlin inmutable.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** Un registro puede convertirse a Proto y reconstruirse conservando ID, datos, orden y timestamp.

- [x] **T5. Implementar funciones puras de identificación y distancia** — Crear `createStableRecordId`, `evaluateDistanceState`, `detectSuddenChange`, `mapDistanceSequenceToPendingRecords` e `isDuplicatePendingId` reutilizando los criterios actuales.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** Las funciones no dependen de Android, Firestore ni Compose y tests cubren estados seguro, advertencia, peligro y cambio brusco.

## Fase 2 — Buffer y entrega Arduino

- [x] **T6. Añadir el buffer circular de distancia en Arduino** — Crear un arreglo de cuatro `int`, índices de escritura/lectura y contador de elementos.
  **RF:** RF-2.
  **Hecho cuando:** Cada medición se almacena aunque no exista conexión BLE y el arreglo conserva como mínimo cuatro valores.

- [x] **T7. Implementar la política FIFO de sobrescritura** — Hacer que una quinta medición sobrescriba la más antigua sin desbordar memoria ni perder el orden de las restantes.
  **RF:** RF-2.
  **Hecho cuando:** Una prueba o inspección controlada demuestra que el buffer lleno contiene las últimas cuatro mediciones en orden cronológico.

- [x] **T8. Detectar desconexión y marcar datos pendientes** — Registrar la transición conectado/desconectado del central BLE y mantener una marca de entrega pendiente hasta una nueva conexión.
  **RF:** RF-3.
  **Hecho cuando:** El sketch distingue una desconexión repentina, no elimina el buffer y conserva el estado pendiente hasta reconectar.

- [x] **T9. Implementar el envío ordenado del buffer Arduino** — Enviar las mediciones pendientes como secuencia de tramas de distancia compatibles con el formato actual y limpiar el buffer después de preparar la entrega completa.
  **RF:** RF-3, RF-4.
  **Hecho cuando:** Al reconectar, Arduino emite todas las mediciones pendientes en orden y una conexión normal continúa notificando nuevas distancias.

- [x] **T10. Revisar la seguridad del estado Arduino** — Verificar que desconectar apague actuadores, que una trama inválida no accione el circuito y que el buffer no dependa de la disponibilidad de la app.
  **RF:** RF-2, RF-3, RNF-3.
  **Hecho cuando:** El sketch conserva el apagado seguro y no ejecuta una operación física por datos incompletos o por falta de conexión.

## Fase 3 — DataStore y sincronización local

- [x] **T11. Implementar `PendingDataStore`** — Crear el adaptador Typed DataStore con lectura, inserción, consulta ordenada y actualización/eliminación de registros.
  **RF:** RF-5, RNF-4, RNF-5.
  **Hecho cuando:** El adaptador persiste datos en almacenamiento interno y los recupera después de recrear su instancia.

- [x] **T12. Hacer la inserción idempotente de pendientes** — Evitar que un mismo ID estable se agregue dos veces y conservar el registro original ante duplicados.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** Insertar dos veces el mismo ID deja una sola entrada en la cola.

- [x] **T13. Implementar el mapeo de secuencias de sensores** — Crear `SensorRecordMapper.kt` para convertir cada distancia recibida en el registro correspondiente, conservando orden y timestamp.
  **RF:** RF-2, RF-4, RF-5.
  **Hecho cuando:** Una secuencia de cuatro distancias produce cuatro pendientes con IDs distintos y datos reproducibles.

- [x] **T14. Ampliar `ParkingRepository` con IDs estables** — Ajustar el contrato para aceptar registros pendientes sin romper los métodos actuales de pantalla.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** El contrato permite persistir un registro usando el ID de la cola y mantiene compatibilidad con los llamadores existentes.

- [x] **T15. Hacer idempotente `FirebaseParkingRepository`** — Usar el ID pendiente como documento en `Aparcamiento`, `Cambio_Brusco` y `Alerta`, manteniendo la generación de alertas existente.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** Reenviar el mismo pendiente no crea un segundo documento ni una segunda alerta lógica.

- [x] **T16. Implementar `PendingSyncCoordinator`** — Procesar la cola en orden, sincronizar con Firestore, conservar fallos y retirar/marcar únicamente registros confirmados.
  **RF:** RF-4, RF-5, RNF-5.
  **Hecho cuando:** Un fallo de red deja el pendiente disponible y una ejecución posterior lo sincroniza sin duplicarlo.

- [x] **T17. Integrar sincronización con conectividad** — Conectar el coordinador al estado de red existente y ejecutar sincronización al recuperar conectividad, sin bloquear la interfaz.
  **RF:** RF-4, RF-5, RNF-2.
  **Hecho cuando:** La cola se procesa al recuperar red y la aplicación sigue mostrando el estado de sincronización en español.

## Fase 4 — Reconexión BLE

- [x] **T18. Crear `BleReconnectFlow` puro** — Implementar estados, motivo, límite de intentos y cálculo de espera creciente, por ejemplo 5, 10 y 20 segundos.
  **RF:** RF-1.
  **Hecho cuando:** Tests demuestran el backoff esperado, el límite de tres intentos y que un GATT `Ready` no genera reconexión.

- [x] **T19. Persistir la identidad de reconexión** — Definir el modelo de identidad Arduino y guardar la dirección cifrada en Typed DataStore, sin convertir el UUID público en secreto.
  **RF:** RF-1, RF-6.
  **Hecho cuando:** La identidad necesaria para reconectar puede recuperarse después de recrear la pantalla y no se guarda en texto visible.

- [x] **T20. Corregir las transiciones de `BleIoT`** — Garantizar que una pérdida GATT cierre el recurso, cancele la escritura pendiente y publique una única transición de desconexión/error.
  **RF:** RF-1.
  **Hecho cuando:** Un doble de GATT puede simular pérdida de enlace y la aplicación recibe un único evento recuperable sin conexión duplicada.

- [x] **T21. Integrar reconexión automática en `ValuesScreen`** — Conservar el Arduino conocido, iniciar reintentos al perder una conexión establecida y volver a escanear si la dirección ya no es válida.
  **RF:** RF-1, RNF-2.
  **Hecho cuando:** Cortar la conexión inicia reintentos con espera creciente, detiene el ciclo al conectar y mantiene disponibles los controles solo en `Ready`.

- [x] **T22. Añadir estados y textos de reconexión** — Incorporar mensajes en `strings.xml` para motivo, intento actual, espera, éxito, agotamiento y reintento manual.
  **RF:** RF-1.
  **Hecho cuando:** Todos los estados visibles de reconexión aparecen en español y no existen textos BLE nuevos escritos directamente en composables.

- [x] **T23. Revisar inyección desde `MainActivity`** — Inyectar coordinadores de DataStore y reconexión con instancias estables, manteniendo autenticación, permisos y navegación actuales.
  **RF:** RF-1, RF-5, RNF-2.
  **Hecho cuando:** `ValuesScreen` recibe sus dependencias sin crear adaptadores persistentes durante cada recomposición.

## Fase 5 — Integración de datos recibidos

- [x] **T24. Integrar notificaciones y lotes en la cola** — Modificar el listener de `ValuesScreen` para validar cada trama, convertirla a pendiente y no escribir directamente en Firestore.
  **RF:** RF-3, RF-4, RF-5.
  **Hecho cuando:** Una notificación válida queda persistida localmente antes de comenzar la sincronización.

- [x] **T25. Aplicar las mismas verificaciones de parking** — Ejecutar categorización, detección de cambio brusco y generación de alerta mediante los métodos centralizados, tanto para lecturas normales como para lecturas pendientes.
  **RF:** RF-4.
  **Hecho cuando:** El mismo conjunto de valores produce la misma clasificación y alerta sin importar si llegó conectado o desde el buffer.

- [x] **T26. Mostrar estados de datos pendientes y sincronizados** — Añadir a la UI el estado de cola, error recuperable y confirmación de sincronización sin cambiar el flujo de uso actual.
  **RF:** RF-5, RNF-1, RNF-2.
  **Hecho cuando:** El usuario puede distinguir datos sincronizados, pendientes y fallidos mediante mensajes en español.

## Fase 6 — Android Keystore y seguridad

- [x] **T27. Implementar `KeystoreKeyProvider`** — Generar y recuperar una clave AES-256 no exportable desde `AndroidKeyStore` con alias estable y configuración GCM.
  **RF:** RF-6, RNF-3, RNF-4.
  **Hecho cuando:** La clave se genera dentro de Keystore, no aparece como constante en el proyecto y una segunda instancia puede reutilizarla.

- [x] **T28. Migrar `DataEncryptionManager` a Keystore** — Eliminar `MASTER_SEED`, conservar IV y etiqueta GCM, y evitar devolver texto plano si el cifrado falla.
  **RF:** RF-6, RNF-3, RNF-4.
  **Hecho cuando:** Los tests cifran/descifran con la clave Keystore y un fallo produce un resultado controlado sin exponer el dato original.

- [x] **T29. Proteger la identidad Arduino y DataStore** — Cifrar dirección/identidad almacenada y asegurar que la cola temporal no sea accesible mediante preferencias o archivos visibles.
  **RF:** RF-1, RF-5, RF-6, RNF-4.
  **Hecho cuando:** La identidad y los datos pendientes solo se recuperan mediante los adaptadores protegidos definidos.

- [x] **T30. Configurar exclusión de copias de seguridad** — Desactivar `allowBackup` y completar `backup_rules.xml` y `data_extraction_rules.xml` para excluir cola e identidad local.
  **RF:** RF-6, RNF-3, RNF-4.
  **Hecho cuando:** El manifiesto y las reglas excluyen los datos temporales y credenciales de Auto Backup y device transfer.

## Fase 7 — Tests y validación final

- [x] **T31. Crear tests del buffer y protocolo Arduino** — Probar inserción, sobrescritura, orden, desconexión, reconexión y validación de las tramas de distancia mediante pruebas de lógica o evidencia reproducible del sketch.
  **RF:** RF-2, RF-3.
  **Hecho cuando:** La evidencia verifica cuatro valores almacenados, FIFO al llenarse y envío ordenado tras reconexión.

- [x] **T32. Crear tests de DataStore y sincronización** — Cubrir persistencia, duplicados, fallo de red, reanudación y eliminación solo después de confirmación.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** Todos los escenarios de cola pasan en tests y ningún fallo elimina un registro pendiente.

- [x] **T33. Crear tests de Keystore y seguridad** — Verificar generación, reutilización, cifrado GCM, ausencia de `MASTER_SEED`, errores controlados y exclusión de backup.
  **RF:** RF-6, RNF-3, RNF-4.
  **Hecho cuando:** Los tests de seguridad pasan y la revisión no encuentra claves fijas ni datos temporales exportables.

- [x] **T34. Crear tests de contrato BLE y reconexión** — Simular conexión lista, pérdida GATT, backoff, reconexión exitosa, agotamiento de intentos y notificaciones de cuatro mediciones.
  **RF:** RF-1, RF-3, RF-4.
  **Hecho cuando:** Los dobles demuestran que no hay dos conexiones simultáneas y que las cuatro mediciones se reciben/enfilan correctamente.

- [x] **T35. Ejecutar suite y compilación debug** — Ejecutar `testDebugUnitTest` y `assembleDebug`, corregir advertencias o fallos introducidos por esta spec y conservar los tests previos en verde.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5, RF-6.
  **Hecho cuando:** Ambas tareas terminan con `BUILD SUCCESSFUL` y no quedan tests rojos.

- [x] **T36. Validar manualmente Arduino y reconexión BLE** — Probar en UNO R4 WiFi y teléfono físico cuatro mediciones sin conexión, buffer lleno y reconexión tras cortar Arduino.
  **RF:** RF-1, RF-2, RF-3.
  **Hecho cuando:** Se observan cuatro valores recuperados en orden y la reconexión visible usa espera creciente sin conexiones simultáneas.

- [x] **T37. Validar cola, red y Firestore** — Desactivar la red, generar registros, restaurarla y verificar sincronización sin duplicados en las colecciones existentes.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** Los pendientes sobreviven a la falta de red, se sincronizan al recuperar conectividad y cada ID aparece una sola vez.

- [x] **T38. Revisar constitución, rúbrica y alcance** — Inspeccionar idioma, permisos, autenticación, separación de `/parking`, APIs nativas, ausencia de cifrado de tramas y documentación de controles ISO/IEC 27400.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5, RF-6.
  **Hecho cuando:** La revisión final vincula cada RF con código y tests, no detecta cambios fuera de la spec y actualiza la documentación de límites y seguridad.
