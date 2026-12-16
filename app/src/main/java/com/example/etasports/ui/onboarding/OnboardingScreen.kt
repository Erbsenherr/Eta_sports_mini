package com.example.etasports.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.plan.BandSetup
import com.example.etasports.domain.plan.bandSetups
import com.example.etasports.domain.settings.Settings
import com.example.etasports.ui.components.AmountStepper
import com.example.etasports.ui.components.BenchmarkFields
import com.example.etasports.ui.components.testedBySide
import com.example.etasports.domain.plan.BenchmarkInput
import com.example.etasports.ui.components.EtaButton
import com.example.etasports.ui.components.EtaButtonStyle
import com.example.etasports.ui.components.EtaProgressBar
import com.example.etasports.ui.components.EtaScreen
import com.example.etasports.ui.components.EtaSurface
import com.example.etasports.ui.components.EtaText
import com.example.etasports.ui.components.ExerciseTitle
import com.example.etasports.ui.components.benchmarkInstruction
import com.example.etasports.ui.root.SportsLogo
import com.example.etasports.ui.settings.BandFields
import com.example.etasports.ui.settings.BodyWeightField
import com.example.etasports.ui.settings.DumbbellFields
import com.example.etasports.ui.settings.GtgFields
import com.example.etasports.ui.settings.ToggleRow
import com.example.etasports.ui.settings.TrainingDayFields
import com.example.etasports.ui.theme.EtaTheme

private const val PAGES = 5

/**
 * The first start: what the plan is, the equipment (bands, the bar's grips),
 * the first test of each exercise, the training days, and the goals. Nothing is saved until "Los geht's" on the
 * last page, so leaving half-way leaves no half a setup behind.
 */
@Composable
fun OnboardingScreen(
    initial: Settings,
    onFinish: (starts: Map<Exercise, BenchmarkInput>, settings: Settings) -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }
    var settings by remember { mutableStateOf(initial) }
    val starts = remember {
        mutableStateMapOf<Exercise, BenchmarkInput>().apply {
            Exercise.entries.forEach { e ->
                val start = e.defaultStart
                put(e, BenchmarkInput(start, right = if (testedBySide(e, 0)) start else -1))
            }
        }
    }

    EtaScreen {
        Column(Modifier.fillMaxSize()) {
            EtaProgressBar(
                fraction = (page + 1) / PAGES.toFloat(),
                modifier = Modifier.padding(EtaTheme.spacing.lg),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = EtaTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.lg),
            ) {
                when (page) {
                    0 -> Welcome()
                    1 -> {
                        Title("Deine Ausrüstung")
                        Hint("Alles lässt sich später in den Einstellungen ändern.")
                        val neutral = "grip_neutral" !in settings.disabledVariations
                        ToggleRow(
                            label = "Meine Klimmzugstange hat parallele Griffe (Neutralgriff)",
                            checked = neutral,
                            onToggle = { on ->
                                settings = settings.copy(
                                    disabledVariations = if (on) {
                                        settings.disabledVariations - "grip_neutral"
                                    } else {
                                        settings.disabledVariations + "grip_neutral"
                                    },
                                )
                            },
                        )
                        BodyWeightField(settings, onChange = { settings = it })
                        Title("Klimmzug-Bänder")
                        BandFields(settings, onChange = { settings = it })
                        Title("Kurzhanteln")
                        DumbbellFields(settings, onChange = { settings = it })
                    }
                    2 -> Starts(starts = starts, setups = bandSetups(settings.bands))
                    3 -> {
                        Title("Wann trainierst du?")
                        TrainingDayFields(settings, onChange = { settings = it })
                        GtgFields(settings, onChange = { settings = it })
                    }
                    else -> {
                        Title("Deine Ziele")
                        Hint("Was du in einem Satz schaffen willst. Der Verlauf zeigt, wann du es bei deinem Tempo erreichst.")
                        Exercise.entries.forEach { exercise ->
                            EtaSurface(Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
                                    ExerciseTitle(
                                        exercise,
                                        trailing = exercise.goalLabel.takeIf { it != exercise.label },
                                    )
                                    AmountStepper(exercise, settings.goalOf(exercise), onChange = { value ->
                                        settings = settings.copy(goals = settings.goals + (exercise to value))
                                    })
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.padding(EtaTheme.spacing.sm))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(EtaTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (page > 0) {
                    EtaButton("Zurück", onClick = { page-- }, style = EtaButtonStyle.Secondary)
                }
                Spacer(Modifier.weight(1f))
                if (page < PAGES - 1) {
                    EtaButton(
                        text = "Weiter",
                        onClick = { page++ },
                        enabled = page != 3 || settings.trainingDays.isNotEmpty(),
                    )
                } else {
                    EtaButton("Los geht's", onClick = {
                        // A band that was removed again since it was picked is no band.
                        val setups = bandSetups(settings.bands)
                        onFinish(
                            starts.mapValues { (_, input) -> if (input.band in setups) input else input.copy(band = BandSetup.NONE) },
                            settings,
                        )
                    })
                }
            }
        }
    }
}

@Composable
private fun Welcome() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = EtaTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SportsLogo(glyphHeight = 96.dp)
    }
    Title("Liegestütze, Klimmzüge, Plank — und der Weg zur Pistol Squat")
    Hint(
        "3–4 Trainingstage pro Woche, mit einem Ruhetag dazwischen. Die Tage wechseln sich ab:",
    )
    PlanLine("Volumentag", "5–6 Sätze mit 60–70 % deines Maximums, 1–2 Minuten Pause.")
    PlanLine("Maximaltag", "Ein Satz bis kurz vor dem Versagen, dann 2–3 weitere mit kürzerer Pause.")
    PlanLine("Krafttag", "Eine schwerere Variante, 4 Sätze mit 6–10 Wiederholungen.")
    PlanLine("Grease the Groove", "Über den Tag verteilt lockere Sätze mit etwa 50 %, nie bis zur Erschöpfung.")
    Hint("Alle 2 Wochen fragt die App nach einem Testsatz und passt die Satzgrößen an.")
    Hint(
        "Squats steigen über eine Leiter von Stufen bis zur Pistol Squat. Weil die oft am Sprunggelenk scheitert, " +
            "gehört eine Mobilisation mit eigenem Test dazu, dem Knie-zur-Wand-Test, links und rechts getrennt.",
    )
}

@Composable
private fun Starts(
    starts: MutableMap<Exercise, BenchmarkInput>,
    setups: List<BandSetup>,
) {
    Title("Dein Startwert")
    Hint("Mach jetzt von jeder Übung einen Testsatz — oder schätze, wenn du gerade nicht kannst. Der erste richtige Test kommt dann in zwei Wochen.")
    Exercise.entries.forEach { exercise ->
        EtaSurface(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
                ExerciseTitle(exercise)
                EtaText(
                    benchmarkInstruction(exercise),
                    style = EtaTheme.typography.caption,
                    color = EtaTheme.colors.textSecondary,
                )
                BenchmarkFields(exercise, starts.getValue(exercise), onChange = { starts[exercise] = it }, setups = setups)
            }
        }
    }
}

@Composable
private fun Title(text: String) {
    EtaText(text, style = EtaTheme.typography.title)
}

@Composable
private fun Hint(text: String) {
    EtaText(text, style = EtaTheme.typography.body, color = EtaTheme.colors.textSecondary)
}

@Composable
private fun PlanLine(name: String, text: String) {
    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
            EtaText(name, style = EtaTheme.typography.bodyStrong, color = EtaTheme.colors.accent)
            EtaText(text, style = EtaTheme.typography.body, color = EtaTheme.colors.textSecondary)
        }
    }
}
