package com.example

import com.phantom.keys.data.security.OtpDetector
import com.phantom.keys.engine.LocalDictionaryEngine
import com.phantom.keys.engine.MathAndUnitEngine
import com.phantom.keys.engine.SecretComboTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhantomEnginesTest {

    @Test
    fun mathEngine_evaluatesArithmeticAndPercent() {
        val mul = MathAndUnitEngine.evaluateFromTrailingText("total 4850*3=")
        assertNotNull(mul)
        assertEquals("14550", mul?.insertValue)

        val sqrtRes = MathAndUnitEngine.evaluateExpression("sqrt(144)=")
        assertEquals("12", sqrtRes?.insertValue)

        val pctRes = MathAndUnitEngine.evaluateExpression("500+15%=")
        assertEquals("575", pctRes?.insertValue)

        // Plain number without operator must not trigger
        assertNull(MathAndUnitEngine.evaluateExpression("42="))
    }

    @Test
    fun mathEngine_convertsUnitsOffline() {
        val km = MathAndUnitEngine.evaluateExpression("10km=")
        assertNotNull(km)
        assertTrue(km!!.isUnitConversion)
        assertTrue(km.displayResult.contains("6.2137"))

        val kg = MathAndUnitEngine.evaluateExpression("5kg=")
        assertNotNull(kg)
        assertTrue(kg!!.displayResult.contains("11.0231"))

        val temp = MathAndUnitEngine.evaluateExpression("37c=")
        assertNotNull(temp)
        assertTrue(temp!!.displayResult.contains("98.6"))

        val data = MathAndUnitEngine.evaluateExpression("2048mb=")
        assertNotNull(data)
        assertEquals("2 GB", data?.insertValue)
    }

    @Test
    fun otpDetector_flagsCodesAndIgnoresYears() {
        assertTrue(OtpDetector.isOtp("482910"))
        assertTrue(OtpDetector.isOtp("Your verification code is 771234"))
        assertTrue(OtpDetector.isOtp("G-849201"))
        assertFalse(OtpDetector.isOtp("2026"))
        assertFalse(OtpDetector.isOtp("Meeting tomorrow at noon"))
    }

    @Test
    fun localDictionary_supportsEnglishAndRomanUrdu() {
        val ur = LocalDictionaryEngine.suggest("assal", null, emptyList())
        assertTrue(ur.any { it.equals("assalam", ignoreCase = true) })

        val next = LocalDictionaryEngine.suggest("", "kya", emptyList())
        assertTrue(next.any { it.contains("haal", ignoreCase = true) })

        val custom = LocalDictionaryEngine.suggest("phan", null, listOf("PhantomVault"))
        assertEquals("PhantomVault", custom.first())
    }

    @Test
    fun secretCombo_triggersAndResetsOnTimeout() {
        val tracker = SecretComboTracker(idleResetMs = 1_000L)
        assertFalse(tracker.onText("*", "*#*77", nowMs = 100L))
        assertFalse(tracker.onText("#", "*#*77", nowMs = 200L))
        assertFalse(tracker.onText("*", "*#*77", nowMs = 300L))
        assertFalse(tracker.onText("7", "*#*77", nowMs = 400L))
        assertTrue(tracker.onText("7", "*#*77", nowMs = 500L))

        // After timeout, partial buffer resets
        assertFalse(tracker.onText("*#*7", "*#*77", nowMs = 1_000L))
        assertFalse(tracker.onText("7", "*#*77", nowMs = 5_000L))
    }
}
