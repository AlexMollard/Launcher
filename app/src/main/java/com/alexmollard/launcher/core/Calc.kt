package com.alexmollard.launcher.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Search-bar maths: + − × ÷ * / ( ) and postfix %. Plain numbers are not sums, so "42" stays an app search. */
object Calc {
    fun evaluate(input: String): Double? {
        val text = input.replace('×', '*').replace('÷', '/').replace('−', '-').replace(',', '.').filterNot(Char::isWhitespace)
        if (text.isEmpty() || text.length > 80 || text.none { it in "+-*/%" } || text.any { it !in "0123456789.+-*/%()" }) return null
        if (text.all { it.isDigit() || it == '.' || it == '-' } && text.lastIndexOf('-') <= 0) return null
        return runCatching { Parser(text).run { val v = sum(); if (pos != text.length) null else v } }.getOrNull()?.takeIf { it.isFinite() }
    }

    /** Up to ten significant digits, no trailing zeros, no exponent for everyday sizes. */
    fun format(value: Double): String {
        val rounded = BigDecimal(value).round(MathContext(10, RoundingMode.HALF_EVEN)).stripTrailingZeros()
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) "0" else rounded.toPlainString()
    }

    private class Parser(val s: String) {
        var pos = 0
        fun sum(): Double {
            var v = product()
            while (pos < s.length && s[pos] in "+-") { val op = s[pos++]; val r = product(); v = if (op == '+') v + r else v - r }
            return v
        }
        fun product(): Double {
            var v = unary()
            while (pos < s.length && s[pos] in "*/") { val op = s[pos++]; val r = unary(); v = if (op == '*') v * r else v / r }
            return v
        }
        fun unary(): Double = if (pos < s.length && s[pos] == '-') { pos++; -unary() } else if (pos < s.length && s[pos] == '+') { pos++; unary() } else percent()
        fun percent(): Double {
            var v = atom()
            while (pos < s.length && s[pos] == '%') { pos++; v /= 100 }
            return v
        }
        fun atom(): Double {
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = sum()
                require(pos < s.length && s[pos] == ')')
                pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            require(pos > start)
            return s.substring(start, pos).toDouble()
        }
    }
}
