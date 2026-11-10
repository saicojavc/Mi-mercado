package com.saico.mimercado.feature.lists.fakes

import com.saico.mimercado.core.domain.repository.ShoppingListRepository
import com.saico.mimercado.core.model.CartItem
import com.saico.mimercado.core.model.ListCoverTheme
import com.saico.mimercado.core.model.ShoppingList
import com.saico.mimercado.core.model.ShoppingListSummary
import com.saico.mimercado.core.model.ShoppingListType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeShoppingListRepository : ShoppingListRepository {

    val listsState = MutableStateFlow<List<ShoppingListSummary>>(
        listOf(
            ShoppingListSummary(id = "main", name = "Principal", type = ShoppingListType.MAIN, coverTheme = ListCoverTheme(), itemCount = 2)
        )
    )

    val itemsState = MutableStateFlow<Map<String, List<CartItem>>>(
        mapOf(
            "main" to listOf(
                CartItem(itemId = "i1", nombre = "Leche", cantidad = 2),
                CartItem(itemId = "i2", nombre = "Pan", cantidad = 1)
            )
        )
    )

    override fun observeLists(householdId: String): Flow<List<ShoppingListSummary>> = listsState

    override fun observeList(householdId: String, listId: String): Flow<ShoppingList?> {
        return listsState.map { summaries ->
            summaries.find { it.id == listId }?.let { summary ->
                ShoppingList(
                    id = summary.id,
                    householdId = householdId,
                    name = summary.name,
                    type = summary.type,
                    coverTheme = summary.coverTheme
                )
            }
        }
    }

    override suspend fun createList(
        householdId: String,
        name: String,
        coverTheme: ListCoverTheme,
        createdBy: String
    ): Result<String> {
        val newId = "list_${System.currentTimeMillis()}"
        val newList = ShoppingListSummary(id = newId, name = name, type = ShoppingListType.CUSTOM, coverTheme = coverTheme, itemCount = 0)
        listsState.value = listsState.value + newList
        return Result.success(newId)
    }

    override suspend fun renameList(householdId: String, listId: String, name: String): Result<Unit> {
        listsState.value = listsState.value.map {
            if (it.id == listId) it.copy(name = name) else it
        }
        return Result.success(Unit)
    }

    override suspend fun deleteList(householdId: String, listId: String): Result<Unit> {
        listsState.value = listsState.value.filterNot { it.id == listId }
        return Result.success(Unit)
    }

    override suspend fun ensureMainListExists(householdId: String, createdBy: String): Result<String> {
        return Result.success("main")
    }

    override fun observeListItems(householdId: String, listId: String): Flow<List<CartItem>> {
        return itemsState.map { it[listId] ?: emptyList() }
    }

    override suspend fun addListItem(householdId: String, listId: String, item: CartItem): Result<Unit> {
        val currentMap = itemsState.value.toMutableMap()
        val currentItems = (currentMap[listId] ?: emptyList()) + item
        currentMap[listId] = currentItems
        itemsState.value = currentMap
        return Result.success(Unit)
    }

    override suspend fun updateListItemQuantity(
        householdId: String,
        listId: String,
        itemId: String,
        newQuantity: Int
    ): Result<Unit> {
        val currentMap = itemsState.value.toMutableMap()
        val currentItems = (currentMap[listId] ?: emptyList()).mapNotNull { item ->
            if (item.itemId == itemId) {
                if (newQuantity <= 0) null else item.copy(cantidad = newQuantity)
            } else item
        }
        currentMap[listId] = currentItems
        itemsState.value = currentMap
        return Result.success(Unit)
    }

    override suspend fun removeListItem(householdId: String, listId: String, itemId: String): Result<Unit> {
        val currentMap = itemsState.value.toMutableMap()
        val currentItems = (currentMap[listId] ?: emptyList()).filterNot { it.itemId == itemId }
        currentMap[listId] = currentItems
        itemsState.value = currentMap
        return Result.success(Unit)
    }

    override suspend fun clearListItems(householdId: String, listId: String): Result<Unit> {
        val currentMap = itemsState.value.toMutableMap()
        currentMap[listId] = emptyList()
        itemsState.value = currentMap
        return Result.success(Unit)
    }
}
