# Which languages behave like 'rain?

[Guide index](README.md)

Semantic comparison of the 'rain compiler (original rubric baseline `ab1dc7b4`, 8 December 2026; verified against `8c41fbda`, 23 December 2026 — since the baseline, 'rain has added single-owner local `Arena` moves, `arena(size:)` and automatic usage records, expression-oriented `if`/switch/block values, `#stable`/`#retired` data evolution and `Data_Files`, auto-applied canonical formatting, `rain -debug`/`-debug_server`, and `rain -capture`). 156 individual or explicitly labelled family profiles have a point score. The catalog index covers 3,714 additional entries.

Rust is the strongest overall match under these weights. Goose is the direct inspiration for 'rain's region-based memory model, per-call reference-escape checking and grow-only stable-address arrays. Zig is a particularly good model for explicit outcomes and compile-time programming. Odin is a good model for what an ordinary procedure manipulating an allocated slice feels like. Cyclone is especially close on preventing references from outliving a region.

## What the score measures

Each axis runs from 0 to 4. Zero means little shared behaviour on that axis, 1 an isolated feature, 2 an everyday partial match, 3 a close analogue with a significant difference and 4 a substantially matching model on that axis. Sum weight × rating ÷ 4 and round once to the nearest integer (half up). Treat differences under about five points as a tie in practice. Zero is possible for a specialised language. 'rain compared with itself scores 100.

| Axis | Weight | What earns a high score |
| --- | --- | --- |
| Types | 15 | Statically enforced, distinct types, explicit conversions and checked mutation at procedure boundaries. |
| Layout | 15 | Inline records, raw layout, arrays and bounded non-owning views that support systems work. |
| Lifetimes | 20 | Scoped or caller-selected allocation, bulk reclamation and static checks against dangling references. Explicit allocation alone earns partial credit. |
| Failures | 20 | Named recoverable outcomes visible in the procedure signature and accounted for by callers, alongside a separate policy for invalid operations. |
| Staging | 10 | Compiler evaluation of ordinary code, specialised generic procedures and compile-time decisions backed by the type system. |
| Transfer | 10 | A typed handoff where the compiler restricts sender access after success. Shared-memory threads or a channel alone earn limited credit. |
| Execution | 10 | Eager, direct procedural calls with local state, predictable control flow and explicit mutation. Lazy, relational, synchronous circuit and stack evaluation have different rules. |

These are judgements about ordinary language or standard-library use. FFI emulation, compiler implementation language, popularity, spelling, speed and platform support earn no credit in the pure semantic score below — surface syntax, enforced canonical layout, compile time, diagnostics and IDE integration are excluded from the seven semantic axes so the behavioural comparison stays clean. For how the leading contenders shift when **tooling** (compile time, exact errors and shipped-with IDE/LSP) is factored in, see [Factoring in tooling](#factoring-in-tooling). Entries with multiple dialects use the version or baseline given in their note. Implementations with materially different semantics are labelled separately. Secondary matches are approximate, especially for experimental languages.

## Two tests that distinguish close relatives

**Add a failure to a procedure.** An existing 'rain checking chain must name every failure, even a deliberately ignored one. A value bound on success has no value on the failure path. Zig can propagate a compatible error set with `try`. Rust can propagate a compatible error with `?`. Odin can return a value and an error or success flag. Those choices lead to different sets of callers that must be edited.

**Send an arena-backed value through a full channel.** A successful 'rain send transfers the local arena storage and invalidates the sender's existing references into it. A failed nonblocking send (or timed-out `send_waiting`) leaves the sender's arena intact. Rust can move a value and return it in the send error. A Go slice sent on a channel still describes an array that other code can share. Cyclone checks that region pointers stay live, a close match to a different part of the same example.

Another distinguishing case is an integer divide by zero. A known-invalid constant is rejected at compile time. At runtime, integer divide by zero stops the program by default (`exit_on_fault`), while a returning 'rain fault handler (or `.DEFINED` policy) lets the operation yield zero. The fault policy and the procedure's declared failures answer different questions.

## How the ranking changes with the question

| Weights | Axis weights in the order above | Top three places, including ties |
| --- | --- | --- |
| Balanced | 15, 15, 20, 20, 10, 10, 10 | Rust 88, Goose 79, Zig 78 |
| Storage and transfer | 10, 10, 40, 10, 5, 20, 5 | Rust 86, Goose 85, Cyclone 79 |
| Calls and staging | 10, 10, 10, 30, 25, 5, 10 | Rust 84, Zig 84, C3 81 |

## Factoring in tooling

The pure semantic rubric above excludes the edit–check–review feedback loop that is central to 'rain's agent-writes, human-reads workflow. To compare the leading general-purpose systems contenders (plus mainstream reference points C#, Go, C++, and C) with tooling included, each language is rated **0–4** on three tooling pillars (matching the 0–4 scale above; total 0–12, with 'rain scoring **12/12** as the reference; other tools such as auto-applied canonical formatting, `-query:*`, `-debug`, `-capture`, `-profile`, and `-check:all` are noted in [tooling.md](tooling.md)):

- **Full-build speed (0–4):** `4` for consistently fast **whole-program** compilation from scratch every time on everyday builds without relying on incremental caches (for 'rain, its native x64 backend on Windows and Linux; `-optimization:speed`, macOS, Android, and Web go through LLVM), `3` for consistently fast **incremental** builds (capped at `3` because incremental caches introduce staleness and invalidation problems compared to building cleanly every time), `2` for moderate full builds or partial/header-sensitive incremental builds, `1` for slow full builds with limited incremental relief, `0` for notoriously slow builds even on small edits (heavy templates or proof solving).
- **Exact errors (0–4):** `4` for precise spans, clear rule/type explanations and **compiler-verified** fix edits (rechecked by the compiler, as 'rain distinguishes `fix:` from `likely fix:`), `3` for rich spans/notes and machine-applicable code fixes that are not verified against a full recheck, `2` for clear/direct diagnostics without broad machine-applicable fix rewrites, `1` for terse/minimal or dated diagnostics, `0` for opaque template/constraint error walls.
- **Shipped-with IDE (0–4):** `4` for a first-party compiler-backed IDE shipped with the language and designed for the **agent-writes, human-reads** workflow — defaulting to **reviewing code rather than writing it** (as 'rain ships [nephos](../nephos/README.md): read/review mode by default, clicking syntax regions to send capsules straight to the Agent panel over MCP, visual call-graph explanations via `show_boxes`, auto-layout on save, a read-only Web build, and displaying code in your preferred reading style while keeping canonical style on disk, alongside `rain -lsp` and a VS Code extension), `3` for a first-party compiler-backed **traditional** (writing-first) IDE shipped with the toolchain (Visual Studio/Roslyn, Xcode, GNAT Studio), `2` for a first-party writing-first LSP or editor extension shipped with the compiler/repo without a dedicated IDE (Goose, Mojo), `1` for an official or mainstream server that is a separate frontend, separate install or relies on external build databases (`rust-analyzer`, `gopls`, `clangd`), `0` for none or community-only plugins.

**Combined score:** `round(0.80 × Semantic + 20 × Tooling / 12)` (80% semantics, 20% tooling — the same weight as Lifetimes or Failures in the semantic rubric; ties after rounding are listed alphabetically). No other language exceeds `9/12` on tooling (C# hits `3/3/3` — one step below 'rain's `4/4/4` on each pillar: incremental vs clean full builds, unverified vs verified fixes and writing-first vs review-first IDE).

| Language | Combined | Semantic | Tooling | Full build | Errors | IDE | Tooling note |
| --- | --- | --- | --- | --- | --- | --- | --- |
| [Rust](<https://doc.rust-lang.org/book/>) | **79** | 88 | 5/12 | 1 | 3 | 1 | Best-in-class spans, notes and machine-applicable fixes (unverified by full recheck); slow full builds with limited incremental `cargo check` relief, and separate writing-first `rust-analyzer`. |
| [Goose](<https://aardappel.github.io/goose/>) | **77** | 79 | 8/12 | 4 | 2 | 2 | Fast clean whole-program checks, specialization-chain errors and an in-repo LSP (writing-first, no dedicated IDE). |
| [Ada](<http://www.adaic.org>) / [SPARK](<https://en.wikipedia.org/wiki/SPARK_(programming_language)>) | **71** | 74 | 7/12 | 2 | 2 | 3 | Ships first-party writing-first GNAT Studio IDE and `ada_language_server`; moderate GNAT builds (slower SPARK proofs) and detailed but verbose errors. |
| [C3](<https://c3-lang.org/language-common/optionals-essential/>) | **69** | 74 | 6/12 | 4 | 2 | 0 | Very fast clean whole-program C-speed compilation and clear diagnostics; `c3lsp` is a separate community project. |
| [Zig](<https://ziglang.org/documentation/0.15.2/>) | **69** | 78 | 4/12 | 2 | 2 | 0 | Clear `comptime`/error traces; LLVM full builds are slower (incremental mode still stabilizing) and `zls` is maintained outside the compiler. |
| [Mojo](<https://mojolang.org/docs/manual/values/lifetimes/>) | **68** | 74 | 5/12 | 1 | 2 | 2 | Ships official writing-first `mojo-lsp-server` and VS Code extension with clean diagnostics; slow MLIR/LLVM full builds. |
| [Swift](<https://swift.org>) | **68** | 73 | 6/12 | 1 | 2 | 3 | Ships writing-first Xcode IDE and compiler-backed `sourcekit-lsp` with Fix-Its; slow full type-checking and builds. |
| [D](<https://dlang.org/spec/function.html>) | **67** | 71 | 6/12 | 4 | 2 | 0 | Very fast clean `dmd` full builds; template/mixin errors can be noisy and `serve-d` is community-maintained. |
| [Odin](<https://odin-lang.org/docs/overview/>) | **66** | 70 | 6/12 | 4 | 2 | 0 | Fast clean whole-package builds and direct errors; `ols` is a separate community language server. |
| [C#](<https://learn.microsoft.com/en-us/dotnet/csharp/language-reference/language-specification/introduction>) | **65** | 63 | 9/12 | 3 | 3 | 3 | Closest tooling overall (`3/3/3`): shipped compiler-backed writing-first Visual Studio/Roslyn IDE, rich diagnostics/fixes and fast incremental builds (capped at 3 vs clean full rebuilds). |
| [Jai](<https://www.youtube.com/watch?v=Wp9XD5FKZ2c>) | **65** | 69 | 6/12 | 4 | 2 | 0 | Blazing fast clean whole-program backend and direct diagnostics; no official shipped IDE or LSP. |
| [Cyclone](<https://cyclone.thelanguage.org/wiki/Type-Checking%20Regions/>) | **64** | 74 | 3/12 | 2 | 1 | 0 | Historical C-transpiling research compiler with dated diagnostics and no IDE/LSP. |
| [V](<https://vlang.io/>) | **64** | 65 | 7/12 | 4 | 2 | 1 | Sub-second clean full builds and clear hints; official writing-first `v-analyzer` lives in a separate repository. |
| [Austral](<https://austral-lang.org/spec/spec.html>) | **63** | 71 | 4/12 | 2 | 2 | 0 | Single-pass compiler with clear errors; no shipped IDE/LSP. |
| [Hare](<https://harelang.org/documentation/>) | **63** | 68 | 5/12 | 4 | 1 | 0 | Fast clean QBE full builds; deliberately terse diagnostics and no official LSP. |
| [Nim](<https://nim-lang.org/docs/manual.html>) | **60** | 65 | 5/12 | 2 | 2 | 1 | Ships writing-first `nimsuggest`; C-backend full builds carry link overhead and noisy macro traces. |
| [ATS](<https://www.ats-lang.org/>) | **59** | 74 | 0/12 | 0 | 0 | 0 | Slow constraint solving, notoriously opaque proof/type errors and no official IDE/LSP. |
| [Hylo](<https://hylo-lang.org/docs/reference/specification/>) | **59** | 69 | 2/12 | 0 | 2 | 0 | Early-stage compiler with clear error goals but slow builds and no shipped IDE/LSP. |
| [Go](<https://go.dev/ref/spec>) | **56** | 55 | 7/12 | 4 | 2 | 1 | Sub-second clean native builds and concise errors without verified fixes; official writing-first `gopls` is installed separately. |
| [C++](<https://isocpp.org/std/the-standard>) | **54** | 66 | 1/12 | 0 | 0 | 1 | Slow full header/template builds and template error walls; no single first-party IDE across vendors, and writing-first `clangd` relies on external build databases. |
| [C](<https://www.iso-9899.info/wiki/The_Standard>) | **49** | 53 | 4/12 | 2 | 1 | 1 | Fast per translation unit, slower full header/link builds; terse macro/type diagnostics and no single shipped IDE (relies on separate servers such as `clangd`). |

## Ranked profiles

The seven ratings in each row show how the score was calculated.

| Language | /100 | Types | Layout | Lifetimes | Failures | Staging | Transfer | Execution | Reason |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| [Rust](<https://doc.rust-lang.org/book/>) | **88** | 4 | 4 | 3 | 3 | 3 | 4 | 4 | Borrow checking, exhaustive Result matches and moved channel payloads. The ordinary ownership unit is a value. |
| [Goose](<https://aardappel.github.io/goose/>) | **79** | 3 | 4 | 4 | 2 | 2 | 3 | 4 | Scoped data stacks, grow-only stable arrays, per-call reference-escape checking and isolated threads; inspired 'rain's memory model. Failures use optionals and non-local returns rather than declared sets; widening is implicit. |
| [Zig](<https://ziglang.org/documentation/0.15.2/>) | **78** | 4 | 4 | 2 | 3 | 4 | 1 | 4 | Explicit allocators, error sets, slices, defer and comptime. Manual arena teardown lacks 'rain's escape check. |
| [Ada](<http://www.adaic.org>) | **74** | 3 | 4 | 3 | 2 | 3 | 2 | 4 | Distinct types, representation clauses, storage pools, range checks and tasks. Exceptions can unwind past a caller. |
| [ATS](<https://www.ats-lang.org/>) | **74** | 4 | 3 | 3 | 3 | 3 | 1 | 3 | Linear views and dependent types can prove low-level memory properties. Proof terms and constraints change everyday programming. |
| [C3](<https://c3-lang.org/language-common/optionals-essential/>) | **74** | 3 | 4 | 2 | 3 | 4 | 1 | 4 | Low-level layouts, slices, scoped cleanup, optionals and compile-time macros. The optional fault type is open. |
| [Cyclone](<https://cyclone.thelanguage.org/wiki/Type-Checking%20Regions/>) | **74** | 3 | 4 | 4 | 2 | 1 | 2 | 4 | Region-annotated pointers and region checking in a C dialect. Ordinary errors can unwind through exceptions. |
| [Mojo](<https://mojolang.org/docs/manual/values/lifetimes/>) | **74** | 4 | 3 | 3 | 2 | 4 | 2 | 3 | Value ownership, reference origins, mutable argument conventions and compile-time parameters. |
| [SPARK (Ada)](<https://en.wikipedia.org/wiki/SPARK_(programming_language)>) | **74** | 3 | 4 | 3 | 2 | 3 | 2 | 4 | The Ada subset adds proof obligations, ownership checks and restrictions. Proof is a different route to many of the same safety goals. |
| [Swift](<https://swift.org>) | **73** | 3 | 3 | 3 | 3 | 2 | 3 | 3 | Local value types, slices, ARC, defer, typed throws and Sendable. Reference lifetimes usually follow ARC. |
| [Austral](<https://austral-lang.org/spec/spec.html>) | **71** | 4 | 3 | 3 | 2 | 2 | 3 | 3 | Linear resources and lexical borrows express ownership explicitly. Consuming an individual value is the central operation. |
| [D](<https://dlang.org/spec/function.html>) | **71** | 3 | 4 | 2 | 2 | 4 | 2 | 4 | Slices, structs, scope guards and compile-time function evaluation. The ordinary runtime also supplies a collector and exceptions. |
| [Odin](<https://odin-lang.org/docs/overview/>) | **70** | 4 | 4 | 2 | 2 | 3 | 1 | 4 | Caller context carries allocators. Slices, dynamic arrays, distinct types and multiple results feel familiar. Failure coverage and lifetime guarantees differ. |
| [Hylo](<https://hylo-lang.org/docs/reference/specification/>) | **69** | 4 | 3 | 3 | 2 | 2 | 3 | 2 | Mutable value semantics, exclusive access and explicit parameter conventions. A close comparator for mutation. |
| [Jai](<https://www.youtube.com/watch?v=Wp9XD5FKZ2c>) | **69** | 3 | 4 | 2 | 2 | 4 | 1 | 4 | Allocator context, scratch storage and compile-time execution. Public evidence is thinner than for the other leading candidates. |
| [F\*](<https://www.fstar-lang.org/>) | **68** | 3 | 3 | 3 | 3 | 3 | 1 | 2 | Refinements and effects can prove properties of low-level code. This score includes the Low* systems subset. |
| [Hare](<https://harelang.org/documentation/>) | **68** | 4 | 4 | 2 | 2 | 2 | 1 | 4 | Slice descriptors, explicit allocation and tagged error results. A tagged result can travel on as an ordinary value. |
| [C++](<https://isocpp.org/std/the-standard>) | **66** | 3 | 4 | 2 | 2 | 4 | 1 | 3 | Value layout, RAII, spans and constant evaluation. Typing permits many implicit conversions. Exceptions and expected coexist. |
| [Terra](<http://terralang.org/>) | **66** | 3 | 4 | 2 | 2 | 4 | 0 | 4 | C-like representation and manual allocation with Lua-driven staging. |
| [Nim](<https://nim-lang.org/docs/manual.html>) | **65** | 3 | 3 | 2 | 2 | 4 | 2 | 3 | Value objects, deterministic destruction under ARC/ORC and compile-time procedures. Memory policy differs by mode. |
| [V](<https://vlang.io/>) | **65** | 3 | 3 | 2 | 3 | 2 | 1 | 4 | Value structs, slices, result/option types and compile-time facilities. Storage policy is configuration-dependent. |
| [CUDA](<https://developer.nvidia.com/cuda-zone>) | **64** | 3 | 4 | 2 | 2 | 4 | 1 | 2 | CUDA C++ combines manual device allocation, native value layout and compile-time templates with SIMT execution. |
| [C#](<https://learn.microsoft.com/en-us/dotnet/csharp/language-reference/language-specification/introduction>) | **63** | 3 | 3 | 2 | 2 | 3 | 2 | 3 | Value structs, spans, ref safety and using scopes. Managed references and exceptions are common. |
| [Chapel](<https://chapel-lang.org/docs/language/spec/index.html>) | **63** | 3 | 3 | 2 | 2 | 2 | 2 | 4 | Typed arrays, domains, memory-management choices and task/data parallelism. |
| [Move](<https://sui.io/move>) | **63** | 3 | 3 | 3 | 2 | 1 | 3 | 2 | Resources, verifier-enforced moves and explicit aborts in a transactional execution model. |
| [ParaSail](<http://parasail-lang.org>) | **61** | 3 | 2 | 3 | 2 | 1 | 3 | 3 | Region-based storage, value semantics and checked parallelism. Its pointer-free model changes how aliasing works. |
| [Fortran](<https://www.iso.org/obp/ui/#iso:std:iso-iec:1539:-1:ed-4:v1:en>) | **60** | 3 | 3 | 2 | 2 | 1 | 2 | 4 | Typed numerical arrays, array sections and argument intents. Modern Fortran also has allocatables and coarrays. |
| [Modula-3](<http://www.modula3.org>) | **60** | 3 | 3 | 2 | 2 | 1 | 2 | 4 | Safe and unsafe interfaces, references, exceptions and threads in a systems language. |
| [Vale](<https://vale.dev/>) | **60** | 3 | 3 | 3 | 2 | 1 | 1 | 3 | Owning references and checked borrows. Experimental design. Proposed region optimisations receive no credit here. |
| [Modula-2](<https://en.wikipedia.org/wiki/Modula-2>) | **58** | 3 | 3 | 2 | 2 | 1 | 1 | 4 | Explicit modules and systems-level storage in a strongly typed procedural language. |
| [Object Pascal](<https://en.wikipedia.org/wiki/Object_Pascal>) | **58** | 3 | 3 | 2 | 2 | 2 | 1 | 3 | Records, pointers, dynamic arrays and scoped cleanup coexist with classes and exceptions. Modern Delphi-style dialect. |
| [Crystal](<https://crystal-lang.org>) | **56** | 3 | 2 | 2 | 2 | 2 | 2 | 3 | Static inference, compact structs, macros and channels. Typical allocation uses the collector. |
| [Go](<https://go.dev/ref/spec>) | **55** | 3 | 3 | 1 | 2 | 1 | 2 | 4 | Structs, slices, multiple results, defer and channels. Sending a slice can leave the backing array shared. |
| [Metal Shading Language](<https://developer.apple.com/metal/Metal-Shading-Language-Specification.pdf>) | **55** | 3 | 3 | 2 | 2 | 2 | 1 | 2 | Metal Shading Language uses C++-style values, templates and explicit GPU address spaces. |
| [Objective-C](<https://developer.apple.com/library/content/documentation/Cocoa/Conceptual/ProgrammingWithObjectiveC/Introduction/Introduction.html>) | **55** | 2 | 4 | 2 | 2 | 1 | 1 | 3 | C data and raw allocation coexist with dynamic messaging, ARC and exceptions. |
| [ISPC](<https://ispc.github.io/ispc.html>) | **54** | 3 | 4 | 2 | 1 | 2 | 1 | 2 | Typed C-like data, explicit memory and uniform/varying values in an SPMD execution model. |
| [PL/I](<https://en.wikipedia.org/wiki/PL/I>) | **54** | 2 | 3 | 2 | 2 | 1 | 1 | 4 | Programmer-directed storage classes, records and resumable ON conditions make it an interesting historical match. |
| [Red/System](<https://static.red-lang.org/red-system-specs.html>) | **54** | 3 | 4 | 2 | 1 | 1 | 0 | 4 | Native low-level dialect with structs, pointers and direct memory access. |
| [ALGOL 68](<https://en.wikipedia.org/wiki/ALGOL_68>) | **53** | 3 | 3 | 1 | 2 | 1 | 1 | 4 | Rich value and reference modes, arrays, unions and parallel clauses. |
| [C](<https://www.iso-9899.info/wiki/The_Standard>) | **53** | 2 | 4 | 2 | 1 | 1 | 1 | 4 | Value structs, raw storage and caller-controlled allocation. Lifetime validity and recoverable outcomes largely come from conventions. |
| [Occam](<https://en.wikipedia.org/wiki/Occam_(programming_language)>) | **53** | 3 | 3 | 2 | 1 | 1 | 3 | 2 | Processes, channels and statically restricted interference. Communication is normally synchronous. |
| [OpenCL](<https://www.khronos.org/opencl>) | **51** | 3 | 4 | 2 | 1 | 1 | 1 | 2 | OpenCL C kernels use explicit address spaces and work-group synchronisation. |
| [Vala](<https://wiki.gnome.org/Projects/Vala>) | **51** | 3 | 2 | 2 | 2 | 1 | 1 | 3 | Ownership annotations and native values over the GLib object model. |
| [Koka](<https://www.microsoft.com/en-us/research/project/koka/?from=http%3A%2F%2Fresearch.microsoft.com%2Fen-us%2Fprojects%2Fkoka>) | **50** | 3 | 1 | 1 | 3 | 2 | 2 | 2 | Typed effects and algebraic handlers expose what a computation can do. Storage is normally managed. |
| [Pascal](<https://en.wikipedia.org/wiki/Pascal_(programming_language)>) | **50** | 3 | 3 | 2 | 1 | 1 | 0 | 4 | Typed records, arrays, pointers and direct procedures. Classic Pascal baseline. |
| [Pony](<https://www.ponylang.io/discover/>) | **50** | 3 | 1 | 2 | 2 | 1 | 3 | 2 | Reference capabilities distinguish what actors may send. Heap objects and actor behaviours shape the program. |
| [Solidity](<http://github.com/ethereum/solidity>) | **48** | 3 | 3 | 1 | 2 | 1 | 1 | 2 | Typed values, explicit data locations and reverts over transactional contract storage. |
| [Standard ML with Regions (MLKit)](<https://elsman.com/mlkit/doc>) | **48** | 3 | 1 | 3 | 2 | 1 | 0 | 2 | The Standard ML implementation can infer and reclaim whole regions. The programmer usually does less explicit storage management. |
| [F#](<http://fsharp.org>) | **46** | 3 | 2 | 1 | 2 | 1 | 2 | 2 | ML-style values, discriminated unions, results and deterministic use bindings on .NET. |
| [LLVM IR](<http://llvm.org/docs/LangRef.html>) | **46** | 3 | 4 | 2 | 1 | 0 | 0 | 2 | Typed SSA values and explicit addresses. Many operations admit poison or undefined behaviour. |
| [Clean](<http://clean.cs.ru.nl>) | **45** | 3 | 1 | 2 | 2 | 1 | 2 | 1 | Uniqueness types describe single-threaded use of values. Evaluation is lazy. |
| [Idris](<http://idris-lang.org>) | **45** | 3 | 1 | 1 | 2 | 3 | 1 | 2 | Dependent types, totality and elaboration move work into the checker. |
| [Lean](<http://leanprover.github.io/>) | **45** | 3 | 1 | 1 | 2 | 3 | 1 | 2 | Dependent types and elaboration coexist with compiled code, reference counting and explicit IO. |
| [Oberon](<http://www.projectoberon.com/>) | **45** | 3 | 3 | 1 | 1 | 1 | 0 | 4 | Typed records, extensible types and modules. Managed pointer targets simplify lifetime handling. |
| [ABAP](<http://scn.sap.com/community/abap>) | **43** | 2 | 2 | 1 | 2 | 1 | 1 | 3 | Typed records, internal tables, object references and exceptions. |
| [Dylan](<http://opendylan.org>) | **43** | 2 | 2 | 0 | 2 | 3 | 1 | 3 | Dynamic multiple dispatch with type declarations, macros and a managed runtime. |
| [Haxe](<http://haxe.org>) | **43** | 3 | 1 | 0 | 2 | 3 | 1 | 3 | Static structural types, enums and compile-time macros across managed or native targets. |
| [Scala](<https://www.scala-lang.org/files/archive/spec/2.11/>) | **43** | 3 | 1 | 0 | 2 | 3 | 2 | 2 | Typed algebraic data, macros and mixed object/functional dispatch on managed runtimes. |
| [Eiffel](<https://dev.eiffel.com/Main_Page>) | **41** | 3 | 2 | 0 | 2 | 1 | 1 | 3 | Contracts, nominal classes and exceptions are central. Expanded types offer value representation. |
| [RPG](<https://en.wikipedia.org/wiki/IBM_RPG>) | **41** | 2 | 3 | 1 | 1 | 1 | 0 | 4 | Typed business records and imperative calculations. Modern ILE RPG baseline. |
| [B](<https://en.wikipedia.org/wiki/B_(programming_language)>) | **40** | 0 | 4 | 2 | 1 | 0 | 0 | 4 | C’s typeless predecessor exposes words and storage directly. |
| [BCPL](<https://en.wikipedia.org/wiki/BCPL>) | **40** | 0 | 4 | 2 | 1 | 0 | 0 | 4 | Word-addressed storage and procedural control. A word has no enforced source-level type. |
| [Dart](<http://www.dartlang.org>) | **40** | 3 | 1 | 0 | 2 | 1 | 2 | 3 | Static null safety and typed collections with managed storage. Isolates support message passing. |
| [Gleam](<https://gleam.run/>) | **40** | 3 | 1 | 0 | 2 | 1 | 3 | 2 | Static variants and Result on managed runtimes. Erlang-target processes provide message passing. |
| [Kotlin](<https://kotlinlang.org/spec/introduction.html>) | **40** | 3 | 1 | 0 | 2 | 1 | 2 | 3 | Static nullability and sealed variants. Managed references and exceptions shape common JVM code. |
| [Mercury](<http://www.mercurylang.org>) | **40** | 3 | 1 | 1 | 2 | 1 | 2 | 1 | Types, modes and determinism track effects of calling predicates. Logic search differs from direct procedures. |
| [COBOL](<https://en.wikipedia.org/wiki/COBOL>) | **39** | 2 | 3 | 1 | 1 | 1 | 0 | 3 | Record layout and explicit data descriptions align well. Decimal business data and file operations dominate. |
| [Julia](<http://julialang.org/>) | **39** | 1 | 2 | 1 | 2 | 2 | 1 | 2 | Multiple dispatch, typed inline data, views, generated functions and a managed runtime. |
| [Haskell](<https://www.haskell.org/onlinereport/haskell2010/>) | **38** | 3 | 1 | 0 | 2 | 2 | 2 | 1 | Typed failures and exhaustive algebraic alternatives are familiar. Non-strict evaluation and explicit effects go much further. |
| [Typed Racket](<https://docs.racket-lang.org/ts-guide/>) | **38** | 3 | 1 | 0 | 2 | 3 | 0 | 2 | Static types and occurrence typing combined with Racket macros. |
| [Visual Basic .NET](<https://docs.microsoft.com/dotnet/visual-basic/>) | **38** | 2 | 2 | 0 | 2 | 1 | 1 | 3 | Managed objects, value structs, exception handling and optional implicit conversions. |
| [WebAssembly](<https://webassembly.org/specs/>) | **38** | 3 | 3 | 1 | 1 | 0 | 0 | 2 | Typed instructions and directly addressable linear memory. Core execution is stack-based. |
| [Java](<https://docs.oracle.com/javase/specs/>) | **36** | 2 | 1 | 0 | 2 | 1 | 2 | 3 | Static types, exceptions, managed object references and shared-memory threads. |
| [SystemVerilog](<https://en.wikipedia.org/wiki/SystemVerilog>) | **36** | 2 | 3 | 0 | 2 | 1 | 1 | 1 | Packed values, assertions and simulation processes coexist with higher-level verification constructs. |
| [Agda](<http://wiki.portal.chalmers.se/agda>) | **35** | 3 | 1 | 0 | 2 | 3 | 0 | 1 | Dependent types, total functions and evaluation during type checking. Computational proof is central. |
| [Gallina (Coq / Rocq)](<https://coq.inria.fr/>) | **35** | 3 | 1 | 0 | 2 | 3 | 0 | 1 | Dependent types, total functions and proof terms. Gallina computational core. |
| [OCaml](<http://ocaml.org>) | **35** | 3 | 1 | 0 | 2 | 1 | 1 | 2 | Strict values, variants, patterns and modules. Managed heaps and exceptions are ordinary. |
| [PureScript](<https://www.purescript.org>) | **35** | 3 | 1 | 0 | 2 | 1 | 1 | 2 | Strict typed functional code, algebraic values and explicit effects. |
| [Reason](<https://reasonml.github.io/>) | **35** | 3 | 1 | 0 | 2 | 1 | 1 | 2 | Alternative source syntax for OCaml with substantially shared core semantics. |
| [Standard ML of New Jersey](<https://www.smlnj.org/>) | **35** | 3 | 1 | 0 | 2 | 1 | 1 | 2 | Standard ML with implementation extensions including first-class continuations. |
| [VHDL](<https://en.wikipedia.org/wiki/VHDL>) | **35** | 3 | 3 | 0 | 1 | 1 | 1 | 1 | Strong types and concurrent processes. Signal updates follow simulation semantics. |
| [WebGPU Shading Language](<https://www.w3.org/TR/WGSL/>) | **35** | 3 | 3 | 0 | 1 | 1 | 0 | 2 | Typed values, explicit shader address spaces and restricted control flow. |
| [Common Lisp](<http://common-lisp.net/>) | **34** | 0 | 1 | 1 | 2 | 3 | 1 | 2 | Macros and a resumable condition system give an unusual parallel to fault handlers. Values are generally managed. |
| [Forth](<https://en.wikipedia.org/wiki/Forth_(programming_language)>) | **34** | 0 | 3 | 2 | 1 | 2 | 0 | 1 | Explicit memory and compile-time word definitions in a stack language. |
| [Hack](<http://hacklang.org/>) | **34** | 2 | 1 | 0 | 2 | 1 | 1 | 3 | Static checking for PHP-style values, generics and asynchronous operations. |
| [HLSL](<https://en.wikipedia.org/wiki/High-Level_Shading_Language>) | **34** | 2 | 3 | 0 | 1 | 2 | 0 | 2 | Typed GPU values, resources and shader entry points. |
| [NimScript](<https://nim-lang.org/docs/nimscript.html>) | **34** | 2 | 1 | 0 | 1 | 3 | 0 | 4 | Nim’s compile-time scripting environment with a restricted runtime. |
| [Processing](<http://processing.org>) | **34** | 2 | 1 | 0 | 2 | 1 | 1 | 3 | Java-style typed objects and a drawing loop over a managed runtime. |
| [Elm](<http://elm-lang.org>) | **33** | 3 | 1 | 0 | 2 | 1 | 0 | 2 | Closed variants and Result with pure transformations and a managed runtime. |
| [Standard ML](<http://sml-family.org>) | **33** | 3 | 1 | 0 | 2 | 1 | 0 | 2 | Strict typed values, algebraic datatypes and exhaustive patterns. Standard ML leaves storage management to the implementation. |
| [GLSL](<https://en.wikipedia.org/wiki/OpenGL_Shading_Language>) | **31** | 2 | 3 | 0 | 1 | 1 | 0 | 2 | Typed vectors, matrices and shader stages. Storage is supplied by the graphics pipeline. |
| [ALGOL 60](<https://en.wikipedia.org/wiki/ALGOL_60>) | **30** | 2 | 2 | 0 | 1 | 1 | 0 | 3 | Block-scoped typed procedures, including call-by-name parameters. |
| [Native assembly (family baseline)](<https://en.wikipedia.org/wiki/Assembly_language>) | **30** | 0 | 4 | 2 | 0 | 0 | 0 | 2 | Conventional native assembly baseline. The ISA fixes register and memory effects. |
| [Simula](<https://en.wikipedia.org/wiki/Simula>) | **30** | 2 | 2 | 0 | 1 | 1 | 0 | 3 | Block structure and procedures combined with classes, object references and coroutines. |
| [Elixir](<https://elixir-lang.org>) | **29** | 0 | 1 | 0 | 1 | 3 | 3 | 2 | BEAM process isolation and pattern matching combined with compile-time macros. |
| [Factor](<https://factorcode.org/>) | **29** | 0 | 1 | 2 | 1 | 2 | 1 | 1 | Stack effects, quotations, staged words and a managed heap. |
| [LFE](<https://en.wikipedia.org/wiki/LFE_(programming_language)>) | **29** | 0 | 1 | 0 | 1 | 3 | 3 | 2 | Lisp macros combined with Erlang-style managed processes and messages. |
| [Groovy](<http://groovy-lang.org/>) | **28** | 1 | 1 | 0 | 1 | 2 | 1 | 3 | Optional static compilation over dynamic JVM object semantics. |
| [Raku](<https://www.raku.org/>) | **28** | 1 | 1 | 0 | 1 | 2 | 1 | 3 | Gradual types, multimethods, junctions and compile-time phases. |
| [Red](<http://www.red-lang.org/>) | **28** | 1 | 1 | 1 | 1 | 2 | 0 | 2 | Dynamic values and dialect blocks. The separate Red/System language has different storage semantics. |
| [Clojure](<https://clojure.org>) | **26** | 0 | 1 | 0 | 1 | 3 | 2 | 2 | Persistent values, macros, coordinated state and a managed runtime. |
| [TypeScript](<http://www.typescriptlang.org/>) | **26** | 2 | 1 | 0 | 1 | 1 | 0 | 3 | Structural types are erased at runtime. Effect handling and heap behaviour come from JavaScript. |
| [VBA](<https://en.wikipedia.org/wiki/Visual_Basic_for_Applications>) | **26** | 1 | 2 | 0 | 1 | 1 | 0 | 3 | Classic VB-style records, Automation objects and On Error. |
| [Visual Basic](<https://msdn.microsoft.com/en-us/library/windows/desktop/ms788229.aspx>) | **26** | 1 | 2 | 0 | 1 | 1 | 0 | 3 | Classic VB provides records, reference-counted objects and On Error control flow. |
| [Erlang](<https://www.erlang.org>) | **24** | 0 | 1 | 0 | 1 | 1 | 3 | 2 | Pattern matches, process isolation and message passing. Values live in managed process heaps. |
| [LabVIEW G](<http://www.ni.com/labview>) | **24** | 1 | 2 | 0 | 1 | 0 | 2 | 1 | Typed wires carry values between nodes. Data availability determines execution order. |
| [Verilog](<https://en.wikipedia.org/wiki/Verilog>) | **24** | 1 | 2 | 0 | 1 | 1 | 1 | 1 | Bit widths, events and scheduled assignments model circuits. |
| [ActionScript](<https://en.wikipedia.org/wiki/ActionScript>) | **23** | 1 | 1 | 0 | 1 | 1 | 0 | 3 | Optional type annotations and event-driven objects. ActionScript 3 baseline. |
| [GDScript](<http://docs.godotengine.org/en/3.0/getting_started/scripting/gdscript/gdscript_basics.html>) | **23** | 1 | 1 | 0 | 1 | 1 | 0 | 3 | Optional static typing with engine-managed objects and reference-counted resources. |
| [luau](<https://roblox.github.io/luau/>) | **23** | 1 | 1 | 0 | 1 | 1 | 0 | 3 | Gradual typing adds static checks to a Lua-derived execution model. |
| [Modelica](<http://www.modelica.org/>) | **23** | 2 | 2 | 0 | 1 | 0 | 0 | 1 | Typed equations, components and event-driven continuous-time simulation. |
| [PHP](<https://php.net>) | **23** | 1 | 1 | 0 | 1 | 1 | 0 | 3 | Runtime-enforced declarations coexist with dynamic values, arrays and exceptions. |
| [PowerShell](<http://microsoft.com/powershell>) | **23** | 1 | 1 | 0 | 1 | 1 | 1 | 2 | Object pipelines, dynamic binding and terminating or nonterminating errors. |
| [JavaScript](<https://ecma-international.org/publications-and-standards/standards/ecma-262/>) | **21** | 0 | 1 | 0 | 1 | 1 | 1 | 3 | Eager procedures and typed-array views coexist with dynamic objects, promises and garbage collection. |
| [Python](<https://docs.python.org/3/reference/>) | **21** | 0 | 1 | 0 | 1 | 1 | 1 | 3 | Eager calls, memory views and context managers. Ordinary Python uses dynamic dispatch and exceptions. |
| [Racket](<http://racket-lang.org>) | **21** | 0 | 1 | 0 | 1 | 3 | 0 | 2 | Language extension and macro expansion are first-class design concerns. |
| [Ruby](<https://www.ruby-lang.org>) | **21** | 0 | 1 | 0 | 1 | 1 | 1 | 3 | Dynamic object messages, blocks, exception unwinding and managed storage. |
| [SAS](<https://www.sas.com>) | **21** | 1 | 2 | 0 | 1 | 0 | 0 | 2 | Data-step variables, record processing and declarative procedures. |
| [Scheme](<http://www.scheme-reports.org/>) | **21** | 0 | 1 | 0 | 1 | 3 | 0 | 2 | First-class procedures, lexical scope, macros and managed objects. |
| [Simulink](<https://www.mathworks.com/products/simulink.html?s_cid=wiki_simulink_2>) | **21** | 1 | 2 | 0 | 1 | 0 | 1 | 1 | Typed signal flows execute according to sample times and model scheduling. |
| [BASIC](<https://en.wikipedia.org/wiki/BASIC>) | **20** | 1 | 1 | 0 | 1 | 0 | 0 | 3 | Traditional BASIC baseline with numeric/string variables and direct control flow. |
| [Applescript](<https://developer.apple.com/library/content/documentation/AppleScript/Conceptual/AppleScriptX/AppleScriptX.html>) | **19** | 0 | 1 | 0 | 1 | 1 | 0 | 3 | Dynamic object specifiers and events sent to applications. |
| [Emacs Lisp](<https://en.wikipedia.org/wiki/Emacs_Lisp>) | **19** | 0 | 1 | 0 | 1 | 2 | 0 | 2 | Dynamic Lisp objects and macros in the Emacs runtime. |
| [Lisp (family baseline)](<https://en.wikipedia.org/wiki/Lisp_(programming_language)>) | **19** | 0 | 1 | 0 | 1 | 2 | 0 | 2 | Lisp family baseline for symbolic, list-oriented programming. Specific dialects have their own entries. |
| [Lua](<https://www.lua.org/manual/5.4/>) | **19** | 0 | 1 | 0 | 1 | 1 | 0 | 3 | Tables, eager calls, multiple returns and protected calls. Ordinary objects live in a collected heap. |
| [Perl](<https://perldoc.perl.org/File::Spec>) | **19** | 0 | 1 | 0 | 1 | 1 | 0 | 3 | Dynamic scalars, lists, hashes and context-sensitive expression results. |
| [PostScript](<https://en.wikipedia.org/wiki/PostScript>) | **19** | 0 | 1 | 1 | 1 | 1 | 0 | 1 | Stack evaluation, dynamic dictionaries and save/restore virtual memory. |
| [Squirrel](<http://squirrel-lang.org/>) | **19** | 0 | 1 | 0 | 1 | 1 | 0 | 3 | Dynamic tables, classes, reference counting and generators. |
| [Verilog-A](<https://www.accellera.org/downloads/standards/v-ams>) | **19** | 1 | 2 | 0 | 1 | 0 | 0 | 1 | Continuous-time analogue signals and equations drive simulation. |
| [Wren](<https://wren.io/>) | **19** | 0 | 1 | 0 | 1 | 1 | 0 | 3 | Dynamic classes, a collected heap and cooperatively scheduled fibers. |
| [GNU Octave](<https://gnu.org/software/octave/>) | **18** | 0 | 2 | 0 | 1 | 0 | 0 | 2 | Matrix-oriented evaluation and copy-on-write arrays. |
| [MATLAB](<http://mathworks.com/products/matlab>) | **18** | 0 | 2 | 0 | 1 | 0 | 0 | 2 | Eager numerical arrays with value semantics and copy-on-write. |
| [XQuery](<http://www.w3.org/XML/Query/>) | **18** | 1 | 1 | 0 | 1 | 1 | 0 | 1 | Sequence expressions, typed values and declarative XML queries. |
| XSLT | **18** | 1 | 1 | 0 | 1 | 1 | 0 | 1 | Tree transformation by templates and patterns. |
| [REBOL](<http://www.rebol.com>) | **16** | 0 | 1 | 0 | 1 | 1 | 0 | 2 | Dynamic values and executable blocks support domain-specific dialects. |
| [Smalltalk](<https://en.wikipedia.org/wiki/Smalltalk>) | **16** | 0 | 1 | 0 | 1 | 1 | 0 | 2 | Dynamic message sends, object identity, blocks and exceptions. |
| [Wolfram Language](<https://www.wolfram.com/language/>) | **16** | 0 | 1 | 0 | 1 | 2 | 0 | 1 | Symbolic expressions, rules and pattern-driven evaluation. |
| [awk](<http://www.cs.princeton.edu/~bwk/btl.mirror/>) | **14** | 0 | 1 | 0 | 1 | 0 | 0 | 2 | Record-oriented pattern/action execution and associative arrays. |
| [R](<https://www.r-project.org>) | **14** | 0 | 1 | 0 | 1 | 0 | 0 | 2 | Vectorised operations, promises and arrays in a managed statistical language. |
| [Tcl](<http://www.tcl.tk>) | **13** | 0 | 0 | 0 | 1 | 0 | 0 | 3 | Commands interpret string-like values and completion codes. |
| [APL](<https://en.wikipedia.org/wiki/APL_(programming_language)>) | **11** | 0 | 1 | 0 | 1 | 0 | 0 | 1 | Array primitives and rank-polymorphic evaluation dominate. |
| [J](<http://www.jsoftware.com>) | **11** | 0 | 1 | 0 | 1 | 0 | 0 | 1 | Array verbs, rank and tacit composition. |
| [K](<https://en.wikipedia.org/wiki/K_(programming_language)>) | **11** | 0 | 1 | 0 | 1 | 0 | 0 | 1 | Concise array transformations over vectors, lists and dictionaries. |
| [q (Kx)](<https://en.wikipedia.org/wiki/Q_(programming_language_from_Kx_Systems)>) | **11** | 0 | 1 | 0 | 1 | 0 | 0 | 1 | Array evaluation plus tables, queries and vector primitives. Kx q. |
| [Bash](<https://www.gnu.org/software/bash/>) | **10** | 0 | 0 | 0 | 1 | 0 | 0 | 2 | Pipelines, exit statuses and word expansion organise execution. |
| [Logo](<https://en.wikipedia.org/wiki/Logo_(programming_language)>) | **10** | 0 | 0 | 0 | 1 | 0 | 0 | 2 | List-oriented procedures and dynamically typed inputs. |
| [Scratch](<https://scratch.mit.edu/>) | **10** | 0 | 0 | 0 | 1 | 0 | 1 | 1 | Event-driven blocks and cooperative scripts over shared state. |
| [Prolog](<https://en.wikipedia.org/wiki/Prolog>) | **9** | 0 | 1 | 0 | 1 | 0 | 0 | 0 | Terms, unification, search and backtracking dominate ordinary programs. |
| [jq](<https://stedolan.github.io/jq/>) | **8** | 0 | 0 | 0 | 1 | 0 | 0 | 1 | Filters can emit streams of zero or more values per input. |
| ABAP Core Data Services | **4** | 1 | 0 | 0 | 0 | 0 | 0 | 0 | Declarative typed data definitions and relational queries. |
| [Datalog](<https://en.wikipedia.org/wiki/Datalog>) | **4** | 1 | 0 | 0 | 0 | 0 | 0 | 0 | Facts and declarative inference rules reach a fixed point. |
| [GraphQL](<http://graphql.org/>) | **4** | 1 | 0 | 0 | 0 | 0 | 0 | 0 | Typed selection and validation for queries over a schema. |
| [SQL](<https://modern-sql.com/standard>) | **4** | 1 | 0 | 0 | 0 | 0 | 0 | 0 | Declarative relations, bags, nulls and set operations. Standard relational core. |
| [TLA+](<https://en.wikipedia.org/wiki/TLA+>) | **4** | 1 | 0 | 0 | 0 | 0 | 0 | 0 | State predicates, action relations and temporal logic specify possible behaviours. |
| [Cypher Query Language](<https://neo4j.com/developer/cypher-query-language/>) | **0** | 0 | 0 | 0 | 0 | 0 | 0 | 0 | Declarative pattern matching over property graphs. |
| [SPARQL](<https://en.wikipedia.org/wiki/SPARQL>) | **0** | 0 | 0 | 0 | 0 | 0 | 0 | 0 | Graph pattern matching and multiset solution mappings. |

## Catalog coverage

Source: [PLDB public catalog](<https://pldb.io/csv.html>), 5,187 records, CSV SHA-256 `49bfb4a3419f04bd…`. Included primary categories: assembly, bytecode, contractLanguage, dataFlow, grammarLanguage, hardwareDescriptionLanguage, ir, pl, queryLanguage, shadingLanguage, stylesheetLanguage, template, visual. Excluded entries marked esolang or carrying an esolang URL. Individual profiles above can extend these categories. Catalog classification is imperfect. Names can include dialects, families, and historical implementations.

Of the 3,714 additional entries, 54 have a catalog field that narrows the possible score. 3,660 have no usable field for this calculation. For 38, PLDB also identifies a directly related scored language. A relative’s score is shown as a reference only. An uninformative interval is labelled unknown. Catalog flags sometimes describe optional modes and can be wrong.

### How catalog bounds work

Start each axis at 0–4. A recorded positive flag for static typing, structs, manual memory management, exceptions, generics or macros, message passing or threads, or both functions and assignment raises the corresponding minimum to 1. Structs plus pointers raise layout to at least 2. An explicit negative static-typing flag caps the types axis at 2. Unrecorded flags impose no constraint. Combine endpoints with the same weights as the main scores. These are conditional bounds on a rubric, with no statistical confidence level. No midpoint estimate is implied.

### Provisional scores for the long tail

38 entries inherit the median of directly related scored profiles recorded by PLDB. 405 have a rough estimate from peers with overlapping semantic descriptors. Holding out one directly scored profile at a time yielded an estimate for 77 profiles, with mean absolute error of 13.4 points against the manual ratings. That check covers familiar, documented languages. Error on older and sparsely documented entries may be larger.

For the remaining 3,271, the table shows the same baseline of 35, the median of the scored profiles. The baseline contains no language-specific judgement. A catalog interval, when available, constrains an estimate to that range.

### How the analogy estimate works

Extract descriptors such as region-based storage, actor messaging, lazy evaluation and hardware descriptions from catalog prose, semantic feature flags and selected family tags. Compare descriptor sets by intersection size divided by union size. Require two shared descriptors or one shared family tag, and overlap of at least 0.22. Average scores of up to eight closest peers weighted by squared overlap, dropping peers below 70% of the best overlap. The table names up to three peers. References to a paradigm can be incidental. Historical languages with similar descriptions can behave quite differently.

### Additional catalog entries

| Entry | Category | Estimate /100 | Basis | Possible score from flags | Catalog evidence | Peers or relative |
| --- | --- | --- | --- | --- | --- | --- |
| [$](<https://pldb.io/concepts/dollar-sign.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [.QL](<https://pldb.io/concepts/dot-ql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [1.pak](<https://pldb.io/concepts/1-pak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [1C Enterprise Script](<https://pldb.io/concepts/1c-enterprise.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [2-pak](<https://pldb.io/concepts/2-pak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [20-GATE](<https://pldb.io/concepts/20-gate.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [2lisp](<https://pldb.io/concepts/2lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [2OBJ](<https://pldb.io/concepts/2obj.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [3-LISP](<https://pldb.io/concepts/3-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [3APL](<https://pldb.io/concepts/3apl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [3D Logo](<https://pldb.io/concepts/3d-logo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [3DComposer](<https://pldb.io/concepts/3dcomposer.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [3RIP](<https://pldb.io/concepts/3rip.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [4th Dimension](<https://pldb.io/concepts/4th-dimension.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [51forth](<https://pldb.io/concepts/51forth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [6gunz](<https://pldb.io/concepts/6gunz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [8th](<https://pldb.io/concepts/8th.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [a Lisp Environment](<https://pldb.io/concepts/ale.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [A#](<https://pldb.io/concepts/a-sharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [A+](<https://pldb.io/concepts/aplus.html>) | pl | 12 | Analogy | Unknown | — | J, K, R |
| [A++](<https://pldb.io/concepts/aplusplus.html>) | pl | 13 | Analogy | Unknown | — | Tcl |
| [A51 Assembly](<https://pldb.io/concepts/a51.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [AArch64](<https://pldb.io/concepts/aarch64.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Aardappel](<https://pldb.io/concepts/aardappel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Aardvark](<https://pldb.io/concepts/aardvark.html>) | pl | 74 | Analogy | 10–100 | manual memory, exceptions | C3 |
| [ABAL](<https://pldb.io/concepts/abal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Abbreviated Test Language for All Systems](<https://pldb.io/concepts/abbreviated-test-language-for-all-systems.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABC](<https://pldb.io/concepts/abc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABC 80](<https://pldb.io/concepts/abc-80.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABC ALGOL](<https://pldb.io/concepts/abc-algol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABC++](<https://pldb.io/concepts/abcpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABCL/c+](<https://pldb.io/concepts/abcl-cp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABCL/f](<https://pldb.io/concepts/abcl-f.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABEL](<https://pldb.io/concepts/abel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABLE](<https://pldb.io/concepts/able.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [abs](<https://pldb.io/concepts/abs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABSET](<https://pldb.io/concepts/abset.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Abstract State Machine Language](<https://pldb.io/concepts/abstract-state-machine-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Abstracto](<https://pldb.io/concepts/abstracto.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ABSYS](<https://pldb.io/concepts/absys.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Abyss](<https://pldb.io/concepts/abyss.html>) | pl | 62 | Analogy | 14–100 | static typing, structs, pointers, generics or macros | C, Rust, C3 |
| [AC Toolbox](<https://pldb.io/concepts/ac-toolbox.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACCENT](<https://pldb.io/concepts/accent.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACL](<https://pldb.io/concepts/acl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACL2](<https://pldb.io/concepts/acl2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Acme](<https://pldb.io/concepts/acme.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Acore](<https://pldb.io/concepts/acore.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACORN](<https://pldb.io/concepts/acorn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Acorn Atom](<https://pldb.io/concepts/acorn-atom.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [acorn-lang](<https://pldb.io/concepts/acorn-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Acornsoft Logo](<https://pldb.io/concepts/acornsoft-logo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACOS](<https://pldb.io/concepts/acos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACSI-Matic](<https://pldb.io/concepts/acsi-matic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACSL](<https://pldb.io/concepts/acsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACT ONE](<https://pldb.io/concepts/act-one.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ACT-III](<https://pldb.io/concepts/act-iii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Actalk](<https://pldb.io/concepts/actalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Action Code Script](<https://pldb.io/concepts/action-code-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Action!](<https://pldb.io/concepts/action.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Active Language I](<https://pldb.io/concepts/active-language-i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Active-U-Datalog](<https://pldb.io/concepts/active-u-datalog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ActiveVFP](<https://pldb.io/concepts/activevfp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Actor](<https://pldb.io/concepts/actor.html>) | pl | 39 | Analogy | Unknown | — | Java, Simula, Vala |
| [Actor-Based Concurrent Language](<https://pldb.io/concepts/abcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Actors](<https://pldb.io/concepts/actors.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Actus](<https://pldb.io/concepts/actus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ad-hoc](<https://pldb.io/concepts/ad-hoc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ada 95](<https://pldb.io/concepts/ada-95.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ada 9X](<https://pldb.io/concepts/ada-9x.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ada/TL](<https://pldb.io/concepts/ada-tl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ADABTPL](<https://pldb.io/concepts/adabtpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Adagio](<https://pldb.io/concepts/adagio.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ADAM](<https://pldb.io/concepts/adam.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [adamant](<https://pldb.io/concepts/adamant.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Adaplex](<https://pldb.io/concepts/adaplex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Address](<https://pldb.io/concepts/address.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Adenine](<https://pldb.io/concepts/adenine-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Adept](<https://pldb.io/concepts/adept.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ADES](<https://pldb.io/concepts/ades.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ADES II](<https://pldb.io/concepts/ades-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Aditi](<https://pldb.io/concepts/aditi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ADLIB](<https://pldb.io/concepts/adlib.html>) | pl | 50 | Relative | Unknown | — | Pascal |
| [Advanced Continuous Simulation Language](<https://pldb.io/concepts/advanced-continuous-simulation-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Adventure Game Studio Script](<https://pldb.io/concepts/ags-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Advice Taker](<https://pldb.io/concepts/advice-taker.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AED](<https://pldb.io/concepts/aed.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AEPL](<https://pldb.io/concepts/aepl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AESOP](<https://pldb.io/concepts/aesop.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Afnix](<https://pldb.io/concepts/afnix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AGC](<https://pldb.io/concepts/apollo-guidance-computer.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Agent-K](<https://pldb.io/concepts/agent-k.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AgentSpeak](<https://pldb.io/concepts/agentspeak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Agilent VEE](<https://pldb.io/concepts/keysight-vee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AGL](<https://pldb.io/concepts/agl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Agora](<https://pldb.io/concepts/agora.html>) | pl | 41 | Analogy | Unknown | — | Objective-C, Smalltalk |
| [AIDA](<https://pldb.io/concepts/aida.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AIDS](<https://pldb.io/concepts/aids.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AIL](<https://pldb.io/concepts/ail.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [Aime](<https://pldb.io/concepts/aime.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AIMMS](<https://pldb.io/concepts/aimms.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AIR](<https://pldb.io/concepts/air.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [Ait](<https://pldb.io/concepts/ait.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Aith](<https://pldb.io/concepts/aith.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AKL](<https://pldb.io/concepts/akl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AL](<https://pldb.io/concepts/al.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALADIN](<https://pldb.io/concepts/aladin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alambik](<https://pldb.io/concepts/alambik.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [alan](<https://pldb.io/concepts/alan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALBA](<https://pldb.io/concepts/alba.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [albatross](<https://pldb.io/concepts/albatross.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALCOR](<https://pldb.io/concepts/alcor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Aldat](<https://pldb.io/concepts/aldat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALDES](<https://pldb.io/concepts/aldes.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Aldor](<https://pldb.io/concepts/aldor.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [Aldwych](<https://pldb.io/concepts/aldwych.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALEC](<https://pldb.io/concepts/alec.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALEF](<https://pldb.io/concepts/alef.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALEPH](<https://pldb.io/concepts/aleph.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [alfred](<https://pldb.io/concepts/alfred.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Algae](<https://pldb.io/concepts/algae.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Algebraic Compiler](<https://pldb.io/concepts/algebraic-compiler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Algebraic Logic Functional](<https://pldb.io/concepts/alf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Algebraic modeling language](<https://pldb.io/concepts/algebraic-modeling-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGEM](<https://pldb.io/concepts/algem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGERNON](<https://pldb.io/concepts/algernon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGO](<https://pldb.io/concepts/algo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [algobox](<https://pldb.io/concepts/algobox.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Algol](<https://pldb.io/concepts/algol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGOL 58](<https://pldb.io/concepts/algol-58.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGOL 68-R](<https://pldb.io/concepts/algol-68-r.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGOL 68-RT](<https://pldb.io/concepts/algol-68-rt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGOL N](<https://pldb.io/concepts/algol-n.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGOL W](<https://pldb.io/concepts/algol-w.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGOL X](<https://pldb.io/concepts/algol-x.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGOL-E](<https://pldb.io/concepts/algol-e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALGY](<https://pldb.io/concepts/algy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alice](<https://pldb.io/concepts/alice.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALJABR](<https://pldb.io/concepts/aljabr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Allegro Common Lisp](<https://pldb.io/concepts/allegro-common-lisp.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [ALLO](<https://pldb.io/concepts/allo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alloy](<https://pldb.io/concepts/alloy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alma](<https://pldb.io/concepts/alma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alma](<https://pldb.io/concepts/alma-007.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alma-0](<https://pldb.io/concepts/alma-0.html>) | pl | 58 | Analogy | Unknown | — | F#, Ada, C# |
| [Alma-O](<https://pldb.io/concepts/alma-o.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Almide](<https://pldb.io/concepts/almide.html>) | pl | 42 | Analogy | 6–100 | static typing, generics or macros | TypeScript, Austral |
| [ALMIR](<https://pldb.io/concepts/almir.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Almquist shell](<https://pldb.io/concepts/almquist-shell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alonzo](<https://pldb.io/concepts/alonzo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alpaca](<https://pldb.io/concepts/alpaca.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALPAK](<https://pldb.io/concepts/alpak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alpha](<https://pldb.io/concepts/alpha-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AlphaBasic](<https://pldb.io/concepts/alphabasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AlphaPop](<https://pldb.io/concepts/alphapop.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AlpHard](<https://pldb.io/concepts/alphard.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alphard](<https://pldb.io/concepts/alphard-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alpine Abuild](<https://pldb.io/concepts/alpine-abuild.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALPS](<https://pldb.io/concepts/alps.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALTAC](<https://pldb.io/concepts/altac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Altair BASIC](<https://pldb.io/concepts/altair-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ALTRAN](<https://pldb.io/concepts/altran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AluAsm](<https://pldb.io/concepts/aluasm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Alumina](<https://pldb.io/concepts/alumina.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [amalthea](<https://pldb.io/concepts/amalthea.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Amanda](<https://pldb.io/concepts/amanda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Amazon Redshift](<https://pldb.io/concepts/redshift.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Amber](<https://pldb.io/concepts/amber.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Amber](<https://pldb.io/concepts/amber-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AmbientTalk](<https://pldb.io/concepts/ambienttalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMBIT](<https://pldb.io/concepts/ambit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMBIT/G](<https://pldb.io/concepts/ambit-g.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMBIT/L](<https://pldb.io/concepts/ambit-l.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMBUSH](<https://pldb.io/concepts/ambush.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Amiga E](<https://pldb.io/concepts/amiga-e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AmigaBASIC](<https://pldb.io/concepts/amigabasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Amigas](<https://pldb.io/concepts/amiga-programming-languages.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMOS](<https://pldb.io/concepts/amos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMPL](<https://pldb.io/concepts/ampl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMPPL-I](<https://pldb.io/concepts/amppl-i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMPPL-II](<https://pldb.io/concepts/amppl-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMTRAN](<https://pldb.io/concepts/amtran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AMTRAN 70](<https://pldb.io/concepts/amtran-70.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Amulet](<https://pldb.io/concepts/amulet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ana](<https://pldb.io/concepts/ana.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [And/Or](<https://pldb.io/concepts/and-or.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Andante](<https://pldb.io/concepts/andante.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Andorra](<https://pldb.io/concepts/andorra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Andorra-I](<https://pldb.io/concepts/andorra-i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Angelscript](<https://pldb.io/concepts/angelscript.html>) | pl | 45 | Analogy | Unknown | — | Haskell, Go |
| [ANNA](<https://pldb.io/concepts/anna.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ANS MUMPS](<https://pldb.io/concepts/ans-mumps.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ANSI BASIC](<https://pldb.io/concepts/ansi-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ante](<https://pldb.io/concepts/ante.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [antha](<https://pldb.io/concepts/antha.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ANTLR](<https://pldb.io/concepts/antlr.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APACHE](<https://pldb.io/concepts/apache.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Apache Lucene](<https://pldb.io/concepts/lucene-query-syntax.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [APAR](<https://pldb.io/concepts/apar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APAREL](<https://pldb.io/concepts/aparel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APE100](<https://pldb.io/concepts/ape100.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ApeScript](<https://pldb.io/concepts/apescript.html>) | pl | 21 | Analogy | Unknown | — | Python, Ruby |
| [Apex](<https://pldb.io/concepts/apex.html>) | pl | 56 | Analogy | 5–100 | exceptions | Crystal |
| [API Blueprint](<https://pldb.io/concepts/api-blueprint.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APL-GPSS](<https://pldb.io/concepts/apl-gpss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APL/HP](<https://pldb.io/concepts/apl-hp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APL/Z80](<https://pldb.io/concepts/apl-z80.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APL2](<https://pldb.io/concepts/apl2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [aplette](<https://pldb.io/concepts/aplette.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APLGOL](<https://pldb.io/concepts/aplgol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APLGOL-2](<https://pldb.io/concepts/aplgol-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APLO](<https://pldb.io/concepts/aplo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APLX](<https://pldb.io/concepts/aplx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APOSTLE](<https://pldb.io/concepts/apostle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APPL/A](<https://pldb.io/concepts/appl-a.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Apple BASIC](<https://pldb.io/concepts/apple-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Applesoft BASIC](<https://pldb.io/concepts/applesoft-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APPLOG](<https://pldb.io/concepts/applog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [april](<https://pldb.io/concepts/april.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APROL](<https://pldb.io/concepts/aprol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [APSE](<https://pldb.io/concepts/apse.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [aQasm](<https://pldb.io/concepts/aqasm.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [AQL](<https://pldb.io/concepts/aql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Aquarius Prolog](<https://pldb.io/concepts/aquarius-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ARABLAN](<https://pldb.io/concepts/arablan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [arbortext-command-language](<https://pldb.io/concepts/arbortext-command-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Arc](<https://pldb.io/concepts/arc.html>) | pl | 21 | Analogy | 3–100 | generics or macros | Racket |
| [Arc Assembly](<https://pldb.io/concepts/arc-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [ARCHI](<https://pldb.io/concepts/archi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Arctic](<https://pldb.io/concepts/arctic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Arduino Programming Language](<https://pldb.io/concepts/arduino.html>) | pl | 66 | Relative | Unknown | — | C++ |
| [arend](<https://pldb.io/concepts/arend.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ARexx](<https://pldb.io/concepts/arexx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Argon](<https://pldb.io/concepts/argon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Argos](<https://pldb.io/concepts/argos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Argus](<https://pldb.io/concepts/argus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ARITH-MATIC](<https://pldb.io/concepts/arith-matic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Arjuna](<https://pldb.io/concepts/arjuna.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ARK](<https://pldb.io/concepts/ark.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ark](<https://pldb.io/concepts/ark-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ArkScript](<https://pldb.io/concepts/arkscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ARM](<https://pldb.io/concepts/arm.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Armani](<https://pldb.io/concepts/armani.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Armed Bear Common Lisp](<https://pldb.io/concepts/abcl-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Arquero](<https://pldb.io/concepts/arquero.html>) | dataFlow | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [arret](<https://pldb.io/concepts/arret.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [arrow](<https://pldb.io/concepts/arrow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ARTA](<https://pldb.io/concepts/arta.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ARTSPEAK](<https://pldb.io/concepts/artspeak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Arturo](<https://pldb.io/concepts/arturo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASDF](<https://pldb.io/concepts/asdf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASF+SDF](<https://pldb.io/concepts/asf-sdf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASHMEDAI](<https://pldb.io/concepts/ashmedai.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASIC](<https://pldb.io/concepts/asic-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Asm.js](<https://pldb.io/concepts/asmjs.html>) | ir | 69 | Analogy | Unknown | — | Hare, Austral |
| [Asomiya](<https://pldb.io/concepts/asomiya.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASP](<https://pldb.io/concepts/asp.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASP.NET](<https://pldb.io/concepts/asp.net.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AspectC++](<https://pldb.io/concepts/aspectcpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AspectJ](<https://pldb.io/concepts/aspectj.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASPEN](<https://pldb.io/concepts/aspen.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASPOL](<https://pldb.io/concepts/aspol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AssemblyScript](<https://pldb.io/concepts/assemblyscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [associons](<https://pldb.io/concepts/associons.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Asspegique](<https://pldb.io/concepts/asspegique.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Astatine](<https://pldb.io/concepts/astatine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ASTLOG](<https://pldb.io/concepts/astlog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [astro](<https://pldb.io/concepts/astro.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Atari BASIC](<https://pldb.io/concepts/atari-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Atari Microsoft BASIC](<https://pldb.io/concepts/atari-microsoft-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Atari ST BASIC](<https://pldb.io/concepts/atari-st-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Atlas Autocode](<https://pldb.io/concepts/atlas-autocode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ATLAS Transformation Language](<https://pldb.io/concepts/atlas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Atmel AVR](<https://pldb.io/concepts/atmel-avr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ATOL](<https://pldb.io/concepts/atol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Atom](<https://pldb.io/concepts/atom.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Atomese](<https://pldb.io/concepts/atomese.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [atomo](<https://pldb.io/concepts/atomo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Atomos](<https://pldb.io/concepts/atomos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Attempto Controlled English](<https://pldb.io/concepts/attempto.html>) | pl | 8 | Analogy | Unknown | — | jq |
| [aubit-4gl](<https://pldb.io/concepts/aubit-4gl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Augeas](<https://pldb.io/concepts/augeas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Augment](<https://pldb.io/concepts/augment.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Augmented Backus-Naur Form](<https://pldb.io/concepts/abnf.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AUI](<https://pldb.io/concepts/aui-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Aurora](<https://pldb.io/concepts/aurora.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AUTASIM](<https://pldb.io/concepts/autasim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Autocode](<https://pldb.io/concepts/autocode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AUTOCODER](<https://pldb.io/concepts/autocoder.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [AUTOCODER II](<https://pldb.io/concepts/autocoder-ii.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [AUTOCODER III](<https://pldb.io/concepts/autocoder-iii.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [AUTODRAFT](<https://pldb.io/concepts/autodraft.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AUTOGRP](<https://pldb.io/concepts/autogrp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AutoHotkey](<https://pldb.io/concepts/autohotkey.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AutoIt](<https://pldb.io/concepts/autoit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AutoLISP](<https://pldb.io/concepts/autolisp.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [AUTOLOFT](<https://pldb.io/concepts/autoloft.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Autology](<https://pldb.io/concepts/autology.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [AUTOMAST](<https://pldb.io/concepts/automast.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Automath](<https://pldb.io/concepts/automath.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AUTOmatic PROgramming of Machine Tools](<https://pldb.io/concepts/autopromt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Automatically Programmed Tool](<https://pldb.io/concepts/apt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Automator](<https://pldb.io/concepts/automator.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Avail](<https://pldb.io/concepts/avail.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Avalon/Common LISP](<https://pldb.io/concepts/avalon-common-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Averest](<https://pldb.io/concepts/averest.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Avionics Architecture Design Language](<https://pldb.io/concepts/aadl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [awl](<https://pldb.io/concepts/awl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [axcess](<https://pldb.io/concepts/axcess.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Axio](<https://pldb.io/concepts/axio.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [AXIOM](<https://pldb.io/concepts/axiom.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Axiom](<https://pldb.io/concepts/axiom-computer-algebra-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Aztec C](<https://pldb.io/concepts/aztec-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [B-LINE](<https://pldb.io/concepts/b-line.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [B3 IR](<https://pldb.io/concepts/b3-ir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [B32 Business Basic](<https://pldb.io/concepts/b32-business-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [B4Tran](<https://pldb.io/concepts/b4tran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BABEL](<https://pldb.io/concepts/babel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Baby modula-3](<https://pldb.io/concepts/baby-modula-3.html>) | pl | 37 | Analogy | Unknown | — | Crystal, Elm, Gleam |
| [BACK](<https://pldb.io/concepts/back.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [badlanguage](<https://pldb.io/concepts/badlanguage.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BALG](<https://pldb.io/concepts/balg.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BALGOL](<https://pldb.io/concepts/balgol.html>) | pl | 35 | Baseline | 3–100 | functions and assignment | Insufficient individual evidence |
| [BaLinda Lisp](<https://pldb.io/concepts/balinda-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ballerina](<https://pldb.io/concepts/ballerina.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BALM](<https://pldb.io/concepts/balm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BALSA](<https://pldb.io/concepts/balsa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [baltazar](<https://pldb.io/concepts/baltazar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Baltík](<https://pldb.io/concepts/baltik.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [bamboo](<https://pldb.io/concepts/bamboo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BANCStar](<https://pldb.io/concepts/bancstar-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Barrel](<https://pldb.io/concepts/barrel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bartok](<https://pldb.io/concepts/bartok.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASEBALL](<https://pldb.io/concepts/baseball.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASEL](<https://pldb.io/concepts/basel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASIC A+](<https://pldb.io/concepts/basic-ap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [basic calculator](<https://pldb.io/concepts/bc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Basic PDP-1 Lisp](<https://pldb.io/concepts/basic-pdp-1-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Basic Petri Net Programming Notation](<https://pldb.io/concepts/bpn2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASIC Programming](<https://pldb.io/concepts/basic-programming.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASIC Stamp](<https://pldb.io/concepts/basic-stamp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASIC-11](<https://pldb.io/concepts/basic-11.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Basic-256](<https://pldb.io/concepts/basic-256.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASIC-E](<https://pldb.io/concepts/basic-e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASIC-PLUS](<https://pldb.io/concepts/basic-plus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASIC09](<https://pldb.io/concepts/basic09.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Basic4android](<https://pldb.io/concepts/basic4android.html>) | pl | 21 | Analogy | Unknown | — | JavaScript |
| [Basic4GL](<https://pldb.io/concepts/basic4gl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Basic4ppc](<https://pldb.io/concepts/basic4ppc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASICODE](<https://pldb.io/concepts/basicode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BasicX](<https://pldb.io/concepts/basicx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BASIL](<https://pldb.io/concepts/basil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Batari Basic](<https://pldb.io/concepts/batari-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Batchfile](<https://pldb.io/concepts/batch.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bato](<https://pldb.io/concepts/bato.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Battlestar](<https://pldb.io/concepts/battlestar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [bawk](<https://pldb.io/concepts/bawk.html>) | pl | 14 | Relative | Unknown | — | awk |
| [BBC BASIC](<https://pldb.io/concepts/bbc-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BBj](<https://pldb.io/concepts/bbj.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BBN-LISP](<https://pldb.io/concepts/bbn-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BBx](<https://pldb.io/concepts/bbx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BC NELIAC](<https://pldb.io/concepts/bc-neliac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BCX](<https://pldb.io/concepts/bcx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BDL](<https://pldb.io/concepts/bdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [beads-lang](<https://pldb.io/concepts/beads-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [beagle](<https://pldb.io/concepts/beagle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BEAM Bytecode](<https://pldb.io/concepts/beam-bytecode.html>) | bytecode | 38 | Analogy | Unknown | — | WebAssembly |
| [BeanShell](<https://pldb.io/concepts/beanshell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [beautiful-report-language](<https://pldb.io/concepts/beautiful-report-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BeBasic](<https://pldb.io/concepts/bebasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BEDSOCS](<https://pldb.io/concepts/bedsocs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [bee](<https://pldb.io/concepts/bee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BeeBasic](<https://pldb.io/concepts/beebasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BEEF](<https://pldb.io/concepts/beef-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [beef-lang](<https://pldb.io/concepts/beef.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BEFLIX](<https://pldb.io/concepts/beflix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bel](<https://pldb.io/concepts/bel.html>) | pl | 35 | Baseline | 3–100 | generics or macros | Insufficient individual evidence |
| [Bend](<https://pldb.io/concepts/bend.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BER](<https://pldb.io/concepts/ber.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Berry](<https://pldb.io/concepts/berry.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BESYS](<https://pldb.io/concepts/besys.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BETA](<https://pldb.io/concepts/beta.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Beta BASIC](<https://pldb.io/concepts/beta-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BETA Project](<https://pldb.io/concepts/beta-project.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Beta-Prolog](<https://pldb.io/concepts/beta-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BGRAF2](<https://pldb.io/concepts/bgraf2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BHSL](<https://pldb.io/concepts/bhsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Biferno](<https://pldb.io/concepts/biferno.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bigloo](<https://pldb.io/concepts/bigloo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BIGMAC](<https://pldb.io/concepts/bigmac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BIGWIG](<https://pldb.io/concepts/bigwig.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bigwig Programming Language](<https://pldb.io/concepts/bigwig-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bio](<https://pldb.io/concepts/bio.html>) | pl | 19 | Relative | 3–100 | generics or macros | Lisp (family baseline) |
| [BIOMOD](<https://pldb.io/concepts/biomod.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [bioscript](<https://pldb.io/concepts/bioscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BIOSSIM](<https://pldb.io/concepts/biossim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BIPLAN](<https://pldb.io/concepts/biplan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BIRD](<https://pldb.io/concepts/bird.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Birkbeck Assembly](<https://pldb.io/concepts/birkbeck-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Bison](<https://pldb.io/concepts/bison.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bison++](<https://pldb.io/concepts/bisonpp.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bistro](<https://pldb.io/concepts/bistro-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BitBake](<https://pldb.io/concepts/bitbake.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BitC](<https://pldb.io/concepts/bitc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bizubee](<https://pldb.io/concepts/bizubee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [bjou](<https://pldb.io/concepts/bjou.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bla](<https://pldb.io/concepts/bla.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Black](<https://pldb.io/concepts/black.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BlackCoffee](<https://pldb.io/concepts/blackcoffee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blacklight](<https://pldb.io/concepts/blacklight.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blade](<https://pldb.io/concepts/blade.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blade](<https://pldb.io/concepts/blade-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BLAZE](<https://pldb.io/concepts/blaze.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BLAZE 2](<https://pldb.io/concepts/blaze-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BlazeX](<https://pldb.io/concepts/blazex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blech](<https://pldb.io/concepts/blech.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BLISS](<https://pldb.io/concepts/bliss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blitz3D](<https://pldb.io/concepts/blitz3d.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BlitzBasic](<https://pldb.io/concepts/blitzbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BlitzMax](<https://pldb.io/concepts/blitzmax.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BlitzPlus](<https://pldb.io/concepts/blitzplus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bloom](<https://pldb.io/concepts/bloom.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BLOOMS](<https://pldb.io/concepts/blooms.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blox](<https://pldb.io/concepts/blox.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [blue](<https://pldb.io/concepts/blue.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blue](<https://pldb.io/concepts/blue-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blueprints](<https://pldb.io/concepts/blueprints.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Bluespec](<https://pldb.io/concepts/bluespec.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Blyx](<https://pldb.io/concepts/blyx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [blz](<https://pldb.io/concepts/blz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BMD](<https://pldb.io/concepts/bmd.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BNF](<https://pldb.io/concepts/bnf.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bob](<https://pldb.io/concepts/bob.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [bog](<https://pldb.io/concepts/bog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BOIL](<https://pldb.io/concepts/boil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bolin](<https://pldb.io/concepts/bolin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BOLT](<https://pldb.io/concepts/bolt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bon](<https://pldb.io/concepts/bon-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Boo](<https://pldb.io/concepts/boo.html>) | pl | 56 | Analogy | Unknown | — | Crystal |
| [Boogie](<https://pldb.io/concepts/boogie.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Booster](<https://pldb.io/concepts/booster.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Borgo](<https://pldb.io/concepts/borgo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Borneo](<https://pldb.io/concepts/borneo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Boron](<https://pldb.io/concepts/boron.html>) | pl | 35 | Baseline | 8–100 | exceptions, messages or threads | Insufficient individual evidence |
| [bosque](<https://pldb.io/concepts/bosque.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bossam Rule Language](<https://pldb.io/concepts/bossam.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Bounce](<https://pldb.io/concepts/bounce.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bounce](<https://pldb.io/concepts/bounce-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bourne shell](<https://pldb.io/concepts/bourne-shell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Boxer](<https://pldb.io/concepts/boxer.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Boxx](<https://pldb.io/concepts/boxx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BPL](<https://pldb.io/concepts/bpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BPML](<https://pldb.io/concepts/business-process-modeling-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BPMN](<https://pldb.io/concepts/bpmn.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [BQN](<https://pldb.io/concepts/bqn.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [BridgeTalk](<https://pldb.io/concepts/bridgetalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BrightScript](<https://pldb.io/concepts/brightscript-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Brightscript](<https://pldb.io/concepts/roku-brightscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Brisk](<https://pldb.io/concepts/brisk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BRL](<https://pldb.io/concepts/brl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bro](<https://pldb.io/concepts/bro.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Broccoli](<https://pldb.io/concepts/broccoli.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Broccoli](<https://pldb.io/concepts/broccoli-1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [brooks-programming-language](<https://pldb.io/concepts/brooks-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BrouHaHa](<https://pldb.io/concepts/brouhaha.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bruijn](<https://pldb.io/concepts/bruijn.html>) | pl | 24 | Analogy | Unknown | — | Clojure, Emacs Lisp, LFE |
| [BRUIN](<https://pldb.io/concepts/brown-university-interactive-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BScript](<https://pldb.io/concepts/bscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BSML](<https://pldb.io/concepts/bsml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BSP](<https://pldb.io/concepts/bsp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bucklescript](<https://pldb.io/concepts/bucklescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BuddyScript](<https://pldb.io/concepts/buddyscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BUGSYS](<https://pldb.io/concepts/bugsys.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [BUSH](<https://pldb.io/concepts/bush.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Business application language](<https://pldb.io/concepts/business-application-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Business Basic](<https://pldb.io/concepts/business-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [business-rule-language](<https://pldb.io/concepts/business-rule-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Butterfly Common LISP](<https://pldb.io/concepts/butterfly-common-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [buzz](<https://pldb.io/concepts/buzz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [bx](<https://pldb.io/concepts/bx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [bytecode-modeling-language](<https://pldb.io/concepts/bytecode-modeling-language.html>) | bytecode | 38 | Analogy | Unknown | — | WebAssembly |
| [ByteLisp](<https://pldb.io/concepts/bytelisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bython](<https://pldb.io/concepts/bython.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Bywater BASIC](<https://pldb.io/concepts/bywater-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [C flat](<https://pldb.io/concepts/c-flat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [C shell](<https://pldb.io/concepts/c-shell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [C'Dent](<https://pldb.io/concepts/cdent.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [C--](<https://pldb.io/concepts/c--.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [c-smile](<https://pldb.io/concepts/c-smile.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [c-talk](<https://pldb.io/concepts/c-talk.html>) | pl | 19 | Analogy | Unknown | — | Lisp (family baseline), Ruby, Smalltalk |
| [C/AL](<https://pldb.io/concepts/c-al.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [C2](<https://pldb.io/concepts/c2.html>) | pl | 35 | Baseline | 4–100 | structs | Insufficient individual evidence |
| [C^3](<https://pldb.io/concepts/c-cubed.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CA-Realizer](<https://pldb.io/concepts/ca-realizer.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CA-Telon](<https://pldb.io/concepts/ca-telon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ca65 Assembly](<https://pldb.io/concepts/ca65-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [CABAL](<https://pldb.io/concepts/cabal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Caché Basic](<https://pldb.io/concepts/cache-basic.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Caché ObjectScript](<https://pldb.io/concepts/cache-objectscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cactus](<https://pldb.io/concepts/cactus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cadence SKILL](<https://pldb.io/concepts/cadence-skill.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cado-systems-technical-information](<https://pldb.io/concepts/cado-systems-technical-information.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CafeObj](<https://pldb.io/concepts/cafeobj.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Caffeine](<https://pldb.io/concepts/caffeine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CAGES](<https://pldb.io/concepts/cages.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cairo](<https://pldb.io/concepts/cairo.html>) | pl | 48 | Analogy | Unknown | — | Solidity |
| [CAISYS](<https://pldb.io/concepts/caisys.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CAJOLE](<https://pldb.io/concepts/cajole.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CAL Actor Language](<https://pldb.io/concepts/cal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Calc4](<https://pldb.io/concepts/calc4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Calcit](<https://pldb.io/concepts/calcit.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [Cali-Lang](<https://pldb.io/concepts/cali-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Caltech Intermediate Form](<https://pldb.io/concepts/caltech-intermediate-form.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Calypso](<https://pldb.io/concepts/calypso.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CAMAC](<https://pldb.io/concepts/camac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cambridge Algebra System](<https://pldb.io/concepts/camal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CAMIL](<https://pldb.io/concepts/camil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Caml](<https://pldb.io/concepts/caml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [candor](<https://pldb.io/concepts/candor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Candy](<https://pldb.io/concepts/candy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cantor](<https://pldb.io/concepts/cantor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CaPSL](<https://pldb.io/concepts/canon-capsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Capsule](<https://pldb.io/concepts/capsule.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Caramel](<https://pldb.io/concepts/caramel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Carbon](<https://pldb.io/concepts/carbon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [carp](<https://pldb.io/concepts/carp.html>) | pl | 24 | Analogy | 4–100 | static typing | Emacs Lisp, LFE |
| [Carpet](<https://pldb.io/concepts/carpet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [carth](<https://pldb.io/concepts/carth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CartoCSS](<https://pldb.io/concepts/cartocss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Casio BASIC](<https://pldb.io/concepts/casio-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CASSANDRE](<https://pldb.io/concepts/cassandre.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cat](<https://pldb.io/concepts/cat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Catala](<https://pldb.io/concepts/catala.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Catalysis](<https://pldb.io/concepts/catalysis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [categorical-query-language](<https://pldb.io/concepts/categorical-query-language.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Cayenne](<https://pldb.io/concepts/cayenne.html>) | pl | 50 | Analogy | Unknown | — | F*, Standard ML |
| [CAYLEY](<https://pldb.io/concepts/cayley.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CBASIC](<https://pldb.io/concepts/cbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CCal](<https://pldb.io/concepts/ccal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CCEL](<https://pldb.io/concepts/ccel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CCL](<https://pldb.io/concepts/ccl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CCS](<https://pldb.io/concepts/ccs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CDL](<https://pldb.io/concepts/cdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CDL++](<https://pldb.io/concepts/cdlpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CECIL](<https://pldb.io/concepts/cecil.html>) | pl | 42 | Analogy | Unknown | — | Smalltalk, Ada, Applescript |
| [Cedar](<https://pldb.io/concepts/cedar.html>) | pl | 29 | Analogy | Unknown | — | Hack, Lisp (family baseline) |
| [Cedar Fortran](<https://pldb.io/concepts/cedar-fortran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CEEMAC](<https://pldb.io/concepts/ceemac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CELIP](<https://pldb.io/concepts/celip.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cell](<https://pldb.io/concepts/cell.html>) | pl | 43 | Analogy | Unknown | — | Scala |
| [CELLSIM](<https://pldb.io/concepts/cellsim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Celsius WebScript](<https://pldb.io/concepts/celsius-webscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ceprol](<https://pldb.io/concepts/ceprol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cesil](<https://pldb.io/concepts/cesil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ceylon](<https://pldb.io/concepts/ceylon.html>) | pl | 56 | Analogy | 4–100 | static typing | Crystal |
| [CFML](<https://pldb.io/concepts/cfml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CFScript](<https://pldb.io/concepts/cfscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cg](<https://pldb.io/concepts/cg.html>) | shadingLanguage | 33 | Analogy | Unknown | — | GLSL, HLSL, WebGPU Shading Language |
| [CGOL](<https://pldb.io/concepts/cgol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ch](<https://pldb.io/concepts/chuck.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ch computer programming](<https://pldb.io/concepts/ch.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CHAIN](<https://pldb.io/concepts/chain-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [chaiscript](<https://pldb.io/concepts/chaiscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CHAMP](<https://pldb.io/concepts/champ.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [chaos-lang](<https://pldb.io/concepts/chaos-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Charity](<https://pldb.io/concepts/charity.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [charly](<https://pldb.io/concepts/charly.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CHARM++](<https://pldb.io/concepts/charmpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Charrette Ada](<https://pldb.io/concepts/charrette-ada.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CHARYBDIS](<https://pldb.io/concepts/charybdis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [checked-c](<https://pldb.io/concepts/checked-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [checkout](<https://pldb.io/concepts/checkout.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [CheetahTemplate](<https://pldb.io/concepts/cheetah.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ChemTrains](<https://pldb.io/concepts/chemtrains.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CHICKEN](<https://pldb.io/concepts/chicken.html>) | pl | 21 | Relative | Unknown | — | Scheme |
| [Chicon](<https://pldb.io/concepts/chicon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Chika](<https://pldb.io/concepts/chika.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CHILL](<https://pldb.io/concepts/chill.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [Chimera](<https://pldb.io/concepts/chimera.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Chinese BASIC](<https://pldb.io/concepts/chinese-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CHIP](<https://pldb.io/concepts/chip-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CHIP-8](<https://pldb.io/concepts/chip-8.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Chipmunk Basic](<https://pldb.io/concepts/chipmunk-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [chirp](<https://pldb.io/concepts/chirp.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [chisel](<https://pldb.io/concepts/chisel.html>) | hardwareDescriptionLanguage | 24 | Analogy | Unknown | — | Verilog |
| [Chombit](<https://pldb.io/concepts/chombit.html>) | assembly | 46 | Analogy | Unknown | — | Go, Native assembly (family baseline) |
| [Chomski](<https://pldb.io/concepts/chomski.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Chrome](<https://pldb.io/concepts/chrome-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Chronolog](<https://pldb.io/concepts/chronolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ChronologMC](<https://pldb.io/concepts/chronologmc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ChronologZ](<https://pldb.io/concepts/chronologz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [chrysaLisp](<https://pldb.io/concepts/chrysalisp.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [Ciao](<https://pldb.io/concepts/ciao-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ciel](<https://pldb.io/concepts/ciel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cigale](<https://pldb.io/concepts/cigale.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CIL](<https://pldb.io/concepts/cil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CIL](<https://pldb.io/concepts/cilk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cimfast](<https://pldb.io/concepts/cimfast.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CIMS PL/I](<https://pldb.io/concepts/cims-pl-i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CIR](<https://pldb.io/concepts/cir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [circa](<https://pldb.io/concepts/circa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CIRCAL](<https://pldb.io/concepts/circal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [circle-lang](<https://pldb.io/concepts/circle-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cish](<https://pldb.io/concepts/cish.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Citrine](<https://pldb.io/concepts/citrine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Civet](<https://pldb.io/concepts/civet.html>) | pl | 26 | Relative | Unknown | — | TypeScript |
| [cixl](<https://pldb.io/concepts/cixl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cK](<https://pldb.io/concepts/ck.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [CL-I](<https://pldb.io/concepts/cl-i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLAIRE](<https://pldb.io/concepts/claire.html>) | pl | 17 | Analogy | Unknown | — | Tcl, Python, Ruby |
| [CLANGER](<https://pldb.io/concepts/clanger.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Clarion](<https://pldb.io/concepts/clarion.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [clarity](<https://pldb.io/concepts/clarity.html>) | contractLanguage | 48 | Analogy | Unknown | — | Solidity |
| [Claro](<https://pldb.io/concepts/claro.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Clascal](<https://pldb.io/concepts/clascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [clash](<https://pldb.io/concepts/clash.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLASS](<https://pldb.io/concepts/class.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ClassiC](<https://pldb.io/concepts/classic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Classic-Ada](<https://pldb.io/concepts/classic-ada.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Classroom Object Oriented Language](<https://pldb.io/concepts/cool.html>) | pl | 56 | Analogy | Unknown | — | Crystal |
| [Clausal Language](<https://pldb.io/concepts/clausal-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [clay](<https://pldb.io/concepts/clay.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cleanlang](<https://pldb.io/concepts/cleanlang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLEAR](<https://pldb.io/concepts/clear.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Clear Language for Expressing Orders](<https://pldb.io/concepts/cleo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLeogo](<https://pldb.io/concepts/cleogo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLEOPATRA](<https://pldb.io/concepts/cleopatra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Click](<https://pldb.io/concepts/click.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [clickpath](<https://pldb.io/concepts/clickpath.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [clike](<https://pldb.io/concepts/clike.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Clipper](<https://pldb.io/concepts/clipper.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLIPS](<https://pldb.io/concepts/clips.html>) | pl | 39 | Analogy | Unknown | — | Pascal, Squirrel, COBOL |
| [CLISP](<https://pldb.io/concepts/clisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLIST](<https://pldb.io/concepts/clist.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cloe](<https://pldb.io/concepts/cloe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ClojureScript](<https://pldb.io/concepts/clojurescript.html>) | pl | 23 | Analogy | Unknown | — | Lisp (family baseline), Clojure, Emacs Lisp |
| [CLOS](<https://pldb.io/concepts/clos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Closure Templates](<https://pldb.io/concepts/closure-templates.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLOVER](<https://pldb.io/concepts/clover.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [clox](<https://pldb.io/concepts/clox.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLP\*](<https://pldb.io/concepts/clp-star.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLPR](<https://pldb.io/concepts/clpr.html>) | pl | 9 | Relative | Unknown | — | Prolog |
| [CLU](<https://pldb.io/concepts/clu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CLX](<https://pldb.io/concepts/clx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CMIX](<https://pldb.io/concepts/cmix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CMN](<https://pldb.io/concepts/cmn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CMS Pipelines](<https://pldb.io/concepts/cms-pipelines.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CMS-2](<https://pldb.io/concepts/cms-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CMU Common Lisp](<https://pldb.io/concepts/cmu-common-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [co-dfns](<https://pldb.io/concepts/co-dfns.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [co2](<https://pldb.io/concepts/co2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COBLOC](<https://pldb.io/concepts/cobloc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cobol.NET](<https://pldb.io/concepts/cobol-net.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CobolScript](<https://pldb.io/concepts/cobolscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cobra](<https://pldb.io/concepts/cobra.html>) | pl | 19 | Analogy | Unknown | — | Python, Ruby, Smalltalk |
| [Cobrust](<https://pldb.io/concepts/cobrust.html>) | pl | 71 | Analogy | 6–100 | static typing, generics or macros | Austral |
| [Coco](<https://pldb.io/concepts/coco.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Coco/R](<https://pldb.io/concepts/coco-r.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Coconut](<https://pldb.io/concepts/coconut.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [codeflow](<https://pldb.io/concepts/codeflow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CodeGear Delphi](<https://pldb.io/concepts/codegear-delphi.html>) | pl | 21 | Analogy | Unknown | — | JavaScript |
| [CodeQL](<https://pldb.io/concepts/codeql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [CodeStudAssembler](<https://pldb.io/concepts/csa.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [CODIL](<https://pldb.io/concepts/codil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COFFEE Cinema 4D](<https://pldb.io/concepts/coffee-cinema-4d.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CoffeeKup](<https://pldb.io/concepts/coffeekup.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [coffeepp](<https://pldb.io/concepts/coffeepp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CoffeeScript](<https://pldb.io/concepts/coffeescript.html>) | pl | 35 | Baseline | 5–100 | exceptions | Insufficient individual evidence |
| [CogMap](<https://pldb.io/concepts/cogmap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cognate](<https://pldb.io/concepts/cognate.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COGO](<https://pldb.io/concepts/cogo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [coherence](<https://pldb.io/concepts/coherence.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Coherent Parallel C](<https://pldb.io/concepts/coherent-parallel-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CokeScript](<https://pldb.io/concepts/cokescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COL](<https://pldb.io/concepts/col.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ColaScript](<https://pldb.io/concepts/colascript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COLASL](<https://pldb.io/concepts/colasl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COLD-K](<https://pldb.io/concepts/cold-k.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ColdFusion](<https://pldb.io/concepts/coldfusion.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Color BASIC](<https://pldb.io/concepts/color-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ColorForth](<https://pldb.io/concepts/colorforth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMAL](<https://pldb.io/concepts/comal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [comby](<https://pldb.io/concepts/comby.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMFY](<https://pldb.io/concepts/comfy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMIT](<https://pldb.io/concepts/comit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMMEN](<https://pldb.io/concepts/commen.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Commodore BASIC](<https://pldb.io/concepts/commodore-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Common Authentication Protocol Specification Language](<https://pldb.io/concepts/capsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Common Lisp with Arc Macros and Procedures](<https://pldb.io/concepts/clamp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CommonLoops](<https://pldb.io/concepts/commonloops.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Compact Application Solution Language](<https://pldb.io/concepts/compact-application-solution-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Compiler Description Language](<https://pldb.io/concepts/compiler-description-language.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Compiler-Compiler](<https://pldb.io/concepts/compiler-compiler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Complex-Prolog](<https://pldb.io/concepts/complex-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMPONENT PASCAL](<https://pldb.io/concepts/component-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Computer Compiler](<https://pldb.io/concepts/computer-compiler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMPUTEST](<https://pldb.io/concepts/computest.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMSKEE](<https://pldb.io/concepts/comskee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMSL](<https://pldb.io/concepts/comsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMSOL Script](<https://pldb.io/concepts/comsol-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COMTRAN](<https://pldb.io/concepts/comtran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CONA](<https://pldb.io/concepts/cona.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ConC](<https://pldb.io/concepts/conc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Conceptual](<https://pldb.io/concepts/conceptual.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Concert/C](<https://pldb.io/concepts/concert-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [concordance](<https://pldb.io/concepts/concordance.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CONCUR](<https://pldb.io/concepts/concur.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [concurnas](<https://pldb.io/concepts/concurnas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ConCurr](<https://pldb.io/concepts/concurr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Concurrent C++](<https://pldb.io/concepts/concurrent-cpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Concurrent METATEM](<https://pldb.io/concepts/concurrent-metatem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Concurrent ML](<https://pldb.io/concepts/concurrent-ml.html>) | pl | 35 | Baseline | 3–100 | messages or threads | Insufficient individual evidence |
| [Concurrent Pascal](<https://pldb.io/concepts/concurrent-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Concurrent Prolog](<https://pldb.io/concepts/concurrent-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cone](<https://pldb.io/concepts/cone.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Conflate](<https://pldb.io/concepts/conflate.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [conGolog](<https://pldb.io/concepts/congolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CONLAN](<https://pldb.io/concepts/conlan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ConMan](<https://pldb.io/concepts/conman.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Connection Machine](<https://pldb.io/concepts/connection-machine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Connection Machine LISP](<https://pldb.io/concepts/connection-machine-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CONNIVER](<https://pldb.io/concepts/conniver.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CONSIM](<https://pldb.io/concepts/consim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ConstraintLisp](<https://pldb.io/concepts/constraintlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CONSTRAINTS](<https://pldb.io/concepts/constraints.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Consul](<https://pldb.io/concepts/consul.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [contracts.coffee](<https://pldb.io/concepts/contracts.coffee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CONTRANS](<https://pldb.io/concepts/contrans.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [converge](<https://pldb.io/concepts/converge.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CONVERT](<https://pldb.io/concepts/convert.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cooC](<https://pldb.io/concepts/cooc.html>) | pl | 55 | Relative | Unknown | — | Objective-C |
| [COPAS](<https://pldb.io/concepts/copas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COPE](<https://pldb.io/concepts/cope.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Copilot](<https://pldb.io/concepts/copilot.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cor](<https://pldb.io/concepts/cor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CORAL](<https://pldb.io/concepts/coral.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Coral](<https://pldb.io/concepts/coral-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CORAL 64](<https://pldb.io/concepts/coral-64.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Coral++](<https://pldb.io/concepts/coralpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CorbaScript](<https://pldb.io/concepts/corbascript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CORC](<https://pldb.io/concepts/corc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CorelScript](<https://pldb.io/concepts/corelscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [corescript](<https://pldb.io/concepts/corescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Corman Common Lisp](<https://pldb.io/concepts/corman-common-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cornell University Programming Language](<https://pldb.io/concepts/cornell-university-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cortex](<https://pldb.io/concepts/cortex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CorVision](<https://pldb.io/concepts/corvision.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cosh](<https://pldb.io/concepts/cosh.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CosmicOS](<https://pldb.io/concepts/cosmicos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COSMO](<https://pldb.io/concepts/cosmo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cosmos](<https://pldb.io/concepts/cosmos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cotton](<https://pldb.io/concepts/cotton.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [COWSEL](<https://pldb.io/concepts/cowsel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CP](<https://pldb.io/concepts/cp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cperl](<https://pldb.io/concepts/cperl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CPL](<https://pldb.io/concepts/cpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cql](<https://pldb.io/concepts/cql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CQL++](<https://pldb.io/concepts/cqlpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CQLF](<https://pldb.io/concepts/cqlf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [crack](<https://pldb.io/concepts/crack.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cranelift](<https://pldb.io/concepts/cranelift-ir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [Crap](<https://pldb.io/concepts/crap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Creative Basic](<https://pldb.io/concepts/creative-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Crema](<https://pldb.io/concepts/crema.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [crmsh](<https://pldb.io/concepts/crmsh.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Croc](<https://pldb.io/concepts/croc.html>) | pl | 27 | Analogy | Unknown | — | Python, Ruby, Pascal |
| [Croma](<https://pldb.io/concepts/croma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [crush](<https://pldb.io/concepts/crush.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cryptol](<https://pldb.io/concepts/cryptol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CS-Script](<https://pldb.io/concepts/cs-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSL](<https://pldb.io/concepts/csl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSMP](<https://pldb.io/concepts/csmp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Csound](<https://pldb.io/concepts/csound.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSP](<https://pldb.io/concepts/csp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSP-OZ](<https://pldb.io/concepts/csp-oz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSP-OZ-DC](<https://pldb.io/concepts/csp-oz-dc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSpydr](<https://pldb.io/concepts/cspydr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSS](<https://pldb.io/concepts/css.html>) | stylesheetLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSS Doodle](<https://pldb.io/concepts/css-doodle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CSSA](<https://pldb.io/concepts/cssa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CST](<https://pldb.io/concepts/cst.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cT](<https://pldb.io/concepts/ct.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ctalk](<https://pldb.io/concepts/ctalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ctalk-lang](<https://pldb.io/concepts/ctalk-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ctr](<https://pldb.io/concepts/ctr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CUBE](<https://pldb.io/concepts/cube.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Culler-Fried System](<https://pldb.io/concepts/culler-fried-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cullinet](<https://pldb.io/concepts/cullinet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cuneiform](<https://pldb.io/concepts/cuneiform.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CUPID](<https://pldb.io/concepts/cupid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CuPit-2](<https://pldb.io/concepts/cupit-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Curl](<https://pldb.io/concepts/curl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Curly](<https://pldb.io/concepts/curly.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Curry](<https://pldb.io/concepts/curry.html>) | pl | 38 | Analogy | Unknown | — | Haskell, Scala, Elm |
| [curv](<https://pldb.io/concepts/curv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cuscus](<https://pldb.io/concepts/cuscus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CVL](<https://pldb.io/concepts/cvl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cwerg](<https://pldb.io/concepts/cwerg.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CWL](<https://pldb.io/concepts/common-workflow-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [cx](<https://pldb.io/concepts/cx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cyber](<https://pldb.io/concepts/cyber.html>) | pl | 35 | Baseline | 3–100 | functions and assignment | Insufficient individual evidence |
| [CYBIL](<https://pldb.io/concepts/cybil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CYCL](<https://pldb.io/concepts/cycl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cycript](<https://pldb.io/concepts/cycript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cymbal](<https://pldb.io/concepts/cymbal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [CypherText](<https://pldb.io/concepts/cyphertext.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Cython](<https://pldb.io/concepts/cython.html>) | pl | 21 | Relative | Unknown | — | Python |
| [cytosol](<https://pldb.io/concepts/cytosol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Céu](<https://pldb.io/concepts/ceu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [C∀](<https://pldb.io/concepts/c-for-all.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [D data language specification](<https://pldb.io/concepts/d-data-language-specification.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [D++](<https://pldb.io/concepts/dpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [D4](<https://pldb.io/concepts/d4.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [D4](<https://pldb.io/concepts/d4-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DAD](<https://pldb.io/concepts/dad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dafny](<https://pldb.io/concepts/dafny.html>) | pl | 39 | Analogy | Unknown | — | Pascal, Squirrel, COBOL |
| [DAG](<https://pldb.io/concepts/dag.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Daisy Systems](<https://pldb.io/concepts/daisy-systems.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dak](<https://pldb.io/concepts/dak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dale](<https://pldb.io/concepts/dale.html>) | pl | 46 | Analogy | 5–100 | manual memory | C3, Emacs Lisp, LFE |
| [dalvik-bytecode](<https://pldb.io/concepts/dalvik-bytecode.html>) | bytecode | 38 | Analogy | Unknown | — | WebAssembly |
| [DAML+OIL](<https://pldb.io/concepts/daml-oil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DAMN](<https://pldb.io/concepts/damn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [daonode](<https://pldb.io/concepts/daonode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DAP FORTRAN](<https://pldb.io/concepts/dap-fortran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DAP-Algol](<https://pldb.io/concepts/dap-algol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Daplex](<https://pldb.io/concepts/daplex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DarkBASIC](<https://pldb.io/concepts/darkbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [darklang](<https://pldb.io/concepts/darklang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DartCVL](<https://pldb.io/concepts/dartcvl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dartmouth BASIC](<https://pldb.io/concepts/dartmouth-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DAS](<https://pldb.io/concepts/das.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dasel](<https://pldb.io/concepts/dasel.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Dashrep](<https://pldb.io/concepts/dashrep.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dasm](<https://pldb.io/concepts/dasm.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Data Access Language](<https://pldb.io/concepts/data-access-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Data Communications ALGOL](<https://pldb.io/concepts/dcalgol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Data General Business Basic](<https://pldb.io/concepts/data-general-business-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DATA-TEXT](<https://pldb.io/concepts/data-text.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DATABUS](<https://pldb.io/concepts/databus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dataflex](<https://pldb.io/concepts/dataflex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [datafun](<https://pldb.io/concepts/datafun.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Datalisp](<https://pldb.io/concepts/datalisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DATAN](<https://pldb.io/concepts/datan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Datapoint's Advanced Systems Language](<https://pldb.io/concepts/datapoint-dasl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [datascript](<https://pldb.io/concepts/datascript.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [DATATRIEVE](<https://pldb.io/concepts/datatrieve.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [DataWeave](<https://pldb.io/concepts/dataweave.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [datev](<https://pldb.io/concepts/datev.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Datomic](<https://pldb.io/concepts/datomic.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [DAX](<https://pldb.io/concepts/dax.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [Dc](<https://pldb.io/concepts/dc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DDA](<https://pldb.io/concepts/dda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ddfql](<https://pldb.io/concepts/ddfql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [DDP](<https://pldb.io/concepts/ddp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DEACON](<https://pldb.io/concepts/deacon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DEBL](<https://pldb.io/concepts/debl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DeBuMa](<https://pldb.io/concepts/debuma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Decker](<https://pldb.io/concepts/decker.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DECLARE](<https://pldb.io/concepts/declare.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dedukti](<https://pldb.io/concepts/dedukti.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Deesel](<https://pldb.io/concepts/deesel.html>) | pl | 36 | Relative | Unknown | — | Java |
| [Definite clause grammar](<https://pldb.io/concepts/definite-clause-grammar-notation.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DEL](<https://pldb.io/concepts/del.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Delirium](<https://pldb.io/concepts/delirium.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Delphi](<https://pldb.io/concepts/delphi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Delta Prolog](<https://pldb.io/concepts/delta-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DEM](<https://pldb.io/concepts/dem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DEMETER](<https://pldb.io/concepts/demeter.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DEMOS](<https://pldb.io/concepts/demos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dern](<https://pldb.io/concepts/dern.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Descartes](<https://pldb.io/concepts/descartes.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Descript](<https://pldb.io/concepts/descript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DESCRIPTRAN](<https://pldb.io/concepts/descriptran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Desmos](<https://pldb.io/concepts/desmos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DETAB-X](<https://pldb.io/concepts/detab-x.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DETAB/65](<https://pldb.io/concepts/detab-65.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DETAP](<https://pldb.io/concepts/detap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Deva](<https://pldb.io/concepts/deva.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DEVIL](<https://pldb.io/concepts/devil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dex](<https://pldb.io/concepts/dex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dexterity](<https://pldb.io/concepts/dexterity.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DFL](<https://pldb.io/concepts/dfl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dfns](<https://pldb.io/concepts/dfns.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DIAGRAM](<https://pldb.io/concepts/diagram.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DIALOG](<https://pldb.io/concepts/dialog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DIAMAG](<https://pldb.io/concepts/diamag.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DIANA](<https://pldb.io/concepts/diana.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [DICE](<https://pldb.io/concepts/dice.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DIET](<https://pldb.io/concepts/diet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Differential Datalog](<https://pldb.io/concepts/differential-datalog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DIGITAL Command Language](<https://pldb.io/concepts/digital-command-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Digital Interactive Business Oriented Language](<https://pldb.io/concepts/dibol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DIGRAF](<https://pldb.io/concepts/digraf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dink Smallwood](<https://pldb.io/concepts/dinkc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DinnerBell](<https://pldb.io/concepts/dinnerbell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DINO](<https://pldb.io/concepts/dino.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dio](<https://pldb.io/concepts/dio.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dipe-R](<https://pldb.io/concepts/dipe-r.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Diplans](<https://pldb.io/concepts/diplans.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DISC](<https://pldb.io/concepts/disc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DISPEL](<https://pldb.io/concepts/dispel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Distributed Application Specification Language](<https://pldb.io/concepts/dasl.html>) | pl | 59 | Analogy | Unknown | — | F#, Ada, C# |
| [Distributed Processes](<https://pldb.io/concepts/distributed-processes.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Distributed Smalltalk](<https://pldb.io/concepts/distributed-smalltalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DITRAN](<https://pldb.io/concepts/ditran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DITROFF](<https://pldb.io/concepts/ditroff.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DITROFF/FFORTID](<https://pldb.io/concepts/ditroff-ffortid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [djangoql](<https://pldb.io/concepts/djangoql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DLP](<https://pldb.io/concepts/dlp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dlvm](<https://pldb.io/concepts/dlvm.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [DM](<https://pldb.io/concepts/dm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DM-1](<https://pldb.io/concepts/dm-1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DMAP](<https://pldb.io/concepts/dmap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DML](<https://pldb.io/concepts/dependent-ml.html>) | pl | 50 | Analogy | Unknown | — | F*, Standard ML |
| [DML](<https://pldb.io/concepts/dml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DNA](<https://pldb.io/concepts/dna.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dockerfile](<https://pldb.io/concepts/dockerfile.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [docopt](<https://pldb.io/concepts/docopt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DOE Macsyma](<https://pldb.io/concepts/doe-macsyma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dogescript](<https://pldb.io/concepts/dogescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dojo](<https://pldb.io/concepts/dojo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dolittle](<https://pldb.io/concepts/dolittle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DOLPHIN](<https://pldb.io/concepts/dolphin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [domino](<https://pldb.io/concepts/domino.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DOODLE](<https://pldb.io/concepts/doodle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DOPL](<https://pldb.io/concepts/dopl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DOWL](<https://pldb.io/concepts/dowl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dplyr](<https://pldb.io/concepts/dplyr.html>) | dataFlow | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DPRL](<https://pldb.io/concepts/dprl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Draco](<https://pldb.io/concepts/draco-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [draconian](<https://pldb.io/concepts/draconian.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DragonBASIC](<https://pldb.io/concepts/dragonbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DRAGOON](<https://pldb.io/concepts/dragoon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DRAKON](<https://pldb.io/concepts/drakon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dreamlisp](<https://pldb.io/concepts/dreamlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dribble](<https://pldb.io/concepts/dribble.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DRL](<https://pldb.io/concepts/drl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DROL](<https://pldb.io/concepts/drol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DSL/90](<https://pldb.io/concepts/dsl-90.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dslx](<https://pldb.io/concepts/dslx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dss](<https://pldb.io/concepts/dss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DTD](<https://pldb.io/concepts/dtd.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DTrace](<https://pldb.io/concepts/dtrace.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DUAL](<https://pldb.io/concepts/dual.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DUEL](<https://pldb.io/concepts/duel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [duro](<https://pldb.io/concepts/duro.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Durra](<https://pldb.io/concepts/durra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [DYNAMO](<https://pldb.io/concepts/dynamo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Dynamo](<https://pldb.io/concepts/dynamo-visual-language.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [DYSTAL](<https://pldb.io/concepts/dystal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [dyvil](<https://pldb.io/concepts/dyvil.html>) | pl | 50 | Analogy | Unknown | — | F#, Crystal, Pascal |
| [E](<https://pldb.io/concepts/e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Earl Grey](<https://pldb.io/concepts/earl-grey.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EAS-E](<https://pldb.io/concepts/eas-e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ease](<https://pldb.io/concepts/ease.html>) | pl | 53 | Analogy | Unknown | — | Occam |
| [EASL](<https://pldb.io/concepts/easl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EASY ENGLISH](<https://pldb.io/concepts/easy-english.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Easy Programming Language](<https://pldb.io/concepts/easy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EasyLanguage](<https://pldb.io/concepts/easylanguage.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Easytrieve](<https://pldb.io/concepts/easytrieve.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ebg](<https://pldb.io/concepts/ebg.html>) | pl | 35 | Analogy | Unknown | — | Agda |
| [EBNF](<https://pldb.io/concepts/ebnf.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [eC](<https://pldb.io/concepts/ec.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ECL](<https://pldb.io/concepts/ecl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Eclectic CSP](<https://pldb.io/concepts/eclectic-csp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Eclipse Command Language](<https://pldb.io/concepts/eclipse-command-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ecsharp](<https://pldb.io/concepts/ecsharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ecstasy](<https://pldb.io/concepts/xtclang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ECT](<https://pldb.io/concepts/ect.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Eden](<https://pldb.io/concepts/eden.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Edge Side Includes](<https://pldb.io/concepts/edge-side-includes.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [edgelisp](<https://pldb.io/concepts/edgelisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [edgeql](<https://pldb.io/concepts/edgeql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Edina](<https://pldb.io/concepts/edina.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Edinburgh IMP](<https://pldb.io/concepts/edinburgh-imp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Edinburgh LCF](<https://pldb.io/concepts/edinburgh-lcf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Edison](<https://pldb.io/concepts/edison.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EDSAC Initial Orders](<https://pldb.io/concepts/edsac-initial-orders.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [EDSIM](<https://pldb.io/concepts/edsim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EDUCE](<https://pldb.io/concepts/educe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EDUCE\*](<https://pldb.io/concepts/educe-star.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EEX](<https://pldb.io/concepts/eex.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [eff](<https://pldb.io/concepts/eff.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Effekt](<https://pldb.io/concepts/effekt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EFL](<https://pldb.io/concepts/efl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Egel](<https://pldb.io/concepts/egel.html>) | pl | 24 | Analogy | Unknown | — | Erlang |
| [Egison](<https://pldb.io/concepts/egison.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EGL](<https://pldb.io/concepts/egl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EGS4](<https://pldb.io/concepts/egs4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EJS](<https://pldb.io/concepts/ejs.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EL1](<https://pldb.io/concepts/el1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ELAN](<https://pldb.io/concepts/elan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Elasticsearch Query DSL](<https://pldb.io/concepts/elastic-query-dsl.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Electre](<https://pldb.io/concepts/electre.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [elegance](<https://pldb.io/concepts/elegance.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Elegant](<https://pldb.io/concepts/elegant.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ELENA](<https://pldb.io/concepts/elena.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Elephant 2000](<https://pldb.io/concepts/elephant.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ELFE](<https://pldb.io/concepts/elfe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ELLA](<https://pldb.io/concepts/ella-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ellie](<https://pldb.io/concepts/ellie.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Elliott ALGOL](<https://pldb.io/concepts/elliott-algol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ELLPACK](<https://pldb.io/concepts/ellpack.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ELMOL](<https://pldb.io/concepts/elmol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Elpi](<https://pldb.io/concepts/elpi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Elvish](<https://pldb.io/concepts/elvish.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [elymas](<https://pldb.io/concepts/elymas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Embedded Crystal](<https://pldb.io/concepts/ecr.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EmberScript](<https://pldb.io/concepts/emberscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Emerald](<https://pldb.io/concepts/emerald.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [emerald-lang](<https://pldb.io/concepts/emerald-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [emfatic](<https://pldb.io/concepts/emfatic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EMMA](<https://pldb.io/concepts/emma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Emojicode](<https://pldb.io/concepts/emojicode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [empirical](<https://pldb.io/concepts/empirical.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [emu](<https://pldb.io/concepts/emu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Enchilada](<https://pldb.io/concepts/enchilada.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Encore](<https://pldb.io/concepts/encore.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [english-programming-language](<https://pldb.io/concepts/english-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [eno](<https://pldb.io/concepts/eno.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Enso](<https://pldb.io/concepts/enso.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [enso](<https://pldb.io/concepts/enso-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Enterprise Mashup Markup Language](<https://pldb.io/concepts/enterprise-mashup-markup-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Epigram](<https://pldb.io/concepts/epigram.html>) | pl | 50 | Analogy | Unknown | — | F*, Standard ML |
| [EPILOG](<https://pldb.io/concepts/epilog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [epsilon](<https://pldb.io/concepts/epsilon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EqL](<https://pldb.io/concepts/eql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EQLog](<https://pldb.io/concepts/eqlog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EQS](<https://pldb.io/concepts/eqs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EQUATE](<https://pldb.io/concepts/equate.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ERB](<https://pldb.io/concepts/erb.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [erg](<https://pldb.io/concepts/erg.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ERROL](<https://pldb.io/concepts/errol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ESC/P](<https://pldb.io/concepts/esc-p.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Escapade](<https://pldb.io/concepts/escapade-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [eskew](<https://pldb.io/concepts/eskew.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ESP](<https://pldb.io/concepts/esp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Esterel](<https://pldb.io/concepts/esterel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [eta](<https://pldb.io/concepts/eta.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ETC](<https://pldb.io/concepts/etc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Etoys](<https://pldb.io/concepts/etoys.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Etude](<https://pldb.io/concepts/etude.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [euboea](<https://pldb.io/concepts/euboea.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Euclid](<https://pldb.io/concepts/euclid.html>) | pl | 61 | Analogy | Unknown | — | C++, Red, Rust |
| [Euler](<https://pldb.io/concepts/euler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EuLisp](<https://pldb.io/concepts/eulisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EUMEL](<https://pldb.io/concepts/eumel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Euphoria](<https://pldb.io/concepts/euphoria.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Eurisko](<https://pldb.io/concepts/eurisko.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Eva](<https://pldb.io/concepts/eva.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Eve](<https://pldb.io/concepts/eve.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EXAPT](<https://pldb.io/concepts/exapt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EXEC](<https://pldb.io/concepts/cms-exec.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EXEC 2](<https://pldb.io/concepts/exec-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Executable JSON](<https://pldb.io/concepts/executable-json.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Executive Systems Problem Oriented Language](<https://pldb.io/concepts/espol.html>) | pl | 30 | Relative | Unknown | — | ALGOL 60 |
| [EXEL](<https://pldb.io/concepts/exel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [exkited](<https://pldb.io/concepts/exkited.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Expect](<https://pldb.io/concepts/expect.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EXPLAN](<https://pldb.io/concepts/explan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EXPLOR](<https://pldb.io/concepts/explor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Explorer](<https://pldb.io/concepts/explorer.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [expresso](<https://pldb.io/concepts/expresso.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Extempore](<https://pldb.io/concepts/extempore.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Extended ML](<https://pldb.io/concepts/extended-ml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Extended Pascal](<https://pldb.io/concepts/extended-pascal.html>) | pl | 50 | Relative | Unknown | — | Pascal |
| [Extensible Embeddable Language](<https://pldb.io/concepts/extensible-embeddable-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EXTRAN](<https://pldb.io/concepts/extran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EYG](<https://pldb.io/concepts/eyg.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [EZ](<https://pldb.io/concepts/ez.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ezhil](<https://pldb.io/concepts/ezhil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [F](<https://pldb.io/concepts/apter-f.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [F](<https://pldb.io/concepts/f.html>) | pl | 18 | Analogy | Unknown | — | MATLAB |
| [F-Script](<https://pldb.io/concepts/f-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Faber](<https://pldb.io/concepts/faber.html>) | pl | 35 | Baseline | 14–100 | static typing, exceptions, generics or macros, functions and assignment | Insufficient individual evidence |
| [Fable](<https://pldb.io/concepts/fable.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fable](<https://pldb.io/concepts/fable-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FAC](<https://pldb.io/concepts/fac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Facelets](<https://pldb.io/concepts/facelets.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FaCT](<https://pldb.io/concepts/fact-lang.html>) | pl | 53 | Relative | Unknown | — | C |
| [FAD](<https://pldb.io/concepts/fad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Falcon](<https://pldb.io/concepts/falcon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [False](<https://pldb.io/concepts/false.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Family BASIC](<https://pldb.io/concepts/family-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fancy](<https://pldb.io/concepts/fancy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fantom](<https://pldb.io/concepts/fantom.html>) | pl | 19 | Analogy | Unknown | — | Smalltalk, Erlang |
| [FAR](<https://pldb.io/concepts/far.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FastTrack Scripting Host](<https://pldb.io/concepts/fasttrack-scripting-host.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FAUST](<https://pldb.io/concepts/faust.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fawlty](<https://pldb.io/concepts/fawlty.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fay](<https://pldb.io/concepts/fay.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FCL](<https://pldb.io/concepts/fcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FCPU](<https://pldb.io/concepts/fcpu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fe](<https://pldb.io/concepts/fe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Felix](<https://pldb.io/concepts/felix.html>) | pl | 35 | Baseline | 3–100 | generics or macros | Insufficient individual evidence |
| [femtolisp](<https://pldb.io/concepts/femtolisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fenix Project](<https://pldb.io/concepts/fenix-project.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fennel](<https://pldb.io/concepts/fennel.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [Ferite](<https://pldb.io/concepts/ferite.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fern](<https://pldb.io/concepts/fern.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ferret](<https://pldb.io/concepts/ferret.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [Fibonacci](<https://pldb.io/concepts/fibonacci.html>) | pl | 56 | Analogy | Unknown | — | Crystal |
| [Fickle](<https://pldb.io/concepts/fickle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [File Oriented Interpretive Language](<https://pldb.io/concepts/foil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Filebench WML](<https://pldb.io/concepts/filebench-wml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FILETAB](<https://pldb.io/concepts/filetab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [filetab-d](<https://pldb.io/concepts/filetab-d.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Filterscript](<https://pldb.io/concepts/filterscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Finite State Language](<https://pldb.io/concepts/fsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [firrtl](<https://pldb.io/concepts/firrtl.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [fish](<https://pldb.io/concepts/fish.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fizz](<https://pldb.io/concepts/fizz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fjs](<https://pldb.io/concepts/fjs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fjölnir](<https://pldb.io/concepts/fjolnir.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FL](<https://pldb.io/concepts/fl.html>) | pl | 24 | Analogy | Unknown | — | Erlang |
| [FLACC](<https://pldb.io/concepts/flacc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [flagship](<https://pldb.io/concepts/flagship.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [flame-ir](<https://pldb.io/concepts/flame-ir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [FLANG](<https://pldb.io/concepts/flang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flapjax](<https://pldb.io/concepts/flapjax.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flare](<https://pldb.io/concepts/flare.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flatline](<https://pldb.io/concepts/flatline.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flavors](<https://pldb.io/concepts/flavors.html>) | pl | 41 | Analogy | Unknown | — | Objective-C, Smalltalk |
| [fleck](<https://pldb.io/concepts/fleck.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FLENG++](<https://pldb.io/concepts/flengpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FLEX](<https://pldb.io/concepts/flex.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flex language](<https://pldb.io/concepts/flex-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FleXML](<https://pldb.io/concepts/flexml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FLIC](<https://pldb.io/concepts/flic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flix](<https://pldb.io/concepts/flix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [floorplan](<https://pldb.io/concepts/floorplan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flora](<https://pldb.io/concepts/flora.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Floral](<https://pldb.io/concepts/floral.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FloScript](<https://pldb.io/concepts/floscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flow](<https://pldb.io/concepts/flow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FLOW-MATIC](<https://pldb.io/concepts/flow-matic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flow9](<https://pldb.io/concepts/flow9.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flowcode](<https://pldb.io/concepts/flowcode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Flowgorithm](<https://pldb.io/concepts/flowgorithm.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [flowlog](<https://pldb.io/concepts/flowlog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [flownote](<https://pldb.io/concepts/flownote.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [flua](<https://pldb.io/concepts/flua.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FLUX](<https://pldb.io/concepts/flux.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [flux-lang](<https://pldb.io/concepts/flux-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fmj](<https://pldb.io/concepts/fmj.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FML](<https://pldb.io/concepts/fml-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fo](<https://pldb.io/concepts/fo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FOCUS](<https://pldb.io/concepts/focus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [foogol](<https://pldb.io/concepts/foogol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORAL](<https://pldb.io/concepts/foral.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORAL LP](<https://pldb.io/concepts/foral-lp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORALL](<https://pldb.io/concepts/forall.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [forest-lang](<https://pldb.io/concepts/forest-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORK](<https://pldb.io/concepts/fork.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fork-lang](<https://pldb.io/concepts/fork-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fork95](<https://pldb.io/concepts/fork95.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORMAC](<https://pldb.io/concepts/formac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [formality](<https://pldb.io/concepts/formality.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Forml](<https://pldb.io/concepts/forml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORMS/3](<https://pldb.io/concepts/forms-3.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Formula language](<https://pldb.io/concepts/formula.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Formulating On-Line Calculations in Algebraic Language](<https://pldb.io/concepts/focal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Forsp](<https://pldb.io/concepts/forsp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Forte 4GL](<https://pldb.io/concepts/forte-4gl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ForthScript](<https://pldb.io/concepts/forthscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORTRAN 77](<https://pldb.io/concepts/fortran-77.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fortran 8x](<https://pldb.io/concepts/fortran-8x.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fortran 90](<https://pldb.io/concepts/fortran-90.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORTRAN assembly program](<https://pldb.io/concepts/fap.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [FORTRAN CEP](<https://pldb.io/concepts/fortran-cep.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fortran D](<https://pldb.io/concepts/fortran-d.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORTRAN II](<https://pldb.io/concepts/fortran-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORTRAN III](<https://pldb.io/concepts/fortran-iii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORTRAN IV](<https://pldb.io/concepts/fortran-iv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fortran M](<https://pldb.io/concepts/fortran-m.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FORTRANSIT](<https://pldb.io/concepts/fortransit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fortress](<https://pldb.io/concepts/fortress.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Foundation Query Language](<https://pldb.io/concepts/fql.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [foundry](<https://pldb.io/concepts/foundry.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fox](<https://pldb.io/concepts/fox.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FoxPRO](<https://pldb.io/concepts/foxpro.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [FP](<https://pldb.io/concepts/fp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fp](<https://pldb.io/concepts/fp3.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FP2](<https://pldb.io/concepts/fp2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FpgaC](<https://pldb.io/concepts/fpgac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [frame](<https://pldb.io/concepts/frame.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Framework office suite](<https://pldb.io/concepts/framework-office-suite.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FRAN](<https://pldb.io/concepts/fran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FRANK](<https://pldb.io/concepts/frank.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Frank](<https://pldb.io/concepts/frank-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Free Pascal](<https://pldb.io/concepts/free-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FreeBASIC](<https://pldb.io/concepts/freebasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Freefem](<https://pldb.io/concepts/freefem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Freelang](<https://pldb.io/concepts/freelang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FreeMarker](<https://pldb.io/concepts/freemarker.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Frege](<https://pldb.io/concepts/frege.html>) | pl | 37 | Analogy | Unknown | — | Haskell, Elm, Gleam |
| [Frenetic](<https://pldb.io/concepts/frenetic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fresco](<https://pldb.io/concepts/fresco.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Friendly Enough Expression Language](<https://pldb.io/concepts/feel.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Frink](<https://pldb.io/concepts/frink.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Frost](<https://pldb.io/concepts/frost.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [frtime](<https://pldb.io/concepts/frtime.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [fructure-editor](<https://pldb.io/concepts/fructure-editor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fully Automated Compiling Technique](<https://pldb.io/concepts/fact.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fun](<https://pldb.io/concepts/fun.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FuncSug](<https://pldb.io/concepts/funcsug.html>) | pl | 35 | Baseline | 3–100 | functions and assignment | Insufficient individual evidence |
| [Function block diagram](<https://pldb.io/concepts/function-block-diagram.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Functional PHP Preprocessor](<https://pldb.io/concepts/fpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [funl](<https://pldb.io/concepts/funl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Futhark](<https://pldb.io/concepts/futhark.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [FutureBASIC](<https://pldb.io/concepts/futurebasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FutureScript](<https://pldb.io/concepts/futurescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Fuzuli](<https://pldb.io/concepts/fuzuli.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FX-87](<https://pldb.io/concepts/fx-87.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [FXScript](<https://pldb.io/concepts/fxscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [g-2](<https://pldb.io/concepts/g-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [G-code](<https://pldb.io/concepts/g-code.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [g-expressions](<https://pldb.io/concepts/g-expressions.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [g-fu](<https://pldb.io/concepts/g-fu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [G-Portugol](<https://pldb.io/concepts/g-portugol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GAEA](<https://pldb.io/concepts/gaea.html>) | pl | 9 | Relative | Unknown | — | Prolog |
| [Gaiman](<https://pldb.io/concepts/gaiman.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GALA](<https://pldb.io/concepts/gala.html>) | pl | 43 | Analogy | Unknown | — | Scala |
| [Galaksija BASIC](<https://pldb.io/concepts/galaksija-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Galileo](<https://pldb.io/concepts/galileo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gambas](<https://pldb.io/concepts/gambas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GAME](<https://pldb.io/concepts/game.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Game Maker Language](<https://pldb.io/concepts/game-maker-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Game Oriented Assembly Lisp](<https://pldb.io/concepts/game-oriented-assembly-lisp.html>) | pl | 30 | Analogy | Unknown | — | APL, Modula-3, Red |
| [GameMonkey Script](<https://pldb.io/concepts/gamemonkey-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GamerLanguage](<https://pldb.io/concepts/gamerlanguage.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GAML](<https://pldb.io/concepts/gaml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GAMS](<https://pldb.io/concepts/gams.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GAMS](<https://pldb.io/concepts/general-algebraic-modeling-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GAP](<https://pldb.io/concepts/gap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gargoyle](<https://pldb.io/concepts/gargoyle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GARP](<https://pldb.io/concepts/garp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GASP II](<https://pldb.io/concepts/gasp-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GAT](<https://pldb.io/concepts/gat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gauche Scheme implementation](<https://pldb.io/concepts/gauche.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GaussFit](<https://pldb.io/concepts/gaussfit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GCC GENERIC](<https://pldb.io/concepts/generic.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [GCC GIMPLE](<https://pldb.io/concepts/gimple.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [GCC Machine Description](<https://pldb.io/concepts/gcc-machine-description.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GCLA II](<https://pldb.io/concepts/gcla-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GCP](<https://pldb.io/concepts/gcp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GDPL](<https://pldb.io/concepts/gdpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gedanken](<https://pldb.io/concepts/gedanken.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GEL Genius](<https://pldb.io/concepts/genius-extension-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gello Expression Language](<https://pldb.io/concepts/gello.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GEM](<https://pldb.io/concepts/gem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [General Activity Simulation Program](<https://pldb.io/concepts/gasp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [General purpose](<https://pldb.io/concepts/gp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [General Purpose Simulation System](<https://pldb.io/concepts/gpss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [General-purpose macro processor](<https://pldb.io/concepts/gema.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Generic Haskell](<https://pldb.io/concepts/generic-haskell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Genero Business Development Language](<https://pldb.io/concepts/genero.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GeneXus](<https://pldb.io/concepts/genexus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Genie](<https://pldb.io/concepts/genie.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Genshi](<https://pldb.io/concepts/genshi.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Genshi Text](<https://pldb.io/concepts/genshi-text.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [gentee](<https://pldb.io/concepts/gentee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gentoo Ebuild](<https://pldb.io/concepts/gentoo-ebuild.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GENTRAN](<https://pldb.io/concepts/gentran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GENTRAN 90](<https://pldb.io/concepts/gentran-90.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GEORGE](<https://pldb.io/concepts/george.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gerald](<https://pldb.io/concepts/gerald.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gerbil Scheme](<https://pldb.io/concepts/gerbil.html>) | pl | 21 | Analogy | 3–100 | generics or macros | Racket |
| [GERMINAL](<https://pldb.io/concepts/germinal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GETlang](<https://pldb.io/concepts/getlang.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [GFA BASIC](<https://pldb.io/concepts/gfa-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [gfoo](<https://pldb.io/concepts/gfoo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gforth](<https://pldb.io/concepts/gforth.html>) | pl | 34 | Relative | Unknown | — | Forth |
| [Gherkin](<https://pldb.io/concepts/gherkin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ghostscript](<https://pldb.io/concepts/ghostscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [gintonic](<https://pldb.io/concepts/gintonic.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Giotto](<https://pldb.io/concepts/giotto.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gist](<https://pldb.io/concepts/gist.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GKS](<https://pldb.io/concepts/gks.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GLBasic](<https://pldb.io/concepts/glbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GLIDE](<https://pldb.io/concepts/glide.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Glish](<https://pldb.io/concepts/glish.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Glisp](<https://pldb.io/concepts/glisp.html>) | visual | 19 | Analogy | Unknown | — | Emacs Lisp, LFE, Scratch |
| [GLMS](<https://pldb.io/concepts/glms.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GLOSS](<https://pldb.io/concepts/gloss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GLU](<https://pldb.io/concepts/glu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Glue-Nail](<https://pldb.io/concepts/glue-nail.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [gluon](<https://pldb.io/concepts/gluon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [glush](<https://pldb.io/concepts/glush.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Glyph](<https://pldb.io/concepts/glyph.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GML](<https://pldb.io/concepts/ibm-gml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gnome Basic](<https://pldb.io/concepts/gnome-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GNU E](<https://pldb.io/concepts/gnu-e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GNU Poke](<https://pldb.io/concepts/poke.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [gnu-rtl](<https://pldb.io/concepts/gnu-rtl.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [Gnuplot](<https://pldb.io/concepts/gnuplot.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Go!](<https://pldb.io/concepts/go-bang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Goal](<https://pldb.io/concepts/goal.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [goby](<https://pldb.io/concepts/goby.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gofer](<https://pldb.io/concepts/gofer.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GOLD](<https://pldb.io/concepts/gold.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Golo](<https://pldb.io/concepts/golo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Golog](<https://pldb.io/concepts/golog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Google Apps Script](<https://pldb.io/concepts/google-apps-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gooo](<https://pldb.io/concepts/gooo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [goose](<https://pldb.io/concepts/goose.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GOQL](<https://pldb.io/concepts/goql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GorillaScript](<https://pldb.io/concepts/gorillascript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GOSPEL](<https://pldb.io/concepts/gospel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gosu](<https://pldb.io/concepts/gosu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GPDS](<https://pldb.io/concepts/gpds.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GPGS](<https://pldb.io/concepts/gpgs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GPS](<https://pldb.io/concepts/gps.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GPSS FORTRAN](<https://pldb.io/concepts/gpss-fortran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GPSS/360](<https://pldb.io/concepts/gpss-360.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GPSS/85](<https://pldb.io/concepts/gpss-85.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GQL](<https://pldb.io/concepts/gql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GQL (Graph Query Language)](<https://pldb.io/concepts/graph-query-language.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [GRAAL](<https://pldb.io/concepts/graal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Grace](<https://pldb.io/concepts/grace.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GRAD Assistant](<https://pldb.io/concepts/grad-assistant.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [grain](<https://pldb.io/concepts/grain.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Grammatical Framework](<https://pldb.io/concepts/grammatical-framework.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Grapheasy](<https://pldb.io/concepts/grapheasy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Graphics BASIC](<https://pldb.io/concepts/graphics-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GraphIt](<https://pldb.io/concepts/graph-it.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GraphLog](<https://pldb.io/concepts/graphlog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GRAPHOS](<https://pldb.io/concepts/graphos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GraphQL+-](<https://pldb.io/concepts/graphql-plus-minus.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Graqula](<https://pldb.io/concepts/graqula.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GRASS](<https://pldb.io/concepts/grass.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [gravity](<https://pldb.io/concepts/gravity.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Green](<https://pldb.io/concepts/green.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gremlin](<https://pldb.io/concepts/gremlin.html>) | queryLanguage | 15 | Analogy | Unknown | — | Red, SQL, Tcl |
| [Gren](<https://pldb.io/concepts/gren.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [grep](<https://pldb.io/concepts/grep.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GRIN](<https://pldb.io/concepts/grin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GRML](<https://pldb.io/concepts/grml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GROOVE](<https://pldb.io/concepts/groove.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Groovy Server Pages](<https://pldb.io/concepts/groovy-server-pages.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GROUPLOG](<https://pldb.io/concepts/grouplog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GSBL](<https://pldb.io/concepts/gsbl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GSQL](<https://pldb.io/concepts/gsql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GUIDE](<https://pldb.io/concepts/guide.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Guile](<https://pldb.io/concepts/guile.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Guix Workflow Language](<https://pldb.io/concepts/gwl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [gura](<https://pldb.io/concepts/gura.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [guru](<https://pldb.io/concepts/guru.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GVL](<https://pldb.io/concepts/gvl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GW-BASIC](<https://pldb.io/concepts/gw-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gwion](<https://pldb.io/concepts/gwion.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [GXL](<https://pldb.io/concepts/gxl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gypsy](<https://pldb.io/concepts/gypsy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Gödel (Goedel)](<https://pldb.io/concepts/godel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [H#](<https://pldb.io/concepts/h-sharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [H++](<https://pldb.io/concepts/hpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [H0 (Human Zero)](<https://pldb.io/concepts/human-zero.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [habit](<https://pldb.io/concepts/habit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hac](<https://pldb.io/concepts/hac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hackett](<https://pldb.io/concepts/hackett.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [hackppl](<https://pldb.io/concepts/hackppl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hacspec](<https://pldb.io/concepts/hacspec.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HAGGIS](<https://pldb.io/concepts/haggis.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [hakaru](<https://pldb.io/concepts/hakaru.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HAL/S](<https://pldb.io/concepts/hal-s.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Halide](<https://pldb.io/concepts/halide.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ham](<https://pldb.io/concepts/ham.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HAML](<https://pldb.io/concepts/haml.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hamler](<https://pldb.io/concepts/hamler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hancock](<https://pldb.io/concepts/hancock.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Handel-C](<https://pldb.io/concepts/handel-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Handlebars](<https://pldb.io/concepts/handlebars.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hank](<https://pldb.io/concepts/hank.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Harbour](<https://pldb.io/concepts/harbour.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [harlan](<https://pldb.io/concepts/harlan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HARVEY](<https://pldb.io/concepts/harvey.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hashlink](<https://pldb.io/concepts/hashlink.html>) | bytecode | 38 | Analogy | Unknown | — | WebAssembly |
| [Haskell#](<https://pldb.io/concepts/haskell-sharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HASL](<https://pldb.io/concepts/hasl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [haste](<https://pldb.io/concepts/haste.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HAYSTAQ](<https://pldb.io/concepts/haystaq.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Hazel](<https://pldb.io/concepts/hazel.html>) | pl | 10 | Analogy | Unknown | — | Scratch |
| [Hbasic](<https://pldb.io/concepts/hbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [heap.coffee](<https://pldb.io/concepts/heap.coffee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hecl](<https://pldb.io/concepts/hecl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hedy](<https://pldb.io/concepts/hedy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HeLang](<https://pldb.io/concepts/helang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [helena](<https://pldb.io/concepts/helena.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [helium](<https://pldb.io/concepts/helium.html>) | pl | 38 | Relative | Unknown | — | Haskell |
| [hello](<https://pldb.io/concepts/hello.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HELPER](<https://pldb.io/concepts/helper.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [henk](<https://pldb.io/concepts/henk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hera](<https://pldb.io/concepts/hera.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HERAKLIT](<https://pldb.io/concepts/heraklit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Herbrand](<https://pldb.io/concepts/herbrand.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hermes](<https://pldb.io/concepts/hermes.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Heron](<https://pldb.io/concepts/heron.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Heron](<https://pldb.io/concepts/heron-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hexcel](<https://pldb.io/concepts/hexcel.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Hi-Visual](<https://pldb.io/concepts/hi-visual.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [High Level Assembly](<https://pldb.io/concepts/hla.html>) | assembly | 43 | Analogy | 3–100 | generics or macros | Dylan |
| [High Tech BASIC](<https://pldb.io/concepts/high-tech-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hilbert](<https://pldb.io/concepts/hilbert.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hilde](<https://pldb.io/concepts/hilde.html>) | pl | 55 | Analogy | Unknown | — | Austral, Erlang |
| [Hilltop](<https://pldb.io/concepts/hilltop-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hilvl](<https://pldb.io/concepts/hilvl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hina](<https://pldb.io/concepts/hina.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HiQ](<https://pldb.io/concepts/hiq.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hivemind](<https://pldb.io/concepts/hivemind.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HiveQL](<https://pldb.io/concepts/hiveql.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [HL7](<https://pldb.io/concepts/hl7.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HLASM](<https://pldb.io/concepts/hlasm.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [HMMM](<https://pldb.io/concepts/hmmm.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [HMSL](<https://pldb.io/concepts/hmsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hobbes](<https://pldb.io/concepts/hobbes.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HOL](<https://pldb.io/concepts/hol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HOLCF](<https://pldb.io/concepts/holcf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Holo](<https://pldb.io/concepts/holo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [holonforth](<https://pldb.io/concepts/holonforth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [holyc](<https://pldb.io/concepts/holyc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Homespring](<https://pldb.io/concepts/homespring.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [honu](<https://pldb.io/concepts/honu.html>) | pl | 35 | Baseline | 3–100 | generics or macros | Insufficient individual evidence |
| [Hook](<https://pldb.io/concepts/hook.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hoon](<https://pldb.io/concepts/hoon.html>) | pl | 32 | Analogy | Unknown | — | Elm, Gleam, PureScript |
| [hoot-smalltalk](<https://pldb.io/concepts/hoot-smalltalk.html>) | pl | 35 | Baseline | 3–100 | messages or threads | Insufficient individual evidence |
| [Hop](<https://pldb.io/concepts/hop.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HOPE](<https://pldb.io/concepts/hope.html>) | pl | 43 | Analogy | Unknown | — | Scala |
| [Hopscotch](<https://pldb.io/concepts/hopscotch.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Horse64](<https://pldb.io/concepts/horse64.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Horse64 Root](<https://pldb.io/concepts/horse64-root.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hot Cocoa Lisp](<https://pldb.io/concepts/hotcocoalisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hotdog](<https://pldb.io/concepts/hotdog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HP BASIC for OpenVMS](<https://pldb.io/concepts/hp-basic-for-openvms.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HP Time-Shared BASIC](<https://pldb.io/concepts/hp-time-shared-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HP-GL](<https://pldb.io/concepts/hp-gl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HP-PASCAL](<https://pldb.io/concepts/hp-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HPRL](<https://pldb.io/concepts/hprl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HScript](<https://pldb.io/concepts/hscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HSL](<https://pldb.io/concepts/hsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HSML](<https://pldb.io/concepts/hsml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hspec](<https://pldb.io/concepts/hspec.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HTEL](<https://pldb.io/concepts/htel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HTL](<https://pldb.io/concepts/htl.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [htmx](<https://pldb.io/concepts/htmx.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HTSQL](<https://pldb.io/concepts/htsql.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [httplang](<https://pldb.io/concepts/httplang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [huginn](<https://pldb.io/concepts/huginn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HUGO](<https://pldb.io/concepts/hugo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hummingbird QuickScript](<https://pldb.io/concepts/hummingbird-quickscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hush](<https://pldb.io/concepts/hush.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HuwCode](<https://pldb.io/concepts/huwcode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [hvm](<https://pldb.io/concepts/hvm.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [Hy](<https://pldb.io/concepts/hy.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [Hybrid](<https://pldb.io/concepts/hybrid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hybrix](<https://pldb.io/concepts/hybrix.html>) | pl | 43 | Analogy | 9–100 | static typing, generics or macros, functions and assignment | Modula-3, F#, Haskell |
| [HyCom](<https://pldb.io/concepts/hycom.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HYPAC](<https://pldb.io/concepts/hypac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hyper Basic](<https://pldb.io/concepts/hyper-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HyperCard](<https://pldb.io/concepts/hypercard.html>) | pl | 35 | Baseline | 3–100 | messages or threads | Insufficient individual evidence |
| [Hyperflow](<https://pldb.io/concepts/hyperflow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HyperFun](<https://pldb.io/concepts/hyperfun.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hyperlisp](<https://pldb.io/concepts/hyperlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hyperlog](<https://pldb.io/concepts/hyperlog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hyperscript](<https://pldb.io/concepts/hyperscript.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Hyperscript](<https://pldb.io/concepts/hyperscript-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HyperTalk](<https://pldb.io/concepts/hypertalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HyPhy](<https://pldb.io/concepts/hyphy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HyTime](<https://pldb.io/concepts/hytime.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [HYTRAN](<https://pldb.io/concepts/hytran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [I](<https://pldb.io/concepts/i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IAL](<https://pldb.io/concepts/ial.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IAM](<https://pldb.io/concepts/iam.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IB-Templog](<https://pldb.io/concepts/ib-templog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IBEX](<https://pldb.io/concepts/ibex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IBM 1620](<https://pldb.io/concepts/1620sps.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [IBM BASIC](<https://pldb.io/concepts/ibm-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IBM BASICA](<https://pldb.io/concepts/ibm-basica.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IBM HAScript](<https://pldb.io/concepts/hascript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IBM i Control Language](<https://pldb.io/concepts/ibm-i-control-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IBM Informix-4GL](<https://pldb.io/concepts/informix.html>) | queryLanguage | 5 | Analogy | Unknown | — | SQL, jq |
| [IBM Logo](<https://pldb.io/concepts/ibm-logo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IBM Programming Language/Advanced Systems](<https://pldb.io/concepts/pl-as.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IBM Rational SQABasic](<https://pldb.io/concepts/ibm-rational-sqabasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ibm-system-38-language](<https://pldb.io/concepts/ibm-system-38-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ibuki CL](<https://pldb.io/concepts/ibuki-cl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [icarus](<https://pldb.io/concepts/icarus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IcedCoffeeScript](<https://pldb.io/concepts/icedcoffeescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ICETRAN](<https://pldb.io/concepts/icetran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Icon](<https://pldb.io/concepts/icon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ICOT](<https://pldb.io/concepts/icot.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Idio](<https://pldb.io/concepts/idio.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IDL](<https://pldb.io/concepts/idl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [idyll](<https://pldb.io/concepts/idyll.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IFO](<https://pldb.io/concepts/ifo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IFPS](<https://pldb.io/concepts/ifps.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IGOR Pro](<https://pldb.io/concepts/igor-pro.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IITRAN](<https://pldb.io/concepts/iitran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ikarus Scheme implementation](<https://pldb.io/concepts/ikarus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ILU](<https://pldb.io/concepts/ilu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ILX](<https://pldb.io/concepts/ilx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IMAGE](<https://pldb.io/concepts/image.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Imandra Protocol Language](<https://pldb.io/concepts/imandra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Imba](<https://pldb.io/concepts/imba.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IMP](<https://pldb.io/concepts/imp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [imp](<https://pldb.io/concepts/imp-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IMP72](<https://pldb.io/concepts/imp72.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Impala](<https://pldb.io/concepts/impala.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Ina Jo](<https://pldb.io/concepts/ina-jo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [INC](<https://pldb.io/concepts/inc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Industrial Modeling and Programming Language](<https://pldb.io/concepts/impl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [INFER](<https://pldb.io/concepts/infer.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [INFOLOG](<https://pldb.io/concepts/infolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Inform](<https://pldb.io/concepts/inform.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Information Algebra](<https://pldb.io/concepts/information-algebra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Information Presentation Facility](<https://pldb.io/concepts/ipf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Information Processing Language](<https://pldb.io/concepts/information-processing-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ink-lang](<https://pldb.io/concepts/ink-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [inko](<https://pldb.io/concepts/inko.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [INMAGIC](<https://pldb.io/concepts/inmagic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Inno Setup](<https://pldb.io/concepts/inno-setup.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [INQUIRE](<https://pldb.io/concepts/inquire.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Inscan](<https://pldb.io/concepts/inscan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [INSIGHT](<https://pldb.io/concepts/insight.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Insitux](<https://pldb.io/concepts/insitux.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Instruction list](<https://pldb.io/concepts/instruction-list.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Integer BASIC](<https://pldb.io/concepts/integer-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Integrated Data Store](<https://pldb.io/concepts/ids.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [INTERACTIVE](<https://pldb.io/concepts/interactive.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Interactive C Interpreter](<https://pldb.io/concepts/ici.html>) | pl | 19 | Analogy | Unknown | — | Python, Ruby, Smalltalk |
| [INTERCELLAS](<https://pldb.io/concepts/intercellas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [InterCONS](<https://pldb.io/concepts/intercons.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Interleaved Notation](<https://pldb.io/concepts/interleaved-notation.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Interlisp](<https://pldb.io/concepts/interlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Interlisp-VAX](<https://pldb.io/concepts/interlisp-vax.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Invisible XML](<https://pldb.io/concepts/ixml.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [invokator](<https://pldb.io/concepts/invokator.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Io](<https://pldb.io/concepts/io.html>) | pl | 19 | Analogy | Unknown | — | Python, Ruby, Smalltalk |
| [Iode](<https://pldb.io/concepts/iode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ioke](<https://pldb.io/concepts/ioke.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ion Schema Language](<https://pldb.io/concepts/ion-schema.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [iota](<https://pldb.io/concepts/iota.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IP Pascal](<https://pldb.io/concepts/ip-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IPL](<https://pldb.io/concepts/intuitionistic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IPL-V](<https://pldb.io/concepts/ipl-v.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IpTables Rope](<https://pldb.io/concepts/iptables-rope.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IPTSCRAE](<https://pldb.io/concepts/iptscrae.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IQF](<https://pldb.io/concepts/iqf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Irvine Dataflow](<https://pldb.io/concepts/id.html>) | pl | 38 | Analogy | Unknown | — | Haskell, Scala, Elm |
| [Isabelle](<https://pldb.io/concepts/isabelle.html>) | pl | 9 | Analogy | Unknown | — | Prolog |
| [Isabelle-91](<https://pldb.io/concepts/isabelle-91.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Isabelle/HOL](<https://pldb.io/concepts/isabelle-hol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ISAC](<https://pldb.io/concepts/isac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ISBL](<https://pldb.io/concepts/isbl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [iScript](<https://pldb.io/concepts/iscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ISETL](<https://pldb.io/concepts/isetl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ISIS](<https://pldb.io/concepts/isis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ISLISP](<https://pldb.io/concepts/islisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ISPL](<https://pldb.io/concepts/ispl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ISWIM](<https://pldb.io/concepts/iswim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IT](<https://pldb.io/concepts/it.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ITL](<https://pldb.io/concepts/itl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [IVTRAN](<https://pldb.io/concepts/ivtran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ivy](<https://pldb.io/concepts/ivy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Izibasic](<https://pldb.io/concepts/izibasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [J#](<https://pldb.io/concepts/jsharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JACAL](<https://pldb.io/concepts/jacal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JACL](<https://pldb.io/concepts/jacl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JADE](<https://pldb.io/concepts/jade.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jakt](<https://pldb.io/concepts/jakt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jammy](<https://pldb.io/concepts/jammy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Janet](<https://pldb.io/concepts/janet.html>) | pl | 35 | Baseline | 3–100 | functions and assignment | Insufficient individual evidence |
| [Jank](<https://pldb.io/concepts/jank.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Janus](<https://pldb.io/concepts/janus-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Janus](<https://pldb.io/concepts/janus-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jaqt](<https://pldb.io/concepts/jaqt.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Jargon](<https://pldb.io/concepts/jargon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jasmin](<https://pldb.io/concepts/jasmin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jasper](<https://pldb.io/concepts/jasper.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Java Bytecode](<https://pldb.io/concepts/java-bytecode.html>) | bytecode | 38 | Analogy | Unknown | — | WebAssembly |
| [Java EE version history](<https://pldb.io/concepts/java-ee-version-history.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JavaCC](<https://pldb.io/concepts/javacc.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JavaFX Script](<https://pldb.io/concepts/javafx-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JavaML](<https://pldb.io/concepts/javaml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JAWS Scripting Language](<https://pldb.io/concepts/jaws-scripting-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jayfor](<https://pldb.io/concepts/jayfor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jazz](<https://pldb.io/concepts/jazz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jBC](<https://pldb.io/concepts/jbc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JCL](<https://pldb.io/concepts/jcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jedi](<https://pldb.io/concepts/jedi.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jedlang](<https://pldb.io/concepts/jedlang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jeebox](<https://pldb.io/concepts/jeebox.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jeeves](<https://pldb.io/concepts/jeeves.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jelly](<https://pldb.io/concepts/jelly.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jemplate](<https://pldb.io/concepts/jemplate.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jet](<https://pldb.io/concepts/jet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jet Propulsion Laboratory Display Information System](<https://pldb.io/concepts/jet-propulsion-laboratory-display-information-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JFlex](<https://pldb.io/concepts/jflex.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JFugue](<https://pldb.io/concepts/jfugue.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ji](<https://pldb.io/concepts/ji.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jill](<https://pldb.io/concepts/jill.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jingo](<https://pldb.io/concepts/jingo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jinja](<https://pldb.io/concepts/jinja.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jinx](<https://pldb.io/concepts/jinx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jison](<https://pldb.io/concepts/jison.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jison Lex](<https://pldb.io/concepts/jison-lex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jisp](<https://pldb.io/concepts/jisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jiyu](<https://pldb.io/concepts/jiyu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JLang](<https://pldb.io/concepts/jlang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JMESPath](<https://pldb.io/concepts/jmespath.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JMSL](<https://pldb.io/concepts/jmsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Joe-E](<https://pldb.io/concepts/joe-e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Join Java](<https://pldb.io/concepts/join-java.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [joker](<https://pldb.io/concepts/joker.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jolie](<https://pldb.io/concepts/jolie.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jonprl](<https://pldb.io/concepts/jonprl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JOSIE](<https://pldb.io/concepts/josie.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JOSS](<https://pldb.io/concepts/joss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JOSS Extended and Adapted for Nineteen-hundred](<https://pldb.io/concepts/jean.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JOSS II](<https://pldb.io/concepts/joss-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Joule](<https://pldb.io/concepts/joule.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JOVIAL](<https://pldb.io/concepts/jovial.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Joy](<https://pldb.io/concepts/joy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Joyce](<https://pldb.io/concepts/joyce.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JOYCE+](<https://pldb.io/concepts/joycep.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JPL](<https://pldb.io/concepts/jpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JR](<https://pldb.io/concepts/jr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JRuby](<https://pldb.io/concepts/jruby.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JS++](<https://pldb.io/concepts/jspp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JScript](<https://pldb.io/concepts/jscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JSGF](<https://pldb.io/concepts/jsgf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JSL](<https://pldb.io/concepts/jsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JSLT](<https://pldb.io/concepts/jslt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JSON lambda](<https://pldb.io/concepts/json-lambda.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [JSON Query Language](<https://pldb.io/concepts/jql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [JSONiq](<https://pldb.io/concepts/jsoniq.html>) | queryLanguage | 1 | Analogy | Unknown | — | Cypher Query Language, SPARQL, GraphQL |
| [JSONScript](<https://pldb.io/concepts/json-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JSP](<https://pldb.io/concepts/java-server-pages.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [jsparagus](<https://pldb.io/concepts/jsparagus.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JSX](<https://pldb.io/concepts/jsx.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [JSyn](<https://pldb.io/concepts/jsyn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Judoscript](<https://pldb.io/concepts/judoscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [juicy](<https://pldb.io/concepts/juicy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jule](<https://pldb.io/concepts/jule.html>) | pl | 62 | Analogy | 24–100 | static typing, structs, pointers, manual memory, generics or macros, messages or threads, functions and assignment | C, C3 |
| [juniper](<https://pldb.io/concepts/juniper.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Juno](<https://pldb.io/concepts/juno.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Just](<https://pldb.io/concepts/just.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Just Another Scripting Syntax](<https://pldb.io/concepts/jass.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [juttle](<https://pldb.io/concepts/juttle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [juvix](<https://pldb.io/concepts/juvix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Jython](<https://pldb.io/concepts/jython.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [k-framework](<https://pldb.io/concepts/k-framework.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kaffeine](<https://pldb.io/concepts/kaffeine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kai](<https://pldb.io/concepts/kai.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kaikai](<https://pldb.io/concepts/kaikai.html>) | pl | 35 | Analogy | 4–100 | static typing | Haskell, Elm, Gleam |
| [KAIL](<https://pldb.io/concepts/kail.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kal](<https://pldb.io/concepts/kal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kaleidoquery](<https://pldb.io/concepts/kaleidoquery.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kaleidoscope](<https://pldb.io/concepts/kaleidoscope.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [Kaleidoscope'90](<https://pldb.io/concepts/kaleidoscope90.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kaleidoscope'91](<https://pldb.io/concepts/kaleidoscope91.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kalyn](<https://pldb.io/concepts/kalyn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kamby](<https://pldb.io/concepts/kamby.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KamilaLisp](<https://pldb.io/concepts/kamilalisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kappa](<https://pldb.io/concepts/kappa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Karel](<https://pldb.io/concepts/karel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KATE](<https://pldb.io/concepts/kate.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kaukatcr](<https://pldb.io/concepts/kaukatcr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KavaScript](<https://pldb.io/concepts/kavascript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kawa](<https://pldb.io/concepts/kawa-scheme-implementation.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kayia](<https://pldb.io/concepts/kayia.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KB](<https://pldb.io/concepts/kb.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KDL](<https://pldb.io/concepts/kdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KEE](<https://pldb.io/concepts/kee.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Keep It Short and Simple](<https://pldb.io/concepts/kiss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kei](<https://pldb.io/concepts/kei.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KEK-NODAL](<https://pldb.io/concepts/kek-nodal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [keli](<https://pldb.io/concepts/keli.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kerf](<https://pldb.io/concepts/kerf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kermeta](<https://pldb.io/concepts/kermeta.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kernel](<https://pldb.io/concepts/kernel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kernel-e](<https://pldb.io/concepts/kernel-e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kew](<https://pldb.io/concepts/kew.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KeyKit](<https://pldb.io/concepts/keykit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KGL](<https://pldb.io/concepts/kgl.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Khepri](<https://pldb.io/concepts/khepri.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ki](<https://pldb.io/concepts/ki.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kid templating language](<https://pldb.io/concepts/kid.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kiev](<https://pldb.io/concepts/kiev.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kilo LISP](<https://pldb.io/concepts/kilo-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kima](<https://pldb.io/concepts/kima.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [King Kong](<https://pldb.io/concepts/king-kong.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kit](<https://pldb.io/concepts/kit.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kitlang](<https://pldb.io/concepts/kitlang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kitten](<https://pldb.io/concepts/kitten.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kivy-lang](<https://pldb.io/concepts/kivy-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KiXtart](<https://pldb.io/concepts/kixtart.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KL-ONE](<https://pldb.io/concepts/kl-one.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KL0](<https://pldb.io/concepts/kl0.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KL1](<https://pldb.io/concepts/kl1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Klaim](<https://pldb.io/concepts/klaim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Klerer-May System](<https://pldb.io/concepts/klerer-may-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KLIPA](<https://pldb.io/concepts/klipa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Klong](<https://pldb.io/concepts/klong.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [Knight](<https://pldb.io/concepts/knight.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Knitr](<https://pldb.io/concepts/knitr.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Knowledge Acquisition and Representation Language](<https://pldb.io/concepts/karl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Knowledge Interchange Format](<https://pldb.io/concepts/knowledge-interchange-format.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Knowledge Query and Manipulation Language](<https://pldb.io/concepts/kqml.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [ko](<https://pldb.io/concepts/ko.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kode](<https://pldb.io/concepts/kode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kodu Game Lab](<https://pldb.io/concepts/kodu-game-lab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kogut](<https://pldb.io/concepts/kogut.html>) | pl | 13 | Analogy | Unknown | — | Tcl |
| [koi](<https://pldb.io/concepts/koi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kona](<https://pldb.io/concepts/kona.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Konna](<https://pldb.io/concepts/konna.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KonsolScript](<https://pldb.io/concepts/konsolscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Korn shell](<https://pldb.io/concepts/korn-shell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Koto](<https://pldb.io/concepts/koto.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KRC](<https://pldb.io/concepts/krc.html>) | pl | 35 | Analogy | Unknown | — | Agda |
| [KRIS](<https://pldb.io/concepts/kris.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KRL](<https://pldb.io/concepts/krl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KRL-0](<https://pldb.io/concepts/krl-0.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KRS](<https://pldb.io/concepts/krs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KRYPTON](<https://pldb.io/concepts/krypton.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ktye/k](<https://pldb.io/concepts/ktyek.html>) | pl | 11 | Relative | Unknown | — | K |
| [kuc](<https://pldb.io/concepts/kuc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kuin](<https://pldb.io/concepts/kuin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [KUKA Robot Language](<https://pldb.io/concepts/kuka.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [kumir](<https://pldb.io/concepts/kumir.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kuroko](<https://pldb.io/concepts/kuroko.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kvikkalkul](<https://pldb.io/concepts/kvikkalkul.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kylix](<https://pldb.io/concepts/kylix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Kyma](<https://pldb.io/concepts/kyma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [l](<https://pldb.io/concepts/l.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [L#](<https://pldb.io/concepts/lsharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [l2](<https://pldb.io/concepts/l2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [L6](<https://pldb.io/concepts/l6.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LABTRAN](<https://pldb.io/concepts/labtran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ladder Logic](<https://pldb.io/concepts/ladder-logic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lagoona](<https://pldb.io/concepts/lagoona.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lain](<https://pldb.io/concepts/lain.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lambcalc](<https://pldb.io/concepts/lambcalc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lambda-obliv](<https://pldb.io/concepts/lambda-obliv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lambda-zero](<https://pldb.io/concepts/lambda-zero.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lamderp](<https://pldb.io/concepts/lamderp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lamdu](<https://pldb.io/concepts/lamdu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LAMINA](<https://pldb.io/concepts/lamina.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lana](<https://pldb.io/concepts/lana.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Langage Implementation Systeme](<https://pldb.io/concepts/lis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Langage Sans Espoir](<https://pldb.io/concepts/lse.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Language for Class Description](<https://pldb.io/concepts/language-for-class-description.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Language for Your Remote Instruction by Computer](<https://pldb.io/concepts/lyric.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Language H](<https://pldb.io/concepts/language-h.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Laning and Zierler system](<https://pldb.io/concepts/laning-and-zierler-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LAP](<https://pldb.io/concepts/lap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Larceny Scheme implementation](<https://pldb.io/concepts/larceny.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Larch](<https://pldb.io/concepts/larch.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LARIS](<https://pldb.io/concepts/laris.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LARP](<https://pldb.io/concepts/larp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lasp](<https://pldb.io/concepts/lasp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LASS](<https://pldb.io/concepts/lass.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lasso](<https://pldb.io/concepts/lasso.html>) | pl | 27 | Analogy | Unknown | — | Python, Ruby, Pascal |
| [Lateralus](<https://pldb.io/concepts/lateralus.html>) | pl | 43 | Analogy | 4–100 | static typing | Scala |
| [latino](<https://pldb.io/concepts/latino.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Latte](<https://pldb.io/concepts/latte.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [latte-js](<https://pldb.io/concepts/latte-js.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LAURE](<https://pldb.io/concepts/laure.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lava](<https://pldb.io/concepts/lava.html>) | pl | 56 | Analogy | Unknown | — | Crystal |
| [Lawvere](<https://pldb.io/concepts/lawvere.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lax](<https://pldb.io/concepts/lax.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lazy ML](<https://pldb.io/concepts/lazyml.html>) | pl | 37 | Analogy | Unknown | — | Haskell, Elm, Gleam |
| [LC-3](<https://pldb.io/concepts/lc-3.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LCF](<https://pldb.io/concepts/lcf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LCL](<https://pldb.io/concepts/lcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LDL](<https://pldb.io/concepts/ldl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LDL1](<https://pldb.io/concepts/ldl1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ldpl](<https://pldb.io/concepts/ldpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Le-Lisp](<https://pldb.io/concepts/le-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [leaf](<https://pldb.io/concepts/leaf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LEAP](<https://pldb.io/concepts/leap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Leda](<https://pldb.io/concepts/leda.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [LEGO](<https://pldb.io/concepts/lego.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LEGOL](<https://pldb.io/concepts/legol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Leksika](<https://pldb.io/concepts/leksika.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lemick](<https://pldb.io/concepts/lemick.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lemon](<https://pldb.io/concepts/lemon.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lemon](<https://pldb.io/concepts/lemon-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Leogo](<https://pldb.io/concepts/leogo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Leopard](<https://pldb.io/concepts/leopard.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LES](<https://pldb.io/concepts/les.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LESK](<https://pldb.io/concepts/lesk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lesma](<https://pldb.io/concepts/lesma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Less](<https://pldb.io/concepts/less.html>) | stylesheetLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lever](<https://pldb.io/concepts/lever.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lex](<https://pldb.io/concepts/lex.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lexon](<https://pldb.io/concepts/lexon.html>) | contractLanguage | 48 | Analogy | Unknown | — | Solidity |
| [lezer](<https://pldb.io/concepts/lezer.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LFortran](<https://pldb.io/concepts/lfortran.html>) | pl | 60 | Relative | Unknown | — | Fortran |
| [LG](<https://pldb.io/concepts/lg.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LGDF](<https://pldb.io/concepts/lgdf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Li-Chen Wang](<https://pldb.io/concepts/li-chen-wang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Liberty BASIC](<https://pldb.io/concepts/liberty-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Libra](<https://pldb.io/concepts/libra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LIFE](<https://pldb.io/concepts/life.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lift](<https://pldb.io/concepts/lift.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ligo](<https://pldb.io/concepts/ligo.html>) | contractLanguage | 48 | Analogy | Unknown | — | Solidity |
| [Lil](<https://pldb.io/concepts/lil.html>) | pl | 31 | Analogy | 3–100 | functions and assignment | APL, Modula-3, JavaScript |
| [Lila](<https://pldb.io/concepts/lila.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lila-lang](<https://pldb.io/concepts/lila-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lily](<https://pldb.io/concepts/lily.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LilyPond](<https://pldb.io/concepts/lilypond.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Limbo](<https://pldb.io/concepts/limbo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LIMDEP](<https://pldb.io/concepts/limdep.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LINC 4GL](<https://pldb.io/concepts/linc-4gl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lincoln Reckoner](<https://pldb.io/concepts/lincoln-reckoner.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Linda](<https://pldb.io/concepts/linda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Linden Scripting Language](<https://pldb.io/concepts/linden-scripting-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Linden Scripting Language](<https://pldb.io/concepts/lsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LinearML](<https://pldb.io/concepts/linearml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lingo](<https://pldb.io/concepts/lingo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lingua Graphica](<https://pldb.io/concepts/lingua-graphica.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Link](<https://pldb.io/concepts/link.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [links](<https://pldb.io/concepts/links.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Links](<https://pldb.io/concepts/links-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LinkText](<https://pldb.io/concepts/linktext.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Linoleum (L.in.oleum)](<https://pldb.io/concepts/linoleum.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Linotte](<https://pldb.io/concepts/linotte.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LINQ](<https://pldb.io/concepts/linq.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Liquid](<https://pldb.io/concepts/liquid.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [liquidity](<https://pldb.io/concepts/liquidity.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lisaac](<https://pldb.io/concepts/lisaac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LiSEB](<https://pldb.io/concepts/liseb.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LISP 1.5](<https://pldb.io/concepts/lisp-1-5.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LISP 2](<https://pldb.io/concepts/lisp-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LISP A](<https://pldb.io/concepts/lisp-a.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lisp Machine Lisp](<https://pldb.io/concepts/lisp-machine-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lisp Object-Oriented Programming System](<https://pldb.io/concepts/loops.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LispMe](<https://pldb.io/concepts/lispme.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lisptalk](<https://pldb.io/concepts/lisptalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LispWorks](<https://pldb.io/concepts/lispworks.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lispyscript](<https://pldb.io/concepts/lispyscript.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [Lite-C](<https://pldb.io/concepts/lite-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Literate Agda](<https://pldb.io/concepts/literate-agda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Literate CoffeeScript](<https://pldb.io/concepts/literate-coffeescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Literate Haskell](<https://pldb.io/concepts/literate-haskell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LiteScript](<https://pldb.io/concepts/litescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lithe](<https://pldb.io/concepts/lithe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [little](<https://pldb.io/concepts/little.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Little b](<https://pldb.io/concepts/little-b.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Little Implementation Language](<https://pldb.io/concepts/lil-lang.html>) | pl | 61 | Analogy | Unknown | — | C++, Red, Rust |
| [Little Smalltalk](<https://pldb.io/concepts/little-smalltalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LiveCode](<https://pldb.io/concepts/livecode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LiveScript](<https://pldb.io/concepts/livescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [llhd](<https://pldb.io/concepts/llhd.html>) | hardwareDescriptionLanguage | 24 | Analogy | Unknown | — | Verilog |
| [LNF](<https://pldb.io/concepts/lnf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LO](<https://pldb.io/concepts/lo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lobster](<https://pldb.io/concepts/lobster.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [local](<https://pldb.io/concepts/local.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [loci](<https://pldb.io/concepts/loci.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Locomotive BASIC](<https://pldb.io/concepts/locomotive-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOCS](<https://pldb.io/concepts/locs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOGAL](<https://pldb.io/concepts/logal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Logica](<https://pldb.io/concepts/logica.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Logicon](<https://pldb.io/concepts/logicon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOGIN](<https://pldb.io/concepts/login.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOGIST](<https://pldb.io/concepts/logist.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOGLAN](<https://pldb.io/concepts/loglan-pl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOGLISP](<https://pldb.io/concepts/loglisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [loglo](<https://pldb.io/concepts/loglo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOGOL](<https://pldb.io/concepts/logol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Logos](<https://pldb.io/concepts/logos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LogoWriter](<https://pldb.io/concepts/logowriter.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Logres](<https://pldb.io/concepts/logres.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [LogScheme](<https://pldb.io/concepts/logscheme.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Logtalk](<https://pldb.io/concepts/logtalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOL](<https://pldb.io/concepts/lol.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [LOLA](<https://pldb.io/concepts/lola.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lola-2](<https://pldb.io/concepts/lola-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lone](<https://pldb.io/concepts/lone.html>) | pl | 23 | Analogy | Unknown | — | Lisp (family baseline), Clojure, Emacs Lisp |
| [LookML](<https://pldb.io/concepts/lookml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LoomScript](<https://pldb.io/concepts/loomscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOOPN++](<https://pldb.io/concepts/loopnpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LORE](<https://pldb.io/concepts/lore.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lorel](<https://pldb.io/concepts/lorel.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [Lorel](<https://pldb.io/concepts/lorel-1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOTIS](<https://pldb.io/concepts/lotis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LOTOS](<https://pldb.io/concepts/lotos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LotusScript](<https://pldb.io/concepts/lotusscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Low Level Lisp](<https://pldb.io/concepts/lll.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Low\*](<https://pldb.io/concepts/lowstar.html>) | pl | 68 | Relative | Unknown | — | F* |
| [LPC](<https://pldb.io/concepts/lpc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LPL](<https://pldb.io/concepts/lpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LRLTRAN](<https://pldb.io/concepts/lrltran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [LUCID](<https://pldb.io/concepts/lucid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lucid](<https://pldb.io/concepts/lucid-lang.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lucid representations](<https://pldb.io/concepts/lucid-representations.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lucinda](<https://pldb.io/concepts/lucinda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Luna](<https://pldb.io/concepts/luna.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Luna](<https://pldb.io/concepts/luna-1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [lunar](<https://pldb.io/concepts/lunar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lush](<https://pldb.io/concepts/lush.html>) | pl | 56 | Analogy | Unknown | — | Crystal |
| [Lustre](<https://pldb.io/concepts/lustre.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lux](<https://pldb.io/concepts/lux.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [LYaPAS](<https://pldb.io/concepts/lyapas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lygon](<https://pldb.io/concepts/lygon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Lynx](<https://pldb.io/concepts/lynx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [M](<https://pldb.io/concepts/m-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [M-LISP](<https://pldb.io/concepts/m-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [M2001](<https://pldb.io/concepts/m2001.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [M4](<https://pldb.io/concepts/m4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [M4Sugar](<https://pldb.io/concepts/m4sugar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MacAims](<https://pldb.io/concepts/macaims.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MacBASIC](<https://pldb.io/concepts/macbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Macchiato](<https://pldb.io/concepts/macchiato.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MACE](<https://pldb.io/concepts/mace.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mach](<https://pldb.io/concepts/mach.html>) | pl | 61 | Analogy | 14–100 | static typing, structs, pointers, generics or macros | D, PL/I, C |
| [Machiavelli](<https://pldb.io/concepts/machiavelli.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Macintosh Common Lisp](<https://pldb.io/concepts/macintosh-common-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Maclisp](<https://pldb.io/concepts/maclisp.html>) | pl | 19 | Relative | Unknown | — | Lisp (family baseline) |
| [MACRO](<https://pldb.io/concepts/macro.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Macro SPITBOL](<https://pldb.io/concepts/macro-spitbol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MACRO-10](<https://pldb.io/concepts/macro-10.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MACRO-11](<https://pldb.io/concepts/macro-11.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MacroML](<https://pldb.io/concepts/macroml.html>) | pl | 34 | Analogy | Unknown | — | Hack |
| [MADCAP](<https://pldb.io/concepts/madcap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MADCAP VI](<https://pldb.io/concepts/madcap-vi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MADS](<https://pldb.io/concepts/mads.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mages](<https://pldb.io/concepts/mages.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Magic Paper](<https://pldb.io/concepts/magic-paper.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Magik](<https://pldb.io/concepts/magik.html>) | pl | 19 | Analogy | Unknown | — | Python, Ruby, Smalltalk |
| [MAGMA](<https://pldb.io/concepts/magma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Magma2](<https://pldb.io/concepts/magma2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [magritte](<https://pldb.io/concepts/magritte.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mai](<https://pldb.io/concepts/mai.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MAI Basic Four](<https://pldb.io/concepts/mai-basic-four.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Make](<https://pldb.io/concepts/make.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mako](<https://pldb.io/concepts/mako.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mallard BASIC](<https://pldb.io/concepts/mallard-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MALUS](<https://pldb.io/concepts/malus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mama](<https://pldb.io/concepts/mama-software.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mangle](<https://pldb.io/concepts/mangle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [manhood](<https://pldb.io/concepts/manhood.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [manool](<https://pldb.io/concepts/manool.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [manticore](<https://pldb.io/concepts/manticore.html>) | pl | 53 | Analogy | Unknown | — | Occam |
| [ManuScript](<https://pldb.io/concepts/manuscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MAP](<https://pldb.io/concepts/map.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [MapBasic](<https://pldb.io/concepts/mapbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mapgen](<https://pldb.io/concepts/mapgen.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Maple](<https://pldb.io/concepts/maple.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MAPPER](<https://pldb.io/concepts/mapper.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MAPQUERY](<https://pldb.io/concepts/mapquery.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MAPS](<https://pldb.io/concepts/maps.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [maraca-lang](<https://pldb.io/concepts/maraca-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MariaDB](<https://pldb.io/concepts/mariadb.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [MARK IV](<https://pldb.io/concepts/mark-iv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Markaby](<https://pldb.io/concepts/markaby.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MarkovJunior](<https://pldb.io/concepts/markovjunior.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Markus](<https://pldb.io/concepts/markus.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Marlais](<https://pldb.io/concepts/marlais.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Marmot](<https://pldb.io/concepts/marmot.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MARSYAS](<https://pldb.io/concepts/marsyas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [marten](<https://pldb.io/concepts/marten.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Martin-Lof Type Theory](<https://pldb.io/concepts/mltt.html>) | pl | 50 | Analogy | Unknown | — | F*, Standard ML |
| [Mary](<https://pldb.io/concepts/mary.html>) | pl | 53 | Relative | Unknown | — | ALGOL 68 |
| [Mary/2](<https://pldb.io/concepts/mary-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mascara](<https://pldb.io/concepts/mascara.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MASIM](<https://pldb.io/concepts/masim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mask](<https://pldb.io/concepts/maskjs.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MASM](<https://pldb.io/concepts/masm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MATH-MATIC](<https://pldb.io/concepts/math-matic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mathcad](<https://pldb.io/concepts/mathcad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mathematica](<https://pldb.io/concepts/mathematica.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [mathics](<https://pldb.io/concepts/mathics.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MATHLAB](<https://pldb.io/concepts/mathlab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MathLingua](<https://pldb.io/concepts/mathlingua.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mathsy](<https://pldb.io/concepts/mathsy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Matita](<https://pldb.io/concepts/matita.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MATRIX PASCAL](<https://pldb.io/concepts/matrix-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Maude](<https://pldb.io/concepts/maude.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MAVIS](<https://pldb.io/concepts/mavis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mavo](<https://pldb.io/concepts/mavo.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mawk](<https://pldb.io/concepts/mawk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Maxima](<https://pldb.io/concepts/maxima.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MAXScript](<https://pldb.io/concepts/maxscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Maya Embedded Language](<https://pldb.io/concepts/maya.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MBASIC](<https://pldb.io/concepts/mbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [McKeeman Form](<https://pldb.io/concepts/mckeeman-form.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [McLeyvier Command Language](<https://pldb.io/concepts/mcleyvier-command-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MCOBOL](<https://pldb.io/concepts/mcobol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MDBS-QRS](<https://pldb.io/concepts/mdbs-qrs.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [MDL](<https://pldb.io/concepts/mdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MDL](<https://pldb.io/concepts/methodology-description-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mdq](<https://pldb.io/concepts/mdq.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [MeanscriptCLI](<https://pldb.io/concepts/meanscriptcli.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mech](<https://pldb.io/concepts/mech-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MEDIC](<https://pldb.io/concepts/medic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Meditech Interpretive Information System](<https://pldb.io/concepts/miis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MEDUSA](<https://pldb.io/concepts/medusa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Megalog](<https://pldb.io/concepts/megalog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MELD](<https://pldb.io/concepts/meld.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Melody](<https://pldb.io/concepts/melody.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MENDEL](<https://pldb.io/concepts/mendel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Menhir](<https://pldb.io/concepts/menhir.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mentat](<https://pldb.io/concepts/mentat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mercury Programming System](<https://pldb.io/concepts/mercury-programming-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [merd](<https://pldb.io/concepts/merd.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Meroon](<https://pldb.io/concepts/meroon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mesa](<https://pldb.io/concepts/mesa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mesh Spreadsheet](<https://pldb.io/concepts/mesh.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Meson](<https://pldb.io/concepts/meson.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Met-English](<https://pldb.io/concepts/met-english.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Meta II](<https://pldb.io/concepts/meta-ii.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Meta-Assembler](<https://pldb.io/concepts/meta-assembler.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [META/LISP](<https://pldb.io/concepts/meta-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [META/PLUS](<https://pldb.io/concepts/meta-plus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MetaComCo](<https://pldb.io/concepts/metacomco.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MetaH](<https://pldb.io/concepts/metah.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MetaL](<https://pldb.io/concepts/metal-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Metalang99](<https://pldb.io/concepts/metalang99.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Metamath](<https://pldb.io/concepts/metamath.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MetaML](<https://pldb.io/concepts/metaml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [METAPI](<https://pldb.io/concepts/metapi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [METAPOST](<https://pldb.io/concepts/metapost.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [METASIM](<https://pldb.io/concepts/metasim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [METATEM](<https://pldb.io/concepts/metatem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Metaweb Query Language](<https://pldb.io/concepts/metaweb-query-language.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [mgmt](<https://pldb.io/concepts/mgmt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [michelson](<https://pldb.io/concepts/michelson.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Michigan Algorithm Decoder](<https://pldb.io/concepts/mad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Micro-flowcharts](<https://pldb.io/concepts/micro-flowcharts.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [micro-mitten](<https://pldb.io/concepts/micro-mitten.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Micro-PROLOG](<https://pldb.io/concepts/micro-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MicroBlocks](<https://pldb.io/concepts/microblocks.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [MICRODARE](<https://pldb.io/concepts/microdare.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [microl](<https://pldb.io/concepts/microl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [microPLANNER](<https://pldb.io/concepts/microplanner.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MicroPython](<https://pldb.io/concepts/micropython.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Microsoft BASIC](<https://pldb.io/concepts/microsoft-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Microsoft Macro Assembler](<https://pldb.io/concepts/microsoft-macro-assembler.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Microsoft Small Basic](<https://pldb.io/concepts/microsoft-small-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [microTAL](<https://pldb.io/concepts/microtal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MiKe](<https://pldb.io/concepts/mike.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MIMIC](<https://pldb.io/concepts/mimic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mimium](<https://pldb.io/concepts/mimium.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mimix-stream-language](<https://pldb.io/concepts/mimix-stream-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [min](<https://pldb.io/concepts/min.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MINC](<https://pldb.io/concepts/minc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Minecraft](<https://pldb.io/concepts/minecraft.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [MINI OBJECT-ORIENTED LANGUAGE](<https://pldb.io/concepts/mool.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mini-ML](<https://pldb.io/concepts/mini-ml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MiniD](<https://pldb.io/concepts/minid.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [minikanren](<https://pldb.io/concepts/minikanren.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MINION](<https://pldb.io/concepts/minion.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MINIVITAL](<https://pldb.io/concepts/minivital.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MiniZinc](<https://pldb.io/concepts/minizinc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MINOPT](<https://pldb.io/concepts/minopt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mint](<https://pldb.io/concepts/mint.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mir](<https://pldb.io/concepts/mir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [MIRAGER](<https://pldb.io/concepts/mirager.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mirah](<https://pldb.io/concepts/mirah.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Miranda](<https://pldb.io/concepts/miranda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Miranim](<https://pldb.io/concepts/miranim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MIRC scripting language](<https://pldb.io/concepts/mirc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MIRFAC](<https://pldb.io/concepts/mirfac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mirth](<https://pldb.io/concepts/mirth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Misty](<https://pldb.io/concepts/misty.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MIT Algebraic Compiler](<https://pldb.io/concepts/mac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Miva](<https://pldb.io/concepts/miva.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mizar](<https://pldb.io/concepts/mizar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ML](<https://pldb.io/concepts/ml.html>) | pl | 39 | Analogy | Unknown | — | Agda, Idris |
| [MLAB](<https://pldb.io/concepts/mlab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mlatu](<https://pldb.io/concepts/mlatu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MLIR](<https://pldb.io/concepts/mlir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [MLISP2](<https://pldb.io/concepts/mlisp2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mLite](<https://pldb.io/concepts/mlite.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mlpolyr](<https://pldb.io/concepts/mlpolyr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MLscript](<https://pldb.io/concepts/mlscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mmix](<https://pldb.io/concepts/mmix.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [mmsearch](<https://pldb.io/concepts/mmsearch.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MOBL](<https://pldb.io/concepts/mobl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mobl](<https://pldb.io/concepts/mobl-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Moby](<https://pldb.io/concepts/moby-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mochi](<https://pldb.io/concepts/mochi.html>) | pl | 24 | Analogy | Unknown | — | Erlang |
| [Mocklisp](<https://pldb.io/concepts/mocklisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MODCAP](<https://pldb.io/concepts/modcap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Model 204](<https://pldb.io/concepts/model-204.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MODEL-K](<https://pldb.io/concepts/model-k.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Modified Integration Digital Analog Simulator](<https://pldb.io/concepts/midas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [modl](<https://pldb.io/concepts/modl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MODLISP](<https://pldb.io/concepts/modlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MODSIM III](<https://pldb.io/concepts/modsim-iii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Modula](<https://pldb.io/concepts/modula.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Modula-2+](<https://pldb.io/concepts/modula-2p.html>) | pl | 58 | Relative | Unknown | — | Modula-2 |
| [Modula-3\*](<https://pldb.io/concepts/modula-3-star.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Modula-P](<https://pldb.io/concepts/modula-p.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Modula/R](<https://pldb.io/concepts/modula-r.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Modular Prolog](<https://pldb.io/concepts/modular-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Module Management System](<https://pldb.io/concepts/module-management-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Moescript](<https://pldb.io/concepts/moescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Moirai](<https://pldb.io/concepts/moirai.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Molecular Query Language](<https://pldb.io/concepts/molecular-query-language.html>) | queryLanguage | 2 | Analogy | Unknown | — | Cypher Query Language, Datalog, SPARQL |
| [Molog](<https://pldb.io/concepts/molog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mond](<https://pldb.io/concepts/mond.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Monesa](<https://pldb.io/concepts/monesa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Monkey](<https://pldb.io/concepts/monkey.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MonkeyX](<https://pldb.io/concepts/monkeyx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [monte](<https://pldb.io/concepts/monte.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MOO](<https://pldb.io/concepts/moo.html>) | pl | 19 | Analogy | Unknown | — | Python, Ruby, Smalltalk |
| [MoonBit](<https://pldb.io/concepts/moonbit.html>) | pl | 35 | Baseline | 9–100 | structs, exceptions | Insufficient individual evidence |
| [Moonrock Basic Compiler](<https://pldb.io/concepts/moonrock-basic-compiler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MoonScript](<https://pldb.io/concepts/moonscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MOOSE](<https://pldb.io/concepts/moose.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [morfa](<https://pldb.io/concepts/morfa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Morfik](<https://pldb.io/concepts/morfik.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Morloc](<https://pldb.io/concepts/morloc.html>) | pl | 35 | Baseline | 10–100 | static typing, structs, generics or macros | Insufficient individual evidence |
| [Morphe](<https://pldb.io/concepts/morphe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MORPHISM](<https://pldb.io/concepts/morphism.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mortran](<https://pldb.io/concepts/mortran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Motif](<https://pldb.io/concepts/motif-software.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mountain](<https://pldb.io/concepts/mountain.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mouse](<https://pldb.io/concepts/mouse.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MOUSE4](<https://pldb.io/concepts/mouse4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Moxie](<https://pldb.io/concepts/moxie.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [moya](<https://pldb.io/concepts/moya.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MPGS](<https://pldb.io/concepts/mpgs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mpl](<https://pldb.io/concepts/mpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MPS](<https://pldb.io/concepts/mps.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MPSX](<https://pldb.io/concepts/mpsx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MQL5](<https://pldb.io/concepts/mql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MRDB](<https://pldb.io/concepts/mrdb.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MS2](<https://pldb.io/concepts/ms2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MSG.84](<https://pldb.io/concepts/msg-84.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MSL](<https://pldb.io/concepts/msl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MSX BASIC](<https://pldb.io/concepts/msx-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mu](<https://pldb.io/concepts/mu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MUDDL](<https://pldb.io/concepts/muddl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mudlle](<https://pldb.io/concepts/mudlle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [muFP](<https://pldb.io/concepts/mufp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mugo](<https://pldb.io/concepts/mugo.html>) | pl | 55 | Relative | Unknown | — | Go |
| [Mul-T](<https://pldb.io/concepts/mul-t.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Muldis](<https://pldb.io/concepts/muldis.html>) | queryLanguage | 35 | Analogy | Unknown | — | Pascal, Squirrel, COBOL |
| [Multi-user BASIC](<https://pldb.io/concepts/multi-user-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Multi-User Forth](<https://pldb.io/concepts/muf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Multics](<https://pldb.io/concepts/multics.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MultiDimensional eXpressions](<https://pldb.io/concepts/mdx-lang.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [Multigame](<https://pldb.io/concepts/multigame.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [muMath](<https://pldb.io/concepts/mumath.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MUMPS](<https://pldb.io/concepts/mumps.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MUMS](<https://pldb.io/concepts/mums.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mun-lang](<https://pldb.io/concepts/mun-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MUNIN](<https://pldb.io/concepts/munin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [muon](<https://pldb.io/concepts/muon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [muPad](<https://pldb.io/concepts/mupad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Mushroom](<https://pldb.io/concepts/mushroom.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MUSIC/SP](<https://pldb.io/concepts/music-sp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MusicXML](<https://pldb.io/concepts/musicxml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MuSimp](<https://pldb.io/concepts/musimp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MUSP](<https://pldb.io/concepts/musp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mustache](<https://pldb.io/concepts/mustache.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MUSYS](<https://pldb.io/concepts/musys.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MVEL](<https://pldb.io/concepts/mvel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MVL](<https://pldb.io/concepts/mvl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MyBB](<https://pldb.io/concepts/mybb.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mycroft](<https://pldb.io/concepts/mycroft.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Myghty](<https://pldb.io/concepts/myghty.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [myia](<https://pldb.io/concepts/myia.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [mypy](<https://pldb.io/concepts/mypy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [myrddin](<https://pldb.io/concepts/myrddin.html>) | pl | 68 | Analogy | Unknown | — | Hare |
| [mys](<https://pldb.io/concepts/mys.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [MySQL](<https://pldb.io/concepts/mysql.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [mythryl](<https://pldb.io/concepts/mythryl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [N](<https://pldb.io/concepts/n.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [N-Prolog](<https://pldb.io/concepts/n-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NAAb](<https://pldb.io/concepts/naab.html>) | pl | 35 | Baseline | 5–100 | exceptions | Insufficient individual evidence |
| [Nadesiko](<https://pldb.io/concepts/nadesiko.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nail](<https://pldb.io/concepts/nail.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NAKL](<https://pldb.io/concepts/nakl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Napier88](<https://pldb.io/concepts/napier88.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NAPSS](<https://pldb.io/concepts/napss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NARPL](<https://pldb.io/concepts/narpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nasal](<https://pldb.io/concepts/nasal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nassi-Shneiderman charts](<https://pldb.io/concepts/nassi-shneiderman-charts.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NATURAL](<https://pldb.io/concepts/natural.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Navigational User's Language](<https://pldb.io/concepts/nul-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NCAR Command Language](<https://pldb.io/concepts/ncl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NDL](<https://pldb.io/concepts/ndl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nearley](<https://pldb.io/concepts/nearley.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NEBULA](<https://pldb.io/concepts/nebula.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [nectar](<https://pldb.io/concepts/nectar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [neeilang](<https://pldb.io/concepts/neeilang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Neko](<https://pldb.io/concepts/neko.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NELIAC](<https://pldb.io/concepts/neliac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nelua](<https://pldb.io/concepts/nelua.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nemerle](<https://pldb.io/concepts/nemerle.html>) | pl | 58 | Analogy | 3–100 | generics or macros | Nim, F# |
| [nesC](<https://pldb.io/concepts/nesc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NESL](<https://pldb.io/concepts/nesl.html>) | pl | 60 | Analogy | Unknown | — | Fortran |
| [Ness](<https://pldb.io/concepts/ness.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NetBasic](<https://pldb.io/concepts/netbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Netform](<https://pldb.io/concepts/netform.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NetLinx](<https://pldb.io/concepts/netlinx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NetLogo](<https://pldb.io/concepts/netlogo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NetRexx](<https://pldb.io/concepts/netrexx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Netscript](<https://pldb.io/concepts/netscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Netwide Assembler](<https://pldb.io/concepts/nasm.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Network Control Language](<https://pldb.io/concepts/network-control-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NeuronC](<https://pldb.io/concepts/neuronc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Neut](<https://pldb.io/concepts/neut.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [neutron](<https://pldb.io/concepts/neutron.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [never](<https://pldb.io/concepts/never.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [New AWK](<https://pldb.io/concepts/nawk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [newclay](<https://pldb.io/concepts/newclay.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NewLisp](<https://pldb.io/concepts/newlisp.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [NEWP](<https://pldb.io/concepts/newp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Newspeak](<https://pldb.io/concepts/newspeak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Newsqueak](<https://pldb.io/concepts/newsqueak.html>) | pl | 53 | Analogy | Unknown | — | Occam |
| [Newton](<https://pldb.io/concepts/newton.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NewtonScript](<https://pldb.io/concepts/newtonscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nextflow](<https://pldb.io/concepts/nextflow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NFQL](<https://pldb.io/concepts/nfql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NGL](<https://pldb.io/concepts/ngl-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ngn/k](<https://pldb.io/concepts/ngnk.html>) | pl | 11 | Relative | Unknown | — | K |
| [NGS](<https://pldb.io/concepts/ngs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nial](<https://pldb.io/concepts/nial.html>) | pl | 26 | Analogy | Unknown | — | Fortran, APL, J |
| [nianiolang](<https://pldb.io/concepts/nianiolang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nice](<https://pldb.io/concepts/nice.html>) | pl | 28 | Analogy | Unknown | — | Agda, Tcl, Scala |
| [Nickle](<https://pldb.io/concepts/nickle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NIKL](<https://pldb.io/concepts/nikl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NIL](<https://pldb.io/concepts/nil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NilScript](<https://pldb.io/concepts/nilscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [nimrod](<https://pldb.io/concepts/nimrod.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nimskull](<https://pldb.io/concepts/nimskull.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ninja](<https://pldb.io/concepts/ninja.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [nirvana](<https://pldb.io/concepts/nirvana.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nit](<https://pldb.io/concepts/nit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NJCL](<https://pldb.io/concepts/njcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NLP++](<https://pldb.io/concepts/nlp-plus-plus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [nlpl](<https://pldb.io/concepts/nlpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [nML](<https://pldb.io/concepts/nml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NOAH](<https://pldb.io/concepts/noah.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NODAL](<https://pldb.io/concepts/nodal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Node.js](<https://pldb.io/concepts/nodejs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [noisecraft](<https://pldb.io/concepts/noisecraft.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nomad software](<https://pldb.io/concepts/nomad-software.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Noms GraphQL](<https://pldb.io/concepts/ngql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [none](<https://pldb.io/concepts/none.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Noodle](<https://pldb.io/concepts/noodle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NOP-2](<https://pldb.io/concepts/nop-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nord Programming Language](<https://pldb.io/concepts/nord.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NorthStar BASIC](<https://pldb.io/concepts/northstar-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nosica](<https://pldb.io/concepts/nosica.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Not eXactly C](<https://pldb.io/concepts/nxc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Not Quite C](<https://pldb.io/concepts/nqc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [noulith](<https://pldb.io/concepts/noulith.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NOVA](<https://pldb.io/concepts/nova.html>) | pl | 35 | Baseline | 4–100 | static typing | Insufficient individual evidence |
| [np](<https://pldb.io/concepts/np.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NPL](<https://pldb.io/concepts/npl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NPL](<https://pldb.io/concepts/npl-lang.html>) | pl | 35 | Analogy | Unknown | — | Agda |
| [NS Basic](<https://pldb.io/concepts/ns-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NSIS](<https://pldb.io/concepts/nsis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NSL](<https://pldb.io/concepts/nsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nu](<https://pldb.io/concepts/nu.html>) | pl | 29 | Analogy | Unknown | — | Common Lisp, Emacs Lisp, LFE |
| [NU-Prolog](<https://pldb.io/concepts/nu-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NUA-Prolog](<https://pldb.io/concepts/nua-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [nulan](<https://pldb.io/concepts/nulan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Numerica](<https://pldb.io/concepts/numerica.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nuprl](<https://pldb.io/concepts/nuprl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nushell](<https://pldb.io/concepts/nushell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NUT](<https://pldb.io/concepts/nut.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nuua](<https://pldb.io/concepts/nuua.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NWScript](<https://pldb.io/concepts/nwscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [NXT-G](<https://pldb.io/concepts/nxt-g.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [nydp](<https://pldb.io/concepts/nydp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [nylo](<https://pldb.io/concepts/nylo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nymph](<https://pldb.io/concepts/nymph.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Nyquist](<https://pldb.io/concepts/nyquist.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [O](<https://pldb.io/concepts/o.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [O'Haskell](<https://pldb.io/concepts/ohaskell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [O++](<https://pldb.io/concepts/opp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [O-Matrix](<https://pldb.io/concepts/o-matrix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [o2](<https://pldb.io/concepts/o2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [o42a](<https://pldb.io/concepts/o42a.html>) | pl | 59 | Analogy | Unknown | — | F#, Ada, C# |
| [o:XML](<https://pldb.io/concepts/o-xml.html>) | pl | 19 | Analogy | Unknown | — | Python, Ruby, Smalltalk |
| [Oak](<https://pldb.io/concepts/oak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Oaklisp](<https://pldb.io/concepts/oaklisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OASIS](<https://pldb.io/concepts/oasis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Oberon-2](<https://pldb.io/concepts/oberon-2.html>) | pl | 45 | Relative | Unknown | — | Oberon |
| [OBJ](<https://pldb.io/concepts/obj.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OBJ2](<https://pldb.io/concepts/obj2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Object Definition Language](<https://pldb.io/concepts/object-definition-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Object Oberon](<https://pldb.io/concepts/object-oberon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Object Rexx](<https://pldb.io/concepts/object-rexx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Object-oriented Structured Query Language](<https://pldb.io/concepts/osql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Object-Z](<https://pldb.io/concepts/object-z.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Objectcharts](<https://pldb.io/concepts/objectcharts.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Objective C++](<https://pldb.io/concepts/objective-cpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Objective-J](<https://pldb.io/concepts/objective-j.html>) | pl | 21 | Relative | Unknown | — | JavaScript |
| [objective-modula-2](<https://pldb.io/concepts/objective-modula-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Objective-S](<https://pldb.io/concepts/objective-s.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ObjectLOGO](<https://pldb.io/concepts/objectlogo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ObjectPAL](<https://pldb.io/concepts/objectpal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ObjectScript](<https://pldb.io/concepts/objectscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ObjectWorld](<https://pldb.io/concepts/objectworld.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ObjVlisp](<https://pldb.io/concepts/objvlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ObjVProlog](<https://pldb.io/concepts/objvprolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Obliq](<https://pldb.io/concepts/obliq.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OBSCURE](<https://pldb.io/concepts/obscure.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Observable](<https://pldb.io/concepts/observable-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Obsidian](<https://pldb.io/concepts/obsidian-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Occam 2](<https://pldb.io/concepts/occam-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Occam π](<https://pldb.io/concepts/occam-pi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OCL](<https://pldb.io/concepts/ocl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Octopus](<https://pldb.io/concepts/octopus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Octune](<https://pldb.io/concepts/octune.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [oden](<https://pldb.io/concepts/oden.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ODRL](<https://pldb.io/concepts/odrl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OFL](<https://pldb.io/concepts/ofl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [oforth](<https://pldb.io/concepts/oforth.html>) | pl | 27 | Analogy | Unknown | — | Forth, PostScript |
| [OGNL](<https://pldb.io/concepts/ognl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ohayo](<https://pldb.io/concepts/ohayo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ohm](<https://pldb.io/concepts/ohm.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [oil](<https://pldb.io/concepts/oil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [oK](<https://pldb.io/concepts/earnest-ok.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [OK](<https://pldb.io/concepts/ok.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OLDAS](<https://pldb.io/concepts/oldas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OLGA](<https://pldb.io/concepts/olga.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OLI](<https://pldb.io/concepts/oli.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OLIVER](<https://pldb.io/concepts/oliver.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [olog](<https://pldb.io/concepts/olog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Om](<https://pldb.io/concepts/om.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OMAR](<https://pldb.io/concepts/omar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [omega](<https://pldb.io/concepts/omega.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Omega](<https://pldb.io/concepts/pbt-omega.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OMeta](<https://pldb.io/concepts/ometa.html>) | grammarLanguage | 43 | Analogy | Unknown | — | Scala |
| [Omikron BASIC](<https://pldb.io/concepts/omikron-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OMNIMARK](<https://pldb.io/concepts/omnimark.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Omnis Studio](<https://pldb.io/concepts/omnis-studio.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OMNITAB](<https://pldb.io/concepts/omnitab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OMNITAB 80](<https://pldb.io/concepts/omnitab-80.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OMNITAB II](<https://pldb.io/concepts/omnitab-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [One-man-language](<https://pldb.io/concepts/one-man-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [oniguruma](<https://pldb.io/concepts/oniguruma.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Onyx](<https://pldb.io/concepts/onyx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ooc](<https://pldb.io/concepts/ooc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OOLP](<https://pldb.io/concepts/oolp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OOPAL](<https://pldb.io/concepts/oopal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OOPS](<https://pldb.io/concepts/oops.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OOPS+](<https://pldb.io/concepts/oopsp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Opa](<https://pldb.io/concepts/opa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Opal](<https://pldb.io/concepts/opal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Open Shading Language](<https://pldb.io/concepts/open-shading-language.html>) | shadingLanguage | 33 | Analogy | Unknown | — | GLSL, HLSL, WebGPU Shading Language |
| [OpenAda](<https://pldb.io/concepts/openada.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OpenComal](<https://pldb.io/concepts/opencomal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OpenEdge ABL](<https://pldb.io/concepts/openedge-advanced-business-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OpenLisp](<https://pldb.io/concepts/openlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OpenMusic](<https://pldb.io/concepts/openmusic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OpenROAD](<https://pldb.io/concepts/openroad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OpenSCAD](<https://pldb.io/concepts/openscad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OpenSpice](<https://pldb.io/concepts/openspice.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OpenVera](<https://pldb.io/concepts/openvera.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Operational Control Language](<https://pldb.io/concepts/operational-control-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [operon](<https://pldb.io/concepts/operon.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [OPL](<https://pldb.io/concepts/opl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OPL](<https://pldb.io/concepts/opl-langage-informatique.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OPS](<https://pldb.io/concepts/ops.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OPS-3](<https://pldb.io/concepts/ops-3.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OPS5](<https://pldb.io/concepts/ops5.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Optimization Programming Language](<https://pldb.io/concepts/optimization-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Optimized Systems Software](<https://pldb.io/concepts/optimized-systems-software.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OptimJ](<https://pldb.io/concepts/optimj.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OQL](<https://pldb.io/concepts/object-query-language.html>) | queryLanguage | 1 | Analogy | Unknown | — | Cypher Query Language, SPARQL, GraphQL |
| [Oracle Java](<https://pldb.io/concepts/oracle-java.html>) | pl | 36 | Relative | Unknown | — | Java |
| [orange](<https://pldb.io/concepts/orange.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Orc](<https://pldb.io/concepts/orc-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [orca](<https://pldb.io/concepts/orca.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [orca-lang](<https://pldb.io/concepts/orca-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [order](<https://pldb.io/concepts/order.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OREGANO](<https://pldb.io/concepts/oregano.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Orient84/K](<https://pldb.io/concepts/orient84-k.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Orlog](<https://pldb.io/concepts/orlog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OSIRIS](<https://pldb.io/concepts/osiris.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OSL/2](<https://pldb.io/concepts/osl-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ottawa Euclid](<https://pldb.io/concepts/ottawa-euclid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Otter](<https://pldb.io/concepts/otter.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OWBasic](<https://pldb.io/concepts/owbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [owen-lang](<https://pldb.io/concepts/owen-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [OX](<https://pldb.io/concepts/ox.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Oxide](<https://pldb.io/concepts/oxide.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Oxygene](<https://pldb.io/concepts/oxygene.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Oxyl](<https://pldb.io/concepts/oxyl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Oz](<https://pldb.io/concepts/oz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [P](<https://pldb.io/concepts/p.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [P\*](<https://pldb.io/concepts/p-star.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [P-Prolog](<https://pldb.io/concepts/p-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [P-TAC](<https://pldb.io/concepts/p-tac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [P/CL](<https://pldb.io/concepts/p-cl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [P3L](<https://pldb.io/concepts/p3l.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [P4](<https://pldb.io/concepts/p4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [p4p](<https://pldb.io/concepts/p4p.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PACOL](<https://pldb.io/concepts/pacol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pact](<https://pldb.io/concepts/pact.html>) | contractLanguage | 48 | Analogy | Unknown | — | Solidity |
| [PACT I](<https://pldb.io/concepts/pact-i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PACT IA](<https://pldb.io/concepts/pact-ia.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PACTOLUS](<https://pldb.io/concepts/pactolus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PADL-1](<https://pldb.io/concepts/padl-1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PaiLisp](<https://pldb.io/concepts/pailisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PAISley](<https://pldb.io/concepts/paisley.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PALASM](<https://pldb.io/concepts/palasm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Palingol](<https://pldb.io/concepts/palingol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PAMELA](<https://pldb.io/concepts/pamela.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pan](<https://pldb.io/concepts/pan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PANCODE](<https://pldb.io/concepts/pancode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pandora](<https://pldb.io/concepts/pandora.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PANON-1](<https://pldb.io/concepts/panon-1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PANON-1B](<https://pldb.io/concepts/panon-1b.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [panther-lang](<https://pldb.io/concepts/panther-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Papyrus](<https://pldb.io/concepts/papyrus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [par](<https://pldb.io/concepts/par.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Paragon](<https://pldb.io/concepts/paragon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parallel ELLPACK](<https://pldb.io/concepts/parallel-ellpack.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parallel Pascal](<https://pldb.io/concepts/parallel-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ParaLog_e](<https://pldb.io/concepts/paralog-e.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [parboiled](<https://pldb.io/concepts/parboiled.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [parboiled2](<https://pldb.io/concepts/parboiled2.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parenscript](<https://pldb.io/concepts/parenscript.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [PARI/GP](<https://pldb.io/concepts/pari-gp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parlog](<https://pldb.io/concepts/parlog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ParMod](<https://pldb.io/concepts/parmod.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parrot Assembly](<https://pldb.io/concepts/parrot-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Parrot BASIC](<https://pldb.io/concepts/parrot-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parse Tree Notation](<https://pldb.io/concepts/parse-tree-notation.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parsec](<https://pldb.io/concepts/parsec.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parser 3](<https://pldb.io/concepts/parser.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Parsers](<https://pldb.io/concepts/parsers.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Partial Differential Equation Language](<https://pldb.io/concepts/pdel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [partiql](<https://pldb.io/concepts/partiql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Pascal Plus](<https://pldb.io/concepts/pascal-plus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pascal Script](<https://pldb.io/concepts/pascal-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pascal-FC](<https://pldb.io/concepts/pascal-fc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PASCAL-I](<https://pldb.io/concepts/pascal-i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pascal-S](<https://pldb.io/concepts/pascal-s.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pascal-SC](<https://pldb.io/concepts/pascal-sc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pascal-XSC](<https://pldb.io/concepts/pascal-xsc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PASCAL/MT+](<https://pldb.io/concepts/pascal-mtp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PascalABC.NET](<https://pldb.io/concepts/pascal-abc.net.html>) | pl | 55 | Analogy | Unknown | — | Go |
| [PASION](<https://pldb.io/concepts/pasion.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PASRO](<https://pldb.io/concepts/pasro.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [passambler](<https://pldb.io/concepts/passambler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Passerine](<https://pldb.io/concepts/passerine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Past Forever](<https://pldb.io/concepts/past-forever.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pasukon](<https://pldb.io/concepts/pasukon.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Patchwork](<https://pldb.io/concepts/patchwork.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Path Pascal](<https://pldb.io/concepts/path-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Patient-Oriented Prescription Programming Language](<https://pldb.io/concepts/pop-pl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PAWN](<https://pldb.io/concepts/pawn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pawn](<https://pldb.io/concepts/pawn-scripting-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [paxScript](<https://pldb.io/concepts/paxscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PBASIC](<https://pldb.io/concepts/pbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pC++](<https://pldb.io/concepts/pcpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PCLOS](<https://pldb.io/concepts/pclos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PCN](<https://pldb.io/concepts/pcn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PCOL](<https://pldb.io/concepts/pcol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PCrap](<https://pldb.io/concepts/pcrap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PCRE](<https://pldb.io/concepts/pcre.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [PDL](<https://pldb.io/concepts/pdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PDL/Ada](<https://pldb.io/concepts/pdl-ada.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PEARL](<https://pldb.io/concepts/pearl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PearScript](<https://pldb.io/concepts/pearscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pebble](<https://pldb.io/concepts/pebble.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PEG](<https://pldb.io/concepts/peg.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PEG.js](<https://pldb.io/concepts/pegjs.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pegasus](<https://pldb.io/concepts/pegasus.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pegasus AUTOCODE](<https://pldb.io/concepts/pegasus-autocode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PEI](<https://pldb.io/concepts/pei.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [penguor](<https://pldb.io/concepts/penguor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PeopleCode](<https://pldb.io/concepts/peoplecode.html>) | pl | 37 | Analogy | Unknown | — | Crystal, GraphQL |
| [PEP](<https://pldb.io/concepts/pep.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pep8](<https://pldb.io/concepts/pep8.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Perfectscript](<https://pldb.io/concepts/perfectscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Peridot](<https://pldb.io/concepts/peridot.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Perl Data Language](<https://pldb.io/concepts/perl-data-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pest](<https://pldb.io/concepts/pest.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Petr](<https://pldb.io/concepts/petr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PFORT](<https://pldb.io/concepts/pfort.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pfortran](<https://pldb.io/concepts/pfortran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PGen](<https://pldb.io/concepts/pgen.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pGOLOG](<https://pldb.io/concepts/pgolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pgql](<https://pldb.io/concepts/pgql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pharen](<https://pldb.io/concepts/pharen.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pharo](<https://pldb.io/concepts/pharo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Phel](<https://pldb.io/concepts/phel.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [PHOCUS](<https://pldb.io/concepts/phocus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Phoenix Object Basic](<https://pldb.io/concepts/phoenix-object-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [phorth](<https://pldb.io/concepts/phorth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PHYSICTRAN](<https://pldb.io/concepts/physictran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pi Calculus](<https://pldb.io/concepts/pi-calculus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PIC microcontroller](<https://pldb.io/concepts/pic-microcontroller.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PICASSO](<https://pldb.io/concepts/picasso.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Picat](<https://pldb.io/concepts/picat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [piccola](<https://pldb.io/concepts/piccola.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PickCode](<https://pldb.io/concepts/pickcode.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [PICO](<https://pldb.io/concepts/pico.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PicoLisp](<https://pldb.io/concepts/picolisp.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [PICT](<https://pldb.io/concepts/pict.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PICTOL](<https://pldb.io/concepts/pictol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PICTUREBALM](<https://pldb.io/concepts/picturebalm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PIE](<https://pldb.io/concepts/pie.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pie-lang](<https://pldb.io/concepts/pie-lang.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [Pig Latin](<https://pldb.io/concepts/pig.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Pike](<https://pldb.io/concepts/pike.html>) | pl | 44 | Analogy | 3–100 | generics or macros | Ruby, Nim, Modula-3 |
| [pikelet](<https://pldb.io/concepts/pikelet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PIKT](<https://pldb.io/concepts/pikt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PiLib](<https://pldb.io/concepts/pilib.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PILOT](<https://pldb.io/concepts/pilot.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PIN](<https://pldb.io/concepts/pin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pinto](<https://pldb.io/concepts/pinto.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pipefish](<https://pldb.io/concepts/pipefish.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pipelines](<https://pldb.io/concepts/pipelines.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PIR](<https://pldb.io/concepts/parrot-internal-representation.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pisc](<https://pldb.io/concepts/pisc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PIT](<https://pldb.io/concepts/pit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PIXIN](<https://pldb.io/concepts/pixin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pizza](<https://pldb.io/concepts/pizza.html>) | pl | 36 | Relative | Unknown | — | Java |
| [Pkl](<https://pldb.io/concepts/pkl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL-11](<https://pldb.io/concepts/pl-11.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL-X](<https://pldb.io/concepts/pl-x.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/0](<https://pldb.io/concepts/pl-0.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/C](<https://pldb.io/concepts/pl-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/EXUS](<https://pldb.io/concepts/pl-exus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/I](<https://pldb.io/concepts/pl-i-subset-g.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/I-FORMAC](<https://pldb.io/concepts/pl-i-formac.html>) | pl | 54 | Relative | Unknown | — | PL/I |
| [PL/LL](<https://pldb.io/concepts/pl-ll.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/M](<https://pldb.io/concepts/pl-m.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/P](<https://pldb.io/concepts/pl-p.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/pgSQL](<https://pldb.io/concepts/plpgsql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/S](<https://pldb.io/concepts/pl-s.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/S-II](<https://pldb.io/concepts/pl-s-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL/SQL](<https://pldb.io/concepts/pl-sql.html>) | pl | 4 | Analogy | Unknown | — | SQL |
| [PL360](<https://pldb.io/concepts/pl360.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PL4](<https://pldb.io/concepts/pl4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLACA](<https://pldb.io/concepts/placa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Plaid](<https://pldb.io/concepts/plaid-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLAIN](<https://pldb.io/concepts/plain.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Plain English](<https://pldb.io/concepts/plain-english.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [plam](<https://pldb.io/concepts/plam.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLAN2D](<https://pldb.io/concepts/plan2d.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [plang](<https://pldb.io/concepts/plang.html>) | pl | 35 | Baseline | 3–100 | functions and assignment | Insufficient individual evidence |
| [PLANIT](<https://pldb.io/concepts/planit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Plankalkul](<https://pldb.io/concepts/plankalkul.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLANNER](<https://pldb.io/concepts/planner.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLANNER-73](<https://pldb.io/concepts/planner-73.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Plasma](<https://pldb.io/concepts/plasma.html>) | pl | 53 | Analogy | Unknown | — | Occam |
| [Playground](<https://pldb.io/concepts/playground.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLEASE](<https://pldb.io/concepts/please.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Please Build](<https://pldb.io/concepts/please-build.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLEX](<https://pldb.io/concepts/plex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLEXIL](<https://pldb.io/concepts/plexil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pliant](<https://pldb.io/concepts/pliant.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Plot](<https://pldb.io/concepts/plot.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Plot](<https://pldb.io/concepts/plot-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pluk](<https://pldb.io/concepts/pluk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [plumb](<https://pldb.io/concepts/plumb.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Plumlang](<https://pldb.io/concepts/plumlang.html>) | pl | 45 | Analogy | 9–100 | static typing, exceptions | Haskell, Go |
| [Plus](<https://pldb.io/concepts/plus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Plush](<https://pldb.io/concepts/plush.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PLZ](<https://pldb.io/concepts/plz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PM2](<https://pldb.io/concepts/pm2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pnuts](<https://pldb.io/concepts/pnuts.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PO](<https://pldb.io/concepts/po.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pocket Smalltalk](<https://pldb.io/concepts/pocket-smalltalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [POGOL](<https://pldb.io/concepts/pogol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PogoScript](<https://pldb.io/concepts/pogoscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pointless](<https://pldb.io/concepts/pointless.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [POLAC](<https://pldb.io/concepts/polac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [polly](<https://pldb.io/concepts/polly.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Polylith](<https://pldb.io/concepts/polylith.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Polymorphic Programming Language](<https://pldb.io/concepts/polymorphic-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PolyP](<https://pldb.io/concepts/polyp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PolyTOIL](<https://pldb.io/concepts/polytoil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pomsky](<https://pldb.io/concepts/pomsky.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pop-11](<https://pldb.io/concepts/pop-11.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [POP-2](<https://pldb.io/concepts/pop-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PopAsm](<https://pldb.io/concepts/popasm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [POPLOG](<https://pldb.io/concepts/poplog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [popr](<https://pldb.io/concepts/popr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [POPSY](<https://pldb.io/concepts/popsy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PORT-ALG](<https://pldb.io/concepts/port-alg.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Portable Standard Lisp](<https://pldb.io/concepts/portable-standard-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Portal langage](<https://pldb.io/concepts/portal-langage.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [POSE](<https://pldb.io/concepts/pose.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Post production](<https://pldb.io/concepts/post-canonical-system.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Post-X](<https://pldb.io/concepts/post-x.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PostgreSQL](<https://pldb.io/concepts/postgresql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [potential](<https://pldb.io/concepts/potential.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Potion](<https://pldb.io/concepts/potion.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [POV-Ray SDL](<https://pldb.io/concepts/pov-ray-sdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PowerBASIC](<https://pldb.io/concepts/powerbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PowerBuilder](<https://pldb.io/concepts/powerbuilder.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PowerHouse](<https://pldb.io/concepts/powerhouse-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PowerLanguage](<https://pldb.io/concepts/powerlanguage.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PowerQuery M](<https://pldb.io/concepts/power-query-m.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Praat Script](<https://pldb.io/concepts/praat-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PRAXIS](<https://pldb.io/concepts/praxis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [praxis-lang](<https://pldb.io/concepts/praxis-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pre-Scheme](<https://pldb.io/concepts/prescheme.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Preferred Executable Format](<https://pldb.io/concepts/preferred-executable-format.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [preforth](<https://pldb.io/concepts/preforth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PRESTO](<https://pldb.io/concepts/presto.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Principle of sufficient reason](<https://pldb.io/concepts/principle-of-sufficient-reason.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PRISM](<https://pldb.io/concepts/prism.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PRIZ](<https://pldb.io/concepts/priz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pro\*C](<https://pldb.io/concepts/pro-star-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ProbeVue](<https://pldb.io/concepts/probevue.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROC procedure language](<https://pldb.io/concepts/proc-procedure-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Procfile](<https://pldb.io/concepts/procfile.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROCOL](<https://pldb.io/concepts/procol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [prodel](<https://pldb.io/concepts/prodel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ProFIT](<https://pldb.io/concepts/profit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Progol](<https://pldb.io/concepts/progol.html>) | pl | 9 | Relative | Unknown | — | Prolog |
| [Programming Language for Business](<https://pldb.io/concepts/plb.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Programming Language for the University of Maryland](<https://pldb.io/concepts/plum.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Prograph](<https://pldb.io/concepts/prograph.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROGRES](<https://pldb.io/concepts/progres.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [progsbase](<https://pldb.io/concepts/progsbase.html>) | pl | 35 | Baseline | 18–100 | static typing, structs, manual memory, messages or threads, functions and assignment | Insufficient individual evidence |
| [PROIV](<https://pldb.io/concepts/proiv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Project MAC’s SYmbolic MAnipulator](<https://pldb.io/concepts/macsyma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Project Mentat](<https://pldb.io/concepts/project-mentat.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Prolog III](<https://pldb.io/concepts/prolog-iii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Prolog++](<https://pldb.io/concepts/prologpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Prolog-D-Linda](<https://pldb.io/concepts/prolog-d-linda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Prolog-ELF](<https://pldb.io/concepts/prolog-elf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Prolog-Linda](<https://pldb.io/concepts/prolog-linda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Prolog/KR](<https://pldb.io/concepts/prolog-kr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROMAL](<https://pldb.io/concepts/promal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Promela](<https://pldb.io/concepts/promela.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROMETHEUS](<https://pldb.io/concepts/prometheus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [prompter](<https://pldb.io/concepts/prompter.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PromQL](<https://pldb.io/concepts/promql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Property Specification Language](<https://pldb.io/concepts/property-specification-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROPHET](<https://pldb.io/concepts/prophet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROPLAN](<https://pldb.io/concepts/proplan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ProSet](<https://pldb.io/concepts/proset.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROSPER](<https://pldb.io/concepts/prosper.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Protel](<https://pldb.io/concepts/protel.html>) | pl | 56 | Analogy | Unknown | — | Crystal |
| [Proteus](<https://pldb.io/concepts/proteus-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [protium](<https://pldb.io/concepts/protium.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [proto-GNOSIS](<https://pldb.io/concepts/proto-gnosis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROTOS-L](<https://pldb.io/concepts/protos-l.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Protosynthex](<https://pldb.io/concepts/protosynthex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ProVerif](<https://pldb.io/concepts/proverif-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ProvideX](<https://pldb.io/concepts/providex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PROW](<https://pldb.io/concepts/prow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Proxy](<https://pldb.io/concepts/proxy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PRQL](<https://pldb.io/concepts/prql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [PS-algol](<https://pldb.io/concepts/ps-algol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [pSather](<https://pldb.io/concepts/psather.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PSeInt](<https://pldb.io/concepts/pseint.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PSG](<https://pldb.io/concepts/psg.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PSI](<https://pldb.io/concepts/psi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PSL](<https://pldb.io/concepts/psl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PSVG](<https://pldb.io/concepts/psvg.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [psyche](<https://pldb.io/concepts/psyche.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PSYCO](<https://pldb.io/concepts/psyco.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PT](<https://pldb.io/concepts/pt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PTX](<https://pldb.io/concepts/ptx.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [PUFFT](<https://pldb.io/concepts/pufft.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pug](<https://pldb.io/concepts/pug.html>) | template | 35 | Baseline | 3–100 | functions and assignment | Insufficient individual evidence |
| [PUMPKIN](<https://pldb.io/concepts/pumpkin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Puppet](<https://pldb.io/concepts/puppet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pure](<https://pldb.io/concepts/pure.html>) | pl | 22 | Analogy | Unknown | — | Scheme, Erlang |
| [Pure Data](<https://pldb.io/concepts/puredata.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PureBasic](<https://pldb.io/concepts/purebasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Push](<https://pldb.io/concepts/push.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PV-Wave](<https://pldb.io/concepts/pv-wave.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [PVS](<https://pldb.io/concepts/pvs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Py](<https://pldb.io/concepts/py.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pycket](<https://pldb.io/concepts/pycket.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pygmalion](<https://pldb.io/concepts/pygmalion.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [pyret](<https://pldb.io/concepts/pyret.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pyret](<https://pldb.io/concepts/pyret-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pyrex](<https://pldb.io/concepts/pyrex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Python for S60](<https://pldb.io/concepts/python-for-s60.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Python Format Specification](<https://pldb.io/concepts/python-format-spec.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Pλ⍵NK](<https://pldb.io/concepts/plunk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [P′′](<https://pldb.io/concepts/pqq.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Q](<https://pldb.io/concepts/q-equational-programming-language.html>) | pl | 22 | Analogy | Unknown | — | Scheme, Erlang |
| [Q#](<https://pldb.io/concepts/q-sharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Q-GERT](<https://pldb.io/concepts/q-gert.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QA4](<https://pldb.io/concepts/qa4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Qalb](<https://pldb.io/concepts/qalb.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QAS](<https://pldb.io/concepts/qas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QB64](<https://pldb.io/concepts/qb64.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QBasic](<https://pldb.io/concepts/qbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [qbe](<https://pldb.io/concepts/qbe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QCL](<https://pldb.io/concepts/qcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [qed-lang](<https://pldb.io/concepts/qed-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QLISP](<https://pldb.io/concepts/qlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QMake](<https://pldb.io/concepts/qmake.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QML](<https://pldb.io/concepts/qml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Qore](<https://pldb.io/concepts/qore.html>) | pl | 45 | Analogy | Unknown | — | Haskell, Go |
| [QtScript](<https://pldb.io/concepts/qtscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QUADRIL](<https://pldb.io/concepts/quadril.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [quaint-lang](<https://pldb.io/concepts/quaint-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Quake](<https://pldb.io/concepts/quake.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QuakeC](<https://pldb.io/concepts/quakec.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Qualcomm Hexagon](<https://pldb.io/concepts/hexagon.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Quanta](<https://pldb.io/concepts/quanta.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Quanta](<https://pldb.io/concepts/quanta-quantova.html>) | contractLanguage | 53 | Analogy | Unknown | — | Solidity, Move |
| [QUEL](<https://pldb.io/concepts/quel.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [Query by Example](<https://pldb.io/concepts/query-by-example.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Queue](<https://pldb.io/concepts/queue.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Quick Macros](<https://pldb.io/concepts/quick-macros.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QuickBASIC](<https://pldb.io/concepts/quickbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QUIKSCRIPT](<https://pldb.io/concepts/quikscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QUIKTRAN](<https://pldb.io/concepts/quiktran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QUILT](<https://pldb.io/concepts/quilt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Quint](<https://pldb.io/concepts/quint.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Qunity](<https://pldb.io/concepts/qunity.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [quorum](<https://pldb.io/concepts/quorum.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [QUTE](<https://pldb.io/concepts/qute.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Quty](<https://pldb.io/concepts/quty.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [R++](<https://pldb.io/concepts/rpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [r3](<https://pldb.io/concepts/r3.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [r4](<https://pldb.io/concepts/r4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ra](<https://pldb.io/concepts/ra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RACK](<https://pldb.io/concepts/rack.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Radish](<https://pldb.io/concepts/radish.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ragel](<https://pldb.io/concepts/ragel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rainbow](<https://pldb.io/concepts/rainbow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RAISE Specification Language](<https://pldb.io/concepts/rsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rakudo](<https://pldb.io/concepts/rakudo.html>) | pl | 28 | Relative | Unknown | — | Raku |
| [ralph](<https://pldb.io/concepts/ralph.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RamdaScript](<https://pldb.io/concepts/ramdascript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ramen](<https://pldb.io/concepts/ramen.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ramis software](<https://pldb.io/concepts/ramis-software.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RAND-ABEL](<https://pldb.io/concepts/rand-abel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rant](<https://pldb.io/concepts/rant.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RAPID](<https://pldb.io/concepts/rapid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rapid Development and Maintenance Language](<https://pldb.io/concepts/rdml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RapidBatch](<https://pldb.io/concepts/rapidbatch.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rapidgen-rpl](<https://pldb.io/concepts/rapidgen-rpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RapidQ](<https://pldb.io/concepts/rapidq.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RAPIDWRITE](<https://pldb.io/concepts/rapidwrite.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rapira](<https://pldb.io/concepts/rapira.html>) | pl | 21 | Analogy | Unknown | — | Python, Ruby |
| [raptor](<https://pldb.io/concepts/raptor.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [raptorjit](<https://pldb.io/concepts/raptorjit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rascal](<https://pldb.io/concepts/rascal.html>) | grammarLanguage | 20 | Analogy | Unknown | — | Red, Tcl |
| [RascalMPL](<https://pldb.io/concepts/rascalmpl.html>) | pl | 20 | Analogy | Unknown | — | Red, Tcl |
| [rason](<https://pldb.io/concepts/rason.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RASP](<https://pldb.io/concepts/rasp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ratfiv](<https://pldb.io/concepts/ratfiv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RATFOR](<https://pldb.io/concepts/ratfor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RATSNO](<https://pldb.io/concepts/ratsno.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ravenscar profile](<https://pldb.io/concepts/ravenscar-profile.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Razor](<https://pldb.io/concepts/razor.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rbasic](<https://pldb.io/concepts/rbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rbscript](<https://pldb.io/concepts/rbscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rc](<https://pldb.io/concepts/rc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RC++](<https://pldb.io/concepts/rcpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RDF Schema](<https://pldb.io/concepts/rdf-schema.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Reach](<https://pldb.io/concepts/reach.html>) | contractLanguage | 48 | Analogy | Unknown | — | Solidity |
| [Reactive Plan Language](<https://pldb.io/concepts/rpl-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [readable-lisp](<https://pldb.io/concepts/readable-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Real-time Cmix](<https://pldb.io/concepts/real-time-cmix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Real-Time Concurrent C](<https://pldb.io/concepts/real-time-concurrent-c.html>) | pl | 66 | Relative | Unknown | — | C++ |
| [Real-Time Euclid](<https://pldb.io/concepts/real-time-euclid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Real-Time Mentat](<https://pldb.io/concepts/real-time-mentat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [REALBasic (now Xojo)](<https://pldb.io/concepts/realbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rebeca Modeling Language](<https://pldb.io/concepts/rebeca-modeling-language.html>) | pl | 41 | Analogy | Unknown | — | Objective-C, Smalltalk |
| [Rebus](<https://pldb.io/concepts/rebus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [REC/SM](<https://pldb.io/concepts/rec-sm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RECOL](<https://pldb.io/concepts/recol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Red](<https://pldb.io/concepts/red-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Redcode](<https://pldb.io/concepts/redcode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [redprl](<https://pldb.io/concepts/redprl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [redscript](<https://pldb.io/concepts/redscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [REDUCE](<https://pldb.io/concepts/reduce.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [REF-ARF](<https://pldb.io/concepts/ref-arf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Refal](<https://pldb.io/concepts/refal.html>) | pl | 35 | Analogy | Unknown | — | Agda |
| [Refined C](<https://pldb.io/concepts/refined-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RefLisp](<https://pldb.io/concepts/reflisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [reforth](<https://pldb.io/concepts/reforth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [REGENT](<https://pldb.io/concepts/regent.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Regina](<https://pldb.io/concepts/regina.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Regular Expressions](<https://pldb.io/concepts/regex.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [REGULUS](<https://pldb.io/concepts/regulus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Reia](<https://pldb.io/concepts/reia.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [REL](<https://pldb.io/concepts/rel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [REL English](<https://pldb.io/concepts/rel-english.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rel-lang](<https://pldb.io/concepts/rel-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Relational Data File](<https://pldb.io/concepts/relational-data-file.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Relational Model](<https://pldb.io/concepts/relational-model.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [Relationlog](<https://pldb.io/concepts/relationlog.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [relax](<https://pldb.io/concepts/relax.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RELAX NG](<https://pldb.io/concepts/relaxng.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RELFUN](<https://pldb.io/concepts/relfun.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Relix](<https://pldb.io/concepts/relix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [remix](<https://pldb.io/concepts/remix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ren'Py](<https://pldb.io/concepts/renpy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ren-C](<https://pldb.io/concepts/ren-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RenderMan Shading Language](<https://pldb.io/concepts/renderman-shading-language.html>) | shadingLanguage | 33 | Analogy | Unknown | — | GLSL, HLSL, WebGPU Shading Language |
| [RenderScript](<https://pldb.io/concepts/renderscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rescript](<https://pldb.io/concepts/rescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Restricted Python](<https://pldb.io/concepts/rpython.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [retroforth](<https://pldb.io/concepts/retroforth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Reuse Description Language](<https://pldb.io/concepts/reuse-description-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Revolution](<https://pldb.io/concepts/revolution-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rexon](<https://pldb.io/concepts/rexon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rexx](<https://pldb.io/concepts/rexx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RF-Maple](<https://pldb.io/concepts/rf-maple.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rhai](<https://pldb.io/concepts/rhai.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RHET](<https://pldb.io/concepts/rhet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rhine](<https://pldb.io/concepts/rhine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rholang](<https://pldb.io/concepts/rholang.html>) | contractLanguage | 48 | Analogy | Unknown | — | Solidity |
| [Rhombus](<https://pldb.io/concepts/rhombus.html>) | pl | 35 | Baseline | 3–100 | generics or macros | Insufficient individual evidence |
| [rhoscript](<https://pldb.io/concepts/rhoscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RHTML](<https://pldb.io/concepts/rhtml.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RicScript](<https://pldb.io/concepts/ricscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Riff](<https://pldb.io/concepts/riff.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RIGAL](<https://pldb.io/concepts/rigal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RigC](<https://pldb.io/concepts/rigc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ring](<https://pldb.io/concepts/ring.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [rio](<https://pldb.io/concepts/rio.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ripple](<https://pldb.io/concepts/ripple.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rise](<https://pldb.io/concepts/rise.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rita](<https://pldb.io/concepts/rita.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RLaB](<https://pldb.io/concepts/rlab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RLISP](<https://pldb.io/concepts/rlisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rlmeta](<https://pldb.io/concepts/rlmeta.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rlox](<https://pldb.io/concepts/rlox.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Robic](<https://pldb.io/concepts/robic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RoboMind](<https://pldb.io/concepts/robomind.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Robot Battle](<https://pldb.io/concepts/robot-battle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RoboTalk](<https://pldb.io/concepts/robotalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [robotc](<https://pldb.io/concepts/robotc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RobotFramework](<https://pldb.io/concepts/robotframework.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Roc](<https://pldb.io/concepts/roc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rocket](<https://pldb.io/concepts/rocket.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rockstar-rkt](<https://pldb.io/concepts/rockstar-rkt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rocky Mountain BASIC](<https://pldb.io/concepts/rocky-mountain-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ROL](<https://pldb.io/concepts/rol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ROL2](<https://pldb.io/concepts/rol2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ROOP](<https://pldb.io/concepts/roop.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [ROSCOE](<https://pldb.io/concepts/roscoe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rosetta SMALLTALK](<https://pldb.io/concepts/rosetta-smalltalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rosetta-2](<https://pldb.io/concepts/rosetta-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rosette](<https://pldb.io/concepts/rosette.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rosette-lang](<https://pldb.io/concepts/rosette-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rosie](<https://pldb.io/concepts/rosie.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Rouge](<https://pldb.io/concepts/rouge.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [roy](<https://pldb.io/concepts/roy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RoyalScript](<https://pldb.io/concepts/royalscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RPG II](<https://pldb.io/concepts/rpg-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RPG III](<https://pldb.io/concepts/rpg-iii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RPL](<https://pldb.io/concepts/relational-production-language.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [RPL](<https://pldb.io/concepts/rpl.html>) | pl | 34 | Analogy | Unknown | — | Forth |
| [rpscript](<https://pldb.io/concepts/rpscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RPT](<https://pldb.io/concepts/report-writer-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RQL](<https://pldb.io/concepts/rql.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [rsharp](<https://pldb.io/concepts/rsharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RT-ASLAN](<https://pldb.io/concepts/rt-aslan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RT-CDL](<https://pldb.io/concepts/rt-cdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RT-Z](<https://pldb.io/concepts/rt-z.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RTL/2](<https://pldb.io/concepts/rtl-2.html>) | pl | 45 | Analogy | Unknown | — | Haskell, Go |
| [ru](<https://pldb.io/concepts/ru.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RuleML](<https://pldb.io/concepts/ruleml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Run BASIC](<https://pldb.io/concepts/run-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RUNCIBLE](<https://pldb.io/concepts/runcible.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [runescript](<https://pldb.io/concepts/runescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [runic](<https://pldb.io/concepts/runic.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [runiq](<https://pldb.io/concepts/runiq.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RunRev](<https://pldb.io/concepts/runrev.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ruri](<https://pldb.io/concepts/ruri.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RUSSELL](<https://pldb.io/concepts/russell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rust HIR](<https://pldb.io/concepts/rust-hir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [Rust MIR](<https://pldb.io/concepts/rust-mir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [RustScript](<https://pldb.io/concepts/rustscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [RUTH](<https://pldb.io/concepts/ruth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Rye](<https://pldb.io/concepts/rye.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [S](<https://pldb.io/concepts/s.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [S-algol](<https://pldb.io/concepts/s-algol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [s-lang](<https://pldb.io/concepts/s-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [S-PLUS](<https://pldb.io/concepts/s-plus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [S-Snobol](<https://pldb.io/concepts/s-snobol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [S/SL](<https://pldb.io/concepts/s-sl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [S3](<https://pldb.io/concepts/s3.html>) | pl | 61 | Analogy | Unknown | — | C++, Red, Rust |
| [SA](<https://pldb.io/concepts/sa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SA-C](<https://pldb.io/concepts/sa-c-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SAAL](<https://pldb.io/concepts/saal.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [SAC](<https://pldb.io/concepts/sac-programming-language.html>) | pl | 29 | Analogy | Unknown | — | Red, Tcl, Haskell |
| [SAC-1](<https://pldb.io/concepts/sac-1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SAC-2](<https://pldb.io/concepts/sac-2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sage](<https://pldb.io/concepts/sage.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sage](<https://pldb.io/concepts/sagemath.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [SAKO](<https://pldb.io/concepts/sako.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SALE](<https://pldb.io/concepts/sale.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SALEM](<https://pldb.io/concepts/salem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SaltStack](<https://pldb.io/concepts/saltstack.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sam Coupé](<https://pldb.io/concepts/sam-coupe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SAM76](<https://pldb.io/concepts/sam76.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sampi](<https://pldb.io/concepts/sampi.html>) | pl | 35 | Baseline | 0–93 | no static typing recorded | Insufficient individual evidence |
| [Sampletalk](<https://pldb.io/concepts/sampletalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SAMSON](<https://pldb.io/concepts/samson.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [SandDance](<https://pldb.io/concepts/sanddance.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [SAOL](<https://pldb.io/concepts/saol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sapphire](<https://pldb.io/concepts/sapphire.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SARL](<https://pldb.io/concepts/sarl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SARTEX](<https://pldb.io/concepts/sartex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SASL](<https://pldb.io/concepts/sasl.html>) | pl | 37 | Analogy | Unknown | — | Haskell, Idris, Erlang |
| [Sass](<https://pldb.io/concepts/sass.html>) | stylesheetLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sassy](<https://pldb.io/concepts/sassy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sather](<https://pldb.io/concepts/sather.html>) | pl | 35 | Analogy | Unknown | — | Java, Simula, Vala |
| [Sather-K](<https://pldb.io/concepts/sather-k.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SAUSTALL](<https://pldb.io/concepts/saustall.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Savi](<https://pldb.io/concepts/savi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sawzall](<https://pldb.io/concepts/sawzall.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SB-ONE](<https://pldb.io/concepts/sb-one.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SBA](<https://pldb.io/concepts/sba.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SBASIC](<https://pldb.io/concepts/sbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scala Markup Language](<https://pldb.io/concepts/scaml.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scala.js](<https://pldb.io/concepts/scala-js.html>) | pl | 43 | Analogy | Unknown | — | Scala |
| [Scale](<https://pldb.io/concepts/scale.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scallop](<https://pldb.io/concepts/scallop.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCALPEL](<https://pldb.io/concepts/scalpel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCAN](<https://pldb.io/concepts/scan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCAT](<https://pldb.io/concepts/scat.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Scenic](<https://pldb.io/concepts/scenic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCHEMAL](<https://pldb.io/concepts/schemal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scheme 2-D](<https://pldb.io/concepts/scheme-2-d.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scheme 48](<https://pldb.io/concepts/scheme48.html>) | pl | 21 | Relative | Unknown | — | Scheme |
| [School](<https://pldb.io/concepts/school.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Schoonschip](<https://pldb.io/concepts/schoonschip.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scieneer Common Lisp](<https://pldb.io/concepts/scieneer-common-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCIL-VP](<https://pldb.io/concepts/scil-vp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scilab](<https://pldb.io/concepts/scilab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCM](<https://pldb.io/concepts/scm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCOOP](<https://pldb.io/concepts/scoop.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [scopes](<https://pldb.io/concepts/scopes.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [score](<https://pldb.io/concepts/score.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scrapscript](<https://pldb.io/concepts/scrapscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scratchpad](<https://pldb.io/concepts/scratchpad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scratchpad II](<https://pldb.io/concepts/scratchpad-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCREAMER](<https://pldb.io/concepts/screamer.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [scribble](<https://pldb.io/concepts/scribble.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scribe](<https://pldb.io/concepts/scribe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scrimshaw](<https://pldb.io/concepts/scrimshaw.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCRIPT markup](<https://pldb.io/concepts/script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Script.NET](<https://pldb.io/concepts/ssharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ScriptBasic](<https://pldb.io/concepts/scriptbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ScriptEase](<https://pldb.io/concepts/scriptease.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scriptol](<https://pldb.io/concepts/scriptol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ScriptX](<https://pldb.io/concepts/scriptx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCROLL](<https://pldb.io/concepts/scroll-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Scryer Prolog](<https://pldb.io/concepts/scryer.html>) | pl | 9 | Relative | Unknown | — | Prolog |
| [Scsh](<https://pldb.io/concepts/scsh.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SCSS](<https://pldb.io/concepts/scss.html>) | stylesheetLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SDF](<https://pldb.io/concepts/sdf.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SdlBasic](<https://pldb.io/concepts/sdlbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SDMS](<https://pldb.io/concepts/sdms.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SEARCH](<https://pldb.io/concepts/search.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Secure Operations Language](<https://pldb.io/concepts/secure-operations-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sed](<https://pldb.io/concepts/sed.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Seed7](<https://pldb.io/concepts/seed7.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SEGRAS](<https://pldb.io/concepts/segras.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Self](<https://pldb.io/concepts/self.html>) | pl | 16 | Analogy | 3–100 | messages or threads | Smalltalk |
| [SEMANOL](<https://pldb.io/concepts/semanol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Semantic Patch Language](<https://pldb.io/concepts/smpl.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Semaprax](<https://pldb.io/concepts/semaprax.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Semi-Thue](<https://pldb.io/concepts/semi-thue-system.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SenseTalk](<https://pldb.io/concepts/sensetalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sentient](<https://pldb.io/concepts/sentient.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Seph](<https://pldb.io/concepts/seph-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sepi](<https://pldb.io/concepts/sepi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Seq](<https://pldb.io/concepts/seq.html>) | pl | 21 | Relative | Unknown | — | Python |
| [Seque](<https://pldb.io/concepts/seque.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SEQUEL 2](<https://pldb.io/concepts/sequel-2.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [SequenceL](<https://pldb.io/concepts/sequencel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sequential Pascal](<https://pldb.io/concepts/sequential-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Serious](<https://pldb.io/concepts/serious.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Serpent](<https://pldb.io/concepts/serpent.html>) | contractLanguage | 44 | Analogy | Unknown | — | Native assembly (family baseline), Solidity, Move |
| [Service Modeling Language](<https://pldb.io/concepts/service-modeling-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SESPATH](<https://pldb.io/concepts/sespath.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SESPOOL](<https://pldb.io/concepts/sespool.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SETL](<https://pldb.io/concepts/setl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SetLog](<https://pldb.io/concepts/setlog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [setlx](<https://pldb.io/concepts/setlx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SEVAL](<https://pldb.io/concepts/seval.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Seymour](<https://pldb.io/concepts/seymour.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SFC](<https://pldb.io/concepts/sequential-function-chart.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sh](<https://pldb.io/concepts/sh.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SHACL](<https://pldb.io/concepts/shacl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [shadama](<https://pldb.io/concepts/shadama.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [shade](<https://pldb.io/concepts/shade.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ShaderLab](<https://pldb.io/concepts/shaderlab.html>) | pl | 33 | Analogy | Unknown | — | GLSL, HLSL, WebGPU Shading Language |
| [SHADOW](<https://pldb.io/concepts/shadow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [shakti](<https://pldb.io/concepts/shakti.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sham](<https://pldb.io/concepts/sham.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ShapeUp](<https://pldb.io/concepts/shapeup.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Shared Dataspace Language](<https://pldb.io/concepts/sdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Shared Prolog](<https://pldb.io/concepts/shared-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sharpscript](<https://pldb.io/concepts/sharpscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SHEEP](<https://pldb.io/concepts/sheep.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sheep](<https://pldb.io/concepts/sheep-lang.html>) | pl | 19 | Analogy | Unknown | — | Lisp (family baseline), Ruby, Smalltalk |
| [SheerPower4GL](<https://pldb.io/concepts/sheerpower4gl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Shen](<https://pldb.io/concepts/shen.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ShEx](<https://pldb.io/concepts/shex.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SHIFT](<https://pldb.io/concepts/shift.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [shill](<https://pldb.io/concepts/shill.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [shiv](<https://pldb.io/concepts/shiv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SHOE](<https://pldb.io/concepts/shoe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Short Code computer language](<https://pldb.io/concepts/short-code-computer-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SI Library](<https://pldb.io/concepts/si-library.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sibelius](<https://pldb.io/concepts/sibelius-software.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sibilant](<https://pldb.io/concepts/sibilant.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [SIDOPS+](<https://pldb.io/concepts/sidopsp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sierra](<https://pldb.io/concepts/sierra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIGMA 76](<https://pldb.io/concepts/sigma-76.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIGNAL](<https://pldb.io/concepts/signal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIL](<https://pldb.io/concepts/sil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [silk](<https://pldb.io/concepts/silk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sill](<https://pldb.io/concepts/sill.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sim++](<https://pldb.io/concepts/simpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMAN](<https://pldb.io/concepts/siman.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMAN IV](<https://pldb.io/concepts/siman-iv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMCAL](<https://pldb.io/concepts/simcal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SimCode](<https://pldb.io/concepts/simcode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMDIS](<https://pldb.io/concepts/simdis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMFACTORY](<https://pldb.io/concepts/simfactory.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Simit](<https://pldb.io/concepts/simit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Simkin](<https://pldb.io/concepts/simkin-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIML/I](<https://pldb.io/concepts/siml-i.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMNET](<https://pldb.io/concepts/simnet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMODULA](<https://pldb.io/concepts/simodula.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Simons' BASIC](<https://pldb.io/concepts/simons-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMPAS](<https://pldb.io/concepts/simpas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMPL](<https://pldb.io/concepts/simpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMPLE](<https://pldb.io/concepts/simple.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Simple Actor Language System and Architecture](<https://pldb.io/concepts/salsa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Simple Binary Encoding](<https://pldb.io/concepts/simple-binary-encoding.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Simple Stackless Lisp](<https://pldb.io/concepts/simple-stackless-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SimpleScript](<https://pldb.io/concepts/simplescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Simplicity](<https://pldb.io/concepts/simplictiy.html>) | pl | 28 | Analogy | Unknown | — | Red |
| [SIMSCRIPT](<https://pldb.io/concepts/simscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SIMUL](<https://pldb.io/concepts/simul.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Simula 67](<https://pldb.io/concepts/simula-67.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sina](<https://pldb.io/concepts/sina.html>) | pl | 61 | Analogy | Unknown | — | ParaSail |
| [Sinclair BASIC](<https://pldb.io/concepts/sinclair-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sing Sharp](<https://pldb.io/concepts/sing-sharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [singular](<https://pldb.io/concepts/singular.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sipar](<https://pldb.io/concepts/sipar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Siprol](<https://pldb.io/concepts/siprol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Siri](<https://pldb.io/concepts/siri.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SISAL](<https://pldb.io/concepts/sisal.html>) | pl | 35 | Baseline | 4–100 | static typing | Insufficient individual evidence |
| [SISC](<https://pldb.io/concepts/sisc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sixten](<https://pldb.io/concepts/sixten.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sizzle](<https://pldb.io/concepts/sizzle.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [SK8](<https://pldb.io/concepts/sk8.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sketchpad](<https://pldb.io/concepts/sketchpad.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sketchpad III](<https://pldb.io/concepts/sketchpad-iii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [skew](<https://pldb.io/concepts/skew.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SKIL](<https://pldb.io/concepts/skil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [skip](<https://pldb.io/concepts/skip.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [skookumscript](<https://pldb.io/concepts/skookumscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [skulpt](<https://pldb.io/concepts/skulpt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SKY](<https://pldb.io/concepts/sky.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SL](<https://pldb.io/concepts/sl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SL5](<https://pldb.io/concepts/sl5.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SLACK](<https://pldb.io/concepts/slack.html>) | pl | 12 | Analogy | Unknown | — | K, R |
| [SLAM II](<https://pldb.io/concepts/slam-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SLANG](<https://pldb.io/concepts/slang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Slash](<https://pldb.io/concepts/slash.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Slash](<https://pldb.io/concepts/slashlang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SLEUTH](<https://pldb.io/concepts/sleuth.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Slice](<https://pldb.io/concepts/slice.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Slick](<https://pldb.io/concepts/slick.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Slim](<https://pldb.io/concepts/slim.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [slim-pl](<https://pldb.io/concepts/slim-pl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SLIP](<https://pldb.io/concepts/slip.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SLIPS](<https://pldb.io/concepts/slips.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SLOG](<https://pldb.io/concepts/slog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Slope](<https://pldb.io/concepts/slope.html>) | pl | 24 | Analogy | 3–100 | generics or macros | Clojure, Racket |
| [SLPL](<https://pldb.io/concepts/slpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMALGOL](<https://pldb.io/concepts/smalgol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Smali](<https://pldb.io/concepts/smali.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Small](<https://pldb.io/concepts/small.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Small Euclid](<https://pldb.io/concepts/small-euclid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Small-C](<https://pldb.io/concepts/small-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMALL-X](<https://pldb.io/concepts/small-x.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SmallBASIC](<https://pldb.io/concepts/smallbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Smalltalk MT](<https://pldb.io/concepts/smalltalk-mt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Smalltalk YX](<https://pldb.io/concepts/smalltalk-yx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Smalltalk-76](<https://pldb.io/concepts/smalltalk-76.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Smalltalk-80](<https://pldb.io/concepts/smalltalk-80.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Smalltalk/V](<https://pldb.io/concepts/smalltalk-v.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SmallVDM](<https://pldb.io/concepts/smallvdm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMART](<https://pldb.io/concepts/smart.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SmartGameFormat](<https://pldb.io/concepts/smartgameformat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Smarty](<https://pldb.io/concepts/smarty.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMC](<https://pldb.io/concepts/smc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMDL](<https://pldb.io/concepts/smdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMIL](<https://pldb.io/concepts/synchronized-multimedia-integration-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Smithy](<https://pldb.io/concepts/smithy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMOKE](<https://pldb.io/concepts/smoke.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMoLCS](<https://pldb.io/concepts/smolcs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMSL](<https://pldb.io/concepts/smsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMT](<https://pldb.io/concepts/smt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SMX](<https://pldb.io/concepts/smx-computer-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [snakemake](<https://pldb.io/concepts/snakemake.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Snap!](<https://pldb.io/concepts/snap.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SNBT](<https://pldb.io/concepts/snbt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Snit](<https://pldb.io/concepts/snit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SNOBAT](<https://pldb.io/concepts/snobat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SNOBOL](<https://pldb.io/concepts/snobol.html>) | pl | 43 | Analogy | Unknown | — | Scala |
| [SNOBOL3](<https://pldb.io/concepts/snobol3.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SNOBOL4](<https://pldb.io/concepts/snobol4.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SNOOP](<https://pldb.io/concepts/snoop.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Snostorm](<https://pldb.io/concepts/snostorm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Snowball](<https://pldb.io/concepts/snowball-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SNQL: A Social Network Query and Transformation Language](<https://pldb.io/concepts/snql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [socialite](<https://pldb.io/concepts/socialite.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Socrata Query Language](<https://pldb.io/concepts/soql-lang.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [solid](<https://pldb.io/concepts/solid.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SOLMAR](<https://pldb.io/concepts/solmar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sophia](<https://pldb.io/concepts/sophia.html>) | contractLanguage | 48 | Analogy | 5–100 | exceptions | Solidity |
| [Sophie](<https://pldb.io/concepts/sophie.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SoQL](<https://pldb.io/concepts/social-networks-query-language.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [SOQL](<https://pldb.io/concepts/soql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [sora](<https://pldb.io/concepts/sora.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SORCA](<https://pldb.io/concepts/sorca.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sort Merge Generator](<https://pldb.io/concepts/sort-merge-generator.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SOSL](<https://pldb.io/concepts/sosl.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [souffle](<https://pldb.io/concepts/souffle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [soul](<https://pldb.io/concepts/soul.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [SourcePawn](<https://pldb.io/concepts/sourcepawn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Southampton BASIC System](<https://pldb.io/concepts/southampton-basic-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Soy](<https://pldb.io/concepts/soy.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SP/k](<https://pldb.io/concepts/sp-k.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Spatial](<https://pldb.io/concepts/spatial.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Speakeasy](<https://pldb.io/concepts/speakeasy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Spec](<https://pldb.io/concepts/spec.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Spec Sharp](<https://pldb.io/concepts/spec-sharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SPECL](<https://pldb.io/concepts/specl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SPECOL](<https://pldb.io/concepts/specol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [specrtl](<https://pldb.io/concepts/specrtl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Speedcoding](<https://pldb.io/concepts/speedcoding.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Speedie](<https://pldb.io/concepts/speedie.html>) | pl | 50 | Analogy | 19–100 | static typing, structs, pointers, generics or macros, messages or threads, functions and assignment | Objective-C, Elixir, Smalltalk |
| [Spice](<https://pldb.io/concepts/spice.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Spice Lisp](<https://pldb.io/concepts/spice-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [spider](<https://pldb.io/concepts/spider.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SpiderBasic](<https://pldb.io/concepts/spiderbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SPIL](<https://pldb.io/concepts/spil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Spill](<https://pldb.io/concepts/spill.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Spin](<https://pldb.io/concepts/spin.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SPIP](<https://pldb.io/concepts/spip.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [spir-v](<https://pldb.io/concepts/spir-v.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [spiral](<https://pldb.io/concepts/spiral.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SPITBOL](<https://pldb.io/concepts/spitbol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SPLAW](<https://pldb.io/concepts/splaw.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Split-C](<https://pldb.io/concepts/split-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sporth](<https://pldb.io/concepts/sporth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SPRINT](<https://pldb.io/concepts/sprint.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [spry](<https://pldb.io/concepts/spry.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SPSS](<https://pldb.io/concepts/spss.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SQF](<https://pldb.io/concepts/status-quo-function.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SQHTML](<https://pldb.io/concepts/sqhtml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SQL-92](<https://pldb.io/concepts/sql-92.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SQL/PSM](<https://pldb.io/concepts/sql-psm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sqlalchemy](<https://pldb.io/concepts/sqlalchemy.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [SQLite](<https://pldb.io/concepts/sqlite.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [SQLMP](<https://pldb.io/concepts/sqlmp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SQLPL](<https://pldb.io/concepts/sqlpl.html>) | pl | 4 | Analogy | Unknown | — | SQL |
| [SQRL](<https://pldb.io/concepts/sqrl.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [SQUARE](<https://pldb.io/concepts/square.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Squeak](<https://pldb.io/concepts/squeak.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [squiggle](<https://pldb.io/concepts/squiggle.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Squire](<https://pldb.io/concepts/squire.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SQURL](<https://pldb.io/concepts/squrl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SR](<https://pldb.io/concepts/sr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SR](<https://pldb.io/concepts/sr-programming-language.html>) | pl | 53 | Analogy | Unknown | — | Occam |
| [SRL](<https://pldb.io/concepts/srl.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [SSI](<https://pldb.io/concepts/ssi.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ssl-lang](<https://pldb.io/concepts/ssl-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [stacklang](<https://pldb.io/concepts/stacklang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [STAGE2](<https://pldb.io/concepts/stage2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Stan](<https://pldb.io/concepts/stan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Standard Lisp](<https://pldb.io/concepts/standard-lisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Standard Portable Intermediate Representation](<https://pldb.io/concepts/spir.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [STAPLE](<https://pldb.io/concepts/staple.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Star](<https://pldb.io/concepts/star.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [starlark](<https://pldb.io/concepts/starlark.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [StarLogo](<https://pldb.io/concepts/starlogo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [StarOffice Basic](<https://pldb.io/concepts/staroffice-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [starpial](<https://pldb.io/concepts/starpial.html>) | pl | 9 | Analogy | Unknown | — | Prolog |
| [Stata](<https://pldb.io/concepts/stata.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [statebox](<https://pldb.io/concepts/statebox.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Statemate](<https://pldb.io/concepts/statemate.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Statement List](<https://pldb.io/concepts/stl.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Static Typescript](<https://pldb.io/concepts/static-typescript.html>) | pl | 26 | Relative | Unknown | — | TypeScript |
| [Statsplorer](<https://pldb.io/concepts/statsplorer.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [status-quo-script](<https://pldb.io/concepts/status-quo-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Steel Bank Common Lisp](<https://pldb.io/concepts/sbcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [stella](<https://pldb.io/concepts/stella.html>) | pl | 56 | Analogy | Unknown | — | Crystal |
| [Stencil](<https://pldb.io/concepts/stencil.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [STOICAL](<https://pldb.io/concepts/stoical.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [StoneCutter](<https://pldb.io/concepts/stonecutter.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [stoneknifeforth](<https://pldb.io/concepts/stoneknifeforth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Storymatic](<https://pldb.io/concepts/storymatic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [storyscript](<https://pldb.io/concepts/storyscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [STOS BASIC](<https://pldb.io/concepts/stos-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Strand](<https://pldb.io/concepts/strand-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [strat](<https://pldb.io/concepts/strat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Stratego/XT](<https://pldb.io/concepts/stratego.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [STRCMACS](<https://pldb.io/concepts/strcmacs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [StreamIt](<https://pldb.io/concepts/streamit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Streem](<https://pldb.io/concepts/streem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [STREMA](<https://pldb.io/concepts/strema.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [STRESS](<https://pldb.io/concepts/stress.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [stringbean](<https://pldb.io/concepts/stringbean.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [STRINGCOMP](<https://pldb.io/concepts/stringcomp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Strips](<https://pldb.io/concepts/strips.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Strongtalk](<https://pldb.io/concepts/strongtalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Structured Control Language](<https://pldb.io/concepts/scl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Structured Query Reporter](<https://pldb.io/concepts/sqr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Structured text](<https://pldb.io/concepts/structured-text.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [STRUDL](<https://pldb.io/concepts/strudl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [StruQL](<https://pldb.io/concepts/struql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [stx](<https://pldb.io/concepts/stx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Stylus](<https://pldb.io/concepts/stylus.html>) | stylesheetLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SubL](<https://pldb.io/concepts/subl.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [Sublime Syntax](<https://pldb.io/concepts/sublime-syntax.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sublime Syntax Test Lang](<https://pldb.io/concepts/sublime-syntax-test.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [subscript](<https://pldb.io/concepts/subscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Subtext](<https://pldb.io/concepts/subtext.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SubX](<https://pldb.io/concepts/subx.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Sue](<https://pldb.io/concepts/sue.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sugar](<https://pldb.io/concepts/sugar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [sugarj](<https://pldb.io/concepts/sugarj.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sugi](<https://pldb.io/concepts/sugi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SUMMER](<https://pldb.io/concepts/summer.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Suneido](<https://pldb.io/concepts/suneido.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SuperBASIC](<https://pldb.io/concepts/superbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SuperCollider](<https://pldb.io/concepts/supercollider.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SuperForth](<https://pldb.io/concepts/superforth.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SUPERMAC](<https://pldb.io/concepts/supermac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Superplan](<https://pldb.io/concepts/superplan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SuperTalk](<https://pldb.io/concepts/supertalk.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Superx++](<https://pldb.io/concepts/superxpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SURGE](<https://pldb.io/concepts/surge.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SurrealDB](<https://pldb.io/concepts/surrealdb.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Svelte](<https://pldb.io/concepts/svelte.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SVL](<https://pldb.io/concepts/svl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SW2](<https://pldb.io/concepts/sw2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Swallow](<https://pldb.io/concepts/swallow.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sweave](<https://pldb.io/concepts/sweave.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Sweet.js](<https://pldb.io/concepts/sweetjs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SWI Prolog](<https://pldb.io/concepts/swi-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Swift SIL](<https://pldb.io/concepts/swift-il.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [Swym](<https://pldb.io/concepts/swym.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SXPath](<https://pldb.io/concepts/sxpath.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [SYMBAL](<https://pldb.io/concepts/symbal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SymbMath](<https://pldb.io/concepts/symbmath.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SYMBOL](<https://pldb.io/concepts/symbol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SYMBOLIC ASSEMBLY](<https://pldb.io/concepts/symbolic-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Symbolic Optimal Assembly Program](<https://pldb.io/concepts/soaplang.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [Symbolic Programming System](<https://pldb.io/concepts/sps.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SYMPL](<https://pldb.io/concepts/sympl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SYNAPSE](<https://pldb.io/concepts/synapse.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [syndicate](<https://pldb.io/concepts/syndicate.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [synergist](<https://pldb.io/concepts/synergist.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SYNGLISH](<https://pldb.io/concepts/synglish.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Synon](<https://pldb.io/concepts/synon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SYNPROC](<https://pldb.io/concepts/synproc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SYNTEX](<https://pldb.io/concepts/syntex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SYNTOL](<https://pldb.io/concepts/syntol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [SysML](<https://pldb.io/concepts/sysml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [System 2](<https://pldb.io/concepts/s2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [T](<https://pldb.io/concepts/t.html>) | pl | 41 | Analogy | Unknown | — | Objective-C, Smalltalk, Scala |
| [t-lang](<https://pldb.io/concepts/t-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [t2b](<https://pldb.io/concepts/t2b.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [T3X](<https://pldb.io/concepts/t3x.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [tab](<https://pldb.io/concepts/tab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tablam](<https://pldb.io/concepts/tablam.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [tablatal](<https://pldb.io/concepts/tablatal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Table Query Language](<https://pldb.io/concepts/taql.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [TABLOG](<https://pldb.io/concepts/tablog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TABSOL](<https://pldb.io/concepts/tabsol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TABTRAN](<https://pldb.io/concepts/tabtran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TAC](<https://pldb.io/concepts/tac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TACPOL](<https://pldb.io/concepts/tacpol-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TACTICS](<https://pldb.io/concepts/tactics.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [taf](<https://pldb.io/concepts/taf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tag Line Commands](<https://pldb.io/concepts/tlc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Taichi](<https://pldb.io/concepts/taichi.html>) | pl | 56 | Analogy | Unknown | — | Fortran, Occam, PL/I |
| [Taijilang](<https://pldb.io/concepts/taijilang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TAL](<https://pldb.io/concepts/tal.html>) | pl | 61 | Analogy | Unknown | — | C++, Red, Rust |
| [TALE](<https://pldb.io/concepts/tale.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TALL](<https://pldb.io/concepts/tall.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tamgu](<https://pldb.io/concepts/tamgu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tampio](<https://pldb.io/concepts/tampio.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tandem Advanced Command Language](<https://pldb.io/concepts/tacl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tangledown](<https://pldb.io/concepts/tangledown.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TAO](<https://pldb.io/concepts/tao.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tao](<https://pldb.io/concepts/tao-lang.html>) | pl | 36 | Analogy | Unknown | — | Elm, Gleam, PureScript |
| [tao3d](<https://pldb.io/concepts/tao3d.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tarmac](<https://pldb.io/concepts/tarmac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TASM](<https://pldb.io/concepts/tasm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tawa](<https://pldb.io/concepts/tawa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [taxa](<https://pldb.io/concepts/taxa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Taxis](<https://pldb.io/concepts/taxis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tcc](<https://pldb.io/concepts/tcc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TCOZ](<https://pldb.io/concepts/tcoz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tcsh](<https://pldb.io/concepts/tcsh.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TCSP](<https://pldb.io/concepts/tcsp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TDFL](<https://pldb.io/concepts/tdfl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TDMS](<https://pldb.io/concepts/tdms.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tea](<https://pldb.io/concepts/tea.html>) | pl | 13 | Analogy | Unknown | — | Tcl |
| [teal](<https://pldb.io/concepts/teal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TeaSharp](<https://pldb.io/concepts/teasharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TECO](<https://pldb.io/concepts/teco.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tefkat](<https://pldb.io/concepts/tefkat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tektronix 4050](<https://pldb.io/concepts/tektronix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TeLa](<https://pldb.io/concepts/tela.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TELCOMP](<https://pldb.io/concepts/telcomp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [telefile-assembly](<https://pldb.io/concepts/telefile-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [TELOS](<https://pldb.io/concepts/telos.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TELSIM](<https://pldb.io/concepts/telsim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Templar](<https://pldb.io/concepts/templar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Template Attribute Language](<https://pldb.io/concepts/template-attribute-language.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TEMPO](<https://pldb.io/concepts/tempo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Temporal Prolog](<https://pldb.io/concepts/temporal-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ten](<https://pldb.io/concepts/ten.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tengo](<https://pldb.io/concepts/tengo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tern](<https://pldb.io/concepts/tern.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [terse](<https://pldb.io/concepts/terse.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [TestML](<https://pldb.io/concepts/testml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tetra](<https://pldb.io/concepts/tetra.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tex](<https://pldb.io/concepts/tex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [texpr](<https://pldb.io/concepts/texpr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Text Executive Programming Language](<https://pldb.io/concepts/text-executive-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TextMate Language](<https://pldb.io/concepts/tmlanguage.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TFL](<https://pldb.io/concepts/tfl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TH1](<https://pldb.io/concepts/th1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [The Algebra](<https://pldb.io/concepts/xml-query-algebra.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [The Dog Programming Language](<https://pldb.io/concepts/dog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [The Message System](<https://pldb.io/concepts/the-message-system.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [THEOS](<https://pldb.io/concepts/theos-multi-user-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ThinBasic](<https://pldb.io/concepts/thinbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ThingLab](<https://pldb.io/concepts/thinglab.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [THINK C](<https://pldb.io/concepts/think-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [thorn](<https://pldb.io/concepts/thorn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [THREADED LISTS](<https://pldb.io/concepts/threaded-lists.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tht](<https://pldb.io/concepts/tht.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [thune](<https://pldb.io/concepts/thune.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Thymeleaf](<https://pldb.io/concepts/thymeleaf.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TI Program](<https://pldb.io/concepts/ti-basic-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [TI-89 series](<https://pldb.io/concepts/ti-89-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TI-BASIC](<https://pldb.io/concepts/ti-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tibbo BASIC](<https://pldb.io/concepts/tibbo-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tick C](<https://pldb.io/concepts/tick-c.html>) | pl | 53 | Relative | Unknown | — | C |
| [TICS](<https://pldb.io/concepts/tics.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tiddler](<https://pldb.io/concepts/tiddler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tidyverse](<https://pldb.io/concepts/tidyverse.html>) | dataFlow | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tiger-BASIC](<https://pldb.io/concepts/tiger-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tilton](<https://pldb.io/concepts/tilton.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Timber](<https://pldb.io/concepts/timber-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Timed CSP](<https://pldb.io/concepts/timed-csp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tinkertoy](<https://pldb.io/concepts/tinkertoy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tint](<https://pldb.io/concepts/tint.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tiny BASIC](<https://pldb.io/concepts/tiny-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TIScript](<https://pldb.io/concepts/tiscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [titan](<https://pldb.io/concepts/titan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Titanium](<https://pldb.io/concepts/titanium.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tldraw](<https://pldb.io/concepts/tldraw.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [TMG](<https://pldb.io/concepts/tmg.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ToffeeScript](<https://pldb.io/concepts/toffeescript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Toi](<https://pldb.io/concepts/toi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Toit](<https://pldb.io/concepts/toit.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [toki sona](<https://pldb.io/concepts/toki-sona.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TOM](<https://pldb.io/concepts/tom.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TOM object-oriented](<https://pldb.io/concepts/tom-oopl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TOMAL](<https://pldb.io/concepts/tomal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TOOLBUS](<https://pldb.io/concepts/toolbus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ToonTalk](<https://pldb.io/concepts/toontalk.html>) | pl | 53 | Analogy | Unknown | — | Occam |
| [topaz](<https://pldb.io/concepts/topaz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Topaz](<https://pldb.io/concepts/topaz-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [topshell](<https://pldb.io/concepts/topshell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [torchscript](<https://pldb.io/concepts/torchscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tornado](<https://pldb.io/concepts/tornado.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tosh](<https://pldb.io/concepts/tosh.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TouchDesigner](<https://pldb.io/concepts/touchdesigner.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [TouchDevelop](<https://pldb.io/concepts/touchdevelop.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Toy](<https://pldb.io/concepts/toy-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TPDL\*](<https://pldb.io/concepts/tpdl-star.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TQL](<https://pldb.io/concepts/tql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [TRAC](<https://pldb.io/concepts/trac.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TRACE](<https://pldb.io/concepts/trace.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Trafola-H](<https://pldb.io/concepts/trafola-h.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Traits](<https://pldb.io/concepts/traits.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TRAMP](<https://pldb.io/concepts/tramp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TRANQUIL](<https://pldb.io/concepts/tranquil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Transact-SQL](<https://pldb.io/concepts/transact-sql.html>) | queryLanguage | 4 | Analogy | Unknown | — | SQL |
| [Transaction Language 1](<https://pldb.io/concepts/transaction-language-1.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TRANSCODE](<https://pldb.io/concepts/transcode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Transforma](<https://pldb.io/concepts/transforma.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TRANSLANG](<https://pldb.io/concepts/translang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Trawl](<https://pldb.io/concepts/trawl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tree and Tabular Combined Notation](<https://pldb.io/concepts/ttcn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Treelang](<https://pldb.io/concepts/treelang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TreeSheets](<https://pldb.io/concepts/treesheets.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [TREET](<https://pldb.io/concepts/treet.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Trellis](<https://pldb.io/concepts/trellis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tremor-query](<https://pldb.io/concepts/tremor-query.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [Trex](<https://pldb.io/concepts/trex.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tridash](<https://pldb.io/concepts/tridash.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TRIO](<https://pldb.io/concepts/trio.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TRIPLE](<https://pldb.io/concepts/triple.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [triroff](<https://pldb.io/concepts/triroff.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Triton](<https://pldb.io/concepts/triton.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [truck](<https://pldb.io/concepts/truck.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [True BASIC](<https://pldb.io/concepts/true-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TS](<https://pldb.io/concepts/ts.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tsar](<https://pldb.io/concepts/tsar.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TScript](<https://pldb.io/concepts/tscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TSL](<https://pldb.io/concepts/tsl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TSQL2](<https://pldb.io/concepts/tsql2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [tsquery](<https://pldb.io/concepts/tsquery.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [TTM](<https://pldb.io/concepts/ttm.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ttsneo](<https://pldb.io/concepts/ttsneo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tuple space](<https://pldb.io/concepts/tuple-space.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Turbo Assembler](<https://pldb.io/concepts/turbo-assembler.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Turbo Basic](<https://pldb.io/concepts/turbo-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Turbo-Basic XL](<https://pldb.io/concepts/turbo-basic-xl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Turing](<https://pldb.io/concepts/turing.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Turing Plus](<https://pldb.io/concepts/turing-plus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [turnstile](<https://pldb.io/concepts/turnstile.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [turnstile-plus](<https://pldb.io/concepts/turnstile-plus.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TUTOR](<https://pldb.io/concepts/tutor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tutorial D](<https://pldb.io/concepts/tutorial-d.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [Twelf](<https://pldb.io/concepts/twelf.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Twig](<https://pldb.io/concepts/twig.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TWO-D](<https://pldb.io/concepts/two-d.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TXL](<https://pldb.io/concepts/txl.html>) | pl | 31 | Analogy | Unknown | — | Agda, Erlang |
| [txr](<https://pldb.io/concepts/txr.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [txtzyme](<https://pldb.io/concepts/txtzyme.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tyco](<https://pldb.io/concepts/tyco.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tymshare SuperBasic](<https://pldb.io/concepts/tymshare-superbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Tynker](<https://pldb.io/concepts/tynker.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Type Language](<https://pldb.io/concepts/type-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Typecast.js](<https://pldb.io/concepts/typecastjs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [typecobol](<https://pldb.io/concepts/typecobol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Typed Lua](<https://pldb.io/concepts/tl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [typedefs](<https://pldb.io/concepts/typedefs.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [TyRuBa](<https://pldb.io/concepts/tyruba.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [U](<https://pldb.io/concepts/u.html>) | pl | 12 | Analogy | Unknown | — | APL, K, R |
| [U-Datalog](<https://pldb.io/concepts/u-datalog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UAN](<https://pldb.io/concepts/uan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UBASIC](<https://pldb.io/concepts/ubasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ubercode](<https://pldb.io/concepts/ubercode.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UberScript](<https://pldb.io/concepts/uberscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ubik](<https://pldb.io/concepts/ubik.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UC](<https://pldb.io/concepts/uc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UCSD Pascal](<https://pldb.io/concepts/ucsd-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UFL](<https://pldb.io/concepts/ufl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UFO](<https://pldb.io/concepts/ufo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ugBASIC](<https://pldb.io/concepts/ugbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ugnis](<https://pldb.io/concepts/ugnis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Uiua](<https://pldb.io/concepts/uiua.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UJML](<https://pldb.io/concepts/ujml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ulisp](<https://pldb.io/concepts/ulisp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Umka](<https://pldb.io/concepts/umka.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [uml2-sp](<https://pldb.io/concepts/uml2-sp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Umple](<https://pldb.io/concepts/umple.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UMTA](<https://pldb.io/concepts/umta.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UNCOL](<https://pldb.io/concepts/uncol.html>) | ir | 46 | Analogy | Unknown | — | LLVM IR |
| [Unicode](<https://pldb.io/concepts/unicode-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Unicon](<https://pldb.io/concepts/unicon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [unicon-adl](<https://pldb.io/concepts/unicon-adl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UNICORN](<https://pldb.io/concepts/unicorn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Uniface](<https://pldb.io/concepts/uniface.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UNISIM](<https://pldb.io/concepts/unisim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [unison](<https://pldb.io/concepts/unison.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UNITY](<https://pldb.io/concepts/unity.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UniVerse](<https://pldb.io/concepts/universe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Uno](<https://pldb.io/concepts/uno.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UnQL](<https://pldb.io/concepts/unql.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [UnQL](<https://pldb.io/concepts/unql-lang.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [UNRAVEL](<https://pldb.io/concepts/unravel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UnrealScript](<https://pldb.io/concepts/unrealscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [unseemly](<https://pldb.io/concepts/unseemly.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UPC](<https://pldb.io/concepts/unified-parallel-c.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UPIC](<https://pldb.io/concepts/upic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Urbiscript](<https://pldb.io/concepts/urbiscript.html>) | pl | 39 | Analogy | Unknown | — | Java, Simula, Vala |
| [urn](<https://pldb.io/concepts/urn.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [UrWeb](<https://pldb.io/concepts/urweb.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [USD](<https://pldb.io/concepts/usd.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [USSA](<https://pldb.io/concepts/ussa.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [USSR](<https://pldb.io/concepts/ussr.html>) | pl | 35 | Baseline | 0–93 | no static typing recorded | Insufficient individual evidence |
| [Utopia 84](<https://pldb.io/concepts/utopia-84.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [V](<https://pldb.io/concepts/v-visual-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [V-Promela](<https://pldb.io/concepts/v-promela.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [v8torque](<https://pldb.io/concepts/v8torque.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VAL](<https://pldb.io/concepts/val.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VAL II](<https://pldb.io/concepts/val-ii.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vale](<https://pldb.io/concepts/vale-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [VARLIST](<https://pldb.io/concepts/varlist.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VBScript](<https://pldb.io/concepts/vbscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [vdscript](<https://pldb.io/concepts/vdscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vector PASCAL](<https://pldb.io/concepts/vector-pascal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Velocity](<https://pldb.io/concepts/apache-velocity.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Velocity Template Language](<https://pldb.io/concepts/vtl-lang.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vely](<https://pldb.io/concepts/vely.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VENUS](<https://pldb.io/concepts/venus.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [verifpal](<https://pldb.io/concepts/verifpal.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [verona](<https://pldb.io/concepts/verona.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Verse](<https://pldb.io/concepts/verse.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [verve](<https://pldb.io/concepts/verve.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Very Tiny Language](<https://pldb.io/concepts/vtl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Veryl](<https://pldb.io/concepts/veryl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VHDL-AMS](<https://pldb.io/concepts/vhdl-ams.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [video](<https://pldb.io/concepts/video.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vienna Definition Language](<https://pldb.io/concepts/vienna-definition-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vienna Development Method Specification Language](<https://pldb.io/concepts/vdm-sl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vienna Fortran](<https://pldb.io/concepts/vienna-fortran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vilnius BASIC](<https://pldb.io/concepts/vilnius-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vim script](<https://pldb.io/concepts/vim-script.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vine](<https://pldb.io/concepts/vine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Violent ES](<https://pldb.io/concepts/violent-es.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VIPTRAN](<https://pldb.io/concepts/viptran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Virgil](<https://pldb.io/concepts/virgil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Viron](<https://pldb.io/concepts/viron.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Virt](<https://pldb.io/concepts/virt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VisaVis](<https://pldb.io/concepts/visavis.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VisSim](<https://pldb.io/concepts/vissim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual](<https://pldb.io/concepts/visual.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual DataFlex](<https://pldb.io/concepts/visual-dataflex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual DialogScript](<https://pldb.io/concepts/visual-dialogscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual Eiffel](<https://pldb.io/concepts/visual-eiffel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual FoxPro](<https://pldb.io/concepts/visual-foxpro.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [Visual J++](<https://pldb.io/concepts/jpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual Logic](<https://pldb.io/concepts/visual-logic.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Visual Objects](<https://pldb.io/concepts/visual-objects.html>) | pl | 34 | Analogy | Unknown | — | Pascal, Squirrel |
| [Visual Occam](<https://pldb.io/concepts/visual-occam.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual Prolog](<https://pldb.io/concepts/visual-prolog.html>) | pl | 42 | Analogy | Unknown | — | Scala, Crystal, TypeScript |
| [Visual Smalltalk Enterprise](<https://pldb.io/concepts/visual-smalltalk-enterprise.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual Test](<https://pldb.io/concepts/visual-test.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Visual Tool Markup Language](<https://pldb.io/concepts/vtml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VisualWorks](<https://pldb.io/concepts/visualworks.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VIVA](<https://pldb.io/concepts/viva.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [vivaldi](<https://pldb.io/concepts/vivaldi.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [viz](<https://pldb.io/concepts/viz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VlibTemplate](<https://pldb.io/concepts/vlibtemplate.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Volt](<https://pldb.io/concepts/volt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vortex](<https://pldb.io/concepts/vortex.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VoxML](<https://pldb.io/concepts/voxml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VPL](<https://pldb.io/concepts/vpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VSPL](<https://pldb.io/concepts/vspl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [VSXu](<https://pldb.io/concepts/vsxu.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [VULCAN](<https://pldb.io/concepts/vulcan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Vyper](<https://pldb.io/concepts/vyper.html>) | contractLanguage | 48 | Analogy | Unknown | — | Solidity |
| [w](<https://pldb.io/concepts/w.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wa-lang](<https://pldb.io/concepts/wa.html>) | pl | 62 | Analogy | 3–100 | messages or threads | Ada, Go, Objective-C |
| [wah](<https://pldb.io/concepts/wah.html>) | pl | 38 | Relative | Unknown | — | WebAssembly |
| [walt](<https://pldb.io/concepts/walt.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wart](<https://pldb.io/concepts/wart.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wasp](<https://pldb.io/concepts/wasp-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Watcom](<https://pldb.io/concepts/watcom.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Water](<https://pldb.io/concepts/water.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WATFIV](<https://pldb.io/concepts/watfiv.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WATFOR](<https://pldb.io/concepts/watfor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [wats](<https://pldb.io/concepts/wats.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wax](<https://pldb.io/concepts/wax.html>) | pl | 35 | Baseline | 6–100 | structs, generics or macros | Insufficient individual evidence |
| [WCL](<https://pldb.io/concepts/wcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WCPS](<https://pldb.io/concepts/wcps.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WDDX](<https://pldb.io/concepts/wddx.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WDL](<https://pldb.io/concepts/wdl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WebAssembly Text Format](<https://pldb.io/concepts/wast.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WebDNA](<https://pldb.io/concepts/webdna.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WebL](<https://pldb.io/concepts/webl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [webql](<https://pldb.io/concepts/webql.html>) | queryLanguage | 8 | Analogy | Unknown | — | jq |
| [weebasic](<https://pldb.io/concepts/weebasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [wescheme](<https://pldb.io/concepts/wescheme.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WFL](<https://pldb.io/concepts/work-flow-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [whack](<https://pldb.io/concepts/whack.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [whalecalf](<https://pldb.io/concepts/whalecalf.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Whiley](<https://pldb.io/concepts/whiley.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WHIRL](<https://pldb.io/concepts/whirl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Whirlwind](<https://pldb.io/concepts/whirlwind.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Winbatch](<https://pldb.io/concepts/winbatch.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WinDev](<https://pldb.io/concepts/windev.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wing](<https://pldb.io/concepts/wing.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WinWrap Basic](<https://pldb.io/concepts/winwrap-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [winxed](<https://pldb.io/concepts/winxed.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wirth syntax notation](<https://pldb.io/concepts/wirth-syntax-notation.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [wisp](<https://pldb.io/concepts/wisp.html>) | pl | 24 | Analogy | Unknown | — | Emacs Lisp, LFE |
| [wizml](<https://pldb.io/concepts/wizml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WIZOR](<https://pldb.io/concepts/wizor.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WLambda](<https://pldb.io/concepts/wlambda.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wlanguage](<https://pldb.io/concepts/wlanguage.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WML](<https://pldb.io/concepts/wml.html>) | template | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WMLScript](<https://pldb.io/concepts/wmlscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [woe](<https://pldb.io/concepts/woe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WOL](<https://pldb.io/concepts/wol.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wolontis-Bell Interpreter](<https://pldb.io/concepts/wolontis-bell-interpreter.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wonkey](<https://pldb.io/concepts/wonkey.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [woofjs](<https://pldb.io/concepts/woofjs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [world](<https://pldb.io/concepts/world.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Worst](<https://pldb.io/concepts/worst.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WRITEACOURSE](<https://pldb.io/concepts/writeacourse.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WSFN](<https://pldb.io/concepts/wsfn-programming-language.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wu](<https://pldb.io/concepts/wu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WxBasic](<https://pldb.io/concepts/wxbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [WYLBUR](<https://pldb.io/concepts/wylbur.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Wyvern](<https://pldb.io/concepts/wyvern.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [X-BASIC](<https://pldb.io/concepts/x-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [X-KLAIM](<https://pldb.io/concepts/x-klaim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [X10](<https://pldb.io/concepts/x10.html>) | pl | 35 | Baseline | 5–100 | exceptions | Insufficient individual evidence |
| [X11-Basic](<https://pldb.io/concepts/x11-basic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [x86 Assembly](<https://pldb.io/concepts/x86-assembly.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [xADL](<https://pldb.io/concepts/xadl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [xBase](<https://pldb.io/concepts/xbase.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XBase++](<https://pldb.io/concepts/xbasepp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Xbasic](<https://pldb.io/concepts/xbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XBEL](<https://pldb.io/concepts/xbel.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XBLite](<https://pldb.io/concepts/xblite.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XC](<https://pldb.io/concepts/xc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XCAS](<https://pldb.io/concepts/xcas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XCY](<https://pldb.io/concepts/xcy.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [xduce](<https://pldb.io/concepts/xduce.html>) | pl | 34 | Analogy | Unknown | — | Hack |
| [XE](<https://pldb.io/concepts/xe.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XGMML](<https://pldb.io/concepts/xgmml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [xl](<https://pldb.io/concepts/xl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XL](<https://pldb.io/concepts/xl-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XML Query Language](<https://pldb.io/concepts/xml-ql.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [XML-GL](<https://pldb.io/concepts/xml-gl.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [XMTC](<https://pldb.io/concepts/xmtc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [xodio](<https://pldb.io/concepts/xodio.html>) | visual | 10 | Analogy | Unknown | — | Scratch |
| [Xojo](<https://pldb.io/concepts/xojo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XOTcl](<https://pldb.io/concepts/xotcl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XPath](<https://pldb.io/concepts/xpath.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [XPL](<https://pldb.io/concepts/xpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XPL0](<https://pldb.io/concepts/xpl0.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XPOP](<https://pldb.io/concepts/xpop.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XProc](<https://pldb.io/concepts/xproc.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XProfan](<https://pldb.io/concepts/xprofan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XQL](<https://pldb.io/concepts/xql.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [XQL](<https://pldb.io/concepts/xql-lang.html>) | queryLanguage | 0 | Analogy | Unknown | — | Cypher Query Language, SPARQL |
| [XS](<https://pldb.io/concepts/xs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [xs](<https://pldb.io/concepts/xs-lang.html>) | pl | 19 | Analogy | Unknown | — | PostScript |
| [xsharp](<https://pldb.io/concepts/xsharp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XSIM](<https://pldb.io/concepts/xsim.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [xt3d](<https://pldb.io/concepts/xt3d.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Xtend](<https://pldb.io/concepts/xtend.html>) | pl | 38 | Analogy | 4–100 | static typing | Crystal, Elm, Gleam |
| [Xtext](<https://pldb.io/concepts/xtext.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XTRAN](<https://pldb.io/concepts/xtran.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XUML](<https://pldb.io/concepts/xuml.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Xupdate](<https://pldb.io/concepts/xupdate.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [xxl](<https://pldb.io/concepts/xxl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [XY](<https://pldb.io/concepts/xy.html>) | pl | 11 | Analogy | Unknown | — | J |
| [Y](<https://pldb.io/concepts/y.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [y-lang](<https://pldb.io/concepts/y-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yabasic](<https://pldb.io/concepts/yabasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yacas](<https://pldb.io/concepts/yacas.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yacc](<https://pldb.io/concepts/yacc.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yakou Lang](<https://pldb.io/concepts/yakou-lang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [YAP](<https://pldb.io/concepts/yap-prolog.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [YARA](<https://pldb.io/concepts/yara.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [YAWL](<https://pldb.io/concepts/yawl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ycp](<https://pldb.io/concepts/ycp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yedalog](<https://pldb.io/concepts/yedalog.html>) | queryLanguage | 4 | Analogy | Unknown | — | jq, Cypher Query Language, SPARQL |
| [Yet Another Scripting Language](<https://pldb.io/concepts/yasl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [yeti](<https://pldb.io/concepts/yeti.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yewslip](<https://pldb.io/concepts/yewslip.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [yinyang](<https://pldb.io/concepts/yinyang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [yoga](<https://pldb.io/concepts/yoga.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yoix](<https://pldb.io/concepts/yoix.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [YoptaScript](<https://pldb.io/concepts/yoptascript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yorick](<https://pldb.io/concepts/yorick.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Yul](<https://pldb.io/concepts/yul.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Z](<https://pldb.io/concepts/z.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Z](<https://pldb.io/concepts/z-expressions.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Z shell](<https://pldb.io/concepts/z-shell.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Z++](<https://pldb.io/concepts/zpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Z-flat](<https://pldb.io/concepts/z-flat.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Z-machine](<https://pldb.io/concepts/z-machine.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [z2](<https://pldb.io/concepts/z2.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [z80](<https://pldb.io/concepts/z80.html>) | assembly | 30 | Analogy | Unknown | — | Native assembly (family baseline) |
| [ZBasic](<https://pldb.io/concepts/zbasic.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ZCCS](<https://pldb.io/concepts/zccs.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zed](<https://pldb.io/concepts/zed.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zeek](<https://pldb.io/concepts/zeek.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ZENO](<https://pldb.io/concepts/zeno.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [zenscript](<https://pldb.io/concepts/zenscript.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zephir](<https://pldb.io/concepts/zephir.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [zephyr-asdl](<https://pldb.io/concepts/zephyr-asdl.html>) | grammarLanguage | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zest](<https://pldb.io/concepts/zest.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zeta](<https://pldb.io/concepts/zeta.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ZGRASS](<https://pldb.io/concepts/zgrass.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zimbu](<https://pldb.io/concepts/zimbu.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zimpl](<https://pldb.io/concepts/zimpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [zl](<https://pldb.io/concepts/zl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [zlang](<https://pldb.io/concepts/zlang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zoem](<https://pldb.io/concepts/zoem.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [zolang](<https://pldb.io/concepts/zolang.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zonnon](<https://pldb.io/concepts/zonnon.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ZOPL](<https://pldb.io/concepts/zopl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zork Implementation Language](<https://pldb.io/concepts/zil.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zot](<https://pldb.io/concepts/zot.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [ZPL](<https://pldb.io/concepts/zpl.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Zuo](<https://pldb.io/concepts/zuo.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [zz](<https://pldb.io/concepts/zz.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Ć](<https://pldb.io/concepts/cito.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [Đ](<https://pldb.io/concepts/edh.html>) | pl | 59 | Analogy | Unknown | — | F#, Ada, C# |
| [λProlog](<https://pldb.io/concepts/lambda-prolog.html>) | pl | 9 | Analogy | Unknown | — | Prolog |
| [ΜC++](<https://pldb.io/concepts/micro-cpp.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
| [文言文編程語言](<https://pldb.io/concepts/wenyan.html>) | pl | 35 | Baseline | Unknown | — | Insufficient individual evidence |
