# Tareas — Comprobación de permisos y búsqueda BLE

Las tareas están ordenadas por dependencia. Cada tarea debe poder completarse en aproximadamente 20–30 minutos. No se implementará conexión GATT, lectura/escritura de características ni persistencia de datos Arduino porque están fuera de alcance.

## Preparación y permisos

- [x] **T1. Confirmar constantes y alcance BLE** — Revisar la constitución, la spec y el material; documentar en el código los UUID del servicio y característica del Arduino UNO R4 WiFi, y confirmar que esta iteración solo realiza descubrimiento BLE.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** Las constantes y el alcance están definidos sin introducir dependencias nuevas ni código de conexión GATT.

- [x] **T2. Completar declaraciones de permisos del manifiesto** — Actualizar `AndroidManifest.xml` para mantener permisos BLE por versión de Android y declarar `NEARBY_WIFI_DEVICES` con `neverForLocation`, sin eliminar permisos existentes válidos.
  **RF:** RF-1, RF-2.
  **Hecho cuando:** El manifiesto contiene todos los permisos requeridos para API 24, API 31+ y API 33+, y `processDebugManifest` finaliza correctamente.

- [x] **T3. Separar la selección de permisos runtime aplicables** — Revisar las funciones de `MainActivity` que calculan permisos requeridos y permisos concedidos para que BLE, ubicación heredada y Wi-Fi cercano se evalúen según la API correspondiente.
  **RF:** RF-1, RF-2, RF-3.
  **Hecho cuando:** En cada rango de API solo se solicitan permisos runtime aplicables y los permisos BLE faltantes no se omiten.

- [x] **T4. Actualizar mensajes del flujo de permisos** — Añadir en `strings.xml` mensajes en español que expliquen la necesidad de Bluetooth BLE, la denegación recuperable y la denegación permanente; adaptar `PermissionBlockedScreen` sin modificar su política de reintentos.
  **RF:** RF-1, RF-3.
  **Hecho cuando:** El bloqueo identifica el permiso BLE faltante, explica su propósito y ofrece reintento o ajustes según corresponda.

- [x] **T5. Verificar pruebas existentes de permisos** — Ejecutar `PermissionFlowTest` y ajustar únicamente las expectativas o lógica que hayan quedado desactualizadas por la inclusión de BLE.
  **RF:** RF-1, RF-2, RF-3, RF-6.
  **Hecho cuando:** Las pruebas del flujo existente pasan y siguen comprobando bloqueo, reintento y navegación solo con permisos concedidos.

## Modelo puro del flujo BLE

- [x] **T6. Crear modelos puros de dispositivos y estados BLE** — Crear `BleConnectionFlow.kt` con los tipos de dispositivo encontrado, estados de búsqueda y eventos necesarios, sin importar clases Android ni Compose.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** El archivo compila y sus tipos representan inactivo, buscando, encontrado, sin resultados, expirado, cancelado, permiso faltante y BLE no disponible.

- [x] **T7. Implementar validación y normalización del UUID** — Añadir `normalizeServiceUuid` y la validación usada por el flujo antes de iniciar el escaneo.
  **RF:** RF-5.
  **Hecho cuando:** UUID válido, UUID con espacios, UUID vacío y UUID mal formado generan resultados diferenciables y no se accede a ninguna API Android.

- [x] **T8. Implementar validación previa de inicio** — Añadir `canStartBleScan` para combinar permisos concedidos, disponibilidad BLE, adaptador activo y UUID válido.
  **RF:** RF-1, RF-2, RF-3, RF-5.
  **Hecho cuando:** El resultado indica una causa específica para cada condición inválida y solo permite iniciar cuando todas las condiciones son correctas.

- [x] **T9. Implementar límite temporal puro** — Añadir `scanDeadline` y `hasScanExpired`, usando un tiempo inicial recibido como argumento y una duración por defecto de 60.000 ms.
  **RF:** RF-4.
  **Hecho cuando:** El cálculo marca la búsqueda activa antes del límite y expirada al alcanzar un minuto, sin usar directamente el reloj del sistema.

- [x] **T10. Implementar acumulación sin duplicados** — Añadir `addUniqueDevice` para conservar un resultado por dirección BLE y permitir múltiples dispositivos distintos.
  **RF:** RF-5.
  **Hecho cuando:** Un resultado repetido no aumenta la lista y dos direcciones distintas permanecen visibles.

- [x] **T11. Implementar la reducción de estados BLE** — Añadir `reduceScanState` y la selección de claves de mensajes visibles para inicio, resultado, expiración, cancelación, error y permiso faltante.
  **RF:** RF-1, RF-3, RF-4, RF-5.
  **Hecho cuando:** Cada evento produce un estado determinista y la lógica no contiene textos de interfaz ni llamadas Android.

- [x] **T12. Crear pruebas unitarias del modelo BLE** — Crear `BleConnectionFlowTest.kt` con casos de UUID, permisos, límite de un minuto, duplicados, transiciones y mensajes de estado.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5.
  **Hecho cuando:** Los nuevos tests pasan y cubren tanto caminos válidos como inválidos sin depender de dispositivo físico.

## Adaptador Android y escaneo

- [x] **T13. Crear la interfaz del adaptador de escaneo** — Definir el contrato mínimo de `AndroidBleScanner` para iniciar y detener búsqueda, emitir resultados y comunicar errores, sin solicitar permisos ni manipular la interfaz.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** El contrato permite inyectar el scanner en `ValuesScreen` y no expone operaciones de conexión GATT.

- [x] **T14. Implementar diagnóstico BLE del dispositivo** — Implementar en `AndroidBleScanner.kt` la comprobación de soporte BLE, adaptador y estado Bluetooth, respetando los permisos ya validados por el flujo principal.
  **RF:** RF-2, RF-3, RF-5.
  **Hecho cuando:** El adaptador devuelve un resultado explícito para BLE ausente, Bluetooth apagado y Bluetooth disponible, sin lanzar una solicitud de permisos.

- [x] **T15. Implementar `scanner.StartScan` con filtro UUID** — Crear el `ScanFilter` con el UUID de servicio normalizado y conectar `ScanCallback` con los eventos puros de resultados y errores.
  **RF:** RF-4, RF-5.
  **Hecho cuando:** El método inicia el escaneo nativo con filtro por servicio y cada resultado llega al flujo sin duplicación de responsabilidad.

- [x] **T16. Implementar detención y expiración del escaneo** — Conectar el límite de 60 segundos con `stopScan`, y detener también ante cancelación, error o destrucción de la pantalla.
  **RF:** RF-4, RF-6.
  **Hecho cuando:** Nunca queda un scanner activo después de expirar, cancelar o salir de `ValuesScreen`.

## Interfaz y navegación

- [x] **T17. Añadir campo UUID y acción de búsqueda a `ValuesScreen`** — Incorporar el bloque de texto, ayuda con el UUID del material y botón de búsqueda, manteniendo el contenido existente de valores y simulación separado del adaptador BLE.
  **RF:** RF-5, RF-6.
  **Hecho cuando:** El usuario puede escribir un UUID, volver a configuración y pulsar búsqueda sin que el código de Firestore se mezcle con el escáner.

- [x] **T18. Renderizar estados y mensajes BLE en español** — Conectar los estados puros al estado Compose para mostrar validación, progreso, dispositivos encontrados, expiración, ausencia de resultados y Bluetooth no disponible.
  **RF:** RF-1, RF-3, RF-4, RF-5.
  **Hecho cuando:** Cada estado tiene un mensaje visible en español y la pantalla nunca presenta “conectado” cuando solo se ha encontrado el Arduino.

- [x] **T19. Integrar el adaptador desde `MainActivity`** — Inyectar el scanner en `ValuesScreen` desde el punto de composición, conservar la navegación existente y no trasladar lógica BLE a `MainActivity`.
  **RF:** RF-3, RF-5, RF-6.
  **Hecho cuando:** El flujo `Login -> Configuration -> Values -> Configuration` sigue funcionando y `ValuesScreen` recibe sus dependencias explícitamente.

- [x] **T20. Verificar liberación de recursos Compose** — Revisar el `DisposableEffect` de `ValuesScreen` y comprobar que la salida de pantalla detiene la búsqueda activa.
  **RF:** RF-4, RF-6.
  **Hecho cuando:** La salida normal y la recreación de la pantalla ejecutan la detención del scanner por cada búsqueda activa.

## Validación final

- [x] **T21. Añadir pruebas de integración del adaptador** — Probar con dobles o fakes que se construye el filtro UUID, se propagan resultados y se invoca `stopScan` al expirar, cancelar y destruir la pantalla.
  **RF:** RF-4, RF-5, RF-6.
  **Hecho cuando:** Las pruebas verifican el contrato del adaptador sin requerir un teléfono o Arduino físico.

- [x] **T22. Ejecutar compilación y suite de tests** — Ejecutar los tests unitarios del módulo y la compilación debug, corregir fallas antes de continuar y comprobar que no se añadieron dependencias.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5, RF-6.
  **Hecho cuando:** `testDebugUnitTest` y la compilación debug finalizan exitosamente.

- [ ] **T23. Realizar comprobación manual con UNO R4 WiFi** — Con permisos concedidos, buscar usando el UUID del servicio, verificar resultado antes de un minuto y repetir con UUID inválido, sin dispositivo y con permisos denegados.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5, RF-6.
  **Hecho cuando:** Se registran evidencias de los estados encontrado, no encontrado, expirado, UUID inválido y bloqueo por permisos, sin validar todavía GATT ni datos de sensores.

- [x] **T24. Revisar alcance, idioma y seguridad** — Inspeccionar los cambios finales para confirmar que todos los textos visibles están en español, la navegación se mantiene, no se tocaron reglas Firestore y no se implementaron funciones fuera de alcance.
  **RF:** RF-1, RF-3, RF-6.
  **Hecho cuando:** La revisión confirma RNF-1 a RNF-4 y no existen cambios en `firestore.rules`, colecciones ni envío/recepción Arduino.
