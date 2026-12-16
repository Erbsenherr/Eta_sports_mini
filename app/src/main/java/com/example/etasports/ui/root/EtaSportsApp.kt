package com.example.etasports.ui.root

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.etasports.di.AppContainer
import com.example.etasports.ui.components.EtaScreen
import com.example.etasports.ui.components.GoalReachedDialog
import com.example.etasports.ui.components.EtaTabBar
import com.example.etasports.ui.components.EtaTabItem
import com.example.etasports.ui.history.HistoryScreen
import com.example.etasports.ui.onboarding.OnboardingScreen
import com.example.etasports.ui.plan.PlanScreen
import com.example.etasports.ui.settings.SettingsScreen
import com.example.etasports.ui.settings.UpdateViewModel
import com.example.etasports.ui.today.TodayActions
import com.example.etasports.ui.today.TodayScreen

private enum class Tab(val label: String) {
    TODAY("Heute"),
    PLAN("Plan"),
    HISTORY("Verlauf"),
    SETTINGS("Einstellungen"),
}

/** The app: the setup on the first start, the four tabs after it. */
@Composable
fun EtaSportsApp(container: AppContainer) {
    val viewModel: AppViewModel = viewModel(factory = viewModelFactory { initializer { AppViewModel(container) } })
    val updateViewModel: UpdateViewModel = viewModel(
        factory = viewModelFactory { initializer { UpdateViewModel(container.updateService) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Past midnight with the app in the background, it is a new day on return.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshDay()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val current = state ?: run {
        EtaScreen {}
        return
    }

    if (!current.settings.onboarded) {
        OnboardingScreen(
            initial = current.settings,
            onFinish = { starts, settings -> viewModel.finishOnboarding(starts, settings) },
        )
        return
    }

    NotificationPermission()
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }

    current.overview.toCelebrate.firstOrNull()?.let { exercise ->
        GoalReachedDialog(
            exercise = exercise,
            goal = current.settings.goalOf(exercise),
            onKeep = { viewModel.keepLevel(exercise) },
            onNewGoal = { goal -> viewModel.setNewGoal(exercise, goal) },
            onDismiss = { viewModel.acknowledgeGoal(exercise) },
        )
    }

    EtaScreen(bottomInset = false) {
        Column {
            val content = Modifier.weight(1f).fillMaxWidth()
            when (tab) {
                Tab.TODAY -> TodayScreen(
                    state = current,
                    actions = TodayActions(
                        chooseType = viewModel::chooseType,
                        logSet = viewModel::logSet,
                        undoSet = viewModel::undoSet,
                        addBenchmark = viewModel::addBenchmark,
                    ),
                    modifier = content,
                )
                Tab.PLAN -> PlanScreen(current, modifier = content)
                Tab.HISTORY -> HistoryScreen(
                    state = current,
                    onAddBenchmark = viewModel::addBenchmark,
                    onDeleteBenchmark = viewModel::deleteBenchmark,
                    modifier = content,
                )
                Tab.SETTINGS -> SettingsScreen(
                    settings = current.settings,
                    onChange = viewModel::updateSettings,
                    updateViewModel = updateViewModel,
                    modifier = content,
                )
            }
            EtaTabBar(
                items = Tab.entries.map { EtaTabItem(it.name, it.label) },
                selectedId = tab.name,
                onSelect = { id -> tab = Tab.valueOf(id) },
            )
        }
    }
}

/**
 * Asks for notifications once the setup is done, from Android 13 on. Refusing
 * costs the reminders, not the app: the alarm still fires and re-aims itself,
 * it just has nothing to show.
 */
@Composable
private fun NotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
