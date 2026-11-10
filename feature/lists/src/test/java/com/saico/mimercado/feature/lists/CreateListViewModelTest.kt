package com.saico.mimercado.feature.lists

import com.saico.mimercado.core.domain.usecase.auth.ObserveUserProfileUseCase
import com.saico.mimercado.core.domain.usecase.lists.*
import com.saico.mimercado.core.model.ListCoverTheme
import com.saico.mimercado.feature.lists.fakes.FakeAuthRepository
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
class CreateListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var fakeAuthRepo: FakeAuthRepository
    private lateinit var fakeUserRepo: FakeUserRepository
    private lateinit var fakeListRepo: FakeShoppingListRepository

    private lateinit var viewModel: CreateListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        fakeAuthRepo = FakeAuthRepository()
        fakeUserRepo = FakeUserRepository()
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

        viewModel = CreateListViewModel(
            authRepository = fakeAuthRepo,
            observeUserProfileUseCase = ObserveUserProfileUseCase(fakeUserRepo),
            shoppingListUseCases = shoppingListUseCases
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun createListWithEmptyName_showsErrorInState() = runTest {
        viewModel.onNameChanged("")
        viewModel.createList()

        val state = viewModel.uiState.value
        assertEquals("El nombre de la lista no puede estar vacío", state.error)
        assertFalse(state.isSaved)
    }

    @Test
    fun createListWithValidName_createsListInRepositoryAndSetsIsSavedTrue() = runTest {
        viewModel.onNameChanged("Fiesta de Cumpleaños")
        val theme = ListCoverTheme(colorStart = "#EC4899", colorEnd = "#8B5CF6", icon = "celebration")
        viewModel.onThemeSelected(theme)

        viewModel.createList()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSaved)
        assertFalse(state.isSaving)
        assertNull(state.error)

        val created = fakeListRepo.listsState.value.find { it.name == "Fiesta de Cumpleaños" }
        assertNotNull(created)
        assertEquals("celebration", created?.coverTheme?.icon)
    }
}
