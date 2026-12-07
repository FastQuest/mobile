package com.example.fastquest.data.network.service

import com.example.fastquest.data.model.request.CreateQuestionRequest
import com.example.fastquest.data.model.request.QuestionOptionRequest
import com.example.fastquest.data.model.response.CreatedQuestion
import com.example.fastquest.data.model.response.CreatedQuestionOptions
import com.example.fastquest.data.model.response.PaginatedResponse
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.model.response.QuestionFilters
import com.example.fastquest.data.model.response.QuestionOption
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API service for questions endpoints.
 * include accepts any of: "question-options", "user", "subject", "source".
 */
interface QuestionsApiService {

    @GET("questions")
    suspend fun getQuestions(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 10,
        @Query("orderBy") orderBy: String = "created_at desc",
        @Query("include") include: String? = null,
        @Query("statement") statement: String? = null,
        @Query("subject") subject: Int? = null,
        @Query("source") source: Int? = null,
        @Query("year") year: Int? = null,
        @Query("question_option") questionOption: String? = null
    ): PaginatedResponse<Question>

    @GET("questions/{id}")
    suspend fun getQuestion(
        @Path("id") id: Int,
        @Query("include") include: String? = null
    ): Question

    @GET("questions/{id}/question-options")
    suspend fun getQuestionOptions(
        @Path("id") questionId: Int
    ): List<QuestionOption>?

    @GET("questions/filters")
    suspend fun getQuestionFilters(): QuestionFilters

    @POST("questions")
    suspend fun createQuestion(
        @Body request: CreateQuestionRequest
    ): CreatedQuestion

    @POST("questions/{id}/question-options")
    suspend fun createQuestionOptions(
        @Path("id") questionId: Int,
        @Body options: List<QuestionOptionRequest>
    ): CreatedQuestionOptions
}
