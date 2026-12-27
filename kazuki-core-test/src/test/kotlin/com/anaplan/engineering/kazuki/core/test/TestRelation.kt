package com.anaplan.engineering.kazuki.core.test

import com.anaplan.engineering.kazuki.core.*
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals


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
}
