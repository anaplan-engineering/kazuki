package com.anaplan.engineering.kazuki.core.internal

import com.anaplan.engineering.kazuki.core.Invariant
import org.slf4j.LoggerFactory


data class _InvariantClause(
    val moduleName: String,
    val clauseName: String,
    private val clauseFn: () -> Boolean
) {
    val holds: Boolean by lazy {
        val result = clauseFn()
        if (!result) {
            Log.debug("Invariant clause {}.{} does not hold", moduleName, clauseName)
        }
        result
    }
}

/*
 * The clauses that do not hold, in the order they are checked.
 *
 * A clause may assume that the clauses before it hold. So once one has failed, a later clause may not be defined for the
 * value: if it throws, it is left out, and the failures already found are reported. If every clause before it holds then
 * its exception is a fault in the clause itself, and is thrown.
 */
fun failedClauses(clauses: List<_InvariantClause>): List<_InvariantClause> {
    val failed = mutableListOf<_InvariantClause>()
    clauses.forEach { clause ->
        val holds = try {
            clause.holds
        } catch (e: Exception) {
            if (failed.isEmpty()) throw e
            true
        }
        if (!holds) failed.add(clause)
    }
    return failed
}

private val Log = LoggerFactory.getLogger(Invariant::class.java)
