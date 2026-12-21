# Spec 001 — Corrección de puntos abordados acorde a rúbrica evaluativa

## Contexto y objetivo
Corregir los puntos `3.1.1.3`, `3.1.1.4`, `3.1.2.7` y `3.1.4.11` de rúbrica evaluativa de Evaluación
Sumativa N°3 de la asignatura Aplicaciones Móviles para IoT con base en los criterios de evaluación dados
en cada punto (Leer en detalle en la ruta:
`\Componentes_MateriaTeorica\Evaluación4_Correción_Presentación\Rúbrica Evaluativa - Evaluación Sumativa N°3 - Aplicaciones Móviles para IoT.md`)

Deben modificarse los métodos implementados para cada función abordada en los sus puntos respectivos, 
así como el script de ejecución ("sketch") de Arduino (`Sensor_Proximidad_Comentado.ino`). También 
debe incorporarse mediante API el sistema **Android Keystore** para gestionar el valor de generación
de clave secreta `MASTER_SEED` para posteriores credenciales encriptadas.

Cumple con el propósito de corregir y adecuar el funcionamiento y operación de la aplicación y del 
circuito Arduino a los estándares de codificación para aplicaciónes en entornos de interacción con  
sistemas externos, asi como las medidas de seguridad correspondientes para el proyecto (*Estandarés 
ISO 27001 e ISO 27400*).

## Requisitos funcionales (criterios de aceptación en EARS)
- RF-1: UN SISTEMA ARDUINO CON UN ENLACE PREVIAMENTE DEFINIDO DEBE PODER RECONECTARSE A LA APLICACIÓN.
- RF-2: SISTEMA DE CÓDIGO DE ARDUINO (`Sensor_Proximidad_Comentado.ino`) DEBE GUARDAR EL VALOR `distancia`
EN, MÍNIMO, 4 INSTANCIAS EN UN ARREGLO. LOS VALORES DEBEN SER SOBREESCRITOS A MEDIDA QUE CAMBIA EL VALOR.
DEBEN ALMACENARSE SIN IMPORTAR SI EL SISTEMA ESTÁ CONECTADO A LA APLICACIÓN.
- RF-3: SISTEMA DE CÓDIGO DE ARDUINO DEBE VERIFICAR SI HA HABIDO UNA DESCONEXIÓN REPENTINA. DEBE RECONOCER
ESE ESTADO HASTA VOLVER A CONECTARSE, MOMENTO EN DONDE ENVIARA EL ARREGLO DE DATOS.
- RF-4: LA APLICACIÓN, EN CASO DE RECIBIR EL ARREGLO DE DATOS, DEBE REGISTRARLOS EN LA COLECCIÓN DE DATOS
CORRESPONDIENTE (`Aparcamiento`, `Alerta`, `Cambio_Brusco`). DEBEN UTILIZARSE LOS MISMOS MÉTODOS DE VERIFICACIÓN
PARA DETERMINAR UN CAMBIO BRUSCO O ALERTA CON BASE A LOS VALORES ALMACENADOS EN EL ARREGLO.
- RF-5: LA APLICACIÓN DEBE IMPLEMENTAR EL MISMO SISTEMA DE ALMACENAMIENTO TEMPORAL DE DATOS. ESTO POR MEDIO 
DE UN OBJETO TIPADO *JSON* DE TIPO *Proto / Typed DataStore* CON BASE EN LA SOLUCIÓN **Jetpack DataStore**.
- RF-6: LA APLICACIÓN DEBE GENERAR UNA NUEVA SERIE DE LLAVES DE ACCESO MEDIANTE **Android Keystore** BAJO
EL ALGORITMO **AES/GCM** PARA LA CLAVE SECRETA DE ENCRIPTADO, ASI COMO PARA LAS CREDENCIALES DE IDENTIFICACIÓN
DEL SISTEMA ARDUINO PRESENTES EN `BleConnectionFlow.kt`.

## Requisitos no funcionales
- **RNF-1 (Idioma)**: Todas las etiquetas gestionadas se mantendrán en idioma español.
- **RNF-2 (Usabilidad)**: Debe permanecer el flujo de uso actual de la aplicación. Las nuevas implementaciones
deben adaptarse al mismo y complementarlo.
- **RNF-3 (Seguridad)**: Reglas de seguridad de datos actualizadas acorde a lo solicitado en punto `3.1.4.11`.
- **RNF-4 (Seguridad)**: Datos temporales y/o credenciales locales nunca quedan expuestos y con capacidad de acceso al usuario.
- **RNF-5 (Arquitectura)**: Estado de archivos mantenido; Implementación y funcionamiento persistente de APIs requeridas.

## Fuera de alcance
- Cifrado y protección contra recepción de Tramas.
- Evaluación de estado de sensores para ahorro de energía de circuito.
- Manejo de ciclos en circuito para justificar envío y recepción de datos.

## Criterios de finalización
- Incorporación de **Android Keystore** y **Jetpack DataStore** como APIs presentes durante la ejecución de la aplicación.
- Almacenamiento temporal de datos, tanto en Arduino como en la aplicación.
- Reconexión automática de Arduino con enlace previamente definido.
- Almacenamiento encriptado de credenciales de reconocimiento de sistema `Arduino`.
- Comprobación de funcionamiento correcto de flujo ya definido en la aplicación. 

## Decisiones confirmadas para la planificación
- Android: `minSdk 24`, `targetSdk 37` (configuración existente del proyecto).
- Implementaciones externas: API **Android Keystore** y **Jetpack DataStore**.
- Almacenamiento: `Proto / Typed DataStore` con tipado para datos temporales en aplicación; Cada registro debe mantener un ID estable.