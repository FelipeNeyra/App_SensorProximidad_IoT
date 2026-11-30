# Tareas — Envío de tramas a sensores y actuadores

Las tareas están ordenadas por dependencia. Cada una debe poder completarse en
aproximadamente 20–30 minutos. No se implementará recepción de lecturas desde Arduino,
almacenamiento Firestore ni encriptación, porque están fuera de alcance.

## Protocolo y lógica pura

- [x] **T1. Confirmar protocolo del circuito** — Revisar el punto 8b del material y
  documentar como contrato de implementación la trama `A5 | comando | valor | XOR` y sus
  cuatro operaciones: encender, apagar, parpadear LEDs y buzzer.
  **RF:** RF-3, RF-5.
  **Hecho cuando:** Las cuatro tramas esperadas y sus efectos están escritos en un único
  bloque de documentación sin contradicciones para la implementación.

- [x] **T2. Definir constantes puras del protocolo** — Crear `ControlProtocol.kt` con la
  cabecera, comandos, valores permitidos, tamaño de trama y UUID BLE de escritura.
  **RF:** RF-5.
  **Hecho cuando:** Las constantes compilan, tienen nombres en inglés y no dependen de
  Android, Compose, Firebase ni del hardware.

- [x] **T3. Implementar cálculo de firma y validación de comandos** — Añadir funciones
  puras para calcular `comando xor valor`, reconocer comandos soportados y validar cada
  combinación permitida.
  **RF:** RF-5, RF-6.
  **Hecho cuando:** Las cuatro combinaciones válidas son aceptadas y cualquier comando o
  valor no definido es rechazado antes de construir la trama.

- [x] **T4. Implementar parseo de bytes hexadecimales** — Añadir la función pura que
  convierta texto hexadecimal a un valor entre `00` y `FF`, rechazando vacío, texto
  inválido, valores negativos y valores fuera de rango.
  **RF:** RF-5, RF-6.
  **Hecho cuando:** Cada entrada inválida devuelve un error diferenciable y ningún valor
  fuera de un byte llega al constructor de tramas.

- [x] **T5. Implementar construcción de tramas** — Añadir `buildControlFrame` y
  `frameToHex`, produciendo exactamente cuatro bytes y una representación visible como
  `A5 10 00 01`.
  **RF:** RF-3, RF-5, RF-6.
  **Hecho cuando:** Las cuatro operaciones producen las tramas esperadas y las entradas
  inválidas no producen ningún `ByteArray` enviable.

- [x] **T6. Crear pruebas unitarias del protocolo** — Crear `ControlProtocolTest.kt` con
  casos válidos, firmas XOR, longitud, cabecera, formato hexadecimal y todos los rechazos
  previstos.
  **RF:** RF-3, RF-5, RF-6.
  **Hecho cuando:** Las pruebas pasan sin Android ni dispositivo físico y cubren las
  cuatro operaciones y sus errores.

- [x] **T7. Definir estados puros de envío** — Crear `ControlSendFlow.kt` con estados de
  desconectado, listo, trama inválida, enviando, confirmado y error, además de eventos y
  claves de mensajes.
  **RF:** RF-1, RF-2, RF-3, RF-4.
  **Hecho cuando:** El modelo representa explícitamente si el envío está permitido,
  bloqueado, en curso, confirmado o fallido.

- [x] **T8. Implementar reglas puras de envío** — Añadir `canSend` y `reduceSendState`
  para impedir envíos sin conexión, con trama inválida o durante otro envío.
  **RF:** RF-1, RF-2, RF-4, RF-6.
  **Hecho cuando:** Un segundo envío durante `Sending` no genera una acción de escritura y
  cada estado produce una clave de mensaje determinista.

- [x] **T9. Crear pruebas unitarias del flujo de envío** — Crear
  `ControlSendFlowTest.kt` para conexión ausente, inicio, bloqueo concurrente, éxito,
  error y trama inválida.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-6.
  **Hecho cuando:** Todos los estados y transiciones relevantes pasan sin usar BLE real.

## Conexión y escritura GATT

- [x] **T10. Definir el contrato de `BleIoT`** — Crear la interfaz o contrato del
  controlador GATT para conectar por dirección, informar estado, enviar bytes, informar
  escritura y cerrar recursos.
  **RF:** RF-1, RF-2, RF-3, RF-4.
  **Hecho cuando:** El contrato no expone Compose, Firestore ni funciones de recepción de
  lecturas, y permite usar dobles en pruebas.

- [x] **T11. Implementar conexión GATT por dirección BLE** — Crear `BleIoT.kt` y usar el
  dispositivo encontrado por `AndroidBleScanner` para llamar a `connectGatt` con
  transporte LE.
  **RF:** RF-1, RF-6.
  **Hecho cuando:** El controlador informa conectando, conectado y desconectado sin
  iniciar escritura prematuramente.

- [x] **T12. Implementar descubrimiento del servicio y característica** — En
  `BluetoothGattCallback`, ejecutar `discoverServices` al conectar y obtener el servicio
  `19b10000...` y la característica `19b10001...`.
  **RF:** RF-1, RF-5.
  **Hecho cuando:** El estado de escritura solo queda listo cuando ambos UUID existen y
  se informa claramente si falta alguno.

- [x] **T13. Implementar `sendBytes` compatible por versión** — Añadir la escritura de
  cualquier `ByteArray` mediante la API de Android 13+ y la API compatible para versiones
  anteriores, usando `WRITE_TYPE_DEFAULT`.
  **RF:** RF-2, RF-3, RNF-2.
  **Hecho cuando:** El método solo escribe con GATT y característica disponibles y
  compila para `minSdk 24` y `targetSdk 37`.

- [x] **T14. Propagar resultado de escritura y errores** — Conectar
  `onCharacteristicWrite`, desconexión y errores GATT con los eventos del flujo puro,
  evitando afirmar recepción de sensores.
  **RF:** RF-2, RF-3, RF-4.
  **Hecho cuando:** Una escritura exitosa produce confirmación, un error produce estado
  recuperable y la interfaz puede volver a habilitar el envío.

- [x] **T15. Implementar cierre y liberación GATT** — Añadir cierre explícito al
  desconectar, cancelar, abandonar la pantalla o destruir la composición.
  **RF:** RF-1, RF-4, RF-6, RNF-2.
  **Hecho cuando:** `close()` se ejecuta sin dejar callbacks ni conexiones activas y un
  nuevo ciclo puede comenzar sin reutilizar un GATT cerrado.

## Integración con la aplicación

- [x] **T16. Integrar `BleIoT` en `MainActivity`** — Crear una instancia compartida junto
  al scanner y pasarla explícitamente a `ValuesScreen`, conservando el flujo de permisos
  y navegación existente.
  **RF:** RF-1, RF-4, RF-6.
  **Hecho cuando:** `Login -> Configuration -> Values` sigue funcionando y la actividad no
  contiene composición de tramas ni callbacks GATT.

- [x] **T17. Añadir selección y conexión del Arduino en `ValuesScreen`** — Permitir
  seleccionar un dispositivo encontrado por la spec 001 y solicitar su conexión GATT.
  **RF:** RF-1, RF-6.
  **Hecho cuando:** Sin dispositivo encontrado no se puede iniciar conexión y, al
  seleccionarlo, se muestran los estados conectando, listo y error.

- [x] **T18. Crear panel de comando y valor hexadecimal** — Añadir campos separados para
  comando y valor, conservando el simulador existente sin mezclarlo con `/parking`.
  **RF:** RF-5, RF-6, RNF-3.
  **Hecho cuando:** El usuario puede introducir ambos bytes y ver la trama calculada sin
  que se escriba todavía en BLE.

- [x] **T19. Integrar validación y vista previa de trama** — Conectar las funciones puras
  al panel y mostrar errores de formato, rango o combinación antes del envío.
  **RF:** RF-5, RF-6.
  **Hecho cuando:** Una trama inválida muestra el motivo y no ejecuta `sendBytes`.

- [x] **T20. Bloquear controles sin conexión y durante envío** — Aplicar los estados de
  `ControlSendFlow` para deshabilitar campos o botón cuando no haya GATT listo o exista un
  envío activo.
  **RF:** RF-1, RF-4.
  **Hecho cuando:** La interfaz no permite pulsar enviar sin conexión ni iniciar un
  segundo envío mientras el primero está pendiente.

- [x] **T21. Mostrar progreso, confirmación y función ejecutada** — Renderizar mensajes
  breves para envío en curso, éxito, error y operación asociada: encender, apagar,
  parpadear LEDs o buzzer.
  **RF:** RF-2, RF-3, RF-4, RNF-1.
  **Hecho cuando:** Cada escritura produce exactamente un mensaje en español apropiado y
  el mensaje de éxito solo aparece tras `onCharacteristicWrite`.

- [x] **T22. Añadir textos localizados** — Incorporar en `strings.xml` etiquetas, ayuda,
  estados, errores y nombres de operaciones, sin textos BLE codificados directamente en
  composables.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-6, RNF-1.
  **Hecho cuando:** Todos los textos nuevos visibles están en español y cada estado del
  panel tiene un recurso correspondiente.

- [x] **T23. Liberar GATT desde Compose** — Conectar `BleIoT.close()` a
  `DisposableEffect` y a la navegación de regreso a configuración.
  **RF:** RF-1, RF-4, RF-6, RNF-2.
  **Hecho cuando:** Salir de `ValuesScreen` cierra la conexión y elimina callbacks sin
  afectar el repositorio de aparcamiento.

## Arduino y validación

- [ ] **T24. Adaptar la característica Arduino a tramas de cuatro bytes** — Modificar
  `Sensor_Proximidad_Comentado.ino` para recibir un arreglo de cuatro bytes sin cambiar
  los UUID del servicio y característica.
  **RF:** RF-3, RF-5.
  **Hecho cuando:** El sketch compila para UNO R4 WiFi y obtiene la trama completa antes
  de ejecutar una operación.

- [ ] **T25. Implementar `comprobarTrama` en Arduino** — Validar largo, cabecera, firma,
  comando y valor en ese orden, informando por Monitor Serie cada rechazo.
  **RF:** RF-5, RF-6.
  **Hecho cuando:** Las cuatro tramas válidas son aceptadas y las inválidas se rechazan
  con un motivo específico sin accionar actuadores.

- [ ] **T26. Implementar funciones físicas de actuadores** — Asociar las cuatro
  combinaciones a encendido, apagado, parpadeo LED y pitido, manteniendo apagado seguro
  al desconectar.
  **RF:** RF-3, RF-6, RNF-2.
  **Hecho cuando:** Cada trama válida genera únicamente su función física y la placa
  vuelve a estado seguro al perder conexión.

- [x] **T27. Crear dobles y pruebas del adaptador GATT** — Probar que no se escribe antes
  del descubrimiento, que se usan los UUID correctos, que se propagan callbacks y que el
  cierre libera recursos.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-6.
  **Hecho cuando:** Las pruebas del contrato pasan sin teléfono ni Arduino físico.

- [x] **T28. Ejecutar suite y compilación debug** — Ejecutar tests unitarios y
  `assembleDebug`, corregir cualquier fallo y verificar que no se agregaron dependencias.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5, RF-6.
  **Hecho cuando:** `testDebugUnitTest` y `assembleDebug` terminan con `BUILD SUCCESSFUL`.

- [ ] **T29. Validar manualmente las cuatro operaciones** — Conectar un teléfono físico
  al UNO R4 WiFi, enviar las cuatro tramas desde `ValuesScreen` y revisar Monitor Serie,
  LEDs y buzzer.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5, RF-6.
  **Hecho cuando:** Las cuatro operaciones funcionan, el botón queda bloqueado durante
  cada envío y se registra evidencia de éxito y de una trama inválida.

- [x] **T30. Revisar alcance, idioma, arquitectura y seguridad** — Inspeccionar los
  cambios finales para confirmar que no se implementó recepción Arduino, Firestore,
  cifrado ni almacenamiento fuera de alcance, y que `/parking` continúa separado.
  **RF:** RF-1, RF-2, RF-3, RF-4, RF-5, RF-6.
  **Hecho cuando:** La revisión confirma RNF-1, RNF-2 y RNF-3, la navegación funciona y
  no existen tests rojos ni cambios no autorizados.
