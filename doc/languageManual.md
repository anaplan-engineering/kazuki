# Kazuki language manual

Kazuki is a specification language embedded in Kotlin, modelled on VDM-SL. This manual follows the structure of the
[VDM-10 Language Manual](https://lausdahl.github.io/overturetool.github.io/files/VDM10_lang_man.pdf) and, for each
VDM-SL concept, gives the Kazuki equivalent, or says that there is none.

Kazuki has no stateful aspects. There is no state definition, no operations and no statements. A specification is made
of types, values and functions. 

## Commands vs conditions

An author should note the difference between the language of conditions and the language of commands (see [The language of commands](#the-language-of-commands)). The language of conditions is used for specification and the language of commands is used for animation.

Animation is running a specification on particular values, to see that it behaves as intended. Its preconditions,
postconditions and invariants are checked as it runs. It tests the specification on those values, and does not prove it.

A command is not a VDM statement. It is an expression that gives the result of a function, and changes no state.

The language of commands is a superset of the language of conditions and includes constructs like `transform` and `conditionalTransform` which should be reserved for commands.
That is a convention: `transform` on a record is VDM's `mu`, an expression that makes a new value and leaves the original
as it was.

Furthermore, one might choose to use 'native' Kotlin in the language of commands, but this should be avoided in conditions.

## Basic data types

### Booleans

`bool` is a type alias of Kotlin's `Boolean`.

| VDM-SL    | Kazuki                     | Name          | Notes                                                       |
|-----------|----------------------------|---------------|-------------------------------------------------------------|
| `not b`   | `!b`                       | Negation      |                                                             |
| `a and b` | `a && b`, `a and { b }`    | Conjunction   | Both forms skip `b` when `a` is false, as VDM does.         |
| `a or b`  | `a \|\| b`, `a or { b }`   | Disjunction   | Both forms skip `b` when `a` is true, as VDM does.          |
| `a => b`  | `a implies b`              | Implication   | `b` is always evaluated.                                    |
| `a => b`  | `a implies { b }`          | Implication   | `b` is evaluated only when `a` is true, as VDM does.        |
| `a <=> b` | `a iff b`                  | Biimplication (equivalence) |                                               |
| `a = b`   | `a == b`                   | Equality      |                                                             |
| `a <> b`  | `a != b`                   | Inequality    |                                                             |

Infix `and` and `or` without braces differ from VDM: see [Appendix: unresolved differences from VDM](#appendix-unresolved-differences-from-vdm).

### Numeric types

| VDM-SL | Kazuki    | Kotlin type | Notes                                                       |
|--------|-----------|-------------|-------------------------------------------------------------|
| `nat1` | `nat1`    | `ULong`     | Same type as `nat`; see the appendix.                       |
| `nat`  | `nat`     | `ULong`     |                                                             |
| `int`  | `integer` | `Long`      |                                                             |
| `rat`  | -         | -           | Not supported. Use `Double`.                                |
| `real` | -         | `Double`    | Kotlin's `Double`, with its rounding.                       |

Literals of `nat` and `nat1` take the unsigned suffix: `5u`, `5uL`.

An invariant can be put on `Double`, as on `nat` and `integer`, with `@PrimitiveInvariant` (see
[Invariants](#invariants)).

There are no implicit conversions between the numeric types. Convert explicitly with `toNat()`, `toNat1()` and
`toInteger()`. Each has a precondition that the value is in range.

`nat1` and subtraction on `nat` differ from VDM: see [Appendix: unresolved differences from VDM](#appendix-unresolved-differences-from-vdm).

| VDM-SL              | Kazuki                          | Name             |
|---------------------|---------------------------------|------------------|
| `-x`                | `-x`                            | Unary minus      |
| `abs x`             | `abs(x)` (`kotlin.math`)        | Absolute value   |
| `floor x`           | `floor(x)` (`kotlin.math`)      | Floor            |
| `x + y`             | `x + y`                         | Sum              |
| `x - y`             | `x - y`                         | Difference       |
| `x * y`             | `x * y`                         | Product          |
| `x / y`             | `x / y` on `Double`             | Division         |
| `x div y`           | `x / y` on `integer` or `nat`   | Integer division |
| `x rem y`           | `x % y`                         | Remainder        |
| `x mod y`           | `x.mod(y)`                      | Modulus          |
| `x ** y`            | `x.pow(y)` on `Double` (`kotlin.math`) | Power     |
| `x < y` etc.        | `x < y`, `x > y`, `x <= y`, `x >= y` | Comparison  |
| `x = y`, `x <> y`   | `x == y`, `x != y`              | Equality         |

Kotlin's integer division truncates towards zero and `%` takes the sign of the dividend, so they match VDM's `div` and
`rem`. `mod` takes the sign of the divisor, as VDM's `mod` does: `-14 % 3` is `-2` and `(-14).mod(3)` is `1`.

VDM leaves division by zero undefined. On `integer` and `nat` it throws Kotlin's `ArithmeticException`, not a
`PreconditionFailure`. On `Double` it is not refused: the result is an infinity or `NaN`.

### Characters

`char` is Kotlin's `Char`, with `==` and `!=`.

VDM's `seq of char` can be `Sequence<Char>`. Kotlin's `String` is often used instead, but it is not a Kazuki sequence
and has none of the sequence operators below.

### Quote types

A quote type, or a union of quote types such as `<Red> | <Amber> | <Green>`, is a Kotlin `enum class`:

```kotlin
enum class Light { Red, Amber, Green }
```

This is narrower than VDM. There each quote is a type of its own, so `<Red>` can belong to several unions and be joined
with any other type, as in `<Red> | bool`. An enum value belongs to its enum alone: `Light.Red` is not equal to the `Red`
of another enum. For a union of a quote with other types, use a sealed interface (see
[Union and optional types](#union-and-optional-types)).

Quote values are compared with `==` and `!=`. `asSet<Light>()` and `asSequence<Light>()` give all the values of an
enum, as a set and as a sequence in declaration order.

### Token type

Not supported.

## Compound types

### Set types

#### Typing

| VDM-SL       | Kazuki       |
|--------------|--------------|
| `set of A`   | `Set<A>`     |
| `set1 of A`  | `Set1<A>`    |

A set type with its own name, and invariants if it needs them:

```kotlin
@Module
interface SetType : Set<E> {

    @Invariant
    fun notTooBig() = card < 10u

}
```

#### Construction

| VDM-SL                            | Kazuki                                     |
|-----------------------------------|--------------------------------------------|
| `{}`                              | `mk_Set()`                                 |
| `{a, b, c}`                       | `mk_Set(a, b, c)`, `mk_Set1(a, b, c)`, `mk_SetType(a, b, c)` |
| `{a, ..., b}`                     | `as_Set(a..b)`                             |
| `{f(x) \| x in set s}`            | `set(s) { f(it) }`                         |
| `{f(x) \| x in set s & P(x)}`     | `set(s, filter = { P(it) }) { f(it) }`     |
| `{f(x, y) \| x in set s, y in set t & P(x, y)}` | `set(s, t, filter = { x, y -> P(x, y) }) { x, y -> f(x, y) }` |

Each binding is a parameter of the lambda, so two bindings in a comprehension cannot have the same name, as they can in
VDM: Kotlin does not compile it. For `x, y in set s`, give `s` twice: `set(s, s) { x, y -> ... }`.

Set comprehension takes up to three bindings. `as_Set`, `as_Set1` and `as_SetType` make a set from any collection or
array. There is no `set1` comprehension; use `as_Set1(set(...))`.

#### Operators

Given set type `S` with elements typed `E`

| VDM-SL              | Kazuki                     | Name                     | Type                       |
|---------------------|----------------------------|--------------------------|----------------------------|
| `e in set s1`       | `e in s1`                  | Membership               | `(E, S) -> bool`           |
| `e not in set s1`   | `e !in s1`                 | Not membership           | `(E, S) -> bool`           |
| `s1 union s2`       | `s1 union s2`, `s1 + s2`   | Union                    | `(S, Set<E>) -> S`         |
| -                   | `s1 + e`                   | Add element              | `(S, E) -> S`              |
| `s1 inter s2`       | `s1 inter s2`              | Intersection             | `(S, Set<E>) -> S`         |
| `s1 \ s2`           | `s1 diff s2`, `s1 - s2`    | Difference               | `(S, Set<E>) -> S`         |
| `s1 \ s2`           | `s1 / s2`                  | Difference, as `Set<E>`  | `(Set<E>, Set<E>) -> Set<E>` |
| -                   | `s1 - e`                   | Remove element           | `(S, E) -> S`              |
| `s1 subset s2`      | `s1 subset s2`             | Subset                   | `(Set<E>, Set<E>) -> bool` |
| `s1 psubset s2`     | `s1 psubset s2`            | Proper subset            | `(Set<E>, Set<E>) -> bool` |
| `s1 = s2`           | `s1 == s2`                 | Equality                 | `(Set<E>, Set<E>) -> bool` |
| `s1 <> s2`          | `s1 != s2`                 | Inequality               | `(Set<E>, Set<E>) -> bool` |
| `card s1`           | `s1.card`                  | Cardinality              | `(S) -> nat`               |
| `dunion ss`         | `dunion(ss)`               | Distributed union        | `(Set<Set<E>>) -> Set<E>`  |
| `dinter ss`         | `dinter(ss)`               | Distributed intersection | `(Set<Set<E>>) -> Set<E>`  |
| `power s1`          | `power(s1)`                | Finite power set         | `(Set<E>) -> Set<Set<E>>`  |
| `iota e in set s1 & true` | `s1.single()`        | Unique choice            | `(S) -> E`                 |
| `iota e in set s1 & fn(e)` | `iota(s1) { fn(it) }` | Unique choice by condition | `(Set<E>, (E) -> bool) -> E` |
| `{e \| e in set s1 & fn(e)}` | `s1.filter(fn)`   | Filter                   | `(S, (E) -> bool) -> S`    |
| `{fn(e) \| e in set s1}` | `s1.transform(fn)`    | Transform                | `(S, (E) -> E) -> S`       |
| -                   | `s1 x s2`                  | Cartesian product        | `(Set<E>, Set<F>) -> Set<Tuple2<E, F>>` |
| -                   | `s1.sorted()`, `s1.sortedWith(comparator)` | Sort     | `(Set<E>) -> Sequence<E>`; `Sequence1<E>` for a `Set1` |

Operators whose result type is `S` keep the type of the left operand, so the result of `s1 union s2` on a `SetType` is
a `SetType`, and its invariants must hold. `dinter` of the empty set is refused, as VDM leaves it undefined.

### Sequence types

#### Typing

| VDM-SL       | Kazuki          |
|--------------|-----------------|
| `seq of A`   | `Sequence<A>`   |
| `seq1 of A`  | `Sequence1<A>`  |

This is Kazuki's `Sequence`, a finite indexed collection. It is not Kotlin's `kotlin.sequences.Sequence`, which is
evaluated lazily and which Kotlin imports by default, so import `com.anaplan.engineering.kazuki.core.*`.

A sequence type with its own name:

```kotlin
@Module
interface SequenceType : Sequence<E> {

    @Invariant
    fun noDuplicates() = len == elems.card

}
```

#### Construction

| VDM-SL                            | Kazuki                                     |
|-----------------------------------|--------------------------------------------|
| `[]`                              | `mk_Seq()`                                 |
| `[a, b, c]`                       | `mk_Seq(a, b, c)`, `mk_Seq1(a, b, c)`, `mk_SequenceType(a, b, c)` |
| `[f(x) \| x in set s]`            | `seq(s) { f(it) }`, `seq1(s) { f(it) }`    |
| `[f(x) \| x in set s & P(x)]`     | `seq(s, filter = { P(it) }) { f(it) }`     |
| `[f(x) \| x in seq l]`            | `seq(l) { f(it) }`                         |

A sequence comprehension over a set takes the elements in ascending order, as VDM does, so `seq(s) { it }` is `s.sorted()`.
VDM allows only sets of ordered values there. Kazuki allows any set, and takes elements that are not `Comparable` with each
other in the order the set gives them. To use another order, bind over `s.sortedWith(comparator)`.

`as_Seq`, `as_Seq1` and `as_SequenceType` make a sequence from any collection or array.

#### Operators

Given sequence type `S` with elements typed `E`. Indices start at 1, as in VDM.

| VDM-SL                 | Kazuki                       | Name                      | Type                        |
|------------------------|------------------------------|---------------------------|-----------------------------|
| `e in set elems l`     | `e in l`                     | Membership                | `(E, S) -> bool`            |
| `e not in set elems l` | `e !in l`                    | Not membership            | `(E, S) -> bool`            |
| `hd l`                 | `l.head()`, `l.first()`      | Head                      | `(S) -> E`                  |
| `tl l`                 | `l.tail()`                   | Tail                      | `(S) -> Sequence<E>`        |
| `len l`                | `l.len`                      | Length                    | `(S) -> nat`                |
| `elems l`              | `l.elems`                    | Elements                  | `(S) -> Set<E>`             |
| `inds l`               | `l.inds`                     | Indices                   | `(S) -> Set<nat1>`          |
| `reverse l`            | `l.reverse()`                | Reverse                   | `(S) -> S`                  |
| `l1 ^ l2`              | `l1 cat l2`, `l1 + l2`       | Concatenation             | `(S, Sequence<E>) -> S`     |
| `conc ll`              | `conc(ll)`                   | Distributed concatenation | `(Sequence<Sequence<E>>) -> Sequence<E>` |
| `l ++ m`               | `l * m`                      | Sequence modification     | `(S, Mapping<nat1, E>) -> S` |
| `l(i)`                 | `l[i]`                       | Sequence application      | `(S, nat1) -> E`            |
| `l(i, ..., j)`         | `l.subsequence(i, j)`        | Subsequence               | `(S, integer, integer) -> S` |
| `l1 = l2`              | `l1 == l2`                   | Equality                  | `(Sequence<E>, Sequence<E>) -> bool` |
| `l1 <> l2`             | `l1 != l2`                   | Inequality                | `(Sequence<E>, Sequence<E>) -> bool` |
| `iota e in seq l & true` | `l.single()`               | Unique choice             | `(S) -> E`                  |
| `[e \| e in seq l & fn(e)]` | `l.filter(fn)`          | Filter                    | `(S, (E) -> bool) -> S`     |
| `[fn(e) \| e in seq l]` | `l.transform(fn)`           | Transform                 | `(S, (E) -> E) -> S`        |

Sequences have further operators with no VDM-SL counterpart: `last()`, `take(n)`, `drop(n)`, `insert(e, i)`,
`replace(from, to)`, `l + e`, `l - e`, `subseq`, `indexOf`, `fold1`, and the domain and range restrictions and
subtractions `drt`, `rrt`, `dsub` and `rsub`, which treat a sequence as a mapping from its indices.

### Map types

#### Typing

| VDM-SL            | Kazuki                     |
|-------------------|----------------------------|
| `map A to B`      | `Mapping<A, B>`            |
| `inmap A to B`    | `InjectiveMapping<A, B>`   |
| -                 | `Mapping1<A, B>`, `InjectiveMapping1<A, B>` (not empty) |

A mapping is also a set of maplets: `Mapping<A, B>` is a `Set<Tuple2<A, B>>`, so the set operators apply to it.

A map type with its own name:

```kotlin
@Module
interface MapType : Mapping<A, B> {

    @Invariant
    fun ...

}
```

#### Construction

| VDM-SL                              | Kazuki                                              |
|-------------------------------------|-----------------------------------------------------|
| `{\|->}`                            | `mk_Mapping()`                                      |
| `{a \|-> b, c \|-> d}`              | `mk_Mapping(mk_(a, b), mk_(c, d))`, and `mk_InjectiveMapping`, `mk_Mapping1`, `mk_MapType` |
| `{f(x) \|-> g(x) \| x in set s}`    | `mapping(s) { mk_(f(it), g(it)) }`                  |
| `{f(x) \|-> g(x) \| x in set s & P(x)}` | `mapping(s, filter = { P(it) }) { mk_(f(it), g(it)) }` |
| `{... \| x in set s, y in set t & P(x, y)}` | `mapping(s, t, filter = { x, y -> P(x, y) }) { x, y -> mk_(...) }` |

A domain element given two different values is refused, as are duplicate values in the range of an injective mapping.
`as_Mapping` and the like make a mapping from any collection of tuples.

#### Operators

Given map type `M` from `D` to `R`

| VDM-SL          | Kazuki                    | Name                       | Type                                   |
|-----------------|---------------------------|----------------------------|----------------------------------------|
| `dom m`         | `m.dom`                   | Domain                     | `(M) -> Set<D>`                        |
| `rng m`         | `m.rng`                   | Range                      | `(M) -> Set<R>`                        |
| `m1 munion m2`  | `m1 munion m2`, `m1 + m2` | Merge                      | `(M, Mapping<D, R>) -> M`              |
| `m1 ++ m2`      | `m1 * m2`                 | Override                   | `(M, Mapping<D, R>) -> M`              |
| -               | `m * mk_(d, r)`           | Override one maplet        | `(M, Tuple2<D, R>) -> M`               |
| `merge ms`      | `dmerge(ms)`              | Distributed merge          | `(Set<Mapping<D, R>>) -> Mapping<D, R>` |
| `s <: m`        | `m drt s`, `m domRestrictTo s` | Domain restrict to    | `(M, Set<D>) -> M`                     |
| `s <-: m`       | `m dsub s`, `m domSubtract s`  | Domain restrict by    | `(M, Set<D>) -> M`                     |
| `m :> s`        | `m rrt s`, `m rngRestrictTo s` | Range restrict to     | `(M, Set<R>) -> M`                     |
| `m :-> s`       | `m rsub s`, `m rngSubtract s`  | Range restrict by     | `(M, Set<R>) -> M`                     |
| `m(d)`          | `m[d]`                    | Map application            | `(M, D) -> R`                          |
| `m1 comp m2`    | `m1 comp m2`              | Map composition            | `(Mapping<B, C>, Mapping<A, B>) -> Mapping<A, C>` |
| `m ** n`        | `m.iterate(n)`            | Map iteration              | `(Mapping<T, T>, nat) -> Mapping<T, T>` |
| `inverse m`     | `m.inverse`               | Map inverse                | `(InjectiveMapping<D, R>) -> Mapping<R, D>` |
| `m1 = m2`       | `m1 == m2`                | Equality                   | `(Mapping<D, R>, Mapping<D, R>) -> bool` |
| `m1 <> m2`      | `m1 != m2`                | Inequality                 | `(Mapping<D, R>, Mapping<D, R>) -> bool` |

The order of the restriction operands differs from VDM: see [Appendix: unresolved differences from VDM](#appendix-unresolved-differences-from-vdm).
Applying a mapping to a value outside its domain, merging mappings that disagree, and composing mappings when the
range of the inner one is not in the domain of the outer one are all refused with a `PreconditionFailure`.

#### Relations

Kazuki also has `Relation<D, R>`, a set of pairs in which a domain element may appear more than once. It has no
VDM-SL counterpart. Relations are made with `mk_Relation`, `as_Relation` and `relation(...)`, and have `dom`, `rng`,
`inverse`, `image`, `closure` and the restrictions and subtractions above.

### Product types

| VDM-SL            | Kazuki                                   |
|-------------------|------------------------------------------|
| `A * B`           | `Tuple2<A, B>`                           |
| `A * B * C`       | `Tuple3<A, B, C>`                        |
| `mk_(a, b)`       | `mk_(a, b)`                              |
| `t.#1`            | `t._1`                                   |
| `t1 = t2`         | `t1 == t2`                               |

Tuples go up to `Tuple20`. A tuple can be taken apart with destructuring: `val (a, b) = t`.

### Composite types (records)

A record type is an interface annotated with `@Module` whose properties are its fields:

```
T :: f1 : A
     f2 : B
```

```kotlin
@Module
interface T {
    val f1: A
    val f2: B
}
```

| VDM-SL                   | Kazuki                          | Name               |
|--------------------------|---------------------------------|--------------------|
| `mk_T(a, b)`             | `mk_T(a, b)`                    | Record constructor |
| `r.f1`                   | `r.f1`                          | Field select       |
| `mu(r, f1 \|-> a)`       | `r.transform(f1 = a)`           | Record modifier    |
| `r1 = r2`                | `r1 == r2`                      | Equality           |
| `is_T(r)`                | `is_<T>(r)`, `is_T(r)`          | Is expression      |

Records are compared field by field. A record type can extend another, taking its fields and invariants. Records can
be generic, and can be taken apart with destructuring: `val (a, b) = r`.

Fields marked `:-` in VDM, which are left out of equality, have no direct counterpart. Use `@ComparableProperty` (see
[Equality and order](#equality-and-order)).

`@Module(makeable = false)` declares a record type with no constructor: its fields and invariants are used only by the
types that extend it.

A `@Module` on an `object` groups several types, each declared inside it, into one module.

### Union and optional types

| VDM-SL       | Kazuki                                                            |
|--------------|-------------------------------------------------------------------|
| `A \| B`     | A common supertype of `A` and `B`, typically a sealed interface    |
| `[A]`        | `A?`                                                              |
| `nil`        | `null`                                                            |

`is_<A>(x)` tests which member of a union a value belongs to, and `as_<A>(x)` narrows it (see
[Is and narrow expressions](#is-and-narrow-expressions)).

### Function types

| VDM-SL          | Kazuki                  |
|-----------------|-------------------------|
| `A -> B`        | `(A) -> B`              |
| `A +> B`        | `(A) -> B`              |
| `A * B -> C`    | `(A, B) -> C`           |
| `A -> B -> C`   | `(A) -> (B) -> C`       |
| `() -> A`       | `() -> A`               |

Kazuki does not distinguish total from partial functions. In VDM the two differ only in that `+>` adds a proof obligation
that the function is total, and Kazuki generates no proof obligations.

| VDM-SL         | Kazuki            | Name                 |
|----------------|-------------------|----------------------|
| `f comp g`     | `f comp g`        | Function composition |
| `f ** n`       | `f.iterate(n)`    | Function iteration   |

## Invariants

An invariant on a record, set, sequence or map type is a function annotated with `@Invariant` in its module. A type
may have several invariants; all of them must hold.

```kotlin
@Module
interface GroupRecord<T> {

    val leader: T
    val members: Set<T>
    val maxCount: nat1

    @Invariant
    fun membersContainsLeader() = leader in members

    @Invariant
    fun membersUnderMaxCount() = members.card < maxCount

}
```

Invariants are checked whenever a value is made: by `mk_T`, `as_T`, `transform` and by every operator that keeps the
type. A value that breaks one is refused with an `InvariantFailure`. A type that extends another inherits its
invariants.

Clauses are checked in the order they are declared, inherited ones first, so a clause may assume that those before it
hold. The failure names each clause that does not hold.

An invariant on a basic type, such as `Small = nat inv n == n < 10`, is a top-level function annotated with
`@PrimitiveInvariant`. It generates a type alias with the given name:

```kotlin
@PrimitiveInvariant(name = "Small", base = nat::class)
fun smallInvariant(n: nat) = n < 10u
```

When such invariants are checked differs from VDM: see [Appendix: unresolved differences from VDM](#appendix-unresolved-differences-from-vdm).

### Equality and order

VDM's `eq` clause is given by a derived property annotated with `@ComparableProperty`. Values of the type are equal
when that property is equal:

```kotlin
@Module
interface CaselessString : Sequence<Char> {

    @ComparableProperty
    val uppercase get() = seq(this) { it.uppercase() }

}
```

The property decides only equality, not order. As it is compared with `==`, the equality it gives is always an equivalence
relation, which VDM leaves the author of an `eq` clause to ensure.

`@ComparableTypeLimit` marks the most general type whose values can be equal to values of its subtypes.

VDM's `ord` clause is not supported. A type can implement Kotlin's `Comparable`, and the toolkit's `Ord` gives `min`,
`max` and `compare` functions.

## Value definitions

A VDM value is a Kotlin `val`, at the top level or in an `object`.

## Function definitions

An explicit function is made with `function`, giving its body as `command` and, optionally, its `pre` and `post`
conditions:

```
f: nat * nat -> nat
f(a, b) == a - b
pre a >= b
post RESULT + b = a
```

```kotlin
val f = function(
    command = { a: nat, b: nat -> a - b },
    pre = { a, b -> a >= b },
    post = { a, b, result -> result + b == a }
)
```

The precondition is checked before the body runs and the postcondition after; a failure is reported as a
`PreconditionFailure` or `PostconditionFailure`. Functions take up to ten parameters.

A plain Kotlin function can state its conditions with `pre { ... }` and `post { ... }` in its body instead.

| VDM-SL           | Kazuki                                                     |
|------------------|------------------------------------------------------------|
| `pre_f(a, b)`    | `f.pre(a, b)`                                              |
| `post_f(a, b, r)`| `f.post(a, b, r)`                                          |
| `measure m`      | `measure = { ... }`, which must return a `nat` that falls on each recursive call |

A recursive function refers to itself through a lazy property, with a measure to check that the recursion ends:

```kotlin
val size: (Set<Int>) -> Int by lazy {
    function(
        command = { t -> if (t.isEmpty()) 0 else 1 + size(t - t.arbitrary()) },
        measure = { t -> t.card }
    )
}
```

Implicit functions, given only by pre and post conditions, are not supported: a function needs a `command`.

### Polymorphic functions

A polymorphic function such as `f[@T]: seq of @T -> @T` uses Kotlin generics. As `function` makes a value, generic
functions are usually declared in a generic class, or as a generic Kotlin `fun`.

Types can be generic too, which they cannot be in VDM-SL: a `@Module` may have type parameters, as `GroupRecord<T>` does
under [Invariants](#invariants).

### Higher order functions

Functions are values and can be passed to and returned from other functions. A function made by `function` can be
partly applied with `close`: `f.close(a)` is the function of the remaining parameters.

### Functions on a type

Functions and derived values that belong to a record, set, sequence or map type are given by a class named in
`@FunctionProvider`. The class takes the value as its constructor parameter:

```kotlin
@Module
interface RecordWithFunctions<T> {

    val members: Sequence<T>

    @FunctionProvider(Functions::class)
    val functions: Functions<T>
}

class Functions<T>(private val record: RecordWithFunctions<T>) {

    val remove = function(
        command = { member: T -> ... },
        pre = { member -> member in record.members }
    )

    val firstMember by property { record.members.first() }

}
```

`property` makes a lazily evaluated value, with optional `pre` and `post` conditions.

## Expressions

### Let expressions

| VDM-SL                              | Kazuki                                             |
|-------------------------------------|----------------------------------------------------|
| `let x = e in body`                 | `val x = e` followed by `body`, or `e.let { x -> body }` |
| `let x in set s be st P(x) in body` | `val x = s.filter { P(it) }.arbitrary()`           |

`arbitrary()` picks an element of a non-empty set. It always picks the same one for the same set.

### Define expressions

Not supported: they read state.

### Conditional expressions

| VDM-SL                                   | Kazuki                                   |
|------------------------------------------|------------------------------------------|
| `if c then a else b`                     | `if (c) a else b`                        |
| `if c1 then a elseif c2 then b else d`   | `if (c1) a else if (c2) b else d`        |
| `cases e: p1 -> a, p2 -> b, others -> d end` | `when (e) { p1 -> a; p2 -> b; else -> d }` |

`when` matches values and types (`is T ->`), not general patterns (see [Patterns](#patterns)).

### Quantified expressions

| VDM-SL                                     | Kazuki                                  |
|--------------------------------------------|-----------------------------------------|
| `forall x in set s & P(x)`                 | `forall(s) { P(it) }`, `∀(s) { ... }`   |
| `forall x in set s, y in set t & P(x, y)`  | `forall(s, t) { x, y -> P(x, y) }`      |
| `exists x in set s & P(x)`                 | `exists(s) { P(it) }`, `∃(s) { ... }`   |
| `exists1 x in set s & P(x)`                | `exists1(s) { P(it) }`, `∃!(s) { ... }` |

Bindings are over sets or sequences. `exists` and `exists1` take one binding.

### The iota expression

`iota x in set s & P(x)` is `iota(s) { P(it) }`. If no element, or more than one, satisfies the condition it fails
with `IotaDoesNotSelectResult`.

### Set, sequence and map expressions

See the construction tables under [Set types](#set-types), [Sequence types](#sequence-types) and
[Map types](#map-types).

### Tuple and record expressions

See [Product types](#product-types) and [Composite types (records)](#composite-types-records).

### Apply expressions

| VDM-SL           | Kazuki        |
|------------------|---------------|
| `f(a)`           | `f(a)`        |
| `l(i)`, `m(d)`   | `l[i]`, `m[d]`|
| `r.f`            | `r.f`         |
| `t.#1`           | `t._1`        |
| `f[nat]`         | Kotlin type arguments, usually inferred |

### Lambda expressions

`lambda x: nat & x + 1` is a Kotlin lambda, `{ x: nat -> x + 1 }`. Wrap it in `function(command = ...)` to give it
conditions.

### Is and narrow expressions

| VDM-SL               | Kazuki             | Notes                                                  |
|----------------------|--------------------|--------------------------------------------------------|
| `is_T(e)`, `is_(e, T)` | `is_<T>(e)`      | For a record type, a tuple of its fields also passes.  |
| `is_nat(e)` etc.     | `e is nat` etc.    | Basic types are tested with Kotlin's `is`.             |
| `narrow_(e, T)`      | `as_<T>(e)`        | Fails with a `PreconditionFailure` if `e` is not a `T`. |

For collections, `s.filterIs_<T>()` keeps the elements that are `T`, and `s.as_SetOf<T>()` and `l.as_SeqOf<T>()`
narrow every element.

### Literals and names

Boolean, numeric, character and string literals are Kotlin's. Unsigned literals (`1u`) give `nat` and `nat1`.
Quote literals are enum values.

### The undefined expression

Not supported as an expression. In a command, `unreachable()` marks a path that cannot be taken.

### The precondition expression

`pre_(f, a, b)` is `f.pre(a, b)`, for a function made by `function`.

## Patterns

| VDM-SL pattern          | Kazuki                                              |
|-------------------------|-----------------------------------------------------|
| Identifier              | A Kotlin name                                       |
| Don't care `-`          | `_`                                                 |
| Match value             | A value in a `when` branch                          |
| Tuple pattern           | Destructuring, `val (a, b) = t`, or `{ (a, b) -> ... }` in a lambda |
| Record pattern          | Destructuring, `val (f1, f2) = r`                   |
| Set, sequence, map, union and concatenation patterns | Not supported          |

Destructuring binds by position and does not match values: a pattern such as `mk_(1, x)` needs a `when` branch or an
explicit test.

## Bindings

| VDM-SL         | Kazuki                                                           |
|----------------|------------------------------------------------------------------|
| `x in set s`   | `s` given to a quantifier, comprehension or `iota`               |
| `x in seq l`   | `l` given to a quantifier, comprehension or `iota`               |
| `x : T`        | Not supported, except for a quote type: `asSet<T>()`              |

## Modules

A VDM-SL module is a Kotlin package, or an `object` annotated with `@Module`. Imports and exports are Kotlin imports
and visibility. There is no state definition.

## Not supported

These VDM-SL concepts have no counterpart in Kazuki:

* the token type and the `rat` type;
* `ord` clauses, type bindings, and set, sequence and map patterns;
* implicit functions;
* the state definition, operations and statements, and the define expression;
* traces.

## The language of commands

### Type conversion

* `as_T(x)` converts a value to `T`, checking its invariants. For a record, `x` may be a tuple of its fields.
* `to_T(x)` makes a new `T` from a value with the same fields, such as a tuple or a record of another type.
* `toNat()`, `toNat1()` and `toInteger()` convert between the numeric types.

### Mutability

All Kazuki values are immutable. A transform makes a new value of the same type:

* `r.transform(f1 = a)` changes fields of a record, and fails if the result breaks an invariant;
* `r.conditionalTransform(f1 = a, onSuccess = { ... }, onFailure = { ... })` passes the result to `onSuccess` if it
  meets the type's invariants, and the original value to `onFailure` if not;
* `s.transform(fn)` changes each element of a set or sequence.

### Checks during animation

* `condition { ... }` asserts something about the local state, and fails with an `AnimationConditionFailure`;
* `postCommand` on `function` checks a result without claiming to be a full postcondition;
* `unreachable()` marks a path that the preconditions rule out.

## Appendix: unresolved differences from VDM

These are places where Kazuki behaves differently from VDM-SL. Each is TODO: it is to be resolved, or else documented
as a deliberate difference.

* **TODO: lazy `and` and `or`.** VDM's `and` and `or` do not evaluate the right operand when the left one decides the
  result. Kotlin's infix `and` and `or` on two `Boolean` values, with no braces, always evaluate both. Until this is
  resolved, use `&&`, `||` or the braced forms `a and { b }` and `a or { b }` when the right operand is only defined
  when the left one does not decide the result.
* **TODO: `nat1` is not distinguished from `nat`.** Both are `ULong`, and that a `nat1` is at least 1 is never checked.
* **TODO: subtraction on `nat`.** In VDM, `nat` subtraction yields an `int`. In Kazuki it wraps round, so `2u - 3u` is
  a very large `nat`. Until this is resolved, convert to `integer` before a subtraction that may go below zero.
* **TODO: order of the restriction operands.** Kazuki's restrictions take the map first: `m drt s` and `m dsub s` are
  VDM's `s <: m` and `s <-: m`.
* **TODO: when primitive invariants are checked.** An invariant given by `@PrimitiveInvariant` is checked only when a
  value is stored in a field of a record. It is not checked on function arguments, as VDM would check it.
