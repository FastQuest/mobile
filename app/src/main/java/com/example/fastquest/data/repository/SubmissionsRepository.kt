package com.example.fastquest.data.repository

import com.example.fastquest.data.model.request.AnswerRequest
import com.example.fastquest.data.model.request.CreateSubmissionRequest
import com.example.fastquest.data.model.response.OverallPerformance
import com.example.fastquest.data.model.response.PaginatedResponse
import com.example.fastquest.data.model.response.SubjectPerformance
import com.example.fastquest.data.model.response.Submission
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.network.safeApiCall
import com.example.fastquest.data.network.service.AnswersApiService
import com.example.fastquest.data.network.service.SubmissionsApiService

/**
 * Repository for submissions and performance operations
 */
class SubmissionsRepository(
    private val submissionsApiService: SubmissionsApiService,
    private val answersApiService: AnswersApiService
) {

    suspend fun getSubmissions(
        questionSetId: Int? = null,
        page: Int = 1,
        perPage: Int = 10
    ): NetworkResult<PaginatedResponse<Submission>> = safeApiCall("carregar suas tentativas") {
        submissionsApiService.getSubmissions(questionSetId, page, perPage)
    }

    /** Most recent attempt of the current user on a list, or null when there is none. */
    suspend fun getLatestSubmission(questionSetId: Int): NetworkResult<Submission?> =
        when (val result = getSubmissions(questionSetId = questionSetId, page = 1, perPage = 1)) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.items.firstOrNull())
            is NetworkResult.Error -> NetworkResult.Error(result.message, result.code)
            is NetworkResult.Loading -> NetworkResult.Loading()
        }

    suspend fun getSubmission(id: Int): NetworkResult<Submission> = safeApiCall(
        action = "carregar a tentativa",
        messages = mapOf(404 to "Tentativa não encontrada.")
    ) { submissionsApiService.getSubmission(id, "answers") }

    suspend fun createSubmission(
        questionSetId: Int,
        answers: List<AnswerRequest>
    ): NetworkResult<Submission> = safeApiCall(
        action = "enviar suas respostas",
        messages = mapOf(404 to "Pasta não encontrada.")
    ) {
        submissionsApiService.createSubmission(CreateSubmissionRequest(questionSetId, answers))
    }

    suspend fun getPerformance(): NetworkResult<List<SubjectPerformance>> =
        safeApiCall("carregar seu desempenho") { answersApiService.getPerformance().data.orEmpty() }

    suspend fun getOverallPerformance(): NetworkResult<OverallPerformance> =
        safeApiCall("carregar seu desempenho") {
            answersApiService.getOverallPerformance().data ?: OverallPerformance()
        }
}
