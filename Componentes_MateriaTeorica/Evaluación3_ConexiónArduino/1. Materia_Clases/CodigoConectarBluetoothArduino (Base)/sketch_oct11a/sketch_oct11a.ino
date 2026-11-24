#include <ArduinoBLE.h>
BLEService servicioAccion("19b10000-e8f2-537e-4f6c-d104768a1214");
BLEByteCharacteristic caracteristicaComando(
    "19b10001-e8f2-537e-4f6c-d104768a1214", BLERead | BLEWrite);

void setup() {
  BLE.begin();
  BLE.setLocalName("IoT-DuplaN");        // ¡nombre único por dupla!
  BLE.setAdvertisedService(servicioAccion);
  servicioAccion.addCharacteristic(caracteristicaComando);
  BLE.addService(servicioAccion);
  BLE.advertise();                       // "estoy aquí"
}
void loop() {
  BLEDevice central = BLE.central();
  while (central && central.connected()) {
    if (caracteristicaComando.written()) {
      byte v = caracteristicaComando.value();
      if (v == 1)      digitalWrite(LED_BUILTIN, HIGH);
      else if (v == 0) digitalWrite(LED_BUILTIN, LOW);
    }                                    // otro valor: se ignora
  }
}

