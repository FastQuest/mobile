package com.example.fastquest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.data.repository.QuestionsRepository
import com.example.fastquest.data.repository.SubmissionsRepository
import com.example.fastquest.ui.state.FolderDetailsUiState
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads a list ("pasta"), metadata from its first question and the user's
 * latest attempt on it (shown as "Você acertou: X/Y").
 */
class FolderDetailsViewModel(
    private val questionSetsRepository: QuestionSetsRepository,
    private val questionsRepository: QuestionsRepository,
    private val submissionsRepository: SubmissionsRepository
) : ViewModel() {
    private val _state = MutableStateFlow(FolderDetailsUiState())
    val state: StateFlow<FolderDetailsUiState> = _state.asStateFlow()

    fun loadFolder(folderId: String) {
        val id = folderId.toIntOrNull()
        if (id == null) {
            _state.value = FolderDetailsUiState(error = "Identificador de lista inválido.")
            return
        }

        viewModelScope.launch {
            // Keep showing the current content while refreshing (e.g. after finishing the list)
            _state.value = _state.value.copy(isLoading = _state.value.questionSet == null, error = null)
            val latestDeferred = async { submissionsRepository.getLatestSubmission(id) }

            when (val result = questionSetsRepository.getQuestionSet(id, includeRelations = true)) {
                is NetworkResult.Success -> {
                    val questionSet = result.data
                    // The list endpoint returns bare questions; fetch the first one with subject/source
                    val sample = questionSet.questions?.firstOrNull()?.let { first ->
                        (questionsRepository.getQuestion(first.id) as? NetworkResult.Success)?.data
                    }
                    val latest = (latestDeferred.await() as? NetworkResult.Success)?.data
                    _state.value = FolderDetailsUiState(
                        questionSet = questionSet,
                        sampleQuestion = sample,
                        latestSubmission = latest
                    )
                }
                is NetworkResult.Error -> {
                    latestDeferred.cancel()
                    _state.value = FolderDetailsUiState(error = result.message)
                }
                is NetworkResult.Loading -> Unit
            }
        }
    }
}
