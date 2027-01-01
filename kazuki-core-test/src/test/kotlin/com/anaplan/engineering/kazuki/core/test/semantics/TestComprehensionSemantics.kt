package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.test.causesPreconditionFailure
import com.anaplan.engineering.kazuki.core.BoundedSet_Module.mk_BoundedSet
import com.anaplan.engineering.kazuki.core.IntRecord1_Module.mk_IntRecord1
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Comprehensions over several bindings. VDM allows a binding to go unused, or to reuse the name of another. In Kazuki
 * each binding is a parameter of a lambda, so reusing a name in one comprehension does not compile.
 */
class TestComprehensionSemantics {

    private val s = mk_Set(1, 2, 3)
    private val t = mk_Set(2, 3, 4)

    @Test
    fun everyCombinationIsBound() {
        assertEquals(as_Set(s.flatMap { x -> t.map { y -> mk_(x, y) } }), set(s, t) { x, y -> mk_(x, y) })
        assertEquals(mk_Set(mk_(1, 2), mk_(1, 3), mk_(1, 4), mk_(2, 3), mk_(2, 4), mk_(3, 4)),
            set(s, t, filter = { x, y -> x < y }) { x, y -> mk_(x, y) })
        assertEquals(mk_Set(6, 7), set(s, t, t, filter = { x, y, z -> x == 1 && y < z && x + y + z > 5 }) { x, y, z -> x + y + z - if (y == 3) 1 else 0 })
    }

    /** VDM's { ... | x, y in set s }. */
    @Test
    fun sameSetBoundTwice() =
        assertEquals(mk_Set(2, 3, 4, 5, 6), set(s, s) { x, y -> x + y })

    @Test
    fun unusedBinding() {
        assertEquals(mk_Set(2, 4, 6), set(s, t) { x, _ -> x + x })
        assertEquals(mk_Mapping(mk_(2, 10), mk_(4, 10), mk_(6, 10)), mapping(s, t) { x, _ -> mk_(x + x, 10) })
        assertEquals(mk_Mapping(mk_(1, 5)), mapping(s, t, filter = { _, y -> y > 3 }) { _, _ -> mk_(1, 5) })
    }

    /** No combination exists when a binding is over an empty set, even one that is not used. */
    @Test
    fun emptyBinding() {
        assertEquals(mk_Set(), set(s, mk_Set<Int>()) { x, _ -> x })
        assertEquals(mk_Mapping(), mapping(mk_Set<Int>(), s) { _, y -> mk_(y, y) })
        assertEquals(mk_Mapping(), mapping(s, t, filter = { _, y -> y > 4 }) { x, y -> mk_(x, y) })
    }

    @Test
    fun structuredDomain() =
        assertEquals(
            mk_Mapping(mk_(mk_IntRecord1(1, "b"), 10), mk_(mk_IntRecord1(2, "b"), 10)),
            mapping(mk_Set(1, 2), mk_Set("a", "b"), filter = { _, y -> y == "b" }) { x, y -> mk_(mk_IntRecord1(x, y), 10) }
        )

    /** VDM takes the elements of a set in ascending order, before f is applied, whatever order the set was made in. */
    @Test
    fun sequenceOverASetIsInAscendingOrder() {
        listOf(mk_Set(3, 1, 2), mk_Set1(3, 1, 2), mk_BoundedSet(3, 1, 2), linkedSetOf(3, 1, 2)).forEach { unordered ->
            assertEquals(mk_Seq(1, 2, 3), seq(unordered) { it })
            assertEquals(mk_Seq(-1, -2, -3), seq(unordered) { -it })
            assertEquals(mk_Seq(20, 30), seq(unordered, filter = { it > 1 }) { it * 10 })
            assertEquals(mk_Seq1(1, 2, 3), seq1(unordered) { it })
            assertEquals(mk_Seq1(2, 3), seq1(unordered, filter = { it > 1 }) { it })
        }
        assertEquals(mk_Seq(), seq(mk_Set<Int>()) { it })
        assertEquals(mk_Seq("a", "b"), seq(mk_Set("b", "a")) { it })
    }

    @Test
    fun sequenceOrderDoesNotDependOnStaticType() {
        val asAny: Iterable<Any> = mk_Set(3, 1, 2)
        assertEquals(mk_Seq<Any>(1, 2, 3), seq(asAny) { it })
    }

    @Test
    fun sequenceOverASequenceKeepsItsOrder() {
        assertEquals(mk_Seq(3, 1, 2), seq(mk_Seq(3, 1, 2)) { it })
        assertEquals(mk_Seq1(3, 1, 2), seq1(listOf(3, 1, 2)) { it })
    }

    /** Elements with no order between them are taken in the order of the set. */
    @Test
    fun sequenceOverASetWithoutAnOrder() {
        listOf<Set<Any?>>(mk_Set(mk_(2, 1), mk_(1, 2)), mk_Set("b", 1, "a"), mk_Set(2, null, 1)).forEach {
            assertEquals(as_Seq(it), seq(it) { e -> e })
        }
    }

    /** Combinations may give the same maplet, but not different values for one domain element. */
    @Test
    fun conflictingMaplets() {
        assertEquals(mk_Mapping(mk_(1, 1), mk_(2, 2), mk_(3, 3)), mapping(s, t) { x, _ -> mk_(x, x) })
        causesPreconditionFailure { mapping(s, t) { x, y -> mk_(x, y) } }
        assertEquals(9uL, relation(s, t) { x, y -> mk_(x, y) }.card)
    }
}
