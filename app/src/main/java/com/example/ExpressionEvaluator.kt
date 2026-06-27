package com.example

import kotlin.math.*

class ExpressionEvaluator(private val isRadians: Boolean = false) {

    fun evaluate(expression: String): Double {
        if (expression.isBlank()) return 0.0
        val cleaned = preprocess(expression)
        return Parser(cleaned, isRadians).parse()
    }

    private fun preprocess(expr: String): String {
        return expr
            .replace("×", "*")
            .replace("÷", "/")
            .replace("π", "3.141592653589793")
            .replace("e", "2.718281828459045")
    }

    private class Parser(private val src: String, private val isRadians: Boolean) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < src.length) src[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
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
                throw RuntimeException("Unexpected character: " + ch.toChar())
            }
            return x
        }

        // Expression = Term | Expression + Term | Expression - Term
        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                if (eat('+'.code)) x += parseTerm() // addition
                else if (eat('-'.code)) x -= parseTerm() // subtraction
                else break
            }
            return x
        }

        // Term = Factor | Term * Factor | Term / Factor
        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                if (eat('*'.code)) x *= parseFactor() // multiplication
                else if (eat('/'.code)) {
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    x /= divisor // division
                } else break
            }
            return x
        }

        // Factor = +Factor | -Factor | (Expression) | Number | Function Factor | Factor ^ Factor
        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor() // unary plus
            if (eat('-'.code)) return -parseFactor() // unary minus

            var x: Double
            val startPos = this.pos
            if (eat('('.code)) { // parentheses
                x = parseExpression()
                eat(')'.code)
            } else if ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) { // numbers
                while ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) nextChar()
                val strValue = src.substring(startPos, this.pos)
                x = strValue.toDoubleOrNull() ?: throw RuntimeException("Invalid number: $strValue")
            } else if (ch >= 'a'.code && ch <= 'z'.code) { // functions
                while (ch >= 'a'.code && ch <= 'z'.code) nextChar()
                val func = src.substring(startPos, this.pos)
                
                // Keep parsing the factor inside function
                x = parseFactor()
                x = when (func) {
                    "sqrt" -> {
                        if (x < 0) throw RuntimeException("Square root of negative number")
                        sqrt(x)
                    }
                    "sin" -> {
                        val angle = if (isRadians) x else Math.toRadians(x)
                        sin(angle)
                    }
                    "cos" -> {
                        val angle = if (isRadians) x else Math.toRadians(x)
                        cos(angle)
                    }
                    "tan" -> {
                        val angle = if (isRadians) x else Math.toRadians(x)
                        tan(angle)
                    }
                    "log" -> {
                        if (x <= 0) throw RuntimeException("Log of non-positive number")
                        log10(x)
                    }
                    "ln" -> {
                        if (x <= 0) throw RuntimeException("Ln of non-positive number")
                        ln(x)
                    }
                    "abs" -> abs(x)
                    else -> throw RuntimeException("Unknown function: $func")
                }
            } else {
                throw RuntimeException("Unexpected: " + (if (ch == -1) "EOF" else ch.toChar().toString()))
            }

            // Handle percentage post-fix '%'
            while (eat('%'.code)) {
                x /= 100.0
            }

            // Handle factorial post-fix '!'
            while (eat('!'.code)) {
                x = factorial(x)
            }

            // Handle exponentiation '^'
            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }

            return x
        }

        private fun factorial(n: Double): Double {
            if (n < 0.0) throw RuntimeException("Factorial of negative")
            if (n != floor(n)) throw RuntimeException("Factorial of decimal")
            val intN = n.toInt()
            if (intN > 170) return Double.POSITIVE_INFINITY
            var res = 1.0
            for (i in 2..intN) {
                res *= i
            }
            return res
        }
    }
}
