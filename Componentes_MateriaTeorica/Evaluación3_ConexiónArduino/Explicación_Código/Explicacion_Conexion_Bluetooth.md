# Explicación de la conexión Bluetooth entre Arduino y la aplicación

## Objetivo

La aplicación **Sensor de Proximidad** conecta Android con un Arduino **UNO R4 WiFi**
mediante Bluetooth Low Energy (BLE). El Arduino actúa como periférico y anuncia un
servicio GATT; el teléfono actúa como central, busca ese servicio, conecta y utiliza sus
características.

La implementación responde a la guía **TI3042_U3_ES_GUÍA**: integra una aplicación
móvil, un microcontrolador, sensores y actuadores, pero mantiene separadas las
responsabilidades de permisos, interfaz, protocolo y comunicación física.

La solución evolucionó desde una pantalla con valores simulados hasta una interfaz que
puede buscar el Arduino, establecer GATT, enviar controles y procesar notificaciones de
lectura. Esta evolución se refleja en la separación actual entre protocolo, scanner,
adaptador GATT y pantalla. El cifrado del contacto de seguridad pertenece al flujo de
datos de usuario, no al canal de control BLE.

## Permisos y flujo de acceso

`AndroidManifest.xml` declara permisos BLE para versiones antiguas y actuales, incluyendo
`BLUETOOTH_SCAN` y `BLUETOOTH_CONNECT`. `PermissionFlow.kt` calcula los permisos aplicables
según la versión de Android y `MainActivity.kt` solicita únicamente los que faltan.

Si el usuario rechaza un permiso, la app muestra el motivo y permite reintentar o abrir
Ajustes. No se fuerza la conexión ni se supone que Bluetooth esté disponible. Esto
protege la experiencia del usuario y evita llamadas BLE sin autorización.

## Búsqueda del Arduino

`BleConnectionFlow.kt` contiene lógica independiente de Android para normalizar el UUID,
validar condiciones, limitar el escaneo a un minuto, evitar dispositivos duplicados y
reducir eventos a estados de pantalla. Los UUID son:

```text
Servicio:       19b10000-e8f2-537e-4f6c-d104768a1214
Escritura:      19b10001-e8f2-537e-4f6c-d104768a1214
Notificación:   19b10002-e8f2-537e-4f6c-d104768a1214
```

`AndroidBleScanner.kt` adapta esa lógica a `BluetoothLeScanner`: comprueba BLE,
Bluetooth y permisos, crea un filtro por UUID, transforma cada resultado en
`FoundBleDevice` y detiene la búsqueda al terminar el plazo o al salir de la pantalla.

## Conexión GATT

`BleIoT.kt` define el contrato `BleIoT` con `connect`, `sendBytes` y `close`. Su
implementación `AndroidBleIoT`:

1. Obtiene el dispositivo por dirección BLE.
2. Ejecuta `connectGatt` usando transporte LE.
3. Espera la conexión y llama a `discoverServices`.
4. Busca el servicio y la característica de escritura por UUID.
5. Se declara `Ready` solo después de encontrar una característica escribible.
6. Suscribe la característica de notificación cuando el periférico la ofrece.
7. Informa cada resultado mediante `onCharacteristicWrite`.
8. Entrega lecturas mediante `onDataReceived` y libera GATT en `close`.

La app no muestra éxito antes de la confirmación de la pila BLE. Además, bloquea una
segunda escritura mientras hay otra pendiente.

## Interfaz y responsabilidades

`MainActivity.kt` coordina autenticación, permisos, navegación e inyección de los
adaptadores. `ValuesScreen.kt` muestra el UUID, dispositivos encontrados, estado GATT,
campos de comando/valor, vista previa de la trama y mensajes en español.

La interfaz no construye directamente objetos `BluetoothGatt`; esa tarea queda en el
adaptador. Del mismo modo, el flujo BLE no guarda datos en `/parking`, Firestore ni
evalúa por sí mismo el estado del sensor.

## Flujo para la defensa

```text
Autenticación → permisos BLE → ValuesScreen → búsqueda por UUID
→ selección del Arduino → connectGatt → discoverServices
→ característica encontrada → envío y/o notificaciones
```

Las pruebas de flujo, scanner y contrato GATT permiten comprobar esta lógica sin depender
siempre de hardware. La validación final requiere teléfono, Arduino anunciando el mismo
servicio y permisos concedidos.

## Límite de integración actual

Android ya busca la característica `19b10002...` y procesa notificaciones, pero
`Sensor_Proximidad_Comentado.ino` declara actualmente la característica de control
`19b10001...` y no publica todavía una característica de notificación. Por ello, la
búsqueda, conexión y envío están alineados; la recepción física de distancia necesita
que ambos extremos declaren y utilicen la característica de notificación.

## Relación con `parking`

El paquete `parking` no envía órdenes a los actuadores. Recibe valores que la pantalla
puede obtener del sensor BLE o modificar mediante el simulador, y los persiste en
Firestore como registros de aparcamiento, cambios bruscos y alertas. Por tanto, el envío
de datos hacia el Arduino pertenece exclusivamente a `bluetooth`; `parking` conserva el
historial y las notificaciones de la aplicación.
