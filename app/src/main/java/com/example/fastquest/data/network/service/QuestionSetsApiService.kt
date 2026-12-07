package com.example.fastquest.data.network.service

import com.example.fastquest.data.model.request.CreateQuestionSetRequest
import com.example.fastquest.data.model.response.PaginatedResponse
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.model.response.QuestionSet
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API service for question sets endpoints
 */
interface QuestionSetsApiService {

    /**
     * Paginated list of question sets.
     * orderBy accepts: "created_at desc", "created_at asc", "name asc", "name desc".
     * include accepts: "user", "questions".
     */
    @GET("question-sets")
    suspend fun getQuestionSets(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 10,
        @Query("orderBy") orderBy: String = "created_at desc",
        @Query("userId") userId: Int? = null,
        @Query("isPrivate") isPrivate: Boolean? = null,
        @Query("statement") searchTerm: String? = null,
        @Query("include") include: String? = null
    ): PaginatedResponse<QuestionSet>

    @GET("question-sets/{id}")
    suspend fun getQuestionSet(
        @Path("id") id: Int,
        @Query("include") include: String? = "user,questions"
    ): QuestionSet

    /** Questions of a set, in list order (without options/subject/source). */
    @GET("question-sets/{id}/questions")
    suspend fun getQuestionSetQuestions(
        @Path("id") id: Int
    ): List<Question>

    @POST("question-sets")
    suspend fun createQuestionSet(
        @Body request: CreateQuestionSetRequest
    ): QuestionSet
}
