package com.anaplan.engineering.kazuki.core.internal

/*
 * The invariant functions of a generated type, in the order they are checked: those of its super modules first, each
 * in declaration order, then its own.
 *
 * A later clause may assume that the earlier ones hold. A module compiled into a class file no longer gives its
 * functions in declaration order, so a module that extends it reads the order from here, as it reads the order of
 * fields from _Record.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class _Invariants(
    vararg val clauses: String
)
