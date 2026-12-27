package com.anaplan.engineering.kazuki.core

import com.anaplan.engineering.kazuki.core.internal._KInjectiveMapping
import com.anaplan.engineering.kazuki.core.internal._KMapping
import com.anaplan.engineering.kazuki.core.internal.__KRelation
import com.anaplan.engineering.kazuki.core.internal.transformMapping
import com.anaplan.engineering.kazuki.core.internal.transformSet
import kotlin.collections.filter as kotlinFilter


interface Relation<out D, out R> : Set<Tuple2<D, R>> {

    val dom: Set<D>

    val rng: Set<R>

}

// TODO
//interface Relation1<D, R> : Relation<D, R> {
//
//    @Invariant
//    fun atLeastOneElement() = card > 0uL
//
//}

fun <D, R> mk_Relation(vararg elems: Tuple2<D, R>): Relation<D, R> = __KRelation(elems.toSet())

fun <D, R> as_Relation(elems: Iterable<Tuple2<D, R>>): Relation<D, R> = __KRelation(
    if (elems is Collection<Tuple2<D, R>>) LinkedHashSet(elems) else elems.toCollection(LinkedHashSet())
)

infix operator fun <D, R, T : Relation<D, R>> T.plus(t: Tuple2<D, R>) =
    addMaplets(listOf(t)) ?: transformSet { it.elements.toMutableSet().apply { add(mk_(t._1, t._2)) } }

infix operator fun <D, R, T : Relation<D, R>> T.plus(m: Relation<D, R>) =
    addMaplets(m) ?: transformSet { it.elements.toMutableSet().apply { addAll(m) } }

infix fun <D, R, T : Relation<D, R>> T.domRestrictTo(s: Set<D>) =
    filterMaplets { k, _ -> k in s } ?: transformSet { it.elements.kotlinFilter { (k, _) -> k in s } }

infix fun <D, R, T : Relation<D, R>> T.drt(s: Set<D>) = domRestrictTo(s)

infix fun <D, R, T : Relation<D, R>> T.rngRestrictTo(s: Set<R>) =
    filterMaplets { _, v -> v in s } ?: transformSet { it.elements.kotlinFilter { (_, v) -> v in s } }

infix fun <D, R, T : Relation<D, R>> T.rrt(s: Set<R>) = rngRestrictTo(s)

infix fun <D, R, T : Relation<D, R>> T.domSubtract(s: Set<D>) =
    filterMaplets { k, _ -> k !in s } ?: transformSet { it.elements.kotlinFilter { (k, _) -> k !in s } }

infix fun <D, R, T : Relation<D, R>> T.dsub(s: Set<D>) = domSubtract(s)

infix fun <D, R, T : Relation<D, R>> T.rngSubtract(s: Set<R>) =
    filterMaplets { _, v -> v !in s } ?: transformSet { it.elements.kotlinFilter { (_, v) -> v !in s } }

infix fun <D, R, T : Relation<D, R>> T.rsub(s: Set<R>) = rngSubtract(s)

/*
 * A mapping is changed through its baseMap, which copies the map once. Going through elements instead would make every
 * maplet into a tuple, copy the tuples into a set and then build a new map from that set.
 *
 * Both functions return null for a relation that is not a mapping, which is changed through elements as before.
 */
@Suppress("UNCHECKED_CAST")
private fun <D, R, T : Relation<D, R>> T.filterMaplets(retain: (D, R) -> Boolean): T? =
    if (this is _KMapping<*, *, *>) {
        (this as Mapping<D, R>).transformMapping { kMap ->
            kMap.baseMap.filterTo(LinkedHashMap()) { (k, v) -> retain(k, v) }
        } as T
    } else {
        null
    }

/*
 * A maplet whose domain element is already mapped to a different value is refused, as it is when the maplets are
 * added to elements. An injective mapping also refuses a value that is already in its range, so it is still changed
 * through elements, which makes that check.
 */
@Suppress("UNCHECKED_CAST")
private fun <D, R, T : Relation<D, R>> T.addMaplets(maplets: Iterable<Tuple2<D, R>>): T? =
    if (this is _KMapping<*, *, *> && this !is _KInjectiveMapping<*, *, *>) {
        (this as Mapping<D, R>).transformMapping { kMap ->
            LinkedHashMap(kMap.baseMap).apply {
                maplets.forEach { (d, r) ->
                    if (containsKey(d) && get(d) != r) {
                        throw PreconditionFailure("$d is already present in mapping domain")
                    }
                    put(d, r)
                }
            }
        } as T
    } else {
        null
    }


