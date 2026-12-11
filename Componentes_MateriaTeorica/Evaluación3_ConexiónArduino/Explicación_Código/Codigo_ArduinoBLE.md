# Código ArduinoBLE: `Sensor_Proximidad_Comentado.ino`

## Propósito

El sketch convierte el UNO R4 WiFi en un periférico BLE que recibe órdenes desde Android
y controla un sistema de proximidad. Combina un HC-SR04 con tres LEDs y un buzzer.

## Librería, pines y UUID

`#include <ArduinoBLE.h>` proporciona advertising, servicio GATT y características BLE.
TRIG usa D7, ECHO D6, los LEDs D2-D4 y el buzzer D5.

El servicio es `19B10000-E8F2-537E-4F6C-D104768A1214` y la característica de control es
`19B10001-E8F2-537E-4F6C-D104768A1214`. Esta última tiene lectura/escritura y capacidad
para cuatro bytes, coincidiendo con el protocolo de la aplicación.

## `setup()`

`setup()` inicia Serial, configura entradas y salidas, apaga los actuadores, inicia BLE,
define el nombre `ALARMA_DISTANCIA`, agrega la característica al servicio y comienza el
advertising. Si BLE no inicia, informa el error por el Monitor Serie.

## `loop()`

El Arduino espera un central BLE. Mientras el teléfono está conectado revisa escrituras,
procesa tramas y, si `sistemaActivo` es verdadero, mide la distancia y decide qué LED o
buzzer activar. Al perder conexión llama a `apagarTodo()`.

## `comprobarTrama()` y `procesarTrama()`

`comprobarTrama()` exige exactamente cuatro bytes, cabecera `0xA5`, XOR correcto y una
combinación autorizada:

| Comando | Valor | Acción |
|---:|---:|---|
| `0x10` | `0x01` | Encender |
| `0x10` | `0x02` | Apagar |
| `0x11` | `0x01` | Parpadear LEDs |
| `0x11` | `0x02` | Emitir pitido |

Si falla una validación, informa el motivo y no ejecuta una operación. Si es correcta,
`procesarTrama()` cambia el estado del circuito o llama a `parpadearLeds()` y
`emitirPitido()`.

## Sensor y actuadores

El sketch genera un pulso ultrasónico, mide el eco con `pulseIn`, calcula centímetros y
compara el resultado con los umbrales. La lógica de actuadores queda en Arduino, no en
la aplicación. Esto reduce la dependencia del teléfono durante la medición.

## Correspondencia con el receptor Android

Android tiene preparado el UUID `19b10002...` para notificaciones y el análisis de
lecturas. El sketch actual todavía no declara esa característica, no habilita
`BLENotify` ni publica una trama de distancia. Para completar Arduino → app habría que
añadir una característica notificable, habilitar su descriptor CCCD y enviar una trama
validada de cuatro bytes.

## Buenas prácticas y límites

El sketch valida antes de accionar, limita el tamaño, usa XOR, rechaza comandos no
permitidos, apaga al desconectar e informa por Serial. XOR detecta errores accidentales,
pero no cifra ni autentica: un tercero que conozca el protocolo podría fabricar una
trama válida. Esta limitación debe mencionarse en la defensa.

## Relación con la pantalla y el almacenamiento

`ValuesScreen.kt` es quien presenta las operaciones y entrega la trama ya validada al
adaptador `BleIoT`. El Arduino no conoce `parking`, Firestore ni las pantallas: solo
recibe comandos, valida y acciona pines.

Cuando la app almacena una distancia, lo hace por medio de `ParkingRepository`; esa
acción ocurre en Android y no constituye una respuesta enviada por el Arduino. Si la
distancia procede de una notificación, primero pasa por `parseIncomingSensorFrame` y
después puede ser mostrada o guardada según la interacción de la pantalla.
