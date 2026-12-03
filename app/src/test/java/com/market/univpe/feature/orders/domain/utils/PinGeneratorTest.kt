package com.market.univpe.feature.orders.domain.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinGeneratorTest {

    @Test
    fun `generate siempre produce exactamente 4 digitos numericos`() {
        repeat(500) {
            val pin = PinGenerator.generate()
            assertEquals("Longitud esperada de 4 caracteres para '$pin'", 4, pin.length)
            assertTrue("Todos los caracteres deben ser dígitos en '$pin'", pin.all { it.isDigit() })
            assertTrue(PinGenerator.isValidFormat(pin))
        }
    }

    @Test
    fun `isValidFormat valida correctamente entradas validas e invalidas`() {
        assertTrue(PinGenerator.isValidFormat("0042"))
        assertTrue(PinGenerator.isValidFormat("9876"))

        assertFalse(PinGenerator.isValidFormat(""))
        assertFalse(PinGenerator.isValidFormat("123"))
        assertFalse(PinGenerator.isValidFormat("12345"))
        assertFalse(PinGenerator.isValidFormat("12A4"))
        assertFalse(PinGenerator.isValidFormat("12 4"))
    }
}
