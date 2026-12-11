# 📑 Guía de Arquitectura y Defensa del Proyecto

Esta guía documenta la organización del código fuente, módulos, componentes clave y protocolos implementados en el proyecto **App_SensorProximidad_IoT** (`PrototipoEVA3`).

---

## 📑 1. Resumen Ejecutivo para la Defensa Demostrativa

Este proyecto implementa un sistema IoT integral para asistencia de aparcamiento y monitoreo de seguridad vehicular. Conecta un smartphone Android a un circuito Arduino UNO R4 WiFi mediante Bluetooth Low Energy (BLE), permitiendo:
1. **Medición en tiempo real:** Sensor ultrasónico HC-SR04 transmitiendo por notificaciones BLE.
2. **Semáforo y alertas visuales/sonoras:** Luces dinámicas (Verde, Amarillo, Rojo) y tonos según la distancia.
3. **Control remoto BLE:** Accesos rápidos en la app para Encender, Apagar, Parpadear LEDs y sonar Buzzer.
4. **Sincronización en la Nube:** Registros e historial en tiempo real con Firebase Firestore.
5. **Seguridad y Privacidad ISO 27001:** Encriptación simétrica **AES-256-GCM** y enmascaramiento PII de correos.

---

## 📂 2. Ubicación de Archivos y Funcionalidades

Todo el código Android se encuentra en `app/src/main/java/com/example/prototipoeva3/`:

```
app/src/main/java/com/example/prototipoeva3/
├── MainActivity.kt                      # Punto de entrada principal y orquestador de navegación
├── ui/screens/
│   ├── ConfigurationScreen.kt           # Menú con 4 botones simétricos y formulario desplegable
│   ├── ValuesScreen.kt                  # Pantalla del Conductor: Semáforo, Medición y Botones de Control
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

## 📡 3. Protocolo de Tramas BLE y Umbrales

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
* **Doble Filtro Anti-Ruido:** Filtro de Mediana en Arduino (3 muestras) + Media Móvil (EMA) en Android.

---

## 🧪 4. Pruebas Unitarias Automáticas

* Total: **64+ pruebas unitarias** ejecutadas pasando al 100%.
* Ubicación: `app/src/test/java/com/example/prototipoeva3/`
