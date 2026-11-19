package com.saico.mimercado.core.network.datasource

import android.util.Log
import com.saico.mimercado.core.domain.datasource.RemoteProductDataSource
import com.saico.mimercado.core.model.Product
import com.saico.mimercado.core.model.ProductDetails
import com.saico.mimercado.core.network.BuildConfig
import com.saico.mimercado.core.network.api.OffApiService
import com.saico.mimercado.core.network.api.USDAFoodDataService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.Locale
import javax.inject.Inject

class RemoteProductDataSourceImpl @Inject constructor(
    private val usdaService: USDAFoodDataService,
    private val offService: OffApiService
) : RemoteProductDataSource {

    private val effectiveApiKey: String
        get() = BuildConfig.USDA_API_KEY.ifBlank { "DEMO_KEY" }

    override suspend fun getProducts(query: String, page: Int): Result<List<Product>> = coroutineScope {
        try {
            val usdaResponse = usdaService.searchFoods(
                apiKey = effectiveApiKey,
                query = query,
                dataType = "Branded",
                page = page
            )
            
            val products = usdaResponse.foods.map { dto ->
                async {
                    val upc = dto.gtinUpc ?: ""
                    var imageUrl = ""
                    
                    if (upc.isNotBlank()) {
                        try {
                            val offResponse = offService.getProductMetadata(upc)
                            if (offResponse.status == 1) {
                                imageUrl = offResponse.product?.imageFrontUrl ?: offResponse.product?.imageUrl ?: ""
                            }
                        } catch (e: Exception) {
                            Log.w("RemoteProduct", "OFF metadata error for UPC $upc: ${e.message}")
                        }
                    }

                    Product(
                        id = dto.fdcId.toString(),
                        upc = upc,
                        nombre = dto.description.formatTitleCase(),
                        categoria = dto.foodCategory ?: "General",
                        imageUrl = imageUrl,
                        brands = dto.brandOwner?.formatTitleCase() ?: "Generico"
                    )
                }
            }.awaitAll()
            
            Result.success(products)
        } catch (e: Exception) {
            Log.e("RemoteProduct", "USDA searchFoods error for query '$query': ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun getProductDetails(fdcId: String): Result<ProductDetails> = coroutineScope {
        try {
            val dto = usdaService.getFoodDetails(fdcId, effectiveApiKey)
            val upc = dto.gtinUpc ?: ""
            
            val imageUrlAsync = async {
                var url = ""
                if (upc.isNotBlank()) {
                    try {
                        val offResponse = offService.getProductMetadata(upc)
                        if (offResponse.status == 1) {
                            url = offResponse.product?.imageFrontUrl ?: offResponse.product?.imageUrl ?: ""
                        }
                    } catch (e: Exception) {
                        Log.w("RemoteProduct", "OFF metadata error for fdcId $fdcId: ${e.message}")
                    }
                }
                url
            }

            val imageUrl = imageUrlAsync.await()
            
            val details = ProductDetails(
                id = dto.fdcId.toString(),
                upc = upc,
                name = dto.description.formatTitleCase(),
                brand = dto.brandOwner?.formatTitleCase() ?: "Generico",
                category = dto.foodCategory ?: "General",
                imageUrl = imageUrl,
                ingredients = dto.ingredients ?: "Sin ingredientes especificados",
                nutrients = mapOf(
                    "Calorías" to (dto.labelNutrients?.calories?.value ?: 0.0),
                    "Proteína" to (dto.labelNutrients?.protein?.value ?: 0.0),
                    "Grasas" to (dto.labelNutrients?.fat?.value ?: 0.0),
                    "Carbohidratos" to (dto.labelNutrients?.carbohydrates?.value ?: 0.0),
                    "Sodio" to (dto.labelNutrients?.sodium?.value ?: 0.0)
                )
            )
            Result.success(details)
        } catch (e: Exception) {
            Log.e("RemoteProduct", "USDA getFoodDetails error for fdcId '$fdcId': ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun String.formatTitleCase(): String {
        return try {
            this.lowercase(Locale.US)
                .split(" ")
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                }
        } catch (e: Exception) {
            this
        }
    }
}
