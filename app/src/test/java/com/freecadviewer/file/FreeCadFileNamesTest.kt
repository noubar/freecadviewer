package com.freecadviewer.file

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeCadFileNamesTest {
    @Test
    fun supportedFreeCadExtensionsAreAccepted() {
        assertTrue(FreeCadFileNames.isSupportedFreeCadName("cube.fcstd"))
        assertTrue(FreeCadFileNames.isSupportedFreeCadName("cube.FCStd"))
        assertTrue(FreeCadFileNames.isSupportedFreeCadName("part design.FCSTD"))
    }

    @Test
    fun unsupportedExtensionsAreRejected() {
        assertFalse(FreeCadFileNames.isSupportedFreeCadName("notes.txt"))
        assertFalse(FreeCadFileNames.isSupportedFreeCadName("part.step"))
        assertFalse(FreeCadFileNames.isSupportedFreeCadName("part.stl"))
        assertFalse(FreeCadFileNames.isSupportedFreeCadName("part.fcstd.zip"))
        assertFalse(FreeCadFileNames.isSupportedFreeCadName("fcstd"))
    }

    @Test
    fun safeDisplayNameRemovesPathSegmentsAndControlCharacters() {
        assertEquals("cube.fcstd", FreeCadFileNames.safeDisplayName("../models/cube.fcstd"))
        assertEquals("part.fcstd", FreeCadFileNames.safeDisplayName("C:\\temp\\part.fcstd"))
        assertEquals("bad_name.fcstd", FreeCadFileNames.safeDisplayName("bad\nname.fcstd"))
    }

    @Test
    fun safeDisplayNameFallsBackWhenBlank() {
        assertEquals("Selected FreeCAD file.fcstd", FreeCadFileNames.safeDisplayName(null))
        assertEquals("Selected FreeCAD file.fcstd", FreeCadFileNames.safeDisplayName("   "))
    }
}
