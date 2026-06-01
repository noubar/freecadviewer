# FreeCAD Viewer

FreeCAD Viewer is an offline-first Android MVP for opening local FreeCAD `.FCStd` files and displaying them through a bundled WebView-based viewer.

The initial product scope is intentionally narrow: FreeCAD `.FCStd` files only. STEP, STL, OBJ, GLTF, and other formats are future additions, not part of this MVP.

## Requirements

- Android Studio or Android SDK command-line tools
- JDK 17
- Android SDK platform 35

This project uses:

- Kotlin
- Gradle Android project
- Android Gradle Plugin 8.8.2
- Jetpack Compose
- Android WebView
- Minimum SDK 26

## Build

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

On macOS/Linux or a shell that supports the Gradle wrapper script:

```sh
./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Offline Privacy Promise

The app does not declare `INTERNET` or `ACCESS_NETWORK_STATE` permissions. It does not include Firebase, analytics, crash reporting, ads, tracking, account login, or remote config.

## Local File Opening

The `Open .FCStd File` button uses Android Storage Access Framework with `ACTION_OPEN_DOCUMENT`. The app asks the system picker for `application/octet-stream` and `*/*` because FreeCAD `.FCStd` files do not always have a registered MIME type.

After the user selects a document, the app validates the filename extension and accepts only `.fcstd` / `.FCStd` for this MVP. Unsupported files remain on the home screen and show a friendly error.

Accepted files are read locally through `ContentResolver` and copied into app-private cache storage using a generated safe filename. The original document is not uploaded, shared, or sent anywhere. The viewer screen receives the private cached file reference and loads the bundled local WebView asset from `app/src/main/assets/viewer/index.html`.

The MVP maximum file size is currently 100 MB. Empty files, files that cannot be opened, copy failures, unsupported extensions, and files over the limit all show readable errors.

The bundled placeholder viewer loads from:

```text
app/src/main/assets/viewer/index.html
```
