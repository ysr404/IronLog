package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LoggedSetEntity
import com.example.data.local.RoutineDayEntity
import com.example.data.local.RoutineDayWithExercises
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSessionWithSets
import com.example.data.repository.SplitTemplate
import com.example.data.repository.WorkoutRepository
import com.example.util.StreakInfo
import com.example.util.WorkoutFormatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BottomTab {
    WORKOUT,
    ROUTINES,
    HISTORY
}

data class ActiveSetUi(
    val id: Long,
    val setNumber: Int,
    val weightInput: String = "",
    val repsInput: String = "",
    val isCompleted: Boolean = false,
    val lastWeightHint: String? = null,
    val lastRepsHint: String? = null
)

data class ActiveExerciseUi(
    val id: Long,
    val name: String,
    val muscleGroup: String,
    val sets: List<ActiveSetUi>
)

data class RestTimerState(
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val isRunning: Boolean = false,
    val justFinished: Boolean = false
)

data class ActiveWorkoutState(
    val routineDayId: Long,
    val routineName: String,
    val accentIndex: Int,
    val startedAtMillis: Long,
    val bodyWeightKg: Double? = null,
    val exercises: List<ActiveExerciseUi> = emptyList()
) {
    val totalCompletedSets: Int
        get() = exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }

    val totalVolumeKg: Double
        get() = exercises.sumOf { ex ->
            ex.sets.filter { it.isCompleted }.sumOf { set ->
                val w = set.weightInput.toDoubleOrNull() ?: 0.0
                val r = set.repsInput.toIntOrNull() ?: 0
                w * r
            }
        }
}

data class WorkoutSummaryState(
    val routineName: String,
    val durationSeconds: Long,
    val totalVolumeKg: Double,
    val completedSets: Int,
    val totalExercises: Int,
    val bodyWeightKg: Double?
)

data class IronLogUiState(
    val routines: List<RoutineDayWithExercises> = emptyList(),
    val sessions: List<WorkoutSessionWithSets> = emptyList(),
    val streakInfo: StreakInfo = StreakInfo(0, 0, false, List(7) { false }),
    val latestBodyWeightKg: Double? = null,
    val darkModeOverride: Boolean? = null,
    val defaultRestSeconds: Int = 90,
    val isLoaded: Boolean = false
)

class IronLogViewModel(
    private val repository: WorkoutRepository,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private var nextUid = 1L
    private fun generateUid(): Long = nextUid++

    private val _selectedTab = MutableStateFlow(BottomTab.WORKOUT)
    val selectedTab: StateFlow<BottomTab> = _selectedTab.asStateFlow()

    private val _editingRoutineDayId = MutableStateFlow<Long?>(null)
    val editingRoutineDayId: StateFlow<Long?> = _editingRoutineDayId.asStateFlow()

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutState?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutState?> = _activeWorkout.asStateFlow()

    // Separate high-frequency timer flows so ticking every second does not recompose the scrollable exercise list
    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _workoutSummary = MutableStateFlow<WorkoutSummaryState?>(null)
    val workoutSummary: StateFlow<WorkoutSummaryState?> = _workoutSummary.asStateFlow()

    private var elapsedTimerJob: Job? = null
    private var restTimerJob: Job? = null

    val uiState: StateFlow<IronLogUiState> = combine(
        repository.routinesWithExercises,
        repository.sessionsWithSets,
        repository.latestBodyWeight,
        preferences.darkModeOverride,
        preferences.defaultRestSeconds
    ) { routines, sessions, latestBw, darkMode, defaultRest ->
        IronLogUiState(
            routines = routines,
            sessions = sessions,
            streakInfo = WorkoutFormatters.computeStreak(sessions),
            latestBodyWeightKg = latestBw,
            darkModeOverride = darkMode,
            defaultRestSeconds = defaultRest,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = IronLogUiState()
    )

    fun selectTab(tab: BottomTab) {
        _selectedTab.value = tab
        if (tab != BottomTab.ROUTINES) {
            _editingRoutineDayId.value = null
        }
    }

    fun openRoutineEditor(routineDayId: Long) {
        _editingRoutineDayId.value = routineDayId
    }

    fun closeRoutineEditor() {
        _editingRoutineDayId.value = null
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            preferences.setDarkMode(!currentlyDark)
        }
    }

    // --- Routines CRUD & Reordering ---

    fun createRoutineDay(
        name: String,
        splitName: String,
        muscleTag: String,
        accentIndex: Int,
        openImmediately: Boolean = false
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.addRoutineDay(name, splitName, muscleTag, accentIndex)
            if (openImmediately) {
                _selectedTab.value = BottomTab.ROUTINES
                _editingRoutineDayId.value = id
            }
        }
    }

    fun updateRoutineDay(day: RoutineDayEntity) {
        if (day.name.isBlank()) return
        viewModelScope.launch {
            repository.updateRoutineDay(day)
        }
    }

    fun deleteRoutineDay(dayId: Long) {
        viewModelScope.launch {
            if (_editingRoutineDayId.value == dayId) {
                _editingRoutineDayId.value = null
            }
            repository.deleteRoutineDay(dayId)
        }
    }

    fun moveRoutineDay(fromIndex: Int, toIndex: Int) {
        val current = uiState.value.routines.map { it.routine }
        viewModelScope.launch {
            repository.moveRoutineDay(current, fromIndex, toIndex)
        }
    }

    fun createCustomSplit(splitName: String, dayNames: List<String>) {
        if (dayNames.all { it.isBlank() }) return
        viewModelScope.launch {
            repository.createCustomSplit(splitName, dayNames)
        }
    }

    fun loadSplitTemplate(template: SplitTemplate) {
        viewModelScope.launch {
            repository.loadSplitTemplate(template)
        }
    }

    fun addExerciseToRoutine(routineDayId: Long, name: String, muscleGroup: String) {
        if (name.isBlank()) return
        val routine = uiState.value.routines.find { it.routine.id == routineDayId }
        val count = routine?.exercises?.size ?: 0
        viewModelScope.launch {
            repository.addExercise(routineDayId, name, muscleGroup, count)
        }
    }

    fun deleteExerciseFromRoutine(exerciseId: Long) {
        viewModelScope.launch {
            repository.deleteExercise(exerciseId)
        }
    }

    fun moveExerciseInRoutine(routineDayId: Long, fromIndex: Int, toIndex: Int) {
        val exercises = uiState.value.routines
            .find { it.routine.id == routineDayId }
            ?.exercises ?: return
        viewModelScope.launch {
            repository.moveExercise(exercises, fromIndex, toIndex)
        }
    }

    // --- Active Workout Lifecycle ---

    fun startWorkout(routineWithExercises: RoutineDayWithExercises) {
        val defaultRest = uiState.value.defaultRestSeconds
        val pastSetsByExercise = buildLatestExerciseLookup(uiState.value.sessions)

        // Default to strictly 1 set per exercise when starting a session
        val activeExercises = routineWithExercises.exercises.map { ex ->
            val previousFirstSet = pastSetsByExercise[ex.name.lowercase()]
            ActiveExerciseUi(
                id = generateUid(),
                name = ex.name,
                muscleGroup = ex.muscleGroup,
                sets = listOf(
                    ActiveSetUi(
                        id = generateUid(),
                        setNumber = 1,
                        weightInput = "",
                        repsInput = "",
                        isCompleted = false,
                        lastWeightHint = previousFirstSet?.first,
                        lastRepsHint = previousFirstSet?.second
                    )
                )
            )
        }

        val now = System.currentTimeMillis()
        _elapsedSeconds.value = 0L
        _restTimer.value = RestTimerState(
            totalSeconds = defaultRest,
            remainingSeconds = defaultRest,
            isRunning = false,
            justFinished = false
        )
        _activeWorkout.value = ActiveWorkoutState(
            routineDayId = routineWithExercises.routine.id,
            routineName = routineWithExercises.routine.name,
            accentIndex = routineWithExercises.routine.accentIndex,
            startedAtMillis = now,
            bodyWeightKg = null,
            exercises = activeExercises
        )
        _selectedTab.value = BottomTab.WORKOUT
        startElapsedTimerLoop(now)
    }

    private fun buildLatestExerciseLookup(
        sessions: List<WorkoutSessionWithSets>
    ): Map<String, Pair<String, String>> {
        val result = mutableMapOf<String, Pair<String, String>>()
        for (session in sessions) {
            for (set in session.sets) {
                if (!set.isCompleted) continue
                val key = set.exerciseName.lowercase()
                if (key !in result) {
                    result[key] = WorkoutFormatters.formatBodyWeight(set.weightKg) to set.reps.toString()
                }
            }
        }
        return result
    }

    private fun startElapsedTimerLoop(startedAtMillis: Long) {
        elapsedTimerJob?.cancel()
        elapsedTimerJob = viewModelScope.launch {
            while (_activeWorkout.value != null) {
                delay(1000L)
                if (_activeWorkout.value == null) break
                _elapsedSeconds.value = ((System.currentTimeMillis() - startedAtMillis) / 1000L)
                    .coerceAtLeast(0L)
            }
        }
    }

    fun updateTodayBodyWeight(weightKg: Double?) {
        _activeWorkout.update { current ->
            current?.copy(bodyWeightKg = weightKg)
        }
    }

    fun addExerciseToActiveWorkout(name: String, muscleGroup: String) {
        if (name.isBlank()) return
        val pastSets = buildLatestExerciseLookup(uiState.value.sessions)
        val hint = pastSets[name.trim().lowercase()]
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises + ActiveExerciseUi(
                    id = generateUid(),
                    name = name.trim(),
                    muscleGroup = muscleGroup.trim(),
                    sets = listOf(
                        ActiveSetUi(
                            id = generateUid(),
                            setNumber = 1,
                            lastWeightHint = hint?.first,
                            lastRepsHint = hint?.second
                        )
                    )
                )
            )
        }
    }

    fun addSetToExercise(exerciseId: Long) {
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.id != exerciseId) {
                        ex
                    } else {
                        val lastSet = ex.sets.lastOrNull()
                        val nextNumber = ex.sets.size + 1
                        ex.copy(
                            sets = ex.sets + ActiveSetUi(
                                id = generateUid(),
                                setNumber = nextNumber,
                                weightInput = lastSet?.weightInput ?: "",
                                repsInput = lastSet?.repsInput ?: "",
                                isCompleted = false,
                                lastWeightHint = lastSet?.lastWeightHint,
                                lastRepsHint = lastSet?.lastRepsHint
                            )
                        )
                    }
                }
            )
        }
    }

    fun removeSetFromExercise(exerciseId: Long, setId: Long) {
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.id != exerciseId || ex.sets.size <= 1) {
                        ex
                    } else {
                        val filtered = ex.sets.filterNot { it.id == setId }
                            .mapIndexed { idx, set -> set.copy(setNumber = idx + 1) }
                        ex.copy(sets = filtered)
                    }
                }
            )
        }
    }

    fun updateSetWeight(exerciseId: Long, setId: Long, rawInput: String) {
        val sanitized = sanitizeDecimal(rawInput)
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.id != exerciseId) ex else ex.copy(
                        sets = ex.sets.map { set ->
                            if (set.id == setId) set.copy(weightInput = sanitized) else set
                        }
                    )
                }
            )
        }
    }

    fun updateSetReps(exerciseId: Long, setId: Long, rawInput: String) {
        val sanitized = rawInput.filter { it.isDigit() }.take(4)
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.id != exerciseId) ex else ex.copy(
                        sets = ex.sets.map { set ->
                            if (set.id == setId) set.copy(repsInput = sanitized) else set
                        }
                    )
                }
            )
        }
    }

    fun toggleSetComplete(exerciseId: Long, setId: Long) {
        var shouldStartRest = false
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.id != exerciseId) ex else ex.copy(
                        sets = ex.sets.map { set ->
                            if (set.id == setId) {
                                val nextCompleted = !set.isCompleted
                                if (nextCompleted) shouldStartRest = true
                                val resolvedWeight = if (nextCompleted && set.weightInput.isBlank() && set.lastWeightHint != null) {
                                    set.lastWeightHint
                                } else {
                                    set.weightInput
                                }
                                val resolvedReps = if (nextCompleted && set.repsInput.isBlank() && set.lastRepsHint != null) {
                                    set.lastRepsHint
                                } else {
                                    set.repsInput
                                }
                                set.copy(
                                    weightInput = resolvedWeight,
                                    repsInput = resolvedReps,
                                    isCompleted = nextCompleted
                                )
                            } else {
                                set
                            }
                        }
                    )
                }
            )
        }
        if (shouldStartRest) {
            val total = _restTimer.value.totalSeconds
            startRestTimer(total)
        }
    }

    // --- Built-in Rest Timer ---

    fun selectRestPreset(seconds: Int) {
        viewModelScope.launch {
            preferences.setDefaultRestSeconds(seconds)
        }
        startRestTimer(seconds)
    }

    fun startRestTimer(seconds: Int? = null) {
        restTimerJob?.cancel()
        _restTimer.update { current ->
            val target = (seconds ?: current.remainingSeconds.takeIf { it > 0 }
                ?: current.totalSeconds).coerceIn(15, 600)
            val total = seconds ?: current.totalSeconds
            RestTimerState(
                totalSeconds = total.coerceAtLeast(target),
                remainingSeconds = target,
                isRunning = true,
                justFinished = false
            )
        }
        restTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                var keepGoing = false
                _restTimer.update { current ->
                    if (!current.isRunning) {
                        current
                    } else {
                        val next = current.remainingSeconds - 1
                        if (next <= 0) {
                            current.copy(
                                remainingSeconds = 0,
                                isRunning = false,
                                justFinished = true
                            )
                        } else {
                            keepGoing = true
                            current.copy(
                                remainingSeconds = next,
                                justFinished = false
                            )
                        }
                    }
                }
                if (!keepGoing) break
            }
        }
    }

    fun toggleRestTimer() {
        val current = _restTimer.value
        if (current.isRunning) {
            restTimerJob?.cancel()
            _restTimer.update { it.copy(isRunning = false) }
        } else {
            val startFrom = if (current.remainingSeconds <= 0) {
                current.totalSeconds
            } else {
                current.remainingSeconds
            }
            startRestTimer(startFrom)
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        _restTimer.update { current ->
            val updatedRemaining = (current.remainingSeconds + deltaSeconds).coerceIn(15, 600)
            val updatedTotal = maxOf(current.totalSeconds, updatedRemaining)
            current.copy(
                totalSeconds = updatedTotal,
                remainingSeconds = updatedRemaining,
                justFinished = false
            )
        }
    }

    fun resetRestTimer() {
        restTimerJob?.cancel()
        _restTimer.update { current ->
            RestTimerState(
                totalSeconds = current.totalSeconds,
                remainingSeconds = current.totalSeconds,
                isRunning = false,
                justFinished = false
            )
        }
    }

    fun finishWorkout() {
        val current = _activeWorkout.value ?: return
        elapsedTimerJob?.cancel()
        restTimerJob?.cancel()

        val completedAt = System.currentTimeMillis()
        val durationSeconds = ((completedAt - current.startedAtMillis) / 1000L).coerceAtLeast(1L)

        val loggedEntities = mutableListOf<LoggedSetEntity>()
        var totalVolume = 0.0
        var completedCount = 0

        current.exercises.forEachIndexed { exIdx, exercise ->
            exercise.sets.forEach { set ->
                val weight = set.weightInput.toDoubleOrNull() ?: 0.0
                val reps = set.repsInput.toIntOrNull() ?: 0
                if (set.isCompleted || (reps > 0 && weight >= 0.0)) {
                    val markDone = set.isCompleted || reps > 0
                    if (markDone) {
                        completedCount++
                        totalVolume += weight * reps
                    }
                    loggedEntities.add(
                        LoggedSetEntity(
                            sessionId = 0L,
                            exerciseName = exercise.name,
                            exerciseOrder = exIdx,
                            setNumber = set.setNumber,
                            weightKg = weight,
                            reps = reps,
                            isCompleted = markDone
                        )
                    )
                }
            }
        }

        val sessionEntity = WorkoutSessionEntity(
            routineDayId = current.routineDayId,
            routineName = current.routineName,
            startedAtMillis = current.startedAtMillis,
            completedAtMillis = completedAt,
            durationSeconds = durationSeconds,
            totalVolumeKg = totalVolume,
            totalCompletedSets = completedCount,
            bodyWeightKg = current.bodyWeightKg
        )

        val summary = WorkoutSummaryState(
            routineName = current.routineName,
            durationSeconds = durationSeconds,
            totalVolumeKg = totalVolume,
            completedSets = completedCount,
            totalExercises = current.exercises.size,
            bodyWeightKg = current.bodyWeightKg
        )

        _activeWorkout.value = null
        _elapsedSeconds.value = 0L
        _workoutSummary.value = summary

        viewModelScope.launch {
            repository.saveCompletedWorkout(sessionEntity, loggedEntities)
        }
    }

    fun discardWorkout() {
        elapsedTimerJob?.cancel()
        restTimerJob?.cancel()
        _activeWorkout.value = null
        _elapsedSeconds.value = 0L
    }

    fun dismissWorkoutSummary() {
        _workoutSummary.value = null
    }

    fun deleteWorkoutSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteWorkoutSession(sessionId)
        }
    }

    private fun sanitizeDecimal(input: String): String {
        val sb = StringBuilder()
        var dotSeen = false
        for (c in input) {
            if (c.isDigit()) {
                sb.append(c)
            } else if (c == '.' && !dotSeen) {
                dotSeen = true
                sb.append(c)
            }
            if (sb.length >= 6) break
        }
        return sb.toString()
    }

    override fun onCleared() {
        super.onCleared()
        elapsedTimerJob?.cancel()
        restTimerJob?.cancel()
    }

    class Factory(
        private val repository: WorkoutRepository,
        private val preferences: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IronLogViewModel(repository, preferences) as T
        }
    }
}
