package com.anaplan.engineering.kazuki.core.test

import com.anaplan.engineering.kazuki.core.*
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests for the VDM-SL operators that have no Kotlin counterpart: dinter, power, subsequence, sequence modification,
 * conc, and comp and iteration of mappings and functions.
 */
class TestVdmOperators {

    @Test
    fun dinter() {
        assertEquals(mk_Set(1, 2), dinter(mk_Set(mk_Set(1, 2))))
        assertEquals(mk_Set(2), dinter(mk_Set(mk_Set(1, 2), mk_Set(2, 3), mk_Set(2, 4))))
        assertEquals(mk_Set(), dinter(mk_Set(mk_Set(1, 2), mk_Set(3))))
        assertEquals(mk_Set(), dinter(mk_Set(mk_Set(1, 2), mk_Set())))
        causesPreconditionFailure { dinter(mk_Set<Set<Int>>()) }
    }

    @Test
    fun power() {
        assertEquals(mk_Set(mk_Set()), power(mk_Set<Int>()))
        assertEquals(mk_Set(mk_Set(), mk_Set(1)), power(mk_Set(1)))
        assertEquals(
            mk_Set(mk_Set(), mk_Set(1), mk_Set(2), mk_Set(3), mk_Set(1, 2), mk_Set(1, 3), mk_Set(2, 3), mk_Set(1, 2, 3)),
            power(mk_Set(1, 2, 3))
        )
        assertEquals(1024uL, power(as_Set(1..10)).card)
    }

    @Test
    fun subsequence() {
        val s = mk_Seq(1, 2, 3, 4, 5)
        assertEquals(mk_Seq(2, 3, 4), s.subsequence(2, 4))
        assertEquals(mk_Seq(3), s.subsequence(3, 3))
        assertEquals(s, s.subsequence(1, 5))
        // As in VDM, bounds outside the sequence are read as its first and last index, and j below i gives [].
        assertEquals(mk_Seq(1, 2), s.subsequence(-3, 2))
        assertEquals(mk_Seq(4, 5), s.subsequence(4, 9))
        assertEquals(mk_Seq(), s.subsequence(4, 2))
        assertEquals(mk_Seq(), mk_Seq<Int>().subsequence(1, 3))
        causesPreconditionFailure { mk_Seq1(1, 2).subsequence(3, 4) }
    }

    @Test
    fun sequenceModification() {
        val s = mk_Seq(1, 2, 3)
        assertEquals(s, s * mk_Mapping())
        assertEquals(mk_Seq(1, 7, 3), s * mk_Mapping(mk_(2uL, 7)))
        assertEquals(mk_Seq(8, 2, 9), s * mk_Mapping(mk_(1uL, 8), mk_(3uL, 9)))
        assertEquals(mk_Seq1(8, 2), mk_Seq1(1, 2) * mk_Mapping(mk_(1uL, 8)))
        causesPreconditionFailure { s * mk_Mapping(mk_(4uL, 7)) }
        causesPreconditionFailure { mk_Seq<Int>() * mk_Mapping(mk_(1uL, 7)) }
    }

    @Test
    fun conc() {
        assertEquals(mk_Seq(), conc(mk_Seq<Sequence<Int>>()))
        assertEquals(mk_Seq(), conc(mk_Seq(mk_Seq<Int>(), mk_Seq())))
        assertEquals(mk_Seq(1, 2, 3, 1), conc(mk_Seq(mk_Seq(1, 2), mk_Seq(), mk_Seq(3, 1))))
    }

    @Test
    fun mappingComp() {
        val outer = mk_Mapping(mk_("a", 1), mk_("b", 2), mk_("c", 3))
        val inner = mk_Mapping(mk_(10, "a"), mk_(20, "c"))
        assertEquals(mk_Mapping(mk_(10, 1), mk_(20, 3)), outer comp inner)
        assertEquals(mk_Mapping(), outer comp mk_Mapping<Int, String>())
        causesPreconditionFailure { outer comp mk_Mapping(mk_(10, "d")) }
    }

    @Test
    fun mappingIterate() {
        val m = mk_Mapping(mk_(1, 2), mk_(2, 3), mk_(3, 1))
        assertEquals(mk_Mapping(mk_(1, 1), mk_(2, 2), mk_(3, 3)), m.iterate(0uL))
        assertEquals(m, m.iterate(1uL))
        assertEquals(mk_Mapping(mk_(1, 3), mk_(2, 1), mk_(3, 2)), m.iterate(2uL))
        assertEquals(m.iterate(0uL), m.iterate(3uL))
        // m ** 0 and m ** 1 are defined for any mapping; beyond that its values must be in its domain.
        val open = mk_Mapping(mk_(1, 2), mk_(2, 3))
        assertEquals(open, open.iterate(1uL))
        assertEquals(mk_Mapping(mk_(1, 1), mk_(2, 2)), open.iterate(0uL))
        causesPreconditionFailure { open.iterate(2uL) }
    }

    @Test
    fun functionComp() {
        val double = { i: Int -> i * 2 }
        val describe = { i: Int -> "n=$i" }
        assertEquals("n=6", (describe comp double)(3))
        assertEquals(7, ({ i: Int -> i + 1 } comp double)(3))
    }

    @Test
    fun functionIterate() {
        val double = { i: Int -> i * 2 }
        assertEquals(3, double.iterate(0uL)(3))
        assertEquals(6, double.iterate(1uL)(3))
        assertEquals(24, double.iterate(3uL)(3))
    }
}
