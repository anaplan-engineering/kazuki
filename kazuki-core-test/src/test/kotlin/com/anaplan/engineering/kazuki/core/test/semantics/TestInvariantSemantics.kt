package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.AscendingSequence_Module.is_AscendingSequence
import com.anaplan.engineering.kazuki.core.AscendingSequence_Module.mk_AscendingSequence
import com.anaplan.engineering.kazuki.core.BoundedInjectiveMapping_Module.mk_BoundedInjectiveMapping
import com.anaplan.engineering.kazuki.core.BoundedMapping_Module.as_BoundedMapping
import com.anaplan.engineering.kazuki.core.BoundedMapping_Module.is_BoundedMapping
import com.anaplan.engineering.kazuki.core.BoundedMapping_Module.mk_BoundedMapping
import com.anaplan.engineering.kazuki.core.BoundedRelation_Module.as_BoundedRelation
import com.anaplan.engineering.kazuki.core.BoundedRelation_Module.is_BoundedRelation
import com.anaplan.engineering.kazuki.core.BoundedRelation_Module.mk_BoundedRelation
import com.anaplan.engineering.kazuki.core.BoundedSequence_Module.as_BoundedSequence
import com.anaplan.engineering.kazuki.core.BoundedSequence_Module.is_BoundedSequence
import com.anaplan.engineering.kazuki.core.BoundedSequence_Module.mk_BoundedSequence
import com.anaplan.engineering.kazuki.core.BoundedSet_Module.as_BoundedSet
import com.anaplan.engineering.kazuki.core.BoundedSet_Module.is_BoundedSet
import com.anaplan.engineering.kazuki.core.BoundedSet_Module.mk_BoundedSet
import com.anaplan.engineering.kazuki.core.EvenBoundedSet_Module.is_EvenBoundedSet
import com.anaplan.engineering.kazuki.core.EvenBoundedSet_Module.mk_EvenBoundedSet
import com.anaplan.engineering.kazuki.core.MappingWithZero_Module.mk_MappingWithZero
import com.anaplan.engineering.kazuki.core.RelationWithZero_Module.mk_RelationWithZero
import com.anaplan.engineering.kazuki.core.SequenceOfAtLeastTwo_Module.mk_SequenceOfAtLeastTwo
import com.anaplan.engineering.kazuki.core.SetWithZero_Module.mk_SetWithZero
import com.anaplan.engineering.kazuki.core.test.causesInvariantFailure
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * An invariant limits which values are in a type and nothing else. A value in the type equals the raw value with the
 * same contents, an operator that keeps the type is refused when its result breaks the invariant, and an operator that
 * gives a raw type is not.
 */
class TestInvariantSemantics {

    @Test
    fun setMembershipOfType() {
        assertEquals(mk_Set(0, 9), mk_BoundedSet(0, 9))
        assertEquals(mk_Set(0, 9), as_BoundedSet(mk_Set(0, 9)))
        assertEquals(true, is_BoundedSet(mk_Set(0, 9)))
        assertEquals(false, is_BoundedSet(mk_Set(0, 10)))
        assertEquals(false, is_BoundedSet(as_Set(1..7)))
        causesInvariantFailure { mk_BoundedSet(0, 10) }
        causesInvariantFailure { as_BoundedSet(as_Set(1..7)) }
        // the limit is on cardinality, so repetitions do not count towards it
        assertEquals(6uL, mk_BoundedSet(1, 2, 3, 4, 5, 6, 6, 6).card)
    }

    @Test
    fun setOperatorsKeepTheInvariant() {
        val s = mk_BoundedSet(1, 2, 3, 4)
        causesInvariantFailure { s + 10 }
        causesInvariantFailure { s union mk_Set(10) }
        causesInvariantFailure { s + mk_Set(5, 6, 7) }
        causesInvariantFailure { s.transform { it * 3 } }
        assertEquals(mk_Set(2, 4, 10), as_Set(s).filter { it % 2 == 0 } + 10)
        val z = mk_SetWithZero(0, 1, 2)
        causesInvariantFailure { z - 0 }
        causesInvariantFailure { z inter mk_Set(1, 2) }
        causesInvariantFailure { z.filter { it > 0 } }
        assertEquals(mk_Set(0, 1), z inter mk_Set(0, 1))
    }

    @Test
    fun setOperatorsWithARawResultIgnoreTheInvariant() {
        val z = mk_SetWithZero(0, 1)
        assertEquals(mk_Set(1), z / 0)
        assertEquals(mk_Set(1), z.filter(retainType = false) { it > 0 })
        assertEquals(mk_Set(mk_Set(), mk_Set(0), mk_Set(1), mk_Set(0, 1)), power(z))
        assertEquals(mk_Set(1), dinter(mk_Set<Set<Int>>(z, mk_Set(1, 2))))
        assertEquals(mk_Set(0, 1, 10), dunion(mk_Set<Set<Int>>(mk_BoundedSet(0, 1), mk_Set(10))))
        assertEquals(mk_Set(10, 11), set(mk_BoundedSet(0, 1)) { it + 10 })
    }

    @Test
    fun theLeftOperandGivesTheType() {
        assertEquals(mk_Set(10, 1), mk_Set(10) union mk_BoundedSet(1))
        causesInvariantFailure { mk_BoundedSet(1) union mk_Set(10) }
    }

    @Test
    fun inheritedInvariantsAllHold() {
        assertEquals(true, is_EvenBoundedSet(mk_Set(2, 4)))
        assertEquals(false, is_EvenBoundedSet(mk_Set(2, 3)))
        assertEquals(false, is_EvenBoundedSet(mk_Set(2, 10)))
        causesInvariantFailure { mk_EvenBoundedSet(3) }
        causesInvariantFailure { mk_EvenBoundedSet(10) }
        causesInvariantFailure { mk_EvenBoundedSet(2) + 3 }
        assertEquals<Set<Int>>(mk_BoundedSet(2, 4), mk_EvenBoundedSet(4, 2))
    }

    @Test
    fun sequenceMembershipOfType() {
        assertEquals(mk_Seq(9, 0), mk_BoundedSequence(9, 0))
        assertEquals(mk_Seq(9, 0), as_BoundedSequence(mk_Seq(9, 0)))
        assertEquals(true, is_BoundedSequence(mk_Seq(9, 0)))
        assertEquals(false, is_BoundedSequence(mk_Seq(10)))
        assertEquals(true, is_AscendingSequence(mk_Seq(1, 2, 5)))
        assertEquals(false, is_AscendingSequence(mk_Seq(1, 1)))
        causesInvariantFailure { mk_BoundedSequence(10) }
        causesInvariantFailure { as_BoundedSequence(mk_Seq(10)) }
        causesInvariantFailure { mk_AscendingSequence(2, 1) }
    }

    @Test
    fun sequenceOperatorsKeepTheInvariant() {
        val s = mk_AscendingSequence(1, 3, 5)
        causesInvariantFailure { s.reverse() }
        causesInvariantFailure { s cat mk_Seq(4) }
        causesInvariantFailure { s + 5 }
        causesInvariantFailure { s.insert(4, 1uL) }
        causesInvariantFailure { s * mk_Mapping(mk_(2uL, 7)) }
        causesInvariantFailure { s.transform { -it } }
        assertEquals(mk_Seq(1, 3, 4, 5), s.insert(4, 3uL))
        assertEquals(mk_Seq(1, 4, 5), s * mk_Mapping(mk_(2uL, 4)))
        assertEquals(mk_Seq(1, 5), s.filter { it != 3 })
        val two = mk_SequenceOfAtLeastTwo(1, 2)
        causesInvariantFailure { two.tail() }
        causesInvariantFailure { two.take(1uL) }
        causesInvariantFailure { two.subsequence(2, 2) }
    }

    @Test
    fun sequenceOperatorsWithARawResultIgnoreTheInvariant() {
        val s = mk_AscendingSequence(1, 3)
        assertEquals(mk_Seq(1, 3, 1, 3), conc(mk_Seq<Sequence<Int>>(s, s)))
        assertEquals(mk_Seq(3, 1), as_Seq(s).reverse())
        assertEquals(mk_Seq(-1, -3), seq(s) { -it })
        assertEquals(mk_Seq(1), mk_SequenceOfAtLeastTwo(1, 2).filter(retainType = false) { it == 1 })
        assertEquals(mk_Seq(mk_(1uL, 1), mk_(2uL, 3)), s.tuples)
    }

    @Test
    fun mappingMembershipOfType() {
        assertEquals<Mapping<Int, Int>>(mk_Mapping(mk_(0, 9)), mk_BoundedMapping(mk_(0, 9)))
        assertEquals<Mapping<Int, Int>>(mk_Mapping(mk_(0, 9)), as_BoundedMapping(mk_Mapping(mk_(0, 9))))
        assertEquals(true, is_BoundedMapping(mk_Mapping(mk_(0, 9))))
        assertEquals(false, is_BoundedMapping(mk_Mapping(mk_(10, 1))))
        assertEquals(false, is_BoundedMapping(mk_Mapping(mk_(1, 10))))
        causesInvariantFailure { mk_BoundedMapping(mk_(10, 1)) }
        causesInvariantFailure { as_BoundedMapping(mk_Mapping(mk_(1, 10))) }
    }

    @Test
    fun mappingOperatorsKeepTheInvariant() {
        val m = mk_BoundedMapping(mk_(1, 2), mk_(3, 4))
        causesInvariantFailure { m + mk_(10, 1) }
        causesInvariantFailure { m munion mk_Mapping(mk_(10, 1)) }
        causesInvariantFailure { m * mk_(1, 10) }
        causesInvariantFailure { m * mk_Mapping(mk_(1, 10)) }
        causesInvariantFailure { mk_BoundedInjectiveMapping(mk_(1, 2)) * mk_(10, 3) }
        val z = mk_MappingWithZero(mk_(0, 5), mk_(1, 6))
        causesInvariantFailure { z dsub mk_Set(0) }
        causesInvariantFailure { z drt mk_Set(1) }
        causesInvariantFailure { z rrt mk_Set(6) }
        causesInvariantFailure { z rsub mk_Set(5) }
        assertEquals<Mapping<Int, Int>>(mk_Mapping(mk_(0, 5)), z rrt mk_Set(5))
    }

    @Test
    fun mappingOperatorsWithARawResultIgnoreTheInvariant() {
        val z = mk_MappingWithZero(mk_(0, 5), mk_(5, 0))
        assertEquals(mk_Mapping(mk_(7, 0)), z comp mk_Mapping(mk_(7, 5)))
        assertEquals(mk_Mapping(mk_(0, 0), mk_(5, 5)), z.iterate(2uL))
        assertEquals(mk_Mapping(mk_(0, 5), mk_(5, 0), mk_(20, 1)), dmerge(mk_Set(z, mk_Mapping(mk_(20, 1)))))
        assertEquals(mk_Relation(mk_(6, 0)), mk_MappingWithZero(mk_(0, 6)).inverse)
        assertEquals(mk_Set(0), z image mk_Set(5))
        assertEquals(mk_Mapping(mk_(12, 1)), mk_BoundedInjectiveMapping(mk_(1, 12)).inverse)
    }

    @Test
    fun relationMembershipOfType() {
        assertEquals<Relation<Int, Int>>(mk_Relation(mk_(0, 9), mk_(0, 8)), mk_BoundedRelation(mk_(0, 9), mk_(0, 8)))
        assertEquals<Relation<Int, Int>>(mk_Relation(mk_(0, 9)), as_BoundedRelation(mk_Relation(mk_(0, 9))))
        assertEquals(true, is_BoundedRelation(mk_Relation(mk_(0, 9))))
        assertEquals(false, is_BoundedRelation(mk_Relation(mk_(10, 1))))
        causesInvariantFailure { mk_BoundedRelation(mk_(10, 1)) }
        causesInvariantFailure { as_BoundedRelation(mk_Relation(mk_(1, 10))) }
    }

    @Test
    fun relationOperatorsKeepTheInvariant() {
        causesInvariantFailure { mk_BoundedRelation(mk_(1, 2)) + mk_(10, 1) }
        causesInvariantFailure { mk_RelationWithZero(mk_(0, 1), mk_(1, 1)) dsub mk_Set(0) }
    }

    @Test
    fun relationOperatorsWithARawResultIgnoreTheInvariant() {
        val z = mk_RelationWithZero(mk_(0, 1), mk_(1, 2))
        assertEquals(mk_Relation(mk_(1, 0), mk_(2, 1)), z.inverse)
        assertEquals(mk_Relation(mk_(0, 1), mk_(1, 2), mk_(0, 2)), z.closure)
        assertEquals(mk_Set(2), z image mk_Set(1))
    }
}
