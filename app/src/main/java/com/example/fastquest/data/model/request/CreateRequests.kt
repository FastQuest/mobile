package com.example.fastquest.data.model.request

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Option payload for POST /questions/{id}/question-options (backend: questionoption.CreateRequest)
 */
@JsonClass(generateAdapter = true)
data class QuestionOptionRequest(
    @Json(name = "text")
    val text: String,

    @Json(name = "is_correct")
    val isCorrect: Boolean
)

/**
 * Payload for POST /questions (backend: question.CreateRequest).
 * The backend does not persist question_options on this call, so options are
 * created afterwards through POST /questions/{id}/question-options.
 */
@JsonClass(generateAdapter = true)
data class CreateQuestionRequest(
    @Json(name = "statement")
    val statement: String,

    @Json(name = "subject_id")
    val subjectId: Int,

    @Json(name = "user_id")
    val userId: Int,

    @Json(name = "source_exam_instance_id")
    val sourceExamInstanceId: Int? = null
)

/**
 * Payload for POST /question-sets (backend: questionset.NewList)
 */
@JsonClass(generateAdapter = true)
data class CreateQuestionSetRequest(
    @Json(name = "name")
    val name: String,

    @Json(name = "type")
    val type: String,

    @Json(name = "description")
    val description: String,

    @Json(name = "is_private")
    val isPrivate: Boolean,

    @Json(name = "user_id")
    val userId: Int,

    @Json(name = "questions")
    val questions: List<Int>
)
