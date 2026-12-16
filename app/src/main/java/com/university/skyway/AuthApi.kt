package com.university.skyway

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class LoginRequestDto(val email: String, val password: String)

@Serializable
private data class RegistrationRequestDto(val fullName: FullName, val email: String, val password: String)

@Serializable
internal data class LoginResponseDto(
    val email: String,
    val token: String,
    val fullName: FullName
)

internal class AuthApi(
    private val client: HttpClient,
    private val baseUrl: String
) {
    suspend fun signIn(email: String, password: String): LoginResponseDto? {
        val response = client.post("$baseUrl/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(Json.encodeToString(LoginRequestDto(email, password)))
        }

        return when (response.status) {
            HttpStatusCode.OK -> Json.decodeFromString<LoginResponseDto>(response.bodyAsText())
            HttpStatusCode.Unauthorized -> null
            else -> throw IOException("Unexpected login response: ${response.status.value}")
        }
    }

    suspend fun register(name: FullName, email: String, password: String): Boolean {
        val response = client.post("$baseUrl/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(Json.encodeToString(RegistrationRequestDto(name, email, password)))
        }

        return when (response.status) {
            HttpStatusCode.Created -> true
            HttpStatusCode.Conflict -> false
            else -> throw IOException("Unexpected registration response: ${response.status.value}")
        }
    }

    suspend fun updateName(name: FullName, token: String): Boolean {
        val response = client.patch("$baseUrl/auth/profile") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(Json.encodeToString(name))
        }
        return when (response.status) {
            HttpStatusCode.NoContent -> true
            HttpStatusCode.Unauthorized -> false
            else -> throw IOException("Unexpected profile response: ${response.status.value}")
        }
    }

    suspend fun signOut(token: String) {
        val response = client.post("$baseUrl/auth/logout") {
            bearerAuth(token)
        }
        if (response.status != HttpStatusCode.NoContent && response.status != HttpStatusCode.Unauthorized) {
            throw IOException("Unexpected logout response: ${response.status.value}")
        }
    }
}
