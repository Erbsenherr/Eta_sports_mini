package com.example.etasports.ui.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.etasports.di.AppContainer
import com.example.etasports.domain.model.Benchmark
import com.example.etasports.domain.model.BenchmarkSource
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.SetEntry
import com.example.etasports.domain.plan.BandSetup
import com.example.etasports.domain.plan.DayOverview
import com.example.etasports.domain.plan.Prescription
import com.example.etasports.domain.plan.unassistedEquivalent
import com.example.etasports.domain.plan.dayOverview
import com.example.etasports.domain.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.todayIn

/** Everything the screens show, from one place. */
data class AppState(
    val settings: Settings,
    val today: LocalDate,
    val overview: DayOverview,
    /** The kind of day the user picked for today by hand, or null for the plan's. */
    val chosenType: DayType?,
    val benchmarks: List<Benchmark>,
    val sets: List<SetEntry>,
) {
    /** The kind of training today shows: the user's pick, else the rotation's. */
    val dayType: DayType get() = chosenType ?: overview.dayType
}

/**
 * The one view model of the app. Small enough not to need one per tab, and the
 * tabs read the same records anyway.
 */
class AppViewModel(private val container: AppContainer) : ViewModel() {

    private val repository = container.trainingRepository
    private val settingsStore = container.settingsStore

    // Declared above everything that reads them during construction.
    private val today = MutableStateFlow(currentDay())
    private val chosenType = MutableStateFlow<DayType?>(null)

    val state: StateFlow<AppState?> = combine(
        settingsStore.settings,
        repository.benchmarks,
        repository.sets,
        today,
        chosenType,
    ) { settings, benchmarks, sets, day, chosen ->
        val overview = dayOverview(
            epochDay = day.toEpochDays().toLong(),
            isoDayOfWeek = day.dayOfWeek.isoDayNumber,
            settings = settings,
            benchmarks = benchmarks,
            sets = sets,
        )
        // Once a day has sets of one kind, that is the kind of the day.
        val pick = chosen.takeIf { !overview.trainedToday }
        AppState(settings, day, overview, pick, benchmarks, sets)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun currentDay(): LocalDate = container.clock.todayIn(TimeZone.currentSystemDefault())

    /** Called when the app comes back to the front: past midnight it is a new day. */
    fun refreshDay() {
        val now = currentDay()
        if (now != today.value) {
            today.value = now
            chosenType.value = null
        }
    }

    fun chooseType(type: DayType?) {
        chosenType.value = type
    }

    /** Saves set [setIndex] of [prescription], done [actual] times (or seconds). */
    fun logSet(prescription: Prescription, setIndex: Int, target: Int, actual: Int) {
        val current = state.value ?: return
        val overview = current.overview
        val exercise = prescription.exercise
        viewModelScope.launch {
            repository.logSet(
                exercise, overview.epochDay, prescription.dayType, setIndex, target, actual, prescription.variant,
            )
            // The first set of a Maximaltag is a test in all but name: past the
            // max on record, it becomes the new one. Pull-ups compare as if
            // without band, so a set on a lighter band can beat one on a heavier.
            if (prescription.dayType != DayType.MAX || setIndex != 0) return@launch
            val max = overview.maxes.getValue(exercise)
            val better = if (exercise == Exercise.PULLUPS) {
                val bw = overview.context.bodyWeightKg
                unassistedEquivalent(actual, prescription.band.assistKg, bw) >
                    unassistedEquivalent(max, overview.context.pullupAssistKg, bw) + 1e-6
            } else {
                actual > max
            }
            if (better) {
                repository.addBenchmark(exercise, overview.epochDay, actual, BenchmarkSource.MAX_DAY, prescription.band)
            }
        }
    }

    fun undoSet(id: String) {
        viewModelScope.launch { repository.deleteSet(id) }
    }

    fun addBenchmark(exercise: Exercise, value: Int, band: BandSetup = BandSetup.NONE) {
        val epochDay = state.value?.overview?.epochDay ?: return
        viewModelScope.launch {
            repository.addBenchmark(exercise, epochDay, value, BenchmarkSource.TEST, band)
            container.reminders.reschedule()
        }
    }

    fun deleteBenchmark(id: String) {
        viewModelScope.launch { repository.deleteBenchmark(id) }
    }

    /** The end of the setup: the first values in, and the reminders aimed. */
    fun finishOnboarding(starts: Map<Exercise, Int>, pullupBand: BandSetup, settings: Settings) {
        val epochDay = today.value.toEpochDays().toLong()
        viewModelScope.launch {
            starts.forEach { (exercise, value) ->
                val band = if (exercise == Exercise.PULLUPS) pullupBand else BandSetup.NONE
                repository.addBenchmark(exercise, epochDay, value, BenchmarkSource.START, band)
            }
            settingsStore.update { settings.copy(onboarded = true) }
            container.reminders.reschedule()
        }
    }

    fun updateSettings(change: (Settings) -> Settings) {
        settingsStore.update(change)
        container.reminders.reschedule()
    }
}
