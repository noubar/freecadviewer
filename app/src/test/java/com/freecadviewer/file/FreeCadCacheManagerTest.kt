package com.freecadviewer.file

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FreeCadCacheManagerTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun generatedCacheFileNameUsesExpectedSafeShape() {
        val fileName = FreeCadCacheManager.generateCacheFileName()

        assertTrue(fileName.startsWith("freecad-"))
        assertTrue(fileName.endsWith(".fcstd"))
        assertFalse(fileName.contains('/'))
        assertFalse(fileName.contains('\\'))
        assertTrue(FreeCadCacheManager.isGeneratedCacheFileName(fileName))
    }

    @Test
    fun generatedCacheFileNamesAreUnique() {
        assertNotEquals(
            FreeCadCacheManager.generateCacheFileName(),
            FreeCadCacheManager.generateCacheFileName()
        )
    }

    @Test
    fun generatedCacheFileNameValidationRejectsSpoofedNames() {
        assertFalse(FreeCadCacheManager.isGeneratedCacheFileName("cube.fcstd"))
        assertFalse(FreeCadCacheManager.isGeneratedCacheFileName("../freecad-123.fcstd"))
        assertFalse(FreeCadCacheManager.isGeneratedCacheFileName("freecad-not-a-uuid.fcstd"))
        assertFalse(FreeCadCacheManager.isGeneratedCacheFileName("freecad-00000000-0000-0000-0000-000000000000.step"))
    }

    @Test
    fun createCacheFileStaysInsidePrivateViewerCacheDirectory() {
        val cacheRoot = temporaryFolder.newFolder("cache")
        val cacheFile = requireNotNull(FreeCadCacheManager().createCacheFile(cacheRoot))

        assertTrue(cacheFile.canonicalPath.startsWith(cacheRoot.canonicalPath))
        assertTrue(requireNotNull(cacheFile.parentFile).name == "freecad-viewer")
        assertTrue(FreeCadCacheManager.isGeneratedCacheFileName(cacheFile.name))
    }
}
