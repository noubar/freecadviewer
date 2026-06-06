package com.freecadviewer.privacy

import android.content.Context
import android.content.pm.PackageManager

object PrivacyVerifier {
    private val blockedPermissions = setOf(
        android.Manifest.permission.INTERNET,
        android.Manifest.permission.ACCESS_NETWORK_STATE,
        android.Manifest.permission.ACCESS_WIFI_STATE,
        android.Manifest.permission.CHANGE_NETWORK_STATE,
        android.Manifest.permission.MANAGE_EXTERNAL_STORAGE,
        android.Manifest.permission.READ_EXTERNAL_STORAGE,
        android.Manifest.permission.WRITE_EXTERNAL_STORAGE
    )

    fun hasNoNetworkPermissions(context: Context): Boolean {
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        return hasNoBlockedPermissions(packageInfo.requestedPermissions)
    }

    fun hasNoBlockedPermissions(requestedPermissions: Array<String>?): Boolean {
        val requested = requestedPermissions.orEmpty().toSet()
        return requested.intersect(blockedPermissions).isEmpty()
    }
}
