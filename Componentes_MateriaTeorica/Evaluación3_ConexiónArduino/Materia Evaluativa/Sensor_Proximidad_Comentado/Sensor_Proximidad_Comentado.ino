// Librería oficial de Arduino para manejar el módulo Bluetooth Low Energy (BLE) del UNO R4 WiFi
#include <ArduinoBLE.h>

// ==========================================
// DEFINICIÓN DE PINES EN PROTOBOARD
// ==========================================
const int trigPin = 7; // Pin TRIG (Trigger - Salida)
const int echoPin = 6; // Pin ECHO (Echo - Entrada)

const int ledVerde = 2;    // Zona segura (> 50 cm) -> Pin 2
const int ledAmarillo = 3; // Zona precaución (10-50 cm) -> Pin 3
const int ledRojo = 4;     // Zona peligro (<= 10 cm) -> Pin 4

const int buzzerSignal = 5; // Señal de Buzzer -> Pin 5

// ==========================================
// OPTIMIZACIÓN DE CONSUMO DE ENERGÍA (RUBRICA 3.1.3.10)
// ==========================================
const int UMBRAL_CAMBIO_DISTANCIA_CM = 2;
const unsigned long INTERVALO_HEARTBEAT_MS = 2000;
int ultimaDistanciaNotificada = -1;
unsigned long ultimoHeartbeatMs = 0;

// Modo Reposo / Auto-Standby de Actuadores tras 5 segundos en Zona Segura
const unsigned long TIEMPO_STANDBY_ACTUADORES_MS = 5000;
unsigned long tiempoInicioZonaSeguraMs = 0;
bool modoAhorroEnergiaActivo = false;

// ==========================================
// TEMPORIZADORES DE MEDICIÓN (RUBRICA 3.1.3.8)
// ==========================================
const unsigned long INTERVALO_MEDICION_MS = 250;
const unsigned long INTERVALO_SERIE_MS = 500;
unsigned long ultimoEnvioMs = 0;
unsigned long ultimoTiempoMedicion = 0;

// Variables de estado del circuito
int distancia = 0;
int umbralVerde = 50;
int umbralAmarillo = 10;
bool sistemaActivo = false; // ENCENDIDO / APAGADO REAL

// ==========================================
// SEGURIDAD Y PROTECCIÓN ANTI-REPETICIÓN (RUBRICA 3.1.1.1)
// ==========================================
const uint8_t CLAVE_EMPAREJAMIENTO = 0x2A;
int ultimaSecuenciaRecibida = -1;

// ==========================================
// REPOSITORIO TEMPORAL OFFLINE LOCAL EN ARDUINO
// ==========================================
const int CAPACIDAD_BUFFER_DISTANCIAS = 4;
int bufferDistancias[CAPACIDAD_BUFFER_DISTANCIAS];
int indiceEscrituraDistancia = 0;
int indiceLecturaDistancia = 0;
int cantidadDistanciasBuffer = 0;
bool centralConectado = false;
bool desconexionPendiente = false;

// ==========================================
// CONFIGURACIÓN DE SERVICIOS Y CARACTERÍSTICAS BLE
// ==========================================
BLEService controlService("19B10000-E8F2-537E-4F6C-D104768A1214");

BLECharacteristic controlCharacteristic(
  "19B10001-E8F2-537E-4F6C-D104768A1214",
  BLERead | BLEWrite,
  8
);

BLECharacteristic distanceCharacteristic(
  "19B10002-E8F2-537E-4F6C-D104768A1214",
  BLERead | BLENotify,
  8
);

void setup() {
  Serial.begin(9600);

  pinMode(trigPin, OUTPUT);
  pinMode(echoPin, INPUT);
  pinMode(ledVerde, OUTPUT);
  pinMode(ledAmarillo, OUTPUT);
  pinMode(ledRojo, OUTPUT);
  pinMode(buzzerSignal, OUTPUT);

  apagarTodo();

  if (!BLE.begin()) {
    Serial.println("Error al iniciar el módulo BLE integrado.");
    while (1);
  }

  BLE.setLocalName("ALARMA_DISTANCIA");
  BLE.setDeviceName("ALARMA_DISTANCIA");

  BLE.setAdvertisedService(controlService);
  controlService.addCharacteristic(controlCharacteristic);
  controlService.addCharacteristic(distanceCharacteristic);
  BLE.addService(controlService);

  BLE.advertise();
  Serial.println("=================================================");
  Serial.println(" CIRCUITO SENSOR PROXIMIDAD Y CONTROL REAL BLE ");
  Serial.println("=================================================");
}

int medirUnaMuestra() {
  digitalWrite(trigPin, LOW);
  delayMicroseconds(4);
  digitalWrite(trigPin, HIGH);
  delayMicroseconds(10);
  digitalWrite(trigPin, LOW);

  long dur = pulseIn(echoPin, HIGH, 20000);
  if (dur == 0) return 100;
  int cm = dur * 0.034 / 2;

  if (cm > 55) return 100;
  return constrain(cm, 0, 100);
}

// Filtro de Mediana de 3 Muestras para eliminar picos de ruido
int medirDistanciaFiltrada() {
  int d1 = medirUnaMuestra();
  delayMicroseconds(400);
  int d2 = medirUnaMuestra();
  delayMicroseconds(400);
  int d3 = medirUnaMuestra();

  int minVal = min(d1, min(d2, d3));
  int maxVal = max(d1, max(d2, d3));
  return (d1 + d2 + d3 - minVal - maxVal);
}

void loop() {
  const unsigned long ahora = millis();
  BLEDevice central = BLE.central();
  const bool conexionActual = central && central.connected();

  // Gestión de conexión/desconexión y vaciado de buffer offline
  if (conexionActual && !centralConectado) {
    centralConectado = true;
    ultimaSecuenciaRecibida = -1;
    Serial.println("Conexión con la app restablecida.");
    if (desconexionPendiente) {
      enviarDistanciasPendientes();
      desconexionPendiente = false;
    }
  }

  if (!conexionActual && centralConectado) {
    centralConectado = false;
    desconexionPendiente = true;
    sistemaActivo = false;
    apagarTodo();
    Serial.println("Desconexión repentina; circuito APAGADO.");
  }

  // 1. Recepción y procesamiento de comandos desde Android
  if (conexionActual && controlCharacteristic.written()) {
    const int largo = controlCharacteristic.valueLength();
    byte trama[8];

    if (largo == 4 || largo == 5) {
      controlCharacteristic.readValue(trama, largo);
      procesarTrama(trama, largo);
    }
  }

  // 2. Medición y envío BLE ÚNICAMENTE si el sistema está ENCENDIDO (sistemaActivo == true)
  if (sistemaActivo) {
    if (ahora - ultimoEnvioMs >= INTERVALO_MEDICION_MS) {
      ultimoEnvioMs = ahora;
      distancia = medirDistanciaFiltrada();
      guardarDistancia(distancia);

      if (conexionActual) {
        const bool cambioSignificativo = abs(distancia - ultimaDistanciaNotificada) >= UMBRAL_CAMBIO_DISTANCIA_CM;
        const bool tiempoHeartbeatVencido = (ahora - ultimoHeartbeatMs >= INTERVALO_HEARTBEAT_MS);

        if (cambioSignificativo || tiempoHeartbeatVencido || ultimaDistanciaNotificada == -1) {
          enviarDistancia();
          ultimaDistanciaNotificada = distancia;
          ultimoHeartbeatMs = ahora;
        }
      }
    }

    if (ahora - ultimoTiempoMedicion >= INTERVALO_SERIE_MS) {
      ultimoTiempoMedicion = ahora;
      Serial.print("Sensor HC-SR04 (ENCENDIDO) -> Distancia: ");
      Serial.print(distancia);
      Serial.println(" cm");
    }

    actualizarActuadoresProximidad(ahora);
  }
}

void guardarDistancia(int valor) {
  bufferDistancias[indiceEscrituraDistancia] = valor;
  indiceEscrituraDistancia = (indiceEscrituraDistancia + 1) % CAPACIDAD_BUFFER_DISTANCIAS;

  if (cantidadDistanciasBuffer < CAPACIDAD_BUFFER_DISTANCIAS) {
    cantidadDistanciasBuffer++;
  } else {
    indiceLecturaDistancia = (indiceLecturaDistancia + 1) % CAPACIDAD_BUFFER_DISTANCIAS;
  }
}

void enviarDistanciasPendientes() {
  Serial.print("Enviando ");
  Serial.print(cantidadDistanciasBuffer);
  Serial.println(" mediciones almacenadas offline.");

  for (int i = 0; i < cantidadDistanciasBuffer; i++) {
    const int indice = (indiceLecturaDistancia + i) % CAPACIDAD_BUFFER_DISTANCIAS;
    enviarDistanciaValor(bufferDistancias[indice]);
    delay(15);
  }

  indiceLecturaDistancia = indiceEscrituraDistancia;
  cantidadDistanciasBuffer = 0;
}

void actualizarActuadoresProximidad(unsigned long ahora) {
  if (distancia > umbralVerde) {
    if (tiempoInicioZonaSeguraMs == 0) {
      tiempoInicioZonaSeguraMs = ahora;
      modoAhorroEnergiaActivo = false;
    }

    if (ahora - tiempoInicioZonaSeguraMs >= TIEMPO_STANDBY_ACTUADORES_MS) {
      modoAhorroEnergiaActivo = true;
      digitalWrite(ledVerde, LOW);
      digitalWrite(ledAmarillo, LOW);
      digitalWrite(ledRojo, LOW);
      noTone(buzzerSignal);
      digitalWrite(buzzerSignal, LOW);
    } else {
      digitalWrite(ledVerde, HIGH);
      digitalWrite(ledAmarillo, LOW);
      digitalWrite(ledRojo, LOW);
      noTone(buzzerSignal);
      digitalWrite(buzzerSignal, LOW);
    }
  } else if (distancia > umbralAmarillo && distancia <= umbralVerde) {
    tiempoInicioZonaSeguraMs = 0;
    modoAhorroEnergiaActivo = false;
    digitalWrite(ledVerde, LOW);
    digitalWrite(ledAmarillo, HIGH);
    digitalWrite(ledRojo, LOW);
    tone(buzzerSignal, 2000, 100);
    digitalWrite(buzzerSignal, HIGH);
  } else {
    tiempoInicioZonaSeguraMs = 0;
    modoAhorroEnergiaActivo = false;
    digitalWrite(ledVerde, LOW);
    digitalWrite(ledAmarillo, LOW);
    digitalWrite(ledRojo, HIGH);
    tone(buzzerSignal, 3000);
    digitalWrite(buzzerSignal, HIGH);
  }
}

bool comprobarTrama(const byte trama[], int largo) {
  if ((largo != 4 && largo != 5) || trama[0] != 0xA5) return false;
  const byte comando = trama[1];
  const byte valor = trama[2];
  const bool comandoValido =
    (comando == 0x10 && (valor == 0x01 || valor == 0x02)) ||
    (comando == 0x11 && (valor == 0x01 || valor == 0x02));
  if (!comandoValido) return false;

  if (largo == 5) {
    const byte secuencia = trama[3];
    const byte firma = trama[4];
    const byte firmaEsperada = comando ^ valor ^ secuencia ^ CLAVE_EMPAREJAMIENTO;
    if (firma != firmaEsperada) return false;
    if (ultimaSecuenciaRecibida != -1 && secuencia == ultimaSecuenciaRecibida) return false;
    ultimaSecuenciaRecibida = secuencia;
  } else {
    if (trama[3] != (comando ^ valor)) return false;
  }
  return true;
}

void enviarAck(byte comandoEjecutado, bool exito) {
  const byte cabeceraAck = 0xA5;
  const byte cmdAck = 0x06;
  const byte estado = exito ? 0x00 : 0xFF;
  const byte firma = cabeceraAck ^ cmdAck ^ comandoEjecutado ^ estado;
  byte tramaAck[5] = { cabeceraAck, cmdAck, comandoEjecutado, estado, firma };

  distanceCharacteristic.writeValue(tramaAck, 5);
}

void procesarTrama(const byte trama[], int largo) {
  if (!comprobarTrama(trama, largo)) {
    enviarAck(trama[1], false);
    apagarTodo();
    return;
  }

  const byte comando = trama[1];
  const byte valor = trama[2];
  Serial.println("Trama ACEPTADA");

  if (comando == 0x10 && valor == 0x01) {
    // ENCENDER CIRCUITO: Activa lecturas de proximidad y notificaciones BLE
    sistemaActivo = true;
    tiempoInicioZonaSeguraMs = millis();
    ultimaDistanciaNotificada = -1;
    Serial.println("Funcion: ENCENDER CIRCUITO -> Medición activada");
  } else if (comando == 0x10 && valor == 0x02) {
    // APAGAR CIRCUITO: Detiene sensor, apaga LEDs/Buzzer y envía 0 a la app
    sistemaActivo = false;
    apagarTodo();
    enviarDistanciaValor(0);
    Serial.println("Funcion: APAGAR CIRCUITO -> Medición y notificaciones detenidas");
  } else if (comando == 0x11 && valor == 0x01) {
    // PRUEBA DE LEDS: Hace parpadear los 3 LEDs (Verde, Amarillo, Rojo) de forma vistosa 4 veces
    Serial.println("Funcion: PARPADEAR LEDS (Efecto de prueba)");
    ejecutarParpadeoEfectivoLeds();
  } else if (comando == 0x11 && valor == 0x02) {
    // PRUEBA DE BUZZER: Emite pitido claro por 1 segundo
    Serial.println("Funcion: EMITIR PITIDO (Prueba Buzzer)");
    ejecutarPitidoBuzzer();
  }

  enviarAck(comando, true);
}

// Efecto directo y garantizado de parpadeo de LEDs (4 parpadeos ON/OFF)
void ejecutarParpadeoEfectivoLeds() {
  for (int i = 0; i < 4; i++) {
    digitalWrite(ledVerde, HIGH);
    digitalWrite(ledAmarillo, HIGH);
    digitalWrite(ledRojo, HIGH);
    delay(200);
    digitalWrite(ledVerde, LOW);
    digitalWrite(ledAmarillo, LOW);
    digitalWrite(ledRojo, LOW);
    delay(200);
  }
  if (!sistemaActivo) {
    apagarTodo();
  }
}

// Emitir pitido de prueba en el Buzzer
void ejecutarPitidoBuzzer() {
  tone(buzzerSignal, 2000);
  digitalWrite(buzzerSignal, HIGH);
  delay(800);
  noTone(buzzerSignal);
  digitalWrite(buzzerSignal, LOW);
  if (!sistemaActivo) {
    apagarTodo();
  }
}

void enviarDistancia() {
  enviarDistanciaValor(distancia);
}

void enviarDistanciaValor(int valor) {
  const byte tipoDistancia = 0x10;
  const int distanciaEnviada = constrain(valor, 0, 255);
  const byte valorDistancia = (byte)distanciaEnviada;
  const byte firma = tipoDistancia ^ valorDistancia;
  byte trama[4] = { 0xA5, tipoDistancia, valorDistancia, firma };

  distanceCharacteristic.writeValue(trama, 4);
}

void apagarTodo() {
  modoAhorroEnergiaActivo = false;
  tiempoInicioZonaSeguraMs = 0;
  digitalWrite(ledVerde, LOW);
  digitalWrite(ledAmarillo, LOW);
  digitalWrite(ledRojo, LOW);
  noTone(buzzerSignal);
  digitalWrite(buzzerSignal, LOW);
}
