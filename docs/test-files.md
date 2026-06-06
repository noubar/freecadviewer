# FreeCAD Test Files

Do not include copyrighted CAD files in this repository. Create small local `.FCStd` files yourself in FreeCAD for manual validation.

These recipes are intentionally simple. Save each file with a clear name such as `cube.fcstd` or `boolean-cut.fcstd`.

## Cube

1. Open FreeCAD.
2. Create a new document.
3. Switch to the Part workbench.
4. Add a cube.
5. Save as `cube.fcstd`.

## Cylinder

1. Create a new document.
2. Switch to the Part workbench.
3. Add a cylinder.
4. Save as `cylinder.fcstd`.

## Boolean Cut

1. Create a new document.
2. Switch to the Part workbench.
3. Add a cube.
4. Add a cylinder that intersects the cube.
5. Select the cube, then the cylinder.
6. Use `Part > Boolean > Cut`.
7. Save as `boolean-cut.fcstd`.

## Part Design Body

1. Create a new document.
2. Switch to the Part Design workbench.
3. Create a new body.
4. Create a sketch on the XY plane.
5. Draw a rectangle and constrain it enough to pad.
6. Pad the sketch into a simple solid.
7. Save as `part-design-body.fcstd`.

## Hidden Object

1. Create a new document.
2. Add a cube and a cylinder.
3. Hide one object in the model tree.
4. Save as `hidden-object.fcstd`.
5. Optionally create a second file where all objects are hidden to test the no-visible-geometry message.

## Multi-Body File

1. Create a new document.
2. Switch to the Part Design workbench.
3. Create two separate bodies.
4. Add a simple padded sketch to each body.
5. Move or offset them so both are visible.
6. Save as `multi-body.fcstd`.

## Larger File

1. Create a new document.
2. Add several simple solids or duplicate a body multiple times.
3. Keep the file below the MVP size limit unless testing the too-large warning.
4. Save as `larger-file.fcstd`.

## Unsupported Extension Files

Use small text files for rejection checks:

1. Create `unsupported.txt` with any text content.
2. Create or export a simple STEP file as `unsupported.step`.
3. For parser-failure testing, copy `unsupported.txt` to `renamed.fcstd`. This should pass extension validation but fail in the viewer with a readable model parsing error.
