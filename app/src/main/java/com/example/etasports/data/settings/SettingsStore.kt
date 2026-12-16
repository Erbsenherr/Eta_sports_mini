package com.example.etasports.data.settings

import android.content.Context
import androidx.core.content.edit
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.settings.Brightness
import com.example.etasports.domain.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The settings, in SharedPreferences: one small record that has to be there
 * before the first frame — the brightness paints the window — which a
 * database read on a coroutine would not be.
 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    fun update(change: (Settings) -> Settings) {
        val next = change(_settings.value)
        write(next)
        _settings.value = next
    }

    private fun read(): Settings {
        val defaults = Settings()
        return Settings(
            onboarded = prefs.getBoolean(ONBOARDED, defaults.onboarded),
            trainingDays = prefs.getString(TRAINING_DAYS, null)
                ?.split(',')
                ?.mapNotNull { it.toIntOrNull() }
                ?.filter { it in 1..7 }
                ?.toSet()
                ?: defaults.trainingDays,
            remindersOn = prefs.getBoolean(REMINDERS_ON, defaults.remindersOn),
            reminderMinute = prefs.getInt(REMINDER_MINUTE, defaults.reminderMinute),
            gtgOn = prefs.getBoolean(GTG_ON, defaults.gtgOn),
            gtgIntervalMinutes = prefs.getInt(GTG_INTERVAL, defaults.gtgIntervalMinutes),
            gtgStartMinute = prefs.getInt(GTG_START, defaults.gtgStartMinute),
            gtgEndMinute = prefs.getInt(GTG_END, defaults.gtgEndMinute),
            gtgOnTrainingDays = prefs.getBoolean(GTG_TRAINING_DAYS, defaults.gtgOnTrainingDays),
            goals = Exercise.entries.associateWith { prefs.getInt(GOAL + it.name, it.defaultGoal) },
            brightness = prefs.getString(BRIGHTNESS, null)
                ?.let { name -> Brightness.entries.firstOrNull { it.name == name } }
                ?: defaults.brightness,
        )
    }

    private fun write(settings: Settings) {
        prefs.edit {
            putBoolean(ONBOARDED, settings.onboarded)
            putString(TRAINING_DAYS, settings.trainingDays.sorted().joinToString(","))
            putBoolean(REMINDERS_ON, settings.remindersOn)
            putInt(REMINDER_MINUTE, settings.reminderMinute)
            putBoolean(GTG_ON, settings.gtgOn)
            putInt(GTG_INTERVAL, settings.gtgIntervalMinutes)
            putInt(GTG_START, settings.gtgStartMinute)
            putInt(GTG_END, settings.gtgEndMinute)
            putBoolean(GTG_TRAINING_DAYS, settings.gtgOnTrainingDays)
            Exercise.entries.forEach { putInt(GOAL + it.name, settings.goalOf(it)) }
            putString(BRIGHTNESS, settings.brightness.name)
        }
    }

    private companion object {
        const val ONBOARDED = "onboarded"
        const val TRAINING_DAYS = "trainingDays"
        const val REMINDERS_ON = "remindersOn"
        const val REMINDER_MINUTE = "reminderMinute"
        const val GTG_ON = "gtgOn"
        const val GTG_INTERVAL = "gtgInterval"
        const val GTG_START = "gtgStart"
        const val GTG_END = "gtgEnd"
        const val GTG_TRAINING_DAYS = "gtgOnTrainingDays"
        const val GOAL = "goal_"
        const val BRIGHTNESS = "brightness"
    }
}
