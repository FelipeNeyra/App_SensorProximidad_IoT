# Conexión entre pantallas

Todas las pantallas principales (Login, Configuración y Valores) junto a la pantalla de bloqueo se llaman desde MainActivity.kt usando de base la clase de valores “AppScreen”, la cual almacena en un estado la variable correspondiente.

Cada pantalla es llamada haciendo uso de su nombre de archivo y se le entregan como parámetros variables definidas dentro de su propio archivo, así como funciones definidas dentro del mismo pero que deban funcionar y/o acceder a variables y funciones presentes desde MainActivity.

# Elementos interactivos en pantallas

En pantallas como ValuesScreen.kt se implementan distintos elementos interactivos propios de Android para llevar a cabo el envío y recepción de datos hacia la base de datos y otros dispositivos, los principales son:

-   OutlinedTextField: Campos de texto que permiten al usuario ingresar diferentes campos de búsqueda o registro, como las credenciales de usuario para el login.

-   Button: Permiten llamar a funciones especificas definidas en la aplicación. Representan el puente de conexión entre las distintas pantallas.

-   Slider: Presente en la pantalla de valores, es la barra de movimiento que desencadena el funcionamiento de cálculo de distancia simulado dentro de la aplicación mediante su movimiento y detenimiento de este.

-   Switches y RadioButtons: Permiten activar o desactivar distintas funciones asociadas al establecer dos posibles estados (Prendido/Apagado) como también asociar un valor especifico para otras funciones, como almacenar un valor en un campo dentro de la base de datos.

# Flujo de datos

De forma similar al flujo de autenticación de usuario, el fujo de datos (envío, recepción, almacenamiento y persistencia de datos) se lleva a cabo en primera instancia generando una instancia local de los servicios de Firebase Authentication y Firestore, esto dentro del archivo ParkingRepository.kt.

## Registro

Para llevar a cabo el registro de datos, se implementan funciones específicas con prefijo ‘save’ dentro de ParkingRepository.kt. las cuales recuperan los datos correspondientes de registro para las colecciones establecidas en Firestore (Alerta, Aparcamiento, Cambio_Brusco y Configuracion), convierten el conjunto de datos en diccionarios (Map) y los registran como documentos en sus respectivas colecciones.

## Recuperación

De forma similar a los registros, para la recuperación de datos se implementan funciones específicas con prefijo ‘get’ dentro de ParkingRepository.kt. las cuales llevan a cabo consultas a las respectivas colecciones y en base a los parámetros de búsqueda que se establezcan. Un ejemplo concreto es la recuperación de:

-   Alertas: Se hace llamado a la clase AlertRecord() presente en AlertRecord.kt y la función getRecentAlerts(), dado a que las mismas devuelve continuamente las alertas más recientes que se generen en tiempo real.

-   Distancias: Se hace llamado a la clase ParkingRecord() presente en ParkingRecord.kt y la función getRecentParkingRecords(), dado a que, de forma similar, continuamente devuelven la distancia medida por el sensor de proximidad simulado en la pantalla de valores.

## Persistencia

La persistencia de datos tales como la distancia presente, alertas recientes y usuarios de seguridad asociados se logra mediante su registro en la base de datos Firestore y mediante la recuperación de estos en tiempo real o de forma constante mediante corresponda, ejemplos principales son:

-   Usuarios de seguridad: Su registro queda dentro de la colección ‘Configuracion’ asociando el correo del usuario principal con el de seguridad, luego al arrancar la aplicación se hace llamado a funciones de recuperación de Correo y Número de teléfono (getLinkedSecurityUserEmail() y getLinkedSecurityUserPhone() respectivamente) para así mantener el vínculo entre ambos usuarios.

-   LaunchedEffect, Alertas y Distancias: Dentro de la pantalla de Usuario de seguridad se implementa de forma inicial la función LaunchedEffect (perteneciente a JetpackCompose) la cuál se ejecuta de forma ininterrumpida cada tres segundos. Su importancia radica en que la misma permite hacer solicitudes continuas a los registros de alertas y distancias registradas, pudiendo verlas en tiempo real a medida que se generen.

# Interconexión y escenarios de uso

Mediante el uso del flujo de datos definido con anterioridad junto a la persisntencia y validaciones en tiempo real que se aplican dentro de la aplicación, se permite hacer uso de dos escenarios posibles mediante interconexión.

-   Usuario principal: Puede acceder siempre que se encuentre registrado dentro del servicio de Firebase Authentication y, en caso de tener concedidos los permisos necesarios, podrá ir a la pantalla de valores y generar registros nuevos en base a la simulación de distancia proporcionada.

-   Usuario de seguridad: Puede acceder mediante la segunda opción brindada en la pantalla de login y puede ver en tiempo real la distancia de Aparcamiento y las Alertas que se generen con su usuario principal asociado, esto mediante el flujo de recepción y persistencia de datos.
