package com.example.fastquest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastquest.data.model.request.AnswerRequest
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.data.repository.QuestionsRepository
import com.example.fastquest.data.repository.SubmissionsRepository
import com.example.fastquest.ui.state.QuestionUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Question screen. Works in two modes:
 *
 * - Single question (opened from the Home search): the user picks an option,
 *   confirms and gets immediate feedback (correct/incorrect), then may retry.
 *   The backend only stores answers inside a question set, so nothing is sent.
 * - Question set ("pasta"): the user walks through every question of the list,
 *   answers are kept locally and "FINALIZAR" sends them as one submission.
 */
class QuestionViewModel(
    private val questionsRepository: QuestionsRepository,
    private val submissionsRepository: SubmissionsRepository,
    private val questionSetsRepository: QuestionSetsRepository
) : ViewModel() {

    private val _questionState = MutableStateFlow(QuestionUiState())
    val questionState: StateFlow<QuestionUiState> = _questionState.asStateFlow()

    private val _selectedOptionId = MutableStateFlow<String?>(null)
    val selectedOptionId: StateFlow<String?> = _selectedOptionId.asStateFlow()

    private val _timerSeconds = MutableStateFlow(0)
    val timerSeconds: StateFlow<Int> = _timerSeconds.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    /** Questions already fetched with their options, by ID. */
    private val questionCache = mutableMapOf<Int, Question>()
    private var loadJob: Job? = null
    private var startedKey: String? = null

    /**
     * Entry point used by the screen. Loads a standalone question or, when
     * [questionSetId] is given, the whole list positioned at [questionId].
     */
    fun start(questionId: String, questionSetId: Int?) {
        val key = "$questionId@$questionSetId"
        if (startedKey == key) return
        startedKey = key
        if (questionSetId == null) loadQuestion(questionId) else loadQuestionSet(questionSetId, questionId.toIntOrNull())
    }

    /** Loads a single question (standalone mode). */
    fun loadQuestion(questionId: String) {
        val id = questionId.toIntOrNull()
        if (id == null) {
            _questionState.value = QuestionUiState(error = "Identificador de questão inválido.")
            return
        }
        _selectedOptionId.value = null
        _questionState.value = QuestionUiState(isLoading = true)
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _questionState.value = when (val result = fetchQuestion(id)) {
                is NetworkResult.Success -> QuestionUiState(
                    question = result.data,
                    options = result.data.questionOptions.orEmpty()
                )
                is NetworkResult.Error -> QuestionUiState(error = result.message)
                is NetworkResult.Loading -> QuestionUiState(isLoading = true)
            }
        }
    }

    /** Loads the question IDs of a list and opens the requested one (or the first). */
    fun loadQuestionSet(questionSetId: Int, startQuestionId: Int? = null) {
        _selectedOptionId.value = null
        _questionState.value = QuestionUiState(isLoading = true, questionSetId = questionSetId)
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = questionSetsRepository.getQuestionSet(questionSetId, includeRelations = true)) {
                is NetworkResult.Success -> {
                    val ids = result.data.questions.orEmpty().map { it.id }
                    if (ids.isEmpty()) {
                        _questionState.value = QuestionUiState(
                            questionSetId = questionSetId,
                            questionSetName = result.data.name,
                            error = "Esta pasta ainda não tem questões."
                        )
                        return@launch
                    }
                    val startIndex = startQuestionId?.let { ids.indexOf(it) }?.takeIf { it >= 0 } ?: 0
                    _questionState.value = QuestionUiState(
                        isLoading = true,
                        questionSetId = questionSetId,
                        questionSetName = result.data.name,
                        questionIds = ids,
                        currentIndex = startIndex
                    )
                    showQuestionAt(startIndex)
                }
                is NetworkResult.Error -> _questionState.value = QuestionUiState(
                    questionSetId = questionSetId,
                    error = result.message
                )
                is NetworkResult.Loading -> Unit
            }
        }
    }

    /** Moves to another question of the list, keeping the answers given so far. */
    fun goToQuestion(index: Int) {
        val state = _questionState.value
        if (!state.isSetMode || index !in state.questionIds.indices || state.isSubmitting) return
        _questionState.update { it.copy(currentIndex = index, isLoading = true, error = null, submissionError = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch { showQuestionAt(index) }
    }

    fun nextQuestion() = goToQuestion(_questionState.value.currentIndex + 1)

    fun previousQuestion() = goToQuestion(_questionState.value.currentIndex - 1)

    /** Retries whatever failed to load last. */
    fun retry() {
        val state = _questionState.value
        when {
            state.isSetMode && state.questionIds.isNotEmpty() -> goToQuestion(state.currentIndex)
            state.isSetMode -> loadQuestionSet(state.questionSetId!!)
            else -> startedKey?.substringBefore("@")?.let(::loadQuestion)
        }
    }

    private suspend fun showQuestionAt(index: Int) {
        val id = _questionState.value.questionIds[index]
        when (val result = fetchQuestion(id)) {
            is NetworkResult.Success -> {
                val answer = _questionState.value.answers[id]
                _selectedOptionId.value = answer?.toString()
                _questionState.update {
                    it.copy(
                        question = result.data,
                        options = result.data.questionOptions.orEmpty(),
                        currentIndex = index,
                        isLoading = false,
                        error = null
                    )
                }
            }
            is NetworkResult.Error -> _questionState.update {
                it.copy(isLoading = false, error = result.message)
            }
            is NetworkResult.Loading -> Unit
        }
    }

    private suspend fun fetchQuestion(id: Int): NetworkResult<Question> {
        questionCache[id]?.let { return NetworkResult.Success(it) }
        val result = questionsRepository.getQuestion(id)
        if (result !is NetworkResult.Success) return result

        // Older backends ignore include=question-options on this route; fall back to the options endpoint.
        val question = if (result.data.questionOptions.isNullOrEmpty()) {
            when (val options = questionsRepository.getQuestionOptions(id)) {
                is NetworkResult.Success -> result.data.copy(questionOptions = options.data)
                else -> result.data
            }
        } else {
            result.data
        }
        questionCache[id] = question
        return NetworkResult.Success(question)
    }

    /** Selects an option. In list mode the choice is stored immediately. */
    fun selectOption(optionId: String) {
        val state = _questionState.value
        if (state.revealed || state.isSubmitting) return
        _selectedOptionId.value = optionId
        val question = state.question ?: return
        if (state.isSetMode) {
            optionId.toIntOrNull()?.let { option ->
                _questionState.update { it.copy(answers = it.answers + (question.id to option), submissionError = null) }
            }
        } else {
            _questionState.update { it.copy(submissionError = null) }
        }
    }

    /** Standalone mode: reveals whether the chosen option is correct. */
    fun confirmAnswer() {
        if (_selectedOptionId.value == null) return
        _questionState.update { it.copy(revealed = true) }
        pauseTimer()
    }

    /** Standalone mode: clears the choice so the user can try again. */
    fun answerAgain() {
        _selectedOptionId.value = null
        _questionState.update { it.copy(revealed = false) }
        resetTimer()
    }

    /** List mode: sends every answer given as a single submission. */
    fun finish() {
        val state = _questionState.value
        val questionSetId = state.questionSetId ?: return
        if (state.isSubmitting || state.answerSubmitted) return
        if (state.answers.isEmpty()) {
            _questionState.update { it.copy(submissionError = "Responda ao menos uma questão antes de finalizar.") }
            return
        }

        // Keep the list order so the stored attempt mirrors the list
        val answers = state.questionIds.mapNotNull { questionId ->
            state.answers[questionId]?.let { AnswerRequest(questionId = questionId, optionId = it) }
        }

        viewModelScope.launch {
            _questionState.update { it.copy(isSubmitting = true, submissionError = null) }
            when (val result = submissionsRepository.createSubmission(questionSetId, answers)) {
                is NetworkResult.Success -> {
                    pauseTimer()
                    _questionState.update {
                        it.copy(isSubmitting = false, answerSubmitted = true, submission = result.data)
                    }
                }
                is NetworkResult.Error -> _questionState.update {
                    it.copy(isSubmitting = false, submissionError = result.message)
                }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun clearSubmissionError() {
        _questionState.update { it.copy(submissionError = null) }
    }

    fun startTimer() {
        _isTimerRunning.value = true
    }

    fun pauseTimer() {
        _isTimerRunning.value = false
    }

    fun resetTimer() {
        _timerSeconds.value = 0
        _isTimerRunning.value = false
    }

    /** Called every second by the screen while the timer runs. */
    fun incrementTimer() {
        if (_isTimerRunning.value) {
            _timerSeconds.value += 1
        }
    }

    fun clearSelection() {
        _selectedOptionId.value = null
    }
}
