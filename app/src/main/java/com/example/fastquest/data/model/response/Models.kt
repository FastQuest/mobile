package com.example.fastquest.data.model.response

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Response models mirroring the JSON produced by the FastQuest Go backend.
 * Field names follow the backend DTOs (internal/<domain>/dto.go).
 */

/** Generic envelope for endpoints that wrap their payload in "data" (users/me and the answers endpoints). */
@JsonClass(generateAdapter = true)
data class DataEnvelope<T>(
    @Json(name = "data")
    val data: T?
)

/**
 * User model
 */
@JsonClass(generateAdapter = true)
data class User(
    @Json(name = "id")
    val id: Int,

    @Json(name = "name")
    val name: String,

    @Json(name = "email")
    val email: String = ""
)

/**
 * Envelope for GET /users/me
 */
@JsonClass(generateAdapter = true)
data class UserResponse(
    @Json(name = "data")
    val data: User
)

/**
 * Subject model
 */
@JsonClass(generateAdapter = true)
data class Subject(
    @Json(name = "id")
    val id: Int,

    @Json(name = "name")
    val name: String
)

/** Exam-instance details the backend nests under source.metadata. */
@JsonClass(generateAdapter = true)
data class SourceMetadata(
    @Json(name = "year")
    val year: Int? = null,

    @Json(name = "edition")
    val edition: Int? = null,

    @Json(name = "phase")
    val phase: Int? = null
)

/**
 * Source model (backend: question.SourceResponse)
 */
@JsonClass(generateAdapter = true)
data class Source(
    @Json(name = "id")
    val id: Int,

    @Json(name = "name")
    val name: String,

    @Json(name = "type")
    val type: String? = null,

    @Json(name = "metadata")
    val metadata: SourceMetadata? = null
) {
    val year: Int? get() = metadata?.year?.takeIf { it > 0 }
}

/**
 * Question Option model
 */
@JsonClass(generateAdapter = true)
data class QuestionOption(
    @Json(name = "id")
    val id: Int,

    @Json(name = "question_id")
    val questionId: Int = 0,

    @Json(name = "text")
    val text: String,

    @Json(name = "is_correct")
    val isCorrect: Boolean = false
)

/**
 * Question model
 */
@JsonClass(generateAdapter = true)
data class Question(
    @Json(name = "id")
    val id: Int,

    @Json(name = "statement")
    val statement: String,

    @Json(name = "subject")
    val subject: Subject? = null,

    @Json(name = "source")
    val source: Source? = null,

    @Json(name = "question_options")
    val questionOptions: List<QuestionOption>? = null,

    @Json(name = "user")
    val user: User? = null,

    @Json(name = "created_at")
    val createdAt: String = "",

    @Json(name = "updated_at")
    val updatedAt: String = ""
)

/**
 * Response of POST /questions. The backend serialises this one with Go field names.
 */
@JsonClass(generateAdapter = true)
data class CreatedQuestion(
    @Json(name = "ID")
    val id: Int,

    @Json(name = "Statement")
    val statement: String = ""
)

/**
 * Response of POST /questions/{id}/question-options
 */
@JsonClass(generateAdapter = true)
data class CreatedQuestionOptions(
    @Json(name = "count")
    val count: Int = 0,

    @Json(name = "ids")
    val ids: List<Int> = emptyList()
)

/**
 * Question Set model
 */
@JsonClass(generateAdapter = true)
data class QuestionSet(
    @Json(name = "id")
    val id: Int,

    @Json(name = "name")
    val name: String,

    @Json(name = "description")
    val description: String = "",

    @Json(name = "type")
    val type: String = "",

    @Json(name = "is_private")
    val isPrivate: Boolean = false,

    @Json(name = "created_at")
    val createdAt: String = "",

    @Json(name = "user")
    val user: User? = null,

    @Json(name = "questions")
    val questions: List<Question>? = null
)

/**
 * A single selectable filter option (subject, source, etc.)
 */
@JsonClass(generateAdapter = true)
data class FilterItem(
    @Json(name = "id")
    val id: Int,

    @Json(name = "name")
    val name: String
)

/**
 * A concrete exam edition of a source (e.g. OAB 2024, 1st phase).
 * Questions are linked to these through source_exam_instance_id.
 */
@JsonClass(generateAdapter = true)
data class SourceExamInstance(
    @Json(name = "id")
    val id: Int,

    @Json(name = "source_id")
    val sourceId: Int,

    @Json(name = "year")
    val year: Int,

    @Json(name = "edition")
    val edition: Int = 0,

    @Json(name = "phase")
    val phase: Int = 0
)

/**
 * Available filter options for questions, returned by GET /questions/filters
 */
@JsonClass(generateAdapter = true)
data class QuestionFilters(
    @Json(name = "subjects")
    val subjects: List<FilterItem>? = emptyList(),

    @Json(name = "sources")
    val sources: List<FilterItem>? = emptyList(),

    @Json(name = "source_exam_instances")
    val sourceExamInstances: List<SourceExamInstance>? = emptyList(),

    @Json(name = "years")
    val years: List<Int>? = emptyList()
) {
    val subjectList: List<FilterItem> get() = subjects.orEmpty()
    val sourceList: List<FilterItem> get() = sources.orEmpty()
    val examInstanceList: List<SourceExamInstance> get() = sourceExamInstances.orEmpty()
    val yearList: List<Int> get() = years.orEmpty()
}

/**
 * Pagination metadata (backend: "pagination" object with last_page)
 */
@JsonClass(generateAdapter = true)
data class Pagination(
    @Json(name = "current_page")
    val currentPage: Int = 1,

    @Json(name = "per_page")
    val perPage: Int = 10,

    @Json(name = "total")
    val total: Int = 0,

    @Json(name = "last_page")
    val lastPage: Int = 1
) {
    val totalPages: Int get() = maxOf(1, lastPage)
}

/**
 * Paginated response wrapper
 */
@JsonClass(generateAdapter = true)
data class PaginatedResponse<T>(
    @Json(name = "data")
    val data: List<T>? = emptyList(),

    @Json(name = "pagination")
    val pagination: Pagination = Pagination()
) {
    val items: List<T> get() = data.orEmpty()
}

/**
 * An answer stored in a submission (backend: submission.AnswerResponse)
 */
@JsonClass(generateAdapter = true)
data class SubmissionAnswer(
    @Json(name = "id")
    val id: Int = 0,

    @Json(name = "submission_id")
    val submissionId: Int = 0,

    @Json(name = "question_id")
    val questionId: Int,

    @Json(name = "option_id")
    val optionId: Int,

    @Json(name = "is_correct")
    val isCorrect: Boolean = false
)

/**
 * Submission model (backend: submission.Response)
 */
@JsonClass(generateAdapter = true)
data class Submission(
    @Json(name = "id")
    val id: Int,

    @Json(name = "user_id")
    val userId: Int = 0,

    @Json(name = "question_set_id")
    val questionSetId: Int,

    @Json(name = "correct_count")
    val correctCount: Int = 0,

    @Json(name = "answers_count")
    val answersCount: Int = 0,

    @Json(name = "created_at")
    val createdAt: String = "",

    @Json(name = "answers")
    val answers: List<SubmissionAnswer>? = null
)

/**
 * Performance by subject (backend: answer.SubjectPerformanceResponse)
 */
@JsonClass(generateAdapter = true)
data class SubjectPerformance(
    @Json(name = "subject")
    val subject: Subject,

    @Json(name = "total_answers")
    val totalAnswers: Int = 0,

    @Json(name = "total_correct")
    val totalCorrect: Int = 0,

    /** Percentage in the 0..100 range. */
    @Json(name = "percentual_correct")
    val percentualCorrect: Double = 0.0
)

/**
 * Overall user performance (backend: answer.OverallPerformanceResponse)
 */
@JsonClass(generateAdapter = true)
data class OverallPerformance(
    @Json(name = "total_answers")
    val totalAnswers: Int = 0,

    @Json(name = "total_correct")
    val totalCorrect: Int = 0,

    /** Percentage in the 0..100 range. */
    @Json(name = "percentual_correct")
    val percentualCorrect: Double = 0.0
) {
    val totalIncorrect: Int get() = (totalAnswers - totalCorrect).coerceAtLeast(0)
}
