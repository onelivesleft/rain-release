# 'rain style

How 'rain code here is written, for agents (and people) writing it. The
compiler holds code to the Layout section (below), and to the rules whose
bullets say so; the rest it doesn't check, as they're about how code reads.
With `-human` (as in an editor) it says nothing of the layout or of most of
those rules, as code being typed is its writer's: only what the language
itself needs stays an error (several results named, a `with` first in its
block, a collection's `for` naming its element, a shader's `break`
leaving only its own loop), and an unread local a warning. Without it, what
it can surely put right it does, in the program's own files as it compiles
them (AGENTS.md's Reading errors). See
[AGENTS.md](AGENTS.md) for using the compiler, and [docs/language.md](docs/language.md)
for the language.

## Values

- **Prefer immutables.** A value worked out in steps gets a new name at
  each step, so every name means one thing:

  ```
  width := right - left
  padded := width + 2 * margin
  ```

  rather than `*width := right - left` followed by `width += 2 * margin`.
  What branches decide is given by the branches' code, `scale := if retina
  then 2.0 else 1.0` or a `{ }` block whose ways through end with values,
  rather than a mutable set in each. A mutable is right for what changes in
  a loop (a counter, a total).
- **References over pointers.** To change the caller's value, take a `*`
  parameter (`p: *Player`); to change elements, use `for *x: list` or a
  `[] *T`. A `^` pointer is unchecked: it can be null, the region checks
  can't follow it, and writing through it can reach anything. Use one only
  where nothing else will do (a C or OS API, things that point at each
  other), and keep it inside a procedure or module rather than in an
  interface where you can.
- **`[] T` unless you write through it.** A view that only reads is a
  `[] T`; only a view that writes is a `[] *T`.
- **A loop done N times is `for 1 <= n`:** a range from 1 with no binding
  (`for 1 <= n`, not `for 0 < n`, and never the count alone, `for n`, which
  is an error): with no counter only the count matters, and `1 <= n` reads
  as n times by rain's rule or as maths. A range's `for` with no use for
  its index leaves the binding out (`for 2 <= n`, not `for _: 2 <= n`); a
  collection's always binds its element, and one done once for each item
  without using it counts instead (`for 1 <= items.count`, not `for _:
  items`), but over a `#for` procedure's call, which has no count, discards
  it (`for _: lines(text)`). A loop that uses its index counts as the index
  wants it (`for i: 0 < items.count`), and one named for its breaks binds
  its counter (`for tries: 1 <= 4`). (The compiler holds code to this: `for
  n` is an error whose fix is `for 1 <= n`, with `-human` too; `for 0 < n`,
  or with `_:`, is one whose fix is `for 1 <= n`; a counter nothing reads,
  or another range's `_:`, is one whose fix leaves it out (`for 1 <= n`, or
  `for 2 < n` for another range); a collection's `for` with no binding, one
  whose fix names its element (`for item: items`); and an element nothing
  reads, nor its index, or a collection's `_:`, one whose fix is `for 1 <=
  items.count`. A counter or element a `break` or `continue` names is
  read.)
- **A loop with no condition is `loop`,** never `while true`: `loop {
  ... }`, with its label `loop retry: { ... }`. It says at its start that
  what ends it is inside. (The compiler holds code to this, and its fix
  writes the `loop`, the label kept.)
- **A `break` or `continue` inside more than one loop names its loop**
  (`continue row`, `break tries`), the innermost too, so which loop it
  leaves is read, not counted out from the braces. One inside a single loop
  needn't. A `while` or `loop` is named by its label (`while scan: i < n`,
  `loop retry:`), a `for` by its binding (`for tries: 1 <= 4`, which naming
  uses). (The compiler holds code to this, counting its own procedure's
  loops, as a nested procedure's or a deferred statement's start afresh:
  the fix names the loop where it has a name, and where it has none the
  error says how to give it one.) A shader's `break` or `continue` leaves
  only its own loop, as GLSL's and the others' do: to leave an outer one,
  set a flag, leave the inner loop, and test the flag after it. (The
  compiler holds shaders to this, with `-human` too.)
- **A `#swizzles` struct's field by its own name, letters for several.**
  Write `size.width = 3`, `c.a`, not `size.x = 3`, so a letter appears
  alone only where the struct's own names are letters (`v.x`); swizzles
  are for several at once, `size.yx`, `c.rgb * c.a`. Mark a struct
  `#swizzles` only when it is a vector (a position, a size, a colour), so
  `.xy` never surprises on a record that happens to hold two numbers. (The
  compiler holds code to this: a lone letter for a field with a name of its
  own is an error whose fix writes the name; where the names are letters,
  either set's is the field, `colour.a` a `Vector4`'s `w`.)
- **An array indexed by an enum names its keys** in a literal, one a line
  when they don't fit on one:

  ```
  TEXTURE_PATHS :: [Texture] string⟦
      MATERIALS: "textures/materials-v1.png",
      CONTROL: "textures/control-metal-v1.png",
  ⟧
  ```

  rather than the values in the enum's order. Each value is read beside the
  key it goes with, and an enum's values reordered or one added between two
  can't move a value onto the wrong key unnoticed. (The compiler holds
  literals to this: by position is an error, and a closed enum's every key
  is named, `CONTROL: ⦃⦄` for one that's its default; a `#partial` enum's
  may be left out.)
- **Fail states, not sentinels.** "Not found" is `[absent]`, not a -1 or
  a null the caller has to remember to check.
- **A fail state says what happened,** never with `not_` or `no_`, so a
  check reads plainly: `is not absent`, not `is not not_found`. The ones
  in use are `absent` (a file, key, needle, program or variable that isn't
  there), `invalid` (text that isn't a number or a time), `full` (no room
  left), `empty`, `mismatch`, `out_of_files`, `ended`, `stale` and
  `too_big`, beside `os_error`. The compiler rejects a `not_` or `no_`
  name, and suggests the usual one.
- **`try_` for a failing twin.** When a procedure faults on what's
  usually a mistake, and the same thing can also be a real outcome, the
  version that fails instead is `try_` and the name: `overwrite` faults
  when the items don't fit, and `try_overwrite` fails with `full`. A
  procedure with no faulting twin fails under its plain name
  (`first_index`).
- **Only what happens is written.** When a call's failing needs nothing
  done, say so in the `if`: `if at := text.first_index(":") is not absent
  { end = at }`, not an empty `else if absent { }`. So too with
  a body of several lines:
  ```
  if given := params.member("protocolVersion") is not absent {
      if given is text { version = text }
  }
  ```
  (The compiler holds code to this: an `if` over a call that can fail with
  an empty `else if` for every fail state it handles is an error whose fix
  is `is not`, an empty `else` after an `is not`'s block goes, and an empty
  block after `is`, or an `if` whose every block is empty, is a case of
  `_`, `if f() is { case absent: _ }`. A `with`'s empty `else if` is let
  be, as a `with` has no `is not`.)
- **Which form for a call that can fail:**
  ```
  // Only success matters:
  if bar := foo() is not fail1 or fail2 or fail3 {
      ...
  }

  // Success, and the same for every fail state:
  if bar := foo() {
      ...
  }
  else if fail1 or fail2 or fail3 {
      ...
  }

  // Success, and different things for different fail states:
  if bar := foo() {
      ...
  }
  else if fail1 or fail2 {
      ...
  }
  else if fail3 {
      ...
  }

  // Success, and some fail states need nothing (or their code is long):
  if bar := foo() is {
      case fail1, fail2:
          ...
      case fail3: _
  }
  else {
      ...
  }

  // Nothing particular on success but carrying on:
  if bar := foo() is fail1 {
      ...
  }
  else if fail2 or fail3 {
      ...
  }

  // Nothing particular on success, and some fail states need nothing:
  if bar := foo() is {
      case fail1, fail2:
          ...
      case fail3: _
  }
  ```
  So the switch is for when you'd write `is not fail1 or fail2` but can't,
  because fail3 needs something done: never an empty `else if fail { }`.
  (The compiler holds code to this too: an empty `else if` beside one that
  does something, or an empty block after `is` beside an `else if` that
  does, is an error that says the switch.)
- **A fallback where it fails.** When a result is wanted after the `if`
  whatever happens, the blocks the fail states reach assign it: `if size :=
  file_size(path) is os_error { size = 0 }`, then `size`. That's shorter
  than a variable set only on success (`*size: i64 = 0`, then `if found :=
  file_size(path) { size = found }`), which still works and needn't be
  changed. A case of `_` gives nothing a value, so it's for a fail state
  whose names aren't used after the `if`.
- **The failure first, when it leaves.** When every fail state leaves
  (`return`, `fail:`, `break`, `continue`) and success carries on, the `if`
  tests for the failure with `is` and leaves, and what success does follows
  it, at the block's level, using the names it bound:
  ```
  if made := Draw.create_canvas(size) is os_error
      return false

  kept.canvas = made
  kept.made = true
  ```
  not `if made := Draw.create_canvas(size) { kept.canvas = made } else if
  os_error { return false }`. The bound names are the enclosing block's, so
  they're there after the `if`, and the jump starts its line. Fail states
  that leave in different ways are `is a { ... } else if b { ... }`. (The
  compiler holds code to this, and its fix rewrites the `if`, for one that's
  a statement of a block, not a `with`'s. Not where success's statements
  can't move out: a `defer`, `with` or `#if` of its own would end later, a
  value it ends with would be the outer block's, and a name it declares
  mustn't be one declared again after the `if`. A success that always
  leaves too isn't this rule's.)
- **Each way out says what it gives.** When a call's success returns and
  its failing returns something else, both are in the `if`, so nothing
  falls through an empty branch to a `return` after it:
  ```
  if entry := File.file_info(path) {
      return ⦃true, entry.size, entry.modified⦄
  }
  else if absent or os_error {
      return ⦃⦄
  }
  ```
  The checker sees that the chain names every way out, so no `return`
  follows it.
- **Include a failure's value when asserting.** When a fail state leads to
  an assert and the state carries a value, include that value in the assert
  message, so the failure says what went wrong: `if save() is os_error {
  assert(false, "can't save: «os_error»") }`.
- **Pass a failure on with its name alone.** Where a callee's state is the
  procedure's own, same name and type, `fail: os_error` passes it on
  (`if n := OS.read(file, chunk) is os_error`, then `fail: os_error` on the
  line after), rather than `fail: os_error = os_error`, which still works
  and needn't be changed. A value of its own, or one converted, is written
  in full.
- **Several results are named,** each saying what it is (`-> width: f32,
  height: f32`, not `-> f32, f32`), and set on every way out, with its
  starting value written (`count = 0` before the loop that adds). One
  result may be named or not: named where the body builds it up or fails
  part-way (`-> count: i64`, set down the procedure), or returned unnamed
  (`-> string`, `return name`). (The compiler holds code to the several,
  a procedure's or a procedure type's: results not all named are an error,
  with `-human` too, as it's the language's syntax, and its message writes
  them named, keeping the names given and `name1`, `name2` for the others,
  as what each is isn't known.)
- **A switch for one value against constants**, not a chain of `if`s or
  `else if`s on it: `return if c is { case "int": "i32"; case "long",
  "long long": "i64"; case: "" }`, or a statement switch, `if key is {
  case .HOME: value = low ... case: _ }`. Each value is tested once (a chain
  tests every `if`, and the last match wins), a value given in two cases
  is an error, and the switch gives a `return` or a declaration its value
  straight. Several values share a case (`case .LEFT, .DOWN:`), as nothing
  falls through, all on its line. A short case is one line, its body after
  its colon (`case .HOME: value = low`, and `case .FOO: _` for one that
  does nothing: no case is empty); a longer one's body goes on the lines
  under it, a step in from its `case`:
  ```
  if x is {
      case .FOO: _
      case .BAR, .BAZ:
          ...
  }
  ```
  A chain is for tests of different things, and for one or two values
  picked out of a closed enum (`if kind == .LIFE_UP or kind == .LIFE_DOWN`,
  `if kind == .POISON { ... } else { ... }`), which a switch would have to
  follow with every other value named. (The compiler holds code to this
  for two `if`s or more that each test one value with `==` (or an `or` of
  them) and three values or more between them,
  `if k == .A or k == .B { ... } else if k == .C { ... }`, an `if` and its
  `else if`s or `if`s one after another whose bodies don't change it, and
  its fix writes the switch, each `or`'s values a case's. One `if` is let
  be, whatever its `or` tests. Not where a switch can't be: a float, a union or flags, or a
  constant given twice; nor for `if`s beside one that tests the value with
  more besides, `if a == "--find" and more`, a ladder of tests of different
  things.)
- **A declaration with one setting is one line:** `Spacewar :: program {
  rain: "0.1.0" }`, not its braces on lines of their own. A script needs no
  name: `program { rain: "0.1.0" }`.
- **A program's `rain:` comes first** in its declaration, before its other
  settings and its presets: the first thing it says is the rain it's
  written for. (The compiler holds code to this, and its fix moves the
  setting there, with the comment lines above it.)

## Memory

- A place in an arena is a declaration: `*p: Player in scratch`,
  `*bytes: [n] u8 in #arena`. There's no `new`, and no calling `allocate`.
- **What a procedure makes for itself goes in scratch,** and only what it
  gives back goes in the caller's arena (the current one, `#arena`). The
  caller chose where its result lives, and anything else made there stays
  as long as that arena does: in the global arena, which is never reset,
  for the whole run. So `with scratch.rewind()` at the top, then
  `` `scratch `` for each temporary: a list built and thrown away, a path
  joined to open a file, a wide string for a system call, a result of
  another call used only here. A caller that throws a result away gives the
  call `` `scratch `` too.
  - The caller's arena may be scratch itself, so a rewind can't cover
    where the result is made: when the result is made after the
    temporaries, put them in a block of their own,
    `with scratch.rewind() { ... }`, or in an arena of the procedure's own
    (`*work := arena()`, then `` `work ``), released as it returns.
  - A `with` with no block of its own goes first in its block (after other
    `with`s), so it covers the whole block; one that should start later,
    after a guard (`if n == 0 then return`), takes a block:
    `with scratch.rewind() { ... }`, holding the rest. (The compiler holds
    code to this, a case's body's as well, and with `-human` too, and its
    fix gives the `with` a block holding the rest.)
  - An object a binding makes and its release are a `with`, not a create
    then a `defer`: `with texture := device.create_texture_2d(desc, null) {
    ... } else if com_error { ... }`. Several made one after another are
    one `with`, a comma between each, with what they need (descriptions,
    compiled code) made before it, and one
    `else if` for each fail state. A `defer` stays for what has no `with`
    form (an object from an array, a raw call's) and for what isn't a
    release.
  - A `#pure` procedure can't name scratch (it's a global): it uses an
    arena of its own, or a place on the stack.
  - A checked call whose memory is only for here takes the backtick on its
    call, `` if x := `scratch f() { ... } else if absent { ... } ``: its
    allocations (so `x`, used after the `if` too) are scratch's, and the
    body's go where they otherwise would. Not the whole `if` in
    `` `scratch { ... } `` when its blocks make nothing, as the block then
    says no more than the backtick; when they make temporaries, the block
    is right, as it puts them in scratch too, a block of their own (above).
    A call whose several results are declared together takes it the same
    way, `` size, pixels := `scratch code.to_pixels(scale: 8) ``, and so
    does a `with`'s, `` with x := `scratch open_thing(path) { ... } else
    if os_error { ... } ``, its block's and its end's going where they
    otherwise would. (The
    compiler holds code to this: a `` `scratch `` block whose one statement
    is an `if` over a call that can fail, whose blocks make nothing (no
    call, no text with `«»`, no array sized as it runs), is an error whose
    fix moves the backtick onto the call. Another arena's block is let be,
    as what its blocks make may be meant to be kept there.)
  - An assignment whose value (or key) is made in another arena takes the
    backtick itself, `` `global names[id] = "«a» «b»" ``, not a block with
    only it in, `` `global { names[id] = ... } ``.
  - **A loop's body is a scope of its own** (and each copy of an
    `#unroll`'s): what it makes each time round goes in scratch too, with
    `with scratch.rewind()` at the top of the body (a rewind costs
    nothing, so there's no point saving it for later), or in an arena made
    in the body (`*attempt := arena()`), unless it's given to something
    declared outside the loop. What an `if`, a case or a bare block in it
    makes is the loop's (or, outside a loop, the procedure's). The compiler
    checks this: memory nothing refers to once its loop's time round (or
    its procedure) ends is a leak, an error.
- **A `[..]` for what grows.** Each reserves its arena's `reserve_size` of
  address space as it first grows (unless it has a `max_count`): 64 MB in
  scratch, which is quick, and 2 GB in other arenas, which takes
  milliseconds once many are kept. So a temporary `[..]` goes in
  scratch, as above. When the size is known,
  make a place instead (`*bytes: [n] u8 in #arena`), as a result whose
  size is known should be; or build into one `[..]` that lasts, keeping
  views of what's in it (they stay good as it grows).
  - **Many small arrays that are kept** (a table of lists, a tree's
    children) go in an arena of their own with a small `reserve_size`,
    `*lists := arena(reserve_size: 64 * 1024)`, grown with `` `lists ``.
    One array that needs more than 2 GB says how many it holds where it's
    declared, `⦃max_count: n⦄`.
- **Text is built in a `String.Builder`,** never in a `[..] u8`, which is
  bytes: `*out: String.Builder`, `out.add(...)` (interpolated text goes
  straight in), `out.add_byte(c)`, then `out.build_and_reset()`, the text
  in the current arena in one piece. A procedure that writes text takes
  `out: *String.Builder`; one that gives text builds it and returns
  `out.build_and_reset()`; a file is written from it whole,
  `File.write_file(path, out)`. Its chunks are in scratch, so it needs no
  rewind, and it lasts no longer: text kept across scratch's reset (a
  frame's), or in a global, is a `[..] u8` of bytes, `list.append([] u8'text)`.

## Procedures and modules

- **Names:** `snake_case` for procedures, variables, parameters, named
  results, fields, variants and libraries; `Capitalized_Snake` for types,
  interfaces, shaders and a module an `#import` names (`Window_Handle`,
  `Exit_Reason`, `OS_Error`: each word starts with a capital);
  `UPPER_SNAKE` for constants, those declared in a procedure too, and enum
  members. Words spelled out (`procedure`, not `proc`). (The compiler holds
  code to the cases: a declaration that breaks its kind's is an error whose
  fix renames it and every use. A field whose name is data keeps that in a
  note, `line_count ⌈json: "lineCount"⌋`. Names the program doesn't choose
  keep theirs: C's (`#foreign` and `#c`, and a binding file's types,
  constants and globals), generated code's and `#insert`'s, and a lane
  type named as the language's are (Wide's `i32x4`); so do a struct's
  parameters (`T: Type`) and `$` parameters, whose case says which they
  are.)
- A procedure is named for what it does to its first parameter, so it
  reads as a dot call: `text.to_utf16()`, `key.label()`, `list.add(x)`.
  Types handled alike are overloads of one name, not a name each (no
  `utf16_from_utf8`).
- **Two blank lines above and below a program, module or shader
  declaration**, on one line or many (a one-line `Spacewar :: program {
  rain: "0.1.0" }` too), so it stands apart: from a file's preamble (the
  comments at its top: what it is, a test's headers) and from what follows
  it. A shader's own comment sits on it, the two blank lines above that.
  None at a file's start or end. A shader declared on one line is the
  exception: it sits on the line above the constant it makes, the pair a
  group like any other:
  ```
  Groove :: shader { vertex: Draw.quad_place; fragment: groove_shade }
  GROOVE :: Groove(Draw.SHADER_TARGET)

  Drum :: shader { vertex: Draw.quad_place; fragment: drum_shade }
  DRUM :: Drum(Draw.SHADER_TARGET)
  ```
- **A module's interface comes first:** its file starts with its block,
  `File :: module { ... }`, holding its declarations, each with a comment
  saying what it does, what it gives and how it fails; then its `#include`s,
  bodies and private declarations follow the block. Mark an interface
  procedure `#pure` when it is. An `#import` the interface uses goes in
  the block, and one only the code uses goes after it. (The compiler holds
  a module's own file to this: an `#import` in the block that none of its
  declarations name (nor use a `#global` or `#extensible` name of), or one
  after it that they do, is an error whose fix moves it, but where it's in
  an `#if`, which moves with it by hand.)
- **Call a module's procedure as a dot call** when it reads as one
  (`text.split(",")`, `names.merge_sort()`), and with the module's name
  otherwise (`File.read_file(path)`, `System.run("git", "status")`).
- **Alias a type that's cumbersome to write.** When a module's type is
  written often enough to get in the way (`Math.Vector3⟨f32⟩`), name it once
  in the program's main file (a module's own, in a module), `Vector3 ::
  #alias Math.Vector3⟨f32⟩`, and write that. The alias says where the type
  comes from; a module's names stay written with its name everywhere else.
- **A compared literal doesn't name its type.** What it's compared with has
  one, and the literal takes it: `p == ⦃1, 2⦄`, not `p == Pair⦃1, 2⦄`, and
  `columns == ⟦⟧`, not `columns == [COUNT] i64⟦⟧`. Of two literals compared,
  one names it. (The compiler holds code to this for `==` and `!=`, and its
  fix takes the type off. It's let be where leaving it out would mean
  something else or nothing: a type with an `operator==` for each of two
  types, an enum's value beside one of an enum narrowed from it; and in a
  polymorphic procedure, whose types are whichever its call gives.)
- **Name an optional argument** when more than one optional parameter
  could take it (`split(text, ",", skip_empty: true)`, not a bare `true`
  that reads as whichever comes first): a positional argument goes to the
  first that fits, so naming it says which, and a parameter added or
  retyped later can't move it. (The compiler holds code to this: an
  argument by place to a defaulted parameter of a procedure with more than
  one is an error whose fix names it, and those by place after it; a `..`
  parameter isn't optional, a dot call's receiver is its own, and C's
  procedures, `#foreign` and `#c`, are called by place.)
- **No C runtime.** Modules call the operating system directly (kernel32
  and the like); nothing uses ucrt, msvcrt or another C library. Only a
  `#libc` module may (`Raylib :: #libc module { ... }`, the one so far:
  raylib and GLFW are written on it); in any other it's an error. A
  program may too, but only by saying so on its declaration, `My_Tool ::
  #libc program { rain: "0.1.0" }`.
- **A C library is bound as OS_Windows binds Win32.** Its declarations
  are private, in a file of their own, under the library's own names,
  types and parameter names, with its structs laid out as C has them, so
  its documentation applies as written. The interface is a 'rain procedure
  for each call a program needs, named after it in `snake_case` without
  the library's prefix (and without Get, W or Ex, but where the library
  pairs Get with Set, as GL and raylib do: `get_mouse_position` beside
  `set_mouse_position`), reading as a dot call on its first parameter, and
  saying in its comment which call it wraps (or, where every one is named
  for its call, as raylib's are, the module's comment saying so once).
  A library with no prefix on its names (raylib) has the interface declare
  its types, as C lays them out, and the raw file use those.
  Text is UTF-8 strings; what C gives back through a pointer is a result,
  and a pointer with a count a view; handles are distinct types; groups of
  constants are enums, or enum flags for bits that combine; a failure that
  is a real outcome is a fail state with the library's error, taken at
  once. Only the calls programs use are wrapped; more come as they're
  needed. A generator under tools/ names what it binds by
  tools/bind/naming.rain's one rule, so modules agree (a dimension is a
  word of its own: `create_texture_2d`, `Texture_2D`, `Extent_2D`; a name
  'rain keeps gets `_value`), and what it shares with the others (splicing
  a module's block, pinned downloads, clang, a Khronos registry, building a
  C library) is tools/bind's too. Its layout tests are tools/bind/layout.rain's
  one form: each struct's size, alignment and field count, and each field's
  offset and size, as C's, every assert naming what of C's it holds to.
- **What reads a format into values reads it into the program's own struct
  too.** Beside what gives the text's parts as they are (`parse_json(text)`,
  `parse_rows(text)`, `parse_xml(text)`), a module has the same with a type,
  `parse_json(text, T) [bad_json, mismatch: string]`: fields by their names, a
  note of the format's own name for one called something else there
  (`⌈json: "full_name"⌋`), `⌈skip⌋` for one it doesn't hold, and `mismatch`
  saying where a value isn't its field's type, and why. Never a value made up
  for one that doesn't fit. A value written as text is read by String's
  `parse_value`, so each format takes the same ones.
- **A module's examples are its own,** in an `examples` folder in its
  folder (`modules/GL/examples/triangle.rain`): small programs that show
  it at work, each saying how to run it, and kept building (`-check:all`
  them after changing the module).
- **A library's built files go together,** every system's in one folder
  of its module's, not split by system: `modules/Raylib/lib/raylib.lib`
  beside `modules/Raylib/lib/raylib.a`, declared once as `raylib ::
  #static_library "lib/raylib"`, which takes the system's own extension.
- **`#if` only for code that isn't valid everywhere:** another system's
  calls (`#if #program.os == .LINUX`), or code only some types support in a
  polymorphic procedure. A setting, a debug flag or a size is an `if`, even
  on a constant: both branches stay checked, and only the one that runs is
  built.
- **`#inline` where a profile points,** not by guess: a call `-profile`
  shows is hot (its callee's own time large, the call in a loop), then
  `-compare` with the run before to see it paid. Never on every call of a
  procedure (that's the optimizer's to judge), and never to make a
  procedure's code shorter or longer.
- **Comments** are plain sentences. On a declaration, what it's for; in a
  body, why, not what. A name a comment gives in backticks (`` `count` ``,
  `` `view.zoom` ``) is checked against what's in scope there, so backtick
  the names a reader should be able to find, and leave the backticks off
  text that isn't one.

## Layout

The layout is plain, and there's one of it: so code reads the same in any
editor, with no highlighting, and a change touches only its own lines.
What an editor can show better it shows as its user likes (nephos lines up
columns, splits a long line, joins a short block, adds or leaves out blank lines, and
puts braces, cases and spaces where they're wanted), and the file stays as
below. The compiler holds code to it: once a program checks with no other error, each stretch
of a file's lines that isn't laid out so is laid out in the program's own
files, and in any other an error, whose fix does it (`rain -canonical
file.rain` prints the file laid out). With `-human`
(and in an editor) it's nothing at all, as code being typed is its
writer's. Rain_Lang's `canonical` is the same layout, in 'rain.

- Four spaces to indent; LF line endings only; no spaces or tabs at a
  line's end, and a line ending after the last line.
- **A block over several lines indents what's in it** a level, a file's
  own `#if` too, and its `}` is on a line of its own, at the level of the
  line that opened it. A switch's cases are a level in, and a long case's
  body a level past its `case`.
- **One statement to a line, and a statement on one line:** it's never
  split partway to keep it short, as a line has no limit to its length (an
  editor wraps a long one as it shows it), but for a jump after a long
  condition (below). A block on one line may hold two short statements, a
  `;` between, as the line is still one statement, the `if`: `if ready {
  count += 1; total += 10 }`. No line ends with a `;`. A bracket's items
  are all on its line, or each on a line of its own, a level in, each with
  a comma after it (the last too), and the bracket closing on a line of
  its own:
  ```
  TEXTURE_PATHS :: [Texture] string⟦
      MATERIALS: "textures/materials-v1.png",
      CONTROL: "textures/control-metal-v1.png",
  ⟧
  ```
  An enum's members are on its line, a `;` between, when there are five at
  most and the line ends by column 80 (`Side :: enum u8 { LEFT; RIGHT; TOP;
  BOTTOM }`), or, for one in brackets (a parameter's type), five at most
  however long its line; otherwise one to a line, with no `;`. A switch's catch-all
  `case:` is its last.
- **A here-string's end token is its contents' language, in lower case**
  (`#"html` ... `html"#`, `#"json`, `#"glsl`, `#"http`), so an editor shows
  what's in it as that language; text in none is `#"text`. Never `END`.
- **One space between tokens**, but none inside a bracket (`f(a, b)`,
  `a[i]`, `⦃1, 2⦄`); before a `,`, a `;` or a declaration's `:` (`x:
  i64`, `name: value`); after a unary operator (`-x`, `!done`, `*count`,
  `^p`); either side of a member's `.` (`a.b`), a cast's `'` (`f32'x`) or
  a slice's `:` (`a[i:j]`); or before the bracket of a call, an index or a
  typed literal (`f(x)`, `a[i]`, `[] string⟦"a"⟧`). A procedure's
  parameters follow a space (`f :: (x: i64)`,
  `write :: #global (text: string)`), a struct's don't (`Pair ::
  struct⟨T: Type⟩`), and a typed constant's colons are spaced as
  `::` is (`WAIT_NS : i64 : 100`). A block on one line has a space inside
  each brace (`if c { a }`); an empty one is `{ }`.
- **Nothing's lined up in columns:** one space before a trailing comment,
  and after a name, never more. An editor lines up what's on lines
  together as it shows them, padding after the operator (`b ::   2`), so a
  search for `b ::` still finds it.
- A hex number's digits are capitals, after a small `x` (`0xFF00`). A
  long number's `_`s are the author's, where they help it read
  (`100_000_000`, but a port's `65535`).
- **Blank lines:** at most one together (but the two around a program,
  module or shader declaration, above), and none just inside a block's
  braces. A declaration over several lines has one above it (above its
  comment) and one after it; one-line declarations of a kind may sit
  together. In a body, lines that do one
  thing together are a group, with a blank line after it: a comment line
  starts one (a blank line above it, but under another comment line), and
  so does what follows a statement over several lines that ends a block,
  and what follows a `with` with no block of its own (`with
  scratch.rewind()`, which lasts to its block's end), or the last of several
  together.
- **`if c then statement`** for one statement and no `else`, never `if c {
  statement }`.
- **A jump an `if` controls** (`return`, `fail:`, `continue`, `break`)
  follows `then` when the condition is one test of values (names, members,
  indexes and numbers, with no operator or cast): one bool, with at most
  one call (`if done`, `if !found`, `if !rows[i].hidden`, `if !inside(c,
  points)`), or one comparison with no call in it (`if n == 0`, `if total
  > LIMIT`, `if a.count != -1`). Any other condition (`if count(rows) ==
  0`, `if file.read() is os_error`, `if edge(a, points[(i + 1) % n])`, `if
  f32'ring * step >= best`, `if a and b`) puts the jump on the next line,
  indented, with no `then`, so it stands out at the start of its line; so
  does a `return` of more than one name or value (`return false`, `return
  found`, `return -1`, `return .NONE` and `return ⦃0, 0, 0, 0⦄`, a literal
  of them, follow `then`; `return Part.blank`, `return a + b` and `return
  if … then … else …` don't). An
  `else` with a jump in its block on its line starts its own line, so the
  jump isn't far along a line. Either way a blank line follows it, but jumps after `then`
  sit together, the blank line after the last of them; a `return` on a
  line of its own has a blank line above it, but not when it and one
  statement are its block (`if !active {`, `sweep = 0.5`, `return`, `}`);
  and so does an `unreachable`
  naming a fail state, after whichever jump comes before it, a `return` or
  a `fail:` (none of these just inside a block's braces):
  ```
  count_rows :: (rows: [] Row -> count: i64) [failed] {
      count = 0
      for row: rows {
          if row.hidden then continue
          if row.last then break
          if row.broken then fail: failed

          if row.cells.count != 2 or row.cells[0] != 3 or row.cells[1] != 4
              continue

          count += 1
      }

      return
  }

  lines :: (text: string -> count: i64) [os_error: OS_Error] {
      count = text.count_of("\n")

      return

      unreachable os_error
  }
  ```
- **`else` starts its own line**, not after the `}` that ends the block
  before it:
  ```
  if foo {
      ...
  }
  else if bar {
      ...
  }
  else {
      ...
  }
  ```
  An `if` written on one line keeps its `else` there: `if c { a } else { b
  }`.
- **An `if`'s parts are all over lines, or all on one:** where any part of
  an `if`, `else if`, `else` chain takes several lines, each of the others
  is a block over lines too, never one with its statement beside its
  condition:
  ```
  if Audio.start() is os_error or unsupported {
      echo("No audio output available")
  }
  else {
      s^.audio_on = true
      s^.sound = soundcheck()
  }
  ```
  So too an `#if`'s, a `with`'s and its `else if`s', and a value's `if`
  with a block over lines. An empty block stays `{ }`. Parts that are each
  on one line stay so, one under another (`if a then b()`, `else if c then
  d()`).
- **Comments** are `//` and one space, never `/* */`. A comment's lines
  end by column 80, a paragraph that runs past refilled (code has no limit,
  but prose reads worst long in a plain editor); a line that starts with a
  label, a word or two in small letters and a colon (a test's `// expect
  error: ...`), is left as it's written.
- **A section's heading** is a line of 32 slashes, then the heading as a
  comment, with a blank line before the slashes and after the heading:
  ```
  ////////////////////////////////
  // Drawing
  ```
- **A file's `#import`s** are together after its program declaration (a
  module's interface's in its block), one to a line, sorted by name, with a
  blank line after them.
- **A file's `#include`s** are together after its `#import`s, one to a
  line, sorted by path, with a blank line after them.
- **`main` is last in its file**, what it calls above it.
