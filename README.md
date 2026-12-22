<div align="center">
    <img src="wear/src/main/res/drawable/ic_launcher.png" alt="Reply Banner" width="20%" />
    <h1>🏋️ Reply</h1>
    <p><strong>Your personal, offline-first workout and training tracker for Android &amp; Wear OS.</strong></p>
</div>

**Reply** is a privacy-friendly, offline-capable gym and workout tracking app built with Jetpack Compose and Material 3. It combines a full-featured Android mobile app with a standalone Wear OS companion app and a shared core module, keeping your training data local and optionally synced between your phone and watch.

---

## ✨ Features

### 📱 Mobile App (`:app`)
- **Active Workout Tracking:** Log sets, reps, weights, and notes in seconds with quick weight steppers and foreground workout service support.
- **Exercises & Routines:** Create, edit, and organize exercises and reusable workout plans/routines.
- **Progress & Statistics:** Inspect workout history, per-exercise progress and volume graphs, session line charts, and an overview dashboard.
- **Health Connect:** Integrate workout data with Android Health Connect.
- **Home Screen Widget:** Quick-access Glance widget for your home screen.
- **Local Backups:** Export and restore your local training data.

### ⌚ Wear OS App (`:wear`)
- **Standalone Smartwatch Tracking:** Track active workouts, sets, reps, and weights directly on your wrist without needing your phone nearby.
- **Rest Timer & Heart Rate:** Built-in rest timer alarms, ongoing activity notifications, and Wear Health Services heart rate monitoring.
- **Tiles & Complications:** Quick-launch Wear OS Tile and watch face complication support.
- **On-Watch History & Stats:** Review exercise history, progress charts, and volume statistics right on the watch.

### 🔄 Sync & Persistence (`:core`)
- **Offline-First Storage:** On-device persistence powered by **Room** and **DataStore**—no account or cloud required.
- **Phone ↔ Watch Sync:** Bidirectional synchronization over the **Wearable Data Layer** with automatic sync and conflict-aware merging.

---

## 🏗️ Project Structure

```text
Reply/
├── app/     # Android mobile application (org.strawberryfoundations.reply)
├── wear/    # Wear OS smartwatch application (org.strawberryfoundations.wear.reply)
└── core/    # Shared Room database, DataStore, models, stats & Data Layer sync
```

---

## 🛠️ Tech Stack

- **Language:** Kotlin (`2.5.0`)
- **UI:** Jetpack Compose, Material 3, Wear Compose Material 3, Horologist, Jetpack Glance
- **Persistence:** Room, Preferences & Proto DataStore, Kotlinx Serialization
- **Wearable & Health:** Play Services Wearable Data Layer, Wear Tiles & Complications, Health Connect, Health Services
- **Testing:** JUnit 4, Kotlinx Coroutines Test, Robolectric, Roborazzi

---

## 📋 Requirements

- **Android Studio** (latest stable recommended)
- **JDK 17**
- **Minimum SDK:** 33 (Android 13 / Wear OS 4+)
- **Compile SDK:** 37 (`targetSdk` 37 for `:app`, 36 for `:wear`)

---

## 🚀 Getting Started

1. **Clone the repository:**
   ```bash
   git clone https://github.com/Strawberry-Foundations/reply.git
   cd reply
   ```
2. **Open in Android Studio** and let Gradle sync complete.
3. **Select a run configuration:**
   - Run `:app` on an Android phone/emulator.
   - Run `:wear` on a Wear OS watch/emulator.

---

## 🔨 Build & Test

### Build Debug APKs
```bash
./gradlew :app:assembleDebug
./gradlew :wear:assembleDebug
```

### Build Release APKs
```bash
./gradlew :app:assembleRelease
./gradlew :wear:assembleRelease
```

### Run Tests
```bash
# Run unit tests across all modules
./gradlew test

# Or run per module
./gradlew :core:testDebugUnitTest
./gradlew :app:testDebugUnitTest
./gradlew :wear:testDebugUnitTest

# Run instrumentation tests (requires connected device/emulator)
./gradlew :app:connectedDebugAndroidTest
```

---

## 🔄 Wearable Data Layer Sync

`:app` and `:wear` communicate over the Google Play Services Wearable Data Layer. Both apps must share a compatible `applicationId` (`org.strawberryfoundations.reply`) and signing key for end-to-end sync.

Relevant Data Layer paths:
- `/db-sync` — Database snapshot sync from phone to watch
- `/db-sync-from-wearable` — Database snapshot sync from watch to phone
- `/request-sync` — Request a sync snapshot from the paired device
- `/sync/notify` — Notify the paired device that a new snapshot is available

---

## 🤝 Contributing

Bug reports, feature suggestions, and pull requests are welcome! Feel free to open an issue or submit a PR.

---

## 📄 License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.
