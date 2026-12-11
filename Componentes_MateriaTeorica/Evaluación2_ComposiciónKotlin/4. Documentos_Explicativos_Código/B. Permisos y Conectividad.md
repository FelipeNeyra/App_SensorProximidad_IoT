# Declaración de permisos en Manifiesto

Se declaran en el archivo AndroidManifest.xml, correspondiendo a los siguientes conjuntos de permisos (Wi-Fi y Bluetooth):

\<!-- Red e Internet --\>\
\<uses-permission android:name="android.permission.INTERNET" /\>\
\<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" /\>\
\
\<!-- Permisos de BLE - Bluetooth --\>\
\<uses-permission android:name="android.permission.BLUETOOTH" android:maxSdkVersion="30" /\>\
\<uses-permission android:name="android.permission.BLUETOOTH_ADMIN" android:maxSdkVersion="30" /\>\
\<uses-permission android:name="android.permission.BLUETOOTH_SCAN" android:usesPermissionFlags="neverForLocation" tools:targetApi="s" /\>\
\<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" /\>\
\
\<!-- Permisos de localización (BLE y SDKs actuales (24 a 35)) --\>\
\<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" android:maxSdkVersion="32" /\>\
\<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" android:maxSdkVersion="32" /\>\
\
\<!-- Wi-Fi / Nearby devices permissions --\>\
\<uses-permission android:name="android.permission.NEARBY_WIFI_DEVICES" /\>\
\<uses-permission android:name="android.permission.ACCESS_WIFI_STATE" /\>\
\<uses-permission android:name="android.permission.CHANGE_WIFI_STATE" /\>

-   En la sección de Bluetooth, se declara versión máxima de SDK la n°30, esto para restringir permisos heredados de Bluetooth a versiones antiguas.

-   Igualmente, para Bluetooth se deniega la opción de localizar a un usuario mediante Bluetooth.

# Flujo de Conectividad

## ConnectivityMonitor.kt

Este archivo establece todo los campos y validaciones necesarias en lo que respecta al acceso de red y verificación de conectividad para permitir el flujo de datos desde la aplicación.

-   ConnectivityManager: Establece una instancia del servicio de Red del sistema operativo Android, necesario para verificar la conectividad a internet.

-   Función stateFor(): Verifica las capacidades de Red en tiempo real. Su propósito es verificar que la Red es capaz de acceder a internet y recibir, enviar y solicitar datos por medio de esta.

-   Funciones currentState(), start() y stop(): De forma conjunta, validan que el servicio de Red obtenido este disponible o apagado (Active/Offline) y si el mismo esta disponible, medir las capacidades que el mismo ofrece o si el sistema de Red cambio (es decir, si se cambió de red Wi-Fi).

## Justificación de Uso

Corresponde a una de las validaciones más importantes para ofrecer una experiencia de ingreso y manejo grata para el usuario. La conexión con una Red Wi-Fi es obligatoria para permitir el flujo de datos desde la base de datos Firebase en la aplicación, y con ello hacer funcionar los procesos de ingreso de usuario y medición de distancia mediante sensores de proximidad en tiempo real.

Sin la conexión, no se podría implementar este flujo de datos de ninguna forma, lo cual arruinaría por completo el funcionamiento y solución de problemática principal planteada con la aplicación, dado a que el usuario de seguridad no podría ver la distancia actual del usuario principal.

Por último, la integración y validación de conectividad a internet permite mostrar al usuario cuando la misma no está disponible, alertándole sobre que el funcionamiento de la aplicación se vera afectado o no podrá efectuarse directamente.

# Flujo de Permisos

## MainActivity.pk y PermissionFlow.kt

Archivos que implementan módulos de lógica que gestionan las reglas de solicitud, denegación y bloqueo de permisos en tiempo de ejecución (Runtime Permissions).

PermissionFlow.kt no importa ninguna clase de Android (Activity, Context, ActivityCompat). Funciona con tipos de datos nativos de Kotlin (Set, Map, Boolean, String).

### Sistema de Solicitud

Desde MainActivity se realiza una validación inicial para comprobar que conjunto de permisos están disponibles y cuales no, a lo que seguido se lanza una pantalla de solicitud de estos (permissionLauncher) que le permite al usuario aceptar o denegar los permisos que considere.

Las funciones que hacen estas validaciones son las siguientes:

-   requiredRuntimePermissions y variable requieredPermissions: Almacenan los permisos necesarios a conceder y validación de versión de SDK (Sistema operativo Android) para solicitar permisos o no según corresponda.

-   permissionStateForPhase: Verifica el estado de un permiso (Aceptado o Denegado) según la fase de verificación presente.

**Fases de Solicitud**

Mediante la declaración de constantes de sufijo “PHASE”, MainActivity gestiona la cantidad de veces que el usuario a denegado un permiso para así establecer como bloqueado indefinidamente un permiso concreto. En caso de dos denegaciones o una denegación permanente, se establecerá fase actual como “PHASE_BLOCKED_INDEFINITELY”.

Esta fase establecerá el estado “denegado” para la variable permissionState, la cual se verificará en MainActivity antes de lanzar las pantallas principales de uso. En caso de estar denegado, se redirigirá a la pantalla PermissionBlockedScreen.kt, la cual explicará la necesidad de otorgar los permisos y brindará un botón para ir al menú de ajustes del dispositivo para activar manualmente los permisos correspondientes.

Si el usuario permite los permisos necesarios desde el incio, estas validaciones pasarán de forma positiva y se redirigirán hacia la pantalla de Login (LoginScreen.kt).

### Permisos implementados y validación completa

Se implementan los siguientes tipos de permisos necesarios para el funcionamiento de la aplicación (técnico y conceptual):

-   Wi-Fi: El principal permiso es ACCESS_WIFI_STATE, que permite acceder y ver las capacidades que tiene la Red Wi-Fi actualmente conectada. No requiere permisos.

-   Bluetooth: Implementados de forma conceptual en la aplicación, se espera utilizarlos de forma practica a futuro para hacer conexión con Arduino. Principalmente corresponden permisos como SCAN y CONNECT.

-   Identificación de locación: ACCESS_FINE_LOCATION permite identificar la ubicación actual del usuario. Se implementa de forma conceptual y practica en vista de la implementación esperada para la aplicación (Vehpiculos).

Incluso si se logra pasar la pantalla de Login, es dispositivo dará una opción de activar nuevamente los permisos desde la pantalla de configuración con el propósito de garantizar el funcionamiento interno del sistema. Se implementa para casos hipotéticos en donde los permisos necesarios sean denegados en pleno funcionamiento de la aplicación.
