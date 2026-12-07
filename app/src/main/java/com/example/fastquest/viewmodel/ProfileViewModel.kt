package com.example.fastquest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.repository.AuthRepository
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.data.repository.SubmissionsRepository
import com.example.fastquest.ui.state.ProfileUiState
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Profile: account data (GET /users/me), a performance summary and the lists the user created.
 */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val questionSetsRepository: QuestionSetsRepository,
    private val submissionsRepository: SubmissionsRepository
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }

            when (val userResult = authRepository.getCurrentUser()) {
                is NetworkResult.Success -> {
                    val user = userResult.data
                    val overall = async { submissionsRepository.getOverallPerformance() }
                    val submissions = async { submissionsRepository.getSubmissions(page = 1, perPage = 1) }
                    val mySets = async {
                        questionSetsRepository.getQuestionSets(
                            page = 1,
                            perPage = 5,
                            userId = user.id,
                            includeRelations = false
                        )
                    }
                    val setsResult = mySets.await()
                    _state.value = ProfileUiState(
                        user = user,
                        overall = (overall.await() as? NetworkResult.Success)?.data,
                        totalSubmissions = (submissions.await() as? NetworkResult.Success)?.data?.pagination?.total ?: 0,
                        myQuestionSets = (setsResult as? NetworkResult.Success)?.data?.items.orEmpty(),
                        myQuestionSetsTotal = (setsResult as? NetworkResult.Success)?.data?.pagination?.total ?: 0
                    )
                }
                is NetworkResult.Error -> _state.update { it.copy(isLoading = false, error = userResult.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _state.update { it.copy(loggedOut = true) }
        }
    }
}
