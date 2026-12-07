// Profile screen - Account data, performance summary, the user's lists and logout.
// There is no Figma frame for it yet, so it follows the visual language of the other screens.
package com.example.fastquest.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fastquest.FastQuestApplication
import com.example.fastquest.ui.components.*
import com.example.fastquest.ui.theme.*
import com.example.fastquest.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    onBackClick: () -> Unit,
    menuActions: AppMenuActions,
    onFolderClick: (folderId: String) -> Unit,
    onResultsClick: () -> Unit,
    onCreateClick: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val container = (LocalContext.current.applicationContext as FastQuestApplication).container
    val viewModel: ProfileViewModel = viewModel(factory = container.viewModelFactory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmLogout by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.loggedOut) { if (state.loggedOut) onLoggedOut() }

    GradientBackground(gradientColors = BlueGradient) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(onBackClick = onBackClick, title = "PERFIL") {
                AppMenuButton(actions = menuActions)
            }

            when {
                state.isLoading || (state.user == null && state.error == null) -> LoadingState()
                state.user == null -> ErrorState(message = state.error ?: "Erro ao carregar o perfil.", onRetry = viewModel::load)
                else -> {
                    val user = state.user!!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials(user.name),
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = ButtonDarkBlue
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(user.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center)
                            Text(user.email, fontSize = 14.sp, color = TextSecondary)
                            roleFor(user.email)?.let { role ->
                                Spacer(Modifier.height(8.dp))
                                Surface(shape = RoundedCornerShape(12.dp), color = Color.Black) {
                                    Text(
                                        role,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        val overall = state.overall
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ProfileStat("Respostas", "${overall?.totalAnswers ?: 0}", Modifier.weight(1f))
                            ProfileStat("Acerto", "%.0f%%".format(overall?.percentualCorrect ?: 0.0), Modifier.weight(1f))
                            ProfileStat("Tentativas", "${state.totalSubmissions}", Modifier.weight(1f))
                        }

                        WhiteCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Minhas pastas (${state.myQuestionSetsTotal})",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            if (state.myQuestionSets.isEmpty()) {
                                Text("Você ainda não criou nenhuma pasta.", fontSize = 13.sp, color = Color.DarkGray)
                                Spacer(Modifier.height(10.dp))
                                ColoredPillButton(
                                    text = "CRIAR QUESTIONÁRIO",
                                    color = ButtonRed,
                                    onClick = onCreateClick,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            } else {
                                state.myQuestionSets.forEach { set ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onFolderClick(set.id.toString()) }
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(set.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                listOf(set.type, if (set.isPrivate) "Privada" else "Pública").filter { it.isNotBlank() }.joinToString(" · "),
                                                fontSize = 12.sp,
                                                color = Color.Gray
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
                                    }
                                    HorizontalDivider(color = Color(0xFFEEEEEE))
                                }
                            }
                        }

                        ColoredPillButton(text = "VER MEUS RESULTADOS", color = ButtonDarkBlue, onClick = onResultsClick)

                        BlackPillButton(
                            text = "SAIR DA CONTA",
                            onClick = { confirmLogout = true },
                            modifier = Modifier.widthIn(min = 200.dp)
                        )

                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Sair da conta?") },
            text = { Text("Você precisará entrar novamente para acessar o FastQuest.") },
            confirmButton = { TextButton(onClick = { confirmLogout = false; viewModel.logout() }) { Text("SAIR") } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("CANCELAR") } }
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp), color = CardBackground, shadowElevation = 4.dp) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ButtonDarkBlue)
            Text(label, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

private fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

/** Mirrors the backend's role rule (auth.resolveRole). */
private fun roleFor(email: String): String? = when {
    email.endsWith("@sempreceub.com", ignoreCase = true) -> "Aluno"
    email.endsWith("@ceub.edu.br", ignoreCase = true) -> "Professor"
    else -> null
}
