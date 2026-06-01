# Testing

Placeholder test plan.

Initial manual checks:

- Build with `./gradlew assembleDebug`.
- Launch the app.
- Confirm the home screen title is `Offline FreeCAD Viewer`.
- Tap `Open .FCStd File` and select a local `.FCStd` file.
- Confirm unsupported extensions show a readable error and do not navigate to the viewer.
- Confirm files over 100 MB show a readable size warning.
- Confirm empty `.FCStd` files show a readable error.
- Confirm the viewer screen opens.
- Confirm the viewer screen shows the selected file copied to private cache.
- Confirm the WebView loads the bundled Online3DViewer UI from local app assets.
- Confirm a selected `.FCStd` file is requested through `https://appassets.androidplatform.net/selected-file/model.fcstd`.
- Confirm `occt-import-js-worker.js`, `occt-import-js.js`, and `occt-import-js.wasm` are requested through `https://appassets.androidplatform.net/assets/viewer/libs/occt-import-js/`.
- Confirm external URL attempts are blocked in logcat with the `FreeCadViewerWebView` tag.
- Confirm no CDN references are present with `rg -n "cdn|jsdelivr|unpkg|googleapis|gstatic|googletag|analytics|telemetry" app\src\main\assets\viewer`.
- Confirm `AndroidManifest.xml` has no `INTERNET` permission.
- Confirm `AndroidManifest.xml` has no `ACCESS_NETWORK_STATE` permission.
