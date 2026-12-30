# Memory and concurrency

[Guide index](README.md) · Next: [Modules](modules.md)

## Values and views

A string or view holds a count and a pointer; copying it does not copy its
elements. A `[] T` reads elements, and a `[] *T` can write them. Mutability
of the view variable is separate from mutability of its elements:

<!-- rain-example: body -->
```rain
*numbers: [3] i64 = ⟦1, 2, 3⟧
readable: [] i64 = numbers
writable: [] *i64 = numbers
for *number: writable { number *= 2 }
assert(readable[0] == 2 and readable[2] == 6)
```

`*view: [] T` can be assigned a different view but cannot write elements
through it. A writable view can become read-only implicitly; the reverse
needs an unchecked cast. Strings always read their bytes.

Prefer `*T` parameters to pointers for changing caller-owned values.
`^T` pointers, address-taking (`^value`), and dereferencing (`pointer^`)
are available for low-level code, but pointers bypass protections: they
can be null, write otherwise immutable data, and hide stores from region
analysis. They are not a memory-safe substitute for references.
Taking `^` of an ordinary parameter still does not permit changing that
parameter; use `*T` for a caller-owned value that must change.

Pointer arithmetic `p ++ n` and `p -- n` moves by elements; `p + n`
moves by bytes. `.` automatically reaches through a pointer or reference.
An ordinary string is not null-terminated, even though a string literal's
stored bytes have a trailing zero outside its count. At foreign boundaries,
`view_from(pointer, count)` and `string_from(pointer, count)` trust the
provided memory and length, and `Runtime.copy_bytes` copies raw byte ranges.

## Arenas

An arena owns a group of allocations. Individual allocations are not
freed; resetting or releasing their arena gives them all up.

| Arena | Lifetime and use |
| --- | --- |
| `global` | Main program lifetime; cannot be reset or rewound |
| `scratch` | Per-thread temporary storage; explicitly reset by the program |
| `arena()` | Scope-bound storage for a request, job, level, or other lifetime |

Declare a place in an arena rather than calling an allocator:

<!-- rain-example: body -->
```rain
*job := arena()
*bytes: [256] u8 in job
bytes[0] = 42
assert(bytes[0] == 42)
```

Use a backtick to select the current arena for a block, an expression (including
on a checking `if` call such as ``if data := `scratch File.read_file(path)``
or on a multi-result declaration) or an assignment
(`` `global names[id] = "«first» «last»" ``):

<!-- rain-example: body -->
```rain
*job := arena(reserve_size: 64 * 1024)
`job {
    *values: [..] i64
    values.add(42)
    assert(values[0] == 42)
}
```

Procedures inherit the caller's current arena. `in #arena` explicitly
names that current arena. The main thread starts with `global` current;
a worker starts with its own thread-lifetime arena.

`scratch.reset()` is explicit: the runtime never resets scratch on its own.
`with scratch.rewind()` makes allocations after that statement temporary
until the enclosing block ends, even on an early return or failure. Put it
directly in the block, not inside a `defer`. A scope-bound arena is released
when its declaring scope ends, and has a single owner: copying a local `Arena`
to another variable is a compile error, while `return job` moves ownership out
to the caller. Pass `size:` (`arena(size: bytes)`) to bound an arena's virtual
address space reservation.

A runtime-sized place, `*bytes: [n] u8 in #arena`, allocates `n` elements
and gives a view whose elements can change; the view itself cannot be
reassigned. `if value in job { ... }` tests arena membership and lets region
checking use that knowledge inside the branch.

Runtime also supplies bounded and low-level helpers for arrays, views, and
arenas:

- **Fallible growth:** `try_add(list, item)` and `try_append(list, items)` fail
  with `[full]` (leaving `list` unchanged) instead of triggering an
  `out_of_memory` fault when hitting `max_count` — useful for bounded or
  untrusted input.
- **In-place view writes:** `overwrite(view, at, items)` and
  `try_overwrite(view, at, items)` (`[full]`) copy elements into a writable
  view from `at` and return the new end index; passing a `#for` iterator call
  streams yielded values straight into the view without an intermediate array.
- **Raw memory & byte copies:** `move_bytes(to, from)` copies overlapping
  `[] u8` views safely (like `memmove`), `copy_bytes(to, from, n)` copies
  non-overlapping `^u8` ranges, and `view_from(ptr, count)` /
  `string_from(ptr, count)` construct a `[] *T` or `string` from a foreign/OS
  pointer and length (outside the safe model).
- **Thread/scratch helpers:** `outer_arena()` returns the current thread's
  lifetime arena (`global` on main, the thread's arena on workers);
  `scratch_top()` returns `(top: ^u8, resets: u64)` for in-place scratch
  builders such as `String.Builder`; `call_stack(callers)` fills a `[10] u64`
  of return addresses above the caller.

## Temporary work and leak checks

Allocate a procedure's temporary work in scratch, and reserve its caller's
current arena for results the caller keeps. The compiler rejects an
allocation that outlasts the procedure, or one loop iteration, when
nothing outside refers to it. Scratch allocations are exempt, as are
allocations in `main` outside loops.

<!-- rain-example: program -->
```rain
#import String

count_words :: (text: string -> i64) {
    with scratch.rewind()

    words := `scratch String.split(text, " ", skip_empty: true)

    return words.count
}

main :: () {
    assert(count_words("rain  sun") == 2)
}
```

Here collecting the split results allocates a temporary array, then the
rewind releases it; only the integer count leaves the procedure. If the
caller selected scratch too, rewinding also ends the lifetime of anything
newly allocated in that current arena. Do not return such storage. A failing
call can select scratch directly with ``if x := `scratch f()`` or a
surrounding `` `scratch { ... } `` block.

The check sees what a procedure's own code makes and drops; it can't see
every way memory is kept (through a pointer, or a struct a module keeps). When
a running program's memory grows anyway, `rain -profile:memory` (at its
end), `rain -watch:<name>` (as it runs, built with `-memory_sites`), or
`Runtime.memory_held()` (for tests and diagnostics) shows what is piling up
and which arena holds it: see [tooling.md](tooling.md#finding-what-holds-memory).

## Interpolated text and lifetimes

Ordinary allocations use the current arena, but runtime interpolated strings
default to the thread's scratch arena unless explicitly directed by a backtick.
The bytes of a constant interpolation are static instead. Do not assume
that every string created in `main` has global lifetime.

<!-- rain-example: program -->
```rain
#import Console

main :: () {
    *number := 7
    number += 1
    kept := `global "item «number»"
    {
        temporary := "item «number»"
        assert(temporary == kept)
    }

    scratch.reset()
    echo(kept)
}
```

This prints `item 8`. The temporary string is no longer used when its scratch
storage is reset. The explicitly global string remains valid. String's
`copy` also makes new storage in the current arena; assigning a string or
casting a byte view to `string` does not copy the bytes. Procedures with
`#into` parameters, such as `append`, can build text directly into their
destination buffer instead of constructing a separate temporary string.

## Regions and procedure contracts

Region checking follows the lifetime of memory referred to by values. A
returned view cannot refer to a local array or an arena that the procedure
releases. A value still needed later cannot survive a reset of its storage.
Checks follow calls, fields, and writes through `*` parameters; they do
not follow arbitrary pointer stores. Ask `-query:arena file:line:column` to
inspect which arena an allocation belongs to and why it is kept or released.

If a result must outlive temporary work, allocate or copy it into an arena
with the needed lifetime before ending that work. Do not silence a region
error by converting to an unchecked pointer.

A procedure signature is also a retention contract. Parameters are not
retained in globals or caller-owned storage unless marked `#kept`:

<!-- rain-example: declarations -->
```rain
Visit :: #signature (text: string #kept)
```

A procedure used as such a value is checked against that contract; calls
through it are checked using the signature. Signature-typed procedures
also cannot reset arenas.

An argument for a `#kept` parameter must last for the whole run: static
storage or the global arena. A procedure value's returned references can
come from its arguments, the caller's current arena, or the scratch arena.
Keeping text in a global growing array from such a callback requires growing
that array in the global arena explicitly.

## Failure details also refer to memory

A string, view, or struct carrying references has a region even when it is
returned as a fail-state detail. A callee may return a detail borrowing its
argument, but cannot return a view of its own stack or a released local arena.
The caller must respect that lifetime when handling or retaining the detail.

<!-- rain-example: program -->
```rain
#import Console
#import String

require_ok :: (text: string) [rejected: string] {
    if !text.starts_with("ok:") then fail: rejected = text
}

main :: () {
    *kept := ""
    {
        *request := arena()
        input := `request String.copy("bad input")
        if require_ok(input) is rejected {
            kept = `global rejected.copy()
        }
    }

    echo(kept)
}
```

The detail borrows `input` until the receiver explicitly copies it into
`global`. It can then be printed after the request arena is released.
The same rules apply when the call goes through a procedure value. A worker's
failure details also obey the thread-crossing rules; an integer error code
or line number avoids transferring a reference to worker-owned temporary data.

## Growing arrays

<!-- rain-example: body -->
```rain
*scores: [..] i64
scores.add(10)
scores.add(20)
for score: scores {
    if score < 15 then remove score
}

assert(scores.count == 1 and scores[0] == 20)
```

Growing arrays reserve virtual address space and commit memory as needed.
Their elements do not move when they grow, so existing views remain valid
after `add`. The memory belongs to the arena current at first growth.
Removal or clearing still changes which elements are present.

An array reserves address space as it first grows, not that much
committed memory. By default that's its arena's `reserve_size`: 64 MB in
the scratch arena and 2 GB in other arenas (256 MB on Android, whose
phones have less address space; 32 MB and 64 MB on iOS, whose have less
still), unless the arena was made with one
(`arena(reserve_size: bytes)`). An array can say how many elements it
holds where it's declared, `*names: [..] string = ⦃max_count:
100_000_000⦄`, and reserves room for that many. Adding past it is an
out-of-memory fault. So temporaries go in scratch, many small arrays
that are kept go in an arena with a small `reserve_size`, and one that may
outgrow 2 GB gives its `max_count`. `small_reserve` and `large_reserve` in
the program's declaration set the defaults in bytes.

Resetting or rewinding ends the affected allocations' lifetimes even when
the runtime retains their underlying memory for reuse. `reuse_limit` in
the program's declaration limits that retained committed memory (64 MB by
default; zero keeps none). Reuse never makes an old view valid again.

Copying a local growing array moves its ownership: the old local cannot be
grown, cleared, popped, passed to a writable parameter, or copied again
until reassigned. Globals, references, and parameters cannot be copied this
way. Taking a view is not an ownership move. The array's bookkeeping fields
are readable but only Runtime may assign them.

## Pools and handles

Use a `Pool⟨T⟩` for objects created and removed individually. Handles are
plain data that can be stored without retaining a reference to an object:

<!-- rain-example: body -->
```rain
*items: Pool⟨i64⟩
handle := items.add(7)
if *item: in items[handle] is not stale {
    item += 1
}

items.remove(handle)
```

A handle carries an index and generation. After removal it is stale;
reusing the slot does not make the old handle refer to the replacement.
`items.contains(handle)` tests whether a handle is still live, even on a
read-only pool and without copying the object. `copy_pool(to, from)` makes a
shallow copy of a pool's slots; `T` must satisfy `#can_be_kept_anywhere(T)` so
the two pools do not accidentally share arena-bound memory.
While a checked reference to an item is in scope, the pool cannot be
changed in ways that invalidate it; `add` is allowed because slots do not
move. A loop can use `remove item` to remove its current object.

## Threads

<!-- rain-example: program -->
```rain
square :: (n: i64 -> i64) { return n * n }

main :: () {
    worker := thread(square(12))
    result := worker.join()
    assert(result == 144)
}
```

`thread` runs the written call on another thread. `join` waits and returns
the entry procedure's results, or its fail state, with the same handling
requirements. Thread arguments and results can carry plain data, handles,
and static data such as string literals; ordinary references into another
thread's memory cannot cross that boundary.

Thread handles cannot be copied. For arrays of threads use `for *worker:`
when joining. Joining twice is a fatal fault. Returning from `main` ends
the process, including unjoined threads.

Ordinary mutable globals belong to the main thread. Other threads use
`#thread_local` data, channels, and published values. Low-level shared
synchronization through pointers, `Atomics`, and Runtime's
`wait_on_address` / `wake_address` is available outside the safe model.

A global that is never assigned after its initializer can also be read by
workers. `counter: i64 #thread_local` declares one copy per thread;
`thread(worker(), counter: 10)` overrides its starting value. Other plain
thread-local values are copied from the creator, while values referring to
memory and arenas start from their initial values so storage is not shared
by accident. Fault handlers also run on the thread that faults and must
obey worker access rules when the program starts threads.

### Scoped parallel work (`Thread_Group`)

When workers only need to run for the duration of a single block — such as
processing disjoint slices of an array in parallel — use `Thread_Group` with
`with thread_group(workers)`:

<!-- rain-example: program -->
```rain
scale_slice :: (values: [] *i64, factor: i64) {
    for *v: values { v *= factor }
}

main :: () {
    *data: [8] i64 = ⟦1, 2, 3, 4, 5, 6, 7, 8⟧
    *workers: Thread_Group
    with thread_group(workers) {
        workers.start(scale_slice(data[:4], 10))
        workers.start(scale_slice(data[4:], 10))
    }

    assert(data[0] == 10 and data[7] == 80)
}
```

Every thread started by `workers.start(...)` is joined automatically when the
`with` block ends. Because the block outlives the workers, their arguments may
borrow the caller's locals and views (though not `scratch` or a local arena
that could be rewound). Entry procedures return nothing and cannot fail. Each
`start` records the byte ranges of views it receives and faults if two workers
overlap on a write (or a write overlaps a read). Leave borrowed views untouched
on the starting thread until the block finishes.

## Callbacks on threads

Use `#any_thread` on a procedure signature when its values may be called
from a worker:

<!-- rain-example: program -->
```rain
Job :: #signature (n: i64 -> i64) #any_thread

double :: (n: i64 -> i64) { return n * 2 }
run_job :: (job: Job, n: i64 -> i64) { return job(n) }

main :: () {
    job: Job = double
    worker := thread(run_job(job, 21))
    result := worker.join()
    assert(result == 42)
}
```

The signature promises that any procedure used as a `Job` is valid on any
thread. The compiler checks `double` where it is made a `Job`, not by
collecting whichever callbacks happen to be used by `run_job` today. That
check follows its calls: reaching the main thread's mutable globals is an
error, as is calling through another ordinary 'rain callback type without
`#any_thread`. Thread-local state, channels, and published values keep their
normal thread rules; pointers and foreign code remain outside the safe model.

A callback given to a call directly, by name or written there, needs no
mark: a worker may call `items.any((x) { x > 3 })`, whose test is checked as
part of the worker's own code. The mark is for callbacks held in variables
and fields, or passed on from one, where the call doesn't say which it is.

An unmarked signature allows main-thread callbacks to use main-thread
globals. A worker cannot call through it just because the particular
procedure currently assigned to it looks safe. Give the callback type the
contract you need, then fix any procedures that do not meet it. The check
also applies when a marked value is constructed in a program with no workers.

Already typed procedure values must match the `#any_thread` and `#kept`
markers as well as their parameters, results, and fail states. Passing a
named procedure to a marked parameter supplies an expected type and checks
the procedure against it. This does not require marking every directly
called worker procedure: `thread(double(21))` checks `double` directly.

Fault handlers have a special rule. Runtime's `Fault_Handler` is **not**
marked `#any_thread`. When the program starts a thread, every procedure
its declaration makes a fault handler is checked for worker use, because a
handler runs on whichever thread faults, and every thread has the
program's handlers. A program with no threads can still use a handler that
counts faults in an ordinary global. In a threaded program, any further 'rain
callback invoked by a handler also needs the appropriate `#any_thread`
signature.

## Channels and published values

A global `Channel⟨T⟩` is a bounded queue. `send` can fail with `full`;
`receive` can fail with `empty`. Plain data uses `channel.send(value)`.
For data referring to arena storage, build it in a local arena and use
`channel.send(job, value)` to transfer ownership together with the root value.

On successful send, the sender cannot use that arena's former contents.
On `full`, ownership stays with the sender. Receiving binds both the arena
and value: `if job, value := channel.receive() is not empty { ... }`.
The received arena is released at the end of the enclosing scope that owns
the binding; an `if`'s names normally belong to its enclosing block. Use
an explicit surrounding block when a short receive lifetime matters.

`wait` receives as `receive` does, but sleeps while there's nothing to
take, and `send_waiting` sends, sleeping while there's no room; each takes
`timeout: ms` and then can fail with `timed_out`. A `Channel⟨T, closes:
true⟩` can be closed with `channel.close()`: its calls then fail with `closed`
(a receive or wait once what's left is taken). On a plain `Channel⟨T⟩`,
`wait()` can't fail, so it's a declaration, `job, value := channel.wait()`,
whose arena is released as its block ends, as a receive's is.

A global `Published⟨T⟩` holds a version that many threads read:
`world.publish(next, state)` transfers a local arena (plain data needs
none: `score.publish(value)`), and
`if state := world.read() is not empty { ... }` gets a read-only version.
Build using writable storage, then publish read-only views. Types containing
growing arrays or writable views cannot be published directly.

Every reader must regularly call `scratch.reset()`, or end the `with
scratch.rewind()` block it read in, once it stops using the read value (a
main loop does either each turn). Published reads have the reader's scratch
lifetime; old versions
are reclaimed by later publication once readers have passed them.
