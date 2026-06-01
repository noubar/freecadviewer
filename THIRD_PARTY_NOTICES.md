# Third-Party Notices

## Online3DViewer

- Project: Online3DViewer
- Repository: https://github.com/kovacsv/Online3DViewer
- Vendored location: `third_party/Online3DViewer`
- Upstream commit: `0473d9befb60975ad1fd3b08e89c9649e647c8ea`
- License: MIT
- License file: `third_party/Online3DViewer/LICENSE.md`

Online3DViewer is bundled into the APK as local runtime assets under `app/src/main/assets/viewer/`. The Android app does not load Online3DViewer, its scripts, its styles, or its runtime dependencies from a CDN or remote server.

Local app patch:

- `source/engine/import/importerutils.js` was patched so `occt-import-js` loads from the local app asset origin instead of jsDelivr.
- Optional external runtime library loading for non-MVP formats is disabled.
- Sharing/export generator strings were adjusted for the offline Android app.
- The app-provided `index.html` keeps the product branded as Offline FreeCAD Viewer.

## occt-import-js

- Package: `occt-import-js@0.0.22`
- Bundled runtime location: `app/src/main/assets/viewer/libs/occt-import-js/`
- License files:
  - `app/src/main/assets/viewer/libs/occt-import-js/license.occt-import-js.txt`
  - `app/src/main/assets/viewer/libs/occt-import-js/license.occt.txt`

`occt-import-js` JavaScript, Web Worker, and WASM files are bundled locally because FreeCAD `.FCStd` import support must work offline.

## Generated Viewer Assets

The files copied from `third_party/Online3DViewer/build/website/` include bundled dependencies such as Three.js, fflate, and Pickr as produced by Online3DViewer's build. Their license notices remain in the generated bundle where provided by upstream packages.
