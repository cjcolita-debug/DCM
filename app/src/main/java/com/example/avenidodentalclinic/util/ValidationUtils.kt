package com.example.avenidodentalclinic.util

import java.util.Locale
import kotlin.math.round

object ValidationUtils {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun roundToCents(amount: Double): Double {
        if (amount.isNaN() || amount.isInfinite()) return 0.0
        return round(amount * 100.0) / 100.0
    }

    fun isValidEmail(email: String): Boolean {
        return EMAIL_REGEX.matches(email.trim())
    }

    fun isValidPhone(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        return digits.length in 10..13
    }

    fun isValidPassword(password: String): Boolean {
        return password.length >= 6
    }

    fun formatCurrency(amount: Double): String {
        return "₱${String.format(Locale.getDefault(), "%,.2f", roundToCents(amount))}"
    }

    fun calculateNetTotal(amount: Double, discount: Double): Double {
        val cleanAmount = roundToCents(amount.coerceAtLeast(0.0))
        val cleanDiscount = roundToCents(discount.coerceAtLeast(0.0))
        return roundToCents((cleanAmount - cleanDiscount).coerceAtLeast(0.0))
    }

    fun calculateBalance(total: Double, amountPaid: Double): Double {
        val cleanTotal = roundToCents(total.coerceAtLeast(0.0))
        val cleanPaid = roundToCents(amountPaid.coerceAtLeast(0.0))
        return roundToCents((cleanTotal - cleanPaid).coerceAtLeast(0.0))
    }

    fun determinePaymentStatus(total: Double, amountPaid: Double): String {
        val cleanTotal = roundToCents(total.coerceAtLeast(0.0))
        val cleanPaid = roundToCents(amountPaid.coerceAtLeast(0.0))
        return when {
            cleanTotal <= 0.0 -> "PAID"
            cleanPaid >= cleanTotal -> "PAID"
            cleanPaid > 0.0 -> "PARTIALLY_PAID"
            else -> "UNPAID"
        }
    }

    fun toDisplayPaymentStatus(status: String): String {
        return when (status.uppercase(Locale.ROOT)) {
            "PAID" -> "Paid"
            "PARTIALLY_PAID", "PARTIALLY PAID" -> "Partially Paid"
            else -> "Unpaid"
        }
    }
}
