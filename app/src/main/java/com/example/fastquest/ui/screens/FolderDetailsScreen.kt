// Folder details screen - List ("pasta") information, the user's last score and the actions
package com.example.fastquest.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fastquest.FastQuestApplication
import com.example.fastquest.ui.components.*
import com.example.fastquest.ui.theme.*
import com.example.fastquest.viewmodel.FolderDetailsViewModel

@Composable
fun FolderDetailsScreen(
    folderId: String,
    refreshKey: Int = 0,
    onBackClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    menuActions: AppMenuActions? = null,
    onViewQuestionsClick: () -> Unit = {},
    onViewResultsClick: () -> Unit = {},
    onRespondClick: (firstQuestionId: String) -> Unit = {}
) {
    val container = (LocalContext.current.applicationContext as FastQuestApplication).container
    val viewModel: FolderDetailsViewModel = viewModel(key = "folder-$folderId", factory = container.viewModelFactory)
    val state by viewModel.state.collectAsStateWithLifecycle()

    // refreshKey changes when the user comes back from answering the list
    LaunchedEffect(folderId, refreshKey) { viewModel.loadFolder(folderId) }

    val questionSet = state.questionSet
    val firstQuestion = questionSet?.questions?.firstOrNull()

    GradientBackground(gradientColors = OrangeGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(onBackClick = onBackClick, title = questionSet?.name ?: "") {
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
                state.isLoading || (questionSet == null && state.error == null) -> LoadingState()
                questionSet == null -> ErrorState(
                    message = state.error ?: "Lista não encontrada.",
                    onRetry = { viewModel.loadFolder(folderId) }
                )
                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val sample = state.sampleQuestion
                    val year = sample?.source?.year?.toString() ?: questionSet.createdAt.take(4).ifBlank { "—" }
                    val questionCount = questionSet.questions?.size ?: 0

                    WhiteCard {
                        InfoRow("Criador:", questionSet.user?.name ?: "Não informado")
                        InfoRow("Fonte:", sample?.source?.name ?: "Não informada")
                        InfoRow("Data:", year)
                        InfoRow("Disciplina:", sample?.subject?.name ?: "Não informada")
                        InfoRow("Tipo:", questionSet.type.ifBlank { "Lista" })
                        InfoRow("Número de questões:", "$questionCount ${if (questionCount == 1) "questão" else "questões"}")

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = questionSet.description.ifBlank { "Sem descrição disponível." },
                            fontSize = 13.sp,
                            color = Color.DarkGray,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        ColoredPillButton(
                            text = "VER QUESTÕES",
                            color = ButtonDarkBlue,
                            enabled = questionCount > 0,
                            onClick = onViewQuestionsClick,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }

                    ScoreCard(
                        correct = state.latestSubmission?.correctCount,
                        total = state.latestSubmission?.answersCount,
                        onViewResultsClick = onViewResultsClick
                    )

                    BlackPillButton(
                        text = if (state.latestSubmission != null) "RESPONDER NOVAMENTE" else "RESPONDER",
                        onClick = { firstQuestion?.let { onRespondClick(it.id.toString()) } },
                        enabled = firstQuestion != null,
                        modifier = Modifier.widthIn(min = 150.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/** "Você acertou: 45/80" card. Without attempts it invites the user to answer. */
@Composable
private fun ScoreCard(
    correct: Int?,
    total: Int?,
    onViewResultsClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardBackground,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Você acertou:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 3.dp
                ) {
                    Text(
                        text = if (correct != null && total != null) "$correct/$total" else "—",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .width(1.dp)
                    .height(90.dp)
                    .background(Color(0xFFDDDDDD))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (correct != null) {
                        "Este é o resultado da sua última tentativa. Explore os detalhes para entender seus acertos e pontos a melhorar."
                    } else {
                        "Você ainda não respondeu esta lista. Responda para acompanhar seu desempenho aqui."
                    },
                    fontSize = 12.sp,
                    color = Color.DarkGray,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(10.dp))
                ColoredPillButton(
                    text = "VER RESULTADOS",
                    color = ButtonRed,
                    onClick = onViewResultsClick,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
fun ColoredPillButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = TextPrimary),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        Text(text = text, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$label ") }
            append(value)
        },
        fontSize = 14.sp,
        color = TextDark
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun FolderDetailsScreenPreview() {
    FastQuestTheme {
        FolderDetailsScreen(folderId = "1")
    }
}
