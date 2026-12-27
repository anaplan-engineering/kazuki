package com.anaplan.engineering.kazuki.core

/**
 * Records the order in which invariant clauses are evaluated, so tests can check that inherited clauses are checked
 * before the clauses that rely on them.
 */
object InvariantOrder {
    val evaluated = mutableListOf<String>()

    fun recording(clauseName: String, clause: () -> Boolean): Boolean {
        evaluated.add(clauseName)
        return clause()
    }
}

/*
 * firstValuePositive assumes that valuesNotEmpty holds: on an empty sequence, first() fails.
 *
 * The names sort in the opposite order to their declarations. A module that extends this one, compiled separately,
 * would see them in that sorted order if it did not read the order recorded when this module was generated.
 */
@Module
interface OrderedInvariantsBase {
    val values: Sequence<Int>

    @Invariant
    fun valuesNotEmpty(): Boolean = InvariantOrder.recording(::valuesNotEmpty.name) { values.isNotEmpty() }

    @Invariant
    fun firstValuePositive(): Boolean = InvariantOrder.recording(::firstValuePositive.name) { values.first() > 0 }
}
