# DriveBridge

A standalone Android Studio project for the DriveBridge phone-to-car-screen companion app.

**Repository:** `Elrashdan/DriveBridge`

## Build APK

GitHub Actions builds a debug APK automatically after source setup. Open **Actions → DriveBridge Android Build**, then download the **DriveBridge-debug-apk** artifact from a successful run.

The first workflow run expands the source archive into the repository, commits the normal Android project files to `main`, and builds the APK. Subsequent pushes build directly from the checked-in source.

## Project

- Kotlin + Jetpack Compose + Material 3
- Arabic RTL and English resources
- minSdk 26, targetSdk 35, compileSdk 37
- Local car-care records, diagnostics, USB/TCP transport adapters and Android Auto integration scaffolding

## Important integration status

This is an initial development foundation, not a completed Android Auto-to-Carbit bridge. The Android Auto protocol driver is intentionally unconfigured, and the proprietary Carbit QD/PXC/MIRROR protocol must be implemented from authorized hardware captures. The app must not report a successful projection session until those protocols are implemented and tested.

No third-party private key or head-unit certificate is bundled. Do not upload private keys, certificates, device logs containing personal data, or vehicle identifiers to this repository.
