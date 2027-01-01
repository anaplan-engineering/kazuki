package com.anaplan.engineering.kazuki.core.test

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.InjectiveMapping1Extension_Module.mk_InjectiveMapping1Extension
import com.anaplan.engineering.kazuki.core.InjectiveMappingExtension_Module.mk_InjectiveMappingExtension
import com.anaplan.engineering.kazuki.core.Mapping1Extension_Module.mk_Mapping1Extension
import com.anaplan.engineering.kazuki.core.MappingExtension_Module.mk_MappingExtension
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals

/*
 * A maplet whose value is null is in the mapping: get returns null for its key, and contains is false for a null
 * maplet whose key is not in the domain. Generated mapping types must agree with the inbuilt ones.
 */
@RunWith(Parameterized::class)
class TestMappingNullValues(
    private val name: String,
    private val creator: (Array<Tuple2<Int, Int?>>) -> Mapping<Int, Int?>,
) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun creators(): Collection<Array<Any?>> = listOf(
            arrayOf("Mapping", { m: Array<Tuple2<Int, Int?>> -> mk_Mapping(*m) }),
            arrayOf("Mapping1", { m: Array<Tuple2<Int, Int?>> -> mk_Mapping1(*m) }),
            arrayOf("InjectiveMapping", { m: Array<Tuple2<Int, Int?>> -> mk_InjectiveMapping(*m) }),
            arrayOf("InjectiveMapping1", { m: Array<Tuple2<Int, Int?>> -> mk_InjectiveMapping1(*m) }),
            arrayOf("MappingExtension", { m: Array<Tuple2<Int, Int?>> -> mk_MappingExtension(*m) }),
            arrayOf("Mapping1Extension", { m: Array<Tuple2<Int, Int?>> -> mk_Mapping1Extension(*m) }),
            arrayOf("InjectiveMappingExtension", { m: Array<Tuple2<Int, Int?>> -> mk_InjectiveMappingExtension(*m) }),
            arrayOf("InjectiveMapping1Extension", { m: Array<Tuple2<Int, Int?>> -> mk_InjectiveMapping1Extension(*m) }),
        )
    }

    private fun create(vararg m: Tuple2<Int, Int?>) = creator(arrayOf(*m))

    @Test
    fun getReturnsNullValue() {
        val m = create(mk_(1, null), mk_(2, 3))
        assertEquals(null, m[1])
        assertEquals(3, m[2])
        causesPreconditionFailure { m[4] }
    }

    @Test
    fun containsNullMapletOnlyWhenKeyInDomain() {
        val m = create(mk_(1, null), mk_(2, 3))
        assertEquals(true, mk_(1, null) in m)
        assertEquals(false, mk_(4, null) in m)
        assertEquals(false, mk_(2, null) in m)
        assertEquals(true, m.containsAll(listOf(mk_(1, null), mk_(2, 3))))
        assertEquals(false, m.containsAll(listOf(mk_(1, null), mk_(4, null))))
    }

    @Test
    fun equalToInbuiltMappingWithSameMaplets() {
        val m = create(mk_(1, null), mk_(2, 3))
        val inbuilt = mk_Mapping<Int, Int?>(mk_(1, null), mk_(2, 3))
        assertEquals<Any>(inbuilt, m)
        assertEquals<Any>(m, inbuilt)
        assertEquals(inbuilt.hashCode(), m.hashCode())
    }
}
