package com.saico.mimercado.feature.lists.fakes

import com.saico.mimercado.core.domain.repository.FavoriteRepository
import com.saico.mimercado.core.model.Product
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeFavoriteRepository : FavoriteRepository {
    val favoritesState = MutableStateFlow<List<Product>>(
        listOf(
            Product(id = "fav_1", upc = "111", nombre = "Leche Entera", categoria = "Lácteos")
        )
    )

    override fun getFavorites(): Flow<List<Product>> = favoritesState

    override suspend fun toggleFavorite(product: Product) {
        if (favoritesState.value.any { it.id == product.id }) {
            favoritesState.value = favoritesState.value.filterNot { it.id == product.id }
        } else {
            favoritesState.value = favoritesState.value + product
        }
    }

    override fun isFavorite(productId: String): Flow<Boolean> {
        return favoritesState.map { list -> list.any { it.id == productId } }
    }

    override suspend fun saveCustomProduct(product: Product) {
        favoritesState.value = favoritesState.value + product
    }

    override suspend fun getCustomProduct(productId: String): Result<Product?> {
        val found = favoritesState.value.find { it.id == productId }
        return Result.success(found)
    }

    override suspend fun deleteCustomProduct(productId: String): Result<Unit> {
        favoritesState.value = favoritesState.value.filterNot { it.id == productId }
        return Result.success(Unit)
    }
}
