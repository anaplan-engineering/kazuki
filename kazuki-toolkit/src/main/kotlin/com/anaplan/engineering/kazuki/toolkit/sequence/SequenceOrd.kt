package com.anaplan.engineering.kazuki.toolkit.sequence

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.toolkit.Ord

object SequenceOrd {

    fun <T : Comparable<T>> natural() = Natural<T>()

    fun <T> byFunction(ordFn: (T, T) -> Ord) = ByFunction(ordFn)

    class Natural<T : Comparable<T>> {
        val ascending = function(
            command = { s: Sequence<T> -> forall(1uL..<s.len) { i -> s[i] <= s[i + 1uL] } },
            post = { s, result -> result iff descending(s.reverse()) }
        )

        val descending = function(
            command = { s: Sequence<T> -> forall(1uL..<s.len) { i -> s[i] >= s[i + 1uL] } }
            // can't use ascending in post without loop
        )

        // TODO requires construct capability
        val insert: (T, Sequence<T>) -> Sequence<T> by lazy {
            function(
                command = { t, s ->
                    when {
                        s.isEmpty() -> mk_Seq(t)
                        else -> {
                            val u = s.first()
                            if (t <= u) mk_Seq(t) cat s else mk_Seq(u) cat insert(t, s.tail())
                        }
                    }
                },
                pre = { _, s -> ascending(s) },
                post = { t, s, result ->
                    ascending(result) && SequenceFunctions<T>().permutation(mk_Seq(t) cat s, result)
                },
                measure = { _, s -> s.len }
            )
        }

        /*
         * sort orders with Kotlin's stable sort and checks its post-condition once, on the result.
         *
         * Building the result as insert(s.head(), sort(s.tail())) checked insert's pre- and post-conditions at every
         * level of the recursion: ascending is linear and permutation is quadratic, so one sort cost about n^4.
         *
         * Both orders are stable, so elements that compare equal keep their order in s, as they did with insert.
         */
        val sort: (Sequence<T>) -> Sequence<T> = function(
            command = { s: Sequence<T> -> as_Seq(s.sorted()) },
            post = { s, result -> result.len == s.len && s.elems == result.elems && ascending(result) }
        )
    }

    private val LTE = mk_Set(Ord.LT, Ord.EQ)

    class ByFunction<T>(
        private val ordFn: (T, T) -> Ord
    ) {
        val ascending = function(
            command = { s: Sequence<T> -> forall(1uL..<s.len) { i -> ordFn(s[i], s[i + 1uL]) in LTE } },
            post = { s, result -> result iff descending(s.reverse()) }
        )

        val descending = function(
            command = { s: Sequence<T> -> forall(1uL..<s.len) { i -> ordFn(s[i + 1uL], s[i]) in LTE } }
            // can't use ascending in post without loop
        )

        // TODO requires construct capability
        val insert: (T, Sequence<T>) -> Sequence<T> by lazy {
            function(
                command = { t, s ->
                    when {
                        s.isEmpty() -> mk_Seq(t)
                        else -> {
                            val u = s.first()
                            if (ordFn(t, u) in LTE) mk_Seq(t) cat s else mk_Seq(u) cat insert(t, s.tail())
                        }
                    }
                },
                pre = { _, s -> ascending(s) },
                post = { t, s, result ->
                    ascending(result) && SequenceFunctions<T>().permutation(mk_Seq(t) cat s, result)
                },
                measure = { _, s -> s.len }
            )
        }

        // As Natural.sort: a stable sort by ordFn, with the post-condition checked once on the result.
        val sort: (Sequence<T>) -> Sequence<T> = function(
            command = { s: Sequence<T> -> as_Seq(s.sortedWith(comparator)) },
            post = { s, result -> result.len == s.len && s.elems == result.elems && ascending(result) }
        )

        private val comparator
            get() = Comparator<T> { l, r ->
                when (ordFn(l, r)) {
                    Ord.LT -> -1
                    Ord.EQ -> 0
                    Ord.GT -> 1
                }
            }
    }
}



