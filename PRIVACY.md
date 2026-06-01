# Privacy

FreeCAD Viewer is designed as a 100% offline MVP.

- Files stay on the device.
- The app does not request internet access.
- The app does not request network state access.
- The app does not include analytics.
- The app does not include ads or tracking SDKs.
- The app does not require accounts or login.
- Temporary copied files are stored only inside this app's private storage.
- Temporary files can be cleared from the Privacy screen.
- Old temporary `.FCStd` copies are automatically deleted after 7 days.
- The original files selected through Android's file picker are never modified or deleted by the app.

The Android manifest must not contain:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```
