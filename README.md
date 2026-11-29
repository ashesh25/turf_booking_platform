# turf_booking_platform

## Project layout

- `android/` - Kotlin and Jetpack Compose player app.
- `functions/` - Firebase Cloud Functions and focused unit tests.
- `web/` - React and TypeScript owner/admin dashboard.
- `firebase.json`, `firestore.rules`, `firestore.indexes.json` - local Firebase Emulator Suite configuration and starter rules.
- `PLAN.md` - product scope and decisions.

## Requirements for local development

- Git.
- Node.js 20 or newer and npm.
- Java 17 or newer. Android Studio is recommended; install the Android SDK and an Android emulator from its SDK Manager.
- Firebase CLI: `npm install -g firebase-tools`.

The Android project requires Android SDK platform 35 and a compatible Android Gradle Plugin installation. Open `android/` in Android Studio, allow Gradle sync, then run the `app` configuration on an emulator or connected Android device. The starter currently has no Gradle wrapper. For terminal builds, install Gradle 8.9+, run `gradle wrapper --gradle-version 8.9` from `android/` once, then use `./gradlew test` (or `gradlew.bat test` in PowerShell).

## Run the dashboard

```powershell
cd web
npm install
npm run dev
```

Vite prints the local URL, usually `http://localhost:5173`.

## Run backend checks and Firebase emulators

```powershell
cd functions
npm install
npm test
npm run build
cd ..
firebase emulators:start --project demo-turf-booking --only auth,firestore,functions,storage
```

The emulator suite uses local data and does not require production credentials. Emulator ports are Auth `9099`, Firestore `8080`, Functions `5001`, Storage `9199`, and the Emulator UI `4000`. The Android app and web dashboard are scaffolded separately and are not yet wired to these emulators.

## Test on Android locally

1. Install Android Studio and its Android SDK Platform 35, Build Tools, and an Android 35 emulator image.
2. Open `android/` in Android Studio and let it sync the Gradle project.
3. Start an emulator, select the `app` run configuration, and press Run. A physical device with USB debugging enabled also works.
4. Run Android unit tests from Android Studio, or from `android/` after generating the wrapper: `./gradlew test` (PowerShell: `./gradlew.bat test`).

The Compose app is currently a UI shell. Firebase app configuration and emulator connections will be added with the first authentication and data workflows. No payment provider, API keys, or production Firebase project is required for the scaffold.