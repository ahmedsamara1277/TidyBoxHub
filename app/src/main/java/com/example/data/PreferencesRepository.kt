package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.SortingRule
import com.example.model.UndoBatch
import com.example.model.rulesFromJson
import com.example.model.rulesToJson
import com.example.model.undoBatchesFromJson
import com.example.model.undoBatchesToJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "filecraft_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DRY_RUN_ENABLED = booleanPreferencesKey("dry_run_enabled")
        val RULES_JSON = stringPreferencesKey("custom_rules_json")
        val FOLDER_URIS_JSON = stringPreferencesKey("folder_uris_json")
        val UNDO_BATCHES_JSON = stringPreferencesKey("undo_batches_json")
        val DEVICE_ID = stringPreferencesKey("install_device_id")
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        if (prefs[Keys.LANGUAGE] == AppLanguage.ENGLISH.name) AppLanguage.ENGLISH else AppLanguage.ARABIC
    }

    val dryRunFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DRY_RUN_ENABLED] ?: true
    }

    val rulesFlow: Flow<List<SortingRule>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.RULES_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { rulesFromJson(raw) }.getOrDefault(emptyList())
    }

    val folderUrisFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.FOLDER_URIS_JSON] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.getString(idx) }
        }.getOrDefault(emptyList())
    }

    val undoBatchesFlow: Flow<List<UndoBatch>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.UNDO_BATCHES_JSON] ?: ""
        runCatching { undoBatchesFromJson(raw) }.getOrDefault(emptyList())
    }

    suspend fun getOrCreateDeviceId(): String {
        var resolved = ""
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.DEVICE_ID].orEmpty()
            if (existing.isNotBlank()) {
                resolved = existing
            } else {
                val created = "android_${java.util.UUID.randomUUID().toString().replace("-", "").take(16)}"
                prefs[Keys.DEVICE_ID] = created
                resolved = created
            }
        }
        return resolved
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setDryRunEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DRY_RUN_ENABLED] = enabled }
    }

    suspend fun saveRules(rules: List<SortingRule>) {
        context.dataStore.edit { it[Keys.RULES_JSON] = rulesToJson(rules) }
    }

    suspend fun saveFolderUris(uris: List<String>) {
        val arr = JSONArray()
        uris.forEach { arr.put(it) }
        context.dataStore.edit { it[Keys.FOLDER_URIS_JSON] = arr.toString() }
    }

    suspend fun saveUndoBatches(batches: List<UndoBatch>) {
        context.dataStore.edit { it[Keys.UNDO_BATCHES_JSON] = undoBatchesToJson(batches.take(15)) }
    }
}
