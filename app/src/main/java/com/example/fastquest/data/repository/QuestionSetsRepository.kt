package com.example.fastquest.data.repository

import com.example.fastquest.data.model.request.CreateQuestionSetRequest
import com.example.fastquest.data.model.response.PaginatedResponse
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.model.response.QuestionSet
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.network.safeApiCall
import com.example.fastquest.data.network.service.QuestionSetsApiService

/**
 * Repository for question sets ("pastas"/"listas") operations
 */
class QuestionSetsRepository(
    private val apiService: QuestionSetsApiService
) {

    suspend fun getQuestionSets(
        page: Int = 1,
        perPage: Int = 10,
        orderBy: String = "created_at desc",
        searchTerm: String? = null,
        isPrivate: Boolean? = null,
        userId: Int? = null,
        includeRelations: Boolean = true
    ): NetworkResult<PaginatedResponse<QuestionSet>> = safeApiCall("carregar as pastas") {
        apiService.getQuestionSets(
            page = page,
            perPage = perPage,
            orderBy = orderBy,
            userId = userId,
            isPrivate = isPrivate,
            searchTerm = searchTerm?.takeIf { it.isNotBlank() },
            include = if (includeRelations) "user,questions" else "user"
        )
    }

    suspend fun getQuestionSet(
        id: Int,
        includeRelations: Boolean = true
    ): NetworkResult<QuestionSet> = safeApiCall(
        action = "carregar a pasta",
        messages = mapOf(404 to "Pasta não encontrada.")
    ) {
        apiService.getQuestionSet(id, if (includeRelations) "user,questions" else "user")
    }

    suspend fun getQuestionSetQuestions(id: Int): NetworkResult<List<Question>> =
        safeApiCall("carregar as perguntas da pasta") { apiService.getQuestionSetQuestions(id) }

    suspend fun createQuestionSet(
        name: String,
        type: String,
        description: String,
        isPrivate: Boolean,
        userId: Int,
        questionIds: List<Int>
    ): NetworkResult<QuestionSet> = safeApiCall("criar o questionário") {
        apiService.createQuestionSet(
            CreateQuestionSetRequest(
                name = name.trim(),
                type = type,
                description = description.trim(),
                isPrivate = isPrivate,
                userId = userId,
                questions = questionIds
            )
        )
    }
}
