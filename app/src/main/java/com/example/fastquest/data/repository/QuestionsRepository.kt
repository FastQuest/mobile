package com.example.fastquest.data.repository

import com.example.fastquest.data.model.request.CreateQuestionRequest
import com.example.fastquest.data.model.request.QuestionOptionRequest
import com.example.fastquest.data.model.response.PaginatedResponse
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.model.response.QuestionFilters
import com.example.fastquest.data.model.response.QuestionOption
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.network.safeApiCall
import com.example.fastquest.data.network.service.QuestionsApiService

/**
 * Repository for questions operations
 */
class QuestionsRepository(
    private val apiService: QuestionsApiService
) {

    suspend fun getQuestions(
        page: Int = 1,
        perPage: Int = 10,
        orderBy: String = "created_at desc",
        searchTerm: String? = null,
        subjectId: Int? = null,
        sourceId: Int? = null,
        year: Int? = null
    ): NetworkResult<PaginatedResponse<Question>> = safeApiCall("carregar as perguntas") {
        apiService.getQuestions(
            page = page,
            perPage = perPage,
            orderBy = orderBy,
            include = LIST_INCLUDE,
            statement = searchTerm?.takeIf { it.isNotBlank() },
            subject = subjectId,
            source = sourceId,
            year = year
        )
    }

    /** Loads a question with its options, author, subject and source in a single call. */
    suspend fun getQuestion(id: Int): NetworkResult<Question> = safeApiCall(
        action = "carregar a questão",
        messages = mapOf(404 to "Questão não encontrada.")
    ) { apiService.getQuestion(id, DETAIL_INCLUDE) }

    suspend fun getQuestionOptions(questionId: Int): NetworkResult<List<QuestionOption>> =
        safeApiCall("carregar as alternativas") { apiService.getQuestionOptions(questionId).orEmpty() }

    suspend fun getQuestionFilters(): NetworkResult<QuestionFilters> =
        safeApiCall("carregar os filtros") { apiService.getQuestionFilters() }

    /**
     * Creates a question and its options. The backend needs two calls: the
     * question first, then its options. Returns the new question ID.
     */
    suspend fun createQuestion(
        statement: String,
        subjectId: Int,
        userId: Int,
        sourceExamInstanceId: Int?,
        options: List<QuestionOptionRequest>
    ): NetworkResult<Int> {
        val created = safeApiCall(
            action = "criar a pergunta",
            messages = mapOf(400 to "Preencha o enunciado da pergunta.")
        ) {
            apiService.createQuestion(
                CreateQuestionRequest(
                    statement = statement.trim(),
                    subjectId = subjectId,
                    userId = userId,
                    sourceExamInstanceId = sourceExamInstanceId
                )
            )
        }
        val questionId = when (created) {
            is NetworkResult.Success -> created.data.id
            is NetworkResult.Error -> return NetworkResult.Error(created.message, created.code)
            is NetworkResult.Loading -> return NetworkResult.Loading()
        }

        return when (val optionsResult = safeApiCall("salvar as alternativas") {
            apiService.createQuestionOptions(questionId, options)
        }) {
            is NetworkResult.Success -> NetworkResult.Success(questionId)
            is NetworkResult.Error -> NetworkResult.Error(
                "A pergunta foi criada, mas as alternativas não foram salvas: ${optionsResult.message}",
                optionsResult.code
            )
            is NetworkResult.Loading -> NetworkResult.Loading()
        }
    }

    private companion object {
        const val LIST_INCLUDE = "user,subject,source"
        const val DETAIL_INCLUDE = "question-options,user,subject,source"
    }
}
