# 'rain

'rain is a statically typed systems language that compiles ahead of time to
native x64 (Windows, Linux), arm64 (macOS, iOS, Android), and WebAssembly
(`-os:web`) code. It is designed for AI agents to write: explicit types, checked
failure handling, enforced canonical layout, and compiler diagnostics that
explain the rule and suggest verified edits.

The language and compiler are under active development. Language rules,
interfaces, and diagnostic formats may change.

<!-- rain-example: program -->
```rain
program { rain: "0.1.0" }


#import Console

main :: () {
    echo("Greetings, programs!")
}
```

Release version: 0.1.0

## Install and run

This repository contains prebuilt release compiler binaries for Windows (x64),
Linux (x64), and macOS (Apple Silicon arm64). Clone or download it, keeping
`bin/`, `modules/`, and `tools/` in their existing folders. No compiler build
is needed. From this folder, run:

```powershell
# Windows
.\bin\rain.exe -run docs/examples/hello.rain
```

```sh
# Linux (x64, glibc 2.34 or newer)
./bin/rain-linux -run docs/examples/hello.rain

# macOS (Apple Silicon)
./bin/rain-macos -run docs/examples/hello.rain
```

On a Mac, `git clone` is the simplest way to get it. macOS marks what a browser
downloads, and blocks the compiler from a ZIP downloaded in one, as Apple hasn't
notarized it: in a terminal it seems to hang, with no message. If you trust the
copy you have, take the mark off before running it, from inside this folder:
`xattr -dr com.apple.quarantine .`

To put `'rain` on your PATH and build [nephos](nephos/README.md) (on Windows
and Linux) automatically, run the included installer from this folder (`-dry-run` previews,
`-uninstall` undoes the PATH change):

```powershell
# Windows: builds bin/nephos.exe and adds bin/ to user PATH
.\bin\rain.exe -run tools/install.rain
```

```sh
# Linux: builds bin/nephos and links ~/.local/bin/rain to bin/rain-linux
# (-associate puts nephos in your desktop's programs, and opens .rain files with it)
./bin/rain-linux -run tools/install.rain
```

On Linux, if `~/.local/bin/rain` points to a different installation, run
its installer with `-uninstall` first. Other files and links are left alone.

On Windows, nephos is built to draw with Vulkan 1.3, or with Direct3D 11 where
this computer's graphics haven't it (`-renderer:d3d11` or `-renderer:vulkan`
chooses). On Linux it draws with OpenGL 3.3. The installer writes
`bin/THIRD_PARTY_NOTICES.txt` alongside nephos. Keep them together when distributing the executable.
The notices for the whole release are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Or add the `bin` folder to PATH yourself to run the compiler from other folders. On
Windows and Linux (x64), the default native backend needs no LLVM installation
(including cross-compiling `-os:linux` from Windows or `-os:windows` from
Linux). For `-optimization:speed`, `-os:macos`, `-os:android` (Android NDK),
or `-os:web`, install LLVM's clang (on PATH, at `C:\LLVM\bin\clang.exe`, or
set `RAIN_CLANG` to its full path).

Standard module tests and documentation examples are included. For an
agent-oriented working guide (creating projects, querying modules, testing,
debugging, profiling, and publishing), see [AGENTS.md](AGENTS.md).

## What the language provides

'rain is designed around an **agent writes, human reads** workflow: give the
agent fast, mechanical feedback that converges on working code, and give the
human clean, explicit code whose behavior can be verified by reading it. Ordered
from most impactful first:

- **Diagnostics with compiler-verified edits.** Every error states the
  location, names, types, broken rule, and remedy, with notes linking related
  declarations or polymorphic instantiations. Suggested fixes are checked by
  rechecking the program — distinguishing verified `fix:` edits from `likely
  fix:` hints — and `-errors:json` emits structured edits directly for agent
  loops.
- **Enforced canonical style and zero-slop checks.** The compiler holds code to
  [STYLE.md](STYLE.md)'s layout, laying out the program's own files itself as it
  compiles them (`-human` leaves them alone, when writing by hand), and rejects unused locals, unreachable code, trailing
  whitespace, stale backticked names in comments, and long `if`/`else if` chains
  over constants. Agent diffs stay small, uniform, and free of dead code or
  formatting churn for human reviewers.
- **Explicit, local contracts on every signature.** Reading a procedure
  signature tells a human (and an agent) what it can change and how it can fail:
  expected `[fail_states]` must be handled at every call (no hidden exceptions),
  writable `*` parameters and `[] *T` views are marked explicitly (locals and
  parameters are immutable by default), `#pure`, `#kept`, and `#any_thread` are
  checked promises, and name shadowing is disallowed.
- **Discoverable module interfaces, non-blocking queries, and a review-first IDE.**
  Every module opens with a self-contained `Name :: module { ... }` public block,
  readable directly via `-query:module` so an agent never has to guess APIs or
  read whole implementations. Queries (`type`, `declared`, `references`,
  `overloads`, `effects`, `arena`, `catalog`, `notices`, `shipped`) check
  without building and answer even when unrelated errors exist elsewhere.
  'rain ships [nephos](nephos/README.md) — a native compiler-backed IDE whose
  default mode is **reviewing code rather than writing it** (click syntax
  regions to send capsules to the integrated Agent panel over MCP, and view
  code in your preferred reading style while keeping canonical style on disk) —
  alongside `rain -lsp` for other editors.
- **Exhaustive switches, tagged unions, and narrowed types.** Closed enums and
  unions require every case to be named with no silent fallthrough or catch-all
  default (unless explicitly `#partial`), and narrowed enums/unions encode valid
  subsets directly in the type. Adding a variant forces the agent to update
  every affected branch before the code compiles.
- **Checked memory lifetimes without borrow-checker ceremony.** Explicit arenas
  (`global`, `scratch`, `arena()`, `with scratch.rewind()`) make allocation
  lifetimes obvious to a human reader, while region analysis stops dangling
  views across calls and leak checks catch temporaries left in longer-lived
  arenas. Growing arrays keep stable element addresses, and `Pool⟨T⟩` detects
  stale handles.
- **Compile-time thread safety.** Worker procedures are checked transitively
  against touching main-thread globals, `#any_thread` enforces callback safety,
  `Channel⟨T⟩` transfers arena ownership zero-copy (with blocking `wait` and
  closing channels), `Published⟨T⟩` provides lock-free shared snapshots, and
  joining propagates worker fail states.
- **Tests, property shrinking, coverage, and benchmarks beside the code.**
  `#test` procedures and companion `*.tests.rain` files live next to the code
  (excluded from normal builds). Pure parameterized tests generate inputs and
  shrink failures to minimal cases; `#test(.BOUNDS)` tests fault paths,
  `-coverage` reveals untested statements, and `#benchmark` (`-bench:`) tracks
  real performance changes across runs.
- **Exhaustive cross-configuration checking (`-check:all`).** Ordinary `if`
  checks both branches even on constant conditions, while `#if` selects
  platform or configuration code. `-check:all` checks every preset, target OS,
  and `#if` branch combination — stopping an agent from silently breaking
  another platform or build mode.
- **Separated runtime faults, profiling, memory watch, debugger, and dumps.**
  Programming faults (bounds, divide-by-zero, overflow, failed asserts,
  `unreachable`) are distinct from fail states and report source locations and
  operand values under explicit build policies. Built-in `-profile` (CPU, wall,
  per-frame timelines, `-profile:memory`), `-watch`, `-usage:`, `-dump:`,
  `-capture:` (draw/pixel/shader inspection), and `-replay:` give objective
  evidence instead of guesswork, and `rain -debug` (Windows) prints locals at
  any line or steps through a program for an agent over MCP (`-debug_server`).
- **Declarative builds, compile-time reflection, and a broad standard library.**
  One `program { ... }` declaration replaces fragile build scripts (presets,
  `systems:`, icons, assets, notices, publish hooks, and cross-compilation for
  Windows, Linux, macOS, Android, and Web, with iOS built on a Mac). Reflection (`#fields_of`, `⌈ ⌋`
  notes, `#unroll`), module `interface` / `implements`, `#swizzles` math, and
  130+ queryable standard modules (`Arguments`, `Json`, `Csv`, `Xml`,
  `Data_Files`, `Regex`, `Network`, `Tls`, `Http`, `Mail`, `Secrets`, `Ssh`,
  `Peer`, `Storage`, `Window`, `Draw`, `Shader`, `Compute`, `UI`, `Audio`,
  `Camera`, `Video`, `Speech`, `Steam`, `Epic`, `Google_Play`, `Renderer_3D`,
  `Physics`, `Animation`, `WebGPU`, `Rain_Lang`) let agents write complete
  programs with minimal boilerplate and external glue.

The [language guide](docs/language.md), [memory guide](docs/memory.md), and
[compiler guide](docs/tooling.md) explain the rules and their limits.

## Language comparison

If you know one of these languages, this is what will feel familiar in 'rain,
and what won't:

| Language | What's alike | What's different |
| --- | --- | --- |
| [**Rust**](<https://doc.rust-lang.org/book/>) | Memory and thread safety checked while compiling, failures that must be handled, immutable by default, errors with fixes | A borrow checker and lifetime annotations, where 'rain has scoped arenas |
| [**Goose**](<https://aardappel.github.io/goose/>) | The direct inspiration for 'rain's memory model: scoped regions, references checked at each call, growing arrays that never move | Optionals and non-local returns, where 'rain declares fail states in the signature |
| [**Zig**](<https://ziglang.org/documentation/0.15.2/>) | Explicit allocators and arenas, checked error sets, `defer`, ordinary code run while compiling, building for other systems | References that outlive an arena, and memory leaked in one, aren't checked while compiling |
| [**Odin**](<https://odin-lang.org/docs/overview/>) | The closest day-to-day feel, with Jai: `::` and `:=`, allocators, slices, distinct types, a broad standard library | An error a call gives back needn't be handled, and arenas aren't checked |
| [**Jai**](<https://www.youtube.com/watch?v=Wp9XD5FKZ2c>) | Whole programs built quickly from scratch, `::` and `:=`, scratch storage, `#if` and code run while compiling, no exceptions | No declared fail states, and no checks of regions, leaks or threads |
| [**Go**](<https://go.dev/ref/spec>) | Code made to be read, one enforced layout, explicit errors, `defer`, channels | Garbage collected, and what's sent on a channel can still be shared |
| [**C**](<https://www.iso-9899.info/wiki/The_Standard>) | Plain structs and memory layout, storage the caller controls, calling C directly | Undefined behaviour, where 'rain has checks and defined faults |

[docs/language-comparison.md](docs/language-comparison.md) compares many more
languages, with the method and the weights behind its scores.

## Documentation

New to 'rain? Start with the [hands-on tutorial](docs/tutorial.md), which
builds a command-line expense analyzer (`ledger`) step by step using modern
'rain idioms. Then continue with
[arenas, pools, and concurrency](docs/tutorial-memory-threads.md) to master
growing collections, arena lifetimes, channels, and shared snapshots.

The [documentation guide](docs/README.md) also includes:

1. [Getting started](docs/getting-started.md): installation, first programs,
   program declarations, and cross-platform builds.
2. [Language guide](docs/language.md): values, types, control flow, procedures,
   fail states, and compile-time code.
3. [Memory and concurrency](docs/memory.md): views, arenas, regions, pools,
   threads, channels, and published data.
4. [Standard modules](docs/modules.md): finding APIs and common recipes.
5. [Compiler and tests](docs/tooling.md): options, queries, diagnostics,
   profiling, benchmarks, testing, and contributing compiler changes.

The [advanced guide](docs/advanced.md) covers variadics, interfaces, iterators,
operators, `#swizzles`, reflection, and C interoperability;
[faults](docs/faults.md) explains handlers and defined results.

[STYLE.md](STYLE.md) gives 'rain's canonical coding conventions, and
[AGENTS.md](AGENTS.md) is a compact working reference for agents.

[LICENSE](LICENSE) is 'rain's own licence, and
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) has those of others' work in
this release.

[TRADEMARKS.md](TRADEMARKS.md) says how the name 'rain and its logo may be used.

## Release contents

| Path | Contents |
| --- | --- |
| `bin/rain.exe` | Optimized Windows x64 compiler |
| `bin/rain-linux` | Optimized Linux x64 compiler |
| `bin/rain-macos` | Optimized macOS arm64 compiler |
| `modules/` | Runtime, standard library, and module tests |
| `nephos/` | Source for [nephos](nephos/README.md), 'rain's native review-first IDE (built by `tools/install.rain` or `-publish nephos/nephos.rain`) |
| `tools/install.rain` | User installer: builds `nephos` (Windows and Linux) and adds `'rain` to PATH |
| `tools/rain-upgrade.rain` | Automatic version upgrader invoked by the compiler |
| `tools/wasm/run.rain` | Runs web console programs and tests, invoked by the compiler |
| `tools/wasm/play.rain` | Plays a web program (a `.wasm`) in a window, with no browser |
| `tools/steam/`, `tools/epic/` | Copy each SDK's libraries, which you download yourself, into its module |
| `tools/google_play/` | Fetches Google's libraries for the `Google_Play` module, and makes what an app that uses it carries |
| `tools/android/key.rain`, `tools/ios/signing.rain` | Make what a published Android app, or an iPhone or iPad app, is signed by |
| `tools/icons/`, `tools/katago/`, `tools/mail/` | Find and fetch icons, fetch KataGo's networks, and set up Mail's sign-in |
| `docs/` | Tutorials, reference guides, and checked examples |
| `AGENTS.md` | Agent reference for creating, building, testing, and debugging 'rain projects |
| `STYLE.md` | Enforced canonical coding style |
| `LICENSE` | Apache License 2.0 with LLVM Exception |
| `THIRD_PARTY_NOTICES.md` | Others' work in this release, and their licences |
| `TRADEMARKS.md` | How the name 'rain and its logo may be used |
| `third_party/` | The compilers' and Raylib's licences as they came, and Unicode's test data |
| `release-manifest.json` | Source revision and packaged file hashes |
| `VERSION` | Release version |
| `CHANGELOG.md` | Changes in each released version |

To run a module's tests, use `bin/rain.exe -test:Module` (or `./bin/rain-linux`
/ `./bin/rain-macos`), replacing `Module` with its name. Source files use UTF-8
and LF line endings.

