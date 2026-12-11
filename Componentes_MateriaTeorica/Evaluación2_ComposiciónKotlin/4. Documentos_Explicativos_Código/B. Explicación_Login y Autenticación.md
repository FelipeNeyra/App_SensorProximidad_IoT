# Conexión con Firebase y Validaciones

## Configuración en Build & Gradle

-   Plugin de Google Services: Declarado en build.gradle.kts raíz e identificado como *com.google.gms.google-services*.

-   Inclusión de Dependencias: En app/build.gradle.kts se gestionan los SDK mediante la BoM oficial de Firebase:

&nbsp;

-   platform("com.google.firebase:firebase-bom:35.0.2")

-   com.google.firebase:firebase-auth (Firebase Authentication)

-   com.google.firebase:firebase-firestore (Cloud Firestore)

-   org.jetbrains.kotlinx:kotlinx-coroutines-play-services (Soporte asíncrono para corrutinas)

## Integración de funciones de Authentication

### AuthRepository.tk

Establece una interfaz en donde se integran funciones propias del servicio de Firebase Authentication, tales como signIn o etLinkedSecurityUserEmail. Funciona como un puente intermediario entre la aplicación y la base de datos, esto al recuperar el UID del usuario que ingrese o ya se encuentre ingresado.

### FirebaseAuthRepository.tk

Genera una instancia de Firebase Authenticaction y se extiende desde la interfaz generada en AuthRepository.tk, motivo por el cual sobrescribe la mayor parte de sus funciones, siendo las más importantes las siguientes:

-   signIn: Recibe los parámetros (correo y contraseña) desde la pantalla de login y los verifica dentro de la base de datos, retronando un valor con estado ‘valido’ de encontrar el usuario.

-   currentUser: Verifica a un usuario que ya ingreso anteriormente en la plataforma mediante su UID.

-   checkUserExistsInAuth: Se utiliza para verificar la existencia del usuario de seguridad asociado. Se complementa con otras funciones.

### AuthFlow.tk

Cumple un funcionamiento similar a FirebaseAuthRepository.tk, con la diferencia de llevar cabo operaciones de forma local, por ejemplo, validar el formato de credenciales (correo).

Su principal función es la verificación de resultados de ingreso de credenciales, para así almacenar el estado presente en el ingreso desde la pantalla de Login y conexión con Firebase Authentication, proporcionando una capa segura para excepciones o fallos de ingreso y un límite para el paso a las siguientes pantallas (Configuración y Valores).

# Pantalla de Login (LoginScreen.kt)

Se componen únicamente de una función que almacena y gestiona las variables de validación, guardado de credenciales y componentes gráficos.

### Composición Gráfica

Se contiene la siguiente estructura jerárquica de componentes que se pueden observar en la pantalla:

1.  Box: Contiene el fondo azul y sirve como contenedor base del resto de elementos.

2.  Column: Contiene el título principal de la pantalla y el marco de Login.

3.  Card: Representa el marco (Rectangulo Blanco) donde se posicionan el subtítulo de ‘Iniciar sesión’ y los campos de ingreso (OutlinedTextField) para correo electrónico y contraseña.

### Verificación de Conexión (Internet)

Se basa en las variables connectivityMessage e isConnected. Juntas se obtiene el estado de conexión y se valida el mismo mediante el siguiente proceso.

-   Dentro de MainActivity, se declaran la variable las variables connectivityMonitor y connectivityState, las cuales hacen instancia de sus componentes importados homónimos.

-   ConnectivityMonitor escucha los eventos del sistema Android (ConnectivityManager.NetworkCallback) evaluando si la red tiene capacidades de Internet (NET_CAPABILITY_INTERNET y NET_CAPABILITY_VALIDATED).

-   connectivityState evalúa el estado de la conexión actual, y dependiendo si se encuentra o no conexión, almacenara el valor correspondiente en la variable connectivityMessage.

-   Dicha variable se encuentra dentro de LoginScreen,

&nbsp;

-   Si hay red: Recibe el texto: "Conectado a Internet".

-   Si NO hay red: Recibe el texto "No hay conexión a Internet".

&nbsp;

-   La variable isConnected analiza la cadena connectivityMessage buscando la frase "No hay" (ignorando mayúsculas/minúsculas):

&nbsp;

-   Si no la contiene, isConnected pasa a ser true.

-   Si sí la contiene, isConnected pasa a ser false.

&nbsp;

-   Dependiendo el valor que encuentre la variable, se modificara el texto de demostración dentro de la Card de Login, mostrando un mensaje que diga si se tiene conexión o no.

## Ingreso de Credenciales

Las credenciales se ingresan en los campos de texto tipo ‘OutlinedTextField’ presente en LoginScreen.kt, los mismos se almacenan en la variable “onSignIn”.

# Flujo principal (MainActivity.kt)

### Función onCreate()

Primeramente, se crea una instancia de la clase de FirebaseAuthRepository, para seguido verificar mediante variables y parámetros de SessionLifecycle.kt la presencia de una sesión previa de usuario. En caso de no haberla, se redirigirá a la vista de LoginScreen.tk (esto si se dispone de los permisos correspondientes).

Se hace llamado a la función onSignIn de esta pantalla, obteniendo los valores de credenciales ingresados por el usuario y realizando el siguiente flujo de validaciones:

1.  Validaciones locales desde AuthFlow.kt: Se verifican la presencia de credenciales y el formato de estas.

2.  Validación de Conectividad y Permisos: Si la validación de credenciales fue exitosa, se verifica la presencia de permisos necesarios y conexión para dejar ingresar al usuario.

3.  Validación de credenciales en Firebase Authentication: De haber las concesiones necesarias, se llama a la función signIn() para completar el ingreso con la validación de usuario desde Authentication.
