package com.market.univpe.feature.chatbot.domain.policy

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.DraftField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductDraftValidatorTest {

    private val validator = ProductDraftValidator()

    private fun completeProduct() = ProductDraft(
        name = "Polo Facultad",
        description = "Polo de algodón estampado con el logo.",
        price = 25.0,
        type = ItemType.PRODUCT,
        stock = 10
    )

    @Test
    fun `borrador completo de producto es valido`() {
        val result = validator.validate(completeProduct())
        assertTrue(result.isComplete)
        assertTrue(result.errors.isEmpty())
        assertTrue(result.missingFields.isEmpty())
    }

    @Test
    fun `borrador vacio reporta campos faltantes en orden`() {
        val result = validator.validate(ProductDraft())
        assertFalse(result.isComplete)
        assertEquals(
            listOf(DraftField.NAME, DraftField.TYPE, DraftField.PRICE, DraftField.DESCRIPTION),
            result.missingFields
        )
    }

    @Test
    fun `producto sin stock lo marca como faltante`() {
        val result = validator.validate(completeProduct().copy(stock = null))
        assertEquals(listOf(DraftField.STOCK), result.missingFields)
    }

    @Test
    fun `servicio ignora el stock y no lo exige`() {
        val result = validator.validate(completeProduct().copy(type = ItemType.SERVICE, stock = 50))
        assertTrue(result.isComplete)
        assertNull(result.validatedDraft.stock)
    }

    @Test
    fun `nombre demasiado corto genera error y se descarta`() {
        val result = validator.validate(completeProduct().copy(name = "ab"))
        assertTrue(DraftField.NAME in result.errors)
        assertNull(result.validatedDraft.name)
    }

    @Test
    fun `descripcion demasiado larga genera error`() {
        val result = validator.validate(completeProduct().copy(description = "x".repeat(281)))
        assertTrue(DraftField.DESCRIPTION in result.errors)
    }

    @Test
    fun `precio fuera de rango genera error con limites derivados de la politica`() {
        val low = validator.validate(completeProduct().copy(price = 0.05))
        val high = validator.validate(completeProduct().copy(price = 5000.01))
        assertEquals("El precio debe estar entre S/ 0.10 y S/ 5000.00.", low.errors[DraftField.PRICE])
        assertTrue(DraftField.PRICE in high.errors)
    }

    @Test
    fun `precio NaN e infinito se rechazan`() {
        assertTrue(DraftField.PRICE in validator.validate(completeProduct().copy(price = Double.NaN)).errors)
        assertTrue(DraftField.PRICE in validator.validate(completeProduct().copy(price = Double.POSITIVE_INFINITY)).errors)
    }

    @Test
    fun `precio se redondea a dos decimales`() {
        val result = validator.validate(completeProduct().copy(price = 12.345))
        assertEquals(12.35, result.validatedDraft.price!!, 0.0001)
    }

    @Test
    fun `stock fuera de rango genera error`() {
        assertTrue(DraftField.STOCK in validator.validate(completeProduct().copy(stock = 0)).errors)
        assertTrue(DraftField.STOCK in validator.validate(completeProduct().copy(stock = 1001)).errors)
    }

    @Test
    fun `categoria valida se normaliza y desconocida se descarta sin error`() {
        val ok = validator.validate(completeProduct().copy(categoryId = "ropa_merch"))
        assertEquals("ROPA_MERCH", ok.validatedDraft.categoryId)

        val unknown = validator.validate(completeProduct().copy(categoryId = "NO_EXISTE"))
        assertNull(unknown.validatedDraft.categoryId)
        assertTrue(unknown.errors.isEmpty())
    }

    @Test
    fun `solo se conservan etiquetas permitidas por la categoria y maximo tres`() {
        val draft = completeProduct().copy(
            categoryId = "ROPA_MERCH",
            tags = listOf("Polos", "Casacas", "Buzos", "Gorras", "Etiqueta inventada")
        )
        val tags = validator.validate(draft).validatedDraft.tags
        assertEquals(listOf("Polos", "Casacas", "Buzos"), tags)
    }

    @Test
    fun `sin categoria no hay etiquetas`() {
        val tags = validator.validate(completeProduct().copy(tags = listOf("Polos"))).validatedDraft.tags
        assertTrue(tags.isEmpty())
    }
}
