# 'rain documentation

This guide introduces writing and running 'rain programs.

| Read | For |
| --- | --- |
| [Tutorial](tutorial.md) | Learn modern 'rain step by step by building an expense analyzer (`ledger`) |
| [Follow-on tutorial](tutorial-memory-threads.md) | Master growing arrays, arenas, pools, channels, and shared snapshots |
| [Getting started](getting-started.md) | Installation, a first program, arguments, presets, and cross-platform builds |
| [Starting a project](new-project.md) | For agents: what to read before writing code, choosing modules, and a new project's files |
| [Language](language.md) | Syntax, types, control flow, procedures, fail states, and compile-time code |
| [Advanced features](advanced.md) | Variadics, interfaces, operators, `#swizzles`, iterators, reflection, and C interop |
| [Faults](faults.md) | Defined results, handlers, build policies, and assertions |
| [Memory and concurrency](memory.md) | Allocation, lifetimes, pools, threads, channels, and published data |
| [Modules](modules.md) | Imports, interfaces, and standard library recipes |
| [Tooling](tooling.md) | Queries, diagnostics, LSP, profiling, benchmarks, tests, and compiler development |
| [Language comparison](language-comparison.md) | Semantic comparison of 'rain against 156 scored languages and the PLDB catalog |

Complete runnable examples live in [examples/](examples/). Code fragments
elsewhere illustrate the surrounding topic and may need enclosing declarations
or imports. Most leave out a program's first line, which says the version of
rain it's written for, `program { rain: "0.1.0" }`: rain adds it to the file as
it first builds it. Commands assume PowerShell in the repository root and `bin/rain.exe`. On Linux use `./bin/rain-linux`, on macOS use `./bin/rain-macos`, with forward slashes, and
executable names without `.exe`; see [getting started](getting-started.md).

## Run the examples

```powershell
.\bin\rain.exe -run docs/examples/hello.rain
.\bin\rain.exe -run docs/examples/tour.rain
.\bin\rain.exe -run docs/examples/read_file.rain README.md
.\bin\rain.exe -run docs/examples/ledger.rain docs/examples/expenses.txt
.\bin\rain.exe -test:docs/examples/tour.rain
.\bin\rain.exe -test:docs/examples/ledger.rain
```

`-run` compiles into rain's build cache so nothing is written beside the
source files. The tour counts words, loops a number of times, handles a fail
state, and joins a worker thread, printing `rain: 2`, `sun: 1`, `cheers: 3`,
`quotient: 4`, and `square: 144`. The file example prints the requested file or
reports a usage or read error. The ledger example summarizes the sample
expenses file by category.

## Check every example

```powershell
.\docs\check-examples.ps1
# Additional LLVM check when preparing a release:
.\docs\check-examples.ps1 -Optimization speed
```

The checker compiles every `rain` fence in the repository README and these
guides, plus every `.rain` file in `docs/examples/`, under the compiler's
default strict `STYLE.md` checks. It also runs their `#test` procedures.
LLVM's clang is needed for `-Optimization speed`.

Fences marked with an HTML `rain-example` comment specify their context:
complete program, declarations with an empty entry point, or statements in
`main` with Console imported. The checker adds the line that says a program's
version of rain, `program { rain: "0.1.0" }`, where a fence leaves it out. The failure-handling fragment uses the
preceding `divide` declaration; the module example gets a small importing
program. The tutorial's test block pairs with the tutorial's preceding ledger
program. Generic examples are instantiated. Missing context annotations fail
the check. Generated sources and executables stay under
`build/documentation-examples/`; the Markdown code is the source of truth.

The checker compiles programs without running their `main` procedures, so
argument-taking examples do not need fabricated command lines. Run the
examples above to exercise them. Compile checks do not certify unsafe
pointer behavior or every possible input.

For exact API signatures, ask the compiler:

```powershell
.\bin\rain.exe -query:module String
```

For conventions, read [STYLE.md](../STYLE.md). For a compact working reference
for creating, building, testing, and debugging 'rain projects, read
[AGENTS.md](../AGENTS.md).
