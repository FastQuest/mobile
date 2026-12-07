// Creation flows:
//  - Questionnaire: info ("Criando questionário") -> questions ("Perguntas na pasta") ->
//    add from the bank ("Adicionando pergunta existente") or create a new question.
//  - Question: info ("Criando pergunta") -> statement and alternatives.
package com.example.fastquest.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fastquest.FastQuestApplication
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.ui.components.*
import com.example.fastquest.ui.state.QUESTION_SET_TYPES
import com.example.fastquest.ui.theme.*
import com.example.fastquest.viewmodel.CreateQuestionViewModel
import com.example.fastquest.viewmodel.HomeViewModel
import com.example.fastquest.viewmodel.QuestionnaireViewModel
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/** Logo, title and explanation shown at the top of the creation forms. */
@Composable
private fun CreationHeader(title: String, subtitle: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        FastQuestHeaderLogo()
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 14.sp,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
    }
}

/** White multi-line field with rounded corners (descriptions, statements). */
@Composable
private fun MultilineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minHeight: Int = 150
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Color.Gray, fontSize = 15.sp) },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight.dp)
            .shadow(4.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = whiteFieldColors(),
        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = TextDark)
    )
}

@Composable
private fun whiteFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedBorderColor = Color.Transparent,
    unfocusedBorderColor = Color.Transparent,
    focusedTextColor = Color.Black,
    unfocusedTextColor = Color.Black,
    cursorColor = Color.Black
)

/** Dropdown with an empty first entry so the choice can be cleared. */
@Composable
private fun <T> ClearableDropdown(
    placeholder: String,
    items: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T?) -> Unit
) {
    val noneLabel = "— Nenhuma —"
    FilterDropdown(
        placeholder = placeholder,
        selectedLabel = selected?.let { "$placeholder: ${label(it)}" },
        options = if (items.isEmpty()) emptyList() else listOf(noneLabel) + items.map(label),
        onOptionSelected = { chosen ->
            onSelect(if (chosen == noneLabel) null else items.firstOrNull { label(it) == chosen })
        }
    )
}

@Composable
private fun FormError(message: String?) {
    if (message == null) return
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.92f), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            fontSize = 13.sp,
            modifier = Modifier.padding(12.dp)
        )
    }
}

/** Bottom-right "next" arrow of the wizards. */
@Composable
private fun NextArrow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), contentAlignment = Alignment.CenterEnd) {
        SquareArrowButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Avançar",
            onClick = onClick,
            modifier = Modifier.size(34.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Questionnaire flow
// ---------------------------------------------------------------------------

/** Step 1 - "CRIANDO QUESTIONÁRIO": list information. */
@Composable
fun QuestionnaireInfoScreen(
    viewModel: QuestionnaireViewModel,
    menuActions: AppMenuActions,
    onBackClick: () -> Unit,
    onNext: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filters = state.filters

    GradientBackground(gradientColors = RedGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(onBackClick = onBackClick) { AppMenuButton(actions = menuActions) }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CreationHeader(
                    title = "CRIANDO QUESTIONÁRIO",
                    subtitle = "Primeiramente, adicione aqui as informações relacionadas à pasta que deseja cadastrar. " +
                        "Em seguida, clique no ícone de lupa para buscar uma pergunta no banco de questões ou no símbolo de \"+\" para criar uma nova."
                )
                RoundedTextField(value = state.name, onValueChange = viewModel::updateName, placeholder = "Nome da lista")
                FilterDropdown(
                    placeholder = "Tipo",
                    selectedLabel = "Tipo: ${state.type}",
                    options = QUESTION_SET_TYPES,
                    onOptionSelected = viewModel::updateType
                )
                ClearableDropdown(
                    placeholder = "Fonte",
                    items = filters.sourceList,
                    selected = filters.sourceList.firstOrNull { it.id == state.sourceId },
                    label = { it.name },
                    onSelect = { viewModel.selectSource(it?.id) }
                )
                ClearableDropdown(
                    placeholder = "Data",
                    items = filters.yearList,
                    selected = state.year,
                    label = { it.toString() },
                    onSelect = viewModel::selectYear
                )
                ClearableDropdown(
                    placeholder = "Disciplina",
                    items = filters.subjectList,
                    selected = filters.subjectList.firstOrNull { it.id == state.subjectId },
                    label = { it.name },
                    onSelect = { viewModel.selectSubject(it?.id) }
                )
                MultilineField(
                    value = state.description,
                    onValueChange = viewModel::updateDescription,
                    placeholder = "Descrição da lista..."
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = state.isPrivate,
                        onCheckedChange = viewModel::updatePrivate,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = Color.Black,
                            uncheckedThumbColor = Color.Gray,
                            uncheckedTrackColor = Color.LightGray
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (state.isPrivate) "Lista privada" else "Lista pública",
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                }
            }
            Column(Modifier.padding(horizontal = 32.dp)) { FormError(state.infoError) }
            NextArrow(onClick = { if (viewModel.validateInfo()) onNext() })
        }
    }
}

/** Step 2 - questions of the new list, with search (bank) and "+" (new question). */
@Composable
fun QuestionnaireQuestionsScreen(
    viewModel: QuestionnaireViewModel,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAddNewClick: () -> Unit,
    onCreated: (questionSetId: Int) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.createdQuestionSetId) {
        state.createdQuestionSetId?.let(onCreated)
    }

    GradientBackground(gradientColors = RedGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(onBackClick = onBackClick) {
                CircleIconButton(icon = Icons.Default.Search, contentDescription = "Buscar pergunta no banco", onClick = onSearchClick)
                CircleIconButton(icon = Icons.Default.Add, contentDescription = "Criar nova pergunta", onClick = onAddNewClick)
            }

            Text(
                text = state.name,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (state.questions.isEmpty()) {
                    item {
                        EmptyState(
                            "Nenhuma pergunta adicionada.\nToque na lupa para buscar no banco de questões " +
                                "ou em \"+\" para criar uma nova."
                        )
                    }
                }
                items(state.pageItems, key = { it.second.id }) { (position, question) ->
                    QuestionPreviewCard(
                        title = questionLabel(position),
                        statement = question.statement,
                        trailing = {
                            IconButton(onClick = { viewModel.removeQuestion(question.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Remover pergunta", tint = Color.DarkGray)
                            }
                        }
                    )
                }
            }

            PaginationBar(
                currentPage = state.questionsPage,
                totalPages = state.totalPages,
                onPageChange = viewModel::goToPage
            )
            Column(Modifier.padding(horizontal = 20.dp)) { FormError(state.submitError) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                BlackPillButton(
                    text = "CONCLUIR",
                    onClick = viewModel::submit,
                    isLoading = state.isSubmitting,
                    modifier = Modifier.widthIn(min = 150.dp)
                )
            }
        }
    }
}

/** "Adicionando pergunta existente": question bank search with add/remove toggles. */
@Composable
fun AddExistingQuestionScreen(
    questionnaireViewModel: QuestionnaireViewModel,
    onBackClick: () -> Unit
) {
    val container = (LocalContext.current.applicationContext as FastQuestApplication).container
    val searchViewModel: HomeViewModel = viewModel(key = "add-existing-question", factory = container.viewModelFactory)
    val draft by questionnaireViewModel.state.collectAsStateWithLifecycle()
    val questionsState by searchViewModel.questionsState.collectAsStateWithLifecycle()
    val filtersState by searchViewModel.questionFiltersState.collectAsStateWithLifecycle()
    val selection by searchViewModel.selectedFilters.collectAsStateWithLifecycle()

    var searchText by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }

    // Start with the filters chosen for the questionnaire
    LaunchedEffect(Unit) {
        searchViewModel.loadQuestionFilters()
        val filters = draft.filters
        searchViewModel.applyFilters(
            selection.copy(
                sourceId = draft.sourceId,
                sourceName = filters.sourceList.firstOrNull { it.id == draft.sourceId }?.name,
                year = draft.year,
                subjectId = draft.subjectId,
                subjectName = filters.subjectList.firstOrNull { it.id == draft.subjectId }?.name
            )
        )
    }

    var firstRun by remember { mutableStateOf(true) }
    LaunchedEffect(searchText) {
        if (firstRun) {
            firstRun = false
            return@LaunchedEffect
        }
        delay(400)
        searchViewModel.searchQuestions(searchText)
    }

    GradientBackground(gradientColors = RedGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Voltar",
                    onClick = onBackClick
                )
                SearchBar(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = "Pesquise perguntas",
                    onSearchClick = { searchViewModel.searchQuestions(searchText) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${draft.questions.size} selecionada(s)",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                CircleIconButton(icon = Icons.Default.FilterAlt, contentDescription = "Filtros", onClick = { showFilters = true })
            }

            Box(modifier = Modifier.weight(1f)) {
                when {
                    questionsState.isLoading -> LoadingState()
                    questionsState.error != null -> ErrorState(
                        message = questionsState.error!!,
                        onRetry = { searchViewModel.loadQuestions(questionsState.currentPage) }
                    )
                    else -> LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (questionsState.questions.isEmpty()) {
                            item { EmptyState("Nenhuma pergunta encontrada.") }
                        }
                        items(questionsState.questions, key = { it.id }) { question ->
                            val selected = question.id in draft.selectedIds
                            Box {
                                QuestionCard(
                                    question = question.toQuestionItem(),
                                    onClick = { questionnaireViewModel.toggleQuestion(question) }
                                )
                                IconButton(
                                    onClick = { questionnaireViewModel.toggleQuestion(question) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-10).dp)
                                        .size(36.dp)
                                        .shadow(4.dp, CircleShape),
                                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black)
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = if (selected) "Remover do questionário" else "Adicionar ao questionário",
                                        tint = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PaginationBar(
                currentPage = questionsState.currentPage,
                totalPages = questionsState.totalPages,
                onPageChange = searchViewModel::goToQuestionsPage,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }

    if (showFilters) {
        FilterDialog(
            isQuestionsMode = true,
            availableFilters = filtersState.filters,
            selection = selection,
            questionSetsOrderBy = "created_at desc",
            onSelectionChange = searchViewModel::applyFilters,
            onQuestionSetsOrderByChange = {},
            onReset = searchViewModel::resetFilters,
            onDismiss = { showFilters = false }
        )
    }
}

/** Maps an API question to the card model used by the Home list. */
fun Question.toQuestionItem(): QuestionItem = QuestionItem(
    id = id.toString(),
    creator = user?.name ?: "Desconhecido",
    list = "—",
    source = source?.name ?: "—",
    date = source?.year?.toString() ?: createdAt.take(4).ifBlank { "—" },
    discipline = subject?.name ?: "Geral",
    description = statement
)

// ---------------------------------------------------------------------------
// Question flow
// ---------------------------------------------------------------------------

/** Step 1 - "CRIANDO PERGUNTA": source, year and subject. */
@Composable
fun CreateQuestionInfoScreen(
    viewModel: CreateQuestionViewModel,
    insideQuestionnaire: Boolean,
    menuActions: AppMenuActions,
    onBackClick: () -> Unit,
    onNext: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filters = state.filters

    GradientBackground(gradientColors = if (insideQuestionnaire) RedGradient else BlueGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(onBackClick = onBackClick) { AppMenuButton(actions = menuActions) }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                CreationHeader(
                    title = "CRIANDO PERGUNTA",
                    subtitle = "Primeiramente, adicione aqui as informações relacionadas à pergunta que deseja cadastrar. " +
                        "Em seguida, escreva a pergunta em si."
                )
                if (state.filtersLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = TextPrimary)
                }
                ClearableDropdown(
                    placeholder = "Fonte",
                    items = filters.sourceList,
                    selected = filters.sourceList.firstOrNull { it.id == state.sourceId },
                    label = { it.name },
                    onSelect = { viewModel.selectSource(it?.id) }
                )
                ClearableDropdown(
                    placeholder = "Data",
                    items = state.availableYears,
                    selected = state.year,
                    label = { it.toString() },
                    onSelect = viewModel::selectYear
                )
                ClearableDropdown(
                    placeholder = "Disciplina",
                    items = filters.subjectList,
                    selected = filters.subjectList.firstOrNull { it.id == state.subjectId },
                    label = { it.name },
                    onSelect = { viewModel.selectSubject(it?.id) }
                )
                if (state.sourceId != null && state.availableYears.isEmpty()) {
                    Text(
                        "Esta fonte ainda não tem provas cadastradas; a pergunta será salva sem data.",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }
                if (state.infoError != null && filters.subjectList.isEmpty() && !state.filtersLoading) {
                    TextButton(onClick = viewModel::loadFilters) { Text("Recarregar opções", color = TextPrimary) }
                }
            }
            Column(Modifier.padding(horizontal = 32.dp)) { FormError(state.infoError) }
            NextArrow(onClick = { if (viewModel.validateInfo()) onNext() })
        }
    }
}

/** Step 2 - statement, alternatives and the correct alternative. */
@Composable
fun CreateQuestionContentScreen(
    viewModel: CreateQuestionViewModel,
    insideQuestionnaire: Boolean,
    onBackClick: () -> Unit,
    onCreated: (Question) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.createdQuestion) {
        state.createdQuestion?.let(onCreated)
    }

    GradientBackground(gradientColors = if (insideQuestionnaire) RedGradient else BlueGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                EditableCard(
                    value = state.statement,
                    onValueChange = viewModel::updateStatement,
                    placeholder = "Escreva aqui o enunciado da pergunta...",
                    minHeight = 180
                )

                state.options.forEachIndexed { index, option ->
                    key(option.key) {
                        EditableCard(
                            value = option.text,
                            onValueChange = { viewModel.updateOption(index, it) },
                            placeholder = "Texto da alternativa",
                            prefix = "${'a' + index})",
                            onRemove = { viewModel.removeOption(index) },
                            highlighted = state.correctIndex == index
                        )
                    }
                }

                if (state.options.size < CreateQuestionViewModel.MAX_OPTIONS) {
                    TextButton(onClick = viewModel::addOption) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = TextPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("Adicionar alternativa", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }

            }

            // Kept out of the scrolling area so the picker and any validation or
            // server error stay visible next to CONCLUIR
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CorrectAlternativePicker(
                    count = state.options.size,
                    selected = state.correctIndex,
                    onSelect = viewModel::selectCorrect
                )
                FormError(state.contentError)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SquareArrowButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Voltar",
                    onClick = onBackClick
                )
                BlackPillButton(
                    text = "CONCLUIR",
                    onClick = viewModel::submit,
                    isLoading = state.isSubmitting,
                    modifier = Modifier.widthIn(min = 150.dp)
                )
            }
        }
    }
}

/** White card with an inline text field, a pencil hint and an optional remove button. */
@Composable
private fun EditableCard(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    prefix: String? = null,
    onRemove: (() -> Unit)? = null,
    highlighted: Boolean = false,
    minHeight: Int = 0
) {
    val focusRequester = remember { FocusRequester() }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardBackground,
        shadowElevation = 4.dp,
        border = if (highlighted) androidx.compose.foundation.BorderStroke(2.dp, AnswerCorrect) else null
    ) {
        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onRemove != null) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Remover alternativa", tint = Color.DarkGray)
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { focusRequester.requestFocus() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar", tint = Color.Black)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (prefix != null) {
                    Text(prefix, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextDark, modifier = Modifier.padding(start = 8.dp))
                }
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { Text(placeholder, color = Color.Gray, fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = minHeight.dp)
                        .focusRequester(focusRequester),
                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = TextDark, lineHeight = 18.sp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = Color.Black
                    )
                )
            }
        }
    }
}

/** "Alternativa correta: [ – v ]" */
@Composable
private fun CorrectAlternativePicker(count: Int, selected: Int?, onSelect: (Int?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Alternativa correta:", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.width(10.dp))
        Box {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                onClick = { expanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(selected?.let { "${'a' + it})" } ?: "–", color = TextDark, fontWeight = FontWeight.Bold)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Escolher alternativa correta", tint = Color.Black)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                repeat(count) { index ->
                    DropdownMenuItem(
                        text = { Text("${'a' + index})") },
                        onClick = { onSelect(index); expanded = false }
                    )
                }
            }
        }
    }
}
