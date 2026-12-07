package com.example.fastquest.data

import com.example.fastquest.data.model.request.AnswerRequest
import com.example.fastquest.data.model.request.CreateSubmissionRequest
import com.example.fastquest.data.model.response.DataEnvelope
import com.example.fastquest.data.model.response.OverallPerformance
import com.example.fastquest.data.model.response.PaginatedResponse
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.model.response.QuestionFilters
import com.example.fastquest.data.model.response.QuestionSet
import com.example.fastquest.data.model.response.SubjectPerformance
import com.example.fastquest.data.model.response.Submission
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parses payloads shaped exactly like the Go backend's responses
 * (internal/<domain>/dto.go) with the app's Moshi configuration.
 */
class BackendContractTest {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    private inline fun <reified T> paginated(json: String): PaginatedResponse<T> =
        moshi.adapter<PaginatedResponse<T>>(
            Types.newParameterizedType(PaginatedResponse::class.java, T::class.java)
        ).fromJson(json)!!

    @Test
    fun `parses paginated questions with last_page and source metadata`() {
        val json = """
            {"data":[{"id":7,"created_at":"2026-01-02T10:00:00Z","updated_at":"2026-01-02T10:00:00Z",
              "statement":"Qual?","subject":{"id":1,"name":"Penal"},
              "user":{"id":3,"name":"Ana","email":"ana@sempreceub.com"},
              "source":{"id":1,"name":"OAB","type":"exam","metadata":{"year":2024,"edition":41,"phase":1}}}],
             "pagination":{"total":31,"per_page":10,"current_page":2,"last_page":4}}
        """.trimIndent()

        val page = paginated<Question>(json)

        assertEquals(4, page.pagination.totalPages)
        assertEquals(2, page.pagination.currentPage)
        assertEquals(2024, page.items.first().source?.year)
        assertEquals("Penal", page.items.first().subject?.name)
    }

    @Test
    fun `parses an empty page where data is null`() {
        val page = paginated<QuestionSet>("""{"data":null,"pagination":{"total":0,"per_page":10,"current_page":1,"last_page":0}}""")
        assertTrue(page.items.isEmpty())
        assertEquals(1, page.pagination.totalPages)
    }

    @Test
    fun `parses submissions with correct and answers counts`() {
        val json = """
            {"id":5,"user_id":2,"question_set_id":9,"correct_count":3,"answers_count":4,
             "created_at":"2026-01-02T10:00:00Z","updated_at":"2026-01-02T10:00:00Z",
             "answers":[{"id":1,"submission_id":5,"question_id":41,"option_id":17,"is_correct":true,
               "created_at":"2026-01-02T10:00:00Z","updated_at":"2026-01-02T10:00:00Z"}]}
        """.trimIndent()
        val submission = moshi.adapter(Submission::class.java).fromJson(json)!!
        assertEquals(3, submission.correctCount)
        assertEquals(4, submission.answersCount)
        assertEquals(17, submission.answers!!.first().optionId)
    }

    @Test
    fun `serialises the submission request with option_id`() {
        val json = moshi.adapter(CreateSubmissionRequest::class.java)
            .toJson(CreateSubmissionRequest(9, listOf(AnswerRequest(41, 17))))
        assertEquals("""{"question_set_id":9,"answers":[{"question_id":41,"option_id":17}]}""", json)
    }

    @Test
    fun `parses performance envelopes including a null subject list`() {
        val overallType = Types.newParameterizedType(DataEnvelope::class.java, OverallPerformance::class.java)
        val overall = moshi.adapter<DataEnvelope<OverallPerformance>>(overallType)
            .fromJson("""{"data":{"total_answers":10,"total_correct":7,"percentual_correct":70.0}}""")!!
        assertEquals(3, overall.data!!.totalIncorrect)

        val listType = Types.newParameterizedType(
            DataEnvelope::class.java,
            Types.newParameterizedType(List::class.java, SubjectPerformance::class.java)
        )
        val adapter = moshi.adapter<DataEnvelope<List<SubjectPerformance>>>(listType)
        assertNull(adapter.fromJson("""{"data":null}""")!!.data)
        val subjects = adapter.fromJson(
            """{"data":[{"subject":{"id":1,"name":"Penal"},"total_answers":4,"total_correct":1,"percentual_correct":25.0}]}"""
        )!!.data!!
        assertEquals("Penal", subjects.first().subject.name)
    }

    @Test
    fun `parses filters with exam instances and null lists`() {
        val filters = moshi.adapter(QuestionFilters::class.java).fromJson(
            """{"subjects":[{"id":1,"name":"Penal"}],"sources":null,
               "source_exam_instances":[{"id":3,"source_id":1,"year":2024,"edition":41,"phase":1}],"years":[2024]}"""
        )!!
        assertTrue(filters.sourceList.isEmpty())
        assertEquals(2024, filters.examInstanceList.first().year)
    }
}
