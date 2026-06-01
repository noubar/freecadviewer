package com.freecadviewer.privacy

import android.content.Context
import android.content.pm.PackageManager

object PrivacyVerifier {
    private val blockedPermissions = setOf(
        android.Manifest.permission.INTERNET,
        android.Manifest.permission.ACCESS_NETWORK_STATE
    )

    fun hasNoNetworkPermissions(context: Context): Boolean {
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requestedPermissions = packageInfo.requestedPermissions.orEmpty().toSet()
        return requestedPermissions.intersect(blockedPermissions).isEmpty()
    }
}
