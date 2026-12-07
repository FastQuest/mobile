// "INFORMAÇÕES" dialog shown from the info button of the Question screen
package com.example.fastquest.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.fastquest.data.model.response.Question
import com.example.fastquest.ui.theme.TextDark

@Composable
fun QuestionInfoDialog(
    question: Question,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(24.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "INFORMAÇÕES",
                    color = Color.White,
                    fontSize = 20.sp,
                    letterSpacing = 1.sp
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val year = question.source?.year?.toString() ?: question.createdAt.take(4).ifBlank { null }
                InfoLine("Criador", question.user?.name ?: "Não informado")
                InfoLine("Fonte", question.source?.name ?: "Não informada")
                InfoLine("Data", year ?: "Não informada")
                InfoLine("Disciplina", question.subject?.name ?: "Não informada")
                question.source?.metadata?.let { meta ->
                    val edition = listOfNotNull(
                        meta.edition?.takeIf { it > 0 }?.let { "${it}ª edição" },
                        meta.phase?.takeIf { it > 0 }?.let { "${it}ª fase" }
                    ).joinToString(" · ")
                    if (edition.isNotEmpty()) InfoLine("Prova", edition)
                }
                InfoLine("Alternativas", "${question.questionOptions?.size ?: 0}")
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$label: ") }
            append(value)
        },
        color = TextDark,
        fontSize = 15.sp
    )
}
