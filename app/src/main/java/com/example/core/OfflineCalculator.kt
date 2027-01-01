package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Kotlin safe recursive-descent mathematical evaluator for Offline Basic Mode.
 * Supports +, -, ×, ÷, *, /, ^, %, parentheses, pi, e, sqrt(), sin(), cos(), tan(), log(), ln().
 * Never uses dynamic code execution or eval.
 */
object OfflineCalculator {

    data class CalcResult(
        val success: Boolean,
        val formatted: String,
        val error: String? = null
    )

    fun evaluate(rawExpression: String): CalcResult {
        val cleaned = rawExpression
            .trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")
            .replace(",", "")
            .replace(Regex("\\s+"), "")

        if (cleaned.isEmpty()) {
            return CalcResult(success = false, formatted = "", error = "Enter an expression")
        }
        if (cleaned.length > 200) {
            return CalcResult(success = false, formatted = "", error = "Expression too long")
        }

        return try {
            val parser = Parser(cleaned)
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) {
                CalcResult(success = false, formatted = "", error = "Undefined math result")
            } else {
                CalcResult(success = true, formatted = formatNumber(value))
            }
        } catch (e: IllegalArgumentException) {
            CalcResult(success = false, formatted = "", error = e.message ?: "Invalid expression")
        } catch (_: Exception) {
            CalcResult(success = false, formatted = "", error = "Invalid expression")
        }
    }

    private fun formatNumber(value: Double): String {
        val normalized = if (kotlin.math.abs(value) < 1e-12) 0.0 else value
        val bd = BigDecimal.valueOf(normalized).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = bd.toPlainString()
        return if (plain.length > 18) String.format("%.8g", normalized) else plain
    }

    private class Parser(private val src: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < src.length) src[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < src.length) {
                throw IllegalArgumentException("Unexpected symbol '${src[pos]}'")
            }
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw IllegalArgumentException("Cannot divide by zero")
                        x /= divisor
                    }
                    eat('%'.code) -> x /= 100.0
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
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing closing ')'")
                }
                ch in '0'.code..'9'.code || ch == '.'.code -> {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = src.substring(startPos, pos).toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid number")
                }
                ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code -> {
                    while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                    val name = src.substring(startPos, pos).lowercase()
                    x = when (name) {
                        "pi" -> Math.PI
                        "e" -> Math.E
                        else -> {
                            val arg = parseFactor()
                            when (name) {
                                "sqrt" -> {
                                    if (arg < 0) throw IllegalArgumentException("Square root of negative number")
                                    sqrt(arg)
                                }
                                "sin" -> sin(Math.toRadians(arg))
                                "cos" -> cos(Math.toRadians(arg))
                                "tan" -> tan(Math.toRadians(arg))
                                "log" -> {
                                    if (arg <= 0) throw IllegalArgumentException("Log requires positive number")
                                    log10(arg)
                                }
                                "ln" -> {
                                    if (arg <= 0) throw IllegalArgumentException("ln requires positive number")
                                    ln(arg)
                                }
                                else -> throw IllegalArgumentException("Unknown function '$name'")
                            }
                        }
                    }
                }
                else -> throw IllegalArgumentException("Invalid syntax")
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }
    }
}
