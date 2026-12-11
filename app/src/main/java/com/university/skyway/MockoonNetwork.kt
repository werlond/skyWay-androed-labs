package com.university.skyway

import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android

internal object MockoonNetwork {
    const val BASE_URL = "http://10.0.2.2:3002"

    val client by lazy {
        HttpClient(Android) {
            engine {
                connectTimeout = 5_000
                socketTimeout = 10_000
            }
        }
    }
}
