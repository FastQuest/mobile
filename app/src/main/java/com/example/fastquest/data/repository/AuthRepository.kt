package com.example.fastquest.data.repository

import com.example.fastquest.data.local.TokenManager
import com.example.fastquest.data.model.request.LoginRequest
import com.example.fastquest.data.model.request.RegisterRequest
import com.example.fastquest.data.model.response.AuthResponse
import com.example.fastquest.data.model.response.User
import com.example.fastquest.data.network.NetworkResult
import com.example.fastquest.data.network.safeApiCall
import com.example.fastquest.data.network.service.AuthApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Repository for authentication operations
 */
class AuthRepository(
    private val apiService: AuthApiService,
    private val tokenManager: TokenManager
) {

    suspend fun login(email: String, password: String): NetworkResult<AuthResponse> {
        val result = safeApiCall(
            action = "entrar",
            messages = mapOf(
                400 to "Preencha e-mail e senha corretamente.",
                401 to "E-mail ou senha inválidos."
            )
        ) { apiService.login(LoginRequest(email.trim(), password)) }
        if (result is NetworkResult.Success) saveSession(result.data)
        return result
    }

    suspend fun register(name: String, email: String, password: String): NetworkResult<AuthResponse> {
        val result = safeApiCall(
            action = "cadastrar",
            messages = mapOf(
                409 to "Este e-mail já está em uso.",
                422 to "Use um e-mail institucional (@sempreceub.com ou @ceub.edu.br)."
            )
        ) { apiService.register(RegisterRequest(name.trim(), email.trim(), password)) }
        if (result is NetworkResult.Success) saveSession(result.data)
        return result
    }

    suspend fun getCurrentUser(): NetworkResult<User> =
        safeApiCall(action = "carregar o perfil") { apiService.getCurrentUser().data }

    suspend fun logout() {
        tokenManager.clearAuthData()
    }

    fun isLoggedIn(): Flow<Boolean> = tokenManager.isLoggedIn()

    fun getUserId(): Flow<Int?> = tokenManager.getUserId()

    suspend fun currentUserId(): Int? = tokenManager.getUserId().first()

    private suspend fun saveSession(response: AuthResponse) {
        tokenManager.saveAuthData(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            userId = response.userId
        )
        tokenManager.cacheAccessToken(response.accessToken)
    }
}
