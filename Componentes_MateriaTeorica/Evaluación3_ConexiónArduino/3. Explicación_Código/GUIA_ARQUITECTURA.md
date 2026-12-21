# 📑 Guía de Arquitectura, Defensa del Proyecto y Explicación Técnica

Esta guía documenta la organización del código fuente, módulos, componentes clave, medidas de seguridad y protocolos implementados en el proyecto **App_SensorProximidad_IoT** (`PrototipoEVA3`).

---

## 📑 1. Resumen Ejecutivo para la Defensa Demostrativa

Este proyecto implementa un sistema IoT integral de asistencia para estacionamiento y monitoreo de seguridad vehicular. Conecta un smartphone Android a una placa Arduino UNO R4 WiFi mediante Bluetooth Low Energy (BLE), permitiendo:
1. **Medición ultrasónica en tiempo real:** Sensor HC-SR04 transmitiendo por notificaciones BLE.
2. **Semáforo y alertas visuales/sonoras:** Luces dinámicas (Verde, Amarillo, Rojo) y tonos según la distancia.
3. **Control remoto BLE:** Accesos rápidos en la app para Encender, Apagar, Parpadear LEDs y sonar Buzzer.
4. **Sincronización en la Nube:** Registros e historial en tiempo real con Firebase Firestore.
5. **Seguridad y Privacidad ISO 27001:** Encriptación simétrica **AES-256-GCM** y enmascaramiento PII de correos.

---

## 🎓 2. Preguntas Clave de la Evaluación y Explicación Técnica

### ❓ Pregunta 1: ¿Cómo se realiza la conexión automática entre el Arduino y la App Android?
* **Ubicación en código:** `bluetooth/BleConnectionFlow.kt` y `bluetooth/BleIoT.kt`
* **Explicación técnica:**
  1. En `BleConnectionFlow.kt`, la app ejecuta un escaneo BLE filtrado buscando el UUID de servicio `19b10000-e8f2-537e-4f6c-d104768a1214` o el nombre publicitario `ALARMA_DISTANCIA`.
  2. En `BleIoT.kt`, la clase `AndroidBleIoT` inicia el enlace GATT nativo (`connectGatt`), descubre los servicios y activa las notificaciones en el descriptor CCCD (`00002902-0000-1000-8000-00805f9b34fb`). Esto permite recibir notificaciones sin necesidad de pedir datos constantemente (*polling*).

### ❓ Pregunta 2: ¿Cómo funciona el envío y recepción de datos del sensor?
* **Ubicación en código:** `bluetooth/ControlProtocol.kt`, `Sensor_Proximidad_Comentado.ino` y `ui/screens/ValuesScreen.kt`
* **Explicación técnica:**
  * **Envío de comandos (App ➔ Arduino):** Se usan tramas de 4 bytes: `[0xA5] [Comando] [Valor] [Checksum XOR]`. Los accesos rápidos envían `Encender (10 01)`, `Apagar (10 02)`, `Leds (11 01)` y `Buzzer (11 02)` mediante `buildControlFrameFromHex()`.
  * **Recepción de lecturas (Arduino ➔ App):**
    1. El Arduino lee el sensor HC-SR04 y aplica un **Filtro de Mediana de 3 muestras** para eliminar ecos falsos.
    2. Si la distancia supera los 55 cm (espacio libre), la acota a `100 cm` (Zona Segura) para eliminar oscilaciones en el vacío.
    3. Transmite tramas de 4 bytes (`0xA5 0x10 [Distancia] [Checksum]`).
    4. En Android, `parseIncomingSensorFrame()` valida la firma XOR y aplica un **Filtro de Media Móvil (EMA)** que suaviza las luces del semáforo y actualiza Firestore en tiempo real.

### ❓ Pregunta 3: ¿Cómo se cumple la seguridad y protección de datos (Normas ISO 27001 / ISO 27400)?
* **Ubicación en código:** `security/DataEncryptionManager.kt`, `ui/screens/SecurityMonitorScreen.kt` y `auth/SessionLifecycle.kt`
* **Explicación técnica:**
  1. **Cifrado en Reposo:** `DataEncryptionManager.kt` aplica encriptación simétrica **AES-256-GCM** con clave maestra derivada por SHA-256 a los datos personales de contacto antes de almacenarlos en Firestore.
  2. **Protección PII:** En `SecurityMonitorScreen.kt`, la función `maskEmail()` oculta las direcciones de correo (`c***r@eva3.cl`) en el panel de supervisión para proteger la privacidad en pantalla.
  3. **Control de Sesión:** `SessionLifecycle.kt` expira la sesión automáticamente tras 5 minutos de inactividad en segundo plano.

### ❓ Pregunta 4: ¿La aplicación almacena los datos de forma temporal si falla el internet?
* **Ubicación en código:** `parking/ParkingRepository.kt` y `auth/ConnectivityMonitor.kt`
* **Explicación técnica:**
  * **Caché Offline Persistente:** Firebase Firestore tiene activado el almacenamiento temporal en caché offline local (SQLite/LevelDB) en la memoria del teléfono. Si se pierde el Internet, las mediciones y alertas se guardan localmente en el dispositivo. En cuanto se detecta el restablecimiento de la red, Firestore ejecuta una sincronización de fondo (*catch-up sync*) que transfiere los registros pendientes hacia la nube.

---

## 📂 3. Ubicación Detallada de Archivos y Módulos

Todo el código Android se encuentra en `app/src/main/java/com/example/prototipoeva3/`:

```
app/src/main/java/com/example/prototipoeva3/
├── MainActivity.kt                      # Punto de entrada principal y orquestador de navegación
├── ui/screens/
│   ├── ConfigurationScreen.kt           # Menú con 4 botones simétricos y formulario desplegable
│   ├── ValuesScreen.kt                  # Pantalla del Conductor: Semáforo, Medición y Accesos Rápidos
│   ├── SecurityMonitorScreen.kt         # Panel de Supervisión en tiempo real con correos protegidos
│   ├── LoginScreen.kt                   # Inicio de sesión con roles (Conductor y Seguridad)
│   └── PermissionBlockedScreen.kt       # Gestión explicativa de permisos
├── bluetooth/                           
│   ├── BleIoT.kt                        # Adaptador GATT nativo y suscripción a notificaciones
│   ├── ControlProtocol.kt               # Construcción, validación y parsing de tramas (4 bytes)
│   ├── BleConnectionFlow.kt             # Búsqueda y conexión automática a "ALARMA_DISTANCIA"
│   └── ControlSendFlow.kt               # Control de estados de transmisión
├── security/                            
│   └── DataEncryptionManager.kt         # Cifrado simétrico AES-256-GCM (ISO 27001)
├── auth/                                
│   ├── FirebaseAuthRepository.kt        # Autenticación Firebase y sincronización cifrada de usuario
│   └── SessionLifecycle.kt              # Control de inactividad de sesión (5 minutos)
└── parking/                             
    └── ParkingRepository.kt             # Persistencia de registros y alertas en Firestore
```

---

## 📡 4. Protocolo de Tramas BLE y Umbrales

* **Trama fija de 4 Bytes:** `[0xA5] [Comando/Tipo] [Valor/Distancia] [Checksum XOR]`
* **Botones de Control:**
  - ⚡ **Encender (`10 01`)** ➔ Trama: `A5 10 01 11`
  - 🛑 **Apagar (`10 02`)** ➔ Trama: `A5 10 02 12`
  - 💡 **Leds (`11 01`)** ➔ Trama: `A5 11 01 10`
  - 🔔 **Buzzer (`11 02`)** ➔ Trama: `A5 11 02 13`
* **Umbrales Reales de Aparcamiento:**
  - **Zona Segura (Verde):** Distancia > 50 cm
  - **Zona Precaución (Amarillo):** Distancia entre 10 cm y 50 cm
  - **Zona Peligro (Rojo):** Distancia <= 10 cm
  - **Espacio Libre (> 55 cm):** Acotado a 100 cm para eliminar oscilaciones en el vacío.

---

## 🧪 5. Pruebas Unitarias Automáticas

* Total: **67 pruebas unitarias** ejecutadas pasando al 100%.
* Ubicación: `app/src/test/java/com/example/prototipoeva3/`
