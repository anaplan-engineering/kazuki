package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.AtLeastTwoSequences_Module.mk_AtLeastTwoSequences
import com.anaplan.engineering.kazuki.core.BoundedMapping_Module.is_BoundedMapping
import com.anaplan.engineering.kazuki.core.BoundedMapping_Module.mk_BoundedMapping
import com.anaplan.engineering.kazuki.core.BoundedRelation_Module.mk_BoundedRelation
import com.anaplan.engineering.kazuki.core.BoundedSequence1_Module.mk_BoundedSequence1
import com.anaplan.engineering.kazuki.core.SequenceOfAtLeastTwo_Module.mk_SequenceOfAtLeastTwo
import com.anaplan.engineering.kazuki.core.SetExtension_Module.mk_SetExtension
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Cases at the edge of an operator's definition: null values, sequences of one element, containment in a sequence with
 * an invariant, and equality between kinds of set.
 */
class TestSemanticEdgeCases {

    /** Equality is symmetric. A mapping or relation is a set of pairs, and a raw set says it equals one. */
    @Test
    fun setAndRelationEqualityIsSymmetric() {
        val set = mk_Set(mk_(1, 2))
        val relations = listOf<Set<Tuple2<Int, Int>>>(
            mk_Relation(mk_(1, 2)), mk_Mapping(mk_(1, 2)), mk_Mapping1(mk_(1, 2)), mk_InjectiveMapping(mk_(1, 2)),
            mk_InjectiveMapping1(mk_(1, 2)), mk_BoundedRelation(mk_(1, 2)), mk_BoundedMapping(mk_(1, 2))
        )
        listOf<Set<Tuple2<Int, Int>>>(set, mk_Set1(mk_(1, 2)), mk_SetExtension(mk_(1, 2))).forEach { s ->
            relations.forEach {
                assertEquals(true, s == it, "$s == $it")
                assertEquals(true, it == s, "$it == $s")
                assertEquals(s.hashCode(), it.hashCode(), "hash of $s and $it")
                assertEquals(false, it == mk_Set(mk_(1, 3)), "$it")
                assertEquals(false, it == mk_Set(1), "$it")
            }
        }
    }

    /** The empty sequence is contained in every sequence. */
    @Test
    fun emptySequenceIsContainedInASequence1() {
        assertEquals(true, mk_Seq<Int>() subseq mk_Seq1(1))
    }

    /** Whether s is contained in t does not depend on whether the parts of t satisfy the invariant of t. */
    @Test
    fun containmentInASequenceWithAnInvariant() {
        assertEquals(true, mk_Seq(2) subseq mk_SequenceOfAtLeastTwo(1, 2))
    }

    @Test
    fun indexOfASequenceInASequenceWithAnInvariant() {
        assertEquals(2uL, mk_SequenceOfAtLeastTwo(1, 2).indexOf(mk_Seq(2)))
    }

    /** tl [e] is [], whatever the static type of the sequence. */
    @Test
    fun tailOfASequence1SeenAsASequence() {
        val s: Sequence<Int> = mk_Seq1(1)
        assertEquals(mk_Seq(), s.tail())
    }

    /** A fold over one element is that element. */
    @Test
    fun fold1OfOneElement() {
        assertEquals(1, mk_Set1(1).fold1 { x, y -> x + y })
        assertEquals(1, mk_Seq1(1).fold1 { x, y -> x + y })
    }

    @Test
    fun fold1OfOneElementWithAnInvariant() {
        assertEquals(1, mk_BoundedSequence1(1).fold1 { x, y -> x + y })
    }

    /** The product of a single set is the set of sequences of one element. */
    @Test
    fun productOfASequence1OfOneSet() {
        assertEquals(mk_Set(mk_Seq(1), mk_Seq(2)), cartesianProduct(mk_Seq1(mk_Set(1, 2))))
    }

    /** The element that iota selects may be nil. */
    @Test
    fun iotaSelectingNil() {
        assertEquals(null, iota(mk_Set(1, null)) { it == null })
        assertFailsWith<IotaDoesNotSelectResult> { iota(mk_Set(1, 2)) { it == null } }
        assertFailsWith<IotaDoesNotSelectResult> { iota(mk_Set(1, 2)) { true } }
    }

    /** Pairs that give a domain element two values are not a mapping, so are in no mapping type. */
    @Test
    fun conflictingPairsAreNotInAMappingType() {
        assertEquals(false, is_Mapping(mk_(1, 2), mk_(1, 3)))
        assertEquals(false, is_BoundedMapping(mk_(1, 2), mk_(1, 3)))
    }

    /** The empty sequence is found at the start of any sequence. */
    @Test
    fun indexOfTheEmptySequence() {
        assertEquals(1uL, mk_Seq(1, 2).indexOf(mk_Seq()))
        assertEquals(1uL, mk_Seq<Int>().indexOf(mk_Seq()))
    }

    /** Concatenating sequences does not depend on whether the rest of the outer sequence satisfies its invariant. */
    @Test
    fun dcatOfASequenceWithAnInvariant() {
        assertEquals(mk_Seq(1, 2), dcat(mk_AtLeastTwoSequences(mk_Seq(1), mk_Seq(2))))
    }
}
