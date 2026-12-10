# FitNect ✦ — BLE GATT Wearable Telemetry, Health ForegroundService & AI Coach

A connected fitness & wearable biometrics Android application built with **Kotlin**, **Jetpack Compose (`Canvas`)**, **Clean Architecture (MVI)**, **Bluetooth Low Energy (BLE GATT `0x180D`)**, **Android 14+ Health `ForegroundService`**, **Room SQLite**, and an **AI Injury-Aware Recovery Coach**.

<p align="center">
  <!-- Paste your GitHub issue-uploaded GIF or screenshot URL here -->
  <img src="https://github.com/user-attachments/assets/YOUR-FITNECT-GIF-ID-HERE" alt="FitNect Demo" width="320"/>
</p>

---

## ✨ Key Engineering Highlights

1. **Bluetooth SIG GATT `0x180D` / `0x2A37` Binary Packet Decoder**
   - `BleHeartRateEngine` decodes authentic Bluetooth Heart Rate Measurement payloads according to the official SIG bitmask specification:
     - **Bit 0 (`0x01`):** Dynamic `UINT8` vs. little-endian `UINT16` BPM decoding.
     - **Bits 1–2 (`0x06`):** Skin-sensor contact validation.
     - **Bit 3 (`0x08`):** Optional Energy Expended byte-offset handling.
     - **Bit 4 (`0x10`):** `1/1024`-second RR-interval extraction converted to milliseconds for live HRV tracking.
   - Routes both real hardware notifications and the 1 Hz Polar H10 emulator stream through the same binary decoder.

2. **Zero-Allocation 60fps PQRST ECG `Canvas` & Dynamic Heart-Rate Zones**
   - `EcgGraph` renders a continuous glowing PQRST electrocardiogram waveform by caching and calling `.reset()` on `Path` and `Brush` instances outside the draw loop to prevent frame-drop GC pauses.
   - Dynamically classifies incoming BPM across 5 training zones (`Z1 Recovery` $\rightarrow$ `Z5 Peak Anaerobic`), animating the zone highlight bar and syncing the heartbeat icon cadence to live BPM.

3. **Android 14+ (`API 34+`) Health `ForegroundService` & Persistent Notification**
   - Declares `FOREGROUND_SERVICE_HEALTH` and invokes `startForeground(..., ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)` to keep workout tracking alive when the screen locks or the app is backgrounded.
   - Syncs live BPM, active heart-rate zone, pause state, and elapsed timer directly to a low-priority ongoing notification.

4. **AI Injury-Aware Workout Adaptation & Room / Health Connect Ledger**
   - `AiRecoveryCoach` rewrites exercise selection, rest intervals, and readiness cues from natural-language prompts (e.g., *"30 min dumbbell session, lower back is sore"*, *"20 min HIIT sprint intervals"*, *"45 min low-impact Zone 2 recovery"*).
   - Persists completed workout summaries (duration, avg/peak BPM, active kcal) to Room (`FitNectDatabase`) and exports records to Health Connect.

---

## 🏗️ BLE & MVI Architecture Overview

```mermaid
flowchart LR
    BLE["BleHeartRateEngine\n(1 Hz GATT 0x180D / 0x2A37 Decoder)"] -->|BPM, RR-ms, Battery| VM["FitNectViewModel\n(MVI StateFlow + Calorie Engine)"]
    UI["FitNectScreen\n(Zero-Alloc ECG Canvas + Zone Bar)"] -->|FitNectIntent| VM
    VM -->|Natural Language Prompt| AI["AiRecoveryCoach\n(Injury & Zone Adapter)"]
    VM <-->|Persist / Observe Sessions| Room["FitNectDao\n(Room + Health Connect Ledger)"]
    VM -->|Live BPM & Elapsed| FGS["WorkoutForegroundService\n(API 34+ Health Notification)"]
    VM -->|Immutable FitNectUiState| UI
```

---

## 🚀 Getting Started

1. **Clone & Run:**
   Open the project in Android Studio and launch on any Android Emulator or physical device.
2. **Test the Live Telemetry & Coach Flows:**
   - Observe the 1 Hz live BPM, RR-interval (`ms`), 5-zone highlight bar, and zero-allocation PQRST ECG waveform.
   - Tap **`⏸ Pause Service`** to watch HR recover while the elapsed timer holds, then tap **`■ End & Sync Health Connect`** to persist the session to Room and update the top-right sync counter.
   - Enter **`20 min HIIT sprint intervals`** or **`45 min low-impact Zone 2 recovery`** in the bottom AI Coach bar to regenerate the active workout plan.
3. **Run the Unit Test Suite:**
   ```bash
   ./gradlew testDebugUnitTest
   ```
