package com.anaplan.engineering.kazuki.core.test

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.InjectiveMapping1Extension_Module.as_InjectiveMapping1Extension
import com.anaplan.engineering.kazuki.core.InjectiveMapping1Extension_Module.mk_InjectiveMapping1Extension
import com.anaplan.engineering.kazuki.core.InjectiveMappingExtension_Module.as_InjectiveMappingExtension
import com.anaplan.engineering.kazuki.core.InjectiveMappingExtension_Module.mk_InjectiveMappingExtension
import com.anaplan.engineering.kazuki.core.Mapping1Extension_Module.as_Mapping1Extension
import com.anaplan.engineering.kazuki.core.Mapping1Extension_Module.mk_Mapping1Extension
import com.anaplan.engineering.kazuki.core.MappingExtensionExtension_Module.as_MappingExtensionExtension
import com.anaplan.engineering.kazuki.core.MappingExtensionExtension_Module.mk_MappingExtensionExtension
import com.anaplan.engineering.kazuki.core.MappingExtension_Module.as_MappingExtension
import com.anaplan.engineering.kazuki.core.MappingExtension_Module.mk_MappingExtension
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * Test standard map operations on implementations of all mapping types
 */
@RunWith(Parameterized::class)
class TestMapping(
    private val allowsEmpty: Boolean,
    private val injective: Boolean,
    private val creator: (Collection<Tuple2<Int, Int>>) -> Mapping<Int, Int>,
    private val convertor: (Collection<Tuple2<Int, Int>>) -> Mapping<Int, Int>
) {

    // TODO confirm invariant vs precondition failures

    companion object {
        @JvmStatic
        @Parameterized.Parameters
        fun creators(): Collection<Array<Any?>> =
            listOf(
                arrayOf(
                    true,
                    false,
                    { m: Collection<Tuple2<Int, Int>> -> mk_Mapping(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_Mapping(m) },
                ),
                arrayOf(false, false,
                    { m: Collection<Tuple2<Int, Int>> -> mk_Mapping1(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_Mapping1(m) },
                    ),
                arrayOf(true, true,
                    { m: Collection<Tuple2<Int, Int>> -> mk_InjectiveMapping(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_InjectiveMapping(m) },
                    ),
                arrayOf(false, true,
                    { m: Collection<Tuple2<Int, Int>> -> mk_InjectiveMapping1(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_InjectiveMapping1(m) },
                ),
                arrayOf(true, false,
                    { m: Collection<Tuple2<Int, Int>> -> mk_MappingExtension(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_MappingExtension(m) },
                ),
                arrayOf(
                    true,
                    false,
                    { m: Collection<Tuple2<Int, Int>> -> mk_MappingExtensionExtension(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_MappingExtensionExtension(m) },
                ),
                arrayOf(false, false,
                    { m: Collection<Tuple2<Int, Int>> -> mk_Mapping1Extension(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_Mapping1Extension(m) },
                    ),
                arrayOf(
                    true,
                    true,
                    { m: Collection<Tuple2<Int, Int>> -> mk_InjectiveMappingExtension(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_InjectiveMappingExtension(m) },
                ),
                arrayOf(
                    false,
                    true,
                    { m: Collection<Tuple2<Int, Int>> -> mk_InjectiveMapping1Extension(*m.toTypedArray()) },
                    { m: Collection<Tuple2<Int, Int>> -> as_InjectiveMapping1Extension(m) },
                ),
            )
    }

    private fun create(vararg m: Tuple2<Int, Int>) = creator.invoke(m.toList())

    private fun convert(vararg m: Tuple2<Int, Int>) = convertor.invoke(m.toList())

    @Test
    fun creation() {
        if (!allowsEmpty) {
            causesPreconditionFailure { create() }
        }
        causesPreconditionFailure { create(mk_(1, 2), mk_(1, 3)) }
        assertEquals(1uL, create(mk_(2, 2), mk_(2, 2)).card)
    }

    @Test
    fun conversion() {
        if (!allowsEmpty) {
            causesPreconditionFailure { convert() }
        }
        causesPreconditionFailure { convert(mk_(1, 2), mk_(1, 3)) }
        assertEquals(1uL, convert(mk_(2, 2), mk_(2, 2)).card)
    }

    @Test
    fun card() {
        if (allowsEmpty) {
            assertEquals(0u, create().card)
        }
        if (!injective) {
            assertEquals(2u, create(mk_(1, 1), mk_(2, 1)).card)
        }
        assertEquals(1u, create(mk_(1, 1)).card)
    }

    @Test
    fun dom() {
        if (allowsEmpty) {
            assertEquals(mk_Set(), create().dom)
        }
        if (!injective) {
            assertEquals(mk_Set(1, 2), create(mk_(1, 1), mk_(2, 1)).dom)
        }
        assertEquals(mk_Set(1), create(mk_(1, 1)).dom)
        assertEquals(mk_Set(1, 2), create(mk_(1, 1), mk_(2, 2)).dom)
    }

    @Test
    fun rng() {
        if (allowsEmpty) {
            assertEquals(mk_Set(), create().rng)
        }
        if (!injective) {
            assertEquals(mk_Set(1), create(mk_(1, 1), mk_(2, 1)).rng)
        }
        assertEquals(mk_Set(1), create(mk_(1, 1)).rng)
        assertEquals(mk_Set(1, 2), create(mk_(1, 1), mk_(2, 2)).rng)
    }

    @Test
    fun domRestrictTo() {
        if (allowsEmpty) {
            assertEquals(create(), create() domRestrictTo mk_Set())
            assertEquals(create(), create() domRestrictTo mk_Set(1))
            assertEquals(create(), create(mk_(1, 2)) domRestrictTo mk_Set())
            assertEquals(create(), create(mk_(1, 2)) domRestrictTo mk_Set(2))
        } else {
            causesPreconditionFailure { create(mk_(1, 2)) domRestrictTo mk_Set() }
            causesPreconditionFailure { create(mk_(1, 2)) domRestrictTo mk_Set(2) }
        }
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)) domRestrictTo mk_Set(1))
        assertEquals(
            create(mk_(1, 2), mk_(3, 4)),
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4)) domRestrictTo mk_Set(1, 3)
        )
        assertEquals(
            create(mk_(3, 4)),
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4)) domRestrictTo mk_Set(4, 3)
        )
    }

    @Test
    fun domSubtract() {
        if (allowsEmpty) {
            assertEquals(create(), create() domSubtract mk_Set())
            assertEquals(create(), create() domSubtract mk_Set(1))
            assertEquals(create(), create(mk_(1, 2)) domSubtract mk_Set(1))
        } else {
            causesPreconditionFailure { create(mk_(1, 2)) domSubtract mk_Set(1) }
        }
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)) domSubtract mk_Set())
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)) domSubtract mk_Set(2))
        assertEquals(
            create(mk_(2, 3)),
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4)) domSubtract mk_Set(1, 3)
        )
        assertEquals(
            create(mk_(1, 2), mk_(2, 3)),
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4)) domSubtract mk_Set(3)
        )
    }

    @Test
    fun rngRestrictTo() {
        if (allowsEmpty) {
            assertEquals(create(), create() rngRestrictTo mk_Set())
            assertEquals(create(), create() rngRestrictTo mk_Set(1))
            assertEquals(create(), create(mk_(1, 2)) rngRestrictTo mk_Set())
            assertEquals(create(), create(mk_(1, 2)) rngRestrictTo mk_Set(1))
        } else {
            causesPreconditionFailure { create(mk_(1, 2)) rngRestrictTo mk_Set() }
            causesPreconditionFailure { create(mk_(1, 2)) rngRestrictTo mk_Set(1) }
        }
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)) rngRestrictTo mk_Set(2))
        assertEquals(
            create(mk_(1, 2), mk_(3, 4)),
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4)) rngRestrictTo mk_Set(2, 4)
        )
        assertEquals(
            create(mk_(3, 4)),
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4)) rngRestrictTo mk_Set(4, 6)
        )
    }

    @Test
    fun rngSubtract() {
        if (allowsEmpty) {
            assertEquals(create(), create() rngSubtract mk_Set())
            assertEquals(create(), create() rngSubtract mk_Set(1))
            assertEquals(create(), create(mk_(1, 2)) rngSubtract mk_Set(2))
        }
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)) rngSubtract mk_Set())
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)) rngSubtract mk_Set(1))
        assertEquals(
            create(mk_(2, 3)),
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4)) rngSubtract mk_Set(2, 4)
        )
        assertEquals(
            create(mk_(1, 2), mk_(2, 3)),
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4)) rngSubtract mk_Set(4, 6)
        )
    }

    @Test
    fun in_pos() {
        if (allowsEmpty) {
            assertEquals(false, mk_(1, 1) in create())
        }
        if (!injective) {
            assertEquals(false, mk_(1, 2) in create(mk_(1, 1), mk_(2, 1)))
            assertEquals(true, mk_(2, 1) in create(mk_(1, 1), mk_(2, 1)))
        }
        assertEquals(true, mk_(1, 1) in create(mk_(1, 1)))
    }

    @Test
    fun in_neg() {
        if (allowsEmpty) {
            assertEquals(true, mk_(1, 1) !in create())
        }
        if (!injective) {
            assertEquals(true, mk_(1, 2) !in create(mk_(1, 1), mk_(2, 1)))
            assertEquals(false, mk_(2, 1) !in create(mk_(1, 1), mk_(2, 1)))
        }
        assertEquals(false, mk_(1, 1) !in create(mk_(1, 1)))
    }

    @Test
    fun equals() {
        if (allowsEmpty) {
            assertEquals(create(), create())
        }
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)))
        assertEquals(create(mk_(1, 2), mk_(2, 3)), create(mk_(2, 3), mk_(1, 2)))
        assertNotEquals(create(mk_(1, 2)), create(mk_(1, 3)))
        assertNotEquals(create(mk_(1, 2)), create(mk_(2, 2)))
        assertNotEquals(create(mk_(1, 2)), create(mk_(1, 2), mk_(2, 3)))
    }

    @Test
    fun filter() {
        val m = create(mk_(1, 2), mk_(2, 3), mk_(3, 4))
        if (allowsEmpty) {
            assertEquals(create(), m.filter { false })
        } else {
            causesPreconditionFailure { m.filter { false } }
        }
        assertEquals(m, m.filter { true })
        assertEquals(create(mk_(1, 2), mk_(3, 4)), m.filter { (d, _) -> d != 2 })
        assertEquals(create(mk_(2, 3)), m.filter { (_, r) -> r == 3 })
        assertEquals(m::class, m.filter { (d, _) -> d != 2 }::class)
    }

    @Test
    fun plus_singular() {
        if (allowsEmpty) {
            assertEquals(create(mk_(1, 2)), create() + mk_(1, 2))
        }
        if (injective) {
            causesPreconditionFailure { create(mk_(1, 2)) + mk_(3, 2) }
        } else {
            assertEquals(create(mk_(1, 2), mk_(3, 2)), create(mk_(1, 2)) + mk_(3, 2))
        }
        assertEquals(create(mk_(1, 2), mk_(2, 3)), create(mk_(1, 2)) + mk_(2, 3))
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)) + mk_(1, 2))
        causesPreconditionFailure { create(mk_(1, 2)) + mk_(1, 3) }
    }

    @Test
    fun plus_otherOfSameType() {
        if (allowsEmpty) {
            assertEquals(create(mk_(1, 2)), create() + create(mk_(1, 2)))
        }
        if (injective) {
            causesPreconditionFailure { create(mk_(1, 2), mk_(5, 6)) + create(mk_(3, 4), mk_(4, 6)) }
        } else {
            assertEquals(
                create(mk_(1, 2), mk_(5, 6), mk_(3, 4), mk_(4, 6)),
                create(mk_(1, 2), mk_(5, 6)) + create(mk_(3, 4), mk_(4, 6))
            )
        }
        assertEquals(create(mk_(1, 2), mk_(2, 3)), create(mk_(1, 2)) + create(mk_(2, 3)))
        assertEquals(
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4), mk_(5, 6)),
            create(mk_(1, 2), mk_(3, 4)) + create(mk_(2, 3), mk_(5, 6))
        )
        assertEquals(
            create(mk_(1, 2), mk_(5, 6), mk_(3, 4)),
            create(mk_(1, 2), mk_(5, 6)) + create(mk_(3, 4), mk_(1, 2))
        )
        causesPreconditionFailure { create(mk_(1, 2), mk_(5, 6)) + create(mk_(3, 4), mk_(1, 3)) }
    }

    @Test
    fun plus_set() {
        if (allowsEmpty) {
            assertEquals(create(mk_(1, 2)), create() + mk_Set(mk_(1, 2)))
        }
        if (injective) {
            causesPreconditionFailure { create(mk_(1, 2), mk_(5, 6)) + mk_Set(mk_(3, 4), mk_(4, 6)) }
        } else {
            assertEquals(
                create(mk_(1, 2), mk_(5, 6), mk_(3, 4), mk_(4, 6)),
                create(mk_(1, 2), mk_(5, 6)) + mk_Set(mk_(3, 4), mk_(4, 6))
            )
        }
        assertEquals(create(mk_(1, 2), mk_(2, 3)), create(mk_(1, 2)) + mk_Set(mk_(2, 3)))
        assertEquals(
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4), mk_(5, 6)),
            create(mk_(1, 2), mk_(3, 4)) + mk_Set(mk_(2, 3), mk_(5, 6))
        )
        assertEquals(
            create(mk_(1, 2), mk_(5, 6), mk_(3, 4)),
            create(mk_(1, 2), mk_(5, 6)) + mk_Set(mk_(3, 4), mk_(1, 2))
        )
        causesPreconditionFailure { create(mk_(1, 2), mk_(5, 6)) + mk_Set(mk_(3, 4), mk_(1, 3)) }
    }

    @Test
    fun times_singular_ok() {
        if (allowsEmpty) {
            assertEquals(create(mk_(1, 2)), create() * mk_(1, 2))
        }
        assertEquals(create(mk_(1, 2), mk_(2, 3)), create(mk_(1, 2)) * mk_(2, 3))
    }

    @Test
    fun times_singular_overlap() {
        assertEquals(create(mk_(1, 2)), create(mk_(1, 2)) * mk_(1, 2))
    }

    @Test
    fun times_singular_conflict() {
        assertEquals(create(mk_(1, 3)), create(mk_(1, 2)) * mk_(1, 3))
    }

    @Test
    fun times_plural_ok() {
        if (allowsEmpty) {
            assertEquals(create(mk_(1, 2)), create() * create(mk_(1, 2)))
        }
        assertEquals(create(mk_(1, 2), mk_(2, 3)), create(mk_(1, 2)) * create(mk_(2, 3)))
        assertEquals(
            create(mk_(1, 2), mk_(2, 3), mk_(3, 4), mk_(5, 6)),
            create(mk_(1, 2), mk_(3, 4)) * create(mk_(2, 3), mk_(5, 6))
        )
    }

    @Test
    fun times_plural_intersection() {
        assertEquals(
            create(mk_(1, 2), mk_(5, 6), mk_(3, 4)),
            create(mk_(1, 2), mk_(5, 6)) * create(mk_(3, 4), mk_(1, 2))
        )
    }

    @Test
    fun times_plural_conflict() {
        assertEquals(
            create(mk_(1, 3), mk_(5, 6), mk_(3, 4)),
            create(mk_(1, 2), mk_(5, 6)) * create(mk_(3, 4), mk_(1, 3))
        )
    }
}