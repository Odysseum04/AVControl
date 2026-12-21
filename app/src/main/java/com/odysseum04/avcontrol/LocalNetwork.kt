package com.odysseum04.avcontrol

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Android 17 asks the user before an app may reach devices on the home network. Without that consent every
 * connection to the receiver times out, and the network search finds nothing.
 */
object LocalNetwork {
    /** The permission to ask for, or `null` where Android does not require one. */
    val permission: String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) Manifest.permission.ACCESS_LOCAL_NETWORK else null

    fun isAllowed(context: Context): Boolean =
        permission == null || context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}
