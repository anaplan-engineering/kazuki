package com.anaplan.engineering.kazuki.core.test

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.MappingExtension_Module.mk_MappingExtension
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/*
 * Mappings are changed through their persistent base map and expose their maplets as a view, and sets are changed
 * through their persistent elements. These tests cover what that must keep: the type and order of the result, the conflicts that
 * are refused, and how the maplets behave as a set.
 */
class TestCollectionCopies {

    @Test
    fun operatorsKeepTheMappingType() {
        val m = mk_MappingExtension(mk_(1, 2), mk_(2, 3))
        assertTrue((m + mk_(3, 4)) is MappingExtension<*, *>)
        assertTrue((m + mk_Relation(mk_(3, 4))) is MappingExtension<*, *>)
        assertTrue((m dsub mk_Set(1)) is MappingExtension<*, *>)
        assertTrue((m drt mk_Set(1)) is MappingExtension<*, *>)
        assertTrue((m rrt mk_Set(2)) is MappingExtension<*, *>)
        assertTrue((m rsub mk_Set(2)) is MappingExtension<*, *>)
        assertTrue((mk_Mapping1(mk_(1, 2), mk_(2, 3)) dsub mk_Set(1)) is Mapping1<*, *>)
    }

    @Test
    fun operatorsKeepInsertionOrder() {
        val m = mk_Mapping(mk_(3, "c"), mk_(1, "a"), mk_(2, "b"))
        assertEquals(listOf(3, 1, 2, 4), (m + mk_(4, "d")).map { it._1 })
        assertEquals(listOf(3, 1, 2), (m + mk_(1, "a")).map { it._1 })
        assertEquals(listOf(3, 2), (m dsub mk_Set(1)).map { it._1 })
    }

    /*
     * An override keeps a domain element that is already mapped in its place, and puts a new one at the end.
     */
    @Test
    fun overrideKeepsInsertionOrder() {
        val m = mk_Mapping(mk_(3, "c"), mk_(1, "a"), mk_(2, "b"))
        assertEquals(listOf(mk_(3, "c"), mk_(1, "z"), mk_(2, "b")), (m * mk_(1, "z")).toList())
        assertEquals(listOf(3, 1, 2, 4), (m * mk_(4, "d")).map { it._1 })
        assertEquals(listOf(3, 1, 2, 5), (m * mk_Mapping(mk_(5, "e"), mk_(3, "y"))).map { it._1 })
    }

    /*
     * Subtracting more domain elements than the mapping has filters its maplets instead of removing each element.
     */
    @Test
    fun subtractingMoreDomainElementsThanMaplets() {
        val m = mk_Mapping(mk_(1, "a"), mk_(2, "b"))
        assertEquals(mk_Mapping(mk_(2, "b")), m dsub mk_Set(1, 3, 4, 5))
        assertEquals(mk_Mapping(), m dsub mk_Set(1, 2, 3))
    }

    @Test
    fun addingConflictingMapletsInOneRelationIsRefused() {
        causesPreconditionFailure { mk_Mapping(mk_(1, 2)) + mk_Relation(mk_(3, 4), mk_(3, 5)) }
    }

    /*
     * Iterating a mapping and comparing it with a relation both go through its maplets.
     */
    @Test
    fun mapletsBehaveAsASetOfTuples() {
        val m = mk_Mapping(mk_(1, 2), mk_(2, 3))
        assertEquals(setOf(mk_(1, 2), mk_(2, 3)), m.toSet())
        assertEquals<Set<Tuple2<Int, Int>>>(mk_Relation(mk_(1, 2), mk_(2, 3)), m)
        assertNotEquals<Set<Tuple2<Int, Int>>>(mk_Relation(mk_(1, 2), mk_(2, 4)), m)
    }

    @Test
    fun aMapletWithANullValueIsOnlyContainedWhenMapped() {
        val m = mk_Mapping<Int, Int?>(mk_(1, null))
        assertEquals<Set<Tuple2<Int, Int?>>>(mk_Relation(mk_(1, null)), m)
        assertNotEquals<Set<Tuple2<Int, Int?>>>(mk_Relation(mk_(2, null)), m)
    }

    @Test
    fun setsFromAnIterableThatIsNotACollection() {
        val elems = Iterable { listOf(1, 2, 2).iterator() }
        assertEquals(mk_Set(1, 2), as_Set(elems))
        assertEquals(mk_Set1(1, 2), as_Set1(elems))
        causesPreconditionFailure { as_Set1(Iterable { emptyList<Int>().iterator() }) }
        assertEquals(mk_Relation(mk_(1, 2)), as_Relation(Iterable { listOf(mk_(1, 2)).iterator() }))
    }
}
