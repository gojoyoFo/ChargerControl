package com.chargercontrol.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class Prefs(private val context: Context) {
    private val ENABLED_KEY = booleanPreferencesKey("enabled")
    private val LIMIT_KEY = intPreferencesKey("limit")
    private val THERMAL_KEY = booleanPreferencesKey("thermal_cutoff")
    private val MAX_TEMP_KEY = floatPreferencesKey("max_temp")
    private val POWER_SAVE_KEY = booleanPreferencesKey("power_save")
    private val AUTO_BYPASS_KEY = booleanPreferencesKey("auto_bypass")
    private val SCHEDULE_KEY = booleanPreferencesKey("schedule_enabled")
    private val SCHEDULE_START_KEY = intPreferencesKey("schedule_start_hour")
    private val SCHEDULE_END_KEY = intPreferencesKey("schedule_end_hour")
    private val ALARM_KEY = booleanPreferencesKey("alarm_enabled")
    private val TEMP_ALARM_KEY = floatPreferencesKey("alarm_temp_threshold")
    private val CURRENT_ALARM_KEY = floatPreferencesKey("alarm_current_threshold")
    private val AMOLED_KEY = booleanPreferencesKey("amoled_mode")

    val enabledFlow: Flow<Boolean> = context.dataStore.data.map { it[ENABLED_KEY] ?: false }
    val limitFlow: Flow<Int> = context.dataStore.data.map { it[LIMIT_KEY] ?: 100 }
    val thermalFlow: Flow<Boolean> = context.dataStore.data.map { it[THERMAL_KEY] ?: false }
    val maxTempFlow: Flow<Float> = context.dataStore.data.map { it[MAX_TEMP_KEY] ?: 40f }
    val powerSaveFlow: Flow<Boolean> = context.dataStore.data.map { it[POWER_SAVE_KEY] ?: false }
    val autoBypassFlow: Flow<Boolean> = context.dataStore.data.map { it[AUTO_BYPASS_KEY] ?: false }
    val scheduleFlow: Flow<Boolean> = context.dataStore.data.map { it[SCHEDULE_KEY] ?: false }
    val scheduleStartFlow: Flow<Int> = context.dataStore.data.map { it[SCHEDULE_START_KEY] ?: 23 }
    val scheduleEndFlow: Flow<Int> = context.dataStore.data.map { it[SCHEDULE_END_KEY] ?: 7 }
    val alarmFlow: Flow<Boolean> = context.dataStore.data.map { it[ALARM_KEY] ?: true }
    val tempAlarmFlow: Flow<Float> = context.dataStore.data.map { it[TEMP_ALARM_KEY] ?: 45f }
    val currentAlarmFlow: Flow<Float> = context.dataStore.data.map { it[CURRENT_ALARM_KEY] ?: 2000f }
    val amoledFlow: Flow<Boolean> = context.dataStore.data.map { it[AMOLED_KEY] ?: true }

    suspend fun setEnabled(value: Boolean) { context.dataStore.edit { it[ENABLED_KEY] = value } }
    suspend fun setLimit(value: Int) { context.dataStore.edit { it[LIMIT_KEY] = value } }
    suspend fun setThermal(value: Boolean) { context.dataStore.edit { it[THERMAL_KEY] = value } }
    suspend fun setMaxTemp(value: Float) { context.dataStore.edit { it[MAX_TEMP_KEY] = value } }
    suspend fun setPowerSave(value: Boolean) { context.dataStore.edit { it[POWER_SAVE_KEY] = value } }
    suspend fun setAutoBypass(value: Boolean) { context.dataStore.edit { it[AUTO_BYPASS_KEY] = value } }
    suspend fun setSchedule(value: Boolean) { context.dataStore.edit { it[SCHEDULE_KEY] = value } }
    suspend fun setScheduleStart(value: Int) { context.dataStore.edit { it[SCHEDULE_START_KEY] = value } }
    suspend fun setScheduleEnd(value: Int) { context.dataStore.edit { it[SCHEDULE_END_KEY] = value } }
    suspend fun setAlarm(value: Boolean) { context.dataStore.edit { it[ALARM_KEY] = value } }
    suspend fun setTempAlarm(value: Float) { context.dataStore.edit { it[TEMP_ALARM_KEY] = value } }
    suspend fun setCurrentAlarm(value: Float) { context.dataStore.edit { it[CURRENT_ALARM_KEY] = value } }
    suspend fun setAmoled(value: Boolean) { context.dataStore.edit { it[AMOLED_KEY] = value } }
}
