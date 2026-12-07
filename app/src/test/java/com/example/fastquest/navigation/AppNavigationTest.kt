// Unit tests for App Navigation
package com.example.fastquest.navigation

import org.junit.Test
import org.junit.Assert.*

/**
 * Testes unitários simples para a navegação do app
 * Estes testes verificam as rotas e estrutura de navegação
 */
class AppNavigationTest {

    @Test
    fun `all screen routes should be defined`() {
        // Arrange
        val loginRoute = Screen.Login.route
        val registerRoute = Screen.Register.route
        val homeRoute = Screen.Home.route
        val createRoute = Screen.Create.route
        val questionRoute = Screen.Question.route
        val folderDetailsRoute = Screen.FolderDetails.route
        val resultsRoute = Screen.Results.route
        val splashRoute = Screen.Splash.route
        val profileRoute = Screen.Profile.route

        // Assert
        assertEquals("login", loginRoute)
        assertEquals("register", registerRoute)
        assertEquals("home", homeRoute)
        assertEquals("create", createRoute)
        assertEquals("question/{questionId}?questionSetId={questionSetId}", questionRoute)
        assertEquals("folder/{folderId}", folderDetailsRoute)
        assertEquals("results?questionSetId={questionSetId}", resultsRoute)
        assertEquals("splash", splashRoute)
        assertEquals("profile", profileRoute)
    }

    @Test
    fun `question route should accept ID parameter`() {
        // Arrange
        val questionId = "12345"

        // Act
        val route = Screen.Question.createRoute(questionId)

        // Assert
        assertEquals("question/12345", route)
        assertTrue(route.contains(questionId))
    }

    @Test
    fun `question route should carry question set context when provided`() {
        assertEquals("question/123?questionSetId=9", Screen.Question.createRoute("123", 9))
    }

    @Test
    fun `folder route should accept ID parameter`() {
        // Arrange
        val folderId = "67890"

        // Act
        val route = Screen.FolderDetails.createRoute(folderId)

        // Assert
        assertEquals("folder/67890", route)
        assertTrue(route.contains(folderId))
    }

    @Test
    fun `splash should be the start destination`() {
        // Arrange
        val startDestination = Screen.Splash.route

        // Assert
        assertEquals("splash", startDestination)
    }

    @Test
    fun `navigation from login to register should work`() {
        // Arrange
        val currentRoute = Screen.Login.route
        val targetRoute = Screen.Register.route

        // Assert
        assertNotEquals(currentRoute, targetRoute)
        assertEquals("register", targetRoute)
    }

    @Test
    fun `navigation from login to home should work`() {
        // Arrange
        val currentRoute = Screen.Login.route
        val targetRoute = Screen.Home.route

        // Assert
        assertNotEquals(currentRoute, targetRoute)
        assertEquals("home", targetRoute)
    }

    @Test
    fun `navigation from home to folder details should work`() {
        // Arrange
        val currentRoute = Screen.Home.route
        val folderId = "123"
        val targetRoute = Screen.FolderDetails.createRoute(folderId)

        // Assert
        assertNotEquals(currentRoute, targetRoute)
        assertTrue(targetRoute.contains("folder"))
        assertTrue(targetRoute.contains(folderId))
    }

    @Test
    fun `navigation from home to question should work`() {
        // Arrange
        val currentRoute = Screen.Home.route
        val questionId = "456"
        val targetRoute = Screen.Question.createRoute(questionId)

        // Assert
        assertNotEquals(currentRoute, targetRoute)
        assertTrue(targetRoute.contains("question"))
        assertTrue(targetRoute.contains(questionId))
    }

    @Test
    fun `navigation from home to create should work`() {
        // Arrange
        val currentRoute = Screen.Home.route
        val targetRoute = Screen.Create.route

        // Assert
        assertNotEquals(currentRoute, targetRoute)
        assertEquals("create", targetRoute)
    }

    @Test
    fun `navigation from folder details to results should work`() {
        // Arrange
        val currentRoute = Screen.FolderDetails.createRoute("123")
        val targetRoute = Screen.Results.createRoute(123)

        // Assert
        assertNotEquals(currentRoute, targetRoute)
        assertEquals("results?questionSetId=123", targetRoute)
    }

    @Test
    fun `all routes should be unique`() {
        // Arrange
        val routes = setOf(
            Screen.Login.route,
            Screen.Register.route,
            Screen.Home.route,
            Screen.Create.route,
            Screen.Question.route,
            Screen.FolderDetails.route,
            Screen.Results.route,
            Screen.Splash.route,
            Screen.Profile.route,
            Screen.FolderQuestions.route,
            Screen.QuestionnaireInfo.route,
            Screen.QuestionnaireQuestions.route,
            Screen.QuestionnaireAddExisting.route,
            Screen.QuestionnaireNewQuestionInfo.route,
            Screen.QuestionnaireNewQuestionContent.route,
            Screen.CreateQuestionInfo.route,
            Screen.CreateQuestionContent.route,
            Screen.QuestionnaireFlow.route,
            Screen.QuestionCreationFlow.route
        )

        // Assert
        assertEquals(19, routes.size) // All routes are unique
    }

    @Test
    fun `parametrized routes should have correct format`() {
        // Arrange
        val questionRoute = Screen.Question.route
        val folderRoute = Screen.FolderDetails.route

        // Assert
        assertTrue(questionRoute.contains("{"))
        assertTrue(questionRoute.contains("}"))
        assertTrue(folderRoute.contains("{"))
        assertTrue(folderRoute.contains("}"))
    }

    @Test
    fun `route creation should handle different IDs`() {
        // Arrange
        val ids = listOf("1", "123", "abc123", "test-id")

        // Act & Assert
        ids.forEach { id ->
            val questionRoute = Screen.Question.createRoute(id)
            val folderRoute = Screen.FolderDetails.createRoute(id)

            assertTrue(questionRoute.contains(id))
            assertTrue(folderRoute.contains(id))
        }
    }
}

// Made with Bob
