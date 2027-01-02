package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.BoundedRelation_Module.mk_BoundedRelation
import com.anaplan.engineering.kazuki.core.RelationExtension_Module.mk_RelationExtension
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a relation says about its pairs, by definition, for every relation on a small universe. VDM has no relations, so
 * these are the usual definitions of mathematics.
 *
 * The operators that keep the type of a relation are in [RelationOperatorSemantics].
 */
@RunWith(Parameterized::class)
class TestRelationSemantics(
    @Suppress("unused") private val name: String,
    private val create: (List<Tuple2<Int, Int>>) -> Relation<Int, Int>
) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun creators(): List<Array<Any>> = listOf(
            creator("Relation") { mk_Relation(*it.toTypedArray()) },
            creator("as_Relation") { as_Relation(it) },
            creator("RelationExtension") { mk_RelationExtension(*it.toTypedArray()) },
            creator("BoundedRelation") { mk_BoundedRelation(*it.toTypedArray()) },
        )

        private fun creator(name: String, fn: (List<Tuple2<Int, Int>>) -> Relation<Int, Int>) = arrayOf<Any>(name, fn)

        private fun pairs(n: Int) = (1..n).flatMap { d -> (1..n).map { r -> mk_(d, r) } }
        private val universe = listOf(1, 2)
        private val models = subsetsOf(pairs(2))
    }

    @Test
    fun repetitionDoesNotMatterButADomainElementMayHaveManyValues() {
        val r = create(listOf(mk_(1, 1), mk_(1, 2), mk_(1, 1)))
        assertElements(listOf(mk_(1, 1), mk_(1, 2)), r)
        assertEquals(2uL, r.card)
    }

    @Test
    fun membershipDomainAndRange() = models.forEach { a ->
        val r = create(a)
        pairs(2).forEach { assertEquals(a.contains(it), it in r) }
        assertElements(universe.filter { d -> a.any { it._1 == d } }, r.dom)
        assertElements(universe.filter { v -> a.any { it._2 == v } }, r.rng)
        assertEquals(a.size.toULong(), r.card)
    }

    @Test
    fun equalityAndSubset() = models.forEach { a ->
        models.forEach { b ->
            listOf(create(b), as_Relation(b)).forEach { s ->
                val r = create(a)
                assertEquals(a == b, r == s)
                assertEquals(a == b, s == r)
                if (a == b) assertEquals(r.hashCode(), s.hashCode())
                assertEquals(a.all { it in b }, r subset s)
                assertEquals(a.all { it in b } && a != b, r psubset s)
            }
        }
    }

    @Test
    fun inverse() = models.forEach { a ->
        val r = create(a)
        assertElements(a.map { mk_(it._2, it._1) }, r.inverse)
        assertEquals(r.dom, r.inverse.rng)
        assertEquals(r.rng, r.inverse.dom)
        assertEquals(r, r.inverse.inverse)
    }

    @Test
    fun image() = models.forEach { a ->
        subsetsOf(listOf(1, 2, 7)).forEach { s ->
            val expected = universe.filter { v -> a.any { it._1 in s && it._2 == v } }
            assertElements(expected, create(a) image as_Set(s))
        }
    }

    /** The least transitive relation that contains the relation. */
    @Test
    fun closure() = subsetsOf(pairs(3)).forEach { a ->
        val reached = a.toMutableList()
        for (k in 1..3) for (i in 1..3) for (j in 1..3) {
            if (mk_(i, k) in reached && mk_(k, j) in reached && mk_(i, j) !in reached) reached.add(mk_(i, j))
        }
        assertElements(reached, create(a).closure)
    }

    @Test
    fun isMapping() = models.forEach { a ->
        assertEquals(universe.all { d -> a.count { it._1 == d } <= 1 }, is_Mapping(create(a)))
    }

    @Test
    fun setOperatorsWithARawResult() = models.forEach { a ->
        models.forEach { b ->
            assertElements(a.filter { it !in b }, create(a) / create(b))
            assertElements(a.filter { it in b }, dinter(mk_Set<Set<Tuple2<Int, Int>>>(as_Set(a), create(b))))
            assertElements((a + b).distinct(), dunion(mk_Set<Set<Tuple2<Int, Int>>>(as_Set(a), create(b))))
        }
    }

    @Test
    fun comprehension() {
        val lessThan = relation(1..3, 1..3, { x, y -> x < y }) { x, y -> mk_(x, y) }
        assertElements(listOf(mk_(1, 2), mk_(1, 3), mk_(2, 3)), lessThan)
        assertElements(listOf(mk_(1, 0), mk_(3, 0)), relation(1..3, { it != 2 }) { mk_(it, 0) })
    }
}

/**
 * The operators that keep the type of a relation, by their definitions.
 */
abstract class RelationOperatorSemantics(private val create: (List<Tuple2<Int, Int>>) -> Relation<Int, Int>) {

    private val pairs = listOf(mk_(1, 1), mk_(1, 2), mk_(2, 1), mk_(2, 2))
    private val models = subsetsOf(pairs)

    private fun assertKeepsType(expected: List<Tuple2<Int, Int>>, left: Relation<Int, Int>, result: Relation<Int, Int>) {
        assertElements(expected, result, "$left")
        assertEquals(left::class, result::class)
    }

    private fun forPairs(fn: (List<Tuple2<Int, Int>>, List<Tuple2<Int, Int>>, Relation<Int, Int>, Relation<Int, Int>) -> Unit) =
        models.forEach { a -> models.forEach { b -> fn(a, b, create(a), create(b)) } }

    @Test
    fun union() = forPairs { a, b, r, s ->
        val expected = pairs.filter { it in a || it in b }
        assertKeepsType(expected, r, r union s)
        assertKeepsType(expected, r, r + s)
    }

    @Test
    fun intersection() = forPairs { a, b, r, s -> assertKeepsType(a.filter { it in b }, r, r inter s) }

    @Test
    fun difference() = forPairs { a, b, r, s ->
        assertKeepsType(a.filter { it !in b }, r, r - s)
        assertKeepsType(a.filter { it !in b }, r, r.diff(s))
    }

    @Test
    fun onePair() = models.forEach { a ->
        pairs.forEach { p ->
            assertKeepsType(pairs.filter { it in a || it == p }, create(a), create(a) + p)
            assertKeepsType(a.filter { it != p }, create(a), create(a) - p)
        }
    }

    @Test
    fun restrictionAndSubtraction() = models.forEach { a ->
        val r = create(a)
        subsetsOf(listOf(1, 2, 7)).forEach { s ->
            val set = as_Set(s)
            assertKeepsType(a.filter { it._1 in s }, r, r drt set)
            assertKeepsType(a.filter { it._1 in s }, r, r domRestrictTo set)
            assertKeepsType(a.filter { it._1 !in s }, r, r dsub set)
            assertKeepsType(a.filter { it._1 !in s }, r, r domSubtract set)
            assertKeepsType(a.filter { it._2 in s }, r, r rrt set)
            assertKeepsType(a.filter { it._2 in s }, r, r rngRestrictTo set)
            assertKeepsType(a.filter { it._2 !in s }, r, r rsub set)
            assertKeepsType(a.filter { it._2 !in s }, r, r rngSubtract set)
        }
    }

    @Test
    fun filterAndTransform() = models.forEach { a ->
        val r = create(a)
        assertKeepsType(a.filter { it._1 <= it._2 }, r, r.filter { it._1 <= it._2 })
        assertKeepsType(a.map { mk_(1, it._2) }.distinct(), r, r.transform { mk_(1, it._2) })
    }
}

class TestRawRelationOperators : RelationOperatorSemantics({ as_Relation(it) })

class TestGeneratedRelationOperators : RelationOperatorSemantics({ mk_RelationExtension(*it.toTypedArray()) })

class TestInvariantRelationOperators : RelationOperatorSemantics({ mk_BoundedRelation(*it.toTypedArray()) })
