// Question screen - Displays a question with timer, statement and multiple choice options.
// Standalone mode: CONFIRMAR shows the correction and RESPONDER NOVAMENTE resets it.
// List mode: pages through the list's questions and FINALIZAR sends the attempt.
package com.example.fastquest.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fastquest.FastQuestApplication
import com.example.fastquest.data.model.response.Submission
import com.example.fastquest.ui.components.*
import com.example.fastquest.ui.theme.*
import com.example.fastquest.viewmodel.QuestionViewModel
import kotlinx.coroutines.delay

/** UI model of an alternative: [id] is the backend option ID, [label] the letter shown. */
data class QuestionOption(
    val id: String,
    val text: String,
    val label: String = id,
    val isCorrect: Boolean = false
)

/** Visual state of an alternative after the answer is revealed. */
private enum class OptionFeedback { None, Correct, Wrong }

@Composable
fun QuestionScreen(
    questionId: String,
    questionSetId: Int? = null,
    onBackClick: () -> Unit = {},
    onInfoClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    menuActions: AppMenuActions? = null,
    onAnswerSubmitted: (Submission?) -> Unit = {}
) {
    val container = (LocalContext.current.applicationContext as FastQuestApplication).container
    val viewModel: QuestionViewModel = viewModel(
        key = "question-$questionId-$questionSetId",
        factory = container.viewModelFactory
    )

    val questionState by viewModel.questionState.collectAsStateWithLifecycle()
    val selectedOptionId by viewModel.selectedOptionId.collectAsStateWithLifecycle()
    val timerSeconds by viewModel.timerSeconds.collectAsStateWithLifecycle()
    val isTimerRunning by viewModel.isTimerRunning.collectAsStateWithLifecycle()

    var showInfo by remember { mutableStateOf(false) }
    var confirmFinish by remember { mutableStateOf(false) }

    LaunchedEffect(questionId, questionSetId) {
        viewModel.start(questionId, questionSetId)
    }

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1000)
            viewModel.incrementTimer()
        }
    }

    LaunchedEffect(questionState.answerSubmitted) {
        if (questionState.answerSubmitted) onAnswerSubmitted(questionState.submission)
    }

    val timerText = "%02d : %02d : %02d".format(timerSeconds / 3600, (timerSeconds % 3600) / 60, timerSeconds % 60)

    val displayOptions = questionState.options.mapIndexed { index, option ->
        QuestionOption(
            id = option.id.toString(),
            text = option.text,
            label = ('A' + index).toString(),
            isCorrect = option.isCorrect
        )
    }

    val title = when {
        questionState.isSetMode && questionState.totalQuestions > 0 ->
            questionLabel(questionState.currentIndex + 1)
        questionState.question != null -> "Questão #${questionState.question?.id}"
        else -> ""
    }

    GradientBackground(gradientColors = if (questionState.isSetMode) OrangeGradient else RedGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(onBackClick = onBackClick, title = title) {
                if (questionState.question != null) {
                    CircleIconButton(
                        icon = Icons.Default.Info,
                        contentDescription = "Informações",
                        onClick = { showInfo = true; onInfoClick() },
                        dark = false
                    )
                }
                if (menuActions != null) {
                    AppMenuButton(actions = menuActions)
                } else {
                    CircleIconButton(
                        icon = Icons.Default.Menu,
                        contentDescription = "Menu",
                        onClick = onMenuClick,
                        dark = false
                    )
                }
            }

            when {
                questionState.isLoading && questionState.question == null -> LoadingState()
                questionState.error != null && questionState.question == null ->
                    ErrorState(message = questionState.error!!, onRetry = { viewModel.retry() })
                questionState.question != null -> {
                    TimerBar(
                        timerText = timerText,
                        onStop = { viewModel.pauseTimer() },
                        onPlay = { viewModel.startTimer() },
                        onReset = { viewModel.resetTimer() }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            WhiteCard {
                                Text(
                                    text = questionState.question?.statement.orEmpty(),
                                    fontSize = 14.sp,
                                    color = TextDark,
                                    lineHeight = 20.sp
                                )
                            }

                            if (displayOptions.isEmpty()) {
                                EmptyState("Esta questão ainda não possui alternativas cadastradas.")
                            }

                            displayOptions.forEach { option ->
                                val feedback = when {
                                    !questionState.revealed -> OptionFeedback.None
                                    option.isCorrect -> OptionFeedback.Correct
                                    option.id == selectedOptionId -> OptionFeedback.Wrong
                                    else -> OptionFeedback.None
                                }
                                QuestionOptionItem(
                                    option = option,
                                    isSelected = selectedOptionId == option.id,
                                    feedback = feedback,
                                    onClick = { viewModel.selectOption(option.id) }
                                )
                            }

                            if (questionState.revealed) {
                                val correct = displayOptions.firstOrNull { it.id == selectedOptionId }?.isCorrect == true
                                Text(
                                    text = if (correct) "Você acertou!" else "Resposta incorreta. A alternativa correta está destacada em azul.",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            questionState.submissionError?.let { message ->
                                Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.9f)) {
                                    Text(
                                        text = message,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (questionState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = TextPrimary)
                        }
                    }

                    if (questionState.isSetMode) {
                        SetNavigationBar(
                            currentIndex = questionState.currentIndex,
                            total = questionState.totalQuestions,
                            isLast = questionState.isLastQuestion,
                            isSubmitting = questionState.isSubmitting,
                            onPage = { viewModel.goToQuestion(it) },
                            onPrevious = { viewModel.previousQuestion() },
                            onNext = { viewModel.nextQuestion() },
                            onFinish = {
                                if (questionState.unansweredCount > 0) confirmFinish = true else viewModel.finish()
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (questionState.revealed) {
                                BlackPillButton(
                                    text = "RESPONDER NOVAMENTE",
                                    onClick = { viewModel.answerAgain() },
                                    modifier = Modifier.widthIn(min = 220.dp)
                                )
                            } else {
                                BlackPillButton(
                                    text = "CONFIRMAR",
                                    onClick = { viewModel.confirmAnswer() },
                                    enabled = selectedOptionId != null,
                                    modifier = Modifier.widthIn(min = 150.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInfo) {
        questionState.question?.let { QuestionInfoDialog(question = it, onDismiss = { showInfo = false }) }
    }

    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finalizar lista?") },
            text = {
                Text(
                    "Você deixou ${questionState.unansweredCount} questão(ões) sem resposta. " +
                        "Elas não contarão na sua nota."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmFinish = false; viewModel.finish() }) { Text("FINALIZAR") }
            },
            dismissButton = {
                TextButton(onClick = { confirmFinish = false }) { Text("CONTINUAR RESPONDENDO") }
            }
        )
    }
}

@Composable
private fun TimerBar(
    timerText: String,
    onStop: () -> Unit,
    onPlay: () -> Unit,
    onReset: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(28.dp),
        color = TextFieldBackground,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = timerText, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            Row {
                IconButton(onClick = onStop, modifier = Modifier.size(32.dp)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(ButtonRed, RoundedCornerShape(2.dp))
                    )
                }
                IconButton(onClick = onPlay, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Iniciar cronômetro", tint = ButtonDarkBlue)
                }
                IconButton(onClick = onReset, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Zerar cronômetro", tint = CardOrange)
                }
            }
        }
    }
}

/** Bottom bar of list mode: pager over the questions and FINALIZAR on the last one. */
@Composable
private fun SetNavigationBar(
    currentIndex: Int,
    total: Int,
    isLast: Boolean,
    isSubmitting: Boolean,
    onPage: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit
) {
    if (isLast) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (total > 1) {
                SquareArrowButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Questão anterior",
                    onClick = onPrevious
                )
            } else {
                Spacer(Modifier.size(28.dp))
            }
            BlackPillButton(
                text = "FINALIZAR",
                onClick = onFinish,
                isLoading = isSubmitting,
                modifier = Modifier.widthIn(min = 150.dp)
            )
        }
    } else {
        PaginationBar(
            currentPage = currentIndex + 1,
            totalPages = total,
            onPageChange = { page ->
                when (page) {
                    currentIndex + 2 -> onNext()
                    currentIndex -> onPrevious()
                    else -> onPage(page - 1)
                }
            },
            modifier = Modifier.padding(bottom = 6.dp)
        )
    }
}

@Composable
fun QuestionOptionItem(
    option: QuestionOption,
    isSelected: Boolean,
    onClick: () -> Unit
) = QuestionOptionItem(option, isSelected, OptionFeedback.None, onClick)

@Composable
private fun QuestionOptionItem(
    option: QuestionOption,
    isSelected: Boolean,
    feedback: OptionFeedback,
    onClick: () -> Unit
) {
    val borderColor = when (feedback) {
        OptionFeedback.Correct -> AnswerCorrect
        OptionFeedback.Wrong -> AnswerWrong
        OptionFeedback.None -> if (isSelected) Color.Black else Color.Transparent
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .border(2.dp, borderColor, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = CardBackground,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (circleColor, contentColor) = when (feedback) {
                OptionFeedback.Correct -> AnswerCorrect to TextPrimary
                OptionFeedback.Wrong -> AnswerWrong to TextPrimary
                OptionFeedback.None -> if (isSelected) Color.Black to TextPrimary else Color.White to Color.Black
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(circleColor)
                    .border(1.dp, Color.Black, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                when (feedback) {
                    OptionFeedback.Correct -> Icon(Icons.Default.Check, contentDescription = "Correta", tint = contentColor)
                    OptionFeedback.Wrong -> Icon(Icons.Default.Close, contentDescription = "Incorreta", tint = contentColor)
                    OptionFeedback.None -> Text(
                        text = option.label,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }

            Text(
                text = option.text,
                fontSize = 13.sp,
                color = TextDark,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun QuestionScreenPreview() {
    FastQuestTheme {
        QuestionScreen(questionId = "preview-id")
    }
}
