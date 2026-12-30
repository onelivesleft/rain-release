# Memory, arenas, pools, and concurrency

This follow-on tutorial builds on [Learn 'rain by building an expense ledger](tutorial.md).
You will learn how 'rain manages memory lifetimes without a garbage collector
or manual `free` calls, and how it enforces thread boundaries at compile time:

1. Growing arrays (`[..] T`) and stable views
2. Scope-bound arenas (`arena()`) and runtime-sized places
3. Temporary work with `scratch` and `with scratch.rewind()`
4. Pools and generational handles (`Pool⟨T⟩`)
5. Worker threads and `#any_thread` callbacks
6. Zero-copy arena transfer over closing channels (`Channel⟨T, closes: true⟩`)
7. Lock-free shared snapshots with `Published⟨T⟩`
8. Putting it together: a parallel ledger analyzer

Every `rain` block is a complete program (UTF-8, LF line endings) that runs
with `bin/rain.exe -run file.rain` (or `./bin/rain-linux` on Linux,
`./bin/rain-macos` on macOS).

## 1. Growing arrays and stable views

Fixed arrays (`[3] i64`) bake their count into the type. Use a growing array
(`[..] i64`) when you discover how many items you have at runtime:

<!-- rain-example: program -->
```rain
#import Console

main :: () {
    *amounts: [..] i64
    amounts.add(1250)
    amounts.add(320)
    earlier: [] i64 = amounts
    amounts.add(2400)

    for amount: amounts {
        if amount < 500 then remove amount
    }

    echo("Kept «amounts.count» items (first view had «earlier.count»)")
    assert(amounts.count == 2 and amounts[0] == 1250 and amounts[1] == 2400)
}
```

- Growing arrays reserve virtual address space on first growth and commit pages
  as needed. Elements **never move when growing**, so existing views stay valid
  across `add` (though their own `.count` stays what it was when taken).
- `remove amount` removes the current element safely inside a `for` loop,
  preserving element order by packing remaining elements down (do not read
  `amount` again after removing it).
- Assigning a local growing array to another variable **moves ownership** — the
  old variable cannot be mutated or moved again until reassigned. Take a view
  (`[] T` or `[] *T`) when you only want to share access.
- By default, a growing array reserves its arena's `reserve_size` (64 MB in
  `scratch` [32 MB on iOS, 4 MB on Web], 2 GB in other arenas [256 MB on
  Android, 64 MB on iOS, 32 MB on Web]). Declare `*items: [..] i64 = ⦃max_count: 1000⦄` or allocate in an arena
  with a smaller `reserve_size` when making many small arrays.

## 2. Scope-bound arenas and runtime-sized places

In 'rain, allocations belong to an **arena** and are released together when
that arena ends or resets. Individual allocations are never freed.

Create a local arena with `*batch := arena()`, select it for a block or
expression with a backtick (`` `batch ``), and let the compiler's region
checker ensure no view outlives its storage:

<!-- rain-example: program -->
```rain
#import Console
#import String

make_bar :: (count: i64 -> [] u8) {
    *bar: [count] u8 in #arena
    for *ch: bar { ch = "#" }

    return bar
}

main :: () {
    *kept := ""
    {
        *batch := arena(size: 64 * 1024)
        bar := `batch make_bar(6)
        kept = `global String.copy(string'bar)
    }

    echo(kept)
    assert(kept == "######")
}
```

- `in #arena` allocates in whichever arena the caller currently selected.
- `*bar: [count] u8 in #arena` allocates an exact runtime-sized buffer (already
  a `[] *u8` view) with no growing-array overhead. A single-byte string literal
  such as `"#"` acts directly as a `u8` value.
- `arena(size: bytes)` bounds the arena's own virtual reservation (16 GB by
  default), whereas `arena(reserve_size: bytes)` sets how much each `[..]`
  growing array created in that arena reserves.
- `string'bar` views those bytes without copying; `` `global String.copy(...) ``
  copies them into an arena that outlives `batch`. When the inner `{ ... }`
  block ends, `batch` and all of its memory are released at once.

**Try it:** Replace ``kept = `global String.copy(string'bar)`` with `kept =
string'bar` and compile. The region checker rejects it because `bar` would
outlive `batch`.

## 3. Temporary work with `scratch` and `with scratch.rewind()`

Every thread has a built-in `scratch` arena for short-lived allocations.
Runtime interpolated strings (`"batch «n»"`) allocate in `scratch` by default,
even inside `main`.

Use `with scratch.rewind()` to mark a temporary region: when its enclosing
block finishes (or exits early via `return`, `fail:`, or `break`), `scratch`
rewinds automatically:

<!-- rain-example: program -->
```rain
#import Console
#import String

count_words :: (text: string -> i64) {
    with scratch.rewind()

    words := `scratch String.split(text, " ", skip_empty: true)

    return words.count
}

main :: () {
    for n: 1 <= 3 {
        with scratch.rewind()

        *out: String.Builder
        out.add("batch «n»: ")
        out.add("«count_words("rain  sun  wind")» words")
        echo(`scratch out.build_and_reset())
    }
}
```

- `with scratch.rewind()` goes at the start of its block followed by a blank
  line; to limit it to part of a procedure, give it its own block:
  `with scratch.rewind() { ... }`.
- The compiler's leak check also catches temporary allocations accidentally
  dropped into a longer-lived arena inside a procedure or loop.
- If a running program's memory grows over time, run `rain -profile:memory
  program.rain` or watch it live with `rain -watch:<name>` (build with
  `-memory_sites` to include per-call-site attribution).

## 4. Pools and generational handles

When objects are created and destroyed individually (tasks, enemies, open
sessions), a `Pool⟨T⟩` gives stable slots and lightweight **handles** that
detect use-after-remove safely:

<!-- rain-example: program -->
```rain
#import Console

Task :: struct {
    name: string
    done: bool
}

main :: () {
    *tasks: Pool⟨Task⟩
    first := tasks.add(⦃name: "parse"⦄)
    second := tasks.add(⦃name: "summarize"⦄)

    if *task: in tasks[first] is not stale {
        task.done = true
    }

    tasks.remove(first)

    if task: in tasks[first] is not stale {
        echo("Unexpected active task: «task.name»")
    }
    else {
        echo("Handle to removed task was safely caught as stale.")
    }

    if task: in tasks[second] is not stale {
        echo("Still active: «task.name»")
    }
}
```

- Handles are plain values (`Handle⟨Task⟩`) carrying an index and a generation.
- Reusing a removed slot bumps its generation, so old handles stay `stale`.
- While an `in tasks[handle]` reference is in scope, structural mutations that
  could invalidate it are prevented by the compiler.

## 5. Threads and `#any_thread` callbacks

Start concurrent work with `thread(call)` and collect its result (or handle its
fail states) with `.join()`. Start all independent workers before joining them:

<!-- rain-example: program -->
```rain
#import Console

Transform :: #signature (cents: i64 -> i64) #any_thread

apply_tax :: (rate_fn: Transform, cents: i64 -> i64) {
    return rate_fn(cents)
}

with_vat :: (cents: i64 -> i64) { return cents + cents / 5 }

main :: () {
    a := thread(apply_tax(with_vat, 1000))
    b := thread(apply_tax((c) { return c + c / 10 }, 1000))
    r1 := a.join()
    r2 := b.join()
    echo("Results: «r1», «r2»")
    assert(r1 == 1200 and r2 == 1100)
}
```

- Ordinary mutable globals belong to the main thread; the compiler transitively
  rejects any worker that touches them. Workers use `#thread_local` globals,
  channels, or published snapshots instead.
- `#any_thread` on a `#signature` promises that any procedure passed as that
  callback is safe to run on a worker — including inline procedures such as
  `(c) { return c + c / 10 }`.
- Thread handles cannot be copied. Join an array of threads in place using
  `for *worker: workers`. Returning from `main` exits the process, so join
  every worker whose work you need. For scoped fork-join work that borrows
  parent slices directly (checked for write overlap at runtime) and joins
  automatically at block exit, see `Thread_Group` (`with thread_group(workers)`)
  in [Memory and concurrency](memory.md).

## 6. Zero-copy arena transfer over closing channels

Direct `thread(...)` arguments and return values carry plain data or static
data (such as string literals), not references into another thread's arena.
When a worker builds a collection or parsed document and needs to hand it to
another thread, put it in a local arena and transfer **both** the arena and the
root value through a `Channel⟨T, closes: true⟩`:

<!-- rain-example: program -->
```rain
#import Console

Batch :: struct {
    id: i64
    values: [] i64
}

queue: Channel⟨Batch, closes: true⟩ = ⦃max_count: 4⦄

make_squares :: (start: i64, count: i64 -> [] i64) {
    *values: [count] i64 in #arena
    for i: 0 < count {
        n := start + i
        values[i] = n * n
    }

    return values[:]
}

produce :: () {
    defer queue.close()
    for batch_id: 1 <= 3 {
        *parcel := arena()
        values := `parcel make_squares((batch_id - 1) * 4 + 1, 4)
        if queue.send_waiting(parcel, ⦃id: batch_id, values: values⦄) is closed
            return
    }
}

main :: () {
    producer := thread(produce())
    *grand_total := 0
    loop {
        if held, batch := queue.wait() is closed
            break

        *sum := 0
        for v: batch.values { sum += v }
        echo("Batch «batch.id»: «batch.values.count» squares, sum «sum»")
        grand_total += sum
    }

    producer.join()
    assert(grand_total == 650)
}
```

Run [docs/examples/channel-transfer.rain](examples/channel-transfer.rain):

```powershell
.\bin\rain.exe -run docs/examples/channel-transfer.rain
```

- `send_waiting(parcel, batch)` sleeps if the channel is full and transfers
  ownership of `parcel` with **zero element copies**. After a successful send,
  the producer cannot touch `parcel`'s old contents.
- `wait()` sleeps until a batch arrives or the channel closes (`defer
  queue.close()` guarantees the consumer wakes up).
- `if held, batch := queue.wait() is closed` leaves the loop once the channel
  has closed; after it, `held` is the transferred arena and `batch` the value. At the end of each loop iteration, `held` goes out
  of scope and releases its arena automatically.

## 7. Shared read-only snapshots with `Published⟨T⟩`

When one thread periodically produces new state and many threads need to read
the latest version without locking, use a global `Published⟨T⟩`:

<!-- rain-example: program -->
```rain
#import Console

Config :: struct {
    budget: i64
    label: string
}

current_config: Published⟨Config⟩

publish_budget :: (budget: i64) {
    *next := arena()
    label := `next "budget-«budget»"
    current_config.publish(next, ⦃budget: budget, label: label⦄)
}

main :: () {
    worker := thread(publish_budget(5000))
    worker.join()

    if cfg := current_config.read() {
        echo("Published: «cfg.label» («cfg.budget»)")
        assert(cfg.budget == 5000)
    }
    else if empty {
        assert(false)
    }

    scratch.reset()
}
```

- Readers receive a read-only snapshot with their `scratch` arena's lifetime.
- Calling `scratch.reset()` regularly, or reading in a block that rewinds
  scratch, lets the runtime reclaim superseded published versions once all
  readers have moved past them.

## 8. Putting it together: parallel ledger analyzer

[docs/examples/parallel-ledger.rain](examples/parallel-ledger.rain) combines
growing arrays, scoped arenas (`reserve_size: 64 * 1024`), `with
scratch.rewind()`, fail-state propagation across worker joins, and `#test`s:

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

Summary :: struct {
    count: i64
    total: i64
    largest: i64
    by_category: [Category] i64
}

Entry :: struct {
    category: Category
    cents: i64
}

MOST_ENTRIES :: 1024

parse_category :: (text: string -> Category) [bad_category] {
    return if text is {
        case "food": .FOOD
        case "transit": .TRANSIT
        case "books": .BOOKS
        case "other": .OTHER
        case: fail: bad_category
    }
}

collect_entries :: (text: string -> [] Entry) [bad_input: i64] {
    *entries: [..] Entry
    for line, index: String.line_split(text) {
        trimmed := line.trim()
        if trimmed.count == 0 then continue

        *raw_category := ""
        *raw_cents := ""
        with scratch.rewind() {
            parts := `scratch trimmed.split(",")
            if parts.count < 2 then fail: bad_input = index + 1

            raw_category = parts[0].trim()
            raw_cents = parts[1].trim()
        }

        if category := parse_category(raw_category) is bad_category
            fail: bad_input = index + 1

        if cents := String.to_i64(raw_cents) is invalid or too_big
            fail: bad_input = index + 1

        if cents <= 0 or entries.count == MOST_ENTRIES
            fail: bad_input = index + 1

        entries.add(⦃category: category, cents: cents⦄)
    }

    return entries[:]
}

summarize :: (entries: [] Entry -> Summary) {
    *summary: Summary
    for entry: entries {
        summary.count += 1
        summary.total += entry.cents
        if entry.cents > summary.largest then summary.largest = entry.cents
        summary.by_category[entry.category] += entry.cents
    }

    return summary
}

analyze :: (text: string -> Summary) [bad_input: i64] {
    *summary: Summary
    *batch := arena(reserve_size: 64 * 1024)
    `batch {
        if entries := collect_entries(text) is bad_input
            fail: bad_input

        summary = summarize(entries)
    }

    return summary
}

summarizes_in_worker :: () #test {
    worker := thread(analyze("food, 1250\ntransit, 320\nfood, 680\n"))
    if summary := worker.join() {
        assert(summary.count == 3)
        assert(summary.total == 2250)
        assert(summary.largest == 1250)
        assert(summary.by_category[.FOOD] == 1930)
    }
    else if bad_input {
        assert(false)
    }
}

rejects_bad_line :: () #test {
    worker := thread(analyze("food, 1250\nfood, oops\n"))
    if _ := worker.join() is bad_input {
        assert(bad_input == 2)
    }
    else {
        assert(false)
    }
}

main :: () [failed: string] {
    *workers: [2] Thread⟨-> Summary⟩[bad_input:i64]
    workers[0] = thread(analyze("food, 1250\ntransit, 320\n"))
    workers[1] = thread(analyze("books, 2400\nfood, 680\n"))

    *had_failure := false
    *combined := 0
    for *worker, index: workers {
        if summary := worker.join() {
            echo("Batch «index + 1»: «summary.count» entries, «summary.total» cents (largest «summary.largest»)")
            combined += summary.total
        }
        else if bad_input {
            echo("Batch «index + 1»: bad input on line «bad_input»")
            had_failure = true
        }
    }

    if had_failure then fail: failed = "One or more batches failed"

    echo("Combined: «combined» cents")
}
```

Run it and its tests:

```powershell
.\bin\rain.exe -run docs/examples/parallel-ledger.rain
.\bin\rain.exe -test:docs/examples/parallel-ledger.rain -passes
```

Notice two subtle details here:

- `*workers: [2] Thread⟨-> Summary⟩[bad_input:i64]` writes a thread handle's
  explicit type — its result type after `->` and its fail states in `[...]` —
  so both workers can live in a fixed array and be joined via
  `for *worker, index: workers`.
- Inside `collect_entries`, `raw_category` survives `with scratch.rewind()`
  because `parts` is only a temporary `[] string` array in `scratch`, while each
  `parts[i]` slice still points into `text`.
- The fail-state detail is an `i64` line number rather than a string built in
  the worker's `batch` arena: numbers cross thread boundaries freely, whereas a
  view into a released worker arena would dangle (and the compiler would reject
  it).

### Next steps

- Read [Memory and concurrency](memory.md) for the complete lifetime,
  retention (`#kept`), and channel/published rules.
- Use `-query:arena file.rain:line:column` whenever you want the compiler to
  explain which arena owns an allocation and why it is kept or released.
- On Windows PowerShell, run `.\docs\check-examples.ps1` to verify every example
  in the repository documentation compiles and passes its `#test` procedures.
