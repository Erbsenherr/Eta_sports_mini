package com.example.etasports.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.progress.suggestedGoal
import com.example.etasports.ui.format.goalText
import com.example.etasports.ui.theme.EtaTheme

/**
 * A goal reached: congratulations, and the choice what comes next — keep the
 * level with less training, or a new goal. Dismissed, nothing changes and the
 * dialog does not come back for this goal.
 */
@Composable
fun GoalReachedDialog(
    exercise: Exercise,
    goal: Int,
    onKeep: () -> Unit,
    onNewGoal: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var choosing by remember(exercise, goal) { mutableStateOf(false) }
    var next by remember(exercise, goal) { mutableIntStateOf(suggestedGoal(exercise, goal)) }
    EtaDialog(title = "Ziel erreicht!", onDismiss = onDismiss) {
        EtaText(
            "Glückwunsch — ${exercise.label}: ${goalText(exercise, goal)}. " +
                "Das hast du dir erarbeitet.",
            style = EtaTheme.typography.body,
        )
        if (!choosing) {
            EtaText(
                "Wie geht es weiter? Niveau halten heißt: weniger Sätze an Volumen- und Krafttagen, " +
                    "ein Test alle vier Wochen. Mit einem neuen Ziel trainierst du weiter wie bisher.",
                style = EtaTheme.typography.body,
                color = EtaTheme.colors.textSecondary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
                EtaButton("Neues Ziel setzen", onClick = { choosing = true }, modifier = Modifier.fillMaxWidth())
                EtaButton(
                    "Niveau halten",
                    onClick = onKeep,
                    style = EtaButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            EtaText("Neues Ziel: ${goalText(exercise, next)}", style = EtaTheme.typography.bodyStrong)
            AmountStepper(exercise, next, onChange = { next = maxOf(goal + 1, it) })
            EtaButton("Übernehmen", onClick = { onNewGoal(next) }, modifier = Modifier.fillMaxWidth())
        }
    }
}
