package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.RoutineDayEntity
import com.example.data.local.RoutineDayWithExercises
import com.example.data.local.RoutineExerciseEntity
import com.example.data.repository.SplitTemplate
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIronLogColors

@Composable
fun RoutinesScreen(
    routines: List<RoutineDayWithExercises>,
    editingRoutineDayId: Long?,
    onOpenEditor: (Long) -> Unit,
    onCloseEditor: () -> Unit,
    onCreateRoutineDay: (name: String, splitName: String, muscleTag: String, accentIndex: Int) -> Unit,
    onUpdateRoutineDay: (RoutineDayEntity) -> Unit,
    onDeleteRoutineDay: (Long) -> Unit,
    onMoveRoutineDay: (fromIndex: Int, toIndex: Int) -> Unit,
    onCreateCustomSplit: (splitName: String, dayNames: List<String>) -> Unit,
    onLoadSplitTemplate: (SplitTemplate) -> Unit,
    onAddExercise: (routineDayId: Long, name: String, muscleGroup: String) -> Unit,
    onDeleteExercise: (exerciseId: Long) -> Unit,
    onMoveExercise: (routineDayId: Long, fromIndex: Int, toIndex: Int) -> Unit,
    onStartWorkout: (RoutineDayWithExercises) -> Unit,
    modifier: Modifier = Modifier
) {
    val editingRoutine = remember(routines, editingRoutineDayId) {
        routines.find { it.routine.id == editingRoutineDayId }
    }

    if (editingRoutine != null) {
        RoutineDayEditorScreen(
            routineWithExercises = editingRoutine,
            onBack = onCloseEditor,
            onUpdateRoutineDay = onUpdateRoutineDay,
            onDeleteRoutineDay = {
                onDeleteRoutineDay(editingRoutine.routine.id)
                onCloseEditor()
            },
            onAddExercise = { name, muscle ->
                onAddExercise(editingRoutine.routine.id, name, muscle)
            },
            onDeleteExercise = onDeleteExercise,
            onMoveExercise = { from, to ->
                onMoveExercise(editingRoutine.routine.id, from, to)
            },
            onStartWorkout = { onStartWorkout(editingRoutine) },
            modifier = modifier
        )
    } else {
        RoutinesOverviewScreen(
            routines = routines,
            onOpenEditor = onOpenEditor,
            onCreateRoutineDay = onCreateRoutineDay,
            onDeleteRoutineDay = onDeleteRoutineDay,
            onMoveRoutineDay = onMoveRoutineDay,
            onCreateCustomSplit = onCreateCustomSplit,
            onLoadSplitTemplate = onLoadSplitTemplate,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutinesOverviewScreen(
    routines: List<RoutineDayWithExercises>,
    onOpenEditor: (Long) -> Unit,
    onCreateRoutineDay: (name: String, splitName: String, muscleTag: String, accentIndex: Int) -> Unit,
    onDeleteRoutineDay: (Long) -> Unit,
    onMoveRoutineDay: (fromIndex: Int, toIndex: Int) -> Unit,
    onCreateCustomSplit: (splitName: String, dayNames: List<String>) -> Unit,
    onLoadSplitTemplate: (SplitTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    var showNewDaySheet by remember { mutableStateOf(false) }
    var showSplitBuilderSheet by remember { mutableStateOf(false) }
    var routinePendingDelete by remember { mutableStateOf<RoutineDayEntity?>(null) }
    val listState = rememberLazyListState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "routines_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.routines_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.routines_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = { showSplitBuilderSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quick_split_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.routines_new_split),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (routines.isEmpty()) {
                item(key = "empty_routines_state") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                RoundedCornerShape(20.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FitnessCenter,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "Create Your Workout Split",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Add days like Push, Pull, and Legs once, then add & reorder your exercises.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { showSplitBuilderSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("routines_empty_split_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Build a Split or Load Template")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = routines,
                    key = { _, item -> item.routine.id }
                ) { index, routineItem ->
                    RoutineOverviewCard(
                        item = routineItem,
                        canMoveUp = index > 0,
                        canMoveDown = index < routines.lastIndex,
                        onOpen = { onOpenEditor(routineItem.routine.id) },
                        onMoveUp = { onMoveRoutineDay(index, index - 1) },
                        onMoveDown = { onMoveRoutineDay(index, index + 1) },
                        onRequestDelete = { routinePendingDelete = routineItem.routine }
                    )
                }
            }
        }

        // Thumb-reachable bottom-right FAB
        ExtendedFloatingActionButton(
            onClick = { showNewDaySheet = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.routines_new_day)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_routine_day_fab")
        )
    }

    if (showNewDaySheet) {
        RoutineDayFormSheet(
            title = stringResource(R.string.routines_new_day),
            initialName = "",
            initialSplit = routines.firstOrNull()?.routine?.splitName ?: "My Split",
            initialMuscleTag = "",
            initialAccentIndex = routines.size % 6,
            onDismiss = { showNewDaySheet = false },
            onSave = { name, split, muscle, accent ->
                onCreateRoutineDay(name, split, muscle, accent)
                showNewDaySheet = false
            }
        )
    }

    if (showSplitBuilderSheet) {
        SplitBuilderBottomSheet(
            onDismiss = { showSplitBuilderSheet = false },
            onCreateCustomSplit = { splitName, days ->
                onCreateCustomSplit(splitName, days)
                showSplitBuilderSheet = false
            },
            onLoadTemplate = { template ->
                onLoadSplitTemplate(template)
                showSplitBuilderSheet = false
            }
        )
    }

    routinePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { routinePendingDelete = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = { Text("This removes the routine day and its exercise template. Your past workout history stays safe.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRoutineDay(target.id)
                        routinePendingDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.common_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { routinePendingDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun RoutineOverviewCard(
    item: RoutineDayWithExercises,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val extended = LocalIronLogColors.current
    val accent = extended.routineAccent(item.routine.accentIndex)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onOpen)
            .testTag("routine_list_item_${item.routine.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(accent)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.routine.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${item.exercises.size} lifts",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                val preview = if (item.exercises.isEmpty()) {
                    "Tap to add exercises"
                } else {
                    item.exercises.joinToString(" · ") { it.name }
                }
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Reorder & open controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.cd_move_up),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_move_down),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.routines_delete_day),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RoutineDayEditorScreen(
    routineWithExercises: RoutineDayWithExercises,
    onBack: () -> Unit,
    onUpdateRoutineDay: (RoutineDayEntity) -> Unit,
    onDeleteRoutineDay: () -> Unit,
    onAddExercise: (name: String, muscleGroup: String) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onMoveExercise: (fromIndex: Int, toIndex: Int) -> Unit,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showAddExerciseSheet by remember { mutableStateOf(false) }
    var showEditRoutineSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val routine = routineWithExercises.routine
    val exercises = routineWithExercises.exercises
    val accent = LocalIronLogColors.current.routineAccent(routine.accentIndex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // Editor Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("routine_editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = routine.name,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = routine.muscleTag.ifBlank { routine.splitName },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showEditRoutineSheet = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_routine)
                        )
                    }
                    FilledTonalButton(
                        onClick = onStartWorkout,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("editor_start_workout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Start")
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (exercises.isEmpty()) {
                    item(key = "empty_exercises") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    RoundedCornerShape(18.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FitnessCenter,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = stringResource(R.string.routines_empty_exercises),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    item(key = "reorder_hint") {
                        Text(
                            text = "Use arrows to reorder exercises for ${routine.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                        )
                    }

                    itemsIndexed(
                        items = exercises,
                        key = { _, ex -> ex.id }
                    ) { index, exercise ->
                        EditableExerciseRow(
                            orderNumber = index + 1,
                            exercise = exercise,
                            canMoveUp = index > 0,
                            canMoveDown = index < exercises.lastIndex,
                            onMoveUp = { onMoveExercise(index, index - 1) },
                            onMoveDown = { onMoveExercise(index, index + 1) },
                            onDelete = { onDeleteExercise(exercise.id) }
                        )
                    }
                }

                item(key = "delete_routine_footer") {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.routines_delete_day),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddExerciseSheet = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.routines_add_exercise)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_exercise_fab")
        )
    }

    if (showAddExerciseSheet) {
        var exerciseName by remember { mutableStateOf("") }
        var muscleGroup by remember { mutableStateOf("") }
        val quickLifts = remember {
            listOf(
                "Bench Press" to "Chest",
                "Incline DB Press" to "Upper Chest",
                "Overhead Press" to "Shoulders",
                "Lateral Raises" to "Delts",
                "Pull-Ups" to "Lats",
                "Barbell Row" to "Back",
                "Back Squat" to "Quads",
                "Romanian Deadlift" to "Hamstrings",
                "Leg Press" to "Quads",
                "Bicep Curls" to "Biceps",
                "Tricep Pushdown" to "Triceps"
            )
        }

        val addExSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddExerciseSheet = false },
            sheetState = addExSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.routines_add_exercise),
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedTextField(
                    value = exerciseName,
                    onValueChange = { exerciseName = it },
                    label = { Text(stringResource(R.string.routines_exercise_name_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_exercise_name_input")
                )
                OutlinedTextField(
                    value = muscleGroup,
                    onValueChange = { muscleGroup = it },
                    label = { Text(stringResource(R.string.routines_muscle_group_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Quick Pick",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickLifts.forEach { (lift, muscle) ->
                        SuggestionChip(
                            onClick = {
                                exerciseName = lift
                                muscleGroup = muscle
                            },
                            label = { Text(lift, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Button(
                    onClick = {
                        if (exerciseName.isNotBlank()) {
                            onAddExercise(exerciseName, muscleGroup)
                            showAddExerciseSheet = false
                        }
                    },
                    enabled = exerciseName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_add_routine_exercise")
                ) {
                    Text(stringResource(R.string.common_add))
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showEditRoutineSheet) {
        RoutineDayFormSheet(
            title = stringResource(R.string.routines_edit_day_title),
            initialName = routine.name,
            initialSplit = routine.splitName,
            initialMuscleTag = routine.muscleTag,
            initialAccentIndex = routine.accentIndex,
            onDismiss = { showEditRoutineSheet = false },
            onSave = { name, split, muscle, newAccent ->
                onUpdateRoutineDay(
                    routine.copy(
                        name = name.trim(),
                        splitName = split.trim().ifEmpty { "My Split" },
                        muscleTag = muscle.trim(),
                        accentIndex = newAccent
                    )
                )
                showEditRoutineSheet = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${routine.name}\"?") },
            text = { Text("Past workout logs will remain in History.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteRoutineDay()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.common_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun EditableExerciseRow(
    orderNumber: Int,
    exercise: RoutineExerciseEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                RoundedCornerShape(16.dp)
            )
            .testTag("routine_exercise_item_${exercise.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = orderNumber.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (exercise.muscleGroup.isNotBlank()) {
                    Text(
                        text = exercise.muscleGroup,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("move_exercise_up_${exercise.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.cd_move_up)
                )
            }

            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("move_exercise_down_${exercise.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_move_down)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_exercise_${exercise.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_exercise),
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineDayFormSheet(
    title: String,
    initialName: String,
    initialSplit: String,
    initialMuscleTag: String,
    initialAccentIndex: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, splitName: String, muscleTag: String, accentIndex: Int) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var splitName by remember { mutableStateOf(initialSplit) }
    var muscleTag by remember { mutableStateOf(initialMuscleTag) }
    var selectedAccent by remember { mutableIntStateOf(initialAccentIndex) }
    val accents = LocalIronLogColors.current.routineAccents

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.routines_day_name_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("routine_day_name_input")
            )

            OutlinedTextField(
                value = splitName,
                onValueChange = { splitName = it },
                label = { Text(stringResource(R.string.routines_split_name_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = muscleTag,
                onValueChange = { muscleTag = it },
                label = { Text(stringResource(R.string.routines_muscle_group_label)) },
                placeholder = { Text("e.g. Chest · Shoulders · Triceps") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Card Accent",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                accents.forEachIndexed { idx, color ->
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable { selectedAccent = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedAccent == idx) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = { onSave(name, splitName, muscleTag, selectedAccent) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_routine_day_button")
            ) {
                Text(stringResource(R.string.common_save))
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SplitBuilderBottomSheet(
    onDismiss: () -> Unit,
    onCreateCustomSplit: (splitName: String, dayNames: List<String>) -> Unit,
    onLoadTemplate: (SplitTemplate) -> Unit
) {
    var splitName by remember { mutableStateOf("Push / Pull / Legs") }
    var daysCsv by remember { mutableStateOf("Push, Pull, Legs") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Quick Split Builder",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "1-Tap Starter Templates",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            SplitTemplate.entries.forEach { template ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onLoadTemplate(template) }
                        .testTag("template_${template.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = template.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = template.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${template.dayCount} days",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "Or Create Custom Split",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = splitName,
                onValueChange = { splitName = it },
                label = { Text(stringResource(R.string.routines_split_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = daysCsv,
                onValueChange = { daysCsv = it },
                label = { Text("Routine Days (comma separated)") },
                placeholder = { Text("Push, Pull, Legs") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_split_days_input")
            )

            Button(
                onClick = {
                    val days = daysCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    if (days.isNotEmpty()) {
                        onCreateCustomSplit(splitName, days)
                    }
                },
                enabled = daysCsv.split(",").any { it.isNotBlank() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_custom_split_button")
            ) {
                Text("Create Custom Split")
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
