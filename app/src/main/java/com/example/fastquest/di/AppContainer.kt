package com.example.fastquest.di

import android.content.Context
import com.example.fastquest.data.network.ApiClient
import com.example.fastquest.data.repository.AuthRepository
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.data.repository.QuestionsRepository
import com.example.fastquest.data.repository.SubmissionsRepository
import com.example.fastquest.viewmodel.AppViewModelFactory

class AppContainer(context: Context) {
    private val apiClient = ApiClient(context.applicationContext)

    val tokenManager = apiClient.tokenManager
    val authRepository = AuthRepository(apiClient.authService, apiClient.tokenManager)
    val questionSetsRepository = QuestionSetsRepository(apiClient.questionSetsService)
    val questionsRepository = QuestionsRepository(apiClient.questionsService)
    val submissionsRepository = SubmissionsRepository(
        apiClient.submissionsService,
        apiClient.answersService
    )

    val viewModelFactory = AppViewModelFactory(
        authRepository = authRepository,
        questionSetsRepository = questionSetsRepository,
        questionsRepository = questionsRepository,
        submissionsRepository = submissionsRepository
    )

    // Names kept for the existing screens
    val authViewModelFactory get() = viewModelFactory
    val homeViewModelFactory get() = viewModelFactory
    val questionViewModelFactory get() = viewModelFactory
    val resultsViewModelFactory get() = viewModelFactory
    val folderDetailsViewModelFactory get() = viewModelFactory
}
