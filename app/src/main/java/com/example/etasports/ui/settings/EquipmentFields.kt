package com.example.etasports.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.plan.BAND_PRESETS
import com.example.etasports.domain.plan.Band
import com.example.etasports.domain.plan.VariationKind
import com.example.etasports.domain.plan.Variations
import com.example.etasports.domain.settings.Settings
import com.example.etasports.ui.components.EtaChip
import com.example.etasports.ui.components.EtaLink
import com.example.etasports.ui.components.EtaStepper
import com.example.etasports.ui.components.EtaText
import com.example.etasports.ui.components.EtaTextField
import com.example.etasports.ui.components.ExerciseTitle
import com.example.etasports.ui.theme.EtaTheme

/**
 * Which variations the plan may use, per exercise and kind. Each is a chip:
 * filled is on. The Krafttag ladder always keeps a rung, so switching all of
 * one off only means the easiest is used.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VariationFields(settings: Settings, onChange: (Settings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.md)) {
        EtaText(
            "Schwerer: kommt am Krafttag dran, sobald dein Maximum reicht. Ergänzung: wechselt sich an Volumen- " +
                "und Krafttagen ab, für andere Muskeln. Griff: wechselt bei Klimmzügen von Volumentag zu Volumentag.",
            style = EtaTheme.typography.caption,
            color = EtaTheme.colors.textSecondary,
        )
        Exercise.entries.forEach { exercise ->
            ExerciseTitle(exercise)
            VariationKind.entries.forEach { kind ->
                val options = Variations.of(exercise, kind)
                if (options.isNotEmpty()) {
                    EtaText(kind.label, style = EtaTheme.typography.label, color = EtaTheme.colors.textMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
                    ) {
                        options.forEach { v ->
                            val on = v.id !in settings.disabledVariations
                            EtaChip(
                                text = v.name + (v.needs?.let { " *" } ?: ""),
                                selected = on,
                                onClick = {
                                    val disabled = if (on) {
                                        settings.disabledVariations + v.id
                                    } else {
                                        settings.disabledVariations - v.id
                                    }
                                    onChange(settings.copy(disabledVariations = disabled))
                                },
                            )
                        }
                    }
                }
            }
        }
        val needs = Variations.all.mapNotNull { v -> v.needs?.let { "${v.name}: $it" } }
        EtaText(
            "* braucht etwas: " + needs.joinToString("; "),
            style = EtaTheme.typography.caption,
            color = EtaTheme.colors.textMuted,
        )
    }
}

/**
 * The resistance bands, and the body weight the help is measured against. A
 * band is added from the usual colours and then corrected: makers differ, and
 * the kg on the band's own label is what counts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BandFields(settings: Settings, onChange: (Settings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.md)) {
        EtaText(
            "Hast du Widerstandsbänder für Klimmzüge? Dann trainierst du, solange dir Wiederholungen fehlen, " +
                "mit Band — und die App wählt das leichteste, mit dem du noch genug schaffst. Zwei Bänder zusammen " +
                "zählen auch. Trag als Unterstützung ein, was auf deinem Band steht (etwa die Mitte der Angabe).",
            style = EtaTheme.typography.caption,
            color = EtaTheme.colors.textSecondary,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            EtaText("Körpergewicht", modifier = Modifier.weight(1f))
            EtaStepper(
                value = "${settings.bodyWeightKg} kg",
                onDecrement = { onChange(settings.copy(bodyWeightKg = (settings.bodyWeightKg - 1).coerceAtLeast(30))) },
                onIncrement = { onChange(settings.copy(bodyWeightKg = (settings.bodyWeightKg + 1).coerceAtMost(200))) },
                valueWidth = 72.dp,
            )
        }
        settings.bands.forEachIndexed { index, band ->
            fun replace(next: Band) =
                onChange(settings.copy(bands = settings.bands.toMutableList().also { it[index] = next }))
            Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtaTextField(
                        value = band.name,
                        onValueChange = { replace(band.copy(name = it.take(20))) },
                        modifier = Modifier.weight(1f),
                        placeholder = "Name",
                    )
                    EtaLink(
                        "Entfernen",
                        onClick = { onChange(settings.copy(bands = settings.bands.filterIndexed { i, _ -> i != index })) },
                        modifier = Modifier.width(80.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtaText("Unterstützung", style = EtaTheme.typography.caption, modifier = Modifier.weight(1f))
                    EtaStepper(
                        value = "${band.assistKg} kg",
                        onDecrement = { replace(band.copy(assistKg = (band.assistKg - 1).coerceAtLeast(1))) },
                        onIncrement = { replace(band.copy(assistKg = (band.assistKg + 1).coerceAtMost(80))) },
                        valueWidth = 72.dp,
                    )
                }
            }
        }
        EtaText("Band hinzufügen", style = EtaTheme.typography.label, color = EtaTheme.colors.textMuted)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
        ) {
            BAND_PRESETS.filter { preset -> settings.bands.none { it.name == preset.name } }.forEach { preset ->
                EtaChip(
                    text = "+ ${preset.name} (${preset.assistKg} kg)",
                    selected = false,
                    onClick = { onChange(settings.copy(bands = settings.bands + preset)) },
                )
            }
            EtaChip(
                text = "+ Eigenes",
                selected = false,
                onClick = { onChange(settings.copy(bands = settings.bands + Band("Band ${settings.bands.size + 1}", 15))) },
            )
        }
    }
}
