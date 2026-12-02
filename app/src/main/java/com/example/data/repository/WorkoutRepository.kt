package com.example.data.repository

import com.example.data.local.LoggedSetEntity
import com.example.data.local.RoutineDayEntity
import com.example.data.local.RoutineDayWithExercises
import com.example.data.local.RoutineExerciseEntity
import com.example.data.local.WorkoutDao
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSessionWithSets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class SplitTemplate(val title: String, val subtitle: String, val dayCount: Int) {
    PPL_3(
        title = "Push / Pull / Legs",
        subtitle = "3-day balanced strength split",
        dayCount = 3
    ),
    UPPER_LOWER_4(
        title = "Upper / Lower",
        subtitle = "4-day hypertrophy split",
        dayCount = 4
    ),
    PPL_6(
        title = "6-Day PPL Split",
        subtitle = "High-frequency Push, Pull, Legs x2",
        dayCount = 6
    )
}

class WorkoutRepository(private val dao: WorkoutDao) {

    val routinesWithExercises: Flow<List<RoutineDayWithExercises>> =
        dao.observeRoutinesWithExercises().map { list ->
            list.map { item ->
                item.copy(exercises = item.exercises.sortedBy { it.orderIndex })
            }
        }

    val sessionsWithSets: Flow<List<WorkoutSessionWithSets>> =
        dao.observeSessionsWithSets().map { list ->
            list.map { item ->
                item.copy(
                    sets = item.sets.sortedWith(
                        compareBy<LoggedSetEntity> { it.exerciseOrder }.thenBy { it.setNumber }
                    )
                )
            }
        }

    val latestBodyWeight: Flow<Double?> = dao.observeLatestBodyWeight()

    suspend fun addRoutineDay(
        name: String,
        splitName: String,
        muscleTag: String,
        accentIndex: Int
    ): Long {
        val currentCount = dao.getRoutineCount()
        return dao.insertRoutineDay(
            RoutineDayEntity(
                name = name.trim(),
                splitName = splitName.trim().ifEmpty { "My Split" },
                muscleTag = muscleTag.trim(),
                accentIndex = accentIndex,
                orderIndex = currentCount
            )
        )
    }

    suspend fun updateRoutineDay(day: RoutineDayEntity) {
        dao.updateRoutineDay(day)
    }

    suspend fun deleteRoutineDay(dayId: Long) {
        dao.deleteRoutineDayById(dayId)
    }

    suspend fun moveRoutineDay(routines: List<RoutineDayEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in routines.indices || toIndex !in routines.indices) return
        val mutable = routines.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val reindexed = mutable.mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        dao.updateRoutineDays(reindexed)
    }

    suspend fun addExercise(
        routineDayId: Long,
        name: String,
        muscleGroup: String,
        currentSize: Int
    ): Long {
        return dao.insertExercise(
            RoutineExerciseEntity(
                routineDayId = routineDayId,
                name = name.trim(),
                muscleGroup = muscleGroup.trim(),
                orderIndex = currentSize
            )
        )
    }

    suspend fun deleteExercise(exerciseId: Long) {
        dao.deleteExerciseById(exerciseId)
    }

    suspend fun moveExercise(
        exercises: List<RoutineExerciseEntity>,
        fromIndex: Int,
        toIndex: Int
    ) {
        if (fromIndex !in exercises.indices || toIndex !in exercises.indices) return
        val mutable = exercises.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val reindexed = mutable.mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        dao.updateExercises(reindexed)
    }

    suspend fun createCustomSplit(splitName: String, dayNames: List<String>) {
        val cleanSplit = splitName.trim().ifEmpty { "Custom Split" }
        var baseOrder = dao.getRoutineCount()
        dayNames.map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, dayName ->
            dao.insertRoutineDay(
                RoutineDayEntity(
                    name = dayName,
                    splitName = cleanSplit,
                    muscleTag = cleanSplit,
                    accentIndex = (baseOrder + idx) % 6,
                    orderIndex = baseOrder + idx
                )
            )
        }
    }

    suspend fun loadSplitTemplate(template: SplitTemplate) {
        var baseOrder = dao.getRoutineCount()
        val specs: List<Triple<String, String, List<Pair<String, String>>>> = when (template) {
            SplitTemplate.PPL_3 -> listOf(
                Triple(
                    "Push",
                    "Chest · Shoulders · Triceps",
                    listOf(
                        "Barbell Bench Press" to "Chest",
                        "Incline Dumbbell Press" to "Upper Chest",
                        "Overhead Press" to "Shoulders",
                        "Lateral Raises" to "Side Delts",
                        "Tricep Rope Pushdown" to "Triceps"
                    )
                ),
                Triple(
                    "Pull",
                    "Back · Rear Delts · Biceps",
                    listOf(
                        "Pull-Ups" to "Lats",
                        "Barbell Bent-Over Row" to "Mid Back",
                        "Seated Cable Row" to "Back",
                        "Face Pulls" to "Rear Delts",
                        "EZ-Bar Bicep Curl" to "Biceps"
                    )
                ),
                Triple(
                    "Legs",
                    "Quads · Hamstrings · Calves",
                    listOf(
                        "Barbell Back Squat" to "Quads",
                        "Romanian Deadlift" to "Hamstrings",
                        "Leg Press" to "Quads",
                        "Seated Leg Curl" to "Hamstrings",
                        "Standing Calf Raise" to "Calves"
                    )
                )
            )

            SplitTemplate.UPPER_LOWER_4 -> listOf(
                Triple(
                    "Upper A",
                    "Strength Focus",
                    listOf(
                        "Bench Press" to "Chest",
                        "Weighted Pull-Ups" to "Back",
                        "Overhead Press" to "Shoulders",
                        "Dumbbell Row" to "Back",
                        "Hammer Curls" to "Biceps"
                    )
                ),
                Triple(
                    "Lower A",
                    "Quad Dominant",
                    listOf(
                        "Back Squat" to "Quads",
                        "Romanian Deadlift" to "Hamstrings",
                        "Bulgarian Split Squat" to "Quads",
                        "Leg Extension" to "Quads",
                        "Standing Calf Raise" to "Calves"
                    )
                ),
                Triple(
                    "Upper B",
                    "Hypertrophy Focus",
                    listOf(
                        "Incline Dumbbell Press" to "Chest",
                        "Lat Pulldown" to "Lats",
                        "Lateral Raises" to "Shoulders",
                        "Cable Chest Fly" to "Chest",
                        "Overhead Tricep Extension" to "Triceps"
                    )
                ),
                Triple(
                    "Lower B",
                    "Posterior Chain",
                    listOf(
                        "Deadlift" to "Posterior Chain",
                        "Hack Squat" to "Quads",
                        "Lying Leg Curl" to "Hamstrings",
                        "Hip Thrust" to "Glutes",
                        "Seated Calf Raise" to "Calves"
                    )
                )
            )

            SplitTemplate.PPL_6 -> listOf(
                Triple(
                    "Push A",
                    "Chest Strength",
                    listOf(
                        "Flat Barbell Bench" to "Chest",
                        "Seated Dumbbell OHP" to "Shoulders",
                        "Incline Machine Press" to "Upper Chest",
                        "Cable Lateral Raise" to "Delts",
                        "Skull Crushers" to "Triceps"
                    )
                ),
                Triple(
                    "Pull A",
                    "Vertical & Thickness",
                    listOf(
                        "Weighted Pull-Ups" to "Lats",
                        "Chest-Supported Row" to "Mid Back",
                        "Rear Delt Fly" to "Rear Delts",
                        "Incline Dumbbell Curl" to "Biceps",
                        "Hammer Curl" to "Forearms"
                    )
                ),
                Triple(
                    "Legs A",
                    "Squat Focus",
                    listOf(
                        "Barbell Back Squat" to "Quads",
                        "Romanian Deadlift" to "Hamstrings",
                        "Walking Lunges" to "Glutes",
                        "Leg Extension" to "Quads",
                        "Standing Calf Raise" to "Calves"
                    )
                ),
                Triple(
                    "Push B",
                    "Shoulder & Hypertrophy",
                    listOf(
                        "Overhead Barbell Press" to "Shoulders",
                        "Incline Dumbbell Press" to "Chest",
                        "Pec Deck Fly" to "Chest",
                        "Lateral Raises" to "Delts",
                        "Tricep Rope Pushdown" to "Triceps"
                    )
                ),
                Triple(
                    "Pull B",
                    "Horizontal & Lats",
                    listOf(
                        "Barbell Row" to "Back",
                        "Wide-Grip Lat Pulldown" to "Lats",
                        "Face Pulls" to "Rear Delts",
                        "Preacher Curl" to "Biceps",
                        "Cable Crunch" to "Core"
                    )
                ),
                Triple(
                    "Legs B",
                    "Hinge & Posterior",
                    listOf(
                        "Conventional Deadlift" to "Posterior Chain",
                        "Leg Press" to "Quads",
                        "Seated Leg Curl" to "Hamstrings",
                        "Bulgarian Split Squat" to "Glutes",
                        "Seated Calf Raise" to "Calves"
                    )
                )
            )
        }

        specs.forEachIndexed { idx, (dayName, muscleTag, exercises) ->
            val dayId = dao.insertRoutineDay(
                RoutineDayEntity(
                    name = dayName,
                    splitName = template.title,
                    muscleTag = muscleTag,
                    accentIndex = (baseOrder + idx) % 6,
                    orderIndex = baseOrder + idx
                )
            )
            val exerciseEntities = exercises.mapIndexed { exIdx, (exName, exMuscle) ->
                RoutineExerciseEntity(
                    routineDayId = dayId,
                    name = exName,
                    muscleGroup = exMuscle,
                    orderIndex = exIdx
                )
            }
            dao.insertExercises(exerciseEntities)
        }
    }

    suspend fun saveCompletedWorkout(
        session: WorkoutSessionEntity,
        sets: List<LoggedSetEntity>
    ): Long = dao.saveCompletedWorkout(session, sets)

    suspend fun deleteWorkoutSession(sessionId: Long) {
        dao.deleteWorkoutSessionById(sessionId)
    }
}
