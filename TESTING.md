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
- Confirm the WebView displays `Offline Viewer Loaded`.
- Confirm the WebView displays `Waiting for .FCStd file...`.
- Confirm `AndroidManifest.xml` has no `INTERNET` permission.
- Confirm `AndroidManifest.xml` has no `ACCESS_NETWORK_STATE` permission.
