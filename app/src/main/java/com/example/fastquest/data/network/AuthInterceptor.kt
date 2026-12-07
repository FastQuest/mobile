package com.example.fastquest.data.network

import com.example.fastquest.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp interceptor that adds the bearer token to requests and reports
 * rejected tokens so the app can end the session.
 *
 * The backend has no refresh endpoint, so a 401 on an authenticated request
 * means the access token expired or became invalid.
 */
class AuthInterceptor(
    private val tokenManager: TokenManager,
    private val onUnauthorized: () -> Unit = {}
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        val token = tokenManager.cachedAccessToken
        val request = if (token != null) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            originalRequest
        }

        val response = chain.proceed(request)
        val isAuthCall = originalRequest.url.encodedPath.contains("/api/auth/")
        if (response.code == 401 && token != null && !isAuthCall) {
            onUnauthorized()
        }
        return response
    }
}
