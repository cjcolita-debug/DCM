package com.example.avenidodentalclinic

import com.example.avenidodentalclinic.domain.model.DentalChart
import com.example.avenidodentalclinic.domain.model.Tooth
import com.example.avenidodentalclinic.domain.model.ToothStatus
import com.example.avenidodentalclinic.util.ValidationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationUtilsTest {

    @Test
    fun emailValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(ValidationUtils.isValidEmail("dentist@avenidoclinic.com"))
        assertTrue(ValidationUtils.isValidEmail("  staff.one+clinic@example.ph  "))
        assertFalse(ValidationUtils.isValidEmail(""))
        assertFalse(ValidationUtils.isValidEmail("not-an-email"))
        assertFalse(ValidationUtils.isValidEmail("user@domain"))
    }

    @Test
    fun phoneValidation_checksPhilippineAndStandardLengths() {
        assertTrue(ValidationUtils.isValidPhone("09171234567"))
        assertTrue(ValidationUtils.isValidPhone("+63 917 123 4567"))
        assertTrue(ValidationUtils.isValidPhone("9171234567"))
        assertFalse(ValidationUtils.isValidPhone("12345"))
        assertFalse(ValidationUtils.isValidPhone(""))
    }

    @Test
    fun passwordValidation_requiresAtLeastSixChars() {
        assertTrue(ValidationUtils.isValidPassword("123456"))
        assertFalse(ValidationUtils.isValidPassword("12345"))
        assertFalse(ValidationUtils.isValidPassword(""))
    }

    @Test
    fun roundToCents_handlesFloatingPointDriftAndNonFiniteValues() {
        assertEquals(0.30, ValidationUtils.roundToCents(0.1 + 0.2), 0.0001)
        assertEquals(1499.99, ValidationUtils.roundToCents(1499.994), 0.0001)
        assertEquals(1500.00, ValidationUtils.roundToCents(1499.996), 0.0001)
        assertEquals(0.0, ValidationUtils.roundToCents(Double.NaN), 0.0001)
        assertEquals(0.0, ValidationUtils.roundToCents(Double.POSITIVE_INFINITY), 0.0001)
    }

    @Test
    fun billingCalculations_preventNegativeTotalsAndBalances() {
        assertEquals(1000.0, ValidationUtils.calculateNetTotal(1500.0, 500.0), 0.001)
        assertEquals(0.0, ValidationUtils.calculateNetTotal(1000.0, 2000.0), 0.001)
        assertEquals(0.0, ValidationUtils.calculateNetTotal(-100.0, 50.0), 0.001)

        assertEquals(500.0, ValidationUtils.calculateBalance(1500.0, 1000.0), 0.001)
        assertEquals(0.0, ValidationUtils.calculateBalance(1000.0, 1500.0), 0.001)

        // Sequential partial payments reach exact zero without float drift
        val total = ValidationUtils.calculateNetTotal(1500.30, 0.10)
        val afterFirst = ValidationUtils.calculateBalance(total, 500.10)
        val afterSecond = ValidationUtils.calculateBalance(afterFirst, 1000.10)
        assertEquals(0.0, afterSecond, 0.0001)
    }

    @Test
    fun paymentStatusDetermination_returnsAccurateStatuses() {
        assertEquals("UNPAID", ValidationUtils.determinePaymentStatus(1000.0, 0.0))
        assertEquals("PARTIALLY_PAID", ValidationUtils.determinePaymentStatus(1000.0, 400.0))
        assertEquals("PAID", ValidationUtils.determinePaymentStatus(1000.0, 1000.0))
        assertEquals("PAID", ValidationUtils.determinePaymentStatus(0.0, 0.0))

        assertEquals("Paid", ValidationUtils.toDisplayPaymentStatus("PAID"))
        assertEquals("Partially Paid", ValidationUtils.toDisplayPaymentStatus("PARTIALLY_PAID"))
        assertEquals("Unpaid", ValidationUtils.toDisplayPaymentStatus("UNPAID"))
    }

    @Test
    fun dentalChartMerge_preservesSavedTeethAcrossAll32Positions() {
        val savedChart = DentalChart(
            patientId = "p1",
            teeth = listOf(
                Tooth(number = 14, status = ToothStatus.CAVITY, notes = "Occlusal decay"),
                Tooth(number = 32, status = ToothStatus.EXTRACTED, notes = "Impacted wisdom tooth")
            )
        )
        val savedMap = savedChart.teeth.associateBy { it.number }
        val merged = (1..32).map { num ->
            savedMap[num] ?: Tooth(number = num, status = ToothStatus.HEALTHY)
        }

        assertEquals(32, merged.size)
        assertEquals(ToothStatus.CAVITY, merged[13].status)
        assertEquals("Occlusal decay", merged[13].notes)
        assertEquals(ToothStatus.EXTRACTED, merged[31].status)
        assertEquals(ToothStatus.HEALTHY, merged[0].status)
    }
}
