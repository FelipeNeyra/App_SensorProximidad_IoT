# Sensores y Actuadores utilizados

-   **Sensor ultrasónico HC‑SR04 - Sensor** → mide la distancia entre el vehículo y un obstáculo.

-   **LEDs (verde, amarillo, rojo) - Actuador** → indican visualmente el nivel de proximidad.

-   **Buzzer piezoeléctrico de tres pines - Actuador** → emite señales acústicas de alerta según la distancia.

# Funcionamiento, integración con Arduino y ejemplos

**Sensor ultrasónico HC-SR04** (Distancia)

Mide la distancia mediante ondas ultrasónicas.

-   trigPin envía un pulso de activación

-   echoPin recibe el eco y mide el tiempo

-   Arduino calcula la distancia con la fórmula: duración × 0.034 / 2

-   Ejemplo: detectar si un auto está a menos de 20 cm

**LEDs de señalización** (Indicadores)

Muestran visualmente el estado de proximidad.

-   LED verde: distancia segura

-   LED amarillo: precaución

-   LED rojo: peligro

-   Ejemplo: encender rojo cuando el auto está demasiado cerca

**Buzzer piezoeléctrico** (Alerta sonora)

Emite sonidos según la proximidad.

-   Activado con señal digital desde Arduino.

-   Puede emitir tonos intermitentes o continuos.

-   Ejemplo: pitido más fuerte cuando el auto está a menos de 10 cm.

# Ejemplos de uso en la vida real

-   **Estacionamiento asistido en vehículos modernos:** Los autos actuales utilizan sensores ultrasónicos similares al HC‑SR04 para detectar obstáculos y alertar al conductor con luces y sonidos.

-   **Robótica educativa:** Robots móviles usan estos sensores para evitar colisiones y navegar en entornos controlados.

-   **Domótica:** Un buzzer y LEDs pueden integrarse en sistemas de seguridad caseros para avisar cuando alguien se acerca demasiado a una puerta o ventana.

-   **Iluminación automática:** Un LDR conectado a un Arduino puede encender luces exteriores al detectar baja luminosidad.

# Conexión de los componentes al Arduino

-   **HC‑SR04 (sensor ultrasónico):**

    -   VCC → 5V del Arduino

    -   GND (Pin de tierra) → GND del Arduino

    -   TRIG → Pin digital 7 (salida)

    -   ECHO → Pin digital 6 (entrada)

-   **LEDs (verde, amarillo, rojo):**

    -   Ánodo (+) → Pin digital del Arduino (ej. 8, 9, 10) a través de una resistencia de 330Ω.

    -   Cátodo (–) → GND del Arduino.

-   **Buzzer piezoeléctrico de tres pines:**

    -   Pin positivo → Pin digital del Arduino (ej. 11).

    -   Pin negativo → GND.

    -   Pin de control (si lo tiene) → otro pin digital para modular el sonido.
