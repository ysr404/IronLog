package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.ActiveWorkoutScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RoutinesScreen
import com.example.ui.screens.WorkoutHomeScreen
import com.example.ui.screens.WorkoutSummaryDialog
import com.example.ui.theme.IronLogTheme
import com.example.ui.viewmodel.BottomTab
import com.example.ui.viewmodel.IronLogViewModel

private data class NavDestination(
    val tab: BottomTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    NavDestination(
        tab = BottomTab.WORKOUT,
        labelRes = R.string.nav_workout,
        selectedIcon = Icons.Rounded.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        testTag = "nav_tab_workout"
    ),
    NavDestination(
        tab = BottomTab.ROUTINES,
        labelRes = R.string.nav_routines,
        selectedIcon = Icons.Rounded.ViewList,
        unselectedIcon = Icons.Outlined.ViewList,
        testTag = "nav_tab_routines"
    ),
    NavDestination(
        tab = BottomTab.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_history"
    )
)

@Composable
fun IronLogApp(viewModel: IronLogViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val editingRoutineDayId by viewModel.editingRoutineDayId.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val workoutSummary by viewModel.workoutSummary.collectAsStateWithLifecycle()

    val systemDark = isSystemInDarkTheme()
    val isDarkMode = uiState.darkModeOverride ?: systemDark

    IronLogTheme(darkTheme = isDarkMode) {
        val currentActive = activeWorkout
        if (currentActive != null) {
            ActiveWorkoutScreen(
                activeWorkout = currentActive,
                elapsedSecondsFlow = viewModel.elapsedSeconds,
                restTimerFlow = viewModel.restTimer,
                latestBodyWeightKg = uiState.latestBodyWeightKg,
                onUpdateBodyWeight = viewModel::updateTodayBodyWeight,
                onUpdateWeight = viewModel::updateSetWeight,
                onUpdateReps = viewModel::updateSetReps,
                onToggleSetComplete = viewModel::toggleSetComplete,
                onAddSet = viewModel::addSetToExercise,
                onRemoveSet = viewModel::removeSetFromExercise,
                onAddExercise = viewModel::addExerciseToActiveWorkout,
                onToggleRestTimer = viewModel::toggleRestTimer,
                onResetRestTimer = viewModel::resetRestTimer,
                onAdjustRestTimer = viewModel::adjustRestTimer,
                onSelectRestPreset = viewModel::selectRestPreset,
                onFinishWorkout = viewModel::finishWorkout,
                onDiscardWorkout = viewModel::discardWorkout
            )
        } else {
            // Return to Workout tab when pressing back on secondary tabs (and not in routine editor)
            BackHandler(enabled = selectedTab != BottomTab.WORKOUT && editingRoutineDayId == null) {
                viewModel.selectTab(BottomTab.WORKOUT)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 840.dp

                if (useNavigationRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            TopLevelDestinations.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            MainTabContent(
                                selectedTab = selectedTab,
                                isDarkMode = isDarkMode,
                                editingRoutineDayId = editingRoutineDayId,
                                viewModel = viewModel,
                                uiState = uiState
                            )
                        }
                    }
                } else {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp,
                                windowInsets = NavigationBarDefaults.windowInsets
                            ) {
                                TopLevelDestinations.forEach { dest ->
                                    val selected = selectedTab == dest.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        MainTabContent(
                            selectedTab = selectedTab,
                            isDarkMode = isDarkMode,
                            editingRoutineDayId = editingRoutineDayId,
                            viewModel = viewModel,
                            uiState = uiState,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }

        workoutSummary?.let { summary ->
            WorkoutSummaryDialog(
                summary = summary,
                onDismiss = viewModel::dismissWorkoutSummary
            )
        }
    }
}

@Composable
private fun MainTabContent(
    selectedTab: BottomTab,
    isDarkMode: Boolean,
    editingRoutineDayId: Long?,
    viewModel: IronLogViewModel,
    uiState: com.example.ui.viewmodel.IronLogUiState,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = selectedTab,
        modifier = modifier.fillMaxSize(),
        label = "tabCrossfade"
    ) { tab ->
        when (tab) {
            BottomTab.WORKOUT -> {
                WorkoutHomeScreen(
                    routines = uiState.routines,
                    streakInfo = uiState.streakInfo,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { viewModel.toggleDarkMode(isDarkMode) },
                    onStartWorkout = viewModel::startWorkout,
                    onGoToRoutines = { viewModel.selectTab(BottomTab.ROUTINES) },
                    onLoadSplitTemplate = viewModel::loadSplitTemplate
                )
            }

            BottomTab.ROUTINES -> {
                RoutinesScreen(
                    routines = uiState.routines,
                    editingRoutineDayId = editingRoutineDayId,
                    onOpenEditor = viewModel::openRoutineEditor,
                    onCloseEditor = viewModel::closeRoutineEditor,
                    onCreateRoutineDay = { name, split, muscle, accent ->
                        viewModel.createRoutineDay(
                            name = name,
                            splitName = split,
                            muscleTag = muscle,
                            accentIndex = accent,
                            openImmediately = true
                        )
                    },
                    onUpdateRoutineDay = viewModel::updateRoutineDay,
                    onDeleteRoutineDay = viewModel::deleteRoutineDay,
                    onMoveRoutineDay = viewModel::moveRoutineDay,
                    onCreateCustomSplit = viewModel::createCustomSplit,
                    onLoadSplitTemplate = viewModel::loadSplitTemplate,
                    onAddExercise = viewModel::addExerciseToRoutine,
                    onDeleteExercise = viewModel::deleteExerciseFromRoutine,
                    onMoveExercise = viewModel::moveExerciseInRoutine,
                    onStartWorkout = viewModel::startWorkout
                )
            }

            BottomTab.HISTORY -> {
                HistoryScreen(
                    sessions = uiState.sessions,
                    onDeleteSession = viewModel::deleteWorkoutSession
                )
            }
        }
    }
}
