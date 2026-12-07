package com.example.fastquest.ui.state

import com.example.fastquest.data.model.response.*

/**
 * UI State for Authentication screens
 */
data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val error: String? = null
)

/** Where the splash screen should send the user. */
enum class StartDestination { Undecided, Login, Home }

/**
 * UI State for Home screen - Question Sets
 */
data class QuestionSetsUiState(
    val questionSets: List<QuestionSet> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val currentPage: Int = 1,
    val totalPages: Int = 1
)

/**
 * UI State for Home screen - Questions
 */
data class QuestionsUiState(
    val questions: List<Question> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val currentPage: Int = 1,
    val totalPages: Int = 1
)

/**
 * Selected filter values for the questions search (Home screen "Filtros" dialog)
 */
data class QuestionFilterSelection(
    val orderBy: String = "created_at desc",
    val subjectId: Int? = null,
    val subjectName: String? = null,
    val sourceId: Int? = null,
    val sourceName: String? = null,
    val year: Int? = null,
    val topics: List<String> = emptyList()
) {
    val isEmpty: Boolean
        get() = orderBy == "created_at desc" && subjectId == null && sourceId == null &&
            year == null && topics.isEmpty()
}

/**
 * UI State for available filter options fetched from GET /questions/filters
 */
data class QuestionFiltersUiState(
    val filters: QuestionFilters = QuestionFilters(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * UI State for Question screen (standalone question or a whole list)
 */
data class QuestionUiState(
    val question: Question? = null,
    val options: List<QuestionOption> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val submissionError: String? = null,
    val isSubmitting: Boolean = false,
    /** Standalone mode: the answer was confirmed and the correction is shown. */
    val revealed: Boolean = false,
    /** List mode: the list being answered. */
    val questionSetId: Int? = null,
    val questionSetName: String? = null,
    val questionIds: List<Int> = emptyList(),
    val currentIndex: Int = 0,
    /** List mode: chosen option per question ID. */
    val answers: Map<Int, Int> = emptyMap(),
    val answerSubmitted: Boolean = false,
    val submission: Submission? = null
) {
    val isSetMode: Boolean get() = questionSetId != null
    val totalQuestions: Int get() = questionIds.size
    val isLastQuestion: Boolean get() = isSetMode && currentIndex == questionIds.lastIndex
    val unansweredCount: Int get() = questionIds.count { it !in answers }
}

data class FolderDetailsUiState(
    val questionSet: QuestionSet? = null,
    /** First question with subject/source loaded, used for the list's metadata. */
    val sampleQuestion: Question? = null,
    /** Most recent attempt of the current user on this list. */
    val latestSubmission: Submission? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * UI State for the questions of a list ("Perguntas na pasta")
 */
data class FolderQuestionsUiState(
    val questionSetName: String = "",
    val questions: List<Question> = emptyList(),
    val query: String = "",
    val currentPage: Int = 1,
    val isLoading: Boolean = false,
    val error: String? = null
) {
    /** Questions matching the search, paired with their 1-based position in the list. */
    val filtered: List<Pair<Int, Question>>
        get() = questions.mapIndexed { index, question -> index + 1 to question }
            .filter { (_, question) -> query.isBlank() || question.statement.contains(query.trim(), ignoreCase = true) }

    val totalPages: Int get() = maxOf(1, (filtered.size + PAGE_SIZE - 1) / PAGE_SIZE)

    val pageItems: List<Pair<Int, Question>>
        get() = filtered.drop((currentPage - 1) * PAGE_SIZE).take(PAGE_SIZE)

    companion object {
        const val PAGE_SIZE = 4
    }
}

/**
 * UI State for Results/Performance screen
 */
data class PerformanceUiState(
    val overall: OverallPerformance? = null,
    val bySubject: List<SubjectPerformance> = emptyList(),
    val submissions: List<Submission> = emptyList(),
    val totalSubmissions: Int = 0,
    /** Set when the screen shows the attempts of a single list. */
    val questionSet: QuestionSet? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * UI State for the Profile screen
 */
data class ProfileUiState(
    val user: User? = null,
    val overall: OverallPerformance? = null,
    val myQuestionSets: List<QuestionSet> = emptyList(),
    val myQuestionSetsTotal: Int = 0,
    val totalSubmissions: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val loggedOut: Boolean = false
)

/** A list type the backend accepts in question_set.type. */
val QUESTION_SET_TYPES = listOf("Lista de Exercícios", "Simulado", "Revisão", "Prova", "Estudo")

/**
 * UI State for the questionnaire creation wizard
 */
data class QuestionnaireDraftUiState(
    val filters: QuestionFilters = QuestionFilters(),
    val name: String = "",
    val type: String = QUESTION_SET_TYPES.first(),
    val description: String = "",
    val isPrivate: Boolean = false,
    val sourceId: Int? = null,
    val year: Int? = null,
    val subjectId: Int? = null,
    val questions: List<Question> = emptyList(),
    val questionsPage: Int = 1,
    val infoError: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val createdQuestionSetId: Int? = null
) {
    val selectedIds: Set<Int> get() = questions.map { it.id }.toSet()
    val totalPages: Int get() = maxOf(1, (questions.size + PAGE_SIZE - 1) / PAGE_SIZE)
    val pageItems: List<Pair<Int, Question>>
        get() = questions.mapIndexed { index, question -> index + 1 to question }
            .drop((questionsPage - 1) * PAGE_SIZE).take(PAGE_SIZE)

    companion object {
        const val PAGE_SIZE = 4
    }
}

/** One editable alternative in the question creation form. */
data class OptionDraft(val key: Long, val text: String = "")

/**
 * UI State for the question creation wizard
 */
data class QuestionDraftUiState(
    val filters: QuestionFilters = QuestionFilters(),
    val filtersLoading: Boolean = false,
    val sourceId: Int? = null,
    val year: Int? = null,
    val subjectId: Int? = null,
    val statement: String = "",
    val options: List<OptionDraft> = emptyList(),
    val correctIndex: Int? = null,
    val infoError: String? = null,
    val contentError: String? = null,
    val isSubmitting: Boolean = false,
    /** Set once the question and its options were saved. */
    val createdQuestion: Question? = null
) {
    /** Years with an exam edition for the chosen source (all known years when no source is chosen). */
    val availableYears: List<Int>
        get() = if (sourceId == null) filters.yearList
        else filters.examInstanceList.filter { it.sourceId == sourceId }.map { it.year }.distinct().sortedDescending()

    /** Exam edition matching the chosen source and year, if any. */
    val sourceExamInstanceId: Int?
        get() = sourceId?.let { source ->
            filters.examInstanceList.firstOrNull { it.sourceId == source && (year == null || it.year == year) }?.id
        }
}
