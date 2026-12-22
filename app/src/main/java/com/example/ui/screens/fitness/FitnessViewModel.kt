package com.example.ui.screens.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.ExerciseTrackingType
import com.example.data.local.entity.WorkoutPlanEntity
import com.example.data.local.entity.WorkoutPlanExerciseEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.local.entity.WorkoutSetLogEntity
import com.example.data.local.entity.WorkoutWeekdayAssignmentEntity
import com.example.data.repository.ExercisePR
import com.example.data.repository.FitnessRepository
import com.example.util.DateUtils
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
import java.util.Locale

enum class FitnessTab(val label: String) {
    PLANS("Plans"),
    EXERCISES("Exercises"),
    PROGRESS("Progress"),
}

data class ActiveSetEntry(
    val setNumber: Int,
    val repsOrSeconds: String,
    val weightKg: String,
    val completed: Boolean = false,
    val lastRepsOrSeconds: Int? = null,
    val lastWeightKg: Double? = null,
)

data class ActiveExerciseBlock(
    val exerciseId: Long,
    val exerciseName: String,
    val trackingType: ExerciseTrackingType,
    val restSeconds: Int,
    val sets: List<ActiveSetEntry>,
)

data class ActiveWorkoutState(
    val planId: Long?,
    val planName: String,
    val startedAt: Long,
    val blocks: List<ActiveExerciseBlock>,
    val restRemainingSeconds: Int = 0,
    val restTotalSeconds: Int = 0,
    val isResting: Boolean = false,
    val notes: String = "",
)

data class FitnessUiState(
    val exercises: List<ExerciseEntity> = emptyList(),
    val plans: List<WorkoutPlanEntity> = emptyList(),
    val planExercises: List<WorkoutPlanExerciseEntity> = emptyList(),
    val weekdayAssignments: List<WorkoutWeekdayAssignmentEntity> = emptyList(),
    val sessions: List<WorkoutSessionEntity> = emptyList(),
    val setLogs: List<WorkoutSetLogEntity> = emptyList(),
    val selectedTab: FitnessTab = FitnessTab.PLANS,
    val selectedPlanId: Long? = null,
) {
    val selectedPlan: WorkoutPlanEntity?
        get() = plans.firstOrNull { it.id == selectedPlanId }

    val todayPlan: WorkoutPlanEntity?
        get() {
            val today = DateUtils.todayDayOfWeek()
            val assignment = weekdayAssignments.firstOrNull { it.dayOfWeek == today } ?: return null
            return plans.firstOrNull { it.id == assignment.planId }
        }

    val streaks: Pair<Int, Int>
        get() = FitnessRepository.computeWorkoutStreaks(sessions)

    val personalRecords: List<ExercisePR>
        get() = FitnessRepository.computePersonalRecords(setLogs)
}

class FitnessViewModel(
    private val fitnessRepository: FitnessRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(FitnessTab.PLANS)
    private val selectedPlanId = MutableStateFlow<Long?>(null)

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutState?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutState?> = _activeWorkout.asStateFlow()

    private var restTimerJob: Job? = null

    val uiState: StateFlow<FitnessUiState> = combine(
        fitnessRepository.exercises,
        fitnessRepository.plans,
        fitnessRepository.planExercises,
        fitnessRepository.weekdayAssignments,
        fitnessRepository.sessions,
    ) { exercises, plans, planExercises, assignments, sessions ->
        FitnessUiState(
            exercises = exercises,
            plans = plans,
            planExercises = planExercises,
            weekdayAssignments = assignments,
            sessions = sessions,
        )
    }.combine(fitnessRepository.setLogs) { state, logs ->
        state.copy(setLogs = logs)
    }.combine(selectedTab) { state, tab ->
        state.copy(selectedTab = tab)
    }.combine(selectedPlanId) { state, planId ->
        state.copy(selectedPlanId = planId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FitnessUiState(),
    )

    fun selectTab(tab: FitnessTab) {
        selectedTab.value = tab
    }

    fun selectPlan(planId: Long?) {
        selectedPlanId.value = planId
    }

    // Exercises
    fun saveExercise(exercise: ExerciseEntity) {
        viewModelScope.launch { fitnessRepository.saveExercise(exercise) }
    }

    fun deleteExercise(exercise: ExerciseEntity) {
        viewModelScope.launch { fitnessRepository.deleteExercise(exercise) }
    }

    // Plans
    fun savePlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch { fitnessRepository.savePlan(plan) }
    }

    fun deletePlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch {
            if (selectedPlanId.value == plan.id) {
                selectedPlanId.value = null
            }
            fitnessRepository.deletePlan(plan)
        }
    }

    fun savePlanExercise(item: WorkoutPlanExerciseEntity) {
        viewModelScope.launch { fitnessRepository.savePlanExercise(item) }
    }

    fun deletePlanExercise(item: WorkoutPlanExerciseEntity) {
        viewModelScope.launch { fitnessRepository.deletePlanExercise(item) }
    }

    fun movePlanExercise(planId: Long, item: WorkoutPlanExerciseEntity, moveUp: Boolean) {
        viewModelScope.launch {
            val currentList = uiState.value.planExercises
                .filter { it.planId == planId }
                .sortedBy { it.sortOrder }
                .toMutableList()
            val index = currentList.indexOfFirst { it.id == item.id }
            if (index == -1) return@launch
            val target = if (moveUp) index - 1 else index + 1
            if (target !in currentList.indices) return@launch
            val swapped = currentList.removeAt(index)
            currentList.add(target, swapped)
            fitnessRepository.reorderPlanExercises(currentList)
        }
    }

    fun assignPlanToWeekday(dayOfWeek: Int, planId: Long?) {
        viewModelScope.launch { fitnessRepository.assignPlanToWeekday(dayOfWeek, planId) }
    }

    // Live Workout Mode
    fun startWorkout(plan: WorkoutPlanEntity) {
        val state = uiState.value
        val planItems = state.planExercises
            .filter { it.planId == plan.id }
            .sortedBy { it.sortOrder }
        val exerciseMap = state.exercises.associateBy { it.id }

        val blocks = planItems.mapNotNull { item ->
            val ex = exerciseMap[item.exerciseId] ?: return@mapNotNull null
            val tracking = runCatching { ExerciseTrackingType.valueOf(ex.trackingType) }
                .getOrDefault(ExerciseTrackingType.REPS)

            // Look up last session's logs for this exercise
            val previousLogs = state.setLogs.filter { it.exerciseId == ex.id && it.completed }
            val latestSessionId = previousLogs.maxByOrNull { it.completedAt }?.sessionId
            val lastSessionSetMap = if (latestSessionId != null) {
                previousLogs.filter { it.sessionId == latestSessionId }.associateBy { it.setNumber }
            } else {
                emptyMap()
            }

            val sets = (1..item.targetSets.coerceAtLeast(1)).map { setNum ->
                val last = lastSessionSetMap[setNum]
                ActiveSetEntry(
                    setNumber = setNum,
                    repsOrSeconds = (last?.repsOrSeconds ?: item.targetRepsOrSeconds).toString(),
                    weightKg = last?.weightKg?.let { formatWeight(it) } ?: "",
                    completed = false,
                    lastRepsOrSeconds = last?.repsOrSeconds,
                    lastWeightKg = last?.weightKg,
                )
            }
            ActiveExerciseBlock(
                exerciseId = ex.id,
                exerciseName = ex.name,
                trackingType = tracking,
                restSeconds = item.restSeconds,
                sets = sets,
            )
        }

        _activeWorkout.value = ActiveWorkoutState(
            planId = plan.id,
            planName = plan.name,
            startedAt = System.currentTimeMillis(),
            blocks = blocks,
        )
    }

    fun toggleSetCompleted(exerciseId: Long, setNumber: Int) {
        var restToStart: Int? = null
        _activeWorkout.update { workout ->
            workout ?: return@update null
            val updatedBlocks = workout.blocks.map { block ->
                if (block.exerciseId != exerciseId) return@map block
                val updatedSets = block.sets.map { set ->
                    if (set.setNumber != setNumber) return@map set
                    val nextCompleted = !set.completed
                    if (nextCompleted && block.restSeconds > 0) {
                        restToStart = block.restSeconds
                    }
                    set.copy(completed = nextCompleted)
                }
                block.copy(sets = updatedSets)
            }
            workout.copy(blocks = updatedBlocks)
        }
        restToStart?.let(::startRestTimer)
    }

    fun updateSetReps(exerciseId: Long, setNumber: Int, value: String) {
        val clean = value.filter(Char::isDigit)
        _activeWorkout.update { workout ->
            workout ?: return@update null
            workout.copy(
                blocks = workout.blocks.map { block ->
                    if (block.exerciseId != exerciseId) block
                    else block.copy(
                        sets = block.sets.map { set ->
                            if (set.setNumber == setNumber) set.copy(repsOrSeconds = clean) else set
                        }
                    )
                }
            )
        }
    }

    fun updateSetWeight(exerciseId: Long, setNumber: Int, value: String) {
        val clean = value.filter { it.isDigit() || it == '.' }
        _activeWorkout.update { workout ->
            workout ?: return@update null
            workout.copy(
                blocks = workout.blocks.map { block ->
                    if (block.exerciseId != exerciseId) block
                    else block.copy(
                        sets = block.sets.map { set ->
                            if (set.setNumber == setNumber) set.copy(weightKg = clean) else set
                        }
                    )
                }
            )
        }
    }

    fun updateWorkoutNotes(notes: String) {
        _activeWorkout.update { it?.copy(notes = notes) }
    }

    fun startRestTimer(seconds: Int) {
        restTimerJob?.cancel()
        if (seconds <= 0) {
            _activeWorkout.update { it?.copy(isResting = false, restRemainingSeconds = 0, restTotalSeconds = 0) }
            return
        }
        _activeWorkout.update {
            it?.copy(isResting = true, restRemainingSeconds = seconds, restTotalSeconds = seconds)
        }
        restTimerJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _activeWorkout.update {
                    it?.copy(
                        restRemainingSeconds = remaining,
                        isResting = remaining > 0,
                    )
                }
            }
        }
    }

    fun addRestSeconds(delta: Int) {
        val current = _activeWorkout.value ?: return
        val next = (current.restRemainingSeconds + delta).coerceAtLeast(0)
        if (next == 0) skipRestTimer() else startRestTimer(next)
    }

    fun skipRestTimer() {
        restTimerJob?.cancel()
        _activeWorkout.update { it?.copy(isResting = false, restRemainingSeconds = 0, restTotalSeconds = 0) }
    }

    fun finishAndSaveWorkout() {
        val workout = _activeWorkout.value ?: return
        restTimerJob?.cancel()
        val now = System.currentTimeMillis()
        val completedLogs = workout.blocks.flatMap { block ->
            block.sets
                .filter { it.completed }
                .map { set ->
                    WorkoutSetLogEntity(
                        sessionId = 0L,
                        exerciseId = block.exerciseId,
                        exerciseName = block.exerciseName,
                        setNumber = set.setNumber,
                        repsOrSeconds = set.repsOrSeconds.toIntOrNull() ?: 0,
                        weightKg = set.weightKg.toDoubleOrNull(),
                        completed = true,
                        completedAt = now,
                    )
                }
        }
        viewModelScope.launch {
            fitnessRepository.saveCompletedWorkout(
                planId = workout.planId,
                planName = workout.planName,
                startedAt = workout.startedAt,
                notes = workout.notes.trim(),
                setLogs = completedLogs,
            )
            _activeWorkout.value = null
            selectedTab.value = FitnessTab.PROGRESS
        }
    }

    fun discardWorkout() {
        restTimerJob?.cancel()
        _activeWorkout.value = null
    }

    fun deleteSession(session: WorkoutSessionEntity) {
        viewModelScope.launch { fitnessRepository.deleteSession(session) }
    }

    class Factory(
        private val fitnessRepository: FitnessRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FitnessViewModel(fitnessRepository) as T
        }
    }

    companion object {
        fun formatWeight(weight: Double): String {
            return if (weight % 1.0 == 0.0) weight.toInt().toString() else String.format(Locale.getDefault(), "%.1f", weight)
        }
    }
}
