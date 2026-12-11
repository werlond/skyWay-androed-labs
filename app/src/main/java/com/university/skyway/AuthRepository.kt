package com.university.skyway

import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AccountProfile(val name: String, val email: String)

data class AuthSession(val profile: AccountProfile, val token: String)

interface IAuthRepository {
    val session: StateFlow<AuthSession?>
    suspend fun signIn(email: String, password: String): Boolean
    suspend fun register(name: String, email: String, password: String): Boolean
    suspend fun signOut()
    fun expireSession(token: String)
}

object AuthRepository : IAuthRepository {
    private val api by lazy {
        AuthApi(MockoonNetwork.client, MockoonNetwork.BASE_URL)
    }
    private val mutableSession = MutableStateFlow<AuthSession?>(null)
    override val session = mutableSession.asStateFlow()

    override suspend fun signIn(email: String, password: String): Boolean {
        val response = api.signIn(email, password) ?: return false
        if (response.email != email || response.name.isBlank() || response.token.isBlank()) {
            throw IOException("Invalid login response")
        }

        mutableSession.value = AuthSession(AccountProfile(response.name, response.email), response.token)
        return true
    }

    override suspend fun register(name: String, email: String, password: String): Boolean {
        return api.register(name, email, password)
    }

    override suspend fun signOut() {
        val session = mutableSession.value ?: return
        mutableSession.value = null
        try {
            api.signOut(session.token)
        } catch (_: IOException) {
            // The user can sign out on this device even if Mockoon is offline.
        }
    }

    override fun expireSession(token: String) {
        mutableSession.update { session -> if (session?.token == token) null else session }
    }
}
