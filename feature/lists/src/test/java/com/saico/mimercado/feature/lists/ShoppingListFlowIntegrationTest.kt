package com.saico.mimercado.feature.lists

import com.saico.mimercado.core.domain.usecase.lists.*
import com.saico.mimercado.core.model.CartItem
import com.saico.mimercado.core.model.ListCoverTheme
import com.saico.mimercado.feature.lists.fakes.FakeShoppingListRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListFlowIntegrationTest {

    private lateinit var fakeListRepo: FakeShoppingListRepository

    private lateinit var createListUseCase: CreateShoppingListUseCase
    private lateinit var observeListsUseCase: ObserveShoppingListsUseCase
    private lateinit var addListItemUseCase: AddListItemUseCase
    private lateinit var updateListItemQuantityUseCase: UpdateListItemQuantityUseCase
    private lateinit var removeListItemUseCase: RemoveListItemUseCase
    private lateinit var observeListItemsUseCase: ObserveListItemsUseCase
    private lateinit var deleteListUseCase: DeleteShoppingListUseCase

    @Before
    fun setUp() {
        fakeListRepo = FakeShoppingListRepository()

        createListUseCase = CreateShoppingListUseCase(fakeListRepo)
        observeListsUseCase = ObserveShoppingListsUseCase(fakeListRepo)
        addListItemUseCase = AddListItemUseCase(fakeListRepo)
        updateListItemQuantityUseCase = UpdateListItemQuantityUseCase(fakeListRepo)
        removeListItemUseCase = RemoveListItemUseCase(fakeListRepo)
        observeListItemsUseCase = ObserveListItemsUseCase(fakeListRepo)
        deleteListUseCase = DeleteShoppingListUseCase(fakeListRepo)
    }

    @Test
    fun fullListLifecycle_integrationFlow() = runTest {
        val householdId = "house_test"

        // 1. Crear una nueva lista de compras personalizada
        val theme = ListCoverTheme(colorStart = "#EC4899", colorEnd = "#8B5CF6", icon = "celebration")
        val createResult = createListUseCase(householdId, "Fiesta de Graduación", theme, "user_1")
        assertTrue(createResult.isSuccess)
        val createdListId = createResult.getOrThrow()

        // 2. Observar que la lista aparezca en el resumen del hogar
        val lists = observeListsUseCase(householdId).first()
        val createdSummary = lists.find { it.id == createdListId }
        assertNotNull(createdSummary)
        assertEquals("Fiesta de Graduación", createdSummary?.name)

        // 3. Agregar productos a la lista recién creada
        val item1 = CartItem(itemId = "item_1", nombre = "Torta de Chocolate", cantidad = 1)
        val item2 = CartItem(itemId = "item_2", nombre = "Refrescos", cantidad = 2)
        addListItemUseCase(householdId, createdListId, item1)
        addListItemUseCase(householdId, createdListId, item2)

        // 4. Observar los ítems almacenados en tiempo real
        val itemsAfterAdd = observeListItemsUseCase(householdId, createdListId).first()
        assertEquals(2, itemsAfterAdd.size)
        assertTrue(itemsAfterAdd.any { it.nombre == "Torta de Chocolate" })

        // 5. Actualizar la cantidad de Refrescos de 2 a 5
        updateListItemQuantityUseCase(householdId, createdListId, "item_2", 5)
        val itemsAfterUpdate = observeListItemsUseCase(householdId, createdListId).first()
        val updatedItem2 = itemsAfterUpdate.find { it.itemId == "item_2" }
        assertEquals(5, updatedItem2?.cantidad)

        // 6. Eliminar Torta de Chocolate de la lista
        removeListItemUseCase(householdId, createdListId, "item_1")
        val itemsAfterRemove = observeListItemsUseCase(householdId, createdListId).first()
        assertEquals(1, itemsAfterRemove.size)
        assertEquals("Refrescos", itemsAfterRemove.first().nombre)

        // 7. Eliminar la lista personalizada completa
        deleteListUseCase(householdId, createdListId)
        val finalLists = observeListsUseCase(householdId).first()
        assertNull(finalLists.find { it.id == createdListId })
    }
}
