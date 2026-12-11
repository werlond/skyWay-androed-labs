package com.university.skyway

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json

class TicketsApi(
    private val client: HttpClient,
    private val baseUrl: String
) {
    suspend fun fetchTickets(): List<TicketDto> {
        val response = client.get("${baseUrl.trimEnd('/')}/tickets") {
            expectSuccess = true
        }
        return Json.decodeFromString<List<TicketDto>>(response.bodyAsText())
    }
}
