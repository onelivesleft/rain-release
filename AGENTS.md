# Working with 'rain

'rain is a statically typed systems language designed for AI agents to write
and humans to read. This file is a practical reference for creating, building,
testing, debugging, and shipping 'rain programs with this release.

For tutorials and full guides, see [docs/README.md](docs/README.md). For
canonical formatting and style rules, see [STYLE.md](STYLE.md).

## Compiler binaries and layout

Keep `bin/`, `modules/`, and `tools/` together in this folder: the compiler
locates its standard library in `../modules` and its upgrader in
`../tools/rain-upgrade.rain` relative to the executable.

| Platform | Binary |
| --- | --- |
| Windows (x64) | `bin/rain.exe` |
| Linux (x64, glibc 2.34 or newer) | `bin/rain-linux` |
| macOS (Apple Silicon arm64) | `bin/rain-macos` |

In the commands below, `rain` means your platform's binary (`bin/rain.exe`,
`./bin/rain-linux`, or `./bin/rain-macos`). Run `rain` with no arguments for
complete command-line help.

Run `rain -run tools/install.rain` from this folder to put `rain` on your user
PATH and (on Windows) build [nephos](nephos/README.md) (`bin/nephos.exe`) from
its bundled source in `nephos/`. Pass `-dry-run` to preview or `-uninstall` to
undo.

## Creating a project

Starting a project, follow [docs/new-project.md](docs/new-project.md): it has you
read the list of every module, then the interfaces of those that might serve,
before writing any code. This section is what a project's files hold.

Every `.rain` file must be **UTF-8 with LF line endings** (CR is a compile
error).

A typical project layout:

```text
my_app/
  src/
    main.rain
    world.rain
    modules/             # optional project-local modules, beside main.rain
      My_Module/
        My_Module.rain
  assets/                # optional assets (read via File.read_asset)
```

Start the entry file with a `program` declaration (only comments may appear
before it; `#import`s and `#include`s go after it):

<!-- rain-example: program -->
```rain
My_App :: program {
    rain: "0.1.0"
    version: "0.1.0"
    output_folder: "../bin/"
    assets: "../assets/"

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

Options :: struct {
    name: string = "world" ⌈help: "who to greet"⌋
}

main :: (args: [] string) [usage: string] {
    if options := args.parse(Options) {
        echo("Hello, «options.name», from «#program.name» «#program.version»!")
    }
    else if help {
        write(help)
    }
    else if bad_arguments {
        fail: usage = bad_arguments
    }
}
```

Its paths (`output_folder:`, `assets:`, `icon:`) start from the folder
`main.rain` is in. Run it with `rain -run src/main.rain -name:Ann`.

Key rules for `program` declarations:
- `rain: "0.1.0"` is required first. It records the 'rain version the program
  targets; future compilers automatically run `tools/rain-upgrade.rain` to
  bring older programs forward (their included files and own modules too).
  One with no declaration is taken as written for 0.0.1: it's upgraded if it
  is, and given the line that says so.
- A script needs no more than `program { rain: "0.1.0" }`: a declaration with
  no name, whose program takes its file's. Publishing one needs a name.
- Keep `debug` first with default `.NONE` optimization for fast native rebuilds
  on Windows and Linux; put `optimization: .SPEED` (LLVM) in `release`.
- A declaration with no presets has `debug` and `release`.
- Use `subsystem: .WINDOWS` for GUI apps without a console, `systems: .WINDOWS
  | .LINUX` to declare supported targets, `icon: "app.ico"` for app icons,
  `identifier: "com.example.app"` for macOS/iOS/Linux/Android
  packaging,
  `before_publish:` / `after_publish:` for helper `.rain` hooks (passed
  `-preset:`, `-os:`, `-mode:`, `-output_folder:`, `-build_folder:`,
  `-executable:`, `-version:`), and capitalised names (e.g. `DEMO: true` or
  `Draw.RENDERER: .GL`) for preset constant overrides.
- Inspect build settings via `#program.*` (`name`, `identifier`, `version`,
  `preset` of `Build_Preset`, `mode`, `os`, `architecture`, `cpu`,
  `optimization`, `subsystem`, `executable`, `output_folder`, `build_folder`,
  `assets_folder`, `notices`, `faults.<kind>`, and the `*_reserve` /
  `reuse_limit` values).
- `#include "world.rain"` adds a file (relative to the current file) to the
  same module. `#import Name` imports a module from the `modules/`
  beside the entry file, any `-modules:<dir>`, or the compiler's `modules/`.
  Parameterized modules declare `Name :: module(PARAM: Type = default) { ... }`
  and are configured via `#import Name(PARAM: val)`.

## Discovering standard modules

Do not guess module APIs or read entire module implementations when you only
need signatures. Ask the compiler directly:

```sh
rain -query:modules                 # list every module, a line each: read it all when starting a project
rain -query:modules png             # search modules by keyword (json, csv, zip, http, ...)
rain -query:module String           # print String's complete public interface
rain -query:module String.split     # print one declaration's interface
rain -query:module Draw main.rain   # show Draw's interface as main.rain imports it
rain -query:directives              # list every # directive and where it goes
```

[docs/modules.md](docs/modules.md) has them by subject, with how the everyday
ones are used.

A few modules need something fetched first. Run each tool from this release's
folder:

- `Steam` and `Epic`: download the vendor's SDK yourself (its licence doesn't
  let it be included) into the folder the tool's first lines name, then run
  `rain -run tools/steam/steam.rain` or `rain -run tools/epic/epic.rain`.
- `Google_Play`: `rain -run tools/google_play/google_play.rain` fetches
  Google's libraries (doing so is agreeing to their licences, which
  `tools/google_play/libraries.json` lists) and makes what an app that uses the
  module carries. It needs the Android SDK and a JDK (Android Studio has both).
- `Icons`: `rain -run tools/icons/icons.rain update src/main.rain` (and `find
  go back` in place of `update` finds an icon by what it means or shows).
- `KataGo`'s networks: `rain -run tools/katago/katago.rain strongest`.
- `Mail`'s sign-in, the user's to do, once: `rain -run tools/mail/setup.rain`.

So does an app that's signed:

- An Android app that's published: `rain -run tools/android/key.rain make
  com.example.app` makes its key, once, for the user to back up and keep secret.
- An iPhone or iPad app for a device, on a Mac: `rain -run
  tools/ios/signing.rain make com.example.app` has Xcode make its certificate and
  profile, on the user's Apple account.

## Building, running, and publishing

```sh
rain -run src/main.rain arg1 arg2     # build in cache (reused if unchanged) & run
rain src/main.rain                    # build debug exe + debug info beside source
rain -out:build/app.exe src/main.rain # choose executable output path
rain preset=release src/main.rain     # build a named preset (or mode=release, os=linux)
rain -release -run src/main.rain      # build & run release preset in build cache
rain -publish src/main.rain           # package release into output_folder (+ notices, assets, manifest)
rain -bump:patch src/main.rain        # bump version: (patch, minor, or major) before republishing
rain -clean [src/main.rain]           # clear cached build artifacts
rain -query:build_folder src/main.rain
```

- **Default native backend (Windows & Linux x64):** fast clean full builds with
  no LLVM installation required.
- **LLVM targets:** `-optimization:speed`, `-os:macos`, `-os:android` (Android
  NDK), and `-os:web` (WebAssembly + `wasm-ld`) compile through clang (on PATH,
  `C:\LLVM\bin\clang.exe`, or `RAIN_CLANG`).
- **iOS (`-os:ios`):** on a Mac with Xcode alone. An app is for the Simulator,
  where `-run` starts it, or with `-device` for an iPhone or iPad; `-publish`
  writes an `.ipa`.
- **Cross-compiling & overrides:** `-os:windows` works from Linux/macOS with no
  Windows SDK (ucrt included); `-os:linux` works from Windows (run via WSL);
  `-os:macos` works from Windows/Linux with no Mac. `-subsystem:windows`,
  `-cpu:avx2,bmi2`, `-faults:...`, and `-set:NAME=value` override preset
  settings from the command line.
- **Third-party notices (`#notice`):** attach `#notice MY_NOTICE` (where
  `MY_TEXT :: #data "LICENSE.txt"` and `MY_NOTICE :: Notice⦃name: "Lib", text:
  string'MY_TEXT[:]⦄`) after `#data`, `#static_library`, `#shared_library`,
  declarations, or `module #notice X { ... }`. Only reachable notices are
  carried and deduplicated: read them at runtime via `#program.notices`,
  inspect with `-query:notices src/main.rain` (and `-query:shipped` for
  `#shared_library` files), and let `-publish` write `THIRD_PARTY_NOTICES.txt`.
  Choose another `.txt` path, a folder such as `notices: "notices/"` for
  separate files, or `notices: ""` for none. The `-notices:` option overrides
  that choice. Neither setting changes `#program.notices`.

## Edit, check, and query loop

'rain's compiler is designed to give fast, exact feedback:

- **Auto-formatting & style:** The compiler enforces [STYLE.md](STYLE.md) and
  rewrites fixable layout issues in your project's files as it compiles. Pass
  `-fixes:given` (or `RAIN_FIXES=given`) to report style fixes without editing
  files, `-human` to downgrade style/unused-local errors to warnings while
  drafting by hand, or `-canonical file.rain` to print canonical formatting.
- **Diagnostics:** Fix the first error first. `fix:` is a compiler-verified
  edit (rechecked not to introduce new errors); `likely fix:` is a plausible
  suggestion. Use `-errors:json` for structured machine-readable diagnostics
  with exact spans and edits.
- **Non-blocking queries** (1-based `line:column`, work even with errors
  elsewhere in the file):

```sh
rain -query:type src/main.rain:12:9
rain -query:declared src/main.rain:12:9
rain -query:references src/main.rain:12:9
rain -query:overloads src/main.rain:12:9
rain -query:effects src/main.rain:12:9
rain -query:arena src/main.rain:12:9
rain -query:catalog src/main.rain
rain -query:directives
```

- **Cross-configuration check:** `rain -check:all src/main.rain` (optionally
  `-os:windows,linux`) type-checks every preset, target OS, and `#if` branch
  combination without linking. Run it before finishing cross-platform changes.
- **LSP:** `rain -lsp` runs the Language Server Protocol server over stdio.

## Testing and benchmarking

Write `#test` procedures beside the code they test, or in a companion
`file.tests.rain` next to `file.rain` (discovered automatically by `-test`; do
not `#include` it). Normal builds ignore tests.

```sh
rain -test:src/main.rain              # run all #test procedures in the program
rain -test:src/main.rain -only:parse  # run tests matching substring
rain -test:src/main.rain -coverage    # list statements no test executed
rain -test:src/main.rain -release     # test release codegen (asserts stay on)
rain -test:String                     # run a standard module's tests
rain -test:src/main.rain -results:json
```

- Pure `#test` procedures with parameters receive generated inputs and shrink
  failures (`-cases:n`, default 100).
- `#test(.BOUNDS)` (or another fault kind) passes only when that fault fires.
- For platform tests: `-os:web -in_browser` runs web tests in a headless
  browser (`RAIN_BROWSER` selects the executable); `-os:android` runs on a
  device or emulator (`RAIN_ANDROID_EMULATOR` selects/starts an AVD).
- Mark benchmarks `#benchmark` and time them in release mode:
  `rain -bench:src/main.rain -release`.

## Debugging, profiling, and graphics capture

### Scriptable debugger (Windows) and native debug info

Debug builds produce `.pdb` on Windows (`-rdi` for raddbg), DWARF on Linux
(gdb/lldb/perf), and `.dSYM` on macOS (lldb/Instruments). Pass `-pdb` or
`-rdi` to include debug info in `-publish` or `-test` builds.

On Windows, inspect live execution directly with `rain -debug:`:

```powershell
.\bin\rain.exe -debug:src/main.rain -at:src/world.rain:120 -show:player.pos,enemies.count
.\bin\rain.exe -debug:src/main.rain -at:src/world.rain:120 "-when:count > 10" -times:5 -- -level:2
.\bin\rain.exe -debug:src/main.rain -only:parses_input -at:src/parser.rain:48
.\bin\rain.exe -debug:src/main.rain -at:src/render.rain:90 -picture:frame.png
```

- `-at:file:line` or `-at:proc` sets breakpoints; `-when:` adds a condition;
  `-show:` prints expressions (omit to print all locals); `-changes:expr`
  watches writes; `-picture:` captures a window/canvas screenshot; `-only:`
  debugs a single `#test`; arguments after `--` go to the program.
- `rain -debug_server` exposes an interactive MCP debug server (`raindbg`) over
  stdio for stepping and inspecting locals in agent sessions.

### Crash and hang dumps

Debug builds write dumps on fatal faults, crashes, or hangs (`hang_seconds:`
without a `heartbeat()`, default 10s; configure with `dumps: .SMALL | .FULL |
.NONE`). Call `dump_program("reason")` to capture a diagnostic dump without
stopping, and register per-thread `on_fault` / `on_dump_written` hooks when a
module needs to record companion diagnostics. Inspect dumps with:

```sh
rain -dump:src/main.rain
```

### CPU, frame, and memory profiling

```sh
rain -profile -release src/main.rain args
rain -profile:wall,memory src/main.rain args
rain -profile -time:update,render -budget:16.6 -frame:slowest src/main.rain
rain -report:src/main.rain -focus:update -frame:slowest
```

- **Live memory watch:** build with `-memory_sites` (or `memory_sites: true`),
  then run `rain -watch:my_app -seconds:30`. Call `heartbeat()` in headless
  main loops (wrap blocking user waits in `with heartbeat_paused() { ... }`).
- **Peak arena/array sizing:** debug runs record peak usage in
  `NAME.rain_usage`; inspect with `rain -usage:src/main.rain` to tune
  `global_reserve`, `scratch_reserve`, or `arena(size:)`.

### Graphics frame capture and replay

```sh
rain -capture:src/main.rain -frame:60
rain -capture:src/main.rain -frame:60 -pixel:410,220 -shader
rain -capture:src/main.rain -frame:60 -draw:14 -picture:draw14.png
rain -capture:src/main.rain -frame:60 -api:draws
rain -replay:recording.rrec -frame:120 -snapshot:frame120.png
```

## Language essentials at a glance

- **Declarations & mutability:** `name :: value` (constant/procedure/type),
  `x := expr` (immutable local), `*x := expr` (mutable local), `param: *T` or
  `items: [] *T` (writable parameter/view). No name shadowing.
- **Explicit types & casts:** fixed-width `i8..i64`, `u8..u64`, `f32`, `f64`,
  `bool`, `string`. No implicit widening: `T'x` is a checked cast, `T''x` is an
  unchecked cast (including byte views `[] u8''val` / `string''val`).
- **Strings & delimiters:** `«expr»` interpolation (accepts `Format` options
  after a comma: `base`, `width`, `pad`, `align`, `precision`, `float`, `sign`,
  `upper`, `prefix`, `group`, `quoted`, `lines`, `depth`), `⦃a: 1, b: 2⦄`
  struct literals, `⟦1, 2, 3⟧` array/view literals, `Table⟨string, i64⟩` a
  type's parameters (`struct⟨T: Type⟩ { ... }`), `⌈note⌋` field notes, and
  `#crlf #"END ... END"#` for CRLF here-strings.
- **Control flow as values:** `if cond then a else b`, switches (`if x is { ...
  }`), and `{ ... }` blocks produce values anywhere. Switches on closed enums
  and unions must be exhaustive (no catch-all unless `#partial`). Use `loop`
  instead of `while true`, and `for 1 <= n` to repeat `n` times.
- **Fail states vs. faults:** Expected errors are declared in signatures
  `[absent, bad_input: string]` and must be handled at every call (`if v := f()
  { ... } else if absent { ... }`). `main` fail details set the exit status
  (string prints to stderr, integer sets exit code, `Exit_Reason⦃code,
  message⦄` sets both). Programming bugs (bounds, overflow, divide-by-zero,
  failed `assert`) are faults, configured via `faults:`.
- **Arenas & collections:** Allocations go into `global`, `scratch`, or a local
  single-owner `Arena` (`a := arena()` / `arena(size: bytes)`). Use `` `scratch ``
  or `` `a `` to choose the allocation arena for a call or literal, and
  `with scratch.rewind()` in loops to reclaim temporaries safely. For bounded
  or low-level work, `Runtime` also provides `try_add` / `try_append` (`[full]`),
  `overwrite` / `try_overwrite` (streamable from `#for`), `move_bytes`,
  `copy_bytes`, `view_from` / `string_from`, `outer_arena()`, and
  `scratch_top()`. The compiler checks that views never outlive their arena and
  that local arenas are never aliased.
- **Threads:** `t := thread(work(n))` starts one and `t.join()` gives its
  result; `with thread_group(workers)` (`Thread_Group`) runs scoped parallel
  tasks over borrowed views with overlap checking; workers are checked not to
  touch the main thread's globals; `Channel⟨T⟩` transfers local arenas
  zero-copy; `Published⟨T⟩` provides lock-free read snapshots (reclaimed on
  `scratch.reset()` or end of `with scratch.rewind()`).
- **Narrowed enums & unions:** `Subset :: enum Parent { A; B }` and `Subset ::
  union Parent { a; b }` restrict variants statically; narrow with `if sub :=
  Subset'val { ... } else if excluded { ... }`.
- **Bitfields & overlays:** `struct #bits(u32) { index: u32 #width(24); mask:
  u8 }` packs bitfields from bit 0; `#overlay(earlier)` has a field share
  an earlier one's bytes, like a C union's.
- **Stable data evolution:** mark persisted structs with highest ID and field
  IDs (`struct #3 #retired(2)` + `name: string #1`), mark saved enums/unions
  `#stable`, and read/write version-tolerant `.rdat` files via `Data_Files`.
- **SIMD & CPU dispatch:** `Wide` supplies lane-wise vector types (`f32x4`,
  `i32x8`, masks via `#unsigned(T)` / `#signed(T)`); `x64` exposes SSE/AVX2
  intrinsics; `#cpu(.AVX2)` on procedures pairs with runtime `if #cpu(.AVX2)`
  checks and `#if #cpu(...)`.
- **GPU shaders in 'rain:** declare `Name :: shader { vertex: ...; fragment:
  ... }` or `{ compute: ...; workgroup: ⦃8, 1, 1⦄ }` using `Shader`, compile at
  compile time via `Name(.SPIRV)` / `.HLSL_5_0` / `.GLSL_330` / `.GLSL_430` /
  `.GLSL_ES_300` / `.MSL` / `.WGSL` / `.CPU`, and use `#flat`, `#no_perspective`, `#centroid`,
  `#sample`, and `#exact` as needed.
- **Reflection & contracts:** `#type_of`, `#type_kind`, `#is_constant`,
  `#size_of`, `#fields_of`, `#values_of`, `#variants_of`, `#unroll for`,
  `enum_holds` / `enum_put` / `enum_number`, `#constant` struct fields (safe to
  keep anywhere), `#reference` / `#into` / `#caller_location` / `#inline`,
  `#withheld`, and `#exits`.
- **C interop:** `#system_library`, `#static_library`, `#shared_library`,
  `#libc` (`#libc program` / `#libc module`), `struct #c`, `#foreign`, `#c`
  callbacks, and C variadics (`..`, `C_Varargs`, `next_argument`). See
  [docs/advanced.md](docs/advanced.md).
