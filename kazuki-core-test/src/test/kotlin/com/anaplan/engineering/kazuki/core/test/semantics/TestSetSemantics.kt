package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.BoundedSet1_Module.mk_BoundedSet1
import com.anaplan.engineering.kazuki.core.BoundedSet_Module.mk_BoundedSet
import com.anaplan.engineering.kazuki.core.Set1Extension_Module.mk_Set1Extension
import com.anaplan.engineering.kazuki.core.SetExtension_Module.mk_SetExtension
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The set operators, by their definitions, for every subset of a small universe and every kind of set.
 */
@RunWith(Parameterized::class)
class TestSetSemantics(
    @Suppress("unused") private val name: String,
    private val allowsEmpty: Boolean,
    private val create: (List<Int>) -> Set<Int>
) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun creators(): List<Array<Any>> = listOf(
            creator("Set", true) { mk_Set(*it.toTypedArray()) },
            creator("as_Set", true) { as_Set(it) },
            creator("Set1", false) { mk_Set1(*it.toTypedArray()) },
            creator("as_Set1", false) { as_Set1(it) },
            creator("SetExtension", true) { mk_SetExtension(*it.toTypedArray()) },
            creator("Set1Extension", false) { mk_Set1Extension(*it.toTypedArray()) },
            creator("BoundedSet", true) { mk_BoundedSet(*it.toIntArray()) },
            creator("BoundedSet1", false) { mk_BoundedSet1(*it.toIntArray()) },
        )

        private fun creator(name: String, allowsEmpty: Boolean, fn: (List<Int>) -> Set<Int>) =
            arrayOf<Any>(name, allowsEmpty, fn)

        private val universe = listOf(1, 2, 3)
        private val all = subsetsOf(universe)
    }

    private val models = all.filter { allowsEmpty || it.isNotEmpty() }

    /** Every pair of a set of this kind and a right operand, which is tried as a raw set and as this kind of set. */
    private fun forPairs(fn: (List<Int>, List<Int>, Set<Int>, Set<Int>) -> Unit) =
        models.forEach { a ->
            all.forEach { b ->
                fn(a, b, create(a), as_Set(b))
                if (b in models) fn(a, b, create(a), create(b))
            }
        }

    /** An operator that keeps the type of its left operand, so is refused when that type has no such value. */
    private fun assertKeepsType(expected: List<Int>, left: Set<Int>, op: () -> Set<Int>) {
        if (expected.isEmpty() && !allowsEmpty) {
            isRefused("$left") { op() }
        } else {
            val result = op()
            assertElements(expected, result, "$left")
            assertEquals(left::class, result::class)
        }
    }

    @Test
    fun emptySet() {
        if (allowsEmpty) assertEquals(0uL, create(emptyList()).card) else isRefused { create(emptyList()) }
    }

    @Test
    fun orderAndRepetitionDoNotMatter() {
        assertElements(listOf(1, 2, 3), create(listOf(3, 1, 2, 1, 3)))
        assertEquals(create(listOf(1, 2, 3)), create(listOf(3, 1, 2, 1, 3)))
        assertEquals(3uL, create(listOf(3, 1, 2, 1, 3)).card)
    }

    @Test
    fun membershipAndCardinality() = models.forEach { a ->
        universe.forEach { e ->
            assertEquals(a.contains(e), e in create(a))
            assertEquals(!a.contains(e), e !in create(a))
        }
        assertEquals(a.size.toULong(), create(a).card)
    }

    @Test
    fun equality() = forPairs { a, b, s, t ->
        val same = a == b // both are in the order of the universe
        assertEquals(same, s == t, "$s == $t")
        assertEquals(same, t == s, "$t == $s")
        assertEquals(!same, s != t)
        if (same) assertEquals(s.hashCode(), t.hashCode())
    }

    @Test
    fun union() = forPairs { a, b, s, t ->
        val expected = universe.filter { it in a || it in b }
        assertKeepsType(expected, s) { s union t }
        assertKeepsType(expected, s) { s + t }
    }

    @Test
    fun intersection() = forPairs { a, b, s, t ->
        assertKeepsType(universe.filter { it in a && it in b }, s) { s inter t }
    }

    @Test
    fun difference() = forPairs { a, b, s, t ->
        val expected = universe.filter { it in a && it !in b }
        assertKeepsType(expected, s) { s.diff(t) }
        assertKeepsType(expected, s) { s - t }
        // div always gives a raw set, so it may be empty
        assertElements(expected, s / t)
    }

    @Test
    fun oneElement() = models.forEach { a ->
        val s = create(a)
        universe.forEach { e ->
            assertKeepsType(universe.filter { it in a || it == e }, s) { s + e }
            val without = a.filter { it != e }
            assertKeepsType(without, s) { s - e }
            assertKeepsType(without, s) { s.diff(e) }
            assertElements(without, s / e)
        }
    }

    @Test
    fun subsetAndProperSubset() = forPairs { a, b, s, t ->
        val subset = a.all { it in b }
        assertEquals(subset, s subset t)
        assertEquals(subset && a != b, s psubset t)
        assertEquals(b.all { it in a }, t subset s)
        assertEquals(b.all { it in a } && a != b, t psubset s)
    }

    @Test
    fun powerSet() = models.forEach { a ->
        val result = power(create(a))
        assertElements(subsetsOf(a).map { HashSet(it) }, result.map { HashSet(it.toList()) })
        assertEquals(1uL shl a.size, result.card)
    }

    @Test
    fun distributedUnionAndIntersection() {
        subsetsOf(models.take(5)).forEach { family ->
            val sets = as_Set(family.map(create))
            assertElements(universe.filter { e -> family.any { e in it } }, dunion(sets))
            if (family.isEmpty()) {
                isRefused { dinter(sets) }
            } else {
                assertElements(universe.filter { e -> family.all { e in it } }, dinter(sets))
            }
        }
    }

    @Test
    fun cartesianProduct() = forPairs { a, b, s, t ->
        val result = s x t
        assertElements(a.flatMap { x -> b.map { y -> mk_(x, y) } }, result)
        assertEquals(s.card * t.card, result.card)
    }

    @Test
    fun filterAndTransform() = models.forEach { a ->
        val s = create(a)
        universe.forEach { e ->
            assertKeepsType(a.filter { it < e }, s) { s.filter { it < e } }
            assertElements(a.filter { it < e }, s.filter(retainType = false) { it < e })
        }
        // {f(e) | e in set s} has fewer elements than s when f is not injective
        assertKeepsType(a.map { it % 2 }.distinct(), s) { s.transform { it % 2 } }
        assertElements(a.map { it % 2 }.distinct(), set(s) { it % 2 })
        assertElements(a.filter { it > 1 }.map { it * 10 }, set(s, filter = { it > 1 }) { it * 10 })
    }

    @Test
    fun choice() = models.forEach { a ->
        val s = create(a)
        if (a.isEmpty()) isRefused { s.arbitrary() } else assertEquals(true, a.contains(s.arbitrary()))
        // iota is defined only when exactly one element will do
        if (a.size == 1) assertEquals(a[0], s.single()) else isRefused { s.single() }
    }

    /** Sorting gives a sequence with the same elements, each once, in order. */
    @Test
    fun sorting() = models.forEach { a ->
        listOf(a, a.reversed()).forEach { elements ->
            val s = create(elements)
            val ascending: Sequence<Int> = s.sorted()
            val descending: Sequence<Int> = s.sortedWith(reverseOrder())
            assertEquals(as_Seq(universe.filter { it in a }.sorted()), ascending)
            assertEquals(ascending.reverse(), descending)
            assertElements(a, ascending.elems)
            assertEquals(s.card, ascending.len)
        }
    }

    /** A set1 sorts to a seq1, and elements that the comparator considers equal are all kept. */
    @Test
    fun sortingKeepsNonEmptinessAndEveryElement() {
        val ascending: Sequence1<Int> = mk_Set1(3, 1, 2).sorted()
        val evenFirst: Sequence1<Int> = mk_Set1(3, 2, 1, 4).sortedWith(compareBy { it % 2 })
        assertEquals(mk_Seq(1, 2, 3), ascending)
        assertEquals(mk_Seq(2, 4, 3, 1), evenFirst)
        assertEquals(mk_Seq(), mk_Set<Int>().sorted())
    }

    @Test
    fun operandsAreUnchanged() = forPairs { a, b, s, t ->
        s union t
        s + 9
        s / t
        power(s)
        assertElements(a, s)
        assertElements(b, t)
    }

    /** The laws of set algebra that relate operators to each other, stated with Kazuki's own equality. */
    @Test
    fun algebraicLaws() {
        val sets = models.map(create)
        sets.forEach { a ->
            assertEquals(a, a union a)
            assertEquals(a, a inter a)
            assertEquals(mk_Set(), a / a)
            assertEquals(a, a union mk_Set())
            sets.forEach { b ->
                assertEquals(a union b, b union a)
                assertEquals(a subset b, (a union b) == b)
                assertEquals(a == b, (a subset b) && (b subset a))
                assertEquals(a.card + b.card, (a union b).card + (as_Set(a) inter b).card)
                sets.forEach { c ->
                    assertEquals((a union b) union c, a union (b union c))
                    assertEquals(a / (b union c), (a / b) inter (a / c))
                    assertEquals(as_Set(a) inter (b union c), (as_Set(a) inter b) union (as_Set(a) inter c))
                }
            }
        }
    }
}
