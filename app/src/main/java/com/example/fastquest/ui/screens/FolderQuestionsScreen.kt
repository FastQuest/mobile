// "Perguntas na pasta" - Every question of a list with search and pagination
package com.example.fastquest.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fastquest.FastQuestApplication
import com.example.fastquest.ui.components.*
import com.example.fastquest.ui.theme.OrangeGradient
import com.example.fastquest.viewmodel.FolderQuestionsViewModel

@Composable
fun FolderQuestionsScreen(
    questionSetId: Int,
    onBackClick: () -> Unit,
    onQuestionClick: (questionId: Int) -> Unit
) {
    val container = (LocalContext.current.applicationContext as FastQuestApplication).container
    val viewModel: FolderQuestionsViewModel = viewModel(
        key = "folder-questions-$questionSetId",
        factory = container.viewModelFactory
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(questionSetId) { viewModel.load(questionSetId) }

    GradientBackground(gradientColors = OrangeGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Voltar",
                    onClick = onBackClick
                )
                SearchBar(
                    value = state.query,
                    onValueChange = viewModel::search,
                    placeholder = "Pesquise uma pergunta",
                    modifier = Modifier.weight(1f)
                )
            }

            when {
                state.isLoading -> LoadingState()
                state.error != null -> ErrorState(message = state.error!!, onRetry = { viewModel.load(questionSetId) })
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (state.pageItems.isEmpty()) {
                            item {
                                EmptyState(
                                    if (state.questions.isEmpty()) "Esta pasta ainda não tem perguntas."
                                    else "Nenhuma pergunta encontrada para \"${state.query}\"."
                                )
                            }
                        }
                        items(state.pageItems, key = { it.second.id }) { (position, question) ->
                            QuestionPreviewCard(
                                title = questionLabel(position),
                                statement = question.statement,
                                onClick = { onQuestionClick(question.id) }
                            )
                        }
                    }
                    PaginationBar(
                        currentPage = state.currentPage,
                        totalPages = state.totalPages,
                        onPageChange = viewModel::goToPage,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }
        }
    }
}
