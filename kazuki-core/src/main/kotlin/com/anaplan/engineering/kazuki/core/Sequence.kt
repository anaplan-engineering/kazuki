package com.anaplan.engineering.kazuki.core

import com.anaplan.engineering.kazuki.core.internal.__KSequence
import com.anaplan.engineering.kazuki.core.internal.__KSequence1
import com.anaplan.engineering.kazuki.core.internal.transformSequence
import java.util.Collections
import kotlin.collections.count as kotlinCount
import kotlin.collections.filter as kotlinFilter

// TODO should sequence inherit from relation rather than list?
interface Sequence<out T> : Collection<T> {

    val len: nat

    val elems: Set<T>

    val inds: Set<nat1>

    val tuples: Sequence<Tuple2<nat1, @UnsafeVariance T>>

    operator fun get(index: nat): T

    fun indexOf(element: @UnsafeVariance T): nat1

    fun lastIndexOf(element: @UnsafeVariance T): nat1

}

interface Sequence1<out T> : Sequence<T> {

    override val len: nat1

    override val elems: Set1<@UnsafeVariance T>

    override val inds: Set1<nat1>

//    override val tuples: Sequence1<Tuple2<nat1, @UnsafeVariance T>>

    override operator fun get(index: nat1): T

    @Invariant
    fun atLeastOneElement() = len > 0u

}

fun Sequence<*>.pretty() = this.prettyOrDefault()

fun <T> mk_Seq(vararg elems: T): Sequence<T> = __KSequence(elems.toList())

fun <T> as_Seq(elems: Iterable<T>): Sequence<T> = __KSequence(toElementList(elems))

private fun <T> toElementList(elems: Iterable<T>) =
    ArrayList<T>(elems.kotlinCount()).apply { addAll(elems) }

fun <T> as_Seq(elems: Array<T>): Sequence<T> = __KSequence(elems.toList())

fun <T> mk_Seq1(vararg elems: T): Sequence1<T> =
    if (elems.isEmpty()) {
        throw PreconditionFailure("Cannot construct empty seq1")
    } else {
        __KSequence1(elems.toList())
    }

fun <T> as_Seq1(elems: Iterable<T>): Sequence1<T> {
    val list = toElementList(elems)
    return if (list.isEmpty()) {
        throw PreconditionFailure("Cannot convert empty collection to seq1")
    } else {
        __KSequence1(list)
    }
}

fun <T> as_Seq1(elems: Array<T>): Sequence1<T> =
    if (elems.isEmpty()) {
        throw PreconditionFailure("Cannot convert empty array to seq1")
    } else {
        __KSequence1(elems.toList())
    }

// TODO -- should we use different names?
fun <T, S : Sequence<T>> S.drop(n: nat) =
    if (this is Sequence1<*> && n >= len) {
        throw PreconditionFailure("Cannot drop all elements from seq1")
    } else {
        transformSequence { it.elements.drop(n.safeToInt()) }
    }

fun <T, S : Sequence<T>> S.take(n: nat) =
    if (this is Sequence1<*> && n < 1u) {
        throw PreconditionFailure("Cannot take 0 or fewer elements from seq1")
    } else {
        transformSequence { it.elements.take(n.safeToInt()) }
    }

fun <T, S : Sequence<T>> S.reverse() = transformSequence { it.elements.reversed() }

/*
 * The subsequence from index i to index j, inclusive, as VDM's s(i, ..., j).
 *
 * As in VDM, an i below 1 is read as 1 and a j beyond len is read as len, and the subsequence is empty when j is
 * below i.
 */
fun <T, S : Sequence<T>> S.subsequence(i: integer, j: integer) = transformSequence {
    it.elements.filterIndexed { k, _ -> (k + 1).toLong() in i..j }
}

/*
 * The sequence modification s * m, which VDM writes s ++ m, named times so that it is the * operator, as the override of
 * a mapping is. The element at each index in the domain of m is replaced by
 * the value m maps it to. Every index in m must be an index of the sequence.
 */
infix operator fun <T, S : Sequence<T>> S.times(m: Mapping<nat1, T>) =
    if (!(m.dom subset inds)) {
        throw PreconditionFailure("Cannot modify indices ${m.dom - inds} which are not in the sequence")
    } else {
        transformSequence { it.elements.mapIndexed { k, e -> (k + 1).toNat1().let { i -> if (i in m.dom) m[i] else e } } }
    }

fun <T, S : Sequence<T>> S.insert(t: T, i: nat1) =
    if (i < 1u || i > len + 1u) {
        throw PreconditionFailure("Index $i is out of bounds")
    } else {
        transformSequence { it.elements.toMutableList().apply { add((i - 1u).safeToInt(), t) } }
    }

fun <T, S : Sequence<T>> S.insert(s: S, i: nat1) =
    if (i < 1u || i > len + 1u) {
        throw PreconditionFailure("Index $i is out of bounds")
    } else {
        transformSequence { it.elements.toMutableList().apply { addAll((i - 1u).safeToInt(), s) } }
    }

fun <T, S : Sequence<T>> S.filter(fn: (T) -> Boolean) = transformSequence { it.elements.kotlinFilter(fn) }

inline fun <reified T : Any> Sequence<*>.filterIs_(): Sequence<T> =
    as_Seq(this.filterNotNull().kotlinFilter { is_<T>(it) }.map { as_<T>(it) })

inline fun <reified T : Any> Sequence<Any>.as_SeqOf(): Sequence<T> {
    pre { forall(this) { is_<T>(it) } }
    return as_Seq(this.map { as_<T>(it) })
}

inline fun <reified T : Any> Sequence1<Any>.as_Seq1Of(): Sequence1<T> {
    pre { forall(this) { is_<T>(it) } }
    return as_Seq1(this.map { as_<T>(it) })
}

fun <T, S : Sequence<T>> S.transform(fn: (T) -> T) = transformSequence { it.elements.map(fn) }

fun <T> Sequence<T>.filter(retainType: Boolean, fn: (T) -> Boolean) =
    if (retainType) {
        this.filter(fn)
    } else {
        as_Seq(this.kotlinFilter(fn))
    }

fun <T, S : Sequence<T>> S.replace(from: T, to: T) = transformSequence {
    it.elements.map { if (it == from) to else it }
}

/*
 * indexOf and subseq compare elements rather than using drop and take, which keep the type of the sequence: whether one
 * sequence is contained in another does not depend on whether the parts of the other satisfy its invariant.
 */
fun <T> Sequence<T>.indexOf(s: Sequence<T>): nat1 {
    val offset = offsetOf(s)
    if (offset < 0) {
        throw PreconditionFailure("Sequence $s is not contained in $this")
    }
    return (offset + 1).toNat1()
}

infix fun <T> Sequence<T>.subseq(other: Sequence<T>) = other.offsetOf(this) >= 0

private fun <T> Sequence<T>.offsetOf(s: Sequence<T>) = Collections.indexOfSubList(toList(), s.toList())

infix fun <T, S : Sequence<T>> S.domRestrictTo(s: Set<nat1>) = transformSequence {
    it.elements.filterIndexed { i, _ -> (i + 1).toNat1() in s }
}

infix fun <T, S : Sequence<T>> S.drt(s: Set<nat1>) = domRestrictTo(s)

infix fun <T, S : Sequence<T>> S.rngRestrictTo(s: Set<T>) = transformSequence {
    it.elements.kotlinFilter { e -> e in s }
}

infix fun <T, S : Sequence<T>> S.rrt(s: Set<T>) = rngRestrictTo(s)

infix fun <T, S : Sequence<T>> S.cat(s: Sequence<T>) = transformSequence { it.elements + s }

infix fun <T, S : Sequence<T>> S.domSubtract(s: Set<nat1>) = transformSequence {
    it.elements.filterIndexed { i, _ -> (i + 1).toNat1() !in s }
}

infix fun <T, S : Sequence<T>> S.dsub(s: Set<nat1>) = domSubtract(s)

infix fun <T, S : Sequence<T>> S.rngSubtract(s: Set<T>) = transformSequence {
    it.elements.kotlinFilter { e -> e !in s }
}

infix fun <T, S : Sequence<T>> S.rsub(s: Set<T>) = rngSubtract(s)


infix operator fun <T, S : Sequence<T>> S.plus(s: Sequence<T>) = transformSequence { it.elements + s }

infix operator fun <T, S : Sequence<T>> S.plus(t: T) = transformSequence { it.elements + t }

infix operator fun <T, S : Sequence<T>> S.minus(s: Sequence<T>) = transformSequence { it.elements - s }

infix operator fun <T, S : Sequence<T>> S.minus(t: T) = transformSequence { it.elements - t }

fun <T> Sequence<T>.first(): T {
    if (isEmpty()) {
        throw PreconditionFailure("Sequence is empty")
    }
    return this[1u]
}

fun <T> Sequence<T>.firstOr(onEmpty: T) = if (isEmpty()) onEmpty else this[1u]

fun <T> Sequence<T>.single(): T {
    if (len != 1uL) {
        throw PreconditionFailure("Cannot get single item for sequence with length $len")
    }
    return this[1u]
}

fun <T> Sequence<T>.last(): T {
    if (isEmpty()) {
        throw PreconditionFailure("Sequence is empty")
    }
    return this[len]
}

fun <T> Sequence<T>.lastOrNull(): T? {
    if (isEmpty()) {
        return null
    }
    return this[len]
}

fun <T> Sequence1<T>.fold1(fn: (T, T) -> T): T = reduce(fn)

fun <T> Sequence<T>.head() = first()

fun <T> Sequence<T>.count(predicate: (T) -> Boolean): nat = kotlinCount(predicate).toNat()

fun <T> Sequence<T>.count(): nat = kotlinCount().toNat()

/*
 * The tail of a sequence keeps its type, except that the tail of a Sequence1 with one element is the empty sequence. That
 * holds whether or not the sequence is statically known to be a Sequence1.
 */
fun <T> Sequence<T>.tail(): Sequence<T> = if (this is Sequence1<*> && len == 1uL) mk_Seq() else drop(1uL)

fun <T> Sequence1<T>.tail(): Sequence<T> = (this as Sequence<T>).tail()

/*
 * The distributed concatenation of a sequence of sequences, as VDM's conc. Unlike dcat of a Sequence1, it allows
 * an empty sequence of sequences, whose concatenation is the empty sequence.
 */
fun <T> conc(seqs: Sequence<Sequence<T>>): Sequence<T> = as_Seq(seqs.flatten())

fun <T, S : Sequence<T>> dcat(seqs: Sequence1<S>) =
    if (seqs.size == 1) {
        seqs.first()
    } else {
        seqs.first().transformSequence { init ->
            seqs.toList().drop(1).fold(init.elements) { acc, seq -> acc + seq }
        }
    }

