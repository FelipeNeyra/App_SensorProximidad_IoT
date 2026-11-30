\[TABLE\]

> **Sobre el uso de IA:** pueden usarla para entender un error, pero la **bitácora** y los **checkpoints** (☐) son suyos: se explican al docente en voz alta y sin mirar la pantalla.

# 0\. Qué vamos a hacer hoy (y qué NO)

> **Para qué sirve esto en la vida real.** Así "hablan" una cerradura inteligente, un portón, un sistema de riego o un semáforo con su aplicación. Todos mandan **mensajes con una estructura** y el dispositivo revisa que el mensaje sea correcto antes de obedecer. Hoy descubren cómo se hace.

Lo básico de enviar un byte desde la app ya lo vieron en la sesión 9. Hoy lo hacemos bien: con estructura, validación y seguridad, que es la base del proyecto de la unidad.

Hoy sus placas Arduino son **cajas negras**: no saben qué hay adentro. Solo pueden ver **lo que entra** (los bytes que envían desde el celular) y **lo que sale** (la pantalla de puntos de la placa y el Monitor Serie). Con eso, y sin leer el código de la caja, van a **descubrir su protocolo** y después **escribir en Kotlin** la parte de la app que lo habla.

En la segunda mitad **se rompe el sello**: ustedes escriben el lado Arduino que recibe y valida las tramas.

Es lo mismo que se hace con un modelo de machine learning que no se puede abrir: se le hacen preguntas, se mide qué responde, se formula una teoría y se prueba con datos nuevos.

| **Hoy SÍ** | **Hoy NO (viene en las próximas sesiones)** |
| --- | --- |
| Enviar bytes desde Android hacia el Arduino | Que el Arduino envíe datos a la app (sesión siguiente) |
| Armar una trama con cabecera, comando, valor y firma | Que la app reciba datos del Arduino (sesión siguiente) |
| Validar los datos: en la app antes de enviar y en el Arduino al recibir | Cifrado, emparejamiento, Firebase u otras tecnologías |

# 1\. Las reglas del juego

**El ciclo del científico.** Cada prueba que hagan pasa por cuatro pasos y queda en la **bitácora** (sección 3):

1. **Hipótesis:** "Creo que si envío ... la caja hará ...." (se escribe **antes** de enviar)

2. **Experimento:** enviarlo.

3. **Observación:** qué hizo la pantalla de puntos y qué dijo el Monitor Serie.

4. **Conclusión:** ¿acerté? ¿qué aprendí sobre la caja?

**Tasa de aciertos.** Al final cuentan cuántas hipótesis acertaron: aciertos ÷ pruebas. Ganan **método** (probar con cabeza), no suerte: disparar bytes al azar baja su tasa.

**Sello de la caja.** El sketch CajaNegra\_BLE.ino se carga **sin leerlo**. Si lo abren a mirar, la dupla pierde la gracia del experimento.

**Pistas.** Hay una escalera de pistas (sección 3). Abren la siguiente **solo después de registrar 3 pruebas nuevas** con la pista anterior.

# 2\. Parte A — Montaje de la caja

> **Recordatorio.** En la sesión 9 conectaron el celular al Arduino con nRF Connect. Hoy hacemos lo mismo, pero la placa trae una sorpresa: su **pantalla de puntos (12×8 LED)** va a reaccionar a lo que ustedes le envíen. Esta guía es solo para **Arduino UNO R4 WiFi**. **Misión de este bloque:** dejar la caja cargada y conectada.

1. Abran CajaNegra\_BLE.ino en Arduino IDE. **Cambien solo** la línea NOMBRE\_CAJA por el número de su dupla (ej.: "CajaNegra-07"). No lean el resto.

2. Verifiquen que la librería **ArduinoBLE** esté instalada (la usaron en la sesión 9). Carguen el sketch.

3. Abran el **Monitor Serie a 9600**. Debe decir Caja negra lista: CajaNegra-07. **Dejen el Monitor Serie abierto toda la sesión**: es su instrumento de laboratorio.

4. En el celular, abran **nRF Connect** → \*Scan\* → busquen su caja → \*Connect\*. Abran el servicio 19b10000-… y la característica 19b10001-…. Verán la opción de escribir (\*Write\*) en hexadecimal.

**(Completado)** **Checkpoint A:** nRF Connect muestra la caja conectada y el Monitor Serie dice Conectado a: ….

# 3\. Parte B — Expedición 1: descubrir el protocolo

> **Recordatorio.** En la sesión 9 enviaron **un solo byte** (01 = enciende). Ahora la caja pide un **mensaje completo**, como una carta con sobre. Es como aprender un idioma sin diccionario: se prueban frases y se mira cómo reacciona el otro. **Misión de este bloque:** lograr que la pantalla muestre una carita enviando bytes a mano. Premio: la mejor tasa de aciertos de la sala.

## Sus herramientas

- **nRF Connect** (escribir bytes en hexadecimal a mano) y el **Monitor Serie** (la caja explica por qué rechaza).

- La **bitácora**. Copien esta tabla en su cuaderno o en un documento:

| **#** | **Hipótesis (antes de enviar)** | **Bytes enviados (hex)** | **Qué pasó (pantalla + Monitor Serie)** | **¿Acerté?** | **Conclusión** |
| --- | --- | --- | --- | --- | --- |
| Felipe | El Arduino mostrara un mensaje de recepción | A | El Arduino mando un número (41) | No | El Arduino hace un posible calculo con valores hexadecimales. |
| Constanza | Devolverá un valor aleatorio | 00001000 | Imprimió el mismo valor como mensaje | No | El Arduino no puede procesar valores binarios. |
| Leandro | Devolverá una señal lumínica | C | El Arduino mando un número (43) | Si | El Arduino responde mediante señales visuales a cualquier dato recibido. |

- Para todos los envíos, se imprimió una letra X en rojo en los LEDs integrados del Arduino.

## Hitos de la expedición

| **Hito** | **Meta** | **✔** |
| --- | --- | --- |
| **1** | La caja dice ACEPTADA al menos una vez | **✔** |
| **2** | Mostrar una carita y apagar la pantalla a voluntad | **✔** |
| **3** | Hacer que la pantalla parpadee exactamente 3 veces | X |
| **4** | Descubrir qué hace el comando 03 (con dos valores distintos) | X |

## Escalera de pistas

Las pistas están en el **Anexo** al final. El docente las entrega de a una, solo después de que registren 3 pruebas nuevas con la pista anterior.

**(Completo)** **Checkpoint B:** muestren al docente su bitácora con al menos 10 pruebas, su tasa de aciertos y los hitos 1 a 3.

# 4\. Parte C — Poniéndole nombre a lo que descubrieron

> **Recordatorio.** Ya descubrieron cómo habla la caja. Ahora le ponemos nombre a cada parte para poder explicárselo a la app. Piensen en una **carta**: la **cabecera** es el sobre con el nombre (¿es para mí?), el **comando** es lo que pide la carta, el **valor** es cuánto o cuál, y la **firma** es el sello que muestra que nadie la alteró. **Misión de este bloque:** completar las dos tablas con lo que descubrieron.

Lo que armaron a mano se llama **trama** (un paquete de bytes con una estructura acordada). Completen con **sus** hallazgos:

| **Parte de la trama** | **Posición** | **Qué hace** | **Qué descubrieron (valores)** |
| --- | --- | --- | --- |
| **Cabecera** | 1.er byte | Identifica que la trama es para esta caja | A5 |
| **Comando** | 2.º byte | Qué acción pedir | 01 |
| **Valor** (carga útil) | 3.er byte | El dato de la acción | 01 |
| **Firma** (checksum) | 4.º byte | Comprueba que la trama no llegó alterada | 00 |

| **Comando** | **Qué hace** | **Valores que acepta** |
| --- | --- | --- |
| 01 | Muestra figuras en LEDs | (00 – 01), (03 - 02) |
| 02 | Hace parpadeos y efectos intermitentes en LEDs | (03 - 01) |
| 03 | Permite realizar animaciones en el panel de LEDs | (01 – 02) |

**(Completo)** **Checkpoint C:** expliquen en una frase para qué sirve cada una de las cuatro partes de la trama.

# 5\. Parte D — Expedición 2: que su app hable el protocolo

> **Recordatorio.** Hasta aquí enviaron los bytes **a mano** desde nRF Connect. Ahora la app hará ese trabajo por ustedes: es una **fábrica de cartas** que arma la trama correcta cada vez. **Misión de este bloque:** que su app dibuje una carita en la pantalla de la caja. Si funciona en nRF Connect y en su app, entendieron el protocolo.

Ahora cada trama que probaron a mano la va a construir **su app Android**. Trabajen sobre el proyecto Compose de la sesión 9 (el que ya escanea, conecta y escribe en la característica).

> **Si su app todavía no conecta:** sigan la **Ruta sin celular** (sección 8). No se queden esperando: igual pueden completar Protocolo.kt y probarlo.

## D.1 Archivo nuevo \`Protocolo.kt\`

Completen los TODO con **lo que descubrieron** (su bitácora y la tabla de la Parte C):

> object Protocolo {
>
> // TODO 1-4: completen con SUS hallazgos
>
> const val CABECERA = 0x00
>
> const val CMD\_PANTALLA = 0x00
>
> const val CMD\_PARPADEO = 0x00
>
> const val CMD\_ANIMACION = 0x00
>
> /\*\* Firma de integridad de una trama. \*/
>
> fun firma(comando: Int, valor: Int): Int {
>
> TODO("5: ¿cómo se calcula el último byte?")
>
> }
>
> /\*\* Arma la trama lista para enviar, o devuelve null si los datos no son válidos. \*/
>
> fun trama(comando: Int, valor: Int): ByteArray? {
>
> if (comando !in 0..0xFF || valor !in 0..0xFF) return null
>
> TODO("6: armar la trama completa en el orden correcto")
>
> }
>
> }
>
> /\*\* Convierte bytes a texto hexadecimal para mostrarlos: "A5 01 ..." \*/
>
> fun ByteArray.aHex(): String = joinToString(" ") { "%02X".format(it) }

**(Completo)** **Checkpoint D1:** expliquen por qué trama() devuelve null en vez de armar cualquier cosa (pista: **la app también valida; no se confía solo en el receptor**): Devuelve null debido a que la función valida que el comando ingresado y la composición del valor proporcionado sean correctos en base a los valores hexádecimales. De no ser correcto, enviara un valor null.

## D.2 Validar en el origen

Agreguen a Protocolo una función que rechace valores que la caja igual rechazaría (usen su tabla de comandos de la Parte C):

> /\*\* true si el valor tiene sentido para ese comando. \*/
>
> fun valorValido(comando: Int, valor: Int): Boolean {
>
> // TODO 7: según SUS hallazgos, ¿qué rango acepta cada comando?
>
> return false
>
> }

Y úsenla en trama() para devolver null cuando el valor no sirva.

## D.3 Dos cambios en \`BleIoT.kt\`

Reemplacen la función enviar(valor: Int) de la sesión 9 por estas dos. La primera envía **cualquier arreglo de bytes**; la segunda conserva el comportamiento anterior:

> fun enviarBytes(datos: ByteArray) {
>
> val g = gatt ?: return
>
> val c = caracteristica ?: return
>
> if (Build.VERSION.SDK\_INT >= Build.VERSION\_CODES.TIRAMISU) {
>
> g.writeCharacteristic(c, datos, BluetoothGattCharacteristic.WRITE\_TYPE\_DEFAULT)
>
> } else {
>
> @Suppress("DEPRECATION")
>
> run {
>
> c.value = datos
>
> c.writeType = BluetoothGattCharacteristic.WRITE\_TYPE\_DEFAULT
>
> g.writeCharacteristic(c)
>
> }
>
> }
>
> }
>
> fun enviar(valor: Int) = enviarBytes(byteArrayOf(valor.toByte()))
>
> **Experimento rápido:** antes de seguir, envíen el viejo ble.enviar(1) de la sesión 9 a su caja nueva. ¿Qué dice el Monitor Serie? ¿Por qué lo que antes funcionaba ya no funciona?

## D.4 Un panel de pruebas en Compose

Creen PanelProtocolo.kt. Les permite enviar **cualquier** comando y valor (en hexadecimal) y ver exactamente qué bytes salieron:

> import androidx.compose.foundation.layout.\*
>
> import androidx.compose.material3.\*
>
> import androidx.compose.runtime.\*
>
> import androidx.compose.ui.Modifier
>
> import androidx.compose.ui.unit.dp
>
> @Composable
>
> fun PanelProtocolo(ble: BleIoT) {
>
> var comando by remember { mutableStateOf("01") }
>
> var valor by remember { mutableStateOf("01") }
>
> var ultimo by remember { mutableStateOf("Aún no se ha enviado nada") }
>
> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
>
> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
>
> OutlinedTextField(
>
> value = comando, onValueChange = { comando = it },
>
> label = { Text("Comando (hex)") },
>
> singleLine = true, modifier = Modifier.weight(1f)
>
> )
>
> OutlinedTextField(
>
> value = valor, onValueChange = { valor = it },
>
> label = { Text("Valor (hex)") },
>
> singleLine = true, modifier = Modifier.weight(1f)
>
> )
>
> }
>
> Button(
>
> enabled = ble.estado == EstadoBle.LISTO,
>
> onClick = {
>
> val c = comando.toIntOrNull(16)
>
> val v = valor.toIntOrNull(16)
>
> val datos = if (c != null && v != null) Protocolo.trama(c, v) else null
>
> if (datos == null) {
>
> ultimo = "Trama no válida: no se envía"
>
> } else {
>
> ble.enviarBytes(datos)
>
> ultimo = "Enviado: ${datos.aHex()}"
>
> }
>
> }
>
> ) { Text("Enviar trama") }
>
> Text(ultimo, style = MaterialTheme.typography.bodyMedium)
>
> }
>
> }

Muéstrenlo dentro de PantallaBle(), bajo el bloque if (ble.estado == EstadoBle.LISTO):

> if (ble.estado == EstadoBle.LISTO) {
>
> PanelProtocolo(ble)
>
> // ... el resto igual ...
>
> }

## D.5 Prueba final

Con la app conectada: envíen **carita**, **corazón**, **parpadeo ×3** y **apagar pantalla**. En cada caso el Monitor Serie debe decir ACEPTADA.

**(Completo)** **Checkpoint D:** muestren al docente su app dibujando una carita en la pantalla de la caja y explican, sin mirar, qué bytes salen y por qué.

# 5b. Parte F — Se rompe el sello: escriban la caja (recepción en Arduino)

> **Recordatorio.** Hasta ahora la caja venía hecha y ustedes solo le escribían. Ahora ustedes son el **cartero que recibe y abre la carta**: leer los bytes, revisar el sobre (cabecera), el sello (firma) y el pedido (comando y valor). Es lo mismo que descubrieron, pero escrito en código de Arduino. **Misión de este bloque:** que su Arduino acepte lo correcto y rechace lo incorrecto diciendo por qué.

Hasta ahora el Arduino era un misterio. Ahora **ustedes** programan lo que hace: recibir los bytes, validarlos y ejecutar la acción.

1. Abran MiCaja\_BLE.ino. Cambien NOMBRE\_CAJA (ej.: "MiCaja-07"). **Esto reemplaza la caja negra en su placa.**

2. Completen los **TODO** con **su tabla de la Parte C** (cabecera, comandos, valores, firma). Ya viene resuelto lo de BLE, la pantalla de puntos y el Monitor Serie. Escriben solo procesarTrama().

3. Orden de validación recomendado: **largo → cabecera → firma → comando → rango del valor**. Cada rechazo debe decir por qué.

4. Cárguenlo y envíen tramas desde **su app** (o nRF Connect). El Monitor Serie debe mostrar ACEPTADA o RECHAZADA con el motivo correcto.

5. Si se traban: pueden **abrir el sello** (CajaNegra\_BLE.ino) solo **después de intentarlo** y comparar su versión con la original.

**Ideas clave de la recepción serial en Arduino:**

| **Paso** | **Qué hace el Arduino** |
| --- | --- |
| Leer | Toma los bytes que llegaron a la característica |
| Validar | Revisa largo, cabecera, firma y rango **antes** de actuar |
| Actuar | Ejecuta la acción solo si todo es válido |
| Informar | Deja registro en el Monitor Serie |

**(Completo)** **Checkpoint F:** su Arduino acepta las tramas válidas y rechaza las inválidas con el motivo correcto, desde su app.

> **Tiempo:** si falta tiempo, prioricen largo, cabecera y el comando de pantalla. El resto se completa en casa.

# 6\. Parte E — Autoprueba: ¿mi código reproduce lo que descubrí a mano?

Usen su bitácora como **conjunto de prueba** (en ML se llama \*datos de validación\*): lo que aceptó la caja a mano debe coincidir con lo que genera su código. Agreguen esto a Protocolo.kt:

> fun autoprueba(): List<String> {
>
> // Cada caso: comando, valor, y los bytes (en hex) que ustedes enviaron A MANO y la caja ACEPTÓ.
>
> val casos = listOf(
>
> Triple(0x00, 0x00, "COMPLETEN con los bytes de su bitácora"),
>
> Triple(0x00, 0x00, "COMPLETEN con los bytes de su bitácora"),
>
> Triple(0x00, 0x00, "COMPLETEN con los bytes de su bitácora"),
>
> )
>
> return casos.map { (c, v, esperado) ->
>
> val obtenido = Protocolo.trama(c, v)?.aHex()
>
> if (obtenido == esperado) "OK $c/$v" else "FALLA $c/$v esperado=$esperado obtenido=$obtenido"
>
> }
>
> }

Llámenla desde un botón o al abrir la pantalla y revisen el resultado en **Logcat** (Log.d("CajaNegra", linea), como vieron en la sesión 6).

**(Completo)** **Checkpoint E:** al menos 3 casos en OK.

# 7\. El examen sorpresa (datos nuevos)

> **Recordatorio.** Aquí se comprueba si entendieron la regla o solo adivinan. Un buen ingeniero **predice antes de probar**. **Misión de este bloque:** acertar la mayor cantidad de predicciones contra su propia caja.

Antes de enviar nada, **predigan** qué hará la caja con cada trama. Después envíenlas contra **su propia caja** (MiCaja\_BLE) con nRF Connect, porque su trama() no arma las inválidas a propósito. Anoten su tasa de aciertos.

| **Trama (hex)** | **Mi predicción** | **Lo que pasó** | **¿Acerté?** |
| --- | --- | --- | --- |
| A5 02 03 01 | Va a parpadear | Parpadeó | Si |
| A5 01 05 04 | Va a aparecer un corazón | Fue rechazado | No |
| A5 01 00 00 | Va a aparcer una cara | Fue rechazado | No |
| A5 01 02 03 | Va a iluminar todo el panel | Aparece un corazón | No |
| A5 02 00 02 | Va a realizarse una animación | Fue rechazado | No |
| A6 01 01 00 | Va a parecer un símbolo de Tick | Aparece una cara feliz | No |

Tasa de aciertos del examen: 1 / 6.

# 8\. Seguridad: lo que ya aplicaron sin darse cuenta

Cada elemento de la trama frena un problema distinto:

| **Elemento** | **Qué frena** |
| --- | --- |
| Largo fijo y cabecera | Datos al azar o enviados por una app ajena |
| Firma (checksum) | Bytes alterados o corrompidos al viajar |
| Rango de valores | Valores que la caja nunca debió aceptar (validación de entradas) |
| Validar también en la app | Errores del usuario antes de gastar un envío |

**Pregunta para pensar:** ustedes descubrieron la regla de la firma con unas pocas pruebas. Si una persona malintencionada observa unas cuantas tramas de su proyecto, ¿podría fabricar una válida? ¿Qué falta para que la caja pueda decir "esta trama viene de **mi** app y de nadie más"? (La respuesta se construye en las próximas sesiones, junto con las recomendaciones de la familia ISO 27000.)

**Checkpoint seguridad:** nombren una protección que su protocolo SÍ tiene y una que NO tiene.

\- Si tiene: Validación de composición de tramas.

\- No tiene: Evaluación de valores y tipo de datos ingresado.

# 8b. Parte G — Su proyecto: la primera trama

> **Recordatorio.** Todo lo de hoy sirve para el proyecto de su dupla en esta unidad: una app que **controla y monitorea** su prototipo. **Misión de este bloque:** decidir cómo le hablará su app a su Arduino (qué comando, qué valores y qué rechazar).

Todo lo de hoy es la base del proyecto de su dupla en esta unidad (app que **controla y monitorea** su prototipo). Definan, en una tabla, la primera trama de **su** proyecto:

\[TABLE\]

| **Pregunta** | **Mi respuesta** |
| ¿Qué actuador o sensor controlará mi app?	| - Se controlará el sensor *Sensor ultrasónico HC SR04* para prender o apagar el sistema. - Se controlarán el resto de los sensores (LEDs y Buzzer) para verificar el envío de datos correctamente. |
| ¿Qué comando y qué valores? (ej.: 01 = regar, valor 00/01) |	- A5 10 00 01: Enciende el circuito. - A5 10 00 02: Apaga todo el circuito. - A5 11 00 01: Hace parpadear LEDs. - A5 11 00 02: Emite un pitido de 1s mediante Buzzer. |
| ¿Qué valores debe rechazar el Arduino? |	Cualquier trama que no se encuentre entre las registradas como opciones validas. |
| ¿Cuál de las dos apps de la dupla seguirá como base? |	Ninguna, debe actualizarse la aplicación ya desarrollada en la Unidad 2. |


**\*\*Completo\*\* Checkpoint G:** muestren su tabla al docente.

# 9\. Ruta sin celular o sin placa

| **Situación** | **Qué hacer** |
| --- | --- |
| La app no conecta | Completen Protocolo.kt y autoprueba() (Parte E): se pueden probar en play.kotlinlang.org ([https://play.kotlinlang.org](https://play.kotlinlang.org)) sin Android ni Bluetooth. Luego usen la app de su compañero de dupla. |
| El emulador no ve Bluetooth | Es normal: no tiene radio. Usen celular físico o la ruta anterior |
| No hay placa para la dupla | Se unen a otra dupla como "equipo de análisis": formulan hipótesis, la otra dupla ejecuta |
| El celular no tiene nRF Connect | Se instala desde la tienda (gratis). Si no se puede, usen la app del compañero |

# 10\. Si algo falla

| **Síntoma** | **Causa probable** | **Solución** |
| --- | --- | --- |
| No aparece la caja | Sketch no cargado o Bluetooth apagado | Revisar Monitor Serie; probar con nRF Connect |
| Aparecen varias cajas | Mismo nombre | Cada dupla usa su número en NOMBRE\_CAJA |
| Siempre largo incorrecto | Se está enviando un solo byte (el viejo enviar) o un largo equivocado | Revisar cuántos bytes salen en el panel |
| nRF Connect no deja escribir varios bytes | Formato incorrecto | Ingresar en hexadecimal, sin prefijo 0x, bytes juntos o separados por espacio |
| Conecta una vez y luego no | Conexión anterior no cerrada | Apagar y encender Bluetooth del celular; revisar cerrar() |
| Aparece "No se encontró la característica" | UUID distinto | Comparar con los de la sesión 9 (no cambiaron) |
| Algo raro tras recargar el sketch | Android guarda en caché los servicios | Apagar y encender Bluetooth del celular |

# 11\. Entregable de hoy

- Bitácora con al menos 10 pruebas y su tasa de aciertos.

- Tabla de la trama y de comandos (Parte C).

- App que envía tramas válidas y Protocolo.kt (la autoprueba() puede quedar de tarea).

- MiCaja\_BLE.ino con procesarTrama() funcionando.

**Puente a la próxima sesión:** hoy el celular le envió información al Arduino y el Arduino la recibió y validó. Falta el camino de vuelta: que el **Arduino envíe datos** al celular y que la app los **reciba**.

# Anexo · Escalera de pistas

Uso del docente: se entrega **una pista a la vez**, solo después de que la dupla registre 3 pruebas nuevas con la pista anterior. Pueden imprimirse y recortarse.

## Pista 1

La caja **habla** por el Monitor Serie cuando rechaza algo. Cada mensaje de rechazo es una pista sobre **qué parte de su envío está mal**. Léanlos como si fueran la respuesta de un examen.

## Pista 2

Todas las tramas tienen el **mismo largo**, y está entre 3 y 5 bytes. Prueben con cada largo y vean cómo cambia el mensaje de rechazo.

## Pista 3

El **primer byte** es siempre el mismo (un "sello" de la caja). En hexadecimal **empieza con la letra A**: solo hay 16 candidatos (A0 a AF). ¿En qué orden los probarían? ¿Pueden eliminar varios con una sola idea?

## Pista 4

El **segundo byte** elige la **acción** (usa números chicos, entre 01 y 03). El **tercer byte** es el **valor** que acompaña a la acción.

## Pista 5

El **último byte** es una **firma** calculada con los bytes anteriores. Si la firma no coincide, la caja rechaza la trama aunque todo lo demás esté bien. Prueben el mismo comando con distintos valores y comparen qué firma funciona en cada caso.

## Pista 6 (solo si están realmente atascados)

La firma se calcula con una operación bit a bit muy usada en comunicaciones, que en Kotlin se escribe xor. Combinen el **segundo y el tercer byte**.