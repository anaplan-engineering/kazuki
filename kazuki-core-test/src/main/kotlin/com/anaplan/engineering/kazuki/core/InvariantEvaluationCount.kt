package com.anaplan.engineering.kazuki.core

/**
 * Counts how often each invariant clause of [Counted] is evaluated, so tests can check that constructing or
 * transforming a record checks each clause once.
 */
object InvariantEvaluations {
    private val counts = mutableMapOf<String, Int>()

    fun count(clauseName: String) = counts[clauseName] ?: 0

    fun reset() = counts.clear()

    fun counting(clauseName: String, clause: () -> Boolean): Boolean {
        counts[clauseName] = count(clauseName) + 1
        return clause()
    }
}

/*
 * kind is fixed, so construct also checks that a candidate keeps this record's kind.
 */
@Module
interface Counted {
    val value: integer
    val label: String
    val kind: String get() = "counted"

    @Invariant
    fun valueNonNegative(): Boolean = InvariantEvaluations.counting(::valueNonNegative.name) { value >= 0 }

    @Invariant
    fun labelNotBlank(): Boolean = InvariantEvaluations.counting(::labelNotBlank.name) { label.isNotBlank() }
}
