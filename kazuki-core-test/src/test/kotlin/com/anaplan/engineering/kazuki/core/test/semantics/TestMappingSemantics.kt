package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.BoundedInjectiveMapping1_Module.mk_BoundedInjectiveMapping1
import com.anaplan.engineering.kazuki.core.BoundedInjectiveMapping_Module.mk_BoundedInjectiveMapping
import com.anaplan.engineering.kazuki.core.BoundedMapping1_Module.mk_BoundedMapping1
import com.anaplan.engineering.kazuki.core.BoundedMapping_Module.mk_BoundedMapping
import com.anaplan.engineering.kazuki.core.InjectiveMapping1Extension_Module.mk_InjectiveMapping1Extension
import com.anaplan.engineering.kazuki.core.InjectiveMappingExtension_Module.mk_InjectiveMappingExtension
import com.anaplan.engineering.kazuki.core.Mapping1Extension_Module.mk_Mapping1Extension
import com.anaplan.engineering.kazuki.core.MappingExtension_Module.mk_MappingExtension
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The mapping operators, by their definitions, for every partial function on a small universe and every kind of mapping.
 */
@RunWith(Parameterized::class)
class TestMappingSemantics(
    @Suppress("unused") private val name: String,
    private val allowsEmpty: Boolean,
    private val injective: Boolean,
    private val create: (List<Tuple2<Int, Int>>) -> Mapping<Int, Int>
) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun creators(): List<Array<Any>> = listOf(
            creator("Mapping", true, false) { mk_Mapping(*it.toTypedArray()) },
            creator("Mapping1", false, false) { mk_Mapping1(*it.toTypedArray()) },
            creator("InjectiveMapping", true, true) { mk_InjectiveMapping(*it.toTypedArray()) },
            creator("InjectiveMapping1", false, true) { mk_InjectiveMapping1(*it.toTypedArray()) },
            creator("MappingExtension", true, false) { mk_MappingExtension(*it.toTypedArray()) },
            creator("Mapping1Extension", false, false) { mk_Mapping1Extension(*it.toTypedArray()) },
            creator("InjectiveMappingExtension", true, true) { mk_InjectiveMappingExtension(*it.toTypedArray()) },
            creator("InjectiveMapping1Extension", false, true) { mk_InjectiveMapping1Extension(*it.toTypedArray()) },
            creator("BoundedMapping", true, false) { mk_BoundedMapping(*it.toTypedArray()) },
            creator("BoundedMapping1", false, false) { mk_BoundedMapping1(*it.toTypedArray()) },
            creator("BoundedInjectiveMapping", true, true) { mk_BoundedInjectiveMapping(*it.toTypedArray()) },
            creator("BoundedInjectiveMapping1", false, true) { mk_BoundedInjectiveMapping1(*it.toTypedArray()) },
        )

        private fun creator(
            name: String,
            allowsEmpty: Boolean,
            injective: Boolean,
            fn: (List<Tuple2<Int, Int>>) -> Mapping<Int, Int>
        ) = arrayOf<Any>(name, allowsEmpty, injective, fn)

        private val universe = listOf(1, 2, 3)
        private val all = partialFunctions(listOf(1, 2), universe)
        private val allOnUniverse = partialFunctions(universe, universe)
    }

    private fun inType(m: Map<Int, Int>) =
        (allowsEmpty || m.isNotEmpty()) && (!injective || m.values.distinct().size == m.size)

    private fun create(m: Map<Int, Int>) = create(m.maplets())

    private val models = all.filter(::inType)

    /** Every pair of a mapping of this kind and a right operand, tried as a raw mapping and as this kind. */
    private fun forPairs(fn: (Map<Int, Int>, Map<Int, Int>, Mapping<Int, Int>, Mapping<Int, Int>) -> Unit) =
        models.forEach { a ->
            all.forEach { b ->
                fn(a, b, create(a), as_Mapping(b.maplets()))
                if (inType(b)) fn(a, b, create(a), create(b))
            }
        }

    /** Refused when the operator is undefined, which is a null [expected], or its result is not in the type. */
    private fun assertKeepsType(expected: Map<Int, Int>?, left: Mapping<Int, Int>, op: () -> Mapping<Int, Int>) {
        if (expected == null || !inType(expected)) {
            isRefused("$left") { op() }
        } else {
            val result = op()
            assertElements(expected.maplets(), result, "$left")
            assertEquals(left::class, result::class)
        }
    }

    private fun agree(a: Map<Int, Int>, b: Map<Int, Int>) = a.all { (d, r) -> d !in b || b[d] == r }

    @Test
    fun creation() = subsetsOf(listOf(1, 2).flatMap { d -> listOf(1, 2).map { r -> mk_(d, r) } }).forEach { maplets ->
        val asMap = maplets.associate { it._1 to it._2 }
        if (asMap.size == maplets.size && inType(asMap)) {
            assertElements(maplets, create(maplets))
            assertElements(maplets, create(maplets + maplets), "repeated maplets")
        } else {
            isRefused("$maplets") { create(maplets) }
        }
    }

    @Test
    fun domainRangeAndApplication() = models.forEach { a ->
        val m = create(a)
        assertElements(a.keys.toList(), m.dom)
        assertElements(a.values.distinct(), m.rng)
        assertEquals(a.size.toULong(), m.card)
        universe.forEach { d ->
            if (a.containsKey(d)) assertEquals(a[d], m[d]) else isRefused { m[d] }
            universe.forEach { r -> assertEquals(a[d] == r, mk_(d, r) in m) }
        }
    }

    @Test
    fun equalityAndSubset() = forPairs { a, b, m, n ->
        assertEquals(a == b, m == n)
        assertEquals(a == b, n == m)
        if (a == b) assertEquals(m.hashCode(), n.hashCode())
        val subset = a.all { (d, r) -> b[d] == r }
        assertEquals(subset, m subset n)
        assertEquals(subset && a != b, m psubset n)
    }

    /** VDM's munion needs the mappings to be compatible: any domain elements they share map to the same values. */
    @Test
    fun merge() = forPairs { a, b, m, n ->
        val expected = if (agree(a, b)) a + b else null
        assertKeepsType(expected, m) { m munion n }
        assertKeepsType(expected, m) { m + n }
        assertKeepsType(expected, m) { m union n }
        val maps = mk_Set<Mapping<Int, Int>>(m, n)
        if (expected == null) isRefused { dmerge(maps) } else assertElements(expected.maplets(), dmerge(maps))
    }

    /** VDM's ++ takes the right operand where both are defined. */
    @Test
    fun override() = forPairs { a, b, m, n -> assertKeepsType(a + b, m) { m * n } }

    @Test
    fun oneMaplet() = models.forEach { a ->
        val m = create(a)
        universe.forEach { d ->
            universe.forEach { r ->
                assertKeepsType(a + (d to r), m) { m * mk_(d, r) }
                assertKeepsType(if (agree(a, mapOf(d to r))) a + (d to r) else null, m) { m + mk_(d, r) }
                assertKeepsType(a.filter { it.key != d || it.value != r }, m) { m - mk_(d, r) }
            }
        }
    }

    @Test
    fun overrideByARelationThatIsNotAMapping() = models.forEach { a ->
        isRefused { create(a) * mk_Relation(mk_(1, 1), mk_(1, 2)) }
    }

    @Test
    fun restrictionAndSubtraction() = models.forEach { a ->
        val m = create(a)
        subsetsOf(universe).forEach { s ->
            val set = as_Set(s)
            assertKeepsType(a.filter { it.key in s }, m) { m drt set }
            assertKeepsType(a.filter { it.key in s }, m) { m domRestrictTo set }
            assertKeepsType(a.filter { it.key !in s }, m) { m dsub set }
            assertKeepsType(a.filter { it.key !in s }, m) { m domSubtract set }
            assertKeepsType(a.filter { it.value in s }, m) { m rrt set }
            assertKeepsType(a.filter { it.value in s }, m) { m rngRestrictTo set }
            assertKeepsType(a.filter { it.value !in s }, m) { m rsub set }
            assertKeepsType(a.filter { it.value !in s }, m) { m rngSubtract set }
            assertElements(a.filter { it.key in s }.values.distinct(), m image set)
        }
    }

    /** A mapping is a set of maplets, so it has the set operators too. */
    @Test
    fun asASetOfMaplets() = forPairs { a, b, m, n ->
        val without = a.filter { (d, r) -> b[d] != r }
        assertKeepsType(a.filter { (d, r) -> b[d] == r }, m) { m inter n }
        assertKeepsType(without, m) { m - n }
        assertElements(without.maplets(), m / n)
    }

    /** VDM's m1 comp m2, which needs rng m2 subset dom m1. */
    @Test
    fun composition() = allOnUniverse.filter { it.size < 3 || it[1] != 1 }.forEach { inner ->
        models.forEach { outer ->
            val m1 = create(outer)
            val m2 = as_Mapping(inner.maplets())
            if (inner.values.all { it in outer }) {
                assertElements(inner.mapValues { outer.getValue(it.value) }.maplets(), m1 comp m2)
            } else {
                isRefused { m1 comp m2 }
            }
        }
    }

    /** VDM's m ** n, which needs rng m subset dom m when n is more than 1. */
    @Test
    fun iteration() = allOnUniverse.filter(::inType).forEach { a ->
        val m = create(a)
        assertElements(a.keys.map { mk_(it, it) }, m.iterate(0uL))
        assertElements(a.maplets(), m.iterate(1uL))
        for (n in 2..4) {
            if (a.values.all { it in a }) {
                val expected = a.keys.map { d -> mk_(d, (1..n).fold(d) { x, _ -> a.getValue(x) }) }
                assertElements(expected, m.iterate(n.toULong()))
            } else {
                isRefused { m.iterate(n.toULong()) }
            }
        }
    }

    /** As a relation, any mapping has an inverse. An injective one has an inverse that is a mapping. */
    @Test
    fun inverse() = models.forEach { a ->
        val m = create(a)
        val expected = a.map { (d, r) -> mk_(r, d) }
        assertElements(expected, m.inverse)
        if (m is InjectiveMapping<Int, Int>) {
            val inverse: Mapping<Int, Int> = m.inverse
            assertElements(expected, inverse)
            if (a.isNotEmpty()) assertElements(m.dom.map { mk_(it, it) }, inverse comp m)
        }
    }

    @Test
    fun filterAndTransform() = models.forEach { a ->
        val m = create(a)
        assertKeepsType(a.filter { it.key <= it.value }, m) { m.filter { (d, r) -> d <= r } }
        assertKeepsType(a.mapValues { it.value + 1 }, m) { m.transform { (d, r) -> mk_(d, r + 1) } }
        // sending every maplet to the same domain element makes a mapping only if the values agree
        val merged = if (a.values.distinct().size <= 1) a.values.distinct().associate { 1 to it } else null
        assertKeepsType(merged, m) { m.transform { (_, r) -> mk_(1, r) } }
    }

    @Test
    fun comprehension() = models.forEach { a ->
        val m = create(a)
        assertElements(a.map { (d, r) -> mk_(d * 2, r) }, mapping(m) { (d, r) -> mk_(d * 2, r) })
        assertElements(a.filter { it.key > 1 }.maplets(), mapping(m, filter = { it._1 > 1 }) { it })
        // {r |-> d | ...} is a mapping only when no value is repeated
        if (a.values.distinct().size == a.size) {
            assertElements(a.map { (d, r) -> mk_(r, d) }, mapping(m) { (d, r) -> mk_(r, d) })
        } else {
            isRefused { mapping(m) { (d, r) -> mk_(r, d) } }
        }
    }

    @Test
    fun operandsAreUnchanged() = forPairs { a, b, m, n ->
        if (inType(a + b)) m * n
        if (inType(a + (1 to 1))) m * mk_(1, 1)
        assertElements(a.maplets(), m)
        assertElements(b.maplets(), n)
    }
}
