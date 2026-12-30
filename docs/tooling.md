# Compiler, diagnostics, and tests

[Guide index](README.md)

## Everyday commands

Run these from the repository root. Replace `program.rain` with your entry
file. `bin/rain.exe` (`bin/rain-linux` on Linux, `bin/rain-macos` on macOS) without arguments prints the
complete command-line help.

| Command arguments | Purpose |
| --- | --- |
| `program.rain` | Build beside the source (intermediates go in rain's build cache) |
| `-run program.rain args` | Build into cache, reuse while unchanged, and run with forwarded arguments and exit code |
| `-out:build/program.exe program.rain` | Choose executable output path |
| `-build_folder:path program.rain` | Override the build cache folder for intermediates |
| `-clean [program.rain]` | Delete all build cache folders, or one program's |
| `-release program.rain` | Build the first release preset into the build cache (with debug info; omits asserts, overflow/narrowing unchecked) |
| `-publish program.rain` | Build and package the release preset into `output_folder` with notices, shipped libs, assets, and version manifest |
| `-os:ios -device program.rain` | Build an iOS app for an iPhone or iPad, not the Simulator, signed by your certificate and the app's provisioning profile (`tools/ios/signing.rain` has Xcode make them); with `-run`, install and run it on the one connected (`-device:"name"` for one of several) |
| `-bump:patch program.rain` | Bump the program declaration's `version:` (`patch`, `minor`, or `major`) |
| `-run tools/rain-upgrade.rain program.rain` | Bring a program written for an older rain (its declaration's `rain:`) up to this one, with the files and modules of its own, and its usage record; building or checking it does so by itself. One with no declaration is taken as written for 0.0.1, and given one, `program { rain: "0.1.0" }` |
| `preset=demo program.rain` | Build that preset (`mode=release`, `os=linux` and other settings pick too) |
| `-pdb` / `-rdi program.rain` | Keep `.pdb` or raddbg `.rdi` debug info (including in `-publish` or `-test`) |
| `-optimization:speed program.rain` | Compile through optimizing LLVM clang |
| `-os:linux program.rain` | Target another OS: `windows`, `linux`, `macos`, `ios`, `android`, `web` |
| `-subsystem:windows program.rain` | Override `subsystem:` (`.WINDOWS` with no console, or `.CONSOLE`) |
| `-cpu:avx2,bmi2 program.rain` | Require extra CPU features (checked at startup) |
| `-modules:path program.rain` | Add a module search directory |
| `-notices:path program.rain` | Override `THIRD_PARTY_NOTICES.txt` or the preset's path. Use a `.txt` file, a folder for separate files, or `-notices:` for none. |
| `-set:NAME=value program.rain` | Override a constant (`Module.NAME` also works, including module parameters) |
| `-check:all program.rain` | Check conditional compilation alternatives (`-os:windows,macos` narrows systems) |
| `-check:modules program.rain` | Build with every procedure of rain's own modules checked, not only those the program uses |
| `-human program.rain` | Relax unused-local, unreachable, and `STYLE.md` layout errors to warnings while writing by hand |
| `-fixes:given program.rain` | Report `STYLE.md` errors with fixes instead of rewriting the program's files in place (`RAIN_FIXES=given` does the same) |
| `-canonical program.rain` | Print the file in `STYLE.md`'s canonical layout without building |
| `-rewrite:array_literals` / `-rewrite:for_bindings` | Rewrite legacy `⦃...⦄` array literals to `⟦...⟧` or `for _:` / `for n` loops to `for 1 <= n` in place without building |
| `-debug:program.rain` | Run under rain's Windows debugger (`-at:`, `-when:`, `-show:`, `-changes:`, `-picture:`, `-times:`, `-only:`); `-debug_server` starts the MCP debug server |
| `-capture:program.rain` | Capture a frame's draws, pixel history, shader trace, or graphics API calls (`-frame:`, `-pixel:`, `-shader`, `-api`) |
| `-usage:program.rain` | Summarize peak arena/array memory usage recorded by debug runs (`NAME.rain_usage`) |
| `-replay:recording.rrec` | Replay a `Record` recording (`-frame:N`, `-snapshot:file.png`) |
| `-lsp` | Start the Language Server Protocol server over stdio |
| `-timings program.rain` | Show compilation phase timings (always rebuilds) |
| `-errors:json program.rain` | Emit structured JSON diagnostics (`-fixes:unchecked` skips fix verification) |
| `-threads:n program.rain` | Cap worker threads used during compilation |
| `-obj program.rain` | Also emit a COFF object for a Windows build |
| `-parts:n` / `-registers:off` | Compiler diagnostics: split LLVM work into `n` parallel parts (`-optimization:speed`), or disable register allocation in rain's native backend |
| `-parse` / `-tokens` / `-ast` / `-ll` | Inspect front-end stages or emitted LLVM IR |

`-check:all` does not build an executable. It checks each preset for each OS
it targets (or only the systems named by `-os:windows,macos`), flips tested
boolean constants, tries every value of tested enum constants (excluding
module parameters), and checks combinations needed to reach remaining `#if`
branches. Unreachable conditional branches are errors.

The remaining-branch search is bounded: more than 64 combinations is an
error. A branch of polymorphic code that no instantiated copy selects is also
an error. Ordinary `if` already checks both branches, including on constant
conditions; `-check:all` explores the alternatives hidden by `#if`.

An ordinary build checks all of the program's own code, and all of any
module of its own, but only the procedures it uses of the modules that come
with rain, which have their own tests. A change to one of those modules is
checked whole by `-test:Name`, `-check:all`, or `-check:modules`.

## Debugging, profiling, and benchmarks

### Debug information and native debugger

- **Windows:** debug builds write a standard `.pdb` beside the executable
  (Visual Studio, WinDbg, raddbg); `-rdi` writes raddbg's `.rdi` instead.
- **Linux:** DWARF debug info embedded in the ELF binary (gdb, lldb, perf).
- **macOS:** DWARF `.dSYM` bundle beside the executable where `dsymutil` is
  available (lldb, Instruments).

`-release` builds keep debug info in the build cache; `-publish` and `-test`
omit it unless `-pdb` or `-rdi` is passed.

On **Windows**, `rain -debug:` builds (or accepts an `.exe`) and runs the
program under rain's own scriptable debugger:

```powershell
.\bin\rain.exe -debug:game.rain -at:world.rain:120 -show:player.pos,enemies.count
.\bin\rain.exe -debug:game.rain -at:world.rain:120 "-when:count > 10" -times:5 -- --level 2
.\bin\rain.exe -debug:game.rain -only:parses_numbers -at:parser.rain:48
.\bin\rain.exe -debug:game.rain -at:render.rain:90 -picture:frame.png
```

Use `-at:file.rain:line` (or procedure name) to set breakpoints, `-when:` for a
condition, `-show:` to print specific expressions (omit `-show:` for every
local), `-changes:expr` to watch a variable or address for writes, `-picture:`
to save a window/canvas screenshot at the stop, `-times:n` / `-timeout:s` to
bound stops and runtime, and `-only:name` to debug a single `#test`. Pass the
program's own arguments after `--`. `rain -debug_server` runs the interactive
MCP debugger (`raindbg`) over stdio for agent sessions.

### Frame capture and replay

For graphics programs using `Draw` (or graphics APIs directly), `-capture:`
builds with `Frame_Capture` enabled and inspects a single frame:

```powershell
.\bin\rain.exe -capture:game.rain -frame:60
.\bin\rain.exe -capture:game.rain -frame:60 -pixel:410,220 -shader
.\bin\rain.exe -capture:game.rain -frame:60 -draw:14 -picture:draw14.png
.\bin\rain.exe -capture:game.rain -frame:60 -api:draws
```

`-pixel:x,y` (optionally with `-canvas:n`) traces every draw that wrote that
pixel, `-shader` steps the rain shader that produced it, `-draw:n` with
`-picture:` saves the canvas after draw `n`, and `-api` / `-api:draws` logs the
underlying graphics API calls.

For games using the `Record` module, `-replay:` replays a `.rrec` recording:

```powershell
.\bin\rain.exe -replay:game-20261223-101500.rrec -frame:120 -snapshot:frame120.png
```

### CPU and frame profiling

`-profile` builds and runs a program on **Windows, Linux, macOS, and iOS** (in
the Simulator), sampling every thread without instrumentation. It reports each procedure's own
time and inclusive time, hot source lines, and common call paths:

```powershell
.\bin\rain.exe -profile program.rain args
.\bin\rain.exe -profile:wall program.rain args
.\bin\rain.exe -profile:json program.rain args
.\bin\rain.exe -profile -release program.rain args
rain -profile -os:ios -seconds:20 program.rain
.\bin\rain.exe -test:program.rain -profile
.\bin\rain.exe -profile -focus:update_world program.rain
.\bin\rain.exe -profile -time:update_world,draw_scene -budget:16.6 -frame:slowest program.rain
.\bin\rain.exe -report:program.rain -focus:update_world -frame:slowest
```

An iOS app ends, and is reported, as it's left; `-seconds:n` ends a macOS or iOS
program's run after that long, and Ctrl+C ends it now.

The default profile counts CPU work; `:wall` includes waits, `:memory` tracks
allocations by call site, and `:json` emits JSON (options combine as
`-profile:wall,json,memory`). Every profile also records per-frame timings from
`heartbeat()` / `update_windows()`: pass `-time:proc1,proc2` (or
`file.rain:line`) to time specific procedures exactly, `-budget:ms` to list
frames exceeding a budget, and `-frame:N` or `-frame:slowest` for a single
frame's timeline. Reports and recordings are saved in the build folder
(`program.profile` and `program.profile.json`), so `-report:program.rain` (or a
`.profile` path) can re-analyze a recording with `-focus:`, `-budget:`, or
`-frame:` without rerunning. Subsequent runs compare against the previous report
and highlight changes beyond sampling error (`-compare:old.profile.json` chooses
another baseline). `-focus:` treats the named procedures or filenames as 100%
and shows callers.

### Benchmarks

Mark a procedure `#benchmark` beside the code it measures, just like `#test`:

```powershell
.\bin\rain.exe -bench:program.rain -release
.\bin\rain.exe -bench:Array -release sort
```

Each benchmark runs on its own, warms up, then runs for about a second,
reporting median, middle half, and fastest time — and judging whether it
changed since the last run (factoring out uniform machine-speed shifts).
`-test` never runs benchmarks. Always time with `-release`.

### Finding what holds memory

When a program's memory keeps growing, ask where it was allocated:
`-profile:memory` records allocations by call site (each `[..]` array, arena,
or place, its callers, count, committed bytes, arena, and growth rate), sorting
what kept growing to the end first:

```powershell
.\bin\rain.exe -profile:memory program.rain args
```

```text
kept growing while it ran (most of what it made still held, and still being made as it ended):
  165 [..] arrays from src/overlay.rain:763 in draw_overlay, in the global arena: all still held, 10.3 MB committed (64 KB each), 10.3 GB of address space; 27 a second
    called from src/overlay.rain:182 in run_panel
```

For long-running programs, every rain program publishes live memory counters
(on Windows, Linux, and macOS). `rain -watch` lists running rain programs,
`rain -watch:<name or pid>` streams counters every second, `-seconds:n` prints
a growth summary, and `-watch:name,json` outputs JSON. Build with
`-memory_sites` (or `memory_sites: true` in the program declaration) so the
summary attributes growth to exact call sites:

```powershell
.\bin\rain.exe -memory_sites program.rain
.\program.exe
.\bin\rain.exe -watch:program -seconds:30
```

Headless loops call `heartbeat()` once per iteration (Window's
`update_windows` calls it automatically) so `-watch` tracks turns and hang
detection knows the loop is alive. A wait for the user where the loop doesn't
turn goes in `with heartbeat_paused() { ... }`, so it isn't taken for a hang.

Every debug run also records peak arena and growing-array usage in
`NAME.rain_usage` in the build folder (disable with `record_usage: false` in
the program declaration). Run `rain -usage:program.rain` to see what each arena
and `[..]` site actually used across runs when choosing `global_reserve`,
`scratch_reserve`, or `arena(size:)` bounds.

### Crash and hang dumps

Debug builds on **Windows and macOS** write a dump beside the executable on a
fatal fault, crash, or hang (10 seconds without a `heartbeat()`), keeping the
newest 5 dumps. Configure with `dumps: .SMALL` / `.FULL` / `.NONE` and
`hang_seconds:` in the program declaration (release builds default to `.NONE`
and `0`); `RAIN_DUMPS=none` disables dumps in the environment.

A program writes a dump itself, and goes on, with `dump_program("the device was
lost: «os_error»")` (false where none is written): for what it finds wrong and no
fault says, as `main` failing writes none.

Inspect a dump directly with the compiler (stack traces and locals):

```powershell
.\bin\rain.exe -dump:program.rain
```

## Ask the compiler

Queries check the program without building it. Unrelated errors elsewhere do
not prevent the requested answer. Positions use 1-based `line:column`:

```powershell
.\bin\rain.exe -query:type program.rain:12:9
.\bin\rain.exe -query:declared program.rain:12:9
.\bin\rain.exe -query:references program.rain:12:9
.\bin\rain.exe -query:overloads program.rain:12:9
.\bin\rain.exe -query:effects program.rain:12:9
.\bin\rain.exe -query:arena program.rain:12:9
.\bin\rain.exe -query:modules
.\bin\rain.exe -query:modules png
.\bin\rain.exe -query:module Unicode
.\bin\rain.exe -query:module String.split
.\bin\rain.exe -query:module Draw program.rain
.\bin\rain.exe -query:build_folder program.rain
.\bin\rain.exe -query:notices program.rain
.\bin\rain.exe -query:shipped program.rain
.\bin\rain.exe -query:catalog program.rain
.\bin\rain.exe -query:directives
```

- `type`, `declared`, `references`, `overloads`, `effects`, `arena`: inspect
  types, definitions, all references, overload resolution, purity/side effects,
  and arena lifetime/leak reasoning.
- `modules`: list every module an `#import` finds, a line each with what it's
  for, or those whose name or description holds each word given.
- `module`: print a module's public interface (optionally one declaration, or
  configured as `program.rain` imports it).
- `build_folder`, `notices`, `shipped`: inspect cache path, third-party
  notices (`#notice`), and `#shared_library` files shipped with the build.
- `catalog`, `directives`: emit a JSON catalog of every declaration in the
  program, or list all `#` compiler directives.

## Language server (`rain -lsp`)

`rain -lsp` speaks the Language Server Protocol over stdio, providing live
diagnostics (with related notes and verified quick fixes), go-to-definition,
hover types/docs, find-references, and semantic tokens. Configure your editor's LSP client to run `rain -lsp` for `.rain` files.

## Read diagnostics

Fix the first error first: later messages may be consequences. Each error
gives the location, relevant names and types, the broken rule, and the remedy.
Notes connect related declarations or polymorphic instantiations.

`fix:` is a compiler-verified edit that clears its error without introducing
another. `likely fix:` proposes a plausible edit whose true cause may lie
elsewhere. Compile again after applying either.

For `STYLE.md` layout and shape rules with a certain fix, `rain` rewrites the
program's own files in place by default, prints which lines changed, and
rechecks automatically. Pass `-fixes:given` (or set `RAIN_FIXES=given`) to
report those style fixes as diagnostics without editing files, or `-human` to
treat them as warnings.

`-errors:json` outputs one JSON object per line with `kind` (`error`, `note`,
or `fix`) and location fields. Fix records include `remove`, `insert`, and
`certain`.

## Testing

Put a `#test` procedure beside the code it tests:

<!-- rain-example: declarations -->
```rain
square :: (n: i64 -> i64) { return n * n }

squares :: () #test {
    assert(square(12) == 144)
}
```

Alternatively place tests in a companion `program.tests.rain` beside
`program.rain`. The compiler discovers it during `-test` (do not `#include`
it); it can access private declarations and hold test-only helpers. Normal
builds ignore `#test` procedures and `*.tests.rain` files.

```powershell
.\bin\rain.exe -test:docs/examples/tour.rain
.\bin\rain.exe -test:Regex
```

File and module tests run each test independently. Pure tests run in the
compiler's interpreter (`-tests_as_built` forces running them as compiled
binaries); impure tests run as programs. A pure test with parameters gets
generated inputs, and any failing case is shrunk to a minimal counterexample:

<!-- rain-example: declarations -->
```rain
identity :: (value: i64 -> i64) { return value }

preserves :: (value: i64) #test {
    assert(identity(value) == value)
}
```

`#test(.BOUNDS)` passes only when the expected fault occurs. Ordinary fail
states are tested with normal `if` handling and `assert`.

Folder test suites (`-test:folder`) run standalone programs with header
comments: `// expect: 42` (exit code), `// output: text`, `// expect error:
...`, `// input: ...`, `// os: windows macos` (one or more OSes),
`// architecture: x64` (skipped on arm64), and `// needs: ...` (required
file/folder).

| Test option | Effect |
| --- | --- |
| `-passes` | List passing tests as well as failures and skips |
| `-only:a,b` | Select names containing either substring |
| `-rerun` | Rerun folder tests even when unchanged |
| `-results:json` | Emit one JSON object per test, followed by a summary |
| `-jobs:n` | Set parallel test workers (default: CPU count, up to 16) |
| `-timeout:s` | Limit each test's runtime (default: 60 seconds) |
| `-cases:n` | Set generated input count for parameterized tests (default: 100) |
| `-coverage` | With a file/module test, list statements no test ran |
| `-tests_as_built` | Run pure `#test` procedures as compiled programs |
| `-optimization:speed` | Run tests through LLVM |
| `-os:linux` | Build Linux tests and run through WSL |
| `-os:android` | Build Android tests and run on a connected device or emulator (`RAIN_ANDROID_EMULATOR` selects/starts an AVD) |
| `RAIN_BROWSER=player` | In the environment, with `-run -os:web`: a windowed program plays in a window of rain's own player (`tools/wasm/play.rain`), not in the browser (Windows and Linux; its WebGPU drawn by Vulkan 1.3) |
| `-in_browser` | With `-test:file.rain -os:web`, run tests in a headless browser (`RAIN_BROWSER` selects the executable) instead of by rain's own runner |
| `-update` | With a folder, rewrite `// output:` and `// expect:` from actual runs |

Use `-update` only after confirming the new behavior is intended.

