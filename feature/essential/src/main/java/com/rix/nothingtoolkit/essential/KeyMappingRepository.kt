/**
 * Persists the Essential Key scan code and the action assigned to each gesture.
 * The key reaches apps as keyCode 0 with an OEM scan code; on Nothing Phone (3) it is known (250),
 * so identification is optional there.
 */
package com.rix.nothingtoolkit.essential

import android.os.Build
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.essentialStore by preferencesDataStore(name = "essential_key_settings")

class KeyMappingRepository(private val context: Context) {
    private val scanCodeKey = intPreferencesKey("learned_scan_code")
    private fun mappingKey(gesture: GestureType) = stringPreferencesKey("mapping_${gesture.name}")

    val scanCode: Flow<Int?> = context.essentialStore.data.map { it[scanCodeKey] ?: knownScanCode() }

    val mappings: Flow<Map<GestureType, KeyAction>> = context.essentialStore.data.map { prefs ->
        GestureType.entries.associateWith { decodeKeyAction(prefs[mappingKey(it)]) }
    }

    suspend fun setScanCode(scanCode: Int) {
        context.essentialStore.edit { it[scanCodeKey] = scanCode }
    }

    suspend fun setMapping(gesture: GestureType, action: KeyAction) {
        context.essentialStore.edit { it[mappingKey(gesture)] = action.encode() }
    }

    suspend fun snapshotMapping(gesture: GestureType): KeyAction = mappings.first()[gesture] ?: KeyAction.Disabled

    companion object {
        /** Nothing Phone (3): model A024, device "Metroid". */
        fun knownScanCode(): Int? =
            if (Build.MODEL == "A024" || Build.DEVICE.startsWith("Metroid")) 250 else null
    }
}
