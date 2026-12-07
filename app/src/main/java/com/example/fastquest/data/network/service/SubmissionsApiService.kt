package com.example.fastquest.data.network.service

import com.example.fastquest.data.model.request.CreateSubmissionRequest
import com.example.fastquest.data.model.response.PaginatedResponse
import com.example.fastquest.data.model.response.Submission
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API service for submissions endpoints.
 * All endpoints require authentication; results are scoped to the token's user.
 */
interface SubmissionsApiService {

    /** Submissions of the current user, newest first. */
    @GET("submissions")
    suspend fun getSubmissions(
        @Query("question_set_id") questionSetId: Int? = null,
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 10
    ): PaginatedResponse<Submission>

    /** include accepts "user" and/or "answers". */
    @GET("submissions/{id}")
    suspend fun getSubmission(
        @Path("id") id: Int,
        @Query("include") include: String? = "answers"
    ): Submission

    @POST("submissions")
    suspend fun createSubmission(
        @Body request: CreateSubmissionRequest
    ): Submission
}
