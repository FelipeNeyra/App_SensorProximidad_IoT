# Norma ISO 27000 y protección

## Alcance

La familia ISO/IEC 27000 orienta la gestión de seguridad de la información; ISO/IEC
27001 define requisitos para un sistema de gestión. Este proyecto aplica buenas prácticas
alineadas con esos principios, pero la existencia de código de seguridad no equivale a
una certificación ISO.

## Confidencialidad

`security/DataEncryptionManager.kt` usa `AES/GCM/NoPadding`, una clave de 256 bits
derivada con SHA-256, IV aleatorio y Base64 con prefijo `ENC:`. El repositorio remoto
incorporó este mecanismo para proteger correo y teléfono del contacto antes de
almacenarlos en Firestore. GCM aporta confidencialidad e integridad criptográfica del
contenido cifrado.

La implementación tiene límites que deben explicarse: la semilla maestra está en el
código fuente y el `catch` devuelve texto plano si el cifrado falla. Una versión de
producción debería usar Android Keystore o un gestor de secretos y fallar de forma segura.

## Autenticación y autorización

`FirebaseAuthRepository.kt` delega la autenticación al SDK y no conserva contraseñas.
La navegación protegida exige autenticación antes de operar la aplicación. Las reglas de
Firestore exigen `request.auth != null` y deniegan documentos no declarados.

Esto protege frente a acceso anónimo, aunque no representa aislamiento completo por
propietario: una mejora sería limitar cada documento al `uid` correspondiente y revisar
explícitamente todas las colecciones.

## Integridad BLE

`ControlProtocol.kt` y `comprobarTrama()` aplican defensa en profundidad:

- longitud exacta de cuatro bytes;
- cabecera `A5`;
- firma `comando XOR valor`;
- comandos y valores permitidos.

Una trama inválida no acciona LEDs ni buzzer. El mismo enfoque se aplica al receptor de
lecturas Android. XOR evita errores accidentales, pero no es autenticación, cifrado ni
firma digital; BLE necesitaría un mecanismo adicional si el escenario exigiera resistencia
a un atacante.

## Disponibilidad y continuidad

La app limita el escaneo a un minuto, informa Bluetooth o permisos ausentes, bloquea
envíos concurrentes y cierra GATT al salir. El Arduino apaga actuadores al desconectarse.
Estas medidas reducen consumo, duplicación de órdenes y estados físicos inseguros.

## Pruebas y trazabilidad

El proyecto incluye pruebas para permisos, UUID, estados de escaneo, composición de
tramas, flujo de envío, contrato GATT y cifrado/descifrado. Las pruebas unitarias no
sustituyen la prueba física con teléfono y Arduino: la evidencia de la evaluación debe
mostrar que una trama válida ejecuta la operación y una inválida es rechazada.

## Correspondencia con TI3042

| Aspecto | Evidencia |
|---|---|
| Integración móvil-microcontrolador | `MainActivity`, `ValuesScreen`, `AndroidBleIoT` y UNO R4 WiFi |
| Control de actuadores | Tramas, `procesarTrama()` y LEDs/buzzer |
| Integridad | Longitud, cabecera y XOR en Kotlin y Arduino |
| Protección de acceso | Firebase Authentication y reglas Firestore |
| Datos personales | AES-GCM para el contacto de seguridad |
| Continuidad | Permisos, cierre GATT y apagado al desconectar |

## Conclusión para la defensa

La solución protege en varias capas: autenticación, validación, integridad de tramas,
cifrado parcial, control de permisos y liberación de recursos. La defensa debe reconocer
también las brechas: clave embebida, fallback a texto plano, reglas sin aislamiento por
propietario, ausencia de autenticación fuerte de las tramas y la característica de
notificación Arduino aún no alineada con el receptor Android. Reconocer estos límites
demuestra comprensión real de la seguridad y del alcance de la evaluación.

## Separación de responsabilidades y datos

Los archivos de `bluetooth` validan, transportan y reciben datos BLE; `ValuesScreen`
decide cómo presentarlos; y `parking` persiste registros y alertas. Esta separación
reduce el riesgo de que un método de almacenamiento accione un actuador directamente.
`parking` no envía datos a los actuadores: guarda la distancia, ubicación, nota y
eventuales alertas en Firestore. Las órdenes físicas solo se originan en la pantalla de
control y pasan por `ControlProtocol` y `BleIoT`.
