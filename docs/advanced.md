# Advanced language features

[Guide index](README.md) · [Language basics](language.md)

## Calls, signatures, and variadic parameters

A trailing `.. values: T` gathers arguments into a `[] T` inside the
procedure. `array..` at the call expands an array or view; an expanded
argument cannot be combined with other values for that same parameter.

<!-- rain-example: program -->
```rain
sum :: (.. values: i64 -> total: i64) {
    total = 0
    for value: values { total += value }
}

main :: () {
    numbers: [3] i64 = ⟦2, 3, 4⟧
    assert(sum(numbers..) == 9)
    assert(sum(5, 6) == 11)
}
```

Default arguments are constants or `#caller_location` (e.g.
`location: ^Source_Location = #caller_location`), which supplies a
`^Source_Location` describing the call site. Named arguments use `name: value`;
once named arguments start, later ordinary arguments must be named too.
A defaulted parameter before a variadic parameter can be skipped when a
positional argument cannot have its type, as in Console's `write("text")`.
A constant array passed as a default for a view parameter is automatically a
view of that static data.

An overloaded procedure used as a value needs an expected signature type
or a cast to one. `#signature_of procedure(i64, i64)` obtains the signature
selected by that hypothetical call; arguments can be types or expressions,
and are not evaluated. `name : Signature : (parameters) { ... }` explicitly
checks a declaration against a signature.

Nested procedures declared inside another procedure can read and change their
parent's locals directly (they cannot escape as procedure values). Inline
procedures (`(a, b) { return a + b }`) can be passed directly where a callback
signature is expected. If a procedure-valued field and a dot-call procedure
are ambiguous, `(value.field)(args)` calls the field; `field(value, args)`
calls the procedure. `#inline` before a call (`#inline f(x)`) requests inlining
that call.

Overload selection prefers exact argument types to implicit conversions,
ranking each candidate by its worst argument; an equally good concrete
overload beats a polymorphic one. Literals do not prefer their default
type among overloads: cast a literal when several integer types fit.
A call with the module's name, `String.split(text, ",")`, searches only
that module, while a dot call, `text.split(",")`, gathers the overloads of
its name from every imported module and the program (qualify inside a chain
as `text.String.split(",")` to break a tie). A remaining tie is an error.

Procedure types also specify where callbacks may run. A `#signature`
marked `#any_thread` permits calls through its values from workers as well
as the main thread. Each procedure made a value of that type is checked,
including its direct callees and any further callback calls. An unmarked
callback type is for main-thread use; making all its current callbacks
worker-safe does not change that contract.

`#any_thread` is part of the type, like parameter `#kept` markers. Already
typed procedure values must agree on these markers as well as their shape;
an unmarked value does not implicitly become a marked one. A named procedure
can instead take the expected signature type where assigned or passed,
and is checked there. The promise applies even when that particular use
only calls it from the main thread. It does not make the procedure pure,
start a thread, or relax region and retention rules. See
[the concurrency tutorial](tutorial-memory-threads.md#5-threads-and-any_thread-callbacks).

`#into buffer` on a string parameter (`append :: (buf: *[..] u8, text: string
#into buf)`) builds interpolated arguments directly into an earlier `*[..] u8`
parameter or a global byte list. The callee must
append its text parameters before anything else: when direct construction
is used, those parameters arrive empty because their text is already in
the buffer. String's `append` and Console use this. Spreading a `#for`
string result into such a parameter streams it without an intermediate
array. Ordinary variadic string parameters receive each complete string.

`#reference` on a struct or array parameter (`as_string :: (t: Array_String⟨$N⟩
#reference -> string)`) passes the caller's value by reference without copying
so a returned view or reference can borrow directly from it.

## Struct extension, `#swizzles`, and type parameters

<!-- rain-example: program -->
```rain
Entity :: struct { health: i64 = 100 }
Person :: struct { name: string }
Player :: struct Entity, Person { score: i64 }
Holder :: struct⟨T: Type, N: i64 = 4⟩ { items: [N] T }

heal :: (entity: *Entity) { entity.health += 5 }

main :: () {
    *player: Player
    heal(player)
    assert(player.health == 105)
    storage: Holder⟨i64, N: 2⟩ = ⦃⦄
    assert(storage.items[0] == 0)
}
```

Base fields come first in the listed order, followed by the new fields;
duplicate field names are errors. A derived value supplies a copy of the
base part to a value parameter or the actual part to a `*` parameter.
A cast to a base pointer adjusts for its offset and preserves null. There
is no virtual dispatch or checked downcast.

A struct whose fields share one numeric type can be marked `#swizzles`
(such as `Math.Vector3` or `Color.RGBA`): it gains component swizzles
(`v.xy`, `v.zyx`, `c.rgb`) and lane-by-lane `+`, `-`, `*`, `/` and unary `-`
between two values or with a scalar on either side (unless it declares its own
operator). Fixed arrays marked `#swizzles` (`Wide.f32x4`) support lane access
by letter too. `#element_of(T)` gives the element type of a `#swizzles` struct
or array.

Struct parameters are compile-time constants and need no `$`. The same
arguments identify the same type, whether positional or named. Read them
as constant members (`storage.N`, `storage.T`). A bare parameterized struct
name in a procedure parameter matches any instance, while `Holder⟨$T, $N⟩`
binds its parameters. In a variable declaration, omitted parameters must
have defaults. Generic procedures can similarly take explicit `$T: Type`
and constant-array/struct `$` arguments.

### Module interfaces

A module can declare a shared contract with `interface`, and other modules
implement it with `implements`:

```text
// In modules/Draw_Renderer/Draw_Renderer.rain:
Renderer :: interface {
    Canvas :: struct { size: Wide.i32x2 }
    Draw_Error :: type
    create_canvas :: (...)
    draw_cells :: (...) #optional
}

// In modules/Draw_GL/Draw_GL.rain:
Draw_GL :: module implements Draw_Renderer.Renderer { ... }
```

The compiler checks every implementing module against the interface whenever it
is checked; missing or mismatched declarations are errors at `implements`.
`#has(Module, name)` tests at compile time whether a module implements an
`#optional` member. `Draw` and `Compute` use interfaces so backends (Vulkan,
D3D11, GL, Metal, WebGPU, Software) share one checked contract.

## Switches, flags, and open enums

<!-- rain-example: program -->
```rain
Access :: enum flags u8 { READ; WRITE }
Status :: enum u32 { READY; OTHER :: #undeclared }

describe :: (status: Status -> i64) {
    return if status is {
        case .READY: 1
        case .OTHER: 2
    }
}

main :: () {
    *access: Access = .READ | .WRITE
    assert(access.READ)
    access.WRITE = false
    assert(!access.WRITE)
    status := Status'42
    assert(describe(status) == 2)
    assert(u32'status == 42)
}
```

Ordinary switches accept integers, enums, and strings. `case 2, 3:` groups
values (continuing after a comma across lines), `case:` is the default, and
each case ends where the next starts: nothing falls through, so values that
share a body share a case. No case is empty: one that does nothing has `_`
alone as its body, `case .FOO: _`. `break` in a switch exits its enclosing
loop, not the switch. A switch on a closed enum or a union names every value
(or variant) and has no default; an enum or union declared `#partial`
(`Key :: enum u8 #partial { ... }`, `Event :: union #partial { ... }`), or an
open enum, may take `case:`, and names every value without one. Union cases
bind the payload only when they identify one carrying variant. A union defaults
to its first variant and cannot carry a growing array or be cast.

Flags assign successive bits and default to zero; `enum flags [N] u64` holds
more than 64 flags. Each flag on a value is also a boolean place
(`if access.READ`, `access.WRITE = false`). An open enum ends with
`OTHER :: #undeclared`; unknown backing values remain intact, compare as
`.OTHER`, and format with their number. `OTHER` is a testable category, not
a constructible numeric member. Flags cannot also be open enums.

Fail-state switches instead name every state, have no default, and use
`else` for success. A case of `_` explicitly ignores a failure. A bound result
has no value on failure. Before using it after the conditional, every failure
path must assign it a value or leave. This initial assignment is allowed even
for an immutable binding. Details are accessible only after identifying one
state. See [failure handling](language.md#fail-states-and-faults).

## Sealed structs and `#withheld`

Use `struct #sealed` when fields must agree and only the declaring module
should change them. Other modules can read fields, but cannot assign them,
take writable references to them, or bypass the rule through reflection.
They change the value through its module's procedures. A literal outside
the module may set only fields marked `#init`:

<!-- rain-example: declarations -->
```rain
Counter :: struct #sealed {
    count: i64
    step: i64 = 1 #init
}

advance :: (counter: *Counter) {
    counter.count += counter.step
}
```

Outside this type's module, `Counter⦃step: 2⦄` configures it, and `advance`
changes its count. Replacing a whole value with `⦃⦄` is allowed; changing
its internal count directly is not. Sealed structs cannot be extended.
Table, Pool, Arena, Channel, Published, and Alternating_Buffer use this rule.

A module can also mark a name `#withheld` with a reason and optional fix — for
example `sort :: #withheld("choose merge_sort, pdq_sort, ...", fix:
merge_sort)` in `Array` — so code reaching for it gets a targeted error
explaining what to use instead.

## Custom iteration and `with` blocks

<!-- rain-example: program -->
```rain
up_to :: #for (limit: i64 -> item: i64) {
    for n: 0 < limit { yield n }
}

main :: () {
    *total := 0
    for item: up_to(4) { total += item }
    assert(total == 6)
    values := up_to(3)
    assert(values.count == 3)
}
```

A `#for` call in a loop is inlined and allocates no result array. As a
value it collects yields in the current arena. A yielded `^T` supplies a
copy for `for item:` or the actual element for `for *item:`. A second
yielded result supplies an iterator's own index; otherwise indices count
from zero. Direct iteration over a custom collection selects its `each`
iterator (for example, `Json.each` lets you write `for value, name: object`),
or its sole applicable iterator.

`yield value #remove { ... }` provides removal code for `remove item`.
Reversed iteration passes `reverse: true`; the iterator must declare
`reverse: bool = false`. Its value is constant in each iterator copy.
Use ordinary `if reverse` when both directions are valid code, or `#if reverse`
when selecting which code exists; ordinary `if` still checks both branches.
Iterators cannot recurse, fail, or become procedure values. A loop body's
`return` returns from the calling procedure; an iterator's bare `return`
ends iteration. `break` leaves the entire iteration, and `continue`
resumes after the yield. Deferred cleanup still runs.

`#with` procedures pair resource setup with scoped cleanup (`with
scratch.rewind()` or `with ui.panel(...) { ... }`). A `#with` can take
multiple bindings, can fail on entry or exit, and runs its cleanup on every
exit path (normal completion, `return`, `fail:`, `break`).

Loop labels follow the keyword: `while search: condition` or `loop search:`.
A `for` iterator's name is its label; use `break search` or
`continue search` for an outer loop. Collection loops capture the count
at entry. Permitted growing-array appends are not visited; other structural
mutation is restricted, with `remove item` the supported removal form.

## Custom operators

<!-- rain-example: program -->
```rain
Distance :: i64

operator+ :: (a: Distance, b: Distance -> Distance) {
    return Distance'(i64'a + i64'b)
}

main :: () {
    a := Distance'3
    b := Distance'4
    assert(i64'(a + b) == 7)
}
```

Declare `operator+`, other arithmetic/bitwise/comparison operators, or unary
`operator-` and `operator~` at top level. Operands are values; one must be
a struct, enum, array, or distinct type. Operators return one value and
cannot fail; comparisons return `bool`. Logical operators and assignment
cannot be overloaded. Distinct types inherit their base type's operators by
default; `#base_operators(...)` restricts which arithmetic and bitwise
operators they keep (e.g. `Duration :: i64 #base_operators(+, -, %)`, or
`#base_operators()` to keep none; comparisons are always kept), and casting a
distinct numeric type passes through its base type. `!=` and orderings can be
derived from `==` and `<` or `>`; compound assignment uses the corresponding
operation.

Three operators index a struct, and what's done with an element picks which:

<!-- rain-example: program -->
```rain
Grid :: struct { cells: [16] i64 }

// Reading: x := grid[3]
operator[] :: (grid: Grid, index: i64 -> value: i64) {
    return grid.cells[index]
}

// Changing: grid[3] = 7, grid[3] += 1, ^grid[3]
operator[]* :: (grid: *Grid, index: i64 -> *value: i64) {
    return grid.cells[index]
}

main :: () {
    *grid: Grid
    grid[3] = 7
    grid[3] += 1
    assert(grid[3] == 8)
}
```

`operator[]` gives a value that can only be read. `operator[]*` gives the
element's place (`*value: T`), in the container it's given. A container that
adds what's missing also declares `operator[]=`, with the same signature, which
assigning a whole element (`=`, `+=` and the like) then uses; without one,
assigning uses `operator[]*`. The first two can have fail states, which the code
using them names: `if x := ages["ann"] { ... } else if absent { ... }`, or `if
*x: in ages["ann"] is not absent { x += 1 }` to change what's there.

`operator«» :: (value: Money,
options: Format -> string)` customizes direct interpolation (and can pass
format options inside); it does not replace formatting of that value nested
inside another struct.

Public operators are found across module boundaries wherever their types
are used, and are written bare. `#extensible` on an interface procedure
gives an ordinary name the same extensible lookup behavior, so it's written
bare too, allowing Table's generic implementation to find a program's `hash`
overload. Private operators stay private.

## Reflection and notes

<!-- rain-example: program -->
```rain
#import Console

Record :: struct {
    name: string ⌈json: "full_name"⌋
    cached: i64 ⌈skip⌋
}

show :: (record: Record) {
    #unroll for field: #fields_of(Record) {
        #if !#has_note(field, skip) {
            NAME :: #if #has_note(field, json) { field.notes.json } #else { field.name }
            echo("«NAME»: «record.$field»")
        }
    }
}

main :: () { show(⦃name: "Ada"⦄) }
```

`#unroll for` expands constant ranges, constant arrays, `#fields_of(T)`,
`#values_of(E)`, or `#variants_of(U)`. It is required to know every item,
not merely an optimization hint. Each copy can use the item in types,
overload selection, and `#if`. `break`/`continue` also work; an `#if`
jump omits the rest of that copy. The default limit is 1024 copies,
adjustable through `-set:Runtime.UNROLL_LIMIT=n`.

Fields expose `name`, `type`, `offset`, `index`, and `notes`, and
`#fields_of(T).count` gives the field count. Notes in `⌈ ⌋` have constant
values; a bare note means `true` (and union variants support notes too, with
`U.$variant` access). `#has_note` checks presence, and `field.notes.name`
accesses a known note; an `#if` gives a value where a note may be missing,
`#if #has_note(field, json) { field.notes.json } #else { field.name }`, its
other branch unchecked. A note name absent from every field in the program is
an error. Union variant descriptions expose `name`, `tag`, `index`, and
`has_value`; access `type` only for carrying variants.

At runtime, `Type` points to static `Type_Info` data. It has `name`, `module`,
`size`, alignment, and kind-specific descriptions such as `Type_Info_Struct`.
`#type_of(expression)` does not evaluate the expression, `#type_kind(T)`
tests what kind of type `T` is at compile time (`#if #type_kind(T) == .STRUCT`),
and `#is_constant(value)` checks whether an expression is compile-time known. A
known type can be used in a declaration or cast; a runtime `Type` variable
cannot choose the generated code's types. Descriptions are emitted only when
used and for types they reference. Accessing field storage by runtime offsets uses unchecked pointers. For generic
runtime code over any enum (including multi-word `enum flags [N] u64`, which
cannot be cast to a single integer), `Runtime` provides `enum_holds(info, at,
i)`, `enum_put(info, at, i)`, and `enum_number(info, at)` taking a
`^Type_Info_Enum` and value pointer. `#is_plain_data(T)` means equality is byte
equality, padding aside (floats and strings do not qualify;
`Intrinsics.zero_padding(x)` clears the padding before hashing or writing the
bytes), `#can_be_kept_anywhere(T)` checks whether values of `T` carry no
arena-bound references, and marking a struct field `#constant` (`name: string
#constant`) restricts it to compile-time constants so structs containing it can
be kept anywhere.

## Narrowed enums and unions

Declare a subset of an existing closed enum or union when a procedure only
handles some variants:

<!-- rain-example: declarations -->
```rain
Event :: union {
    key_down: i64
    typed: string
    mouse_move: [2] f32
    quit
}

Typing_Event :: union Event { key_down; typed }

describe_typing :: (e: Typing_Event -> string) {
    return if e is {
        case key_down: "key «key_down»"
        case typed: "typed «typed»"
    }
}

try_typing :: (e: Event -> string) {
    if t := Typing_Event'e { return describe_typing(t) }
    else if excluded { return "other" }
}
```

Narrowed enums (`Attack :: enum Action { DAMAGE; POISON }`) work the same way.
A narrowed value converts implicitly to its parent type and compares with it,
switches on it name only its subset, and narrowing a parent value uses a
checked cast or `if narrowed := Subset'value { ... } else if excluded { ... }`
(backed by the Runtime's `#narrows` predicate).

## Bitfields and overlays (`#bits`, `#width`, `#overlay`)

`struct #bits(Base)` packs fields into a single integer from bit 0 upward in
declaration order; each field uses its type's bit width unless `#width(n)`
overrides it (unnamed `_` fields pad bits). `#overlay(earlier_field)` shares
storage with an earlier field, like a C union (in a `struct #c` for C's layout):

<!-- rain-example: program -->
```rain
#import Console

Instance_Bits :: struct #bits(u32) {
    custom_index: u32 #width(24)
    mask: u8
}

Raw_Bits :: struct #c {
    bits: Instance_Bits
    raw: u32 #overlay(bits)
}

main :: () {
    r := Raw_Bits⦃bits: ⦃custom_index: 42, mask: 0xAB⦄⦄
    echo("index=«r.bits.custom_index» raw=0x«r.raw, ⦃base: 16⦄»")
}
```

## Stable data evolution (`#stable`, `#retired`, field IDs)

For persisted data that must stay readable across program versions, give saved
struct fields explicit numeric IDs (`#1`, `#2`, ...) and record the highest ID
(and any deleted `#retired(...)` IDs) on the struct header. Mark saved enums
and unions `#stable` so the compiler prevents reordering existing variants:

<!-- rain-example: declarations -->
```rain
#import Data_Files

Save :: struct #3 #retired(2) {
    name: string #1
    score: i64 #3
    hovered: bool // no ID: omitted from saved files, default on load
}

// #has_ids(Save) is true; #is_stable(E) checks #stable enums and unions.
save_state :: (path: string, s: Save) [write_failed: string] {
    if Data_Files.write_file(path, s) is {
        case absent: fail: write_failed = "missing folder for «path»"
        case os_error: fail: write_failed = "«os_error»"
    }
}
```

When you first write `#stable` on an enum or union, the compiler fills in its
hash (`enum { LOW; HIGH } #stable(0x...)`) and checks that future edits only
append variants at the end.

## SIMD and CPU feature dispatch (`Wide`, `x64`, `#cpu`)

`Wide` provides fixed-lane numeric types (`f32x4`, `f32x8`, `i32x4`, `u8x16`,
etc.) with lane-wise arithmetic, `#swizzles` on 2–4 lanes, and masks of type
`#unsigned(T)` (or `#signed(T)` for signed lanes). The `x64` module exposes
explicit SSE/AVX2/AES/PCLMUL intrinsics over `Wide` types, with portable
scalar bodies used during compile-time execution or under `#import Wide(SIMD:
false)`.

Mark procedures requiring optional CPU instructions with `#cpu(...)`. The
compiler allows calling them only when those features are guaranteed — via the
program's `cpu:` setting, an enclosing `#cpu(...)` procedure, or a runtime
`if #cpu(...)` check (`#if #cpu(...)` tests compile-time guarantees):

<!-- rain-example: program -->
```rain
#import Console
#import Wide

scale_four :: (v: Wide.f32x4, k: f32 -> Wide.f32x4) #cpu(.SSE4_2) {
    return v * k
}

main :: () {
    v := Wide.f32x4⦃1, 2, 3, 4⦄
    if #cpu(.SSE4_2) {
        out := scale_four(v, 2)
        echo("«out[0]», «out[3]»")
    }
    else {
        echo("«v[0] * 2», «v[3] * 2»")
    }
}
```

## Writing GPU shaders in 'rain

Write graphics and compute shaders in ordinary 'rain procedures using the
`Shader` module, declared in a `shader { ... }` block and compiled to target
shader code at compile time (`.SPIRV`, `.HLSL_5_0`, `.GLSL_330`, `.GLSL_430`,
`.GLSL_ES_300`, `.MSL`, `.WGSL`, or `.CPU` for `Software_Pipeline`):

<!-- rain-example: declarations -->
```rain
#import Shader

Square_Params :: struct {
    scale: u32
}


Squares :: shader {
    compute: compute_squares
    workgroup: ⦃8, 1, 1⦄
    targets: .GLSL_430, .HLSL_5_0, .SPIRV, .MSL
}


compute_squares :: (out: *Shader.Storage⟨u32⟩, params: Shader.Uniforms⟨Square_Params⟩) {
    i := Shader.global_id().x
    out[i32'i] = i * i * params.scale
}

SQUARES_SPIRV :: Squares(.SPIRV)
```

Graphics shaders pair `vertex:` and `fragment:` stages (`Shader.Clip_Position`,
`Shader.Colour`, `Shader.Uniforms⟨T⟩`, `Shader.Push_Constants⟨T⟩`,
`Shader.Texture_2D`, `Shader.Sampler`). Inter-stage struct fields support
`#flat`, `#no_perspective`, `#centroid`, and `#sample` interpolation
qualifiers; `#exact` on a shader stage prevents float multiply-add contraction
or reordering. Run `rain -query:module Shader` (and `Compute`, `Render_Graph`,
`WebGPU`) for the full resource and binding APIs.

## Embedded files and `#notice`

The following example uses [message.txt](examples/message.txt), resolved
relative to its source file:

<!-- rain-example: program -->
```rain
#import Console

TEXT :: #data "message.txt"

main :: () { write(string'TEXT[:]) }
```

`#data` is the entire value of a constant, producing `[N] u8`. The bytes
become part of the executable, so no runtime file is needed. Plain-data
constant arrays can also be inputs to pure compile-time procedures.

Attach third-party licences or credits with `#notice` and a `Notice` constant
(`name: string #constant`, `text: string #constant`):

<!-- rain-example: program -->
```rain
#import Console

SAMPLE_LICENSE :: #data "message.txt"
SAMPLE_NOTICE :: Notice⦃name: "Sample", text: string'SAMPLE_LICENSE[:]⦄
EMBEDDED :: #data "message.txt" #notice SAMPLE_NOTICE

main :: () {
    _ := EMBEDDED[0]
    for notice: #program.notices {
        echo("«notice.name»: «notice.text.count» bytes")
    }
}
```

`#notice` attaches after `#data`, `#static_library`, `#shared_library`,
procedures, types, constants, or a module block (`Name :: module #notice
MY_NOTICE { ... }`; at most one `#notice` per declaration). Notices are tracked
by **reachability** and **deduplicated**: a notice is carried only when the
program actually uses that declaration (so unused icons or modules add nothing),
and each carried notice appears once.

- At runtime, `#program.notices` is a `[] Notice` of every carried notice (for
  in-app About/Licenses screens).
- `rain -query:notices program.rain` prints each carried notice and which
  declaration pulled it in.
- `rain -publish` writes `THIRD_PARTY_NOTICES.txt` beside the executable
  (inside `Contents/Resources/` for a macOS `.app`). Each notice has its
  own heading, in the order of `#program.notices`. With no notices, no
  file is written.

The command line overrides the program or preset. These choices only affect
files on disk. The program can always read the individual notices.

| Program setting | Command line | Output |
| --- | --- | --- |
| `notices: "legal/credits.txt"` | `-notices:legal/credits.txt` | One file |
| `notices: "notices/"` | `-notices:notices/` | One `<name>.txt` per notice |
| `notices: ""` | `-notices:` | No external notices |

A `.txt` suffix selects one file, regardless of case. Other nonempty paths
select a folder, with or without a trailing slash.

## C interoperability

This example targets Windows and links a system import library:

<!-- rain-example: program -->
```rain
Tray :: program {
    rain: "0.1.0"
    os: .WINDOWS
}


kernel32 :: #system_library "kernel32"
tick_count :: (-> u32) #foreign kernel32 "GetTickCount"
Callback :: #signature (value: i32 -> i32) #c
next_value :: (value: i32 -> i32) #c { return value + 1 }

main :: () {
    callback: Callback = next_value
    result := callback(4)
    assert(result == 5)
    _ := tick_count()
}
```

`#foreign library "symbol"` can give the imported function a different
'rain name; omitting the symbol uses its declared name. Library declarations:

- `#system_library`: links an OS/system library (`kernel32 :: #system_library
  "kernel32"`, Linux soname `"libc.so.6"`, macOS `"IOKit.framework"` or
  `"libz.dylib"`).
- `#static_library`: links a static library by relative path without extension
  (`freetype :: #static_library "lib/freetype"`).
- `#shared_library` links a DLL, `.so` or `.dylib` by relative path and
  copies it beside the executable when the program uses it. Attach its
  licence directly with `adder :: #shared_library "lib/rain_add" #notice ADDER`.
  On Windows and Linux, Rain also copies dependencies it finds beside
  the library. Supply their notices explicitly. Run
  `rain -query:shipped program.rain` to inspect both libraries and notices.
- `#libc`: marks a program (`My_Tool :: #libc program { rain: "0.1.0" }`) or
  module (`Name :: #libc module { ... }`) allowed to use the C runtime (ucrt,
  msvcrt, glibc `libc`/`libm`).

Match the C ABI exactly: C-layout structs need `struct #c` (or `struct #c(pack:
1)`); ordinary structs sort fields by alignment (largest first) rather than
keeping declaration order. `#c` on a procedure or signature selects the C
calling convention for callbacks. Only `#c` and foreign procedures fit a C
signature. A dynamically obtained function address is read through a pointer to
the signature type, outside the safe model; a cast to a procedure type instead
selects an overload.

Foreign/C procedures cannot use fail states or polymorphic signatures. Strings,
views, and arrays are not C return types; 128-bit integers are not supported as
foreign C parameters or results. Pass platform-compatible pointers and lengths
and honor the external memory lifetime. 'rain-to-'rain calling conventions are
not a stable ABI.

**C variadics (`..` and `C_Varargs`):** A bare `..` at the end of a `#foreign`
or `#c` signature declares C's `...` (`printf :: (format: ^u8, .. -> i32)
#foreign ucrt`). In a `#c` procedure body, naming it (`.. args`) binds a
`C_Varargs` (`va_list`), and C callbacks receiving a `va_list` take
`args: C_Varargs` directly. Read promoted arguments in order with
`next_argument(args, T)` where `T` is a 4- or 8-byte integer, `f64`, or pointer
(copy `args` to a mutable local first when a callback parameter is immutable,
or pass `C_Varargs` straight on to C functions like `vsnprintf`).

Platform linking rules:

- **Windows:** system libraries and ucrt (`#libc`) can be linked on any host
  without a Windows SDK (rain builds their import libraries and checks
  `#foreign` symbols from bundled metadata); only `msvcrt` requires a Windows
  SDK.
- **Linux:** programs are static without a C library by default. Import
  `OS_Linux(GLIBC: true)` to enable glibc; only then can `#system_library`
  name a shared library by soname (`"libc.so.6"`).
- **macOS:** `#system_library` names a framework (`"IOKit.framework"`) or
  dylib (`"libz.dylib"`). `#shared_library` copies the `.dylib` beside the
  program with `@executable_path` rpath.
- **Android / Web:** Android apps link against Bionic (or static without
  Bionic for console builds); Web programs import JS host functions through
  `OS_Web`.

`#changes_nothing` on a foreign declaration permits its read-only calls
inside interpolation. On a procedure with a body it is a checked claim;
its system calls are trusted as reads. It does not make foreign calls pure
or allow them to run while compiling. `#exits` on a procedure or foreign
declaration states that the call never returns (so code after it is
unreachable and control-flow checks do not expect a return value).

The Intrinsics module provides compiler-recognized operations across the
native backend, LLVM, and interpreter. User code imports it rather than
declaring `#intrinsic` procedures. Inline assembly is not provided.
DLL exports with `#export` are future work, not an available language
feature.
