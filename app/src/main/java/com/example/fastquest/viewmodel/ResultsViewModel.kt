package com.example.fastquest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.data.repository.SubmissionsRepository
import com.example.fastquest.ui.state.PerformanceUiState
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for the Results screen: overall accuracy, accuracy per subject and
 * attempt history (optionally restricted to one list).
 */
class ResultsViewModel(
    private val repository: SubmissionsRepository,
    private val questionSetsRepository: QuestionSetsRepository
) : ViewModel() {

    private val _performanceState = MutableStateFlow(PerformanceUiState())
    val performanceState: StateFlow<PerformanceUiState> = _performanceState.asStateFlow()

    private var questionSetId: Int? = null

    fun loadPerformance(questionSetId: Int? = this.questionSetId) {
        this.questionSetId = questionSetId
        viewModelScope.launch {
            _performanceState.value = _performanceState.value.copy(isLoading = true, error = null)

            val overallDeferred = async { repository.getOverallPerformance() }
            val subjectsDeferred = async { repository.getPerformance() }
            val submissionsDeferred = async { repository.getSubmissions(questionSetId, page = 1, perPage = 10) }
            val setDeferred = async {
                questionSetId?.let { questionSetsRepository.getQuestionSet(it, includeRelations = false) }
            }

            val overall = overallDeferred.await()
            val subjects = subjectsDeferred.await()
            val submissions = submissionsDeferred.await()
            val questionSet = (setDeferred.await() as? NetworkResult.Success)?.data

            val firstError = listOf(overall, subjects, submissions)
                .filterIsInstance<NetworkResult.Error<*>>()
                .firstOrNull()

            _performanceState.value = if (overall is NetworkResult.Success) {
                PerformanceUiState(
                    overall = overall.data,
                    bySubject = (subjects as? NetworkResult.Success)?.data.orEmpty(),
                    submissions = (submissions as? NetworkResult.Success)?.data?.items.orEmpty(),
                    totalSubmissions = (submissions as? NetworkResult.Success)?.data?.pagination?.total ?: 0,
                    questionSet = questionSet,
                    // Partial failures still show what loaded
                    error = null
                )
            } else {
                PerformanceUiState(error = firstError?.message ?: "Não foi possível carregar seus resultados.")
            }
        }
    }

    fun refresh() {
        loadPerformance()
    }

    /** Accuracy percentage (0..100). */
    fun calculateAccuracy(correct: Int, total: Int): Float {
        return if (total > 0) (correct.toFloat() / total.toFloat()) * 100 else 0f
    }
}
