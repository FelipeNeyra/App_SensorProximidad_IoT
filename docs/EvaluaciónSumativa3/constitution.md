# Constitución — Conexión con Arduino_App de Sensores
Principios innegociables. Toda spec, plan y tarea deben cumplirse.
1. **Funcionalidades clave**: Pantalla de conexión y actualización en tiempo real de valores calculados 
    por Arduino `modelo UNO R4 WiFi`, verificación de otorgación completa de permisos asociados y actualización en
    vivo de recepción y envío de datos desde todos los medios (Arduino y Base de datos). 
2. **Materiales ya conocidos**: Todo componente o función necesaria a implementar debe corresponder 
    a los conceptos presentes en el documento `2. Materia_ConexiónArduino_Bluetooth` y al material de la 
    carpeta `/Materia Evaluativa`, presentes en la ruta `/Componentes_MateriaTeorica/Evaluación3_ConexiónArduino`.
    - De ser necesaria otra incorporación, debe ser solicitada, explicar su propósito y ser documentada 
    en la spec correspondiente.
3. **La spec manda**: Nada se implementa si no está en la spec activa. Si falta una
    decisión, se para y se pregunta. Si falta un componente se solicita y se ingresa en la spec.
4. **Lógica separada de la interfaz**: La recepción y envío de datos son funciones puras, 
    sin DOM, que deben conectarse mediante una interfaz gráfica correspondiente en el proyecto, API 
    externa y/o credenciales de servicio.
5. **Tests como puerta**: La lógica se prueba mediante tests generados propiamente en el proyecto, MCP's 
    conectados y/o habilitados en el agente y cuyo uso corresponda en el contexto.
   - Prohibido avanzar con fallas activas y tests en rojo.
6. **Los datos son sagrados**: `Firebase Authentication` con conexión directa desde la pantalla principal 
    y solicitud de permisos necesarios que no se encuentran libres a la app.
    Recepción y envío de datos hacia `Arduino` directamente desde pantalla de valores, almacenamiento
    temporal en este mismo y almacenamiento definitivo en colecciones de base de datos `Firestore` 
    respetando siempre su estructura.
7. **Funcionamiento pleno**: La aplicación debe mantenerse en funcionamiento incluso si el usuario
    deniega los permisos necesarios. Se le debe hacer saber el porqué de la situación y de la
    importancia de los permisos.
8. **Idioma**: Código en inglés, a excepción de variables; interfaz y documentación en español. 