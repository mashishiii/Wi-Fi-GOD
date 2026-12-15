package io.github.mashishiii.wifigod.data.speed

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.speedDataStore: DataStore<Preferences> by preferencesDataStore(name = "speed")

/** 設定と履歴を JSON 文字列にする（壊れていたら初期値）。 */
object SpeedCodec {
    const val MAX_HISTORY = 200
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val listSer = ListSerializer(SpeedRecord.serializer())

    fun encodeSettings(s: SpeedSettings): String = json.encodeToString(SpeedSettings.serializer(), s)
    fun decodeSettings(text: String?): SpeedSettings =
        text?.let { try { json.decodeFromString(SpeedSettings.serializer(), it) } catch (_: Exception) { null } } ?: SpeedSettings()

    fun encodeHistory(list: List<SpeedRecord>): String = json.encodeToString(listSer, list)
    fun decodeHistory(text: String?): List<SpeedRecord> =
        text?.let { try { json.decodeFromString(listSer, it) } catch (_: Exception) { null } } ?: emptyList()

    /** 新しい順に先頭へ足して、上限で切る。 */
    fun add(list: List<SpeedRecord>, r: SpeedRecord): List<SpeedRecord> = (listOf(r) + list.filter { it.id != r.id }).take(MAX_HISTORY)
}

class SpeedStore(context: Context) {
    private val ds = context.applicationContext.speedDataStore
    private val kSettings = stringPreferencesKey("settings")
    private val kHistory = stringPreferencesKey("history")

    val settings: Flow<SpeedSettings> = ds.data.map { SpeedCodec.decodeSettings(it[kSettings]) }
    val history: Flow<List<SpeedRecord>> = ds.data.map { SpeedCodec.decodeHistory(it[kHistory]) }

    suspend fun saveSettings(s: SpeedSettings) {
        ds.edit { it[kSettings] = SpeedCodec.encodeSettings(s) }
    }

    suspend fun add(r: SpeedRecord) {
        ds.edit { it[kHistory] = SpeedCodec.encodeHistory(SpeedCodec.add(SpeedCodec.decodeHistory(it[kHistory]), r)) }
    }

    suspend fun delete(ids: Set<Long>) {
        ds.edit { p -> p[kHistory] = SpeedCodec.encodeHistory(SpeedCodec.decodeHistory(p[kHistory]).filter { it.id !in ids }) }
    }
}
