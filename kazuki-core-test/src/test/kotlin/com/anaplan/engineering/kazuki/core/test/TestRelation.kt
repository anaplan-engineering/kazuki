package com.anaplan.engineering.kazuki.core.test

import com.anaplan.engineering.kazuki.core.*
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals


@RunWith(Parameterized::class)
class TestRelation(
    private val allowsEmpty: Boolean,
    private val creator: (Collection<Tuple2<*, *>>) -> Relation<*, *>
) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters
        fun creators() =
            listOf(
                arrayOf(true, { m: Collection<Tuple2<Any, Any>> -> mk_Relation(*m.toTypedArray()) }),
//                arrayOf(false, { m: Collection<Tuple2<Any, Any>> -> mk_Relation1(*m.toTypedArray()) }),
            )
    }

    private fun create(vararg m: Tuple2<Any, Any>) = creator.invoke(m.toList())

    @Test
    fun inter() {
        if (allowsEmpty) {
            assertEquals(create(), create() inter create())
            assertEquals(create(), create(mk_(1, 1), mk_(2, 2), mk_(3, 3)) inter create())
            assertEquals(create(), create(mk_(1, 2), mk_(2, 1)) inter create(mk_(2, 2)))
        } else {
            // inter creates a set of the same type as the first input
            causesPreconditionFailure { create(mk_(1, 2)) inter create(mk_(2, 2)) }
        }
        assertEquals(create(mk_(2, 2)), create(mk_(1, 1), mk_(2, 2), mk_(3, 3)) inter create(mk_(2, 2)))
        assertEquals(create(mk_(2, 2)), create(mk_(1, 1), mk_(2, 2), mk_(3, 3)) inter create(mk_(2, 2), mk_(3, 4)))
        assertEquals(
            create(mk_(1, 1), mk_(2, 2), mk_(3, 3)),
            create(mk_(1, 1), mk_(2, 2), mk_(3, 3)) inter create(mk_(2, 2), mk_(3, 4), mk_(3, 3), mk_(1, 1))
        )
    }

    @Test
    fun inverse() {
        assertEquals(mk_Relation<Int, Int>(), mk_Relation<Int, Int>().inverse)
        assertEquals(mk_Relation(mk_(5, 1), mk_(5, 2), mk_(6, 2)), mk_Relation(mk_(1, 5), mk_(2, 5), mk_(2, 6)).inverse)
        assertEquals(mk_Relation(mk_(5, 1), mk_(5, 2)), mk_Mapping(mk_(1, 5), mk_(2, 5)).inverse)
    }

    @Test
    fun image() {
        val r = mk_Relation(mk_(1, 2), mk_(1, 3), mk_(2, 4), mk_(3, 2))
        assertEquals(mk_Set(), r image mk_Set())
        assertEquals(mk_Set(), r image mk_Set(5))
        assertEquals(mk_Set(2, 3), r image mk_Set(1))
        assertEquals(mk_Set(2, 3, 4), r image mk_Set(1, 2, 3))
        assertEquals(mk_Set(1, 3), r.inverse image mk_Set(2))
    }

    @Test
    fun imageOfMapping() {
        val m = mk_Mapping(mk_(1, 2), mk_(3, 4), mk_(5, 2))
        assertEquals(mk_Set(), m image mk_Set(2))
        assertEquals(mk_Set(2), m image mk_Set(1, 5, 6))
        assertEquals(mk_Set(2, 4), m image mk_Set(1, 3))
    }

    @Test
    fun closure() {
        assertEquals(mk_Relation<Int, Int>(), mk_Relation<Int, Int>().closure)
        assertEquals(
            mk_Relation(mk_(1, 2), mk_(1, 3), mk_(1, 4), mk_(2, 3), mk_(2, 4), mk_(3, 4)),
            mk_Relation(mk_(1, 2), mk_(2, 3), mk_(3, 4)).closure
        )
        assertEquals(
            mk_Relation(mk_(1, 2), mk_(1, 3), mk_(4, 3)),
            mk_Relation(mk_(1, 2), mk_(1, 3), mk_(4, 3)).closure
        )
        // A cycle reaches every element on it, including the element it starts from.
        assertEquals(
            mk_Relation(mk_(1, 1), mk_(1, 2), mk_(2, 1), mk_(2, 2), mk_(2, 3), mk_(1, 3)),
            mk_Relation(mk_(1, 2), mk_(2, 1), mk_(2, 3)).closure
        )
    }

    @Test
    fun mappingAndRelationWithSameMapletsAreEqualWithSameHash() {
        val m = mk_Mapping(mk_(1, 2), mk_(3, 4))
        val r = mk_Relation(mk_(1, 2), mk_(3, 4))
        assertEquals<Any>(r, m)
        assertEquals<Any>(m, r)
        assertEquals(r.hashCode(), m.hashCode())
        assertEquals(1, mk_Set<Relation<Int, Int>>(m, r).size)
    }

    @Test
    fun mappingWithNullValues() {
        val m = mk_Mapping<Int, Int?>(mk_(1, null), mk_(2, 3))
        assertEquals(null, m[1])
        assertEquals(3, m[2])
        causesPreconditionFailure { m[4] }
        assertEquals(true, mk_(1, null) in m)
        assertEquals(false, mk_(4, null) in m)
    }

    /*
     * A mapping filtered by rrt, rsub, drt or dsub is equal to one made directly from the maplets it keeps.
     *
     * From 33 maplets the base map's trie has more than one level, and removing maplets can leave it a different shape
     * from the trie of the same maplets made directly, which persistent map equals reports as unequal.
     */
    @Test
    fun filteredMappingEqualsMappingOfSameMaplets() {
        fun rebuilt(m: Mapping<Int, Int>) = as_Mapping<Int, Int>(m.map { mk_(it._1, it._2) })
        for (n in 1..100) {
            val m = as_Mapping<Int, Int>((1..n).map { mk_(it, it % 7) })
            val filtered = listOf(
                m rrt mk_Set(1),
                m rsub mk_Set(1),
                m drt mk_Set(1, 2),
                m dsub mk_Set(1, 2),
                m dsub as_Set((1..n).filter { it % 3 != 0 } + (1000..1000 + n))
            )
            filtered.forEach {
                assertEquals(rebuilt(it), it)
                assertEquals(it, rebuilt(it))
                assertEquals(rebuilt(it).hashCode(), it.hashCode())
            }
            if (n > 3) assertNotEquals(m dsub mk_Set(1, 2), m dsub mk_Set(1, 3))
        }
    }
}
