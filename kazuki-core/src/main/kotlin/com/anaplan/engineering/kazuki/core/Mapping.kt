package com.anaplan.engineering.kazuki.core

import com.anaplan.engineering.kazuki.core.internal.*
import kotlinx.collections.immutable.mutate

interface Mapping<D, out R> : Relation<D, R> {

    operator fun get(d: D): R

}

interface InjectiveMapping<D, R> : Mapping<D, R> {
    val inverse: Mapping<R, D>

    @Invariant
    fun noDuplicatesInRange() = dom.card == rng.card
}

interface InjectiveMapping1<D, R> : InjectiveMapping<D, R>, Mapping1<D, R>

interface Mapping1<D, out R> : Mapping<D, R>, Set1<Tuple2<D, R>> {
    val card: nat1

    override val dom: Set1<D>

    override val rng: Set1<R>

}

fun <D, R> as_Mapping(maplets: Iterable<Tuple2<D, R>>): Mapping<D, R> =
    __KMapping(createBaseMap(maplets))

fun <D, R> as_Mapping(maplets: Array<Tuple2<D, R>>): Mapping<D, R> = as_Mapping(maplets.toList())

fun <D, R> mk_Mapping(vararg maplets: Tuple2<D, R>): Mapping<D, R> = as_Mapping(maplets.toList())

fun <D, R> as_InjectiveMapping(maplets: Iterable<Tuple2<D, R>>): InjectiveMapping<D, R> {
    val baseMap = createBaseMap(maplets)
    pre("Injective map may not have duplicates in range") { baseMap.keys.size == baseMap.values.toSet().size }
    return __KInjectiveMapping(baseMap)
}

fun <D, R> as_InjectiveMapping(maplets: Array<Tuple2<D, R>>): InjectiveMapping<D, R> =
    as_InjectiveMapping(maplets.toList())

fun <D, R> mk_InjectiveMapping(vararg maplets: Tuple2<D, R>): InjectiveMapping<D, R> =
    as_InjectiveMapping(maplets.toList())

fun <D, R> as_InjectiveMapping1(maplets: Iterable<Tuple2<D, R>>): InjectiveMapping1<D, R> {
    val baseMap = createBaseMap(maplets)
    pre("Cannot create empty InjectiveMapping1") { baseMap.isNotEmpty() }
    pre("Injective map may not have duplicates in range") { baseMap.keys.size == baseMap.values.toSet().size }
    return __KInjectiveMapping1(baseMap)
}

fun <D, R> as_InjectiveMapping1(maplets: Array<Tuple2<D, R>>): InjectiveMapping1<D, R> =
    as_InjectiveMapping1(maplets.toList())

fun <D, R> mk_InjectiveMapping1(vararg maplets: Tuple2<D, R>): InjectiveMapping1<D, R> =
    as_InjectiveMapping1(maplets.toList())

fun <D, R> is_Mapping(maplets: Iterable<Tuple2<D, R>>) = as_Relation(maplets).let { it.dom.card == it.card }

fun <D, R> is_Mapping(vararg maplets: Tuple2<D, R>) = mk_Relation(*maplets).let { it.dom.card == it.card }

fun <D, R> as_Mapping1(maplets: Iterable<Tuple2<D, R>>): Mapping1<D, R> {
    val baseMap = createBaseMap(maplets)
    pre("Cannot create empty Mapping1") { baseMap.isNotEmpty() }
    return __KMapping1(baseMap)
}

fun <D, R> mk_Mapping1(vararg maplets: Tuple2<D, R>) = as_Mapping1(maplets.toList())

/*
 * The failure message pretty-prints three values, so it is built only when a domain element maps to two values. Building
 * it for every maplet, as passing it to pre did, made pretty-printing a large part of building any mapping.
 */
private fun <D, R> createBaseMap(maplets: Iterable<Tuple2<D, R>>): LinkedHashMap<D, R> =
    LinkedHashMap<D, R>().apply {
        maplets.forEach { (d, r) ->
            if (containsKey(d) && get(d) != r) {
                throw PreconditionFailure(
                    "${d.prettyOrDefault()} cannot map to ${get(d).prettyOrDefault()} and ${r.prettyOrDefault()}"
                )
            }
            put(d, r)
        }
    }

infix fun <D, R, M : Mapping<D, R>> M.munion(r: Relation<D, R>) = this + r

/*
 * An override puts each maplet into the persistent state, so it costs O(log n) for each maplet rather than a copy of
 * the mapping. A domain element that is already mapped keeps its place in the order; a new one goes at the end.
 */
infix operator fun <D, R, M : Mapping<D, R>> M.times(t: Tuple2<D, R>) = transformMapping {
    it.baseMap.toKMapState().put(t._1, t._2)
}

infix operator fun <D, R, M : Mapping<D, R>> M.times(r: Relation<D, R>) = transformMapping {
    if (!is_Mapping(r)) {
        throw PreconditionFailure("Argument to mapping override must be mapping")
    }
    it.baseMap.toKMapState().mutate { m -> r.forEach { (d, v) -> m[d] = v } }
}

fun <D, R> dmerge(mappings: Set<Mapping<D, R>>) = as_Mapping(mappings.flatten())

/*
 * The composition of two mappings, as VDM's m1 comp m2: each element d of the domain of m maps to this[m[d]].
 *
 * Every value of m must be in the domain of this mapping.
 */
infix fun <A, B, C> Mapping<B, C>.comp(m: Mapping<A, B>): Mapping<A, C> =
    if (!(m.rng subset dom)) {
        throw PreconditionFailure("Cannot compose: ${m.rng - dom} not in the domain of the outer mapping")
    } else {
        as_Mapping(m.map { (a, b) -> mk_(a, this[b]) })
    }

/*
 * A mapping composed with itself n times, as VDM's m ** n. m ** 0 maps each element of the domain to itself and
 * m ** 1 is m.
 *
 * Beyond that the mapping is applied to its own values, so every value must also be in the domain.
 */
fun <T> Mapping<T, T>.iterate(n: nat): Mapping<T, T> =
    if (n > 1uL && !(rng subset dom)) {
        throw PreconditionFailure("Cannot iterate: ${rng - dom} not in the domain of the mapping")
    } else {
        (1uL..n).fold(mapping(dom) { mk_(it, it) }) { m, _ -> this comp m }
    }

// TODO - generate for consistency

