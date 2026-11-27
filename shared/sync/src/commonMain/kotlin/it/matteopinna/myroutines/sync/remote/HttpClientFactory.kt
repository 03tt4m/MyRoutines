package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout

internal expect fun httpEngine(): HttpClientEngineFactory<*>

internal fun createHttpClient(): HttpClient =
    HttpClient(httpEngine()) {
        expectSuccess = false
        followRedirects = true
        install(HttpTimeout) {
            requestTimeoutMillis = REQUEST_TIMEOUT_MS
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
        }
    }

internal fun createRealtimeHttpClient(): HttpClient =
    HttpClient(httpEngine()) {
        expectSuccess = false
        followRedirects = true
        install(HttpTimeout) {
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            socketTimeoutMillis = STREAM_SOCKET_TIMEOUT_MS
        }
    }

private const val REQUEST_TIMEOUT_MS = 60_000L
private const val CONNECT_TIMEOUT_MS = 15_000L
private const val STREAM_SOCKET_TIMEOUT_MS = 60_000L
