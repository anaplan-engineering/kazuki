package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.BoundedSequence_Module.mk_BoundedSequence
import com.anaplan.engineering.kazuki.core.BoundedMapping_Module.mk_BoundedMapping
import com.anaplan.engineering.kazuki.core.BoundedRelation_Module.mk_BoundedRelation
import com.anaplan.engineering.kazuki.core.BoundedSet_Module.mk_BoundedSet
import kotlin.test.Test
import kotlin.test.assertEquals

/** Collections are values: nested ones are compared by their contents, and nothing changes them once made. */
class TestValueSemantics {

    @Test
    fun nestedCollectionsAreComparedByContents() {
        assertEquals(1uL, mk_Set<Set<Int>>(mk_Set(1, 2), mk_Set(2, 1), mk_BoundedSet(1, 2)).card)
        assertEquals(1uL, mk_Set<Sequence<Int>>(mk_Seq(1, 2), mk_BoundedSequence(1, 2)).card)
        assertEquals(2uL, mk_Set<Sequence<Int>>(mk_Seq(1, 2), mk_BoundedSequence(2, 1)).card)
        assertEquals(1uL, mk_Set<Relation<Int, Int>>(mk_Mapping(mk_(1, 2)), mk_BoundedMapping(mk_(1, 2)), mk_BoundedRelation(mk_(1, 2))).card)
        assertEquals(7, mk_Mapping<Set<Int>, Int>(mk_(mk_Set(1, 2), 7))[mk_BoundedSet(2, 1)])
        assertEquals(true, mk_BoundedSet(1) in power(mk_Set(1, 2)))
    }

    @Test
    fun changingTheSourceDoesNotChangeTheCollection() {
        val source = mutableListOf(1, 2)
        val pairs = mutableListOf(mk_(1, 2))
        val set = as_Set(source)
        val seq = as_Seq(source)
        val mapping = as_Mapping(pairs)
        val relation = as_Relation(pairs)
        source.add(3)
        pairs.add(mk_(3, 4))
        assertEquals(2uL, set.card)
        assertEquals(2uL, seq.len)
        assertEquals(1uL, mapping.card)
        assertEquals(1uL, relation.card)
    }
}
