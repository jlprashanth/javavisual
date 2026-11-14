package com.javavisual.app.ui.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.javavisual.app.JavaVisualApp
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One lesson as the Learn tab lists it. */
data class LessonRow(val id: String, val day: Int, val title: String)

data class LearnUiState(
    /** False until the course has been read. */
    val loaded: Boolean = false,
    /** Every lesson of the course, in unlock order. */
    val lessons: List<LessonRow> = emptyList(),
)

/** The lessons of the Java course, by day and title. Lock states and opening a lesson come in M7. */
class LearnViewModel(private val repository: LessonRepository) : ViewModel() {
    private val _state = MutableStateFlow(LearnUiState())
    val state: StateFlow<LearnUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { _state.value = LearnUiState(loaded = true, lessons = rows(repository)) }
    }

    companion object {
        /** The rows of the course, in the order of `course.json`. */
        internal suspend fun rows(repository: LessonRepository, language: LanguageId = LanguageId.JAVA): List<LessonRow> =
            repository.course(language).lessonIds.map { id ->
                val lesson = repository.lesson(id)
                LessonRow(id, lesson.day, lesson.title)
            }

        val Factory = viewModelFactory {
            initializer { LearnViewModel((this[APPLICATION_KEY] as JavaVisualApp).lessons) }
        }
    }
}
