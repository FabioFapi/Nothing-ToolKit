/**
 * Shared state of the app's single accessibility service (it lives in the app module, while the
 * feature modules need to know whether it is running or enabled).
 */
package com.rix.nothingtoolkit.data

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ToolkitService {
    private const val SERVICE_CLASS = "com.rix.nothingtoolkit.service.ToolkitAccessibilityService"

    private val running = MutableStateFlow(false)

    /** True while the accessibility service is connected. */
    val isRunning: StateFlow<Boolean> = running.asStateFlow()

    fun setRunning(value: Boolean) {
        running.value = value
    }

    /** Whether the user enabled the service in the accessibility settings. */
    fun isEnabled(context: Context): Boolean {
        if (running.value) return true
        val expected = ComponentName(context.packageName, SERVICE_CLASS)
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':').apply { setString(enabled) }
        return splitter.any { ComponentName.unflattenFromString(it) == expected }
    }
}
