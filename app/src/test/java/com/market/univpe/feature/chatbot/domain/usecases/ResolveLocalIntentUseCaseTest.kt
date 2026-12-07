package com.market.univpe.feature.chatbot.domain.usecases

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResolveLocalIntentUseCaseTest {

    private val resolve = ResolveLocalIntentUseCase()

    @Test
    fun `entrada vacia o en blanco no resuelve nada`() {
        assertNull(resolve(""))
        assertNull(resolve("   "))
    }

    @Test
    fun `quiero buscar con dos puntos extrae la consulta`() {
        assertEquals(LocalIntent.Search("casaca negra"), resolve("Quiero buscar: casaca negra"))
    }

    @Test
    fun `quiero buscar sin dos puntos tambien extrae la consulta`() {
        assertEquals(LocalIntent.Search("calculadora"), resolve("quiero buscar calculadora"))
    }

    @Test
    fun `quiero buscar vacio responde localmente sin llamar al LLM`() {
        assertEquals(LocalIntent.SearchPrompt, resolve("Quiero buscar:"))
        assertEquals(LocalIntent.SearchPrompt, resolve("Quiero buscar:   "))
    }

    @Test
    fun `consulta larga se recorta en lugar de enviarse al LLM`() {
        val long = "casaca ".repeat(30).trim()
        val intent = resolve("Quiero buscar: $long")
        assertTrue(intent is LocalIntent.Search)
        val query = (intent as LocalIntent.Search).query
        assertTrue(query.length <= 60)
        assertTrue(query.startsWith("casaca"))
    }

    @Test
    fun `buscarme no se confunde con el prefijo de busqueda`() {
        assertNull(resolve("Quiero buscarme un cuarto cerca"))
    }

    @Test
    fun `quiero publicar sin dos puntos conserva todo el texto`() {
        assertEquals(
            LocalIntent.PublishStart("mi laptop a S/ 1500"),
            resolve("Quiero publicar mi laptop a S/ 1500")
        )
    }

    @Test
    fun `quiero publicar con dos puntos en medio no descarta el texto previo`() {
        assertEquals(
            LocalIntent.PublishStart("una laptop: Lenovo i5"),
            resolve("Quiero publicar una laptop: Lenovo i5")
        )
    }

    @Test
    fun `quiero publicar del chip sin detalle da texto inicial vacio`() {
        assertEquals(LocalIntent.PublishStart(""), resolve("Quiero publicar: "))
    }

    @Test
    fun `descripcion con y sin tilde extrae las notas`() {
        assertEquals(LocalIntent.DraftDescription("polo azul"), resolve("Descripción: polo azul"))
        assertEquals(LocalIntent.DraftDescription("polo azul"), resolve("descripcion: polo azul"))
    }

    @Test
    fun `descripcion sin notas va al LLM`() {
        assertNull(resolve("Descripción:"))
    }

    @Test
    fun `pedidos activos en varias formulaciones`() {
        assertEquals(LocalIntent.ActiveOrders, resolve("Mis pedidos activos"))
        assertEquals(LocalIntent.ActiveOrders, resolve("ver mis pedidos"))
        assertEquals(LocalIntent.ActiveOrders, resolve("¿Estado de mi pedido?"))
    }

    @Test
    fun `como hacer una orden`() {
        assertEquals(LocalIntent.HowToOrder, resolve("¿Cómo hacer una orden?"))
        assertEquals(LocalIntent.HowToOrder, resolve("como compro un producto"))
    }

    @Test
    fun `puntos seguros`() {
        assertEquals(LocalIntent.SafePoints, resolve("¿Dónde me encuentro con el vendedor?"))
        assertEquals(LocalIntent.SafePoints, resolve("puntos seguros de entrega"))
    }

    @Test
    fun `texto libre va al LLM`() {
        assertNull(resolve("hola, qué tal"))
    }
}
