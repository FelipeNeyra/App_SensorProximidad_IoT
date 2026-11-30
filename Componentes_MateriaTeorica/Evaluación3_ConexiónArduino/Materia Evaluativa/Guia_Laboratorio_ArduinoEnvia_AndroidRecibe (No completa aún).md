[TABLE]

> **Sobre el uso de IA:** pueden usarla para entender un error, pero la **bitácora** y los **checkpoints** (☐) son suyos: se explican al docente en voz alta y sin mirar la pantalla.

# 0. Qué vamos a hacer hoy (y qué NO)

> **Para qué sirve esto en la vida real.** Un sensor de temperatura, una balanza o un medidor de agua no esperan que alguien les pregunte: **avisan solos** cuando tienen un dato. Su app tiene que escuchar, revisar que el mensaje sea de verdad del dispositivo y descartar lo que llegue dañado.

La sesión anterior fue en un solo sentido: **celular → Arduino**. Hoy cerramos el circuito con el camino de vuelta: **Arduino → celular**. Con esto su proyecto ya puede **controlar** (enviar órdenes) y **monitorear** (recibir lecturas).

La caja de hoy es otra caja negra, pero ahora **ella habla**: cada segundo manda una trama al celular. Ustedes la escuchan, descubren qué dice, escriben la parte de la app que la entiende y después **rompen el sello** para escribir la caja ustedes mismos.

| **Hoy SÍ** | **Hoy NO** |
|------------------------------------|------------------------------------|
| Escuchar lo que envía el Arduino (notificaciones BLE) | Cifrado, reconexión automática y almacenamiento de datos (están en el laboratorio «Preparando la evaluación») |
| Usar la misma trama de 4 bytes de la sesión anterior, ahora en sentido contrario | Cambiar el protocolo que ya descubrieron |
| Validar en la app lo que llega (largo, cabecera, firma, tipo) | Gráficos, bases de datos o historial de lecturas |
| Escribir en Arduino el envío de la trama | Sensores nuevos: usamos el pin A0 que ya conocen |

# 1. Las reglas del juego

Es el mismo ciclo del científico de la sesión anterior: **hipótesis → experimento → observación → conclusión**, todo en la **bitácora**. La **tasa de aciertos** es aciertos ÷ pruebas.

**Sello de la caja.** El sketch CajaEmisora_BLE.ino se carga **sin leerlo**. Si lo abren, pierden la gracia del experimento.

**Pistas.** No hace falta pedirlas: si pasan **5 minutos sin avanzar**, abren la siguiente pista del Anexo. Si a los **15 minutos** de la Parte B no completaron el hito 1, abren la **Ayuda directa** del Anexo y siguen con la Parte C. Quedarse atascados no suma nada: lo importante de hoy es la app.

> **Reloj de hoy (referencia):** Parte A, 10 min · Parte B, **máximo 15 min** · Parte C, 5 min · Parte D, 30 min · Parte E, 10 min · Parte F, 20 min · Parte G, 5 min.

# 2. Parte A — Montaje de la caja emisora

> **Misión de este bloque:** dejar la caja cargada y verla "hablar" en nRF Connect.

1.  Abran CajaEmisora_BLE.ino en Arduino IDE. **Cambien solo** NOMBRE_CAJA por el número de su dupla (ej.: "Emisora-07"). No lean el resto.

2.  Carguen el sketch. Abran el **Monitor Serie a 9600**: debe decir Caja emisora lista: Emisora-07.

3.  En el celular: **nRF Connect → Scan →** su caja **→ Connect**.

4.  Esta vez la caja tiene **dos** características dentro del servicio 19b10000-…:

-   19b10001-… es la de siempre (la app **escribe** aquí).

-   19b10002-… es la nueva (el Arduino **envía** por aquí).

5.  En la 19b10002-… toquen el ícono de **flechas hacia abajo** (*Notify* / "suscribirse"). Desde ese momento nRF Connect muestra un valor nuevo **cada segundo**.

**Cómo leer lo que muestra nRF Connect.** El valor aparece pegado, en hexadecimal, y casi siempre empieza con 0x. Se separa **de a dos caracteres**, cada par es un byte:

| **Lo que muestra nRF Connect** | **Separado en bytes** |
|--------------------------------|-----------------------|
| 0xA5108090                     | A5 · 10 · 80 · 90     |
| 0xA5110514                     | A5 · 11 · 05 · 14     |

Si no ven ese formato, toquen el valor o el menú de la característica y elijan **HEX** (o *Byte array*) en vez de texto.

**(Completado)** **Checkpoint A:** nRF Connect muestra valores que cambian cada segundo y el Monitor Serie dice Trama enviada n.o ….

# 3. Parte B — Expedición 1: reconocer la trama (máximo 15 minutos)

> **Misión de este bloque:** comprobar que lo que llega es **la misma trama de 4 bytes** de la sesión anterior, ahora en sentido contrario, y encontrar qué tiene de distinto. No hay que inventar un protocolo nuevo: hay que **reconocerlo**.

## Trama modelo (resuelta)

Tomen esta trama como ejemplo y comprueben que entienden cada byte antes de mirar las suyas:

| **Byte** | **Valor** | **Qué es** | **Cómo lo sé** |
|--------|--------|-------------------------|--------------------------------|
| 1.º | A5 | **Cabecera** | Es el mismo "sello" de la sesión anterior |
| 2.º | 10 | **Tipo** (qué se está informando) | Cambia entre 10 y 11 |
| 3.º | 80 | **Valor** | Un número de 0 a 255 (80 hex = 128) |
| 4.º | 90 | **Firma** | 10 xor 80 = 90. Calza, la trama es buena |

*Ejemplo de trama dañada:* A5 10 80 91. La firma debería ser 90 y llegó 91: **no calza**, se descarta.

## Bitácora de observación

Copien esta tabla. Anoten **12 tramas seguidas** y revisen cada una contra el modelo:

| **\#** | **Bytes recibidos (hex)** | **¿Empieza con A5?** | **Tipo** | **Valor** | **¿La firma calza? (tipo xor valor)** |
|-------|----------------|--------------|-------|-------|-----------------------|
| 1 | A5117767 | Si | 11 | 77 | 67, Si calza. |
| 2 | A5104B5B | Si | 10 | 4B | 5B, Si calza. |
| 3 | A5104C5C | Si | 10 | 4C | 5C, Si calza. |
| 4 | A511D0C1 | Si | 11 | D0 | C1, Si calza. |
| 5 | A5110111 | Si | 11 | 01 | 11, Si calza. |
| 6 | A511OC1D | Si | 11 | OC | 1D, Si calza. |
| 7 | A5113928 | Si | 11 | 39 | 28, Si calza. |
| 8 | A5114554 | Si | 11 | 45 | 54, Si calza. |
| 9 | A5115041 | Si | 11 | 50 | 41, Si calza. |
| 10 | A5104C71 | Si | 10 | 4C | 71, Si calza. |
| 11 | A5116777 | Si | 11 | 67 | 77, Si calza. |
| 12 | A5116B7D | Si | 11 | 6B | 7D, Si calza. |

## Hitos

| **Hito** | **Meta** | **✔** |
|----------|-----------------------------------------------------|----------|
| **1** | Completar la bitácora: separar los 4 bytes de cada trama y comprobar la cabecera y la firma | **✔** |
| **2** | Descubrir qué mide cada tipo: uno **sube de uno en uno** y el otro cambia **si tocan o tapan el pin A0** | **✔** |
| **3** | Encontrar las tramas **dañadas**: ¿cada cuántas llegan? | **✔** |
| **4** | **Predecir** el valor de la próxima trama del tipo "contador" antes de que llegue | **✔** |

Predicción: La trama próxima suele variar entre valores que aumentan el Byte 3.º (Valor) de forma incremental con un valor de firma cercano al Valor. Aunque los valores expuestos suelen variar entre valores solo numéricos y algunos con letras incluidas.

-   Ejemplo: Si la última trama fue A5116B7D, la siguiente será A5115448.

## Escalera de pistas

Las pistas están en el **Anexo** al final. Se abre **una cada 5 minutos sin avance**, sin pedirla. A los 15 minutos, la **Ayuda directa** les entrega la tabla completa para pasar a la Parte C.

**(Completo)** **Checkpoint B:** muestren su bitácora de 12 tramas con los hitos 1 a 3 y su respuesta del hito 4. Si usaron la Ayuda directa, díganlo: no pasa nada.

# 4. Parte C — Poniéndole nombre a lo que descubrieron

Completen con **sus** hallazgos:

| **Parte de la trama** | **Posición** | **Qué contiene** | **Valores que descubrieron** |
|--------------------|------------|---------------|--------------------------|
| **Cabecera** | 1.er byte |  |  |
| **Tipo** | 2.º byte |  |  |
| **Valor** | 3.er byte |  |  |
| **Firma** | 4.º byte |  |  |

| **Tipo** | **Qué mide o cuenta** | **Rango del valor** |
|----------|-----------------------|---------------------|
|          |                       |                     |
|          |                       |                     |

☐ **Checkpoint C:** expliquen en una frase qué diferencia hay entre esta trama y la que **ustedes enviaban** la sesión anterior.

# 5. Parte D — Expedición 2: que su app escuche

> **Misión de este bloque:** que la app muestre las lecturas válidas, cuente las descartadas y diga por qué las descartó.

## D.1 Archivos que reciben

1.  **Reemplacen** BleIoT.kt por el de hoy (ya resuelto). Es el mismo controlador de la sesión anterior, con la parte nueva de **escuchar**. Las novedades están marcadas con NUEVO; léanlas, pero no hay que modificarlas.

2.  **Agreguen** Entrada.kt (lo completan ustedes) y PanelLecturas.kt (ya resuelto).

> **Idea clave: suscribirse.** En BLE, para que el Arduino envíe sin que se lo pidan, la app le dice *«avísame cada vez que tengas un dato nuevo»*. Eso se llama **suscribirse a notificaciones**. Es lo que hicieron con el ícono de flechas en nRF Connect; ahora lo hace la app sola, en suscribir().

## D.2 Completar Entrada.kt

Abran Entrada.kt y resuelvan los TODO con **su** tabla de la Parte C. Reutilicen lo que ya tienen en Protocolo.kt (CABECERA y firma()): **no copien la regla otra vez**.

Orden recomendado: **largo → cabecera → firma → tipo**. Cada descarte debe decir **por qué**.

> **Pista de Kotlin:** un Byte va de −128 a 127. 0xA5 sería negativo. Para trabajar con valores de 0 a 255, usen bytes\[1\].toInt() and 0xFF.

## D.3 Mostrar las lecturas

En PantallaBle(), dentro del bloque if (ble.estado == EstadoBle.LISTO), agreguen **debajo** del PanelProtocolo:

> if (ble.estado == EstadoBle.LISTO) {
>
> PanelProtocolo(ble)
>
> PanelLecturas(ble) // NUEVO
>
> // ... el resto igual ...
>
> }

## D.4 Prueba

Conecten su app a la **Caja Emisora**. Deben ver cómo suben los contadores. Revisen:

-   ¿Cuántas tramas **válidas** y cuántas **descartadas** llevan después de 30 segundos?

-   ¿Coincide con lo que descubrieron en el hito 3?

-   Muevan o tapen lo que tengan en A0: ¿cambia la lectura en la app?

☐ **Checkpoint D:** su app muestra lecturas válidas y descarta las dañadas **diciendo el motivo**. Expliquen, sin mirar, qué hace cada if de interpretar().

# 6. Parte E — Examen sorpresa (datos nuevos)

Antes de probar, **predigan** qué dirá interpretar() con estas tramas. Verifiquen con la **autoprueba**: pueden agregar cada una a una lista de casos y ver el resultado en **Logcat** (Log.d("CajaNegra", …)), o hacerlo en play.kotlinlang.org (https://play.kotlinlang.org) si su celular no conecta.

| **Trama recibida (hex)** | **Mi predicción** | **Resultado real** | **¿Acerté?** |
|------------------------|------------------|-------------------|------------|
| A5 10 80 90              |                   |                    |              |
| A5 11 05 14              |                   |                    |              |
| A5 10 80 91              |                   |                    |              |
| A6 10 80 90              |                   |                    |              |
| A5 10 80                 |                   |                    |              |
| A5 12 05 17              |                   |                    |              |

Tasa de aciertos del examen: \_\_\_\_\_\_ / 6.

☐ **Checkpoint E:** explicar por qué las tres últimas se descartan y cuál es el motivo exacto de cada una.

# 7. Parte F — Se rompe el sello: escriban la caja que habla

> **Misión de este bloque:** que **su** Arduino arme y envíe las tramas, y que su app (la de la Parte D) las entienda.

1.  Abran MiEmisora_BLE.ino y cambien NOMBRE_CAJA (ej.: "MiEmisora-07"). **Esto reemplaza la caja negra en su placa.**

2.  Completen los TODO con **su tabla de la Parte C**. Lo que ya viene resuelto: BLE, el ritmo de un envío por segundo, la lectura de A0 y el Monitor Serie. Ustedes escriben solo enviarTrama():

-   armar los 4 bytes (cabecera, tipo, valor, firma),

-   enviarlos con writeValue.

3.  Carguen el sketch, conecten **su app** y comparen: el Monitor Serie debe mostrar lo mismo que la app marca como recibido.

4.  La función enviarTrama() ya se encarga de **dañar la firma a propósito** de vez en cuando (corromper). Su app tiene que descartar esas tramas.

5.  Si se traban, pueden **abrir el sello** (CajaEmisora_BLE.ino) solo **después de intentarlo** y comparar.

| **Paso** | **Qué hace el Arduino al enviar** |
|-------------|-----------------------------------------------------------|
| Medir | Lee el pin A0 y lo reduce a un byte (0 a 255) |
| Armar | Pone cabecera, tipo, valor y firma en el orden acordado |
| Enviar | Escribe los 4 bytes en la característica de entrada: BLE avisa al celular |
| Informar | Deja registro en el Monitor Serie |

☐ **Checkpoint F:** su app muestra las lecturas de **su** placa y descarta las tramas dañadas.

> **Si falta tiempo:** prioricen armar el arreglo de 4 bytes y enviarlo. La firma y el rango se pueden completar en casa.

# 8. Seguridad: lo que ya aplicaron sin darse cuenta

| **Elemento** | **Qué frena** |
|-------------------------|-----------------------------------------------|
| Largo fijo y cabecera | Datos al azar o de un dispositivo ajeno |
| Firma | Bytes alterados o corrompidos al viajar |
| Descartar en vez de mostrar | Que un dato dañado llegue a la pantalla o accione algo |
| Validar **también en la app** | Confiar a ciegas en lo que llega: el receptor **siempre** valida |

**Pregunta para pensar:** la regla de la firma es pública para quien la descubra (ustedes la descubrieron con pocas pruebas). Si alguien cercano a su dispositivo fabrica tramas con firma correcta, ¿su app lo notaría? ¿Qué le falta al protocolo para poder decir *«esta trama la envió mi*\* Arduino y nadie más»\*? Piensen en lo que dice la familia ISO 27000 sobre autenticidad e integridad.

☐ **Checkpoint seguridad:** nombren una protección que su protocolo **sí** tiene y una que **no** tiene.

# 9. Parte G — Su proyecto: la primera lectura

> **Misión de este bloque:** decidir qué le va a contar su Arduino a su app en el proyecto de la dupla.

| **Pregunta** | **Mi respuesta** |
|--------------------------------------------------------|----------------|
| ¿Qué dato medirá mi sensor y qué tipo (0x..) le asigno? |  |
| ¿En qué rango viene el valor (cabe en un byte, 0 a 255)? ¿Hay que escalarlo? |  |
| ¿Qué debe hacer la app con una lectura válida? (mostrar, avisar, accionar) |  |
| ¿Qué debe hacer la app con una lectura descartada? |  |
| ¿Qué orden de la app (la sesión anterior) responde a esa lectura? |  |

☐ **Checkpoint G:** muestren su tabla al docente. Es el puente directo con la evaluación de la unidad.

# 10. Ruta sin celular o sin placa

| **Situación** | **Qué hacer** |
|---------------------------|---------------------------------------------|
| La app no conecta | Completen Entrada.kt y prueben interpretar() con las tramas del examen en play.kotlinlang.org (https://play.kotlinlang.org). Luego usen la app de su compañero |
| El emulador no ve Bluetooth | Es normal: no tiene radio. Usen celular físico |
| No hay placa para la dupla | Se unen a otra dupla como "equipo de análisis" y formulan hipótesis |
| nRF Connect no muestra cambios | Toquen el ícono de flechas hacia abajo de la característica 19b10002-… (suscribirse) |

# 11. Si algo falla

| **Síntoma** | **Causa probable** | **Solución** |
|------------------------|------------------------|------------------------|
| La app conecta pero queda en "Conectado. Descubriendo servicios…" | Servicios en caché | Apagar y encender Bluetooth del celular |
| Error "No se pudo activar la escucha" | La placa tiene otro sketch (sin la característica 19b10002-…) | Cargar CajaEmisora_BLE o MiEmisora_BLE y reconectar |
| Todas las tramas aparecen como DESCARTADAS | Entrada.kt sin completar, o Protocolo.kt sin completar | Revisar CABECERA y firma() en Protocolo.kt |
| La lectura analógica salta aunque no toquen nada | El pin A0 está **al aire** y capta ruido eléctrico | Es normal. Conecten un potenciómetro, un LDR o llévenlo a GND/5 V |
| Se descartan todas por "cabecera incorrecta" | Comparan un Byte con 0xA5 sin pasarlo por and 0xFF | Usar toInt() and 0xFF |
| Llegan tramas de otra dupla | Mismo nombre de caja | Cada dupla usa su número |

# 12. Entregable de hoy

-   Bitácora de observación (12 tramas) y tabla de la trama (Parte C).

-   App que recibe, valida y muestra las lecturas (Entrada.kt completo).

-   MiEmisora_BLE.ino con enviarTrama() funcionando.

-   Tabla de la primera lectura de su proyecto (Parte G).

**Puente a la evaluación:** con esta sesión la app ya **envía** órdenes y **recibe** lecturas, y el Arduino **valida** y **envía**. Esos son los cuatro contenidos de la unidad. Lo que sigue es integrarlos en el proyecto de la dupla.

# Anexo · Escalera de pistas

**Uso:** se abre una pista cada 5 minutos sin avance, sin necesidad de pedirla al docente. La Ayuda directa se abre a los 15 minutos de la Parte B.

## Pista 1

Separen cada valor **de a dos caracteres**: A5108090 es A5 10 80 90. Todas las tramas tienen exactamente 4 pares.

## Pista 2

Miren solo el **segundo byte** de las 12 tramas: solo aparecen dos valores distintos. Agrupen las tramas por ese byte y vean qué se parece dentro de cada grupo.

## Pista 3

En un grupo el tercer byte **sube de uno en uno** (es un contador). En el otro **cambia si tocan o tapan el pin A0**.

## Pista 4

Calculen **segundo byte xor tercer byte** de cada trama y comparen con el cuarto. Las que no calzan son las dañadas: cuenten cuántas buenas llegan entre una dañada y la siguiente.

## Ayuda directa (a los 15 minutos)

Cabecera A5 · tipo 10 = lectura del pin A0 (0 a 255) · tipo 11 = contador de tramas (0 a 255) · valor = tercer byte · firma = tipo xor valor · llega una trama dañada cada 6 envíos (la 6.ª, la 12.ª, la 18.ª…). Con esto completen la Parte C y sigan a la Parte D.
