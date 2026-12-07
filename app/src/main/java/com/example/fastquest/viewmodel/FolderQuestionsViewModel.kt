package com.example.fastquest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.ui.state.FolderQuestionsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * "Perguntas na pasta": every question of a list, searchable and paginated on the device
 * (GET /question-sets/{id} already returns all of them in order).
 */
class FolderQuestionsViewModel(
    private val questionSetsRepository: QuestionSetsRepository
) : ViewModel() {
    private val _state = MutableStateFlow(FolderQuestionsUiState())
    val state: StateFlow<FolderQuestionsUiState> = _state.asStateFlow()

    fun load(questionSetId: Int) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = questionSetsRepository.getQuestionSet(questionSetId, includeRelations = true)) {
                is NetworkResult.Success -> _state.update {
                    it.copy(
                        questionSetName = result.data.name,
                        questions = result.data.questions.orEmpty(),
                        isLoading = false
                    )
                }
                is NetworkResult.Error -> _state.update { it.copy(isLoading = false, error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun search(query: String) {
        _state.update { it.copy(query = query, currentPage = 1) }
    }

    fun goToPage(page: Int) {
        _state.update { it.copy(currentPage = page.coerceIn(1, it.totalPages)) }
    }
}
