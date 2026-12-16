package com.example.etasports.ui.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.plan.hasRestBetween
import com.example.etasports.domain.settings.Settings
import com.example.etasports.domain.settings.formatMinute
import com.example.etasports.domain.update.formatMegabytes
import com.example.etasports.domain.update.plainNotes
import com.example.etasports.ui.components.AmountStepper
import com.example.etasports.ui.components.EtaButton
import com.example.etasports.ui.components.EtaChip
import com.example.etasports.ui.components.EtaStepper
import com.example.etasports.ui.components.EtaSurface
import com.example.etasports.ui.components.EtaText
import com.example.etasports.ui.components.ExerciseTitle
import com.example.etasports.ui.format.WEEKDAY_SHORT
import com.example.etasports.ui.theme.EtaTheme

@Composable
fun SettingsScreen(
    settings: Settings,
    onChange: ((Settings) -> Settings) -> Unit,
    updateViewModel: UpdateViewModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(EtaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.lg),
    ) {
        EtaText("Einstellungen", style = EtaTheme.typography.display)

        Card("Training") {
            TrainingDayFields(settings, onChange = { next -> onChange { next } })
        }
        Card("Grease the Groove") {
            GtgFields(settings, onChange = { next -> onChange { next } })
        }
        Card("Variationen") {
            VariationFields(settings, onChange = { next -> onChange { next } })
        }
        Card("Ausrüstung") {
            BodyWeightField(settings, onChange = { next -> onChange { next } })
            EtaText("Klimmzug-Bänder", style = EtaTheme.typography.label, color = EtaTheme.colors.accent)
            BandFields(settings, onChange = { next -> onChange { next } })
            EtaText("Kurzhanteln", style = EtaTheme.typography.label, color = EtaTheme.colors.accent)
            DumbbellFields(settings, onChange = { next -> onChange { next } })
        }
        Card("Ziele") {
            Exercise.entries.forEach { exercise ->
                ExerciseTitle(exercise, trailing = exercise.goalLabel.takeIf { it != exercise.label })
                AmountStepper(exercise, settings.goalOf(exercise), onChange = { value ->
                    onChange { it.copy(goals = it.goals + (exercise to value)) }
                })
                ToggleRow(
                    label = "Niveau halten (weniger Sätze, Test alle 4 Wochen)",
                    checked = exercise in settings.maintain,
                    onToggle = { on ->
                        onChange { it.copy(maintain = if (on) it.maintain + exercise else it.maintain - exercise) }
                    },
                )
            }
        }
        Card("Design") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EtaText("Helligkeit: ${settings.brightness.label}", modifier = Modifier.weight(1f))
                EtaButton("Wechseln", onClick = { onChange { it.copy(brightness = it.brightness.next()) } })
            }
        }
        UpdateBox(updateViewModel)
    }
}

@Composable
private fun Card(title: String, content: @Composable () -> Unit) {
    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.md)) {
            EtaText(title, style = EtaTheme.typography.heading)
            content()
        }
    }
}

/** The training days, and when the reminder rings on them. Shared with the setup. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainingDayFields(settings: Settings, onChange: (Settings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.md)) {
        EtaText("Trainingstage", style = EtaTheme.typography.bodyStrong)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
        ) {
            WEEKDAY_SHORT.forEachIndexed { index, name ->
                val iso = index + 1
                EtaChip(
                    text = name,
                    selected = iso in settings.trainingDays,
                    onClick = {
                        val days = if (iso in settings.trainingDays) {
                            settings.trainingDays - iso
                        } else {
                            settings.trainingDays + iso
                        }
                        onChange(settings.copy(trainingDays = days))
                    },
                )
            }
        }
        val count = settings.trainingDays.size
        val warning = when {
            count == 0 -> "Wähle mindestens einen Tag."
            count > 4 -> "Der Plan sieht 3–4 Trainingstage vor — mehr lässt zu wenig Erholung."
            !hasRestBetween(settings.trainingDays) -> "Zwischen zwei Trainingstagen sollte ein Ruhetag liegen."
            count < 3 -> "Der Plan sieht 3–4 Trainingstage vor."
            else -> null
        }
        if (warning != null) {
            EtaText(warning, style = EtaTheme.typography.caption, color = EtaTheme.colors.warning)
        }
        ToggleRow(
            label = "Erinnerung an Trainingstagen",
            checked = settings.remindersOn,
            onToggle = { onChange(settings.copy(remindersOn = it)) },
        )
        if (settings.remindersOn) {
            MinuteRow("Um", settings.reminderMinute) { onChange(settings.copy(reminderMinute = it)) }
        }
    }
}

/** Grease the Groove: on or off, how often, and between when. Shared with the setup. */
@Composable
fun GtgFields(settings: Settings, onChange: (Settings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.md)) {
        ToggleRow(
            label = "Grease-the-Groove-Erinnerungen",
            checked = settings.gtgOn,
            onToggle = { onChange(settings.copy(gtgOn = it)) },
        )
        EtaText(
            "Über den Tag verteilt ein lockerer Satz mit etwa 50 % — Liegestütze und Klimmzüge. Baut Volumen und Technik auf, ohne zu ermüden.",
            style = EtaTheme.typography.caption,
            color = EtaTheme.colors.textSecondary,
        )
        if (settings.gtgOn) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EtaText("Alle", modifier = Modifier.weight(1f))
                EtaStepper(
                    value = "${settings.gtgIntervalMinutes / 60}:${(settings.gtgIntervalMinutes % 60).toString().padStart(2, '0')} h",
                    onDecrement = { onChange(settings.copy(gtgIntervalMinutes = (settings.gtgIntervalMinutes - 30).coerceAtLeast(30))) },
                    onIncrement = { onChange(settings.copy(gtgIntervalMinutes = (settings.gtgIntervalMinutes + 30).coerceAtMost(6 * 60))) },
                    valueWidth = 72.dp,
                )
            }
            MinuteRow("Von", settings.gtgStartMinute) { onChange(settings.copy(gtgStartMinute = it)) }
            MinuteRow("Bis", settings.gtgEndMinute) { onChange(settings.copy(gtgEndMinute = it)) }
            ToggleRow(
                label = "Auch an Trainingstagen",
                checked = settings.gtgOnTrainingDays,
                onToggle = { onChange(settings.copy(gtgOnTrainingDays = it)) },
            )
        }
    }
}

/** A time of day, nudged by quarter hours. */
@Composable
private fun MinuteRow(label: String, minute: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        EtaText(label, modifier = Modifier.weight(1f))
        EtaStepper(
            value = formatMinute(minute),
            onDecrement = { onChange((minute - 15).mod(24 * 60)) },
            onIncrement = { onChange((minute + 15).mod(24 * 60)) },
            valueWidth = 72.dp,
        )
    }
}

/** A label and a switch, drawn by hand: a pill with a knob that slides. */
@Composable
fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val knob by animateDpAsState(if (checked) 20.dp else 2.dp, label = "toggleKnob")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onToggle(!checked) },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EtaText(label, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(24.dp)
                .background(
                    if (checked) EtaTheme.colors.accent else EtaTheme.colors.border,
                    EtaTheme.shapes.pill,
                ),
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(knob.roundToPx(), 2.dp.roundToPx()) }
                    .size(20.dp)
                    .background(Color.White, EtaTheme.shapes.pill),
            )
        }
    }
}

/**
 * "App-Update", as in Eta: asks GitHub for the newest release, and hands it to
 * the browser. Nothing is looked up until the button is pressed. The browser
 * downloads the APK and Android's installer installs it; the data stays, since
 * the update is signed with the same key. Why not the app itself: see `UpdateService`.
 */
@Composable
private fun UpdateBox(viewModel: UpdateViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val launch by viewModel.launch.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(launch) {
        launch?.let { intent ->
            viewModel.launched()
            runCatching { context.startActivity(intent) }
        }
    }

    EtaSurface(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.md)) {
            EtaText(text = "App-Update", style = EtaTheme.typography.heading)
            EtaText(
                text = "Installiert: ${viewModel.running.ifEmpty { "unbekannt" }}",
                style = EtaTheme.typography.body,
            )
            EtaText(
                text = "Sucht auf GitHub nach einer neueren Version. Heruntergeladen wird " +
                    "sie im Browser — tippe dort auf die fertige Datei, um sie zu " +
                    "installieren. Deine Daten bleiben.",
                style = EtaTheme.typography.caption,
                color = EtaTheme.colors.textMuted,
            )

            when (val current = state) {
                UpdateState.Idle -> Unit
                UpdateState.Checking -> UpdateNote("Suche …")
                is UpdateState.UpToDate -> UpdateNote("Du hast die neueste Version.")
                is UpdateState.Failed -> UpdateNote(current.reason, color = EtaTheme.colors.danger)
                is UpdateState.Available -> {
                    EtaText(
                        text = "Neue Version: ${current.release.tag}",
                        style = EtaTheme.typography.bodyStrong,
                        color = EtaTheme.colors.accent,
                    )
                    val notes = plainNotes(current.release.notes)
                    if (notes.isNotEmpty()) {
                        EtaText(
                            text = notes,
                            style = EtaTheme.typography.caption,
                            color = EtaTheme.colors.textSecondary,
                        )
                    }
                    if (current.opened) {
                        UpdateNote(
                            "Der Download läuft im Browser. Ist er fertig, tippe auf die " +
                                "Datei. Fragt Android, ob der Browser Apps installieren " +
                                "darf: erlauben und noch einmal auf die Datei tippen.",
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
                when (val current = state) {
                    is UpdateState.Available -> EtaButton(
                        text = "Herunterladen (${formatMegabytes(current.release.apkSize)})",
                        onClick = { viewModel.download(current.release) },
                    )
                    else -> EtaButton(
                        text = "Nach Updates suchen",
                        enabled = state != UpdateState.Checking,
                        onClick = viewModel::check,
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun UpdateNote(text: String, color: Color = EtaTheme.colors.textPrimary) {
    EtaText(text = text, style = EtaTheme.typography.body, color = color)
}
