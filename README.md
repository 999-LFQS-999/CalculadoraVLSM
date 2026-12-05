# 📱 Calculadora VLSM (IPv4 & IPv6) — Android Kotlin

Aplicación nativa Android construida en **Kotlin + Material 3 + ViewBinding** para planificar y calcular subredes **VLSM (Variable Length Subnet Mask)** tanto en **IPv4** (con soporte RFC 3021 `/31` y `/32`) como en **IPv6** (aritmética exacta de 128 bits con `BigInteger` y compresión canónica `::`).

- **Autor:** Luis Fernando Quispe Sullca
- **Stack:** `Kotlin`, `Android SDK`, `Material 3`, `ViewBinding`, `RecyclerView`, `JUnit 4`

---

## ✨ Mejoras Incluidas en Esta Versión
- **Interfaz Material 3 Rediseñada (`DayNight` Claro/Oscuro):**
  - Banner dinámico por protocolo (**Azul** para IPv4 / **Púrpura** para IPv6) y tarjetas `MaterialCardView` redondeadas con campos `OutlinedBox`.
  - Botón **"Cargar ejemplo"** para probar escenarios IPv4 o IPv6 en un toque, contador en vivo de subredes y botón **"Limpiar"**.
  - Tabla de resultados con encabezados corregidos por color de protocolo, tipografía `monospace` en prefijos/IPs y botón **Compartir tabla** (`Intent.ACTION_SEND`) en texto plano.
- **Corrección Matemática en IPv4 (`VLSMCalculatorIPv4.kt`):**
  - Enmascarado automático de la red base según `basePrefix` antes de iniciar la asignación (evita desbordamientos de bloque si se ingresa una IP de host como `192.168.1.100/24`), respaldado con test unitario en `VLSMCalculatorIPv4Test.kt`.

---

## 📂 Estructura del Proyecto

```text
CalculadoraVLSM/
├── app/src/main/java/com/example/calculadoravlsm/
│   ├── MainActivity.kt                  # Pantalla principal, tarjetas Material 3, ejemplos y validación
│   ├── ResultActivity.kt                # Tabla de resultados IPv4/IPv6 y exportación por texto
│   ├── adapter/
│   │   ├── SubnetInputAdapter.kt        # Lista dinámica de subredes solicitadas
│   │   ├── ResultAdapterIPv4.kt         # Filas IPv4 en RecyclerView
│   │   └── ResultAdapterIPv6.kt         # Filas IPv6 en RecyclerView
│   ├── logic/
│   │   ├── Subnet.kt                    # Modelos SubnetRequest, SubnetResultIPv4/IPv6 y excepciones
│   │   ├── VLSMCalculatorIPv4.kt        # Algoritmo VLSM IPv4 con enmascarado de red base y RFC 3021
│   │   └── VLSMCalculatorIPv6.kt        # Algoritmo VLSM IPv6 con BigInteger 128-bit
│   └── util/
│       └── IPValidator.kt               # Validación CIDR IPv4/IPv6 con sealed class ValidationResult
└── app/src/test/java/com/example/calculadoravlsm/
    ├── logic/VLSMCalculatorIPv4Test.kt
    ├── logic/VLSMCalculatorIPv6Test.kt
    └── util/IPValidatorTest.kt
```

---

## 🧪 Cómo Compilar y Ejecutar Pruebas

```bash
# Ejecutar pruebas unitarias JUnit 4 (sin emulador)
./gradlew testDebugUnitTest

# Compilar APK debug
./gradlew assembleDebug
```

> **Nota:** Los binarios `.apk` compilados se publican en la sección **Releases** de GitHub para mantener el historial Git liviano.
