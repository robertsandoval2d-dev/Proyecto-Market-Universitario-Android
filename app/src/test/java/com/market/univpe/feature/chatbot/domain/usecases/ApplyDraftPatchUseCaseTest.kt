package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.business.domain.models.ItemType
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.domain.models.DraftField
import com.market.univpe.feature.chatbot.domain.models.ProductDraftPatch
import com.market.univpe.feature.chatbot.domain.policy.ProductDraftValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplyDraftPatchUseCaseTest {

    private val apply = ApplyDraftPatchUseCase(ProductDraftValidator())

    @Test
    fun `parche nulo solo valida el borrador actual`() {
        val result = apply(ProductDraft(name = "Polo"), null)
        assertEquals("Polo", result.draft.name)
        assertFalse(result.isComplete)
    }

    @Test
    fun `fusiona campos nuevos sin perder los anteriores`() {
        val first = apply(ProductDraft(), ProductDraftPatch(name = "Polo Sistemas", price = 25.0))
        val second = apply(first.draft, ProductDraftPatch(stock = 12))

        assertEquals("Polo Sistemas", second.draft.name)
        assertEquals(25.0, second.draft.price!!, 0.0)
        assertEquals(12, second.draft.stock)
    }

    @Test
    fun `stock sin tipo infiere PRODUCTO`() {
        val result = apply(ProductDraft(), ProductDraftPatch(name = "Polo Sistemas", stock = 5))
        assertEquals(ItemType.PRODUCT, result.draft.type)
    }

    @Test
    fun `servicio descarta el stock`() {
        val result = apply(
            ProductDraft(stock = 5, type = ItemType.PRODUCT),
            ProductDraftPatch(type = ItemType.SERVICE)
        )
        assertNull(result.draft.stock)
    }

    @Test
    fun `categoria invalida en el parche NO pisa una categoria valida previa`() {
        val current = ProductDraft(name = "Polo Sistemas", categoryId = "ROPA_MERCH")
        val result = apply(current, ProductDraftPatch(categoryId = "CATEGORIA_FALSA"))
        assertEquals("ROPA_MERCH", result.draft.categoryId)
    }

    @Test
    fun `categoria valida del parche reemplaza a la anterior`() {
        val current = ProductDraft(name = "Polo Sistemas", categoryId = "ROPA_MERCH")
        val result = apply(current, ProductDraftPatch(categoryId = "deportes_fitness"))
        assertEquals("DEPORTES_FITNESS", result.draft.categoryId)
    }

    @Test
    fun `precio invalido conserva el anterior y reporta el error`() {
        val current = ProductDraft(name = "Polo Sistemas", price = 25.0)
        val result = apply(current, ProductDraftPatch(price = 99999.0))
        assertEquals(25.0, result.draft.price!!, 0.0)
        assertTrue(DraftField.PRICE in result.fieldErrors)
    }

    @Test
    fun `nombre invalido conserva el anterior`() {
        val current = ProductDraft(name = "Polo Sistemas")
        val result = apply(current, ProductDraftPatch(name = "x"))
        assertEquals("Polo Sistemas", result.draft.name)
        assertTrue(DraftField.NAME in result.fieldErrors)
    }

    @Test
    fun `clearFields permite borrar un campo`() {
        val current = ProductDraft(name = "Polo Sistemas", price = 25.0, categoryId = "ROPA_MERCH")
        val result = apply(
            current,
            ProductDraftPatch(clearFields = setOf(DraftField.PRICE, DraftField.CATEGORY))
        )
        assertNull(result.draft.price)
        assertNull(result.draft.categoryId)
        assertEquals("Polo Sistemas", result.draft.name)
        assertTrue(DraftField.PRICE in result.missingFields)
    }

    @Test
    fun `clearFields se aplica antes de los valores nuevos`() {
        val current = ProductDraft(name = "Polo Sistemas", price = 25.0)
        val result = apply(
            current,
            ProductDraftPatch(price = 30.0, clearFields = setOf(DraftField.PRICE))
        )
        assertEquals(30.0, result.draft.price!!, 0.0)
    }

    @Test
    fun `sugiere etiquetas a partir del nombre y la descripcion`() {
        val result = apply(
            ProductDraft(),
            ProductDraftPatch(
                name = "Polos estampados",
                description = "Polos de algodón talla M",
                categoryId = "ROPA_MERCH"
            )
        )
        assertEquals(listOf("Polos"), result.draft.tags)
    }

    @Test
    fun `sin coincidencias no se sugieren etiquetas`() {
        val result = apply(
            ProductDraft(),
            ProductDraftPatch(name = "Artículo único", description = "Sin relación alguna", categoryId = "ROPA_MERCH")
        )
        assertTrue(result.draft.tags.isEmpty())
    }

    @Test
    fun `borrador completo se marca como completo`() {
        val result = apply(
            ProductDraft(),
            ProductDraftPatch(
                name = "Polo Sistemas",
                description = "Polo de algodón con logo de la facultad.",
                price = 25.0,
                type = ItemType.PRODUCT,
                stock = 10
            )
        )
        assertTrue(result.isComplete)
        assertTrue(result.missingFields.isEmpty())
    }

    @Test
    fun `parche solo con clearFields no se considera vacio`() {
        assertFalse(ProductDraftPatch(clearFields = setOf(DraftField.NAME)).isEmpty())
        assertTrue(ProductDraftPatch().isEmpty())
    }
}
