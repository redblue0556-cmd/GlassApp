package com.glassapp.overlay.overlay

import kotlin.math.hypot
import kotlin.math.roundToInt

data class ClampedWindowBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)

object OverlayMath {

    fun clampWindowBounds(
        x: Int,
        y: Int,
        widthPx: Int,
        heightPx: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        minWidthPx: Int,
        minHeightPx: Int,
        maxWidthPx: Int,
        maxHeightPx: Int,
        safeTopPx: Int = 24,
        safeBottomPx: Int = 48
    ): ClampedWindowBounds {
        val safeMaxW = maxWidthPx.coerceAtLeast(minWidthPx).coerceAtMost(screenWidthPx)
        val safeMaxH = maxHeightPx.coerceAtLeast(minHeightPx).coerceAtMost(screenHeightPx - safeTopPx)

        val clampedW = widthPx.coerceIn(minWidthPx.coerceAtMost(safeMaxW), safeMaxW)
        val clampedH = heightPx.coerceIn(minHeightPx.coerceAtMost(safeMaxH), safeMaxH)

        val maxX = (screenWidthPx - clampedW).coerceAtLeast(0)
        val maxY = (screenHeightPx - clampedH - safeBottomPx).coerceAtLeast(safeTopPx)

        val clampedX = x.coerceIn(0, maxX)
        val clampedY = y.coerceIn(safeTopPx, maxY)

        return ClampedWindowBounds(
            x = clampedX,
            y = clampedY,
            width = clampedW,
            height = clampedH
        )
    }

    fun computeEdgeSnapTargetX(
        currentX: Int,
        bubbleWidthPx: Int,
        screenWidthPx: Int,
        edgeMarginPx: Int
    ): Int {
        val center = currentX + bubbleWidthPx / 2
        return if (center < screenWidthPx / 2) {
            edgeMarginPx
        } else {
            (screenWidthPx - bubbleWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        }
    }

    fun isInsideDismissTarget(
        dragCenterX: Float,
        dragCenterY: Float,
        targetCenterX: Float,
        targetCenterY: Float,
        hitRadiusPx: Float
    ): Boolean {
        return hypot(dragCenterX - targetCenterX, dragCenterY - targetCenterY) <= hitRadiusPx
    }

    fun evaluateCalculatorExpression(rawExpression: String): String {
        val sanitized = rawExpression
            .replace('×', '*')
            .replace('÷', '/')
            .replace(',', '.')
            .filter { !it.isWhitespace() }

        if (sanitized.isEmpty()) return "0"

        return try {
            val parser = ExpressionParser(sanitized)
            val result = parser.parseExpression()
            if (parser.hasRemaining()) {
                "Error"
            } else if (result.isNaN() || result.isInfinite()) {
                "Error"
            } else {
                val longVal = result.toLong()
                if (result == longVal.toDouble()) {
                    longVal.toString()
                } else {
                    val rounded = (result * 1_000_000.0).roundToInt() / 1_000_000.0
                    rounded.toString().trimEnd('0').trimEnd('.')
                }
            }
        } catch (_: Exception) {
            "Error"
        }
    }

    private class ExpressionParser(private val input: String) {
        private var pos = 0

        fun hasRemaining(): Boolean = pos < input.length

        fun parseExpression(): Double {
            var value = parseTerm()
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> {
                        pos++
                        value += parseTerm()
                    }
                    '-' -> {
                        pos++
                        value -= parseTerm()
                    }
                    else -> return value
                }
            }
            return value
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (pos < input.length) {
                when (input[pos]) {
                    '*' -> {
                        pos++
                        value *= parseFactor()
                    }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        value /= divisor
                    }
                    '%' -> {
                        pos++
                        value %= parseFactor()
                    }
                    else -> return value
                }
            }
            return value
        }

        private fun parseFactor(): Double {
            if (pos < input.length && input[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (pos < input.length && input[pos] == '-') {
                pos++
                return -parseFactor()
            }
            if (pos < input.length && input[pos] == '(') {
                pos++
                val value = parseExpression()
                if (pos < input.length && input[pos] == ')') pos++
                return value
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                pos++
            }
            if (start == pos) throw IllegalArgumentException("Unexpected character")
            return input.substring(start, pos).toDouble()
        }
    }
}
