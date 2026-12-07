// Splash screen - Logo over the orange gradient while the stored session is checked
package com.example.fastquest.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fastquest.FastQuestApplication
import com.example.fastquest.ui.components.FastQuestLogo
import com.example.fastquest.ui.components.GradientBackground
import com.example.fastquest.ui.state.StartDestination
import com.example.fastquest.ui.theme.SplashGradient
import com.example.fastquest.viewmodel.AuthViewModel

@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val container = (LocalContext.current.applicationContext as FastQuestApplication).container
    val viewModel: AuthViewModel = viewModel(factory = container.viewModelFactory)
    val destination by viewModel.startDestination.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.resolveStartDestination() }
    LaunchedEffect(destination) {
        when (destination) {
            StartDestination.Login -> onNavigateToLogin()
            StartDestination.Home -> onNavigateToHome()
            StartDestination.Undecided -> Unit
        }
    }

    GradientBackground(gradientColors = SplashGradient) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            FastQuestLogo(modifier = Modifier.size(140.dp))
        }
    }
}
