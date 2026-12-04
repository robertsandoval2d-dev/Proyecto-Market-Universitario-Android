package com.market.univpe.feature.business.domain.usecases

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.Product
import com.market.univpe.feature.business.domain.repositories.ProductRepository
import javax.inject.Inject

class UpdateProductUseCase @Inject constructor(
    private val productRepository: ProductRepository,
    private val getMyBusinessUseCase: GetMyBusinessUseCase
) {
    suspend operator fun invoke(product: Product): Result<Unit> {
        if (product.id.isBlank()) {
            return Result.failure(Exception("ID de producto inválido"))
        }

        val validationResult = validateProductRules(product)
        if (validationResult.isFailure) return Result.failure(validationResult.exceptionOrNull()!!)

        // Validación de seguridad: el usuario solo puede actualizar productos de su propio negocio
        val business = getMyBusinessUseCase().getOrElse { return Result.failure(it) }
            ?: return Result.failure(Exception("No se encontró el negocio asociado"))

        // Verificamos que el producto exista y pertenezca al negocio del usuario
        val existingProduct = productRepository.getProduct(product.id).getOrElse { null }
            ?: return Result.failure(Exception("El producto no existe"))

        if (existingProduct.businessId != business.id) {
            return Result.failure(Exception("No tienes permisos para modificar este producto"))
        }

        // Aseguramos que el businessId y businessName sean correctos, conservamos métricas y metadatos intactos y calculamos isAvailable
        val isAvailable = if (product.type == ItemType.PRODUCT.name) ((product.stock ?: 0) > 0) else true
        val reservedStockToKeep = product.reservedStock ?: existingProduct.reservedStock ?: 0

        val productToUpdate = product.copy(
            businessId = business.id,
            businessName = business.name,
            reservedStock = reservedStockToKeep,
            salesCount = existingProduct.salesCount,
            views = existingProduct.views,
            createdAt = existingProduct.createdAt,
            isAvailable = isAvailable
        )

        return productRepository.updateProduct(productToUpdate)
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
