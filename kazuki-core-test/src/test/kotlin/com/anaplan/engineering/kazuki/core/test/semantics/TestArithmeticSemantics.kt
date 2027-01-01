package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import kotlin.math.floor
import kotlin.math.truncate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * VDM's div, rem and mod, which the manual says are /, % and mod. They differ from one another when the signs of the
 * operands do, so every combination of signs is covered.
 */
class TestArithmeticSemantics {

    private val dividends = -12L..12L
    private val divisors = (-5L..5L).filter { it != 0L }

    private fun forEachPair(check: (integer, integer) -> Unit) =
        dividends.forEach { x -> divisors.forEach { y -> check(x, y) } }

    /** x div y is the quotient rounded towards zero. */
    @Test
    fun div() = forEachPair { x, y -> assertEquals(truncate(x.toDouble() / y).toLong(), x / y, "$x div $y") }

    /** x mod y is x - y * floor(x / y), so takes the sign of y. */
    @Test
    fun mod() = forEachPair { x, y ->
        val result = x.mod(y)
        assertEquals(x - y * floor(x.toDouble() / y).toLong(), result, "$x mod $y")
        assertEquals(true, if (y > 0) result in 0 until y else result in (y + 1)..0, "$x mod $y")
    }

    /** x rem y is x - y * (x div y), so takes the sign of x. */
    @Test
    fun rem() = forEachPair { x, y ->
        val result = x % y
        assertEquals(x - y * truncate(x.toDouble() / y).toLong(), result, "$x rem $y")
        assertEquals(true, if (x >= 0) result >= 0 else result <= 0, "$x rem $y")
    }

    @Test
    fun differingSigns() {
        assertEquals(-2L, -7L / 3L)
        assertEquals(-1L, -7L % 3L)
        assertEquals(2L, (-7L).mod(3L))
        assertEquals(-2L, 7L.mod(-3L))
    }

    @Test
    fun natural() = (0uL..12uL).forEach { x ->
        (1uL..5uL).forEach { y ->
            assertEquals(x, (x / y) * y + x % y)
            assertEquals(x % y, x.mod(y))
        }
    }

    /** Undefined in VDM. */
    @Test
    fun divisionByZeroIsRefused() {
        listOf<() -> Any>({ 1L / 0L }, { 1L % 0L }, { 1L.mod(0L) }, { 1uL / 0uL }, { 1uL % 0uL }, { 1uL.mod(0uL) })
            .forEach { assertFailsWith<ArithmeticException> { it() } }
    }
}
