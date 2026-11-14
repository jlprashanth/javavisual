package com.javavisual.app.ui.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.javavisual.app.JavaVisualApp
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.app.data.repo.LessonState
import com.javavisual.app.data.repo.ProgressRepository
import com.javavisual.app.ui.screenScope
import com.javavisual.lesson.model.Course
import com.javavisual.lesson.model.Lesson
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One lesson as the Learn tab lists it. */
data class LessonRow(val id: String, val day: Int, val title: String, val state: LessonState) {
    /** A locked lesson does not open. */
    val opens: Boolean get() = state != LessonState.LOCKED
}

/** One stage card. */
data class StageRow(val id: String, val number: Int, val title: String, val lessons: List<LessonRow>)

data class LearnUiState(
    /** False until the course has been read. */
    val loaded: Boolean = false,
    /** Every stage of the course with its lessons, in unlock order. */
    val stages: List<StageRow> = emptyList(),
    /** The first lesson that is open and not passed. Null when every lesson is passed. */
    val continueLesson: LessonRow? = null,
) {
    /** The stage whose card is open when the learner has not chosen. */
    val continueStage: String? get() = stages.firstOrNull { stage -> stage.lessons.any { it.id == continueLesson?.id } }?.id ?: stages.firstOrNull()?.id
}

/** The stages and lessons of one course with their lock states, kept up to date as progress is stored. */
class LearnViewModel(
    private val lessons: LessonRepository,
    private val progress: ProgressRepository,
    private val language: LanguageId = LanguageId.JAVA,
    scope: CoroutineScope = screenScope(),
) : ViewModel(scope) {
    private val _state = MutableStateFlow(LearnUiState())
    val state: StateFlow<LearnUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val course = lessons.course(language)
            val files = course.lessonIds.associateWith { lessons.lesson(it) }
            progress.lessonStates(course).collect { states -> _state.value = build(course, files, states) }
        }
    }

    companion object {
        /** The screen's state from the course, its lesson files and the state of each lesson. */
        internal fun build(course: Course, files: Map<String, Lesson>, states: Map<String, LessonState>): LearnUiState {
            val stages = course.stages.map { stage ->
                StageRow(
                    id = stage.id,
                    number = stage.number,
                    title = stage.title,
                    lessons = stage.lessons.map { id ->
                        val lesson = files.getValue(id)
                        LessonRow(id, lesson.day, lesson.title, states[id] ?: LessonState.LOCKED)
                    },
                )
            }
            val next = stages.flatMap { it.lessons }.firstOrNull { it.state == LessonState.AVAILABLE || it.state == LessonState.IN_PROGRESS }
            return LearnUiState(loaded = true, stages = stages, continueLesson = next)
        }

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as JavaVisualApp).container
                LearnViewModel(container.lessons, container.progress)
            }
        }
    }
}
