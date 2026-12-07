package com.example.fastquest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.fastquest.data.repository.AuthRepository
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.data.repository.QuestionsRepository
import com.example.fastquest.data.repository.SubmissionsRepository

/**
 * Single factory for every ViewModel of the app, wired with the repositories
 * from the AppContainer.
 */
class AppViewModelFactory(
    private val authRepository: AuthRepository,
    private val questionSetsRepository: QuestionSetsRepository,
    private val questionsRepository: QuestionsRepository,
    private val submissionsRepository: SubmissionsRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(AuthViewModel::class.java) ->
            AuthViewModel(authRepository)
        modelClass.isAssignableFrom(HomeViewModel::class.java) ->
            HomeViewModel(questionSetsRepository, questionsRepository)
        modelClass.isAssignableFrom(QuestionViewModel::class.java) ->
            QuestionViewModel(questionsRepository, submissionsRepository, questionSetsRepository)
        modelClass.isAssignableFrom(FolderDetailsViewModel::class.java) ->
            FolderDetailsViewModel(questionSetsRepository, questionsRepository, submissionsRepository)
        modelClass.isAssignableFrom(FolderQuestionsViewModel::class.java) ->
            FolderQuestionsViewModel(questionSetsRepository)
        modelClass.isAssignableFrom(ResultsViewModel::class.java) ->
            ResultsViewModel(submissionsRepository, questionSetsRepository)
        modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
            ProfileViewModel(authRepository, questionSetsRepository, submissionsRepository)
        modelClass.isAssignableFrom(CreateQuestionViewModel::class.java) ->
            CreateQuestionViewModel(questionsRepository, authRepository)
        modelClass.isAssignableFrom(QuestionnaireViewModel::class.java) ->
            QuestionnaireViewModel(questionSetsRepository, questionsRepository, authRepository)
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    } as T
}
