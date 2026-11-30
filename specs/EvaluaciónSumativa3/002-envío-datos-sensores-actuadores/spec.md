# Spec 002 — Envío de datos de control a Sensores y Actuadores

## Contexto y objetivo
Incorporar el nuevo módelo y/o circuito de control Arduino correspondiente al expresado en el material
de la ruta `/Materia Evaluativa`, presente en `/Componentes_MateriaTeorica/Evaluación3_ConexiónArduino`.
Debe incorporarse el envío de datos desde la aplicación a los sensores y actuadores definidos en el 
material referente al circuito.
El punto **8b** del documento `Grupo_FelipeConiLeandro(EnviarAndroid)` expresa:
- Los datos posibles a envíar.
- Las funcionalidades que deben hacer.
- Que parte del circuito controlara.

Debe modificarse la pantalla `ValuesScreen.kt` y sus funciones asociadas en el resto de la aplicación
para validar la composición de valores (tramas) acorde a lo establecido en el documento 
`Guia_Laboratorio_ArduinoEnvia_AndroidRecibe (No completa aún)`, y el envío exitoso de datos para
ejecutar sus funciones asociadas correspondientes.
Debe modificarse el archivo de código `Sensor_Proximidad_Comentado.ino` (presente en 
`/Componentes_MateriaTeorica/Evaluación3_ConexiónArduino`) para que permitir la conexión y envío de 
datos acorde a la composición definida en la spec, pero respetando la lógica del material visto en
`/Materia Evaluativa`.

Cumplen con el propósito verificar el envío y conexión efectiva con los componentes del circuito por
medio de `Arduino` utilizado, expresado en las funciones correspondientes para los sensores y actuadores.

## Historias de usuario
- H1: Como desarrollador, no debe ser posible envíar datos si no hay una conexión con `Arduino`.
- H1: Como usuario, quiero poder ingresar un valor (trama) en un campo de texto.
- H2: Como usuario, quiero que se me informe si el valor ingresado es incorrecto.
- H3: Como usuario, quiero que se me informe mediante un mensaje corto la operación generada con el 
valor que haya ingresado.

## Requisitos funcionales (criterios de aceptación en EARS)
- RF-1: EL CAMPO DE TEXTO PARA ENVIAR DATOS DEBE QUEDAR BLOQUEADO, EN CASO DE NO HABER CONEXIÓN CON UN ARDUINO.
- RF-2: DEBE INFORMASE DEL ESTADO DE ENVÍO DEL DATO INGRESADO, MIENTRAS SU ENVÍO ESTE EN PROCESO.
- RF-3: DEBE INFORMASE DE LA FUNCIÓN ACONTECIDA LUEGO DE QUE EL DATO HAYA SIDO RECEPCIONADO POR UN ARDUINO.
- RF-4: DEBE IMPEDIRSE EL ENVÍO DE UN NUEVO DATO MIENTRAS UNA FUNCIÓN DERIVADA DE OTRO ENVÍO ESTE EN PROCESO.
- RF-5: DEBE VALIDARSE LA COMPOSICIÓN DE DATOS (tramas) ACORDE A SU TIPO DE DATO (string) Y COMPOSICIÓN.
- RF-6: DEBE INFORMARSE SOBRE LA INVALIDEZ DE UN DATO INGRESADO.

## Requisitos no funcionales
- **RNF-1 (Idioma)**: Todos los mensajes y etiquetas visibles estarán en idioma español.
- **RNF-2 (Eficiencia)**: Mantener y/o incorporar el modo de eficiencia energética para el envío de datos por `Arduino`.
- **RNF-3 (Arquitectura)**: Lógica de negocio y construcción de archivos mantenida para separar interfaz gráfica de `ValuesScreen.kt` de ruta (`/parking`).

## Fuera de alcance
- Recepción de datos desde Arduino (solo envío)
- Encriptación durante envío de datos
- Evaluación de estado de sensores (Distancia y Cambios bruscos)
- Almacenamiento temporal de datos en Arduino.
- Almacenamiento en colecciones en base de datos asociada (`Firestore`)

## Criterios de finalización
- Actualización de `ValuesScreen.kt` y métodos circundantes en resto de la aplicación.
- Actualización de `Sensor_Proximidad_Comentado.ino` e implementación de métodos correspondientes.
- Validación de operación exitosa mediante método `enviarBytes()` y comprobación de valor en
`Sensor_Proximidad_Comentado.ino` con método `comprobarTrama()`.
  Requiere validarse al haber conexión con un Arduino.
- Ejecución de total de operaciones definidas para la recepción de datos.
  Requiere validarse al haber conexión con un Arduino.
- Pruebas unitarias de la lógica pura de composición de módulos, cambios realizados e identificadores.
