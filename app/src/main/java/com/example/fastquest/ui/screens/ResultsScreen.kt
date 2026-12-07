// Results screen - Performance charts built from /answers/* and /submissions
package com.example.fastquest.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fastquest.FastQuestApplication
import com.example.fastquest.data.model.response.Submission
import com.example.fastquest.ui.components.*
import com.example.fastquest.ui.theme.*
import com.example.fastquest.viewmodel.ResultsViewModel

private val ChartPalette = listOf(CardYellow, Color(0xFFB4573A), Color(0xFF1F3D6A), CardRed, Color(0xFF2F4F7F))

@Composable
fun ResultsScreen(
    questionSetId: Int? = null,
    onBackClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    menuActions: AppMenuActions? = null
) {
    val container = (LocalContext.current.applicationContext as FastQuestApplication).container
    val viewModel: ResultsViewModel = viewModel(
        key = "results-$questionSetId",
        factory = container.viewModelFactory
    )
    val state by viewModel.performanceState.collectAsStateWithLifecycle()

    LaunchedEffect(questionSetId) { viewModel.loadPerformance(questionSetId) }

    GradientBackground(gradientColors = BlueGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Voltar",
                    onClick = onBackClick
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    FastQuestHeaderLogo(width = 150.dp)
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

            Text(
                text = "SEUS RESULTADOS",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                letterSpacing = 1.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                text = state.questionSet?.let { "Tentativas em: ${it.name}" } ?: "Tudo sobre o seu desempenho",
                fontSize = 14.sp,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 24.dp, vertical = 6.dp)
            )

            when {
                state.isLoading -> LoadingState()
                state.error != null -> ErrorState(message = state.error!!, onRetry = { viewModel.refresh() })
                else -> {
                    val overall = state.overall
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (overall == null || overall.totalAnswers == 0) {
                            WhiteCard {
                                Text("Nenhuma resposta registrada ainda", fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Responda e finalize uma pasta para ver seus gráficos de desempenho aqui.",
                                    fontSize = 13.sp,
                                    color = Color.DarkGray
                                )
                            }
                        }

                        AttemptsCard(submissions = state.submissions)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SubjectsCard(
                                subjects = state.bySubject.map { it.subject.name to it.percentualCorrect.toFloat() },
                                modifier = Modifier
                                    .weight(1.7f)
                                    .fillMaxHeight()
                            )
                            AccuracyCard(
                                percent = overall?.percentualCorrect?.toFloat() ?: 0f,
                                attempts = state.totalSubmissions,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        CorrectnessPieCard(
                            correct = overall?.totalCorrect ?: 0,
                            incorrect = overall?.totalIncorrect ?: 0
                        )

                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

/** Score (%) of the latest attempts, oldest on the left. */
@Composable
private fun AttemptsCard(submissions: List<Submission>) {
    WhiteCard {
        Text("Últimas tentativas", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Text("Percentual de acertos por tentativa", fontSize = 12.sp, color = Color.Gray)
        Spacer(Modifier.height(12.dp))
        val values = submissions.reversed().map { submission ->
            if (submission.answersCount > 0) submission.correctCount * 100f / submission.answersCount else 0f
        }
        if (values.isEmpty()) {
            Text("Sem tentativas registradas.", fontSize = 13.sp, color = Color.DarkGray)
        } else {
            BarChart(
                values = values,
                labels = values.indices.map { "${it + 1}ª" },
                height = 130.dp
            )
        }
    }
}

@Composable
private fun SubjectsCard(subjects: List<Pair<String, Float>>, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(24.dp), color = CardBackground, shadowElevation = 4.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Por disciplina", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(10.dp))
            if (subjects.isEmpty()) {
                Text("Sem dados ainda.", fontSize = 12.sp, color = Color.DarkGray)
            } else {
                val top = subjects.take(5)
                BarChart(values = top.map { it.second }, labels = top.map { it.first }, height = 110.dp)
            }
        }
    }
}

@Composable
private fun AccuracyCard(percent: Float, attempts: Int, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(24.dp), color = CardBackground, shadowElevation = 4.dp) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Taxa de acerto", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("%.0f%%".format(percent), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = ButtonDarkBlue)
            Spacer(Modifier.height(12.dp))
            Text("$attempts", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CardOrange)
            Text(if (attempts == 1) "tentativa" else "tentativas", fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
private fun CorrectnessPieCard(correct: Int, incorrect: Int) {
    WhiteCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val total = correct + incorrect
            Canvas(modifier = Modifier.size(110.dp)) {
                if (total == 0) {
                    drawCircle(color = Color(0xFFE0E0E0))
                } else {
                    val correctSweep = 360f * correct / total
                    drawArc(color = Color(0xFFC0614A), startAngle = -90f, sweepAngle = correctSweep, useCenter = true)
                    drawArc(
                        color = Color(0xFF8E3245),
                        startAngle = -90f + correctSweep,
                        sweepAngle = 360f - correctSweep,
                        useCenter = true
                    )
                }
            }
            Spacer(Modifier.width(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Respostas", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                LegendItem(color = Color(0xFFC0614A), label = "Corretas", value = correct)
                LegendItem(color = Color(0xFF8E3245), label = "Incorretas", value = incorrect)
                Text("Total: $total", fontSize = 13.sp, color = Color.DarkGray)
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, value: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(12.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text("$label: $value", fontSize = 13.sp, color = TextDark)
    }
}

/** Rounded vertical bars for values in the 0..100 range, with labels below. */
@Composable
private fun BarChart(values: List<Float>, labels: List<String>, height: Dp) {
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val count = values.size
            if (count == 0) return@Canvas
            val slot = size.width / count
            val barWidth = (slot * 0.6f).coerceAtMost(48.dp.toPx())
            values.forEachIndexed { index, value ->
                val barHeight = (size.height * (value.coerceIn(0f, 100f) / 100f)).coerceAtLeast(4.dp.toPx())
                val left = slot * index + (slot - barWidth) / 2
                drawRoundRect(
                    color = ChartPalette[index % ChartPalette.size],
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, label ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "%.0f%%".format(values[index]),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        label,
                        fontSize = 9.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ButtonDarkBlue)
        Text(text = label, fontSize = 12.sp, color = Color.Gray)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ResultsScreenPreview() {
    FastQuestTheme {
        ResultsScreen()
    }
}
