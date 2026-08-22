# FreeCAD Viewer

FreeCAD Viewer is an offline-first Android MVP for opening local FreeCAD `.FCStd` files and displaying them through a bundled WebView-based viewer.

The initial product scope is intentionally narrow: FreeCAD `.FCStd` files only. STEP, STL, OBJ, GLTF, and other formats are future additions, not part of this MVP.

## Acknowledgements and Project Context

Thank you to the creator and maintainers of [Online3DViewer](https://github.com/kovacsv/Online3DViewer), which this project is based on and uses as its bundled viewer.

This project was created to test the capabilities of LLMs in creating new functional products. It therefore also includes the Codex sessions and planning chats used during development. Planning was done using ChatGPT, and coding was done using Codex.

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

How I Test using adb device
```
.\gradlew.bat assembleDebug                                                                                                    
>> .\gradlew.bat installDebug                                               
>> & $env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe shell am start -n com.noubar.freecadviewer/com.freecadviewer.MainActivity
```

For the local release checklist and release APK command, see [RELEASE.md](RELEASE.md). Release signing keys are not committed to this repository.

## Offline Privacy Promise

The app does not declare `INTERNET` or `ACCESS_NETWORK_STATE` permissions. It does not include Firebase, analytics, crash reporting, ads, tracking, account login, or remote config.

## Offline Privacy Verification

Run the automated offline/privacy gate with:

```sh
./gradlew verifyOfflinePrivacy
```

On Windows:

```powershell
.\gradlew.bat verifyOfflinePrivacy
```

The task checks the source manifest and merged debug manifest for forbidden network or broad-storage permissions, including `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_NETWORK_STATE`, `MANAGE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE`, and `WRITE_EXTERNAL_STORAGE`.

It also scans app source and bundled viewer assets for obvious remote runtime URLs and tracking references such as Firebase, Crashlytics, Sentry, AdMob, Google Analytics, DoubleClick, Google Tag Manager, Facebook tracking, Mixpanel, Amplitude, and Segment analytics identifiers. The local AndroidX WebViewAssetLoader origin is allowlisted.

The report prints `PASS` or `FAIL` and includes file paths and line numbers for failures where possible. `assembleDebug` depends on this check, so debug builds fail if a forbidden permission or remote script reference is added.

## Local File Opening

The `Open .FCStd File` button uses Android Storage Access Framework with `ACTION_OPEN_DOCUMENT`. The app asks the system picker for `application/octet-stream` and `*/*` because FreeCAD `.FCStd` files do not always have a registered MIME type.

After the user selects a document, the app validates the filename extension and accepts only `.fcstd` / `.FCStd` for this MVP. Unsupported files remain on the home screen and show a friendly error.

Accepted files are read locally through `ContentResolver` and copied into app-private cache storage using a generated safe filename. The original document is not uploaded, shared, modified, or deleted. The viewer screen receives a generated cache filename, not the original file path, and exposes only that selected file to the WebView at:

```text
https://appassets.androidplatform.net/selected-file/model.fcstd
```

The WebView cannot browse arbitrary local files. It can load only the bundled viewer assets and the one selected cached `.FCStd` file.

The MVP maximum file size is currently 100 MB. Empty files, files that cannot be opened, copy failures, unsupported extensions, and files over the limit all show readable errors.

Temporary `.FCStd` copies older than 7 days are deleted automatically. The Privacy screen shows the current temporary file cache size and includes a `Clear temporary files` button.

## Bundled Viewer

Online3DViewer is vendored under:

```text
third_party/Online3DViewer
```

The Android app remains the main project. Online3DViewer is used only as bundled local WebView assets inside the APK. The native Android file picker still accepts only FreeCAD `.FCStd` files for the MVP.

```text
app/src/main/assets/viewer/index.html
```

The viewer is loaded through AndroidX WebKit `WebViewAssetLoader` from the local HTTPS-style origin:

```text
https://appassets.androidplatform.net/assets/viewer/index.html
```

The app does not load viewer scripts, CSS, fonts, workers, WASM, models, analytics, telemetry, Google Fonts, or CDN assets at runtime.

## Updating Online3DViewer

1. Replace or update `third_party/Online3DViewer` from the official repository.
2. Record the exact upstream commit in `THIRD_PARTY_NOTICES.md`.
3. Reapply the local offline patch:
   - `occt-import-js` must load from `https://appassets.androidplatform.net/assets/viewer/libs/occt-import-js/`.
   - Optional external runtime library loading must stay disabled for non-MVP formats.
   - Remote sharing/CDN references must stay removed from bundled runtime assets.
4. Install dependencies and build the website bundle:

```powershell
cd third_party\Online3DViewer
npm ci
npm install occt-import-js@0.0.22 --no-save
npm run build_website
```

5. Copy runtime assets into the Android app:

```powershell
cd ..\..
Remove-Item app\src\main\assets\viewer\* -Recurse -Force
Copy-Item third_party\Online3DViewer\build\website\* app\src\main\assets\viewer\ -Recurse
New-Item -ItemType Directory -Force app\src\main\assets\viewer\libs\occt-import-js
Copy-Item third_party\Online3DViewer\node_modules\occt-import-js\dist\* app\src\main\assets\viewer\libs\occt-import-js\ -Recurse
New-Item -ItemType Directory -Force app\src\main\assets\viewer\assets\envmaps
Copy-Item third_party\Online3DViewer\website\assets\envmaps\* app\src\main\assets\viewer\assets\envmaps\ -Recurse
```

6. Restore the app-specific files if the copy removed them:
   - `app/src/main/assets/viewer/index.html`
   - `app/src/main/assets/viewer/offline-freecad-viewer.js`
   - `app/src/main/assets/viewer/offline-freecad-viewer.css`
7. Patch `app/src/main/assets/viewer/libs/occt-import-js/occt-import-js-worker.js` so `importScripts` and `locateFile` use the local app asset origin.

## Verifying Offline Assets

Scan bundled viewer assets for external runtime URLs:

```powershell
rg -n "cdn|google|analytics|telemetry|https?://" app\src\main\assets\viewer
```

Expected findings should be limited to local app asset URLs, data URI metadata, SVG XML namespaces, or license/comment text. There must be no CDN script/style/font references and no remote runtime asset references.

Build and verify the Android manifest:

```powershell
.\gradlew.bat assembleDebug
Select-String -Path app\src\main\AndroidManifest.xml -Pattern 'INTERNET|ACCESS_NETWORK_STATE|READ_EXTERNAL_STORAGE|MANAGE_EXTERNAL_STORAGE'
```

The manifest scan should return no matches.
