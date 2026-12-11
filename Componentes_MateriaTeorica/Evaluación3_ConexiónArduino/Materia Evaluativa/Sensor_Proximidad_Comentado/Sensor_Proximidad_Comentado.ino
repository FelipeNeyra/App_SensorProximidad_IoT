// Librería oficial de Arduino para manejar el módulo Bluetooth Low Energy (BLE) del UNO R4 WiFi
#include <ArduinoBLE.h>

// ==========================================
// DEFINICIÓN DE PINES
// ==========================================
// Pines para el sensor ultrasónico HC-SR04
const int trigPin = 7; // Envía el pulso ultrasónico
const int echoPin = 6; // Recibe el rebote del eco

// Pines de salida para los LEDs indicadores
const int ledVerde = 2;    // Zona segura / sin peligro
const int ledAmarillo = 3; // Zona de precaución
const int ledRojo = 4;     // Zona crítica / peligro

// Pin de señal para el buzzer (zumbador)
const int buzzerSignal = 5;

// Variables para el cálculo de distancia
long duracion; // Tiempo (en microsegundos) que tarda la onda en ir y volver
int distancia; // Distancia calculada en centímetros

// Umbrales de distancia (en cm)
int umbralVerde = 20;   // Por encima de 20 cm es zona segura
int umbralAmarillo = 7;  // Entre 8 y 20 cm es precaución; menor o igual a 7 cm es peligro

// Bandera lógica para saber si el circuito está encendido (true) o apagado (false)
bool sistemaActivo = false;

// ==========================================
// CONFIGURACIÓN DE SERVICIOS Y CARACTERÍSTICAS BLE
// ==========================================
// UUID único para el servicio personalizado de control
BLEService controlService("19B10000-E8F2-537E-4F6C-D104768A1214");

// Característica BLE de cuatro bytes para recibir una trama de control.
// La trama contiene: cabecera, comando, valor y firma XOR.
BLECharacteristic controlCharacteristic(
  "19B10001-E8F2-537E-4F6C-D104768A1214",
  BLERead | BLEWrite,
  4
);

// Característica BLE notificable para enviar la distancia medida a la aplicación.
// La trama enviada mantiene el mismo formato de cuatro bytes:
// cabecera, tipo de dato, distancia y firma XOR.
BLECharacteristic distanceCharacteristic(
  "19B10002-E8F2-537E-4F6C-D104768A1214",
  BLENotify,
  4
);

// ==========================================
// FUNCIÓN SETUP: Se ejecuta una sola vez al arrancar
// ==========================================
void setup() {
  Serial.begin(9600); // Inicia la comunicación serial para depuración por USB

  // Configuración de los modos de los pines (entradas y salidas)
  pinMode(trigPin, OUTPUT);
  pinMode(echoPin, INPUT);
  pinMode(ledVerde, OUTPUT);
  pinMode(ledAmarillo, OUTPUT);
  pinMode(ledRojo, OUTPUT);
  pinMode(buzzerSignal, OUTPUT);

  // Asegura que todos los actuadores arranquen apagados
  apagarTodo();

  // Inicializa el chip Bluetooth integrado del Arduino UNO R4 WiFi
  if (!BLE.begin()) {
    Serial.println("Error al iniciar el módulo BLE integrado.");
    while (1); // Si falla, detiene la ejecución aquí
  }

  // Define el nombre con el que aparecerá en el escáner de nRF Connect
  BLE.setLocalName("ALARMA_DISTANCIA");
  BLE.setDeviceName("ALARMA_DISTANCIA");

  // Asocia la característica al servicio, y el servicio a la pila BLE
  BLE.setAdvertisedService(controlService);
  controlService.addCharacteristic(controlCharacteristic);
  controlService.addCharacteristic(distanceCharacteristic);
  BLE.addService(controlService);

  // Comienza a emitir señales publicitarias (advertising) para que la app lo detecte
  BLE.advertise();
  Serial.println("BLE Activo. Listo para recibir comandos.");
}

// ==========================================
// FUNCIÓN LOOP: Se ejecuta continuamente
// ==========================================
void loop() {
  // Escucha si un dispositivo central (tu smartphone con nRF Connect) se conecta
  BLEDevice central = BLE.central();

  // Si hay un teléfono conectado
  if (central) {
    // Mientras la conexión siga abierta
    while (central.connected()) {
      
      // -------------------------------------------------------------
      // 1. GESTIÓN DE COMANDOS DESDE LA APP
      // -------------------------------------------------------------
        // Comprueba si la app escribió una trama nueva en la característica
        if (controlCharacteristic.written()) {
        const int largo = controlCharacteristic.valueLength();
        byte trama[4];

        if (largo == 4) {
          controlCharacteristic.readValue(trama, 4);
          procesarTrama(trama, largo);
        } else {
          Serial.print("Trama RECHAZADA: largo incorrecto (");
          Serial.print(largo);
          Serial.println(", esperado 4)");
        }
      }

      // -------------------------------------------------------------
      // 2. LÓGICA DE PROXIMIDAD (Solo si el sistema está encendido)
      // -------------------------------------------------------------
      if (sistemaActivo) {
        // Dispara un pulso ultrasónico limpio de 10 microsegundos con el pin TRIG
        digitalWrite(trigPin, LOW);
        delayMicroseconds(2);
        digitalWrite(trigPin, HIGH);
        delayMicroseconds(10);
        digitalWrite(trigPin, LOW);

        // Mide el tiempo de ida y vuelta del rebote en microsegundos
        // Se añade un timeout de 30000 us (~5 m) para evitar bloqueos si no hay rebote
        duracion = pulseIn(echoPin, HIGH, 30000);

         // Convierte el tiempo medido a distancia en centímetros
         // Velocidad del sonido = 0.034 cm/us; se divide entre 2 (ida y vuelta)
         distancia = duracion * 0.034 / 2;

         // Envía la medición actual como un valor entero mediante una notificación BLE
         // para que la aplicación pueda recibirla posteriormente.
         enviarDistancia();

        // CASO 1: Zona segura (> 20 cm o fuera de rango)
        if (distancia > umbralVerde || distancia == 0) {
          digitalWrite(ledVerde, HIGH);
          digitalWrite(ledAmarillo, LOW);
          digitalWrite(ledRojo, LOW);
          noTone(buzzerSignal); // Silencio
        } 
        // CASO 2: Zona de precaución (entre 8 cm y 20 cm)
        else if (distancia > umbralAmarillo && distancia <= umbralVerde) {
          digitalWrite(ledVerde, LOW);
          digitalWrite(ledAmarillo, HIGH);
          digitalWrite(ledRojo, LOW);
          tone(buzzerSignal, 2000, 150); // Beep intermitente a 2 kHz durante 150 ms
        } 
        // CASO 3: Zona de peligro / colisión (7 cm o menos)
        else {
          digitalWrite(ledVerde, LOW);
          digitalWrite(ledAmarillo, LOW);
          digitalWrite(ledRojo, HIGH);
          tone(buzzerSignal, 3000); // Tono agudo continuo a 3 kHz
        }
      }

      // Pequeña pausa para estabilizar las lecturas y no saturar el bus BLE
      delay(100);
    }

    // -------------------------------------------------------------
    // AL DESCONECTARSE
    // -------------------------------------------------------------
    // Si la app se desconecta o sale de rango, se apaga el sistema por seguridad
    sistemaActivo = false;
    apagarTodo();
    Serial.println("Desconectado de la app.");
  }
}

// ==========================================
// VALIDACIÓN Y EJECUCIÓN DEL PROTOCOLO
// ==========================================
bool comprobarTrama(const byte trama[], int largo) {
  if (largo != 4) {
    Serial.println("Trama RECHAZADA: largo incorrecto");
    return false;
  }

  if (trama[0] != 0xA5) {
    Serial.println("Trama RECHAZADA: cabecera incorrecta");
    return false;
  }

  const byte comando = trama[1];
  const byte valor = trama[2];
  const byte firmaEsperada = comando ^ valor;
  if (trama[3] != firmaEsperada) {
    Serial.println("Trama RECHAZADA: firma incorrecta");
    return false;
  }

  const bool comandoValido =
    (comando == 0x10 && (valor == 0x01 || valor == 0x02)) ||
    (comando == 0x11 && (valor == 0x01 || valor == 0x02));
  if (!comandoValido) {
    Serial.println("Trama RECHAZADA: comando o valor no permitido");
    return false;
  }

  return true;
}

void procesarTrama(const byte trama[], int largo) {
  if (!comprobarTrama(trama, largo)) {
    apagarTodo();
    return;
  }

  const byte comando = trama[1];
  const byte valor = trama[2];
  Serial.println("Trama ACEPTADA");

  if (comando == 0x10 && valor == 0x01) {
    sistemaActivo = true;
    Serial.println("Funcion: ENCENDER CIRCUITO");
  } else if (comando == 0x10 && valor == 0x02) {
    sistemaActivo = false;
    apagarTodo();
    Serial.println("Funcion: APAGAR CIRCUITO");
  } else if (comando == 0x11 && valor == 0x01) {
    parpadearLeds();
    Serial.println("Funcion: PARPADEAR LEDS");
  } else if (comando == 0x11 && valor == 0x02) {
    emitirPitido();
    Serial.println("Funcion: EMITIR PITIDO");
  }
}

void parpadearLeds() {
  for (int i = 0; i < 3; i++) {
    digitalWrite(ledVerde, HIGH);
    digitalWrite(ledAmarillo, HIGH);
    digitalWrite(ledRojo, HIGH);
    delay(180);
    digitalWrite(ledVerde, LOW);
    digitalWrite(ledAmarillo, LOW);
    digitalWrite(ledRojo, LOW);
    delay(180);
  }
}

void emitirPitido() {
  tone(buzzerSignal, 2000);
  delay(1000);
  noTone(buzzerSignal);
}

// ==========================================
// ENVÍO DE DISTANCIA A LA APLICACIÓN
// ==========================================
// Envía la distancia como un único valor int convertido al byte de datos del protocolo.
// El protocolo actual reserva un byte para el valor, por lo que se limita a 0..255 cm.
void enviarDistancia() {
  const byte tipoDistancia = 0x10;
  const int distanciaEnviada = constrain(distancia, 0, 255);
  const byte valorDistancia = (byte)distanciaEnviada;
  const byte firma = tipoDistancia ^ valorDistancia;
  byte trama[4] = { 0xA5, tipoDistancia, valorDistancia, firma };

  distanceCharacteristic.writeValue(trama, 4);
}

// ==========================================
// FUNCIÓN AUXILIAR: apagarTodo
// ==========================================
// Pone todos los LEDs a nivel LOW y silencia el buzzer
void apagarTodo() {
  digitalWrite(ledVerde, LOW);
  digitalWrite(ledAmarillo, LOW);
  digitalWrite(ledRojo, LOW);
  noTone(buzzerSignal);
}
