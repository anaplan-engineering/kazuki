package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import kotlin.test.assertEquals
import kotlin.test.fail

/*
 * The semantic tests take every value of a small universe, and compare each operator with its mathematical definition
 * worked out on plain Kotlin lists and maps.
 *
 * Models are lists and maps rather than sets, because Kazuki's operators on Set would otherwise be chosen for them.
 */

/** Every sublist of [elems], so every subset when they are distinct. */
fun <T> subsetsOf(elems: List<T>): List<List<T>> =
    elems.fold(listOf(emptyList())) { found, e -> found.flatMap { listOf(it, it + listOf(e)) } }

/** Every list over [alphabet] with at most [maxLength] elements. */
fun <T> listsOver(alphabet: List<T>, maxLength: Int): List<List<T>> =
    (1..maxLength).fold(listOf(listOf(emptyList<T>()))) { byLength, _ ->
        byLength + listOf(byLength.last().flatMap { l -> alphabet.map { l + listOf(it) } })
    }.flatten()

/** Every partial function from [domain] to [range]. */
fun <D, R> partialFunctions(domain: List<D>, range: List<R>): List<Map<D, R>> =
    domain.fold(listOf(emptyMap())) { found, d -> found.flatMap { m -> listOf(m) + range.map { r -> m + (d to r) } } }

fun <D, R> Map<D, R>.maplets(): List<Tuple2<D, R>> = map { (d, r) -> mk_(d, r) }

/** Compares contents by JDK collections, so that the check does not rely on Kazuki's own equality. */
fun <T> assertElements(expected: Collection<T>, actual: Collection<T>, message: String? = null) {
    assertEquals(HashSet(expected), HashSet(actual.toList()), message)
    assertEquals(HashSet(expected).size, actual.size, message)
}

/** The value has no meaning: VDM leaves it undefined, or it is not in the type. */
fun isRefused(message: String? = null, fn: () -> Any?) {
    val result = try {
        fn()
    } catch (_: PreconditionFailure) {
        return
    } catch (_: InvariantFailure) {
        return
    }
    fail("${message ?: ""} expected to be refused, but gave $result")
}
