package com.example.fastquest.data.model.request

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * A single answer sent in POST /submissions (backend: submission.AnswerRequest)
 */
@JsonClass(generateAdapter = true)
data class AnswerRequest(
    @Json(name = "question_id")
    val questionId: Int,

    @Json(name = "option_id")
    val optionId: Int
)

/**
 * Request model for creating a new submission.
 * The user is taken from the bearer token, so it is not sent here.
 */
@JsonClass(generateAdapter = true)
data class CreateSubmissionRequest(
    @Json(name = "question_set_id")
    val questionSetId: Int,

    @Json(name = "answers")
    val answers: List<AnswerRequest>
)
