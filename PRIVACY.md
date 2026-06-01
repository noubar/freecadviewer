# Privacy

FreeCAD Viewer is designed as a 100% offline MVP.

- Files stay on the device.
- The app does not request internet access.
- The app does not request network state access.
- The app does not include analytics.
- The app does not include ads or tracking SDKs.
- The app does not require accounts or login.
- Temporary files are local only.

The Android manifest must not contain:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```
