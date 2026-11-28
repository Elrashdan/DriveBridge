# Publish this project to a new GitHub repository

This package is intentionally independent of the existing `Sagadrive` repository.

1. In the GitHub account, create a new **empty** repository named `DriveBridge` (or another name you choose). Do not initialize it with a README, license or `.gitignore`; this package already contains those files.
2. Extract this ZIP. Upload the **contents** of the extracted project folder to the root of the new repository. Keep the hidden `.github/workflows/android-build.yml` path intact.
3. Commit the upload to the `main` branch.
4. Open **Actions** in the new repository. The `DriveBridge Android Build` workflow runs on pushes to `main`/`master`, pull requests, and manual dispatch.
5. When a run succeeds, download `DriveBridge-debug-apk` from the workflow run's **Artifacts** section. Extract the artifact ZIP to get `app-debug.apk`.

The workflow uses JDK 17, Android SDK Platform 37 / Build Tools 37.0.0 and Gradle 9.6.0. The project uses AGP 9.4.0, `compileSdk 37`, `targetSdk 35` and `minSdk 26`.

The artifact is a debug APK for testing, not a Play Store-signed release. A successful CI build does not mean the undocumented Android Auto / Carbit protocols are implemented; see `README.md` for the current integration boundaries.
