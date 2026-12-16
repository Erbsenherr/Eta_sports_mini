package com.example.etasports.alarm

import com.example.etasports.ui.format.amountIn
import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.example.etasports.EtaSportsApplication
import com.example.etasports.MainActivity
import com.example.etasports.R
import com.example.etasports.data.repository.TrainingRepository
import com.example.etasports.data.settings.SettingsStore
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.plan.dayOverview
import com.example.etasports.domain.settings.ReminderKind
import com.example.etasports.domain.settings.nextReminder
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

private const val ACTION_RING = "com.example.etasports.REMINDER_RING"
private const val EXTRA_KIND = "kind"
private const val REQUEST_CODE = 1300
private const val CHANNEL_TRAINING = "training"
private const val CHANNEL_GTG = "gtg"
private const val ID_TRAINING = 1
private const val ID_GTG = 2

/**
 * The training and Grease-the-Groove reminders, from the settings to the ringing.
 *
 * **One** alarm, always aimed at the next reminder ([nextReminder]), and re-aimed
 * on every path: app start, boot, every change of the settings, every ring. What
 * a notification says is read off the records when it rings, not carried in
 * the intent, so it names the right day and the right set sizes.
 */
class ReminderScheduler(
    private val context: Context,
    private val settingsStore: SettingsStore,
    private val repository: TrainingRepository,
    private val clock: Clock,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) {
    private val alarmManager: AlarmManager? = context.getSystemService()

    fun reschedule() {
        val manager = alarmManager ?: return
        val settings = settingsStore.settings.value
        val now = clock.now().toLocalDateTime(timeZone)
        val next = if (settings.onboarded) nextReminder(now, settings) else null
        if (next == null) {
            manager.cancel(ringingIntent(null))
            return
        }
        val fireAt = next.at.toInstant(timeZone).toEpochMilliseconds()
        val intent = ringingIntent(next.kind)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fireAt, intent)
        } else {
            manager.setWindow(AlarmManager.RTC_WAKEUP, fireAt, 5 * 60 * 1000L, intent)
        }
    }

    suspend fun onRing(kind: ReminderKind) {
        val settings = settingsStore.settings.value
        val now = clock.now().toLocalDateTime(timeZone)
        val overview = dayOverview(
            epochDay = now.date.toEpochDays().toLong(),
            isoDayOfWeek = now.date.dayOfWeek.isoDayNumber,
            settings = settings,
            benchmarks = repository.allBenchmarks(),
            sets = repository.allSets(),
        )
        when (kind) {
            ReminderKind.TRAINING -> {
                val tests = overview.testsDue.joinToString { it.label }
                val trained = overview.trainedToday
                if (!trained) {
                    show(
                        channel = CHANNEL_TRAINING,
                        id = ID_TRAINING,
                        title = "Zeit fürs Training: ${overview.dayType.label}",
                        text = if (tests.isEmpty()) {
                            overview.dayType.hint
                        } else {
                            "Benchmark fällig: $tests. Trag deinen Testsatz ein."
                        },
                    )
                }
            }
            ReminderKind.GTG -> {
                val sets = listOf(Exercise.PUSHUPS, Exercise.PULLUPS).joinToString(" · ") { exercise ->
                    val set = overview.prescription(exercise, DayType.GTG)
                    "${amountIn(set.measure, set.sets.first().target)} ${set.variant}"
                }
                show(
                    channel = CHANNEL_GTG,
                    id = ID_GTG,
                    title = "Grease the Groove",
                    text = "Ein lockerer Satz: $sets. Nie bis zur Erschöpfung.",
                )
            }
        }
        reschedule()
    }

    private fun show(channel: String, id: Int, title: String, text: String) {
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    id,
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()
        postNotification(context, id, notification)
    }

    private fun ringingIntent(kind: ReminderKind?): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java)
                .setAction(ACTION_RING)
                .apply { if (kind != null) putExtra(EXTRA_KIND, kind.name) },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    companion object {
        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService<NotificationManager>() ?: return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_TRAINING, "Training", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Erinnert an den Trainingstag und an fällige Tests." },
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_GTG, "Grease the Groove", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Lockere Sätze über den Tag verteilt." },
            )
        }
    }
}

/**
 * Posts [notification] if the app may: from Android 13 the permission is
 * asked for, and may have been refused. Checked explicitly, which also keeps
 * `lint` content.
 */
internal fun postNotification(context: Context, id: Int, notification: Notification) {
    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    try {
        NotificationManagerCompat.from(context).notify(id, notification)
    } catch (revoked: SecurityException) {
        // Revoked between the check and the call; the same outcome as refused.
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_RING) return
        val app = context.applicationContext as? EtaSportsApplication ?: return
        val kind = intent.getStringExtra(EXTRA_KIND)
            ?.let { name -> ReminderKind.entries.firstOrNull { it.name == name } }
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (kind != null) app.container.reminders.onRing(kind) else app.container.reminders.reschedule()
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? EtaSportsApplication ?: return
        app.container.reminders.reschedule()
    }
}
