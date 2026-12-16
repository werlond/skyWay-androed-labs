package com.university.skyway

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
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
internal data class PurchaseRequestDto(
    val id: String,
    val ticketId: Int,
    val returnTicketId: Int? = null,
    val expectedTotal: Int,
    val passengerName: String
)

@Serializable
internal data class PurchaseDto(
    val id: String,
    val outbound: TicketDto,
    val inbound: TicketDto? = null,
    val passengerName: String? = null
)

internal class PurchasesApi(private val client: HttpClient, baseUrl: String) {
    private val url = "$baseUrl/purchases"

    suspend fun pay(request: PurchaseRequestDto, token: String): PurchaseDto {
        val response = client.post(url) {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(Json.encodeToString(request))
        }

        return when (response.status) {
            HttpStatusCode.OK -> Json.decodeFromString<PurchaseDto>(response.bodyAsText())
            HttpStatusCode.BadRequest -> throw PurchaseException(PurchaseError.INVALID_REQUEST)
            HttpStatusCode.NotFound -> throw PurchaseException(PurchaseError.UNAVAILABLE)
            HttpStatusCode.Unauthorized -> throw PurchaseException(PurchaseError.SIGN_IN_REQUIRED)
            else -> throw IOException("Unexpected purchase response: ${response.status.value}")
        }
    }

    suspend fun loadPurchases(token: String): List<PurchaseDto> {
        val response = client.get(url) {
            bearerAuth(token)
        }

        return when (response.status) {
            HttpStatusCode.OK -> Json.decodeFromString<List<PurchaseDto>>(response.bodyAsText())
            HttpStatusCode.Unauthorized -> throw PurchaseException(PurchaseError.SIGN_IN_REQUIRED)
            else -> throw IOException("Unexpected purchases response: ${response.status.value}")
        }
    }
}
