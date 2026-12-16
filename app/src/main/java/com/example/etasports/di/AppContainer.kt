package com.example.etasports.di

import android.content.Context
import androidx.room3.Room
import com.example.etasports.alarm.ReminderScheduler
import com.example.etasports.data.local.MIGRATION_1_2
import com.example.etasports.data.local.MIGRATION_2_3
import com.example.etasports.data.local.SportsDatabase
import com.example.etasports.data.repository.TrainingRepository
import com.example.etasports.data.settings.SettingsStore
import com.example.etasports.data.update.UpdateService
import kotlin.time.Clock

/**
 * Wires the app by hand, as Eta does: the graph is small, and a DI framework
 * would be one more annotation processor in the build.
 */
class AppContainer(
    context: Context,
    val clock: Clock = Clock.System,
) {
    private val appContext = context.applicationContext

    private val database: SportsDatabase = Room
        .databaseBuilder(appContext, SportsDatabase::class.java, SportsDatabase.NAME)
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
        .build()

    val settingsStore = SettingsStore(appContext)

    val trainingRepository = TrainingRepository(database.trainingDao(), clock)

    val reminders = ReminderScheduler(appContext, settingsStore, trainingRepository, clock)

    /** The app's own updates, from the releases on GitHub. */
    val updateService = UpdateService(appContext)
}
