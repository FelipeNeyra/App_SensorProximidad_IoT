# Aplicaciones – Norma ISO 27001

## Control de Expiración y Caducidad de Sesión por Inactividad

La sesión caduca automáticamente tras 5 minutos (300.000 ms) de inactividad o permanencia de la aplicación en segundo plano.

-   Implementación: Coordinada entre la lógica pura de AuthFlow.kt (SESSION_TIMEOUT_MILLIS y isSessionExpired) y la infraestructura de SessionLifecycle.kt (SharedPreferences y Handler).

&nbsp;

-   SESSION_TIMEOUT_MILLIS establece el tiempo límite de apertura de una sesión e isSessionExpired lo comprueba y hace efectivo.

-   SharedPreferences y Handler: Almacenan los registros de tiempo para implementar el cierre de sesión si el tiempo se completa, limpiar los datos si el usuario regresa o cierra su sesión y comprobar el estado de la sesión desde MainActivity.kt.

&nbsp;

-   Prevención de Accesos Indebidos: checkExpirationOnLaunch(): Al reabrir la app (incluso si el sistema operativo mató el proceso), evalúa si el tiempo expiró para forzar el cierre de sesión antes de cargar la interfaz.

-   Limpieza de Recursos: Al caducar o al presionar "Cerrar sesión", la función clearDeadline() destruye las tareas pendientes en memoria y borra el registro en SharedPreferences.

## Transmisión Cifrada de Datos (Cifrado en Tránsito)

-   Canal Seguro: Toda la comunicación entre la aplicación móvil y los servidores en la nube (Firebase Authentication y Cloud Firestore) se realiza a través de túneles cifrados HTTPS / TLS.

## Protección y Enmascaramiento de Credenciales Sensibles

-   UI Segura: En LoginScreen.kt, la contraseña se enmascara utilizando PasswordVisualTransformation().

-   Mínimo Privilegio en Memoria: Las contraseñas jamás se almacenan en variables globales ni miembros de clase; se transmiten directamente al SDK de Firebase y la variable local de la pantalla se limpia inmediatamente (por ejemplo: password = ""), esto dentro de FirebaseAuthRepository.kt.

## Control de Acceso a Pantallas Protegidas

-   Protección de Rutas: La función canEnterProtectedScreens(authState, permissionState) en  AuthFlow.kt impide que usuarios no autenticados o sin permisos otorgados puedan ingresar o visualizar las pantallas internas (ConfigurationScreen, ValuesScreen, SecurityMonitorScreen).

# Lineamientos de Seguridad de la Industria OT (Operational Technology)

## Segmentación y Separación de Roles Operativos

El sistema diferencia claramente las responsabilidades según el perfil de usuario que inicia sesión en  MainActivity.kt:

-   Rol Conductor (Operación de Campo): Accede exclusivamente a la simulación y captura del sensor de proximidad local en  ConfigurationScreen.kt y  ValuesScreen.kt.

-   Rol Usuario de Seguridad / Supervisor OT:

&nbsp;

-   Identificado si el correo contiene la palabra "seguridad" (ejemplo: <seguridad@eva3.cl>).

-   Redireccionado de forma obligatoria y restrictiva a  SecurityMonitorScreen.kt.

-   Este panel actúa como Consola de Supervisión OT, permitiendo recibir y auditar en tiempo real alertas de cercanía, variaciones bruscas y situaciones de colisión enviadas desde el campo, evitando interferencias entre la operación y la supervisión.

## Trazabilidad y Registro de Eventos Críticos

-   Colecciones Dedicadas en Firestore: Los eventos capturados se categorizan en Firestore en tres colecciones estructuradas (Aparcamiento, Cambio_Brusco y Alerta). Esto garantiza un registro histórico con estampas de tiempo (timestamp) para auditorías forenses de incidentes operativos.

## Resiliencia y Supervisión de Red

-   Monitoreo de Estado de Red: Mediante  ConnectivityMonitor.kt, la app audita activamente el estado de la conexión Wi-Fi/Datos y retroalimenta al usuario visualmente para evitar la pérdida silenciosa de paquetes en momentos de transmisión crítica de datos de telemetría.
