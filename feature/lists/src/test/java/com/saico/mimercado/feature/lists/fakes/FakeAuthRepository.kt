package com.saico.mimercado.feature.lists.fakes

import com.saico.mimercado.core.domain.repository.AuthRepository
import com.saico.mimercado.core.model.AuthUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthRepository : AuthRepository {
    val authState = MutableStateFlow<AuthUser?>(AuthUser(uid = "user_123", email = "test@example.com", displayName = "Jorge", photoUrl = null))

    override fun observeAuthState(): Flow<AuthUser?> = authState

    override suspend fun signInWithGoogle(idToken: String): Result<AuthUser> {
        val user = AuthUser(uid = "user_123", email = "test@example.com", displayName = "Jorge", photoUrl = null)
        authState.value = user
        return Result.success(user)
    }

    override suspend fun signOut(): Result<Unit> {
        authState.value = null
        return Result.success(Unit)
    }
}
