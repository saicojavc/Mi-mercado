package com.saico.mimercado.feature.lists

import com.saico.mimercado.core.domain.usecase.auth.ObserveUserProfileUseCase
import com.saico.mimercado.core.domain.usecase.household.ObserveHouseholdMembersUseCase
import com.saico.mimercado.core.domain.usecase.lists.*
import com.saico.mimercado.feature.lists.fakes.FakeAuthRepository
import com.saico.mimercado.feature.lists.fakes.FakeHouseholdRepository
import com.saico.mimercado.feature.lists.fakes.FakeShoppingListRepository
import com.saico.mimercado.feature.lists.fakes.FakeUserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var fakeAuthRepo: FakeAuthRepository
    private lateinit var fakeUserRepo: FakeUserRepository
    private lateinit var fakeHouseholdRepo: FakeHouseholdRepository
    private lateinit var fakeListRepo: FakeShoppingListRepository

    private lateinit var viewModel: ShoppingListsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        fakeAuthRepo = FakeAuthRepository()
        fakeUserRepo = FakeUserRepository()
        fakeHouseholdRepo = FakeHouseholdRepository()
        fakeListRepo = FakeShoppingListRepository()

        val shoppingListUseCases = ShoppingListUseCases(
            observeLists = ObserveShoppingListsUseCase(fakeListRepo),
            observeList = ObserveShoppingListUseCase(fakeListRepo),
            observeListItems = ObserveListItemsUseCase(fakeListRepo),
            createList = CreateShoppingListUseCase(fakeListRepo),
            renameList = RenameShoppingListUseCase(fakeListRepo),
            deleteList = DeleteShoppingListUseCase(fakeListRepo),
            ensureMainList = EnsureMainListUseCase(fakeListRepo),
            addListItem = AddListItemUseCase(fakeListRepo),
            updateListItemQuantity = UpdateListItemQuantityUseCase(fakeListRepo),
            removeListItem = RemoveListItemUseCase(fakeListRepo)
        )

        viewModel = ShoppingListsViewModel(
            authRepository = fakeAuthRepo,
            observeUserProfileUseCase = ObserveUserProfileUseCase(fakeUserRepo),
            observeHouseholdMembersUseCase = ObserveHouseholdMembersUseCase(fakeHouseholdRepo),
            shoppingListUseCases = shoppingListUseCases
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun viewModelInitialization_loadsListsAndMembersForHousehold() = runTest {
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals("house_123", state.householdId)
        assertEquals(1, state.lists.size)
        assertEquals("Principal", state.lists.first().name)
        assertEquals(1, state.members.size)
    }

    @Test
    fun deleteList_removesListFromRepository() = runTest {
        testScheduler.advanceUntilIdle()

        viewModel.deleteList("main")
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.lists.isEmpty())
    }
}
