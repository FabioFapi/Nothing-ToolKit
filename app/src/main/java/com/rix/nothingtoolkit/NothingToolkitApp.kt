/**
 * Application class. Owns the process-wide [com.rix.nothingtoolkit.data.SettingsRepository], shared by
 * the activity, the accessibility service and the notification listener (they all run in this process).
 */
package com.rix.nothingtoolkit

import android.app.Application
import com.rix.nothingtoolkit.data.SettingsRepository

class NothingToolkitApp : Application() {
    val settingsRepository by lazy { SettingsRepository(this) }
}
