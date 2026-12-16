package com.university.skyway

import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AccountProfile(val name: FullName, val email: String)

data class AuthSession(val profile: AccountProfile, val token: String)

interface IAuthRepository {
    val session: StateFlow<AuthSession?>
    suspend fun signIn(email: String, password: String): Boolean
    suspend fun register(name: FullName, email: String, password: String): Boolean
    suspend fun updateName(name: FullName)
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
        val name = response.fullName
        if (response.email != email || name.displayName.isBlank() || response.token.isBlank()) {
            throw IOException("Invalid login response")
        }

        mutableSession.value = AuthSession(AccountProfile(name, response.email), response.token)
        return true
    }

    override suspend fun register(name: FullName, email: String, password: String): Boolean {
        return api.register(name, email, password)
    }

    override suspend fun updateName(name: FullName) {
        val current = session.value ?: throw IOException("No active session")
        if (!api.updateName(name, current.token)) {
            expireSession(current.token)
            return
        }
        mutableSession.update { active ->
            if (active?.token == current.token) active.copy(profile = active.profile.copy(name = name))
            else active
        }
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
