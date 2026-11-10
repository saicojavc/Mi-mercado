package com.saico.mimercado.feature.lists.fakes

import com.saico.mimercado.core.domain.repository.HouseholdRepository
import com.saico.mimercado.core.model.Household
import com.saico.mimercado.core.model.HouseholdMember
import com.saico.mimercado.core.model.MemberRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeHouseholdRepository : HouseholdRepository {
    val householdState = MutableStateFlow(
        Household(id = "house_123", name = "Los García", joinCode = "123456", ownerUid = "user_123")
    )
    val membersState = MutableStateFlow(
        listOf(
            HouseholdMember(uid = "user_123", displayName = "Jorge", role = MemberRole.ADULT)
        )
    )

    override suspend fun createHousehold(name: String, ownerUid: String): Result<String> {
        householdState.value = Household(id = "house_123", name = name, joinCode = "123456", ownerUid = ownerUid)
        return Result.success("house_123")
    }

    override suspend fun updateHouseholdName(householdId: String, name: String): Result<Unit> {
        householdState.value = householdState.value.copy(name = name)
        return Result.success(Unit)
    }

    override fun observeHousehold(householdId: String): Flow<Household> = householdState

    override fun observeMembers(householdId: String): Flow<List<HouseholdMember>> = membersState

    override suspend fun updateMemberRole(householdId: String, uid: String, role: MemberRole): Result<Unit> {
        membersState.value = membersState.value.map {
            if (it.uid == uid) it.copy(role = role) else it
        }
        return Result.success(Unit)
    }

    override suspend fun updateMemberAvatar(householdId: String, uid: String, avatarIcon: String): Result<Unit> {
        membersState.value = membersState.value.map {
            if (it.uid == uid) it.copy(avatarIcon = avatarIcon) else it
        }
        return Result.success(Unit)
    }

    override suspend fun regenerateJoinCode(householdId: String): Result<String> {
        householdState.value = householdState.value.copy(joinCode = "654321")
        return Result.success("654321")
    }
}
