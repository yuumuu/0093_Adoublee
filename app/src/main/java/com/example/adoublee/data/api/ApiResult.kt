package com.example.adoublee.data.api

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(
        val message: String,
        val httpStatus: Int? = null,
        val code: String? = null,
        val retryAfter: Int? = null
    ) : ApiResult<Nothing>
}

suspend fun <T> safeApiCall(
    json: Json,
    block: suspend () -> T
): ApiResult<T> {
    return try {
        ApiResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        val rawBody = e.response()?.errorBody()?.string()
        val problem = ProblemDetailsParser.parse(rawBody, e.code(), json)
        ApiResult.Error(
            message = ProblemDetailsParser.toUserMessage(problem),
            httpStatus = problem.status ?: e.code(),
            code = problem.code,
            retryAfter = problem.retryAfter
        )
    } catch (_: IOException) {
        ApiResult.Error(
            message = "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
        )
    } catch (_: Exception) {
        ApiResult.Error(
            message = "Terjadi kesalahan. Silakan coba lagi."
        )
    }
}

/**
 * Helper untuk endpoint `204 No Content` (mis. DELETE) agar respons error HTTP
 * seperti `409 Conflict` tetap diparsing melalui RFC 7807 ProblemDetails.
 */
suspend fun safeVoidApiCall(
    json: Json,
    block: suspend () -> Response<Unit>
): ApiResult<Unit> {
    return safeApiCall(json) {
        val response = block()
        if (!response.isSuccessful) {
            throw HttpException(response)
        }
    }
}
