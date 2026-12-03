package com.market.univpe.feature.orders.domain.utils

import java.security.SecureRandom

object PinGenerator {
    private val secureRandom = SecureRandom()

    fun generate(): String {
        val number = secureRandom.nextInt(10_000)
        return String.format("%04d", number)
    }

    fun isValidFormat(pin: String): Boolean {
        return pin.length == 4 && pin.all { it.isDigit() }
    }
}