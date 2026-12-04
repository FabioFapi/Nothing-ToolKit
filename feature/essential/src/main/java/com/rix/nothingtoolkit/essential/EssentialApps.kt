/**
 * Nothing's apps that own the Essential Key (Essential Space and Recorder): they must be disabled
 * once through ADB to free the key. Not installed counts as disabled.
 */
package com.rix.nothingtoolkit.essential

import android.content.Context
import android.content.pm.PackageManager

object EssentialApps {
    val PACKAGES = listOf("com.nothing.ntessentialspace", "com.nothing.ntessentialrecorder")
    val ADB_COMMANDS = PACKAGES.map { "adb shell pm disable-user --user 0 $it" }

    fun areDisabled(context: Context): Boolean = PACKAGES.all { isDisabledOrMissing(context, it) }

    private fun isDisabledOrMissing(context: Context, pkg: String): Boolean = runCatching {
        when (context.packageManager.getApplicationEnabledSetting(pkg)) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> true
            else -> false
        }
    }.getOrDefault(true)
}
