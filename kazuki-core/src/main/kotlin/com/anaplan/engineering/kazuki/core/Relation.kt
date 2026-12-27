package com.anaplan.engineering.kazuki.core

import com.anaplan.engineering.kazuki.core.internal._KInjectiveMapping
import com.anaplan.engineering.kazuki.core.internal._KMapping
import com.anaplan.engineering.kazuki.core.internal.__KRelation
import com.anaplan.engineering.kazuki.core.internal.transformMapping
import com.anaplan.engineering.kazuki.core.internal.toKMapState
import com.anaplan.engineering.kazuki.core.internal.transformSet
import kotlinx.collections.immutable.mutate
import kotlinx.collections.immutable.persistentSetOf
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

/*
 * The inverse of a relation turns every maplet d ↦ r into r ↦ d. Unlike the inverse of an injective mapping it is a
 * relation, as two domain elements may map to the same range element.
 *
 * It is made afresh each time, so a specification that asks for it often should keep it, in a lazy property say. It
 * is made by as_Relation, so images of it are looked up in an index.
 */
val <D, R> Relation<D, R>.inverse: Relation<R, D>
    get() = as_Relation(map { (d, r) -> mk_(r, d) })

/*
 * The relational image of s: every range element that an element of s maps to, as VDM writes r(s).
 *
 * A mapping looks each element of s up in its base map. A relation made by as_Relation or mk_Relation builds an index
 * from domain to range the first time it is asked, so an image costs a lookup for each element of s. Any other relation
 * passes over its maplets.
 */
@Suppress("UNCHECKED_CAST")
infix fun <D, R> Relation<D, R>.image(s: Set<D>): Set<R> = when (this) {
    is _KMapping<*, *, *> -> (this as _KMapping<D, R, *>).baseMap.let { m ->
        as_Set(persistentSetOf<R>().mutate { result -> s.forEach { d -> if (m.containsKey(d)) result.add(m[d] as R) } })
    }

    is __KRelation<*, *> -> (this as __KRelation<D, R>).index.let { index ->
        as_Set(persistentSetOf<R>().mutate { result -> s.forEach { d -> index[d]?.let { result.addAll(it) } } })
    }

    else -> set(this, filter = { it._1 in s }) { it._2 }
}

/*
 * The transitive closure of a relation: t ↦ u whenever u can be reached from t by following one or more maplets.
 *
 * The successors of each element are gathered once. Then everything reachable from each domain element is found by
 * following them, visiting each element once, so the cost is at most the number of domain elements times the number
 * of maplets.
 */
val <T> Relation<T, T>.closure: Relation<T, T>
    get() {
        val successors = LinkedHashMap<T, MutableList<T>>()
        forEach { (d, r) -> successors.getOrPut(d) { ArrayList() }.add(r) }
        fun reachable(from: T): Set<T> {
            val reached = LinkedHashSet<T>()
            val toVisit = ArrayDeque(successors.getValue(from))
            while (toVisit.isNotEmpty()) {
                val t = toVisit.removeFirst()
                if (reached.add(t)) successors[t]?.let { toVisit.addAll(it) }
            }
            return reached
        }
        return as_Relation(successors.keys.flatMap { d -> reachable(d).map { mk_(d, it) } })
    }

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
    removeMaplets(s) ?: transformSet { it.elements.kotlinFilter { (k, _) -> k !in s } }

infix fun <D, R, T : Relation<D, R>> T.dsub(s: Set<D>) = domSubtract(s)

infix fun <D, R, T : Relation<D, R>> T.rngSubtract(s: Set<R>) =
    filterMaplets { _, v -> v !in s } ?: transformSet { it.elements.kotlinFilter { (_, v) -> v !in s } }

infix fun <D, R, T : Relation<D, R>> T.rsub(s: Set<R>) = rngSubtract(s)

/*
 * A mapping is changed through its persistent baseMap. Adding or removing a maplet costs O(log n), and keeping only
 * some maplets builds the new map once. Going through elements instead would make every maplet into a tuple, copy the
 * tuples into a set and then build a new map from that set.
 *
 * These functions return null for a relation that is not a mapping, which is changed through elements as before.
 */
@Suppress("UNCHECKED_CAST")
private fun <D, R, T : Relation<D, R>> T.filterMaplets(retain: (D, R) -> Boolean): T? =
    if (this is _KMapping<*, *, *>) {
        (this as Mapping<D, R>).transformMapping { kMap ->
            kMap.baseMap.toKMapState().mutate { m -> m.entries.removeAll { (k, v) -> !retain(k, v) } }
        } as T
    } else {
        null
    }

/*
 * Removing a few domain elements, as when a single cell is cleared, costs O(log n) each. When there are more to remove
 * than maplets, the maplets are filtered instead.
 */
@Suppress("UNCHECKED_CAST")
private fun <D, R, T : Relation<D, R>> T.removeMaplets(s: Set<D>): T? =
    if (this is _KMapping<*, *, *>) {
        (this as Mapping<D, R>).transformMapping { kMap ->
            kMap.baseMap.toKMapState().mutate { m ->
                if (s.size <= m.size) s.forEach { m.remove(it) } else m.keys.retainAll { it !in s }
            }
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
            kMap.baseMap.toKMapState().mutate { m ->
                maplets.forEach { (d, r) ->
                    if (m.containsKey(d) && m[d] != r) {
                        throw PreconditionFailure("$d is already present in mapping domain")
                    }
                    m[d] = r
                }
            }
        } as T
    } else {
        null
    }


