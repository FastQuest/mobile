package com.example.fastquest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastquest.data.model.request.QuestionOptionRequest
import com.example.fastquest.data.model.response.FilterItem
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.model.response.QuestionOption
import com.example.fastquest.data.model.response.Source
import com.example.fastquest.data.model.response.SourceMetadata
import com.example.fastquest.data.model.response.Subject
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.repository.AuthRepository
import com.example.fastquest.data.repository.QuestionsRepository
import com.example.fastquest.ui.state.OptionDraft
import com.example.fastquest.ui.state.QuestionDraftUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Two-step question creation ("Criando pergunta"):
 * 1. source, year and subject; 2. statement, alternatives and the correct one.
 * Shared by both steps through the navigation graph.
 */
class CreateQuestionViewModel(
    private val questionsRepository: QuestionsRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(QuestionDraftUiState(options = defaultOptions()))
    val state: StateFlow<QuestionDraftUiState> = _state.asStateFlow()

    private var nextKey = DEFAULT_OPTION_COUNT.toLong()

    init {
        loadFilters()
    }

    fun loadFilters() {
        viewModelScope.launch {
            _state.update { it.copy(filtersLoading = true) }
            when (val result = questionsRepository.getQuestionFilters()) {
                is NetworkResult.Success -> _state.update { it.copy(filters = result.data, filtersLoading = false) }
                is NetworkResult.Error -> _state.update { it.copy(filtersLoading = false, infoError = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    /** Pre-fills step 1 (used when creating a question inside a questionnaire). */
    fun prefill(sourceId: Int?, year: Int?, subjectId: Int?) {
        _state.update {
            if (it.sourceId != null || it.subjectId != null || it.year != null) it
            else it.copy(sourceId = sourceId, year = year, subjectId = subjectId)
        }
    }

    fun selectSource(sourceId: Int?) {
        _state.update { state ->
            val keepYear = state.year?.takeIf { year ->
                sourceId == null || state.filters.examInstanceList.any { it.sourceId == sourceId && it.year == year }
            }
            state.copy(sourceId = sourceId, year = keepYear, infoError = null)
        }
    }

    fun selectYear(year: Int?) = _state.update { it.copy(year = year, infoError = null) }

    fun selectSubject(subjectId: Int?) = _state.update { it.copy(subjectId = subjectId, infoError = null) }

    /** Validates step 1. Returns true when the user may continue. */
    fun validateInfo(): Boolean {
        val state = _state.value
        val error = when {
            state.subjectId == null -> "Selecione a disciplina da pergunta."
            state.year != null && state.sourceId == null -> "Selecione a fonte da prova para informar a data."
            else -> null
        }
        _state.update { it.copy(infoError = error) }
        return error == null
    }

    fun updateStatement(text: String) = _state.update { it.copy(statement = text, contentError = null) }

    fun updateOption(index: Int, text: String) = _state.update { state ->
        state.copy(
            options = state.options.mapIndexed { i, option -> if (i == index) option.copy(text = text) else option },
            contentError = null
        )
    }

    fun addOption() = _state.update { state ->
        if (state.options.size >= MAX_OPTIONS) state
        else state.copy(options = state.options + OptionDraft(key = nextKey++))
    }

    fun removeOption(index: Int) = _state.update { state ->
        if (state.options.size <= MIN_OPTIONS) {
            return@update state.copy(contentError = "A pergunta precisa de pelo menos $MIN_OPTIONS alternativas.")
        }
        val correct = state.correctIndex?.let {
            when {
                it == index -> null
                it > index -> it - 1
                else -> it
            }
        }
        state.copy(options = state.options.filterIndexed { i, _ -> i != index }, correctIndex = correct)
    }

    fun selectCorrect(index: Int?) = _state.update { it.copy(correctIndex = index, contentError = null) }

    /** Saves the question and its alternatives. */
    fun submit() {
        val state = _state.value
        if (state.isSubmitting) return
        val filled = state.options.map { it.text.trim() }
        val error = when {
            state.statement.isBlank() -> "Escreva o enunciado da pergunta."
            filled.any { it.isEmpty() } -> "Preencha todas as alternativas ou remova as vazias."
            state.correctIndex == null -> "Escolha a alternativa correta."
            state.subjectId == null -> "Volte e selecione a disciplina."
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(contentError = error) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, contentError = null) }
            val userId = authRepository.currentUserId()
            if (userId == null) {
                _state.update { it.copy(isSubmitting = false, contentError = "Sessão expirada. Faça login novamente.") }
                return@launch
            }
            val options = filled.mapIndexed { i, text -> QuestionOptionRequest(text, i == state.correctIndex) }
            when (val result = questionsRepository.createQuestion(
                statement = state.statement,
                subjectId = state.subjectId!!,
                userId = userId,
                sourceExamInstanceId = state.sourceExamInstanceId,
                options = options
            )) {
                is NetworkResult.Success -> _state.update {
                    it.copy(isSubmitting = false, createdQuestion = buildCreatedQuestion(result.data, state, options))
                }
                is NetworkResult.Error -> _state.update { it.copy(isSubmitting = false, contentError = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    /** Local copy of the saved question so lists can show it without another request. */
    private fun buildCreatedQuestion(
        id: Int,
        state: QuestionDraftUiState,
        options: List<QuestionOptionRequest>
    ): Question {
        val subject = state.filters.subjectList.firstOrNull { it.id == state.subjectId }
        val source = state.filters.sourceList.firstOrNull { it.id == state.sourceId }
        return Question(
            id = id,
            statement = state.statement.trim(),
            subject = subject?.let { Subject(it.id, it.name) },
            source = source?.toSource(state.year),
            questionOptions = options.mapIndexed { i, option ->
                QuestionOption(id = i, questionId = id, text = option.text, isCorrect = option.isCorrect)
            }
        )
    }

    private fun FilterItem.toSource(year: Int?) = Source(id = id, name = name, metadata = SourceMetadata(year = year))

    /** Clears the form for another question (keeps the loaded filters). */
    fun reset() {
        nextKey = DEFAULT_OPTION_COUNT.toLong()
        _state.update { QuestionDraftUiState(filters = it.filters, options = defaultOptions()) }
    }

    private fun defaultOptions() = List(DEFAULT_OPTION_COUNT) { OptionDraft(key = it.toLong()) }

    companion object {
        const val DEFAULT_OPTION_COUNT = 4
        const val MIN_OPTIONS = 2
        const val MAX_OPTIONS = 5
    }
}
