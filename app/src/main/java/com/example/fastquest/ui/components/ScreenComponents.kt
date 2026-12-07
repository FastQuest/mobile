// Building blocks shared by the screens: circular top-bar buttons, the app menu,
// pagination, loading/error states and the white content cards used across the designs.
package com.example.fastquest.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fastquest.ui.theme.*

/** Navigation targets reachable from the hamburger menu (Home / Criar / Perfil). */
data class AppMenuActions(
    val onHome: () -> Unit = {},
    val onCreate: () -> Unit = {},
    val onProfile: () -> Unit = {}
)

/** Round icon button used in the top bars: black (back, actions) or light (menu, info). */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = true,
    size: Dp = 40.dp,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(size)
            .shadow(4.dp, CircleShape)
            .background(if (dark) Color.Black else TextFieldBackground, CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (dark) TextPrimary else Color.Black
        )
    }
}

/** Hamburger button that opens the Home / Criar / Perfil dropdown. */
@Composable
fun AppMenuButton(actions: AppMenuActions, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        CircleIconButton(
            icon = Icons.Default.Menu,
            contentDescription = "Menu",
            onClick = { expanded = true },
            dark = false
        )
        HomeMenuDropdown(
            expanded = expanded,
            onHomeClick = actions.onHome,
            onCreateClick = actions.onCreate,
            onProfileClick = actions.onProfile,
            onDismiss = { expanded = false }
        )
    }
}

/** Top bar with a back button, an optional centred title and trailing actions. */
@Composable
fun ScreenTopBar(
    onBackClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    title: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBackClick != null) {
            CircleIconButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Voltar",
                onClick = onBackClick
            )
        } else {
            Spacer(Modifier.size(40.dp))
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (title != null) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
    }
}

/** "< 1 [2] 3 >" pager used under the paginated lists. */
@Composable
fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (totalPages <= 1) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SquareArrowButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Página anterior",
            enabled = currentPage > 1,
            onClick = { onPageChange(currentPage - 1) }
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val start = when {
                currentPage <= 1 -> 1
                currentPage >= totalPages -> maxOf(1, totalPages - 2)
                else -> currentPage - 1
            }
            val end = minOf(totalPages, start + 2)
            for (page in start..end) {
                val selected = page == currentPage
                Surface(
                    modifier = Modifier
                        .size(if (selected) 38.dp else 36.dp)
                        .clickable { if (!selected) onPageChange(page) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) Color.Black else TextFieldBackground,
                    shadowElevation = 3.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$page",
                            color = if (selected) TextPrimary else Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
        SquareArrowButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Próxima página",
            enabled = currentPage < totalPages,
            onClick = { onPageChange(currentPage + 1) }
        )
    }
}

/** Small black square arrow button (pagination and wizard navigation). */
@Composable
fun SquareArrowButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(28.dp)
            .background(if (enabled) Color.Black else Color.Black.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = TextPrimary)
    }
}

/** Black pill button ("CONCLUIR", "FINALIZAR", "CONFIRMAR"...). */
@Composable
fun BlackPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Black,
            contentColor = TextPrimary,
            disabledContainerColor = Color.Black.copy(alpha = 0.5f),
            disabledContentColor = TextPrimary.copy(alpha = 0.6f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = TextPrimary, strokeWidth = 2.dp)
        } else {
            Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

/** White rounded card used for content blocks. */
@Composable
fun WhiteCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardBackground,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(20.dp), content = content)
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = TextPrimary)
    }
}

@Composable
fun ErrorState(
    message: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = message, color = TextPrimary, fontSize = 15.sp, textAlign = TextAlign.Center)
            if (onRetry != null) {
                BlackPillButton(text = "TENTAR NOVAMENTE", onClick = onRetry)
            }
        }
    }
}

@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        color = TextPrimary,
        fontSize = 15.sp,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(24.dp)
    )
}

/** Card listing a question in a list ("Questão 01" + statement preview) with an optional trailing action. */
@Composable
fun QuestionPreviewCard(
    title: String,
    statement: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(24.dp),
        color = CardBackground,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp, bottom = 8.dp, end = 24.dp),
                color = Color(0xFFDDDDDD)
            )
            Text(
                text = statement,
                fontSize = 12.sp,
                color = Color.DarkGray,
                lineHeight = 16.sp,
                maxLines = 4,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 24.dp)
            )
        }
    }
}

/** Two-digit question label used across the designs: "Questão 01". */
fun questionLabel(position: Int): String = "Questão %02d".format(position)
