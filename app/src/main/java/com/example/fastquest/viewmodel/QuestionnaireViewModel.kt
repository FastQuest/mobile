package com.example.fastquest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.repository.AuthRepository
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.data.repository.QuestionsRepository
import com.example.fastquest.ui.state.QuestionnaireDraftUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Questionnaire creation ("Criando questionário"): list info, then the questions
 * (picked from the bank or created on the spot), then POST /question-sets.
 * Shared by every screen of the flow through the navigation graph.
 */
class QuestionnaireViewModel(
    private val questionSetsRepository: QuestionSetsRepository,
    private val questionsRepository: QuestionsRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(QuestionnaireDraftUiState())
    val state: StateFlow<QuestionnaireDraftUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            when (val result = questionsRepository.getQuestionFilters()) {
                is NetworkResult.Success -> _state.update { it.copy(filters = result.data) }
                is NetworkResult.Error -> _state.update { it.copy(infoError = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun updateName(value: String) = _state.update { it.copy(name = value, infoError = null) }
    fun updateType(value: String) = _state.update { it.copy(type = value) }
    fun updateDescription(value: String) = _state.update { it.copy(description = value) }
    fun updatePrivate(value: Boolean) = _state.update { it.copy(isPrivate = value) }
    fun selectSource(sourceId: Int?) = _state.update { it.copy(sourceId = sourceId) }
    fun selectYear(year: Int?) = _state.update { it.copy(year = year) }
    fun selectSubject(subjectId: Int?) = _state.update { it.copy(subjectId = subjectId) }

    /** Validates the info step. */
    fun validateInfo(): Boolean {
        val error = when {
            _state.value.name.isBlank() -> "Dê um nome ao questionário."
            else -> null
        }
        _state.update { it.copy(infoError = error) }
        return error == null
    }

    /** Adds the question, or removes it when it is already in the list. */
    fun toggleQuestion(question: Question) = _state.update { state ->
        if (question.id in state.selectedIds) state.copy(questions = state.questions.filterNot { it.id == question.id })
        else state.copy(questions = state.questions + question, submitError = null)
    }

    fun addQuestion(question: Question) = _state.update { state ->
        if (question.id in state.selectedIds) state
        else state.copy(questions = state.questions + question, submitError = null)
    }

    fun removeQuestion(questionId: Int) = _state.update { state ->
        val remaining = state.questions.filterNot { it.id == questionId }
        val pages = maxOf(1, (remaining.size + QuestionnaireDraftUiState.PAGE_SIZE - 1) / QuestionnaireDraftUiState.PAGE_SIZE)
        state.copy(questions = remaining, questionsPage = state.questionsPage.coerceAtMost(pages))
    }

    fun goToPage(page: Int) = _state.update { it.copy(questionsPage = page.coerceIn(1, it.totalPages)) }

    /** Creates the list with the selected questions. */
    fun submit() {
        val state = _state.value
        if (state.isSubmitting) return
        if (state.questions.isEmpty()) {
            _state.update { it.copy(submitError = "Adicione ao menos uma pergunta ao questionário.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, submitError = null) }
            val userId = authRepository.currentUserId()
            if (userId == null) {
                _state.update { it.copy(isSubmitting = false, submitError = "Sessão expirada. Faça login novamente.") }
                return@launch
            }
            when (val result = questionSetsRepository.createQuestionSet(
                name = state.name,
                type = state.type,
                description = state.description,
                isPrivate = state.isPrivate,
                userId = userId,
                questionIds = state.questions.map { it.id }
            )) {
                is NetworkResult.Success -> _state.update {
                    it.copy(isSubmitting = false, createdQuestionSetId = result.data.id)
                }
                is NetworkResult.Error -> _state.update { it.copy(isSubmitting = false, submitError = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }
}
