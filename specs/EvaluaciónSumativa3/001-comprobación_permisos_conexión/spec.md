# Spec 001 — Comprobación de Permisos y Conexión a Arduino

## Contexto y objetivo
Comprobar la presencia de todos los permisos de tipo `Bluetooth BLE` necesarios para establecer conexión 
con `Arduino` mediante IDE de uso `ArudinoIDE`.
Deben ser validados con base en la materia definida en el documento `2. Materia_ConexiónArduino_Bluetooth`.
En caso de hacer falta uno(s) permiso(s), deber incorporarse en el flujo ya definido para la solicitud,
otorgación y/o denegación de la aplicación.

Debe modificarse la pantalla `ValuesScreen.kt` y sus funciones asociadas en el resto de la aplicación
para mostrar el estado actual de conexión con el Arduino corresponde. La conexión debe hacerse basándonos 
en el UUID del Arduino proporcionado por el usuario.

Cumplen con el propósito verificar la conexión con un servicio externo siempre con el consentimiento del
usuario y mantener el funcionamiento de la aplicación pese a no encontrar una conexión con un dispositivo
Arduino.

## Historias de usuario
- H1: Como desarrollador, quiero se pidan todos los permisos necesarios (incluidos Bluetooth BLE).
- N2: Como desarrollador, quiero que la aplicación alerte sobre los permisos necesarios que hayan sido denegados.
- H3: Como usuario, quiero poder ingresar a la pantalla de valores de sensores.
- H4: Como usuario, quiero que se me informe si la conexión con un dispositivo Arduino está concretada o no.
- H5: Como usuario, quiero poder conectarme con distintos dispositivos con base a su UUID.

## Requisitos funcionales (criterios de aceptación en EARS)
- RF-1: CUANDO SE REQUIERA UN PERMISO, LA APLICACIÓN MOSTRARA UN MENSAJE DE SOLICITUD DEL MISMO.
- RF-2: DEBE IMPLEMENTARSE CUALQUIER PERMISO DE TIPO `Bluetooth BLE` FALTANTE.
- RF-3: SI UN(OS) PERMISO(S) SON DENEGADOS, DEBE MANTENERSE EL BLOQUEO DE PANTALLA INCORPORADO.
- RF-4: LA APLICACIÓN DEBE ESTABLECER UN TIEMPO LÍMITE DE 1 MINUTO PARA BUSCAR UN(OS) POSIBLE(S) ARDUINO(S).
- RF-5: LA PANTALLA DE VALORES DEBE PERMITIR EL INGRESO DE UUID MEDIANTE UN BLOQUE DE TEXTO. 
- RF-6: EL SISTEMA DEBE MANTENER EL FLUJO DE NAVEGACIÓN ENTRE PANTALLAS IMPLEMENTADO.

## Requisitos no funcionales
- **RNF-1 (Idioma)**: Todos los mensajes y etiquetas visibles estarán en idioma español.
- **RNF-2 (Usabilidad)**: Mantener y/o actualizar información de navegación de uso a usuario.
- **RNF-3 (Seguridad)**: Reglas de seguridad en `Firestore` mantenidas para la inserción de datos solo por usuarios autenticados.
- **RNF-4 (Arquitectura)**: Lógica de negocio y construcción de archivos mantenida para separar interfaz gráfica de `ValuesScreen.kt` de ruta (`/parking`).

## Fuera de alcance
- Envío y Recepción de datos desde Arduino
- Evaluación de estado de sensores (Distancia y Cambios bruscos)
- Almacenamiento en colecciones en base de datos asociada (`Firestore`)

## Criterios de finalización
- Actualización de `ValuesScreen.kt` y métodos circundantes en resto de la aplicación.
- Validación de comprobación exitosa mediante método `scanner.StartScan`. No requiere validar (por ahora)
conexión efectiva con Arduino.
- Pruebas unitarias de la lógica pura de composición de módulos, cambios realizados e identificadores.

## Decisiones confirmadas para la planificación
- Android: `minSdk 24`, `targetSdk 37` (configuración existente del proyecto).
- Permisos: `NEARBY_WIFI_DEVICES` se solicita en API 33+ para dispositivos Wi-Fi cercanos; se declara con `neverForLocation`. No hay permiso runtime equivalente solicitado para esta capacidad conceptual en API inferiores. Bluetooth continúa conceptual.
- Disposición: Login centrado; Configuración en columna; Valores con área identificada y regreso; bloqueo explicativo con reintento solo mientras sea recuperable. No se agregan dependencias.
