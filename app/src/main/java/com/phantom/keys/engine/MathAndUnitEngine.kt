package com.phantom.keys.engine

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure offline Instant Math Solver & Unit Converter triggered by trailing `=`.
 * Supports arithmetic expressions (e.g. `4850*3=`, `sqrt(144)=`, `500+15%=`)
 * and unit conversions (`10km=`, `5kg=`, `37c=`, `6ft=`, `2l=`, `2048mb=`).
 */
object MathAndUnitEngine {

    data class SmartResult(
        val sourceExpression: String,
        val displayResult: String,
        val insertValue: String,
        val secondaryDisplay: String? = null,
        val isUnitConversion: Boolean = false
    )

    private val UNIT_REGEX = Regex("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([a-zA-Z]{1,4})\\s*=\\s*$")
    private val PERCENT_ADD_REGEX = Regex("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([+-])\\s*(-?\\d+(?:\\.\\d+)?)\\s*%\\s*=\\s*$")
    private val MATH_CHARS_REGEX = Regex("^[0-9+\\-*/×÷^().%\\s]*(?:sqrt\\([^)]+\\)[0-9+\\-*/×÷^().%\\s]*)*=$", RegexOption.IGNORE_CASE)

    fun evaluateFromTrailingText(textBeforeCursor: String): SmartResult? {
        if (!textBeforeCursor.endsWith("=")) return null

        // Extract the candidate token/expression right before cursor
        val candidate = extractCandidate(textBeforeCursor) ?: return null
        return evaluateExpression(candidate)
    }

    fun evaluateExpression(raw: String): SmartResult? {
        val trimmed = raw.trim()
        if (!trimmed.endsWith("=") || trimmed.length < 2) return null

        // 1. Check unit conversion first (e.g., 10km=, 5kg=, 37c=)
        UNIT_REGEX.matchEntire(trimmed)?.let { match ->
            val value = match.groupValues[1].toDoubleOrNull() ?: return null
            val unit = match.groupValues[2].lowercase()
            return convertUnit(trimmed, value, unit)
        }

        // 2. Check percentage math (e.g., 500+15%=)
        PERCENT_ADD_REGEX.matchEntire(trimmed)?.let { match ->
            val base = match.groupValues[1].toDoubleOrNull() ?: return null
            val op = match.groupValues[2]
            val pct = match.groupValues[3].toDoubleOrNull() ?: return null
            val result = if (op == "+") base + (base * pct / 100.0) else base - (base * pct / 100.0)
            val fmt = formatNumber(result)
            return SmartResult(
                sourceExpression = trimmed,
                displayResult = "= $fmt",
                insertValue = fmt,
                secondaryDisplay = "${formatNumber(base * pct / 100.0)} delta"
            )
        }

        // 3. Standard arithmetic expression
        val body = trimmed.dropLast(1)
            .replace("×", "*")
            .replace("÷", "/")
            .replace(" ", "")

        // Allow only if there is at least one operator or function call (avoid triggering on plain "5=")
        val hasOperator = body.any { it in "+-*/^%" } || body.contains("sqrt", ignoreCase = true)
        if (!hasOperator) return null
        if (!MATH_CHARS_REGEX.matches(trimmed.replace(" ", ""))) return null

        return try {
            val value = RecursiveParser(body).parse()
            if (value.isNaN() || value.isInfinite()) null
            else {
                val formatted = formatNumber(value)
                SmartResult(
                    sourceExpression = trimmed,
                    displayResult = "= $formatted",
                    insertValue = formatted
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractCandidate(textBeforeCursor: String): String? {
        val window = if (textBeforeCursor.length > 64) {
            textBeforeCursor.takeLast(64)
        } else {
            textBeforeCursor
        }
        // Take the contiguous tail after whitespace, colon, comma, or semicolon
        val start = window.indexOfLast { it == ' ' || it == '\n' || it == '\t' || it == ':' || it == ',' || it == ';' }
        val candidate = if (start >= 0) window.substring(start + 1) else window
        return candidate.ifBlank { null }
    }

    private fun convertUnit(source: String, value: Double, unit: String): SmartResult? {
        return when (unit) {
            // Length
            "km" -> SmartResult(source, "${formatNumber(value * 0.621371)} mi", "${formatNumber(value * 0.621371)} mi", "${formatNumber(value * 1000)} m", true)
            "mi" -> SmartResult(source, "${formatNumber(value * 1.609344)} km", "${formatNumber(value * 1.609344)} km", "${formatNumber(value * 5280)} ft", true)
            "m" -> SmartResult(source, "${formatNumber(value * 3.28084)} ft", "${formatNumber(value * 3.28084)} ft", "${formatNumber(value * 100)} cm", true)
            "cm" -> SmartResult(source, "${formatNumber(value / 2.54)} in", "${formatNumber(value / 2.54)} in", "${formatNumber(value * 10)} mm", true)
            "mm" -> SmartResult(source, "${formatNumber(value / 25.4)} in", "${formatNumber(value / 25.4)} in", "${formatNumber(value / 10)} cm", true)
            "ft" -> SmartResult(source, "${formatNumber(value * 0.3048)} m", "${formatNumber(value * 0.3048)} m", "${formatNumber(value * 12)} in", true)
            "in" -> SmartResult(source, "${formatNumber(value * 2.54)} cm", "${formatNumber(value * 2.54)} cm", "${formatNumber(value * 25.4)} mm", true)

            // Weight
            "kg" -> SmartResult(source, "${formatNumber(value * 2.204623)} lb", "${formatNumber(value * 2.204623)} lb", "${formatNumber(value * 1000)} g", true)
            "g" -> SmartResult(source, "${formatNumber(value * 0.035274)} oz", "${formatNumber(value * 0.035274)} oz", "${formatNumber(value / 1000)} kg", true)
            "lb", "lbs" -> SmartResult(source, "${formatNumber(value * 0.453592)} kg", "${formatNumber(value * 0.453592)} kg", "${formatNumber(value * 16)} oz", true)
            "oz" -> SmartResult(source, "${formatNumber(value * 28.3495)} g", "${formatNumber(value * 28.3495)} g", "${formatNumber(value / 16)} lb", true)

            // Temperature
            "c" -> SmartResult(source, "${formatNumber(value * 9.0 / 5.0 + 32.0)} °F", "${formatNumber(value * 9.0 / 5.0 + 32.0)}°F", "${formatNumber(value + 273.15)} K", true)
            "f" -> SmartResult(source, "${formatNumber((value - 32.0) * 5.0 / 9.0)} °C", "${formatNumber((value - 32.0) * 5.0 / 9.0)}°C", "${formatNumber((value - 32.0) * 5.0 / 9.0 + 273.15)} K", true)
            "k" -> SmartResult(source, "${formatNumber(value - 273.15)} °C", "${formatNumber(value - 273.15)}°C", "${formatNumber((value - 273.15) * 9.0 / 5.0 + 32.0)} °F", true)

            // Volume
            "l" -> SmartResult(source, "${formatNumber(value * 0.264172)} gal", "${formatNumber(value * 0.264172)} gal", "${formatNumber(value * 1000)} ml", true)
            "ml" -> SmartResult(source, "${formatNumber(value * 0.033814)} fl oz", "${formatNumber(value * 0.033814)} fl oz", "${formatNumber(value / 1000)} L", true)
            "gal" -> SmartResult(source, "${formatNumber(value * 3.78541)} L", "${formatNumber(value * 3.78541)} L", null, true)

            // Data size
            "kb" -> SmartResult(source, "${formatNumber(value / 1024.0)} MB", "${formatNumber(value / 1024.0)} MB", null, true)
            "mb" -> SmartResult(source, "${formatNumber(value / 1024.0)} GB", "${formatNumber(value / 1024.0)} GB", "${formatNumber(value * 1024.0)} KB", true)
            "gb" -> SmartResult(source, "${formatNumber(value / 1024.0)} TB", "${formatNumber(value / 1024.0)} TB", "${formatNumber(value * 1024.0)} MB", true)
            "tb" -> SmartResult(source, "${formatNumber(value * 1024.0)} GB", "${formatNumber(value * 1024.0)} GB", null, true)

            else -> null
        }
    }

    private fun formatNumber(value: Double): String {
        val bd = BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros()
        return bd.toPlainString()
    }

    private class RecursiveParser(private val input: String) {
        private var pos = -1
        private var ch = 0

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < input.length) throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            return x
        }

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x / d
                    }
                    eat('%'.code) -> x % parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            when {
                eat('('.code) -> {
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
                }
                ch in '0'.code..'9'.code || ch == '.'.code -> {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = input.substring(startPos, pos).toDouble()
                }
                ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code -> {
                    while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                    val fn = input.substring(startPos, pos).lowercase()
                    x = parseFactor()
                    x = when (fn) {
                        "sqrt" -> sqrt(x)
                        else -> throw IllegalArgumentException("Unknown function: $fn")
                    }
                }
                else -> throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }
    }
}
