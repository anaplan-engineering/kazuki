package com.anaplan.engineering.kazuki.core.test.transform

import com.anaplan.engineering.kazuki.core.Counted
import com.anaplan.engineering.kazuki.core.Counted_Module.conditionalTransform
import com.anaplan.engineering.kazuki.core.Counted_Module.mk_Counted
import com.anaplan.engineering.kazuki.core.Counted_Module.transform
import com.anaplan.engineering.kazuki.core.InvariantEvaluations
import com.anaplan.engineering.kazuki.core.test.causesPreconditionFailure
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/*
 * Each clause of a record's invariant is checked once when a record is made or transformed. A candidate that passes is
 * the record returned: it is not built again with the invariant enforced, which would check every clause again.
 */
class TestInvariantEvaluationCount {

    private val clauses = listOf(Counted::valueNonNegative.name, Counted::labelNotBlank.name)

    private val original by lazy { mk_Counted(1L, "one") }

    @BeforeTest
    fun createOriginal() {
        original
        InvariantEvaluations.reset()
    }

    private fun assertEachClauseCheckedOnce() =
        clauses.forEach { assertEquals(1, InvariantEvaluations.count(it), "evaluations of $it") }

    @Test
    fun mkChecksEachClauseOnce() {
        mk_Counted(2L, "two")
        assertEachClauseCheckedOnce()
    }

    @Test
    fun transformChecksEachClauseOnce() {
        val transformed = original.transform(value = 2L)
        assertEachClauseCheckedOnce()
        assertEquals(mk_Counted(2L, "one"), transformed)
    }

    @Test
    fun failedTransformChecksEachClauseOnce() {
        causesPreconditionFailure { original.transform(value = -1L) }
        assertEachClauseCheckedOnce()
    }

    @Test
    fun conditionalTransformChecksEachClauseOnce() {
        val transformed = original.conditionalTransform(value = 2L, onSuccess = { it }, onFailure = { it })
        assertEachClauseCheckedOnce()
        assertEquals(mk_Counted(2L, "one"), transformed)
    }

    /*
     * The check of a failing candidate stops at the first clause that fails, so a later clause may not be checked at
     * all.
     */
    @Test
    fun failedConditionalTransformChecksEachClauseAtMostOnce() {
        val result = original.conditionalTransform(value = -1L, onSuccess = { it }, onFailure = { it })
        assertSame(original, result)
        assertEquals(1, InvariantEvaluations.count(Counted::valueNonNegative.name))
        assertTrue(InvariantEvaluations.count(Counted::labelNotBlank.name) <= 1)
    }

    /*
     * The record returned by a transform is the candidate that was checked. It must still behave as an enforced
     * record: transforming it again checks the invariant and refuses a change that breaks it.
     */
    @Test
    fun transformedRecordStillEnforcesTheInvariant() {
        val transformed = original.transform(value = 2L)
        assertEquals("counted", transformed.kind)
        causesPreconditionFailure { transformed.transform(label = " ") }
        assertEquals(mk_Counted(3L, "one"), transformed.transform(value = 3L))
    }
}
