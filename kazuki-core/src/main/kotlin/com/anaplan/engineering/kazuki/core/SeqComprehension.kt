package com.anaplan.engineering.kazuki.core


// TODO -- generate this file -- all of the below to suitable size!

fun <I, O> seq(
    provider: Iterable<I>,
    selector: (I) -> O
) = seq(provider, { true }, selector)

fun <I, O> seq(
    provider: Iterable<I>,
    filter: (I) -> Boolean,
    selector: (I) -> O
) = as_Seq(inBindingOrder(provider, provider.filter(filter)).map(selector))

fun <I, O> seq1(
    provider: Iterable<I>,
    selector: (I) -> O
) = seq1(provider, { true }, selector)

fun <I, O> seq1(
    provider: Iterable<I>,
    filter: (I) -> Boolean,
    selector: (I) -> O
) = as_Seq1(inBindingOrder(provider, provider.filter(filter)).map(selector))

/*
 * The order in which a sequence comprehension takes the elements selected from provider. As in VDM, those of a set are
 * taken in ascending order, as set.sorted() gives them, and those of anything else in the order it gives them.
 *
 * Whether the elements can be ordered is decided by the elements, not by the static type of provider, so the result does
 * not depend on how the set is declared. Where they cannot, as for records, VDM does not define the comprehension and the
 * order is that of the set.
 */
private fun <I> inBindingOrder(provider: Iterable<I>, selected: List<I>): List<I> =
    if (provider is Set<*> && selected.all { it is Comparable<*> }) {
        try {
            @Suppress("UNCHECKED_CAST")
            selected.sortedWith { a, b -> (a as Comparable<I>).compareTo(b) }
        } catch (_: ClassCastException) {
            // each element can be compared with its own type, but not with the others, as in {1, "a"}
            selected
        }
    } else {
        selected
    }

