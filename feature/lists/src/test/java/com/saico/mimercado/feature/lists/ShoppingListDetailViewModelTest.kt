package com.saico.mimercado.feature.lists

import androidx.lifecycle.SavedStateHandle
import com.saico.mimercado.core.domain.repository.ImageSearchRepository
import com.saico.mimercado.core.domain.repository.ProductImageResult
import com.saico.mimercado.core.domain.repository.ProductRepository
import com.saico.mimercado.core.domain.usecase.auth.ObserveUserProfileUseCase
import com.saico.mimercado.core.domain.usecase.household.ObserveHouseholdMembersUseCase
import com.saico.mimercado.core.domain.usecase.lists.*
import com.saico.mimercado.core.domain.usecase.products.*
import com.saico.mimercado.core.model.Product
import com.saico.mimercado.core.model.ProductDetails
import com.saico.mimercado.feature.lists.fakes.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var fakeAuthRepo: FakeAuthRepository
    private lateinit var fakeUserRepo: FakeUserRepository
    private lateinit var fakeHouseholdRepo: FakeHouseholdRepository
    private lateinit var fakeListRepo: FakeShoppingListRepository
    private lateinit var fakeFavRepo: FakeFavoriteRepository

    private lateinit var viewModel: ShoppingListDetailViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        fakeAuthRepo = FakeAuthRepository()
        fakeUserRepo = FakeUserRepository()
        fakeHouseholdRepo = FakeHouseholdRepository()
        fakeListRepo = FakeShoppingListRepository()
        fakeFavRepo = FakeFavoriteRepository()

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

        val productsUseCases = ProductsUseCases(
            getProducts = GetProductsUseCase(
                object : ProductRepository {
                    override suspend fun getProducts(category: String?, searchQuery: String?, store: String?, page: Int): Result<List<Product>> = Result.success(emptyList())
                    override suspend fun getProductDetails(fdcId: String): Result<ProductDetails> = Result.failure(Exception())
                }
            ),
            getProductDetails = GetProductDetailsUseCase(
                object : ProductRepository {
                    override suspend fun getProducts(category: String?, searchQuery: String?, store: String?, page: Int): Result<List<Product>> = Result.success(emptyList())
                    override suspend fun getProductDetails(fdcId: String): Result<ProductDetails> = Result.failure(Exception())
                }
            ),
            toggleFavorite = ToggleFavoriteUseCase(fakeFavRepo),
            getFavorites = GetFavoritesUseCase(fakeFavRepo),
            isFavorite = IsFavoriteUseCase(fakeFavRepo),
            createCustomProduct = CreateCustomProductUseCase(fakeFavRepo),
            getCustomProduct = GetCustomProductUseCase(fakeFavRepo),
            deleteCustomProduct = DeleteCustomProductUseCase(fakeFavRepo),
            searchProductImages = SearchProductImagesUseCase(
                object : ImageSearchRepository {
                    override suspend fun searchImages(query: String): Result<List<ProductImageResult>> = Result.success(emptyList())
                }
            )
        )

        val savedStateHandle = SavedStateHandle(mapOf("listId" to "main"))

        viewModel = ShoppingListDetailViewModel(
            savedStateHandle = savedStateHandle,
            authRepository = fakeAuthRepo,
            observeUserProfileUseCase = ObserveUserProfileUseCase(fakeUserRepo),
            observeHouseholdMembersUseCase = ObserveHouseholdMembersUseCase(fakeHouseholdRepo),
            shoppingListUseCases = shoppingListUseCases,
            productsUseCases = productsUseCases
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun viewModelInitialization_loadsListDetailsAndItems() = runTest {
        testScheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("main", state.list?.id)
        assertEquals(2, state.items.size)
    }

    @Test
    fun confirmQuickAdd_addsItemToRepositoryAndClearsInput() = runTest {
        testScheduler.advanceUntilIdle()

        viewModel.onQuickAddTextChanged("Queso Fresco")
        viewModel.confirmQuickAdd()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.quickAddText)
        assertNotNull(state.toastMessage)
        assertEquals(3, state.items.size)
        assertTrue(state.items.any { it.nombre == "Queso Fresco" })
    }

    @Test
    fun updateQuantity_removesItemWhenQuantityIsZero() = runTest {
        testScheduler.advanceUntilIdle()

        viewModel.updateQuantity("i1", 0)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.items.size)
        assertFalse(state.items.any { it.itemId == "i1" })
    }

    @Test
    fun addProductToList_incrementsQuantityIfProductAlreadyInList() = runTest {
        testScheduler.advanceUntilIdle()

        val product = Product(id = "i1", upc = "", nombre = "Leche", categoria = "Lácteos")
        viewModel.addProductToList(product)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        val item = state.items.find { it.nombre == "Leche" }
        assertNotNull(item)
        assertEquals(3, item?.cantidad)
    }
}
