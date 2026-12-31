package com.anaplan.engineering.kazuki.core.test

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.test.OrderedInvariantsExtension_Module.conditionalTransform
import com.anaplan.engineering.kazuki.core.test.OrderedInvariantsExtension_Module.mk_OrderedInvariantsExtension
import com.anaplan.engineering.kazuki.core.test.OrderedInvariantsLocalExtension_Module.mk_OrderedInvariantsLocalExtension
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals

/*
 * OrderedInvariantsBase is in the main source set, so this module sees it as a compiled class file.
 *
 * lastValueLargest assumes the clauses of OrderedInvariantsBase hold, so it must be checked after them.
 */
@Module
interface OrderedInvariantsExtension : OrderedInvariantsBase {
    @Invariant
    fun lastValueLargest(): Boolean = InvariantOrder.recording(::lastValueLargest.name) { values.last() == values.max() }
}

// As OrderedInvariantsBase, but in this source set, so it is not read from a class file.
@Module
interface OrderedInvariantsLocalBase {
    val values: Sequence<Int>

    @Invariant
    fun valuesNotEmpty(): Boolean = InvariantOrder.recording(::valuesNotEmpty.name) { values.isNotEmpty() }

    @Invariant
    fun firstValuePositive(): Boolean = InvariantOrder.recording(::firstValuePositive.name) { values.first() > 0 }
}

@Module
interface OrderedInvariantsLocalExtension : OrderedInvariantsLocalBase {
    @Invariant
    fun lastValueLargest(): Boolean = InvariantOrder.recording(::lastValueLargest.name) { values.last() == values.max() }
}

class TestInvariantOrder {

    private val declarationOrder = listOf("valuesNotEmpty", "firstValuePositive", "lastValueLargest")

    @Before
    fun reset() = InvariantOrder.evaluated.clear()

    @Test
    fun inheritedFromCompiledModuleCheckedFirstInDeclarationOrder() {
        mk_OrderedInvariantsExtension(mk_Seq(1, 2, 3))
        assertEquals(declarationOrder, InvariantOrder.evaluated)
    }

    @Test
    fun inheritedFromSourceModuleCheckedFirstInDeclarationOrder() {
        mk_OrderedInvariantsLocalExtension(mk_Seq(1, 2, 3))
        assertEquals(declarationOrder, InvariantOrder.evaluated)
    }

    /*
     * conditionalTransform stops at the first clause that fails. With an empty sequence that is valuesNotEmpty, so
     * firstValuePositive and lastValueLargest, which would fail on first() and last(), are never evaluated.
     */
    @Test
    fun laterClausesCanAssumeEarlierOnesHold() {
        val original = mk_OrderedInvariantsExtension(mk_Seq(1, 2, 3))
        InvariantOrder.evaluated.clear()
        val result = original.conditionalTransform(values = mk_Seq(), onSuccess = { "valid" }, onFailure = { "invalid" })
        assertEquals("invalid", result)
        assertEquals(listOf("valuesNotEmpty"), InvariantOrder.evaluated)
    }
}
