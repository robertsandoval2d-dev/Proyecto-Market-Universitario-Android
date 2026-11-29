package com.market.univpe.feature.business.domain.usecases

import com.market.univpe.feature.business.domain.models.Product
import com.market.univpe.feature.business.domain.repositories.ProductRepository
import javax.inject.Inject

class CreateProductUseCase @Inject constructor(
    private val productRepository: ProductRepository,
    private val getMyBusinessUseCase: GetMyBusinessUseCase
) {
    suspend operator fun invoke(product: Product): Result<Product> {
        val validationResult = validateProductRules(product)
        if (validationResult.isFailure) return Result.failure(validationResult.exceptionOrNull()!!)

        // Aseguramos que el producto se cree bajo el negocio correcto
        val business = getMyBusinessUseCase().getOrElse { return Result.failure(it) }
            ?: return Result.failure(Exception("No se encontró el negocio asociado"))

        val productToCreate = product.copy(
            businessId = business.id,
            businessName = business.name
        )

        return productRepository.createProduct(productToCreate)
    }

    private fun validateProductRules(product: Product): Result<Unit> {
        if (product.name.isBlank()) {
            return Result.failure(Exception("El nombre del producto es obligatorio"))
        }
        if (product.price <= 0) {
            return Result.failure(Exception("El precio debe ser mayor que S/ 0.00"))
        }
        if (product.price > MAX_PRODUCT_PRICE) {
            return Result.failure(Exception("El precio no puede exceder los S/ ${MAX_PRODUCT_PRICE.toInt()}"))
        }
        if ((product.stock ?: 0) < 0) {
            return Result.failure(Exception("El stock no puede ser un número negativo"))
        }
        if ((product.stock ?: 0) > MAX_PRODUCT_STOCK) {
            return Result.failure(Exception("El stock no puede superar las $MAX_PRODUCT_STOCK unidades"))
        }
        return Result.success(Unit)
    }

    companion object {
        const val MAX_PRODUCT_PRICE = 5000.0 // S/ 5,000 límite máximo en el marketplace universitario
        const val MAX_PRODUCT_STOCK = 1000   // Máximo 1,000 unidades por ítem
    }
}
