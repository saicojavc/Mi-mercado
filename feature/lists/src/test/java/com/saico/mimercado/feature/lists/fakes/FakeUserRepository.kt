package com.saico.mimercado.feature.lists.fakes

import com.saico.mimercado.core.domain.repository.UserRepository
import com.saico.mimercado.core.model.AuthUser
import com.saico.mimercado.core.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeUserRepository : UserRepository {
    val userProfileState = MutableStateFlow<UserProfile?>(
        UserProfile(uid = "user_123", email = "test@example.com", displayName = "Jorge", householdId = "house_123")
    )

    override suspend fun getOrCreateUserProfile(authUser: AuthUser): Result<UserProfile> {
        val profile = UserProfile(uid = authUser.uid, email = authUser.email, displayName = authUser.displayName, householdId = "house_123")
        userProfileState.value = profile
        return Result.success(profile)
    }

    override fun observeUserProfile(uid: String): Flow<UserProfile?> = userProfileState

    override suspend fun updateHouseholdId(uid: String, householdId: String): Result<Unit> {
        userProfileState.value = userProfileState.value?.copy(householdId = householdId)
        return Result.success(Unit)
    }
}
