package com.example.fastquest.viewmodel

import com.example.fastquest.data.model.request.AnswerRequest
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.data.model.response.QuestionOption
import com.example.fastquest.data.model.response.QuestionSet
import com.example.fastquest.data.model.response.Submission
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.repository.QuestionSetsRepository
import com.example.fastquest.data.repository.QuestionsRepository
import com.example.fastquest.data.repository.SubmissionsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionViewModelTest {

    private val questionsRepository = mockk<QuestionsRepository>()
    private val submissionsRepository = mockk<SubmissionsRepository>()
    private val questionSetsRepository = mockk<QuestionSetsRepository>()

    private fun question(id: Int, correctOptionId: Int) = Question(
        id = id,
        statement = "Enunciado $id",
        questionOptions = listOf(
            QuestionOption(id = correctOptionId, questionId = id, text = "Certa", isCorrect = true),
            QuestionOption(id = correctOptionId + 1, questionId = id, text = "Errada", isCorrect = false)
        )
    )

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `list mode sends every answer as one submission with option_id`() = runVmTest {
        val set = QuestionSet(id = 9, name = "Lista", questions = listOf(question(41, 17), question(42, 30)))
        coEvery { questionSetsRepository.getQuestionSet(9, true) } returns NetworkResult.Success(set)
        coEvery { questionsRepository.getQuestion(41) } returns NetworkResult.Success(question(41, 17))
        coEvery { questionsRepository.getQuestion(42) } returns NetworkResult.Success(question(42, 30))
        val expected = listOf(AnswerRequest(41, 17), AnswerRequest(42, 31))
        coEvery { submissionsRepository.createSubmission(9, expected) } returns NetworkResult.Success(
            Submission(id = 1, questionSetId = 9, correctCount = 1, answersCount = 2)
        )

        val viewModel = QuestionViewModel(questionsRepository, submissionsRepository, questionSetsRepository)
        viewModel.start("41", 9)
        advanceUntilIdle()
        assertEquals(2, viewModel.questionState.value.totalQuestions)

        viewModel.selectOption("17")
        viewModel.nextQuestion()
        advanceUntilIdle()
        assertTrue(viewModel.questionState.value.isLastQuestion)
        viewModel.selectOption("31")

        // Answers survive navigation between questions
        viewModel.previousQuestion()
        advanceUntilIdle()
        assertEquals("17", viewModel.selectedOptionId.value)
        viewModel.nextQuestion()
        advanceUntilIdle()

        viewModel.finish()
        advanceUntilIdle()

        val state = viewModel.questionState.value
        assertTrue(state.answerSubmitted)
        assertEquals(1, state.submission?.correctCount)
        coVerify(exactly = 1) { submissionsRepository.createSubmission(9, expected) }
    }

    @Test
    fun `list mode refuses to finish without answers`() = runVmTest {
        val set = QuestionSet(id = 9, name = "Lista", questions = listOf(question(41, 17)))
        coEvery { questionSetsRepository.getQuestionSet(9, true) } returns NetworkResult.Success(set)
        coEvery { questionsRepository.getQuestion(41) } returns NetworkResult.Success(question(41, 17))

        val viewModel = QuestionViewModel(questionsRepository, submissionsRepository, questionSetsRepository)
        viewModel.start("41", 9)
        advanceUntilIdle()
        viewModel.finish()
        advanceUntilIdle()

        assertFalse(viewModel.questionState.value.answerSubmitted)
        assertTrue(viewModel.questionState.value.submissionError != null)
        coVerify(exactly = 0) { submissionsRepository.createSubmission(any(), any()) }
    }

    @Test
    fun `standalone mode reveals the correction locally and can be retried`() = runVmTest {
        coEvery { questionsRepository.getQuestion(41) } returns NetworkResult.Success(question(41, 17))

        val viewModel = QuestionViewModel(questionsRepository, submissionsRepository, questionSetsRepository)
        viewModel.start("41", null)
        advanceUntilIdle()

        viewModel.selectOption("18")
        viewModel.confirmAnswer()
        assertTrue(viewModel.questionState.value.revealed)

        // Selection is locked while the correction is shown
        viewModel.selectOption("17")
        assertEquals("18", viewModel.selectedOptionId.value)

        viewModel.answerAgain()
        assertFalse(viewModel.questionState.value.revealed)
        assertNull(viewModel.selectedOptionId.value)
        coVerify(exactly = 0) { submissionsRepository.createSubmission(any(), any()) }
    }

    @Test
    fun `falls back to the options endpoint when the question comes without options`() = runVmTest {
        coEvery { questionsRepository.getQuestion(41) } returns
            NetworkResult.Success(Question(id = 41, statement = "Sem opções"))
        coEvery { questionsRepository.getQuestionOptions(41) } returns
            NetworkResult.Success(listOf(QuestionOption(id = 5, questionId = 41, text = "A", isCorrect = true)))

        val viewModel = QuestionViewModel(questionsRepository, submissionsRepository, questionSetsRepository)
        viewModel.start("41", null)
        advanceUntilIdle()

        assertEquals(1, viewModel.questionState.value.options.size)
    }
}
