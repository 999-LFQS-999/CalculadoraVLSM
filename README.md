<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0F172A,50:0284C7,100:38BDF8&height=200&section=header&text=Calculadora%20VLSM%20v2.0&fontSize=44&fontColor=F8FAFC&desc=Motor%20IPv4%20RFC%203021%20%2B%20IPv6%20128-bit%20%2B%20Cisco%20IOS%20CLI%20%2B%20Web%20Studio&descSize=16&descColor=E0F2FE" width="100%" />

# 📱 Calculadora VLSM v2.0 (Android + Web Studio en Render)

[![Kotlin](https://img.shields.io/badge/Kotlin-Android%20%2B%20JVM%20Puro-7F52FF?logo=kotlin&logoColor=white&style=for-the-badge)](https://kotlinlang.org/) [![Material 3](https://img.shields.io/badge/UI-Material%203%20DayNight-3B82F6?logo=materialdesign&logoColor=white&style=for-the-badge)](https://m3.material.io/) [![Cisco IOS](https://img.shields.io/badge/Export-Cisco%20IOS%20CLI%20%2B%20CSV-0EA5E9?style=for-the-badge)](app/src/main/java/com/example/calculadoravlsm/logic/NetPlanExporter.kt) [![Live Demo](https://img.shields.io/badge/Live%20Demo-Render%20Online-00E5FF?logo=render&logoColor=black&style=for-the-badge)](https://calculadora-vlsm-studio.onrender.com) [![Tests](https://img.shields.io/badge/Tests-52%2F52%20JUnit%204%20%2B%20Node-10B981?style=for-the-badge)](app/src/test/java/com/example/calculadoravlsm/logic/NetPlanExporterTest.kt)

</div>

---

### 🌟 Resumen Ejecutivo & Propuesta Técnica

🌐 **Demo Interactiva en Vivo:** [https://calculadora-vlsm-studio.onrender.com](https://calculadora-vlsm-studio.onrender.com)

**Calculadora VLSM Studio v2.0** evoluciona una aplicación Android nativa para ingeniería de redes en una solución multiplataforma lista para producción y portafolio web:

1. **App Android Nativa (`app/` — Kotlin + Material 3 `DayNight`):** Separa completamente el dominio matemático (`logic/`) de Android, con cálculo IPv4 (**RFC 3021 `/31` y `/32`**, enmascaramiento `baseNetwork`), cálculo IPv6 (**128-bit `BigInteger`** con compresión `::`), cálculo exacto de **utilización y bloques CIDR libres** y exportación multi-formato desde `ResultActivity` (**Texto Plano**, **Script Cisco IOS CLI**, **Markdown** y **CSV**).
2. **Estudio Web en Vivo para Render (`web/` + `render.yaml`):** Ejecuta en el navegador el motor matemático real **IPv4 + IPv6 (`BigInt`)** con mapa visual de ocupación CIDR, topologías de ejemplo en 1 clic, copia/descarga de scripts **Cisco IOS Router-on-a-Stick + DHCP Pools**, **Markdown** y **CSV**.

---

## 🏛️ Arquitectura: Dominio Matemático Puro + Exportador + Web Studio

```mermaid
flowchart TD
    subgraph Kotlin["ANDROID NATIVO (KOTLIN + MATERIAL 3)"]
        M["MainActivity + ResultActivity (Menu Exportacion Multi-Formato)"]
        V4["VLSMCalculatorIPv4 (Enmascarado + RFC 3021 /31 y /32)"]
        V6["VLSMCalculatorIPv6 (BigInteger 128-bit + Compresion ::)"]
        Exp["NetPlanExporter (Cisco IOS CLI + CSV + Markdown + Bloques Libres)"]
        M --> V4 --> Exp
        M --> V6 --> Exp
    end

    subgraph WebStudio["WEB STUDIO EN RENDER (REACT 18 + VITE)"]
        App["VLSM Studio UI (Mapa CIDR + Presets + Tabs Exportacion)"]
        Js["vlsmEngine.js (Motor IPv4 + IPv6 BigInt)"]
        App <--> Js
    end
```

---

## ✨ Novedades v2.0

* **Generador Cisco IOS CLI (`NetPlanExporter.kt` / `vlsmEngine.js`):** Crea subinterfaces `GigabitEthernet0/0.<vlan>` (`encapsulation dot1Q`, `ip address` / `ipv6 address`) y bloques `ip dhcp pool` omitiendo enlaces `/31` y `/32`.
* **Análisis de Utilización y Bloques CIDR Libres:** Calcula el porcentaje de uso del bloque base y descompone el espacio sobrante en prefijos CIDR exactos (por ejemplo, `192.168.10.192/26`).
* **Pruebas Exhaustivas (`52/52` JUnit 4 + `2/2` Node):** Valida cálculo IPv4, IPv6, `IPValidator`, descomposición libre CIDR y exportadores Cisco/CSV/Markdown.

---

## 🧪 Compilación y Pruebas Verificadas

```powershell
# 1. Android: Suite completa JUnit 4 (52/52 tests OK)
.\gradlew.bat :app:testDebugUnitTest --no-daemon

# 2. Web Studio: Pruebas, ESLint y Build Vite
npm --prefix web install
npm --prefix web test
npm --prefix web run lint
npm --prefix web run build
```

<div align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:38BDF8,50:0284C7,100:0F172A&height=110&section=footer&text=Calculadora%20VLSM%20Studio%20v2.0%20%C2%B7%20RFC%203021%20%2B%20Cisco%20IOS&fontSize=18&fontColor=F8FAFC" width="100%" />
</div>
