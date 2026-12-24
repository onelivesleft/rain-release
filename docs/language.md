# Language guide

[Guide index](README.md) · Next: [Memory and concurrency](memory.md)

## Source and declarations

Source is UTF-8 with LF line endings. Statements normally occupy one line.
`//` starts a line comment (`/* */` block comments also lex and nest, though
[STYLE.md](../STYLE.md) prefers `//` comments). Use four-space indentation,
`snake_case` for values and procedures, `Capitalized_Snake` for types, and
`UPPER_SNAKE` for constants and enum members. By default, the compiler checks
[STYLE.md](../STYLE.md)'s canonical layout and applies certain style fixes to
the program's own files automatically (`-fixes:given` reports them without
editing files, `-human` turns style and unused-local checks into warnings when
writing by hand, and `-canonical` prints the canonical layout).

A newline ends a statement when the preceding text can stand on its own.
Continue inside brackets or after a trailing operator; a leading operator
starts a new statement. `else` attaches to the preceding
construct. Semicolons can separate statements on one line. Unreachable
statements after an unconditional jump are errors, and unused locals are errors
unless discarded with `_`.

<!-- rain-example: body -->
```rain
LIMIT :: 100 // constant
count := 3 // immutable local, inferred i64
size: u32 = 20 // immutable local, explicit type
*total := 0 // mutable local
total += count // assignment is a statement
*x, *y := 1, 2 // several values at once
x, y = y, x // simultaneous swap (every value evaluated first)
assert(total == 3 and size == 20 and LIMIT == 100 and x == 2 and y == 1)
```

`=` assigns; `==` compares. A local without an initial value must be marked
`*`; it starts at its type's default. Globals are mutable without `*`.
Several values can be declared or assigned together: `x, *y := 1, 2`,
`a, b = b, a` (all right-hand values are evaluated before assigning), or
`p, q = pair(n)` for a multi-result call. Names cannot shadow locals or the
module's own declarations. An imported module's names are written with the
module's name (`String.split`), so a local can take one of them; in its scope,
though, a dot call by that name (`text.split(",")`) is an error saying the
local hides it.

## Types and literals

| Type | Use |
| --- | --- |
| `i8`, `i16`, `i32`, `i64`, `i128` | Signed integers |
| `u8`, `u16`, `u32`, `u64`, `u128` | Unsigned integers |
| `f32`, `f64` | Floating-point numbers |
| `bool` | `true` or `false` |
| `string` | Read-only byte view, not owning storage |
| `[4] T`, `[Enum] T` | Fixed array (sized by count or closed enum) |
| `[] T`, `[] *T` | Read-only or writable element view |
| `[..] T` | Growing array |
| `^T` | Unchecked pointer |

There are no `int` or `float` aliases. Literals adapt to their expected type;
without context, integer and float values default to `i64` and `f64`.
Numeric variables do not implicitly widen: write `i64'small` to convert.
`T'value` is a checked cast; `T''value` is an unchecked cast (including
reinterpreting plain data as byte views, `[] u8''value` or `string''value`).

Struct literals use `⟨ ⟩`, with positional or named fields, and an array's
or a view's elements go in `⟦ ⟧`. `⟨⟩` is the type's default, including
declared field defaults.

<!-- rain-example: program -->
```rain
Point :: struct {
    x: i64
    y: i64
}

main :: () {
    origin: Point = ⟨⟩
    position := Point⟨x: 3, y: 4⟩
    numbers: [3] i64 = ⟦2, 4, 6⟧
    assert(origin.x == 0 and position.y == 4 and numbers[2] == 6)
}
```

Structs are packed by default. `struct #c` requests C layout, and
`struct #align(64)` requests alignment. Use those explicitly when layout
matters. `Name :: i64` makes a distinct type; `Name :: #alias i64` makes
an interchangeable alias.

An untyped floating constant keeps `f64` precision until its use selects a
type, and is an `f64` where nothing does. A one-byte string literal can supply
a `u8`; a one-code-point literal can supply a `u32`. A literal above the signed
128-bit range needs `u128` context. Constants are range-checked and cannot use
unchecked casts. Typed constants can use `LIMIT : u32 : 100`; aggregate
constants are read-only arrays or structs. `[] i64⟦1, 2⟧` infers a fixed
array's count from its elements (and a view of a constant array literal is
static data); `[..]` arrays instead use `add` and `append`.

A fixed array can also be indexed by a closed enum, `[Category] i64`: its
length is the enum's member count, indexing by a `Category` needs no runtime
bounds check, and `for value, key: table` yields the enum member as its key.

## Operators and conversions

Precedence, tightest first (operators at the same level associate left):

| Level | Operators |
| --- | --- |
| Postfix | Calls, indexing, `.`, dereference `p^` |
| Prefix | `-`, `!`, `~`, address `^x`, casts `T'x`, `T''x` |
| Multiplicative | `*`, `/`, `%`, `%%`, `<<`, `>>`, `<<<`, `>>>`, `&` |
| Additive | `+`, `-`, `++`, `--`, bitwise `\|`, xor `~` |
| Comparison | `==`, `!=`, `<`, `<=`, `>`, `>=`, `is` |
| Logical and | `and` |
| Logical or | `or` |

Comparisons do not chain: use `a < b and b < c`. `and` and `or`
short-circuit. Bitwise operations bind more tightly than comparisons.
Unary `~` complements bits; binary `~` is xor. `<<<` and `>>>` rotate.
`%` has the dividend's sign (`-7 % 3 == -1`); `%%` has the divisor's
sign (`-7 %% 3 == 2`), useful for cycling indices. Assignment and compound
assignment are statements.

Conditions accept pointers when non-null, strings/arrays/views when
nonempty, and flags enums when any flag is set. Numbers and plain enums are
compared (`count != 0`, `state == .BUSY`); using one bare is an error whose fix
writes that comparison. Casts convert values rather than reinterpreting bits.
Integer narrowing keeps low bits after reporting a fault; float-to-integer
casts truncate toward zero and fault only on NaN or out-of-range values.
See [fault results](faults.md) for the resulting values.

Implicit conversions are limited: pointers to `^void`, arrays to compatible
views, writable views to read-only views, narrowed enums/unions to their wider
type, and condition truthiness. [Struct extension](advanced.md#struct-extension-and-type-parameters)
also allows a derived value to supply its base part. A checked struct/array
cast requires matching member types, offsets, and overall layout; an unchecked
one can select a matching prefix or view plain-data bytes (`[] u8''value`).
Pointer casts and dereferencing can reinterpret bits, outside the checked
memory model.

## Text and slices

<!-- rain-example: body -->
```rain
name := "Ada"
message := "Hello, «name»!"
path := #"C:\work\input.txt"#
last := name[# - 1]
tail := name[1:]
assert(message == "Hello, Ada!" and path.count == 17 and last == "a" and tail == "da")
```

Strings count bytes, not characters. `a[from:to]` excludes `to`, and either
end can be omitted. Inside an index or slice, `#` is the count of what's
indexed, so `s[# - 3:]` takes the last three bytes and `s[# - 1]` is the
last. An index always counts from the start: a negative one is out of
bounds, and a written minus in front (`s[-1]`) is an error whose fix writes
`s[# - 1]`.

Raw strings keep quotes and backslashes literally. Increase the number of
`#` delimiters if the contents include the closing delimiter. Multiline
text uses a here-string (put `#crlf` **before** the here-string, e.g.
`HEADER :: #crlf #"END ... END"#`, for CRLF line endings):

<!-- rain-example: body -->
```rain
text := #"text
First line
Second line
text"#
assert(text.count > 0)
```

String and array equality compares contents. Strings order by bytes.
String `+` joins literals and constants only while compiling. Join runtime
text with interpolation, `String.Builder`, or a byte buffer; use Array's
`concat` for arrays. Struct equality compares the fields according to their
types.

This is value equality, not necessarily a byte comparison: float fields and
array elements use floating-point equality (`0.0 == -0.0`, but NaN is not
equal to itself). A user-defined `operator==` supplies its type's comparison.

Normal strings support escapes such as `\n`, `\t`, `\"`, and `\\`, a byte
as `\xHH`, and a code point as `\u{E921}` (1 to 6 hex digits in braces,
written as its UTF-8: `"\u{1F600}"` is 😀).
All string forms interpolate, but here-strings accept only a variable name
inside `« »`; compute expressions above them. `««` writes a literal `«`.
Formatting accepts a `Format` after a comma, for example
`"«255, ⟨base: 16, width: 4, pad: "0"⟩»"` gives `00ff`.
All `Format` fields:

- **Integers:** `base` (`2`–`36`, default `10`), `upper: true` (capital hex
  digits), `prefix: true` (`0x`, `0b`, `0o`), `sign: true` (`+` on positives),
  `group: ","` (digit grouping: 3 digits in decimal, 4 in base 2/16).
- **Floats:** `precision` (digits after decimal point, up to 40; `-1` for
  shortest), `float: .SHORTEST | .FIXED | .EXPONENT` (`Format_Float`).
- **Width & alignment:** `width` (minimum code points; negative left-aligns),
  `pad` (fill byte, default `" "`), `align: .RIGHT | .LEFT | .CENTRE`
  (`Format_Align`).
- **Strings, structs, unions & arrays:** `quoted: true` (quote/escape strings),
  `lines: true` (multi-line indented layout for structs/unions/arrays),
  `depth: n` (cap nesting depth with `…`; `-1` for all).

See Runtime's interface for the full formatting contract and
[custom formatting](advanced.md#custom-operators).

Runtime interpolation normally builds its bytes in the thread's **scratch
arena**, even though ordinary allocations start in the current arena.
An explicit backtick selects another arena for the interpolation. A string
whose interpolated values are all compile-time constants is built while
compiling and needs no runtime allocation. See
[text lifetimes](memory.md#interpolated-text-and-lifetimes) before retaining
formatted text across a scratch reset.

Expressions inside `« »` run with scratch current and cannot change state.
Put a call that writes a global, changes an argument, joins a thread, or
prints before the string, then interpolate its result. Read-only foreign
calls need `#changes_nothing`; this is not a promise of compile-time purity.

## Control flow

<!-- rain-example: body -->
```rain
*sum := 0
for i: 0 < 10 {
    sum += i
}

while sum > 40 {
    sum -= 1
}

if sum == 40 then echo("forty")
```

A range's comparison determines its direction and whether the end is
included: `0 < 10`, `1 <= 10`, or `10 > 0`. A loop done `n` times with no
use for a counter is a range from 1 with no binding, `for 1 <= n { ... }`
(none if `n` is 0 or less); writing the count alone (`for n`) is an error.
`for value, index: items` visits a collection (omit `index` if unread).
`for *value: items` changes writable elements; `for < value: items` traverses
in reverse.

Use `break` and `continue` within loops. `defer statement` executes
when its block ends, including early returns; multiple defers run in reverse
order. `with` pairs setup and cleanup automatically (such as `with
scratch.rewind()` or `with ui.panel(...) { ... }`). `remove value` removes the
current item from a growing array or a supporting iterator; do not use that
item later on the same path.

An `if` accepts a braced block, one same-line statement after `then`, or
one statement on the next line. Loops accept a block or a next-line single
statement, never `then`. Indentation
does not group statements. Use braces to disambiguate nested `if`/`else`.

Switches are written as `if value is { case ... }`, with no fallthrough:
values that share a body share a case (`case 2, 3:`, continuing across lines
after a comma), and a case that does nothing is `case x: _` (none is empty).
Comparing one value against three or more constants must be written as a
switch rather than an `if`/`else if` chain. A switch on a closed enum or a
union names every value, with no default unless the type is `#partial` (or an
open enum).

## Values from branches and blocks

There is no ternary `?:` operator. Instead, an `if`, a switch (`if x is { ...
}`), or a `{ ... }` block can produce a value **anywhere an expression goes** —
in declarations, assignments, returns, call arguments, interpolations, or
parenthesized as an operator's operand (`x + (if a then 1 else 2)`). Every path
must supply a value or leave with `return`, `break`, or another control
transfer; the final expression on a path is its value:

<!-- rain-example: program -->
```rain
first_positive :: (items: [] i64 -> i64) {
    return {
        for item: items { if item > 0 then item }
        0
    }
}

main :: () {
    enabled := true
    scale := if enabled then 2.0 else 1.0
    values: [3] i64 = ⟦-2, 0, 7⟧
    bonus := 10 + (if enabled then 5 else 0)
    label := "«values.count» item«if values.count == 1 then "" else "s"»"
    assert(scale == 2.0 and first_positive(values) == 7 and bonus == 15 and label == "3 items")
}
```

A compile-time constant chooses with `#if` instead: `SIZE :: #if SMALL { 8 }
#else { 64 }`.

## Procedures and writable parameters

<!-- rain-example: declarations -->
```rain
square :: (n: i64 -> i64) {
    return n * n
}

increment :: (n: *i64) {
    n += 1
}
```

The result arrow belongs inside the parentheses. `*i64` changes the
caller's value: `increment(counter)` needs a mutable `counter`, with no
marker at the call. Ordinary parameters are immutable, including through
an address taken with `^`. Copy a parameter into a mutable local if you
need to change a private copy. Large structs can be passed by reference
without a copy even when the parameter is read-only.

Multiple results must be named and all received (`_` discards one).
Named results must be assigned on every way out; after setting them, a
procedure can fall off its end or use bare `return`.

Default arguments and named arguments are supported. Overloads differ by
parameter types, not merely result types. A dot call supplies its receiver
as the first argument: `value.operation(x)` calls `operation(value, x)`.
It finds `operation` in every imported module, so `text.split(",")` needs
no module name, where the plain call is `String.split(text, ",")`.

Nested procedures declared inside another procedure can read and modify their
parent's locals directly (they cannot outlive the parent as procedure values).
Inline procedures, `(x) { return x * 2 }`, can be written directly where a
callback signature is expected.

Procedure values have signature types:

<!-- rain-example: declarations -->
```rain
Transform :: #signature (n: i64 -> i64)

apply :: (operation: Transform, n: i64 -> i64) {
    return operation(n)
}
```

Signatures also constrain retained parameters (`#kept`) and arena resets; see
[memory](memory.md#regions-and-procedure-contracts).

A callback that may run on a worker needs `#any_thread` on its signature,
for example `Transform :: #signature (n: i64 -> i64) #any_thread`.
An ordinary signature permits main-thread callbacks; it does not promise
that a worker can call through it. The compiler checks a procedure against
the thread contract where it becomes a value of the marked type. Direct
calls such as `thread(worker(12))` are checked through their bodies and do
not require a callback signature. See
[callbacks on threads](memory.md#callbacks-on-threads) for the full rules.

## Fail states and faults

Expected unsuccessful outcomes are named in a procedure's signature:

<!-- rain-example: declarations -->
```rain
divide :: (a: i64, b: i64 -> i64) [zero_divisor] {
    if b == 0 then fail: zero_divisor

    return a / b
}
```

Every call must account for every fail state:

<!-- rain-example: divide-body -->
```rain
if quotient := divide(12, 3) {
    echo("«quotient»")
}
else if zero_divisor {
    echo("Cannot divide by zero")
}
```

If only success matters, use `if quotient := divide(a, b) is not
zero_divisor { ... }`. A checking chain's failure branches must name
states; a catch-all plain `else` is not accepted there. Several states can
share a branch with `or`. In a fail-state switch, `case name: _` is for
an outcome needing no action, and an optional `else` takes success.

The names bound by the `if` belong to the enclosing block, so a guard can
return or fail on error and use the result afterward:

<!-- rain-example: divide-body -->
```rain
if quotient := divide(12, 0) is zero_divisor {
    quotient = 0
}

assert(quotient == 0)
```

A failed call gives its bound results **no value**. To use a result after
the conditional, each failure path must assign it or leave. That initial
assignment on failure is allowed even without `*`. Reusing the same bound
name in the same block clashes.

A state can carry detail: `[invalid: string]`, then
`fail: invalid = "reason"`. In a branch for that single state, `invalid`
is its detail. To propagate a callee's failure, declare your own state
and explicitly fail from its handler: `fail: invalid` passes on the
detail the branch has when the names and types match (`fail: invalid =
invalid`, written once); otherwise give the value, `fail: problem =
"Bad: «invalid»"`. A declared fail state that a procedure can never actually
fail with is an error (use `unreachable state_name` at the end of a body that
implements a wider signature).

Failure details follow the same lifetime rules as returned values. A string
or view in a detail cannot refer to a local array or an arena the procedure
releases. Receiving the detail does not copy its underlying storage; copy
it into longer-lived memory when it must survive its source arena.

Inside a branch selected by one failure state, that state's name is its
detail, not another test of whether it failed, so it can't be a condition
there: `if os_error` is an error saying to compare the detail (`os_error
!= 0`). A branch grouping several states must identify one of them before
reading its detail. `or` after `is` or `is not` groups failure names; it is
not a boolean expression joining arbitrary tests.

Faults are separate: bounds violations, overflow, invalid conversions,
and failed asserts. Many fault kinds have defined results and configurable
reporting; fatal faults terminate. Do not assume every fault throws or
immediately exits. Read [faults](faults.md) before changing handlers or selecting
`.CHECKED`, `.DEFINED`, or `.RAW` build policies.

## Enums and unions

<!-- rain-example: declarations -->
```rain
Direction :: enum { NORTH; EAST; SOUTH; WEST }
Horizontal :: enum Direction { EAST; WEST }

Result :: union {
    number: i64
    text: string
    empty
}
```

Use `Direction.NORTH`, or `.NORTH` when context supplies the type.
Plain enums default to their first member; `enum flags` represents bit
combinations, defaults to no flags, and supports per-flag boolean access
(`if style.BORDER`, `style.TITLE = false`; past 64 flags, use
`enum flags [N] u64`).

A narrowed enum (`Horizontal :: enum Direction { EAST; WEST }`) holds a subset
of its parent's values, converts implicitly to its parent, and compares directly
with it via `==` and `!=`. Unions can be narrowed the same way.

An enum or a union whose values are saved (in a file, a message) is
`#stable` after its `}`: `Quality :: enum { LOW; HIGH } #stable`. Rain
writes a hash of its values in order there, `#stable(0x9008_C480_8B48_8945)`,
and writes it again as values are added at the end; moving, inserting,
removing or renaming one is an error, as it would change what a saved number
means. A struct that Data_Files saves has an id on each field it keeps,
`level: i64 #2`, numbered in turn from `#1`. Its header says the highest they've
had, which rain writes, and the ids of fields taken out: `Save :: struct #13
#retired(4, 7) { ... }`. A number that's neither a field's nor retired is an
error, so a deleted field's id is never taken by another. `#is_stable(E)` and
`#has_ids(T)` answer while compiling.

Enums default to `i64` backing; `enum u8` selects another integer type.
An anonymous `enum { STANDARD; ERROR }` can appear wherever a type is
expected, using contextual `.STANDARD` values. Anonymous enums with the
same members match across an interface declaration and its implementation.

Construct a union with `Result.number(42)` or `.number(42)` in context.
Test it with `if result is number { ... }` (binding `number` to the payload),
switch exhaustively with `if result is { case number: ... }`, or test whether
it holds a variant as a plain boolean expression: `has_num := result is number`.
Unchecked access to a different variant is not allowed.

## Polymorphism and compile-time code

<!-- rain-example: generics -->
```rain
identity :: (value: $T -> T) {
    return value
}

Pair :: struct (T: Type) {
    first: T
    second: T
}
```

`$T` infers a type from an argument; an explicit `$T: Type` parameter
accepts a type argument. `$` parameters can also bind constant integers,
arrays, and structs. Each set of arguments gets its own compiled copy.
`Pair(i64)` is a concrete struct type.

Pure procedures can compute constants, field defaults, and `#assert`
expressions during compilation, including constant strings and views. Purity
is checked; ask `-query:effects` when a procedure unexpectedly cannot run
there.

<!-- rain-example: declarations -->
```rain
square :: (n: i64 -> i64) { return n * n }
AREA :: square(12)
#assert(AREA == 144)
```

Ordinary `if` allows constant conditions, including constants, `#size_of(T)`,
`#program`'s fields, fixed-array counts, and results computed by pure calls.
**Both branches are checked and must be valid**, even when one cannot run.
When the condition is known while compiling, only the selected branch is
built; the other is excluded from effects, region and thread checks, and
coverage. For example, an unreachable logging call does not make a procedure
impure.

`#if`, `#elseif`, and `#else` instead choose which code exists. Every branch
is parsed, but only the selected branch is normally checked. Use `#if` when
a branch uses platform APIs or operations valid only for particular types.
An ordinary `if` does not hide an invalid name, call, or type operation in
its unselected branch.

<!-- rain-example: program -->
```rain
#import Console

VERBOSE :: false

quiet_value :: (value: i64 -> i64) {
    if VERBOSE then echo("value: «value»")

    return value
}

measure :: (value: $T -> i64) {
    #if T == i64 {
        return value
    }
    #else {
        return value.count
    }
}

VALUE :: quiet_value(7)

main :: () {
    if #size_of(i64) == 8 {
        assert(VALUE == 7)
    }
    else {
        assert(false)
    }

    assert(measure(i64'3) == 3)
    assert(measure("rain") == 4)
}
```

Here `quiet_value` remains pure with logging disabled. In `measure`, `#if`
is needed because an integer has no `.count`, and a string cannot be returned
as an `i64`; an ordinary `if` would check both operations in each copy.

`#if` conditions and array types' sizes cannot depend on procedure calls,
including constants computed by calls: they determine declarations and types
before those calls run. Such conditions are still allowed in ordinary `if`.
`#program.os`, `#program.architecture`, and `#program.mode` select target
platform and debug/release code (`#program` holds what the program is built
as; `POSIX` and `LINUX_KERNEL` are system groups). A selected `#if` branch
adds no scope: its declarations join the surrounding scope. Use `-check:all`
to check alternate conditional-compilation configurations too.

Purity is inferred within a module; an imported procedure must advertise
`#pure` in its interface to run while compiling. `#pure` is a checked claim,
not a way to make impure code pure. Allocating and changing `*` arguments
can be pure; reading mutable globals, foreign calls, pointer writes, and
calls through procedure values are not. A procedure that calls a parameter
it's given (one that isn't `#kept`) is as pure, in each call, as the
procedure that call gives it by name or writes there: `items.any((x) { x > 3
})` is pure. One marked `#pure` can be given only pure procedures. A failing pure call in a constant
reports a compile error with its fail-state detail.

Reflection includes `#type_of(value)`, `#size_of(T)`, `#fields_of(T)` (and
`#fields_of(T).count`), `#values_of(E)`, and `#variants_of(U)`.
`#unroll for field: #fields_of(T)` expands code per field, with access
through `value.$field` and metadata such as `field.name` and `field.type`.

Continue with [advanced language features](advanced.md) for variadic calls,
interfaces, iterators, operators, `#swizzles`, struct extension, field notes,
embedded data, and the C boundary, and [faults](faults.md) for handlers and
defined results.
