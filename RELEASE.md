# Release Checklist

FreeCAD Viewer `0.1.0` is a local Android MVP for `.FCStd` files only. Do not position this build as a generic 3D viewer.

## Version

- `versionName`: `0.1.0`
- `versionCode`: `1`
- Primary supported format: FreeCAD `.FCStd`

## Build Commands

Run unit tests:

```powershell
.\gradlew.bat test
```

Run the offline/privacy gate:

```powershell
.\gradlew.bat verifyOfflinePrivacy
```

Build a debug APK:

```powershell
.\gradlew.bat assembleDebug
```

Debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Build a local release APK:

```powershell
.\gradlew.bat assembleRelease
```

Release APK output:

```text
app/build/outputs/apk/release/
```

Release signing keys are not committed to this repository. Keep keystores, passwords, and signing configuration outside source control.

## Required Local Checks

- Run `.\gradlew.bat test`.
- Run `.\gradlew.bat verifyOfflinePrivacy`.
- Build the APK.
- Install on a real Android device.
- Turn on airplane mode and confirm the app still works.
- Open several `.FCStd` files, including cube, cylinder, boolean cut, and part design body test files.
- Rotate, zoom, and pan a loaded model.
- Confirm unsupported `.txt` and `.step` files are rejected for the MVP.
- Confirm a renamed unsupported file with `.fcstd` extension shows a readable parsing error.
- Confirm no network permission appears in Android app settings.
- Confirm `THIRD_PARTY_NOTICES.md` is present and mentions Online3DViewer and bundled `occt-import-js`.

## Privacy Checklist

- No `android.permission.INTERNET`.
- No `android.permission.ACCESS_NETWORK_STATE`.
- No broad storage permissions such as `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, or `MANAGE_EXTERNAL_STORAGE`.
- Files are opened only through Android Storage Access Framework.
- Selected `.FCStd` files are copied only into app-private cache.
- Original user-selected files are never modified or deleted.
- No Firebase, analytics, telemetry, crash reporting, ads, tracking, account login, or remote config.
- WebView loads only bundled local assets and the selected cached file.
- External WebView navigation remains blocked.

## Third-Party License Checklist

- `THIRD_PARTY_NOTICES.md` exists.
- Online3DViewer license is preserved under `third_party/Online3DViewer/LICENSE.md`.
- The exact vendored Online3DViewer commit is documented.
- Bundled `occt-import-js` license files are present under `app/src/main/assets/viewer/libs/occt-import-js/`.
- No third-party runtime asset is loaded from CDN or a remote host.

## Bundled Viewer Asset Checklist

- `app/src/main/assets/viewer/index.html` exists.
- `app/src/main/assets/viewer/o3dv.min.js` exists.
- `app/src/main/assets/viewer/offline-freecad-viewer.js` exists.
- `app/src/main/assets/viewer/offline-freecad-viewer.css` exists.
- `app/src/main/assets/viewer/libs/occt-import-js/occt-import-js.js` exists.
- `app/src/main/assets/viewer/libs/occt-import-js/occt-import-js-worker.js` exists.
- `app/src/main/assets/viewer/libs/occt-import-js/occt-import-js.wasm` exists.

## Manifest Verification

Use the automated task:

```powershell
.\gradlew.bat verifyOfflinePrivacy
```

For a manual source manifest spot check:

```powershell
Select-String -Path app\src\main\AndroidManifest.xml -Pattern 'INTERNET|ACCESS_NETWORK_STATE|ACCESS_WIFI_STATE|CHANGE_NETWORK_STATE|READ_EXTERNAL_STORAGE|WRITE_EXTERNAL_STORAGE|MANAGE_EXTERNAL_STORAGE'
```

The manual check should return no forbidden permission declarations.

## Not Included

- No publishing step.
- No Play Store integration.
- No telemetry.
- No analytics.
- No crash reporting SDK.
- No internet permission.
