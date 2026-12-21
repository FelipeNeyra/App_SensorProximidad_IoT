// Librería oficial de Arduino para manejar el módulo Bluetooth Low Energy (BLE) del UNO R4 WiFi
#include <ArduinoBLE.h>

// ==========================================
// DEFINICIÓN DE PINES EN PROTOBOARD
// ==========================================
// Sensor ultrasónico HC-SR04
const int trigPin = 7; // Pin TRIG (Trigger - Salida)
const int echoPin = 6; // Pin ECHO (Echo - Entrada)

// LEDs indicadores
const int ledVerde = 2;    // Zona segura (> 50 cm) -> Pin 2
const int ledAmarillo = 3; // Zona precaución (10-50 cm) -> Pin 3
const int ledRojo = 4;     // Zona peligro (<= 10 cm) -> Pin 4

// Buzzer / Zumbador
const int buzzerSignal = 5; // Señal de Buzzer -> Pin 5

// Variables de medición
int distancia = 100;

int umbralVerde = 50;   // Mayor a 50 cm es Zona Segura (Verde)
int umbralAmarillo = 10; // 10 a 50 cm es Zona de Precaución (Amarillo / Medio), <= 10 cm es Peligro (Rojo)

bool sistemaActivo = false;
unsigned long ultimoTiempoMedicion = 0;

// ==========================================
// BUFFER TEMPORAL DE DISTANCIAS
// ==========================================
// Se conservan siempre las últimas cuatro mediciones, incluso sin teléfono conectado.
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
  4
);

BLECharacteristic distanceCharacteristic(
  "19B10002-E8F2-537E-4F6C-D104768A1214",
  BLERead | BLENotify,
  4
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
  Serial.println("   CIRCUITO PROXIMIDAD Y CONTROL BLE LISTO       ");
  Serial.println("=================================================");
  Serial.println("CONFIGURACION DE PINES:");
  Serial.println(" - TRIG: Pin 7");
  Serial.println(" - ECHO: Pin 6");
  Serial.println(" - LED VERDE: Pin 2");
  Serial.println(" - LED AMARILLO: Pin 3");
  Serial.println(" - LED ROJO: Pin 4");
  Serial.println(" - BUZZER: Pin 5 (Patita + a Pin 5, - a GND)");
  Serial.println("=================================================");
}

int medirUnaMuestra() {
  digitalWrite(trigPin, LOW);
  delayMicroseconds(4);
  digitalWrite(trigPin, HIGH);
  delayMicroseconds(10);
  digitalWrite(trigPin, LOW);

  long dur = pulseIn(echoPin, HIGH, 20000);
  if (dur == 0) return 100; // Sin rebote = Espacio libre (Zona Segura 100 cm)
  int cm = dur * 0.034 / 2;

  // Para aparcamiento, cualquier distancia mayor a 55 cm se considera espacio libre seguro (100 cm)
  // Esto elimina la inestabilidad del sensor ultrasónico cuando no hay obstáculos cercanos
  if (cm > 55) {
    return 100;
  }
  return constrain(cm, 0, 100);
}

// Filtro de Mediana con 3 Muestras para eliminar rebotes y picos de ruido del sensor
int medirDistanciaFiltrada() {
  int d1 = medirUnaMuestra();
  delayMicroseconds(500);
  int d2 = medirUnaMuestra();
  delayMicroseconds(500);
  int d3 = medirUnaMuestra();

  int minVal = min(d1, min(d2, d3));
  int maxVal = max(d1, max(d2, d3));
  return (d1 + d2 + d3 - minVal - maxVal);
}

void loop() {
  BLEDevice central = BLE.central();
  const bool conexionActual = central && central.connected();

  // Detecta una nueva conexión y entrega el buffer pendiente en orden FIFO.
  if (conexionActual && !centralConectado) {
    centralConectado = true;
    Serial.println("Conexión con la app restablecida.");
    if (desconexionPendiente) {
      enviarDistanciasPendientes();
      desconexionPendiente = false;
    }
  }

  // Detecta la pérdida de un enlace previamente establecido sin borrar mediciones.
  if (!conexionActual && centralConectado) {
    centralConectado = false;
    desconexionPendiente = true;
    sistemaActivo = false;
    apagarTodo();
    Serial.println("Desconexión repentina detectada; datos conservados.");
  }

  // Gestiona comandos únicamente cuando existe un central conectado.
  if (conexionActual && controlCharacteristic.written()) {
    const int largo = controlCharacteristic.valueLength();
    byte trama[4];

    if (largo == 4) {
      controlCharacteristic.readValue(trama, 4);
      procesarTrama(trama, largo);
    } else {
      Serial.println("Trama RECHAZADA: largo incorrecto.");
    }
  }

  // La medición y el almacenamiento continúan aunque no haya conexión BLE.
  distancia = medirDistanciaFiltrada();
  guardarDistancia(distancia);

  if (millis() - ultimoTiempoMedicion >= 500) {
    ultimoTiempoMedicion = millis();
    Serial.print("Sensor HC-SR04 (Filtrado) -> Distancia: ");
    Serial.print(distancia);
    Serial.println(" cm");
  }

  if (conexionActual) {
    enviarDistancia();
  }

  if (sistemaActivo) {
    actualizarActuadores();
  }

  delay(120);
}

void guardarDistancia(int valor) {
  bufferDistancias[indiceEscrituraDistancia] = valor;
  indiceEscrituraDistancia = (indiceEscrituraDistancia + 1) % CAPACIDAD_BUFFER_DISTANCIAS;

  if (cantidadDistanciasBuffer < CAPACIDAD_BUFFER_DISTANCIAS) {
    cantidadDistanciasBuffer++;
  } else {
    // Buffer lleno: se descarta únicamente el dato más antiguo.
    indiceLecturaDistancia = (indiceLecturaDistancia + 1) % CAPACIDAD_BUFFER_DISTANCIAS;
  }
}

void enviarDistanciasPendientes() {
  Serial.print("Enviando ");
  Serial.print(cantidadDistanciasBuffer);
  Serial.println(" mediciones pendientes.");

  for (int i = 0; i < cantidadDistanciasBuffer; i++) {
    const int indice = (indiceLecturaDistancia + i) % CAPACIDAD_BUFFER_DISTANCIAS;
    enviarDistanciaValor(bufferDistancias[indice]);
    delay(20);
  }

  indiceLecturaDistancia = indiceEscrituraDistancia;
  cantidadDistanciasBuffer = 0;
}

void actualizarActuadores() {
  if (distancia > umbralVerde) {
    digitalWrite(ledVerde, HIGH);
    digitalWrite(ledAmarillo, LOW);
    digitalWrite(ledRojo, LOW);
    noTone(buzzerSignal);
    digitalWrite(buzzerSignal, LOW);
  } else if (distancia > umbralAmarillo && distancia <= umbralVerde) {
    digitalWrite(ledVerde, LOW);
    digitalWrite(ledAmarillo, HIGH);
    digitalWrite(ledRojo, LOW);
    tone(buzzerSignal, 2000, 150);
    digitalWrite(buzzerSignal, HIGH);
    delay(100);
    digitalWrite(buzzerSignal, LOW);
  } else {
    digitalWrite(ledVerde, LOW);
    digitalWrite(ledAmarillo, LOW);
    digitalWrite(ledRojo, HIGH);
    tone(buzzerSignal, 3000);
    digitalWrite(buzzerSignal, HIGH);
  }
}

bool comprobarTrama(const byte trama[], int largo) {
  if (largo != 4 || trama[0] != 0xA5) return false;
  const byte comando = trama[1];
  const byte valor = trama[2];
  const bool comandoValido =
    (comando == 0x10 && (valor == 0x01 || valor == 0x02)) ||
    (comando == 0x11 && (valor == 0x01 || valor == 0x02));
  return comandoValido && (trama[3] == (comando ^ valor));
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
  if (!sistemaActivo) apagarTodo();
}

void emitirPitido() {
  tone(buzzerSignal, 2000);
  digitalWrite(buzzerSignal, HIGH);
  delay(1000);
  noTone(buzzerSignal);
  digitalWrite(buzzerSignal, LOW);
  if (!sistemaActivo) apagarTodo();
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
  digitalWrite(ledVerde, LOW);
  digitalWrite(ledAmarillo, LOW);
  digitalWrite(ledRojo, LOW);
  noTone(buzzerSignal);
  digitalWrite(buzzerSignal, LOW);
}
