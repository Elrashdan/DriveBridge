# DriveBridge — Android Studio project

DriveBridge is an independent Android companion-app foundation for a phone-to-car-screen experiment. It uses Kotlin, Jetpack Compose, Material 3, DataStore, coroutines and Android USB/media APIs.

## Current project status

This source package contains a working app structure and implemented local features, but it is **not yet a functioning Android Auto-to-Carbit bridge**. The supplied analysis explicitly states that the exact Carbit QD/PXC/MIRROR wire protocol is undocumented and that the Android Auto wire details are not present in the supplied notes. The project therefore keeps those integration points replaceable and does not simulate a successful connection.

### Implemented in this first source build

- Single-activity Compose application with Arabic RTL / English resources, dark dashboard theme, Setup, Home, Nearby, Settings, Help, About, Dashboard and Car Care screens.
- DataStore-backed video/audio/connection preferences and local car-care JSON records: maintenance, fuel, expenses, workshops, emergency contacts and vehicle profile.
- Fuel-consumption calculation (km/L) from entered odometer/fuel records.
- Diagnostic ring buffer, log export, hex protocol-sniffer utility and an FPS counter.
- USB Accessory permission request, a USB Accessory transport adapter, TCP socket transport and a clearly marked ADB-style adapter stub.
- H.264 MediaCodec decoder/encoder scaffolding, a virtual-display helper, audio playback/capture wrappers, touch keyboard and a dashboard presentation.
- Provisional protobuf primitives, a provisional frame reassembler, configurable AA capability model, user-supplied certificate/key loader and TLS engine factory.
- A documented **DriveBridge reference transport envelope** (`DBRG`) and tests for its byte framing. This is a development/test protocol, not the Proton/Carbit protocol.

### Integration work still required before projection can work

1. **Android Auto head-unit protocol:** `AndroidAutoServer` is an orchestration boundary. Its default `UnconfiguredAaProtocolDriver` intentionally throws `ProtocolNotConfiguredException`. The supplied prompt does not define the verified AA message IDs, channel negotiation, authentication sequence, crypto framing or complete SSLEngine pump. `AaFraming` and `AaProtobuf` are low-level/provisional utilities, not a certified AA implementation.
2. **Carbit screen protocol:** `CarProtocol` currently documents a small DBRG reference envelope. It does not speak the proprietary QD/PXC/MIRROR protocol used by the vehicle screen. Replace it with a protocol implementation derived from captures made on hardware you own or are authorized to test.
3. **Wireless discovery:** the scanner intentionally reports that vendor discovery is not configured. It does not probe arbitrary local-network ports or label unrelated network devices as car screens.
4. **Live vehicle values:** speed, odometer, lamps and OBD data remain unavailable until a real vehicle-data transport is implemented. The UI displays an em dash rather than fabricated values.
5. **Audio routing and touch:** Android manages Bluetooth routing. The current preference is a hint for a future routing implementation, not a guarantee that audio is sent over A2DP. Touch mapping needs the actual display dimensions and vendor coordinate protocol.
6. **Profiles/update UI:** the data models and update-check helper are present as foundations; the full multi-profile manager and in-app update flow are not finished in this first build.

## Build requirements

- Android Studio with Android Gradle support.
- JDK 17.
- Android SDK Platform 35 and Build Tools installed.
- Internet access on the first Gradle sync so Gradle and Maven dependencies can be downloaded.

The project is configured with `minSdk 26`, `targetSdk 35`, `compileSdk 37`, AGP `9.4.0`, built-in Kotlin with Compose compiler plugin `2.4.10`, Compose BOM `2026.11.01` and Gradle `9.6.0`. The compile SDK is newer than the target SDK because the current Compose library release requires API 37; the app's target behavior remains SDK 35.

### Build from a terminal

On macOS/Linux:

```bash
./gradlew :app:assembleDebug
```

On Windows:

```bat
gradlew.bat :app:assembleDebug
```

The included small bootstrap scripts download Gradle 9.6.0 on first use if it is not already installed. They are provided because this generated package does not contain the binary Gradle wrapper JAR. Android Studio can also open the project by selecting the `DriveBridge` folder and syncing the Gradle project.

The debug APK, when successfully built, is created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Android Auto identity files

No private key or third-party head-unit certificate is bundled in this project. The app only reads identity material supplied by the developer/user from:

```text
Android/data/dev.drivebridge/files/aa/headunit.crt
Android/data/dev.drivebridge/files/aa/headunit.key
```

`headunit.crt` must be an X.509 certificate. `headunit.key` must be an unencrypted PKCS#8 private key in PEM or DER form. Use only identity material you are authorized to use. A certificate/key pair alone does not complete AA authentication; the verified head-unit protocol and peer trust policy are still required.

## First run

1. Install the debug build on an Android phone (Android 8.0+).
2. Complete the Setup wizard and grant only the permissions needed for the functions you test.
3. Open Android Auto. Enable developer mode using the Android Auto version entry and start its head-unit server, if that option is available on your device/version.
4. Connect the phone to a USB accessory. Use **Request USB permission** if Android does not prompt automatically.
5. Use Home to inspect the honest connection state. The current AA driver will report that its protocol implementation is missing; it will not show “Connected”.
6. Use Car Care independently of projection to record service visits, fuel fills, expenses, workshops and emergency contacts.

## Protocol capture and development

- `ProtocolSniffer` emits bounded hex dumps and can be connected to a transport before protocol decoding.
- `CarSession` demonstrates how the reference DBRG packet stream can carry video, touch and car-info messages.
- `CarProtocol.StreamDecoder` handles fragmented and coalesced byte-stream packets for the reference envelope.
- Do not treat DBRG packets as Carbit packets. Implement a separate vendor adapter and keep it behind `CarTransport` / `CarProtocol` so the rest of the app is not coupled to reverse-engineered byte layouts.
- Capture only traffic from devices you own or are authorized to test. Avoid storing personal location, phone audio or vehicle identifiers in shared diagnostic logs.

## Project map

```text
app/src/main/java/dev/drivebridge/
  app/          Application, Activity and diagnostics local provider
  connection/   Connection state holder
  settings/     DataStore settings repository
  diagnostics/  Logger, protocol sniffer and performance counters
  aa/           AA identity, provisional framing/protobuf/TLS, service capabilities
  video/        MediaCodec, virtual display and presentations
  link/         USB/TCP transports and DBRG reference protocol
  wireless/     Remembered cars and conservative discovery boundary
  service/      USB foreground service
  care/         Car-care models and JSON/DataStore repository
  update/       HTTPS JSON update-check helper
  ui/           Compose screens and theme
```

## Verification note

This generated environment did not contain an Android SDK or an installed Gradle distribution, and network access from the build container was unavailable. The project files and dependency versions were assembled, but **an APK build could not be run here**. Open the project in Android Studio, sync it, and run `:app:assembleDebug`; fix any SDK/toolchain-specific issues reported by your local installation before testing on a phone.

## Build on GitHub Actions

The project includes `.github/workflows/android-build.yml`. Upload/push the contents of this project folder to the repository root (so `settings.gradle.kts`, `app/`, and `.github/` are at the repository root). The workflow runs on pushes to `main` or `master`, pull requests, and manual runs from the Actions tab. It installs JDK 17, Android SDK API 37/build-tools 37.0.0, and Gradle 9.6.0, then runs `:app:assembleDebug` from the repository root.

After a successful run, open **Actions → DriveBridge Android Build → the latest successful run → Artifacts**, then download `DriveBridge-debug-apk`. The APK is a debug build and is suitable for test installation; a production release should later be signed with a private upload/release key stored in GitHub Actions Secrets.

The workflow invokes the installed Gradle distribution directly because this source archive contains the Gradle wrapper scripts and properties but does not include `gradle/wrapper/gradle-wrapper.jar`. This does not prevent the GitHub workflow from building.

## Ideas for future development

The separate Saga cockpit project was reviewed for ideas that may fit DriveBridge later. These are intentionally kept as a roadmap rather than being presented as already implemented: trip history and CSV export, optional OBD-II telemetry, navigation with sourced speed-limit data, a standalone cockpit/media view, and carefully permissioned voice/call controls. See [`docs/FEATURE_ROADMAP.md`](docs/FEATURE_ROADMAP.md).

## Publishing to a new repository

This project is intended for a **new repository**, separate from `Sagadrive`. See [`GITHUB_UPLOAD.md`](GITHUB_UPLOAD.md) for the one-time upload and Actions steps.
