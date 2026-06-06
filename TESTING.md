# Testing

This MVP is intentionally scoped to local FreeCAD `.FCStd` files only. Do not treat STEP, STL, OBJ, GLTF, or other formats as supported MVP inputs.

## Automated Checks

Run the JVM unit tests:

```powershell
.\gradlew.bat testDebugUnitTest
```

Run the offline privacy scanner:

```powershell
.\gradlew.bat verifyOfflinePrivacy
```

Run a debug build. `assembleDebug` also runs the offline privacy check:

```powershell
.\gradlew.bat assembleDebug
```

## Manual Test Files

Do not add copyrighted CAD files to this repository.

Create simple local FreeCAD files by following [docs/test-files.md](docs/test-files.md). Keep them outside the repo unless they are your own intentionally shared test artifacts.

## Manual Test Matrix

| # | Scenario | Expected result |
|---|---|---|
| 1 | Open a small `.fcstd` cube file | File picker accepts it, the file is copied to app-private cache, and the cube loads in the viewer. |
| 2 | Open a `.fcstd` cylinder file | The cylinder loads and can be inspected. |
| 3 | Open a `.fcstd` boolean cut file | The model loads, or a clear parser/unsupported-feature message is shown if the geometry is unsupported. |
| 4 | Open a `.fcstd` part design body file | The body loads, or a clear unsupported-feature message is shown. |
| 5 | Open a `.fcstd` file with hidden objects | Visible geometry loads; hidden-only content may show the no-visible-geometry message. |
| 6 | Open a larger `.fcstd` file below the MVP limit | The app shows loading state, then loads or reports a readable parsing/geometry error. |
| 7 | Try an unsupported `.txt` file | The app stays on Home and shows a readable unsupported-file error. |
| 8 | Try an unsupported `.step` file | The app rejects it for the MVP and does not advertise STEP support. |
| 9 | Try a renamed unsupported file with `.fcstd` extension | The app accepts the extension but the viewer shows a readable parse/unsupported-content error. |
| 10 | Turn on airplane mode and open a cached or new `.fcstd` file | The app still works without network access. |
| 11 | Verify no `INTERNET` permission in the merged manifest | `.\gradlew.bat verifyOfflinePrivacy` passes and reports no forbidden permissions. |
| 12 | Verify cache cleanup | Privacy screen shows cache size; `Clear temporary files` removes cached files and recent entries. |
| 13 | Rotate, zoom, and pan a loaded model | Existing viewer controls respond smoothly. |
| 14 | Verify external WebView links are blocked | Any attempted non-local navigation is blocked and logged with the local WebView tag. |

## WebView Offline Checks

- Confirm the viewer page loads from `https://appassets.androidplatform.net/assets/viewer/index.html`.
- Confirm the selected model is requested only through `https://appassets.androidplatform.net/selected-file/model.fcstd`.
- Confirm `occt-import-js-worker.js`, `occt-import-js.js`, and `occt-import-js.wasm` load from bundled app assets.
- Check for remote references:

```powershell
rg -n "cdn|jsdelivr|unpkg|googleapis|gstatic|googletag|analytics|telemetry|https?://" app\src\main\assets\viewer
```

Only documented local WebViewAssetLoader references should appear in app runtime assets.
