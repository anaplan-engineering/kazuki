package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.BoundedMapping_Module.mk_BoundedMapping
import com.anaplan.engineering.kazuki.core.BoundedRelation_Module.mk_BoundedRelation
import com.anaplan.engineering.kazuki.core.BoundedSequence_Module.mk_BoundedSequence
import com.anaplan.engineering.kazuki.core.BoundedSet_Module.mk_BoundedSet
import com.anaplan.engineering.kazuki.core.CaselessString_Module.mk_CaselessString
import com.anaplan.engineering.kazuki.core.DomainMapping_Module.mk_DomainMapping
import com.anaplan.engineering.kazuki.core.LimitedMapping_Module.mk_LimitedMapping
import com.anaplan.engineering.kazuki.core.LimitedRelation_Module.mk_LimitedRelation
import com.anaplan.engineering.kazuki.core.LimitedSequence_Module.mk_LimitedSequence
import com.anaplan.engineering.kazuki.core.LimitedSet_Module.mk_LimitedSet
import com.anaplan.engineering.kazuki.core.ParityRelation_Module.mk_ParityRelation
import com.anaplan.engineering.kazuki.core.ParitySet_Module.mk_ParitySet
import com.anaplan.engineering.kazuki.core.IntRecord1_Module.mk_IntRecord1
import com.anaplan.engineering.kazuki.core.IntRecord2_Module.mk_IntRecord2
import com.anaplan.engineering.kazuki.core.IntRecord3_Module.mk_IntRecord3
import com.anaplan.engineering.kazuki.core.IntRecord5_Module.mk_IntRecord5
import com.anaplan.engineering.kazuki.core.Time_Module.mk_Time
import com.anaplan.engineering.kazuki.core.IntRecord4_Module.mk_IntRecord4
import com.anaplan.engineering.kazuki.core.NearestMinuteTime_Module.mk_NearestMinuteTime
import com.anaplan.engineering.kazuki.core.WorkingTime_Module.mk_WorkingTime
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Equality is symmetric. A type with a comparable type limit or a comparable property equals only values of that type, whichever operand comes
 * first.
 */
class TestCustomEqualitySemantics {

    private val maplet = mk_(1, 2)

    private val rawRelations = listOf<Any>(
        mk_Set(maplet), mk_Set1(maplet), mk_Relation(maplet), mk_Mapping(maplet), mk_Mapping1(maplet),
        mk_InjectiveMapping(maplet), mk_InjectiveMapping1(maplet), mk_BoundedRelation(maplet), mk_BoundedMapping(maplet)
    )

    private fun assertEquality(expected: Boolean, a: Any, b: Any) {
        assertEquals(expected, a == b, "$a == $b")
        assertEquals(expected, b == a, "$b == $a")
        if (expected) assertEquals(a.hashCode(), b.hashCode(), "hash of $a and $b")
    }

    @Test
    fun setWithCustomEquality() =
        listOf<Any>(mk_LimitedSet(1, 2), mk_ParitySet(1, 2)).forEach { custom ->
            listOf<Any>(mk_Set(1, 2), mk_Set1(1, 2), mk_BoundedSet(1, 2)).forEach { assertEquality(false, it, custom) }
        }

    @Test
    fun relationWithCustomEquality() =
        listOf<Any>(mk_LimitedRelation(maplet), mk_ParityRelation(maplet), mk_LimitedMapping(maplet), mk_DomainMapping(maplet))
            .forEach { custom -> rawRelations.forEach { assertEquality(false, it, custom) } }

    @Test
    fun sequenceWithCustomEquality() {
        listOf<Any>(mk_Seq(1, 2), mk_Seq1(1, 2), mk_BoundedSequence(1, 2))
            .forEach { assertEquality(false, it, mk_LimitedSequence(1, 2)) }
        listOf<Any>(mk_Seq('a'), mk_Seq1('a')).forEach { assertEquality(false, it, mk_CaselessString('a')) }
    }

    @Test
    fun customEqualityWithinTheType() {
        assertEquality(true, mk_LimitedSet(1, 2), mk_LimitedSet(2, 1))
        assertEquality(true, mk_LimitedSequence(1, 2), mk_LimitedSequence(1, 2))
        assertEquality(true, mk_LimitedRelation(maplet), mk_LimitedRelation(maplet))
        assertEquality(true, mk_LimitedMapping(maplet), mk_LimitedMapping(maplet))
        assertEquality(true, mk_ParitySet(1, 2), mk_ParitySet(3, 4))
        assertEquality(true, mk_ParityRelation(maplet), mk_ParityRelation(mk_(3, 4)))
        assertEquality(true, mk_DomainMapping(maplet), mk_DomainMapping(mk_(1, 7)))
        assertEquality(false, mk_ParitySet(1), mk_ParitySet(2))
    }

    /** Being a proper subset concerns elements only, so a set is not a proper subset of one with the same elements. */
    @Test
    fun properSubsetIgnoresCustomEquality() {
        assertEquals(false, mk_Set(1, 2) psubset mk_LimitedSet(1, 2))
        assertEquals(false, mk_LimitedSet(1, 2) psubset mk_Set(1, 2))
        assertEquals(true, mk_Set(1) psubset mk_LimitedSet(1, 2))
    }

    /** A record is a tuple, so equals a tuple with the same fields. */
    @Test
    fun recordAndTuple() {
        assertEquality(true, mk_(8, "a"), mk_IntRecord1(8, "a"))
        assertEquality(true, mk_(8, "a"), mk_IntRecord2(8, "a"))
        assertEquality(true, mk_(8, "a"), mk_(8, "a"))
        assertEquality(true, mk_(8, null), mk_(8, null))
        assertEquality(false, mk_(8, "a"), mk_IntRecord1(8, "b"))
        assertEquality(false, mk_(8, "a"), mk_IntRecord1(7, "a"))
        assertEquality(false, mk_(8, "a", 1), mk_IntRecord1(8, "a"))
        assertEquality(false, mk_(8), mk_(8, "a"))
    }

    @Test
    fun recordAndTupleInCollections() {
        assertEquality(true, mk_Set<Any>(mk_(8, "a")), mk_Set<Any>(mk_IntRecord1(8, "a")))
        assertEquality(true, mk_Seq<Any>(mk_(8, "a")), mk_Seq<Any>(mk_IntRecord1(8, "a")))
        assertEquals(1uL, mk_Set<Any>(mk_(8, "a"), mk_IntRecord1(8, "a")).card)
    }

    @Test
    fun recordWithCustomEqualityAndTuple() {
        assertEquality(false, mk_(8, "a"), mk_IntRecord3(8, "a"))
        assertEquality(false, mk_(8, "a"), mk_IntRecord5(8, "a"))
        assertEquality(false, mk_(8, 1, 2, Time.Zone.GMT), mk_Time(8, 1, 2, Time.Zone.GMT))
    }

    /** VDM requires an eq clause to be an equivalence relation. */
    @Test
    fun customEqualityIsAnEquivalenceRelation() {
        val utc = Time.Zone.GMT
        val cet = Time.Zone.CET
        val values = listOf<Any>(
            mk_Time(10, 0, 0, utc), mk_Time(11, 0, 0, cet), mk_Time(10, 0, 0, cet), mk_WorkingTime(10, 0, 0, utc),
            mk_WorkingTime(11, 0, 0, cet), mk_NearestMinuteTime(10, 0, 0, utc), mk_NearestMinuteTime(10, 0, 9, utc),
            mk_(10, 0, 0, utc), mk_ParitySet(1, 2), mk_ParitySet(3, 4), mk_ParitySet(1), mk_Set(1, 2), mk_LimitedSet(1, 2),
            mk_IntRecord1(8, "a"), mk_IntRecord2(8, "a"), mk_IntRecord3(8, "a"), mk_IntRecord4(8, "a"), mk_IntRecord5(8, "a"),
            mk_(8, "a")
        )
        values.forEach { a ->
            assertEquals(a, a)
            values.forEach { b ->
                assertEquality(a == b, a, b)
                values.forEach { c -> if (a == b && b == c) assertEquals(true, a == c, "$a == $b == $c") }
            }
        }
    }
}
