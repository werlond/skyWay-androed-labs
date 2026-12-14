package com.university.skyway

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import java.io.IOException
import kotlinx.serialization.json.Json

internal class TicketServerUnavailable(cause: IOException) : IOException(cause)

class TicketsApi(
    private val client: HttpClient,
    private val baseUrl: String
) {
    suspend fun fetchTickets(): List<TicketDto> {
        val body = try {
            client.get("${baseUrl.trimEnd('/')}/tickets") {
                expectSuccess = true
            }.bodyAsText()
        } catch (error: IOException) {
            throw TicketServerUnavailable(error)
        }
        return Json.decodeFromString<List<TicketDto>>(body)
    }
}
