package com.freecadviewer.privacy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyVerifierTest {
    @Test
    fun noRequestedPermissionsPasses() {
        assertTrue(PrivacyVerifier.hasNoBlockedPermissions(null))
        assertTrue(PrivacyVerifier.hasNoBlockedPermissions(emptyArray()))
    }

    @Test
    fun internetPermissionFails() {
        assertFalse(
            PrivacyVerifier.hasNoBlockedPermissions(
                arrayOf(android.Manifest.permission.INTERNET)
            )
        )
    }

    @Test
    fun broadStoragePermissionFails() {
        assertFalse(
            PrivacyVerifier.hasNoBlockedPermissions(
                arrayOf(android.Manifest.permission.MANAGE_EXTERNAL_STORAGE)
            )
        )
    }

    @Test
    fun unrelatedNonNetworkPermissionPasses() {
        assertTrue(
            PrivacyVerifier.hasNoBlockedPermissions(
                arrayOf(android.Manifest.permission.VIBRATE)
            )
        )
    }
}
