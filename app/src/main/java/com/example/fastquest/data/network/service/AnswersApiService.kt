package com.example.fastquest.data.network.service

import com.example.fastquest.data.model.response.DataEnvelope
import com.example.fastquest.data.model.response.OverallPerformance
import com.example.fastquest.data.model.response.SubjectPerformance
import retrofit2.http.GET

/**
 * Retrofit API service for answers/performance endpoints.
 * All endpoints require authentication and wrap the payload in "data".
 */
interface AnswersApiService {

    /** Accuracy per subject, worst first. "data" is null when the user never answered. */
    @GET("answers/performance")
    suspend fun getPerformance(): DataEnvelope<List<SubjectPerformance>>

    /** Totals across every answer of the user. */
    @GET("answers/overall-performance")
    suspend fun getOverallPerformance(): DataEnvelope<OverallPerformance>
}
