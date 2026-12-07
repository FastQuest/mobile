package com.example.fastquest.data.network

/**
 * A sealed class representing the result of a network operation.
 * Used to handle loading, success, and error states in a type-safe manner.
 */
sealed class NetworkResult<out T> {
    /**
     * Represents a successful network operation with data.
     * @param data The data returned from the operation
     */
    data class Success<T>(val data: T) : NetworkResult<T>()
    
    /**
     * Represents a failed network operation.
     * @param message The error message
     * @param code The HTTP status code (if applicable)
     */
    data class Error<T>(
        val message: String,
        val code: Int? = null
    ) : NetworkResult<T>()
    
    /**
     * Represents a loading state.
     * @param isLoading Whether the operation is currently loading
     */
    data class Loading<T>(val isLoading: Boolean = true) : NetworkResult<T>()
}

/**
 * Extension function to check if the result is successful
 */
fun <T> NetworkResult<T>.isSuccess(): Boolean = this is NetworkResult.Success

/**
 * Extension function to check if the result is an error
 */
fun <T> NetworkResult<T>.isError(): Boolean = this is NetworkResult.Error

/**
 * Extension function to check if the result is loading
 */
fun <T> NetworkResult<T>.isLoading(): Boolean = this is NetworkResult.Loading

/**
 * Extension function to get data or null
 */
fun <T> NetworkResult<T>.getDataOrNull(): T? {
    return when (this) {
        is NetworkResult.Success -> data
        else -> null
    }
}

/**
 * Extension function to get error message or null
 */
fun <T> NetworkResult<T>.getErrorOrNull(): String? {
    return when (this) {
        is NetworkResult.Error -> message
        else -> null
    }
}
/**
 * Runs an API call and maps every failure to a [NetworkResult.Error] with a
 * user-facing (pt-BR) message. Coroutine cancellation is always re-thrown.
 *
 * @param action short description used in generic messages, e.g. "carregar perguntas"
 * @param messages optional overrides per HTTP status code
 */
suspend fun <T> safeApiCall(
    action: String,
    messages: Map<Int, String> = emptyMap(),
    call: suspend () -> T
): NetworkResult<T> {
    return try {
        NetworkResult.Success(call())
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: retrofit2.HttpException) {
        val code = e.code()
        val message = messages[code] ?: when (code) {
            401 -> "Sessão expirada. Faça login novamente."
            403 -> "Você não tem permissão para acessar este conteúdo."
            404 -> "Conteúdo não encontrado."
            in 500..599 -> "Erro no servidor ao $action. Tente novamente."
            else -> extractBackendMessage(e) ?: "Não foi possível $action (erro $code)."
        }
        NetworkResult.Error(message, code)
    } catch (e: java.io.IOException) {
        NetworkResult.Error("Erro de conexão. Verifique sua internet e tente novamente.")
    } catch (e: com.squareup.moshi.JsonDataException) {
        NetworkResult.Error("Resposta inesperada do servidor ao $action.")
    } catch (e: Exception) {
        NetworkResult.Error("Erro inesperado ao $action: ${e.message}")
    }
}

/** Reads {"error":{"message":...}} or a plain-text body from a backend error response. */
private fun extractBackendMessage(e: retrofit2.HttpException): String? {
    val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()?.trim()
    if (body.isNullOrEmpty()) return null
    val jsonMessage = Regex("\"message\"\\s*:\\s*\"([^\"]*)\"").find(body)?.groupValues?.get(1)
    return (jsonMessage ?: body).take(200)
}
