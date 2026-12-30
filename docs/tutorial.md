# Learn 'rain by building an expense ledger

This tutorial teaches modern 'rain from scratch. Over nine short steps you will
build `ledger`, a fast command-line expense analyzer that parses files, groups
spending by category, handles bad input cleanly, parses CLI flags with
`Arguments`, and ships with built-in unit and property tests — finishing with a
standalone JSON example and release builds.

No prior 'rain experience is needed. Steps 1–7 are complete programs — replace
your file (`ledger.rain`) with each step as you go. Step 8 adds `#test`
procedures above `main`, and Step 9 is a short standalone JSON demo. Keep files
encoded as **UTF-8 with LF line endings**.

Commands below show Windows PowerShell (`.\bin\rain.exe`); on Linux and macOS,
use `./bin/rain-linux` or `./bin/rain-macos` instead. The compilers come built:
see [Getting started](getting-started.md).

## 1. Run your first program

Save this as `ledger.rain`:

<!-- rain-example: program -->
```rain
program { rain: "0.1.0" }


#import Console

main :: () {
    echo("Ledger ready.")
}
```

Run it:

```powershell
.\bin\rain.exe -run ledger.rain
```

`-run` compiles your program into rain's build cache, leaves no extra files
beside your source, and runs it immediately. Run the same command again with no
edits and it reuses the cached binary without recompiling.

- `program { rain: "0.1.0" }` says the version of rain the program is written
  for. The steps after this one leave it out: rain adds it to your file as it
  builds it.
- `#import Console` imports the Console module. Most module names are qualified
  (`String.trim`), while Console's `echo`, `write`, and `read_line` are
  `#global` and written bare.
- `::` introduces a compile-time definition (a procedure, constant, or type).
- `main :: () { ... }` is the entry point. Returning from `main` exits the
  program cleanly.

> **Style tip:** By default, the compiler checks [STYLE.md](../STYLE.md)'s
> canonical layout, automatically rewrites certain layout/style fixes into your
> program's own files in place, and rejects unused locals. Pass `-fixes:given`
> to report style fixes without modifying files, pass `-human`
> (`.\bin\rain.exe -human -run ledger.rain`) while experimenting by hand to
> silence layout checks and turn unused-local errors into warnings, or run
> `.\bin\rain.exe -canonical ledger.rain` to print the canonical formatting.

## 2. Values, types, interpolation, and `if` expressions

<!-- rain-example: program -->
```rain
#import Console

BUDGET_CENTS :: 5000

main :: () {
    owner := "Ada"
    *spent: i64 = 1250
    spent += 680

    // Several values at once, and a simultaneous swap:
    *first, *second := 10, 25
    first, second = second, first

    dollars := f64'spent / 100.0
    status := if spent > BUDGET_CENTS then "over" else "within"
    echo("«owner» spent $«dollars, ⦃precision: 2⦄» («status» budget)")
    assert(first == 25 and second == 10)
}
```

Output:

```text
Ada spent $19.30 (within budget)
```

Key ideas:

- `BUDGET_CENTS :: 5000` is a compile-time constant.
- `owner := "Ada"` declares an **immutable** local with an inferred type
  (`string`). Prefix a name with `*` (`*spent: i64 = 1250`) only when it must
  change.
- Numeric types are explicit (`i64`, `u32`, `f64`, ...), and conversions are
  explicit too: `f64'spent` converts `spent` from `i64` to `f64` using the `'`
  cast operator (which also runtime-checks narrowing and float-to-integer
  conversions).
- `first, second = second, first` evaluates every right-hand value before
  assigning, so swaps need no temporary variable.
- Inside any string, `«expr»` interpolates a value, with optional `Format`
  fields after a comma (`⦃precision: 2⦄`).
- **Typing Unicode delimiters:** 'rain uses `« »` (interpolation), `⦃ ⦄`
  (structs), `⟦ ⟧` (arrays), and `⌈ ⌋` (notes). [nephos](../nephos/README.md) inserts paired delimiters automatically
  (other editors can be configured to do the same).
- There is no `?:` ternary operator. Instead, `if ... then ... else ...` (and
  switches and `{ ... }` blocks) produce values directly inside expressions.

## 3. Enums, structs, and exhaustive switches

Let's model an expense entry with a closed enum for categories and a struct for
each record:

<!-- rain-example: program -->
```rain
#import Console

Category :: enum {
    FOOD
    TRANSIT
    BOOKS
    OTHER
}

Entry :: struct {
    category: Category
    cents: i64
    note: string
}

category_name :: (category: Category -> string) {
    return if category is {
        case .FOOD: "food"
        case .TRANSIT: "transit"
        case .BOOKS: "books"
        case .OTHER: "other"
    }
}

main :: () {
    entries: [3] Entry = ⟦
        ⦃category: .FOOD, cents: 1250, note: "ramen"⦄,
        ⦃category: .TRANSIT, cents: 320, note: "train"⦄,
        ⦃category: .BOOKS, cents: 2400, note: "handbook"⦄,
    ⟧

    for entry: entries {
        echo("«category_name(entry.category)»: «entry.cents»c («entry.note»)")
    }
}
```

- Struct literals use `⦃ ⦄`; array literals use `⟦ ⟧`.
- When context gives the type, enum values shorten from `Category.FOOD` to
  `.FOOD`.
- `if category is { case ... }` is a switch expression — there is no
  fallthrough, and on a closed enum **every member must be named** (with no
  default `case:`). Add a new member to `Category` later and the compiler
  immediately points to every switch that needs updating.

**Try it:** Remove `case .OTHER: "other"` and compile. Read the error and its
suggested `fix:`.

## 4. Procedures, views, and enum-indexed arrays

Now summarize any number of entries into a `Summary` struct. Notice how
`[Category] i64` declares a fixed array indexed directly by a `Category` — its
size matches the enum and indexing needs no runtime bounds check:

<!-- rain-example: program -->
```rain
#import Console

Category :: enum {
    FOOD
    TRANSIT
    BOOKS
    OTHER
}

Entry :: struct {
    category: Category
    cents: i64
    note: string
}

Summary :: struct {
    count: i64
    total: i64
    by_category: [Category] i64
}

record :: (summary: *Summary, entry: Entry) {
    summary.count += 1
    summary.total += entry.cents
    summary.by_category[entry.category] += entry.cents
}

summarize :: (entries: [] Entry -> Summary) {
    *summary: Summary
    for entry: entries { record(summary, entry) }

    return summary
}

format_money :: (cents: i64 -> string) {
    dollars := cents / 100
    rem := cents % 100

    return "$«dollars».«rem, ⦃width: 2, pad: "0"⦄»"
}

main :: () {
    entries: [3] Entry = ⟦
        ⦃category: .FOOD, cents: 1250, note: "ramen"⦄,
        ⦃category: .TRANSIT, cents: 320, note: "train"⦄,
        ⦃category: .FOOD, cents: 680, note: "coffee"⦄,
    ⟧

    summary := summarize(entries)
    echo("«summary.count» entries, total «format_money(summary.total)»")
    for amount, category: summary.by_category {
        if amount > 0 then echo("  «category»: «format_money(amount)»")
    }
}
```

- The return type goes inside the parentheses after `->`.
- `[] Entry` is a read-only **view** — any fixed array (`[3] Entry`) or growing
  array (`[..] Entry`) can be passed as a view without copying elements.
- `summary: *Summary` is a writable reference parameter. The caller must pass a
  mutable value (such as the `*summary` local), with no extra marker at the call
  site.
- `*summary: Summary` starts zero-initialized (every field at its type's
  default).
- `for amount, category: summary.by_category` iterates an enum-indexed array
  yielding each element and its enum key.

## 5. Tagged unions and `is`

Suppose callers want to filter entries in different ways — all entries, one
category, or everything above a minimum amount. A `union` represents mutually
exclusive alternatives with type-safe payloads:

<!-- rain-example: program -->
```rain
#import Console

Category :: enum {
    FOOD
    TRANSIT
    BOOKS
    OTHER
}

Entry :: struct {
    category: Category
    cents: i64
}

Filter :: union {
    all
    category: Category
    at_least: i64
}

matches :: (entry: Entry, filter: Filter -> bool) {
    return if filter is {
        case all: true
        case category: entry.category == category
        case at_least: entry.cents >= at_least
    }
}

main :: () {
    lunch := Entry⦃category: .FOOD, cents: 1250⦄
    f: Filter = .at_least(1000)
    assert(matches(lunch, f))
    assert(f is not all)
    echo("Matched!")
}
```

- Inside `case at_least:`, the variant name `at_least` is bound to its `i64`
  payload.
- Outside an `if` branch, `f is all` evaluates directly to a `bool`.

## 6. Checked fail states (not exceptions)

Real input can be malformed. Rather than throwing exceptions or returning
magic `-1` codes, 'rain procedures list their expected **fail states** in
brackets after the signature, and every caller must handle them.

Notice also how `for part: line.split(",")` streams pieces directly from
`String`'s `#for` iterator with **zero heap allocation**:

<!-- rain-example: program -->
```rain
#import Console
#import String

Category :: enum {
    FOOD
    TRANSIT
    BOOKS
    OTHER
}

Entry :: struct {
    category: Category
    cents: i64
    note: string
}

parse_category :: (text: string -> Category) [bad_category] {
    return if text is {
        case "food": .FOOD
        case "transit": .TRANSIT
        case "books": .BOOKS
        case "other": .OTHER
        case: fail: bad_category
    }
}

parse_entry :: (line: string -> Entry) [bad_entry: string] {
    *fields: [3] string
    *count := 0
    for part: line.split(",") {
        if count == 3 then fail: bad_entry = "expected 'category, cents, note'"

        fields[count] = part.trim()
        count += 1
    }

    if count != 3 then fail: bad_entry = "expected 'category, cents, note'"

    if category := parse_category(fields[0]) is bad_category
        fail: bad_entry = "unknown category '«fields[0]»'"

    if cents := String.to_i64(fields[1]) is invalid or too_big
        fail: bad_entry = "invalid cents '«fields[1]»'"

    if cents <= 0 then fail: bad_entry = "cents must be positive"

    return ⦃category: category, cents: cents, note: fields[2]⦄
}

main :: () {
    if entry := parse_entry("food, 1250, ramen") {
        echo("Parsed «entry.note»: «entry.cents»c")
    }
    else if bad_entry {
        echo("Bad line: «bad_entry»")
    }
}
```

- `if cents := String.to_i64(fields[1]) is invalid or too_big` is an
  early-exit guard: because the failure branch leaves (`fail:`), `cents` is
  bound and usable in the rest of the enclosing block with no nested pyramid.
- Dot calls (`line.split(",")`, `part.trim()`) look up procedures across all
  imported modules automatically; qualified calls (`String.to_i64`) target one
  module directly.
- Discover any module's exact signatures and fail states at any time:

```powershell
.\bin\rain.exe -query:module String
.\bin\rain.exe -query:module File
```

## 7. Files, `Arguments`, and a complete CLI

Now combine file reading (`File.read_file`), declarative CLI parsing
(`Arguments` using field notes `⌈ ⌋`), and a `program { ... }` declaration into
the complete [docs/examples/ledger.rain](examples/ledger.rain):

<!-- rain-example: program -->
```rain
Ledger :: program {
    rain: "0.1.0"
    version: "0.1.0"

    debug {
        mode: .DEBUG
    }
    release {
        mode: .RELEASE
        optimization: .SPEED
    }
}


#import Arguments
#import Console
#import File
#import String

Category :: enum {
    FOOD
    TRANSIT
    BOOKS
    OTHER
}

Entry :: struct {
    category: Category
    cents: i64
    note: string
}

Summary :: struct {
    count: i64
    total: i64
    by_category: [Category] i64
}

Options :: struct {
    file: string ⌈positional, required, help: "expenses file to summarize (category, cents, note)"⌋
    min: i64 = 0 ⌈help: "only include entries of at least this many cents"⌋
    budget: i64 = 5000 ⌈help: "budget threshold in cents"⌋
}

category_name :: (category: Category -> string) {
    return if category is {
        case .FOOD: "food"
        case .TRANSIT: "transit"
        case .BOOKS: "books"
        case .OTHER: "other"
    }
}

parse_category :: (text: string -> Category) [bad_category] {
    return if text is {
        case "food": .FOOD
        case "transit": .TRANSIT
        case "books": .BOOKS
        case "other": .OTHER
        case: fail: bad_category
    }
}

parse_entry :: (line: string -> Entry) [bad_entry: string] {
    *fields: [3] string
    *count := 0
    for part: line.split(",") {
        if count == 3 then fail: bad_entry = "expected 'category, cents, note'"

        fields[count] = part.trim()
        count += 1
    }

    if count != 3 then fail: bad_entry = "expected 'category, cents, note'"

    if category := parse_category(fields[0]) is bad_category
        fail: bad_entry = "unknown category '«fields[0]»'"

    if cents := String.to_i64(fields[1]) is invalid or too_big
        fail: bad_entry = "invalid cents '«fields[1]»'"

    if cents <= 0 then fail: bad_entry = "cents must be positive"

    return ⦃category: category, cents: cents, note: fields[2]⦄
}

format_money :: (cents: i64 -> string) {
    dollars := cents / 100
    rem := cents % 100

    return "$«dollars».«rem, ⦃width: 2, pad: "0"⦄»"
}

summarize :: (text: string, min_cents: i64 = 0 -> Summary) [bad_input: string] {
    *summary: Summary
    for line, index: String.line_split(text) {
        trimmed := line.trim()
        if trimmed.count == 0 or trimmed.starts_with("#")
            continue

        if entry := parse_entry(trimmed) is bad_entry
            fail: bad_input = "line «index + 1»: «bad_entry»"

        if entry.cents < min_cents then continue

        summary.count += 1
        summary.total += entry.cents
        summary.by_category[entry.category] += entry.cents
    }

    return summary
}

main :: (args: [] string) [failed: string] {
    if options := args.parse(Options, about: "Summarize expenses by category.") is {
        case help:
            write(help)

            return
        case bad_arguments:
            fail: failed = bad_arguments
    }

    if contents := File.read_file(options.file) is {
        case absent: fail: failed = "File does not exist: «options.file»"
        case os_error: fail: failed = "Could not read file: «os_error»"
    }

    if summary := summarize(contents, options.min) is bad_input
        fail: failed = bad_input

    status := if summary.total > options.budget then "over budget" else "within budget"
    echo("«summary.count» entries, total «format_money(summary.total)» («status»)")
    for amount, category: summary.by_category {
        if amount > 0 then echo("  «category_name(category)»: «format_money(amount)»")
    }
}
```

Run it against the sample file [docs/examples/expenses.txt](examples/expenses.txt):

```powershell
.\bin\rain.exe -run docs/examples/ledger.rain docs/examples/expenses.txt
.\bin\rain.exe -run docs/examples/ledger.rain docs/examples/expenses.txt -min:500
.\bin\rain.exe -run docs/examples/ledger.rain -help
```

Output for the first command:

```text
5 entries, total $61.50 (over budget)
  food: $19.30
  transit: $3.20
  books: $24.00
  other: $15.00
```

- `Arguments.parse` reads `Options`'s fields and `⌈ ⌋` reflection notes at
  compile time — generating flag parsing, typo hints, and `-help` output
  automatically.
- Failing from `main` with a `string` detail prints the message to stderr and
  exits with a non-zero code.
- `File.read_file` allocates the file bytes in the current arena (`global` in
  `main`). `line_split`, `split`, and `trim` return read-only views into that
  buffer without copying every line.

## 8. Unit tests and generated property tests beside your code

Tests live right next to the procedures they check (or in a companion
`ledger.tests.rain` file) and are excluded from normal builds. Because
`parse_entry` and `summarize` are pure, their tests even execute inside the
compiler!

Add these tests to `ledger.rain` above `main` (per `STYLE.md`, `main` is last
in its file; already included in [docs/examples/ledger.rain](examples/ledger.rain)):

<!-- rain-example: ledger-tests -->
```rain
summarizes_ledger :: () #test {
    sample := "food, 1250, ramen\n\n# comment\ntransit, 320, bus\nfood, 680, coffee\n"
    if summary := summarize(sample) {
        assert(summary.count == 3)
        assert(summary.total == 2250)
        assert(summary.by_category[.FOOD] == 1930)
        assert(summary.by_category[.TRANSIT] == 320)
    }
    else if bad_input {
        assert(false, bad_input)
    }
}

rejects_bad_line :: () #test {
    if _ := summarize("food, 1250, ok\nfood, nope, bad\n") is bad_input {
        assert(bad_input == "line 2: invalid cents 'nope'")
    }
    else {
        assert(false, "expected bad_input")
    }
}

positive_amounts_round_trip :: (raw: u16) #test {
    cents := i64'raw + 1
    line := "food, «cents», item"
    if entry := parse_entry(line) {
        assert(entry.category == .FOOD and entry.cents == cents)
    }
    else if bad_entry {
        assert(false, bad_entry)
    }
}
```

Run them (and optionally check statement coverage):

```powershell
.\bin\rain.exe -test:docs/examples/ledger.rain -passes
.\bin\rain.exe -test:docs/examples/ledger.rain -coverage
```

Notice `positive_amounts_round_trip :: (raw: u16) #test`: a pure `#test` with
parameters automatically runs against generated inputs (100 cases by default,
adjustable with `-cases:n`), and shrinks any failing counterexample to a small
case.

## 9. Reading JSON, `#if`, and building for release

Need structured config or data? `Json.parse_json` returns a `Json_Value` union,
and `Json.each` lets you iterate object members directly with `for value, name:
object`:

<!-- rain-example: program -->
```rain
#import Console
#import Json
#import String

main :: () [failed: string] {
    raw := #"{"food": 3000, "books": 2500}"#
    if doc := Json.parse_json(raw) is bad_json
        fail: failed = "bad JSON at byte «bad_json.at»: «bad_json.why»"

    if doc is object {
        for value, name: object {
            if value is number {
                if limit := number.to_i64() is invalid or too_big
                    fail: failed = "bad limit for «name»"

                echo("Budget for «name»: «limit» cents")
            }
        }
    }
}
```

Two final habits that pay off immediately:

- **Ordinary `if` vs `#if`:** Use ordinary `if` whenever both branches are
  valid code (even on constants — the compiler checks both and drops the dead
  branch). Use `#if` only when selecting which code *exists* (e.g. `#if
  #program.os == .WINDOWS`, or type-specific code inside a `$T` generic). Run
  `.\bin\rain.exe -check:all ledger.rain` to verify every preset and `#if`
  branch without building.
- **`-release` vs `-publish`:** Run `.\bin\rain.exe -run -release ledger.rain
  ...` to test optimized release speed in the build cache; run `.\bin\rain.exe
  -publish ledger.rain` when ready to package into its `output_folder` (the
  main file's folder unless set in `program { ... }`) with notices and version
  tracking.

### Where to go next

- Continue to **[Part 2: Memory, arenas, pools, and concurrency](tutorial-memory-threads.md)**
  to learn growing arrays, scoped arenas, `with scratch.rewind()`, `Pool⟨T⟩`,
  threads, zero-copy arena transfers over closing channels, and `Published⟨T⟩`.
- Keep [Language](language.md), [Modules](modules.md), and
  [Tooling](tooling.md) open as concise references.
