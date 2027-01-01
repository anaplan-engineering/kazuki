package com.anaplan.engineering.kazuki.core

import com.anaplan.engineering.kazuki.core.internal.*
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.mutate
import kotlinx.collections.immutable.persistentMapOf
import kotlin.collections.filterNotNull
import kotlin.collections.filter as kotlinFilter
import kotlin.collections.sorted as kotlinSorted
import kotlin.collections.sortedWith as kotlinSortedWith

interface Set1<out T> : Set<T> {

    @Invariant
    fun atLeastOneElement() = card > 0uL

}

fun <T> mk_Set(vararg elems: T): Set<T> = __KSet(elems.asList())

fun <T> as_Set(elems: Iterable<T>): Set<T> = __KSet(elems)

fun <T> as_Set(elems: Array<T>): Set<T> = __KSet(elems.asList())

fun <T> mk_Set1(vararg elems: T): Set1<T> =
    if (elems.isEmpty()) {
        throw PreconditionFailure("Cannot create set1 without elements")
    } else {
        __KSet1(elems.asList())
    }

/*
 * elems is read once, into the state of the new set, and that state is checked for emptiness.
 */
fun <T> as_Set1(elems: Iterable<T>): Set1<T> = elems.toKSetState().let { elements ->
    if (elements.isEmpty()) {
        throw PreconditionFailure("Cannot convert to set1 without elements")
    } else {
        __KSet1(elements)
    }
}

fun <T> as_Set1(elems: Array<T>): Set1<T> =
    if (elems.isEmpty()) {
        throw PreconditionFailure("Cannot convert to set1 without elements")
    } else {
        __KSet1(elems.asList())
    }

fun Set<*>.pretty() = this.prettyOrDefault()

/*
 * A set whose state is persistent drops the elements that fail fn, so a filter that keeps most of them shares most of
 * the structure.
 *
 * Any other state, such as the state of a generated set type, is not copied whole only to have most of it removed: the
 * new state is built from the elements kept.
 *
 * A mapping's elements are a view over its base map, so it keeps the maplets that pass in a new base map instead.
 */
fun <T, S : Set<T>> S.filter(fn: (T) -> Boolean): S =
    filterMapping(fn) ?: transformSet { kSet ->
        kSet.elements.let { e -> if (e is PersistentSet<T>) e.removeAll { !fn(it) } else e.filterToKSetState(fn) }
    }

/*
 * A mapping is a set of maplets, so when this set is a mapping T is a Tuple2 and fn is a condition on maplets. The compiler
 * cannot infer that from the check that this is a _KMapping, so fn is cast to say so.
 */
@Suppress("UNCHECKED_CAST")
private fun <T, S : Set<T>> S.filterMapping(fn: (T) -> Boolean): S? =
    if (this is _KMapping<*, *, *>) {
        val retain = fn as (Tuple2<Any?, Any?>) -> Boolean
        (this as Mapping<Any?, Any?>).transformMapping { kMap ->
            persistentMapOf<Any?, Any?>().mutate { m -> kMap.baseMap.forEach { (d, r) -> if (retain(mk_(d, r))) m[d] = r } }
        } as S
    } else {
        null
    }

inline fun <reified T : Any> Set<*>.filterIs_(): Set<T> =
    as_Set(this.filterNotNull().kotlinFilter { is_<T>(it) }.map { as_<T>(it) })

inline fun <reified T : Any> Set<Any>.as_SetOf(): Set<T> {
    pre { forall(this) { is_<T>(it) } }
    return as_Set(this.map { as_<T>(it) })
}

inline fun <reified T : Any> Set1<Any>.as_Set1Of(): Set1<T> {
    pre { forall(this) { is_<T>(it) } }
    return as_Set1(this.map { as_<T>(it) })
}

fun <T, S : Set<T>> S.transform(fn: (T) -> T): S = transformSet { it.elements.map(fn) }

fun <T> Set<T>.filter(retainType: Boolean, fn: (T) -> Boolean): Set<T> =
    if (retainType) {
        this.filter(fn)
    } else {
        as_Set(this.kotlinFilter(fn))
    }

fun <T> Set1<T>.fold1(fn: (T, T) -> T): T = toList().let { list ->
    list.drop(1).fold(list.first(), fn)
}

infix fun <T> Set<T>.subset(other: Set<T>) = other.containsAll(this)

infix fun <T> Set<T>.psubset(other: Set<T>) = card < other.card && other.containsAll(this)

infix fun <T, U> Iterable<T>.x(other: Iterable<U>) = as_Set(flatMap { t -> other.map { u -> mk_(t, u) } })

infix fun <T, S : Set<T>> S.inter(other: Set<T>) = transformSet { it.elements.toKSetState().removeAll { e -> e !in other } }

infix fun <T, S : Set<T>> S.union(other: Set<T>) = transformSet { it.elements.toKSetState().addAll(other) }

val <T> Set<T>.card: nat get() = size.toNat()

fun <T> Set<T>.arbitrary() =
    if (isEmpty()) throw PreconditionFailure("Cannot get arbitrary member of emptyset") else first()

fun <T> Set<T>.single(): T {
    if (card != 1uL) {
        throw PreconditionFailure("Cannot get single item for set with cardinality $card")
    }
    return first()
}

/*
 * The elements of the set as a sequence in ascending order, each appearing once.
 *
 * Elements that comparator considers equal are all kept, in the order the set gives them.
 */
fun <T : Comparable<T>> Set<T>.sorted(): Sequence<T> = as_Seq(kotlinSorted())

fun <T : Comparable<T>> Set1<T>.sorted(): Sequence1<T> = as_Seq1(kotlinSorted())

fun <T> Set<T>.sortedWith(comparator: Comparator<in T>): Sequence<T> = as_Seq(kotlinSortedWith(comparator))

fun <T> Set1<T>.sortedWith(comparator: Comparator<in T>): Sequence1<T> = as_Seq1(kotlinSortedWith(comparator))

fun <T> dunion(sets: Set<Set<T>>) = as_Set(sets.flatten())

/*
 * The distributed intersection of sets, as VDM's dinter: the elements that are in every one of them.
 *
 * VDM leaves dinter of the empty set undefined, so it is refused.
 */
fun <T> dinter(sets: Set<Set<T>>): Set<T> =
    if (sets.isEmpty()) {
        throw PreconditionFailure("Cannot take dinter of an empty set of sets")
    } else {
        as_Set(sets.first().kotlinFilter { e -> forall(sets) { e in it } })
    }

/*
 * The power set, as VDM's power: every subset of s, the empty set and s included.
 *
 * Each element of s doubles the subsets found so far, so a set of n elements has 2^n subsets.
 */
fun <T> power(s: Set<T>): Set<Set<T>> =
    as_Set(s.fold(listOf(mk_Set<T>())) { subsets, e -> subsets + subsets.map { it + e } })

infix operator fun <T, S : Set<T>> S.plus(s: Set<T>) = transformSet { it.elements.toKSetState().addAll(s) }
infix operator fun <T, S : Set<T>> S.plus(t: T) = transformSet { it.elements.toKSetState().add(t) }

infix operator fun <T, S : Set<T>> S.minus(s: Set<T>): S = diff(s)
infix operator fun <T, S : Set<T>> S.minus(t: T): S = diff(t)

infix operator fun <T> Set<T>.div(s: Set<T>): Set<T> = as_Set(this).diff(s)
infix operator fun <T> Set<T>.div(t: T): Set<T> = as_Set(this).diff(t)

fun <T, S : Set<T>> S.diff(s: Set<T>): S =
    transformSet { it.elements.toKSetState().removeAll(s) }

fun <T, S : Set<T>> S.diff(t: T): S =
    transformSet { it.elements.toKSetState().remove(t) }

fun <T> cartesianProduct(iterables: Sequence<Iterable<T>>): Set<Sequence<T>> {

    fun combineNext(current: List<List<T>>, iters: List<Iterable<T>>): List<List<T>> =
        if (iters.isEmpty()) {
            current
        } else {
            combineNext(
                iters.first().flatMap { i -> current.map { c -> c + i } },
                iters.drop(1)
            )
        }

    return as_Set(combineNext(iterables.first().map { listOf(it) }, iterables.toList().drop(1)).map { as_Seq(it) })
}