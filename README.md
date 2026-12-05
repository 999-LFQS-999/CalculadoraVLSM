<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0F172A,50:0284C7,100:38BDF8&height=200&section=header&text=Calculadora%20VLSM&fontSize=44&fontColor=F8FAFC&desc=Planificador%20Android%20IPv4%20%28RFC%203021%29%20%2B%20IPv6%20128-bit%20con%20Material%203&descSize=16&descColor=E0F2FE" width="100%" />

# 📱 Calculadora VLSM (IPv4 & IPv6) — Android Kotlin

[![Kotlin](https://img.shields.io/badge/Kotlin-Android%20SDK-7F52FF?logo=kotlin&logoColor=white&style=for-the-badge)](https://kotlinlang.org/) [![Material 3](https://img.shields.io/badge/UI-Material%203%20DayNight-3B82F6?logo=materialdesign&logoColor=white&style=for-the-badge)](https://m3.material.io/) [![JUnit 4](https://img.shields.io/badge/Testing-JUnit%204%20%28JVM%20Puro%29-25A162?style=for-the-badge)](app/src/test/) [![IPv6](https://img.shields.io/badge/Protocolos-IPv4%20RFC%203021%20%2B%20IPv6%20128--bit-0EA5E9?style=for-the-badge)](#arquitectura-y-motor-matemático)

</div>

---

### 🌟 Resumen Ejecutivo & Rigor Técnico

**Calculadora VLSM** es una aplicación Android nativa diseñada para ingenieros y estudiantes de redes que necesitan planificar subredes de longitud variable (**VLSM**) sin errores de desbordamiento ni cálculos manuales propensos a fallos. Separa completamente el **motor matemático de subredes en Kotlin puro (`logic/`)** de la interfaz Android (**Material 3 `DayNight`**), permitiendo validar el algoritmo mediante pruebas unitarias rápidas en JVM (`JUnit 4`) tanto para **IPv4** (incluyendo enlaces punto a punto `/31` y hosts `/32` según **RFC 3021**) como para **IPv6** (aritmética exacta de 128 bits sobre `BigInteger` con compresión canónica `::`).

---

## 🏛️ Arquitectura: Dominio Puro Desacoplado + UI Material 3

```mermaid
flowchart TD
    subgraph UI["CAPA DE PRESENTACIÓN (ANDROID VIEWBINDING + MATERIAL 3)"]
        A["MainActivity (Cards IPv4/IPv6 + Cargar Ejemplo + Limpiar)"]
        B["SubnetInputAdapter (RecyclerView Dinámico)"]
        C["ResultActivity (Tablas Monospace + Intent.ACTION_SEND)"]
    end

    subgraph Domain["CAPA DE DOMINIO KOTLIN PURO (logic/ + util/)"]
        D["IPValidator (sealed class ValidationResult)"]
        E["VLSMCalculatorIPv4 (Enmascarado baseNetwork + RFC 3021)"]
        F["VLSMCalculatorIPv6 (BigInteger 128-bit + Compresión ::)"]
    end

    A --> B
    A -->|Valida CIDR y Hosts| D
    D -->|IPv4 Válida| E
    D -->|IPv6 Válida| F
    E -->|List SubnetResultIPv4| C
    F -->|List SubnetResultIPv6| C

    classDef ui fill:#1E293B,stroke:#38BDF8,stroke-width:2px,color:#F1F5F9;
    classDef dom fill:#064E3B,stroke:#10B981,stroke-width:2px,color:#F1F5F9;

    class A,B,C ui;
    class D,E,F dom;
```

---

## 🔀 Flujo de Cálculo VLSM, Validación y Exportación

```mermaid
sequenceDiagram
    autonumber
    actor Usuario as Ingeniero / Estudiante
    participant Main as MainActivity (Material 3)
    participant Val as IPValidator
    participant Calc as VLSMCalculator (IPv4 / IPv6)
    participant Res as ResultActivity

    Usuario->>Main: Ingresa red CIDR + subredes (o presiona Cargar ejemplo)
    Main->>Val: validateIPv4 / validateIPv6
    Val-->>Main: ValidationResult.Success o Error específico
    Main->>Calc: Ordena subredes de mayor a menor y enmascara baseNetwork
    Calc-->>Res: Entrega SubnetResultIPv4 / SubnetResultIPv6 sin solapamientos
    Usuario->>Res: Revisa tabla monospace y pulsa Compartir (ACTION_SEND)
```

---

## ✨ Mejoras Aplicadas en Código y UI

* **Corrección matemática IPv4 (`VLSMCalculatorIPv4.kt`):** Enmascara automáticamente `baseNetwork` según `basePrefix` antes de iniciar la asignación (evitando errores cuando el usuario ingresa una IP de host como `192.168.1.100/24`), verificada con test unitario dedicado en `VLSMCalculatorIPv4Test.kt`.
* **Rediseño UI Material 3 (`DayNight` Claro/Oscuro):** Banner dinámico azul (IPv4) / púrpura (IPv6), 3 tarjetas `MaterialCardView` con `OutlinedBox`, ejemplos precargados en 1 toque, limpieza instantánea, encabezados IPv4 azules corregidos, fuente `monospace` en direcciones/prefijos y exportación en texto plano.

---

## 📂 Estructura del Repositorio

```text
CalculadoraVLSM/
├── app/src/main/java/com/example/calculadoravlsm/
│   ├── MainActivity.kt                  # Entradas Material 3, ejemplos y validación
│   ├── ResultActivity.kt                # Tabla de resultados y botón compartir
│   ├── adapter/                         # SubnetInputAdapter, ResultAdapterIPv4/IPv6
│   ├── logic/
│   │   ├── Subnet.kt                    # Modelos y excepciones de capacidad
│   │   ├── VLSMCalculatorIPv4.kt        # Motor IPv4 con enmascarado de red base + RFC 3021
│   │   └── VLSMCalculatorIPv6.kt        # Motor IPv6 con BigInteger 128-bit
│   └── util/IPValidator.kt              # Validación CIDR con sealed class ValidationResult
└── app/src/test/java/com/example/calculadoravlsm/
    ├── logic/VLSMCalculatorIPv4Test.kt
    ├── logic/VLSMCalculatorIPv6Test.kt
    └── util/IPValidatorTest.kt
```

---

## 🧪 Compilación y Pruebas

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
*(Recomendado abrir/compilar desde **Android Studio**; los binarios `.apk` compilados se publican en **GitHub Releases**).*
