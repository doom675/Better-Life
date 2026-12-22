package com.example.ui.screens.study

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.StudyTimerMode
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TestEntity
import com.example.data.local.entity.TopicEntity
import com.example.data.local.entity.TopicStatus
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.StudyRepository
import com.example.notifications.AlarmScheduler
import com.example.service.PomodoroPhase
import com.example.service.StudyTimerService
import com.example.service.StudyTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StudyTab(val label: String) {
    SUBJECTS("Subjects"),
    TIMER("Timer"),
    TESTS("Tests"),
    HISTORY("History"),
}

data class StudyUiState(
    val subjects: List<SubjectEntity> = emptyList(),
    val topics: List<TopicEntity> = emptyList(),
    val sessions: List<StudySessionEntity> = emptyList(),
    val tests: List<TestEntity> = emptyList(),
    val timerState: StudyTimerState = StudyTimerState(),
    val selectedTab: StudyTab = StudyTab.SUBJECTS,
    val selectedSubjectId: Long? = null,
) {
    val dueRevisions: List<TopicEntity>
        get() {
            val now = System.currentTimeMillis()
            return topics.filter { topic ->
                val next = topic.nextRevisionAt
                next != null && next <= now
            }.sortedBy { it.nextRevisionAt }
        }

    val selectedSubject: SubjectEntity?
        get() = subjects.firstOrNull { it.id == selectedSubjectId }
}

class StudyViewModel(
    private val studyRepository: StudyRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(StudyTab.SUBJECTS)
    private val selectedSubjectId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<StudyUiState> = combine(
        studyRepository.subjects,
        studyRepository.topics,
        studyRepository.sessions,
        studyRepository.tests,
        StudyTimerService.state,
    ) { subjects, topics, sessions, tests, timer ->
        StudyUiState(
            subjects = subjects,
            topics = topics,
            sessions = sessions,
            tests = tests,
            timerState = timer,
        )
    }.combine(selectedTab) { state, tab ->
        state.copy(selectedTab = tab)
    }.combine(selectedSubjectId) { state, subjectId ->
        state.copy(selectedSubjectId = subjectId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyUiState(),
    )

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.userPreferences.first()
            StudyTimerService.configureIdle(
                focusMin = prefs.pomodoroFocusMinutes,
                shortMin = prefs.pomodoroShortBreakMinutes,
                longMin = prefs.pomodoroLongBreakMinutes,
            )
        }
    }

    fun selectTab(tab: StudyTab) {
        selectedTab.value = tab
    }

    fun selectSubject(subjectId: Long?) {
        selectedSubjectId.value = subjectId
    }

    // Subjects
    fun saveSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            studyRepository.saveSubject(subject)
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            if (selectedSubjectId.value == subject.id) {
                selectedSubjectId.value = null
            }
            studyRepository.deleteSubject(subject)
        }
    }

    // Topics & Revision
    fun saveTopic(topic: TopicEntity) {
        viewModelScope.launch {
            studyRepository.saveTopic(topic)
        }
    }

    fun deleteTopic(topic: TopicEntity) {
        viewModelScope.launch {
            studyRepository.deleteTopic(topic)
        }
    }

    fun updateTopicStatus(topic: TopicEntity, status: TopicStatus) {
        viewModelScope.launch {
            studyRepository.updateTopicStatus(topic, status)
        }
    }

    fun markTopicRevised(topic: TopicEntity) {
        viewModelScope.launch {
            studyRepository.markTopicRevisedNow(topic)
        }
    }

    // Timer
    fun setTimerMode(mode: StudyTimerMode) {
        StudyTimerService.configureIdle(mode = mode)
    }

    fun setTimerPhase(phase: PomodoroPhase) {
        StudyTimerService.configureIdle(phase = phase)
    }

    fun setTimerSubject(subject: SubjectEntity?) {
        StudyTimerService.configureIdle(
            subjectId = subject?.id,
            subjectName = subject?.name ?: "General",
        )
    }

    fun updatePomodoroDurations(focus: Int, shortBreak: Int, longBreak: Int) {
        viewModelScope.launch {
            preferencesRepository.setPomodoroDurations(focus, shortBreak, longBreak)
            StudyTimerService.configureIdle(
                focusMin = focus,
                shortMin = shortBreak,
                longMin = longBreak,
            )
        }
    }

    fun startOrResumeTimer(context: Context) {
        val timer = StudyTimerService.state.value
        if (timer.isStarted && !timer.isRunning) {
            StudyTimerService.resume(context)
        } else if (!timer.isRunning) {
            StudyTimerService.start(context)
        }
    }

    fun pauseTimer(context: Context) = StudyTimerService.pause(context)
    fun saveAndStopTimer(context: Context) = StudyTimerService.saveAndStop(context)
    fun resetTimer(context: Context) = StudyTimerService.reset(context)
    fun clearTimerSavedMessage() = StudyTimerService.clearSavedMessage()

    fun deleteSession(session: StudySessionEntity) {
        viewModelScope.launch {
            studyRepository.deleteSession(session)
        }
    }

    // Tests
    fun saveTest(context: Context, test: TestEntity) {
        viewModelScope.launch {
            val id = studyRepository.saveTest(test)
            val saved = test.copy(id = id)
            AlarmScheduler.scheduleTestReminder(context, saved)
        }
    }

    fun deleteTest(context: Context, test: TestEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelTestReminder(context, test.id)
            studyRepository.deleteTest(test)
        }
    }

    class Factory(
        private val studyRepository: StudyRepository,
        private val preferencesRepository: UserPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudyViewModel(studyRepository, preferencesRepository) as T
        }
    }
}
