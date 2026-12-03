package com.market.univpe.feature.orders.domain.meetup

import java.security.MessageDigest
import java.security.SecureRandom

object DeliveryPinManager {

    private val secureRandom = SecureRandom()

    /**
     * Genera un PIN numérico aleatorio de 4 dígitos (0000 - 9999).
     */
    fun generatePin(): String {
        val number = secureRandom.nextInt(10_000)
        return number.toString().padStart(4, '0')
    }

    /**
     * Genera una sal aleatoria en hexadecimal de 16 bytes.
     */
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Calcula SHA-256(orderId + ":" + salt + ":" + pin).
     */
    fun hashPin(orderId: String, pin: String, salt: String): String {
        val payload = "$orderId:$salt:${pin.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Compara en tiempo constante el PIN ingresado por el vendedor contra el hash almacenado.
     */
    fun verifyPin(orderId: String, inputPin: String, expectedHash: String, salt: String): Boolean {
        if (inputPin.length != 4 || expectedHash.isBlank() || salt.isBlank()) return false
        val candidateHash = hashPin(orderId, inputPin, salt)
        return MessageDigest.isEqual(
            candidateHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}