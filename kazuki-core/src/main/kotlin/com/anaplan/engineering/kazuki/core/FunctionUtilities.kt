package com.anaplan.engineering.kazuki.core

fun <I> identity() = function(command = { i: I -> i })

fun <I> alwaysTrue() = function(command = { _: I -> true })
/*
 * The composition of two functions, as VDM's f comp g: the function that applies g and then this function.
 */
infix fun <A, B, C> ((B) -> C).comp(g: (A) -> B): (A) -> C = { a -> this(g(a)) }

/*
 * A function applied n times, as VDM's f ** n. f ** 0 is the identity.
 */
fun <T> ((T) -> T).iterate(n: nat): (T) -> T = { t -> (1uL..n).fold(t) { acc, _ -> this(acc) } }
