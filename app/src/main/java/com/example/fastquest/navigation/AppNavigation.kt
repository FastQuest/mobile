package com.example.fastquest.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.fastquest.FastQuestApplication
import com.example.fastquest.ui.components.AppMenuActions
import com.example.fastquest.ui.screens.*
import com.example.fastquest.viewmodel.CreateQuestionViewModel
import com.example.fastquest.viewmodel.QuestionnaireViewModel

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Home : Screen("home")
    data object Create : Screen("create")
    data object Profile : Screen("profile")
    data object Question : Screen("question/{questionId}?questionSetId={questionSetId}") {
        fun createRoute(questionId: String, questionSetId: Int? = null): String {
            return if (questionSetId == null) "question/$questionId"
            else "question/$questionId?questionSetId=$questionSetId"
        }
    }
    data object FolderDetails : Screen("folder/{folderId}") {
        fun createRoute(folderId: String) = "folder/$folderId"
    }
    data object FolderQuestions : Screen("folder/{folderId}/questions") {
        fun createRoute(folderId: String) = "folder/$folderId/questions"
    }
    data object Results : Screen("results?questionSetId={questionSetId}") {
        fun createRoute(questionSetId: Int? = null) =
            if (questionSetId == null) "results" else "results?questionSetId=$questionSetId"
    }

    // Questionnaire creation flow (nested graph sharing one QuestionnaireViewModel)
    data object QuestionnaireFlow : Screen("questionnaire-flow")
    data object QuestionnaireInfo : Screen("questionnaire/info")
    data object QuestionnaireQuestions : Screen("questionnaire/questions")
    data object QuestionnaireAddExisting : Screen("questionnaire/add-existing")
    data object QuestionnaireNewQuestionInfo : Screen("questionnaire/new-question/info")
    data object QuestionnaireNewQuestionContent : Screen("questionnaire/new-question/content")

    // Standalone question creation flow (nested graph sharing one CreateQuestionViewModel)
    data object QuestionCreationFlow : Screen("question-creation-flow")
    data object CreateQuestionInfo : Screen("create-question/info")
    data object CreateQuestionContent : Screen("create-question/content")
}

/** Routes reachable without a session. */
private val publicRoutes = setOf(Screen.Splash.route, Screen.Login.route, Screen.Register.route)

/** ViewModel scoped to a parent navigation graph, shared by every screen inside it. */
@Composable
private inline fun <reified VM : ViewModel> NavBackStackEntry.graphViewModel(
    navController: NavHostController,
    graphRoute: String,
    factory: ViewModelProvider.Factory
): VM {
    val parentEntry = remember(this) { navController.getBackStackEntry(graphRoute) }
    return viewModel(viewModelStoreOwner = parentEntry, factory = factory)
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Splash.route
) {
    val container = (LocalContext.current.applicationContext as FastQuestApplication).container
    val factory = container.viewModelFactory

    // When the backend rejects the token (or the user logs out) go back to login
    val isLoggedIn by container.authRepository.isLoggedIn().collectAsStateWithLifecycle(initialValue = true)
    LaunchedEffect(isLoggedIn) {
        val current = navController.currentBackStackEntry?.destination?.route
        if (!isLoggedIn && current != null && current !in publicRoutes) {
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    val menuActions = AppMenuActions(
        onHome = {
            navController.navigate(Screen.Home.route) {
                popUpTo(Screen.Home.route) { inclusive = false }
                launchSingleTop = true
            }
        },
        onCreate = {
            navController.navigate(Screen.Create.route) { launchSingleTop = true }
        },
        onProfile = {
            navController.navigate(Screen.Profile.route) { launchSingleTop = true }
        }
    )

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onFolderClick = { folderId ->
                    navController.navigate(Screen.FolderDetails.createRoute(folderId))
                },
                onQuestionClick = { questionId ->
                    navController.navigate(Screen.Question.createRoute(questionId))
                },
                onCreateClick = menuActions.onCreate,
                onProfileClick = menuActions.onProfile
            )
        }

        composable(Screen.Create.route) {
            CreateScreen(
                onBackClick = { navController.popBackStack() },
                menuActions = menuActions,
                onCreateQuestionnaireClick = {
                    navController.navigate(Screen.QuestionnaireFlow.route)
                },
                onCreateQuestionClick = {
                    navController.navigate(Screen.QuestionCreationFlow.route)
                }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                onBackClick = { navController.popBackStack() },
                menuActions = menuActions,
                onFolderClick = { folderId ->
                    navController.navigate(Screen.FolderDetails.createRoute(folderId))
                },
                onResultsClick = { navController.navigate(Screen.Results.createRoute()) },
                onCreateClick = { navController.navigate(Screen.QuestionnaireFlow.route) },
                onLoggedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Question.route,
            arguments = listOf(
                navArgument("questionId") { type = NavType.StringType },
                navArgument("questionSetId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val questionId = backStackEntry.arguments?.getString("questionId") ?: ""
            val questionSetId = backStackEntry.arguments?.getString("questionSetId")?.toIntOrNull()
            QuestionScreen(
                questionId = questionId,
                questionSetId = questionSetId,
                onBackClick = { navController.popBackStack() },
                menuActions = menuActions,
                onAnswerSubmitted = {
                    // Back to the list, which reloads and shows the new score
                    if (questionSetId != null &&
                        !navController.popBackStack(Screen.FolderDetails.route, inclusive = false)
                    ) {
                        navController.navigate(Screen.FolderDetails.createRoute(questionSetId.toString())) {
                            popUpTo(Screen.Home.route)
                        }
                    }
                }
            )
        }

        composable(
            route = Screen.FolderDetails.route,
            arguments = listOf(navArgument("folderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val folderId = backStackEntry.arguments?.getString("folderId") ?: ""
            FolderDetailsScreen(
                folderId = folderId,
                onBackClick = { navController.popBackStack() },
                menuActions = menuActions,
                onViewQuestionsClick = {
                    navController.navigate(Screen.FolderQuestions.createRoute(folderId))
                },
                onViewResultsClick = {
                    navController.navigate(Screen.Results.createRoute(folderId.toIntOrNull()))
                },
                onRespondClick = { questionId ->
                    navController.navigate(Screen.Question.createRoute(questionId, folderId.toIntOrNull()))
                }
            )
        }

        composable(
            route = Screen.FolderQuestions.route,
            arguments = listOf(navArgument("folderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val folderId = backStackEntry.arguments?.getString("folderId") ?: ""
            FolderQuestionsScreen(
                questionSetId = folderId.toIntOrNull() ?: -1,
                onBackClick = { navController.popBackStack() },
                onQuestionClick = { questionId ->
                    navController.navigate(Screen.Question.createRoute(questionId.toString(), folderId.toIntOrNull()))
                }
            )
        }

        composable(
            route = Screen.Results.route,
            arguments = listOf(
                navArgument("questionSetId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            ResultsScreen(
                questionSetId = backStackEntry.arguments?.getString("questionSetId")?.toIntOrNull(),
                onBackClick = { navController.popBackStack() },
                menuActions = menuActions
            )
        }

        // ---------------- Questionnaire creation ----------------
        navigation(
            startDestination = Screen.QuestionnaireInfo.route,
            route = Screen.QuestionnaireFlow.route
        ) {
            composable(Screen.QuestionnaireInfo.route) { entry ->
                val viewModel: QuestionnaireViewModel =
                    entry.graphViewModel(navController, Screen.QuestionnaireFlow.route, factory)
                QuestionnaireInfoScreen(
                    viewModel = viewModel,
                    menuActions = menuActions,
                    onBackClick = { navController.popBackStack() },
                    onNext = { navController.navigate(Screen.QuestionnaireQuestions.route) }
                )
            }

            composable(Screen.QuestionnaireQuestions.route) { entry ->
                val viewModel: QuestionnaireViewModel =
                    entry.graphViewModel(navController, Screen.QuestionnaireFlow.route, factory)
                QuestionnaireQuestionsScreen(
                    viewModel = viewModel,
                    onBackClick = { navController.popBackStack() },
                    onSearchClick = { navController.navigate(Screen.QuestionnaireAddExisting.route) },
                    onAddNewClick = { navController.navigate(Screen.QuestionnaireNewQuestionInfo.route) },
                    onCreated = { questionSetId ->
                        navController.navigate(Screen.FolderDetails.createRoute(questionSetId.toString())) {
                            popUpTo(Screen.Home.route)
                        }
                    }
                )
            }

            composable(Screen.QuestionnaireAddExisting.route) { entry ->
                val viewModel: QuestionnaireViewModel =
                    entry.graphViewModel(navController, Screen.QuestionnaireFlow.route, factory)
                AddExistingQuestionScreen(
                    questionnaireViewModel = viewModel,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(Screen.QuestionnaireNewQuestionInfo.route) { entry ->
                val questionnaire: QuestionnaireViewModel =
                    entry.graphViewModel(navController, Screen.QuestionnaireFlow.route, factory)
                val creator: CreateQuestionViewModel =
                    entry.graphViewModel(navController, Screen.QuestionnaireFlow.route, factory)
                LaunchedEffect(Unit) {
                    val draft = questionnaire.state.value
                    creator.prefill(draft.sourceId, draft.year, draft.subjectId)
                }
                CreateQuestionInfoScreen(
                    viewModel = creator,
                    insideQuestionnaire = true,
                    menuActions = menuActions,
                    onBackClick = { navController.popBackStack() },
                    onNext = { navController.navigate(Screen.QuestionnaireNewQuestionContent.route) }
                )
            }

            composable(Screen.QuestionnaireNewQuestionContent.route) { entry ->
                val questionnaire: QuestionnaireViewModel =
                    entry.graphViewModel(navController, Screen.QuestionnaireFlow.route, factory)
                val creator: CreateQuestionViewModel =
                    entry.graphViewModel(navController, Screen.QuestionnaireFlow.route, factory)
                CreateQuestionContentScreen(
                    viewModel = creator,
                    insideQuestionnaire = true,
                    onBackClick = { navController.popBackStack() },
                    onCreated = { question ->
                        questionnaire.addQuestion(question)
                        creator.reset()
                        navController.popBackStack(Screen.QuestionnaireQuestions.route, inclusive = false)
                    }
                )
            }
        }

        // ---------------- Standalone question creation ----------------
        navigation(
            startDestination = Screen.CreateQuestionInfo.route,
            route = Screen.QuestionCreationFlow.route
        ) {
            composable(Screen.CreateQuestionInfo.route) { entry ->
                val creator: CreateQuestionViewModel =
                    entry.graphViewModel(navController, Screen.QuestionCreationFlow.route, factory)
                CreateQuestionInfoScreen(
                    viewModel = creator,
                    insideQuestionnaire = false,
                    menuActions = menuActions,
                    onBackClick = { navController.popBackStack() },
                    onNext = { navController.navigate(Screen.CreateQuestionContent.route) }
                )
            }

            composable(Screen.CreateQuestionContent.route) { entry ->
                val creator: CreateQuestionViewModel =
                    entry.graphViewModel(navController, Screen.QuestionCreationFlow.route, factory)
                CreateQuestionContentScreen(
                    viewModel = creator,
                    insideQuestionnaire = false,
                    onBackClick = { navController.popBackStack() },
                    onCreated = { question ->
                        // Open the new question so the author can check it
                        navController.navigate(Screen.Question.createRoute(question.id.toString())) {
                            popUpTo(Screen.Home.route)
                        }
                    }
                )
            }
        }
    }
}
