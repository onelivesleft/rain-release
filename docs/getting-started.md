# Getting started

[Guide index](README.md) · Next: [Language](language.md)

## Using the compiler

This release ships prebuilt compiler binaries for Windows (x64), Linux (x64),
and macOS (Apple Silicon arm64):

- Windows: `.\bin\rain.exe`
- Linux: `./bin/rain-linux` (requires glibc 2.34 or newer)
- macOS: `./bin/rain-macos`

Keep `bin/`, `modules/`, and `tools/` together in the release folder: the
compiler locates its standard library in `../modules` and its version upgrader
in `../tools/rain-upgrade.rain`. There is no separate package-install step.

On Windows and Linux (x64), the default native backend needs no LLVM
installation. For `-optimization:speed`, macOS (`-os:macos`), Android
(`-os:android`), or WebAssembly (`-os:web`), install LLVM's clang (on PATH, at
`C:\LLVM\bin\clang.exe`, or set `RAIN_CLANG`). The compiler targets its host
system unless `-os:` selects another target.
## Your first program

Save this as `hello.rain`, encoded as UTF-8 with **LF** line endings (not CRLF):

<!-- rain-example: program -->
```rain
program { rain: "0.1.0" }


#import Console

main :: () {
    echo("Greetings, programs!")
}
```

```powershell
.\bin\rain.exe -run hello.rain
```

`program { rain: "0.1.0" }` says the version of rain the program is written
for. Every program starts with it, so a later rain can bring the program up to
date; leave it out and rain adds it to the file as it builds it.
`#import Console` brings in the Console module. Most module names are written
qualified (`File.read_file(path)`), while Console's `echo`, `write`, and
`read_line` are `#global` and written bare everywhere. `main` is the entry
point. `::` declares the procedure; its parameters go inside parentheses.
`echo` writes text and ends the line. Returning from `main` ends the program.

`-run` builds into rain's cache folder, leaves nothing beside your source,
streams output live, returns the program's exit code, and reuses the compiled
binary on subsequent runs while the source, compiler, and options are
unchanged. To build and run separately:

```powershell
.\bin\rain.exe hello.rain
.\hello.exe
```

That writes the executable and its debug information beside `hello.rain`, while
keeping intermediate build artifacts (LLVM IR, objects, profile recordings) in
rain's cache folder (`%LOCALAPPDATA%/rain/build/...` on Windows,
`~/.cache/rain/build/...` on Linux, `~/Library/Caches/rain/build/...` on macOS,
or under `RAIN_BUILD_FOLDER`). Run `rain -query:build_folder hello.rain` to see
its path, and `rain -clean` (or `rain -clean hello.rain`) to clear cache
folders. `-out:` (or a preset's `output_folder:` and `executable:`) places the
executable elsewhere; `-build_folder:` overrides the cache folder.

The compiler enforces [STYLE.md](../STYLE.md)'s canonical layout by default.
When writing code by hand, pass `-human` to turn style/unused-local errors into
warnings, or run `rain -canonical file.rain` to print the canonical layout.

## Arguments and failures

`main` can take `[] string`, a view of the command-line arguments. Element
zero is the program name; user arguments start at one. For structured flags and
options, import the `Arguments` module (see [the tutorial](tutorial.md) or
`rain -query:module Arguments`).

<!-- rain-example: program -->
```rain
program { rain: "0.1.0" }


#import Console

main :: (args: [] string) [usage: string] {
    if args.count != 2 then fail: usage = "usage: greet NAME"

    echo("Hello, «args[1]»!")
}
```

Save as `greet.rain`, then run `bin/rain.exe -run greet.rain Ada`.
Text inside `« »` is interpolated. A string detail on a fail state of
`main` prints to standard error and exits with the fail state's 1-based
position; an integer detail (`[failed: i32]`, 32 bits at most) is the exit code. Use `Exit_Reason`
(`fail: bad_input = Exit_Reason⦃code: 2, message: "missing file"⦄`) when both
a specific exit code and a message are needed. There is no `exit` procedure;
end through `main`.

## Program build settings and presets

A program's settings go in its declaration at the very top of the entry file
(only comments before it; `#import`s go after it). That's the same block with
more in it, and a name for the program, `Hello ::`. Put shared settings first,
then named presets that override them:

<!-- rain-example: declarations -->
```rain
Hello :: program {
    rain: "0.1.0"
    version: "0.1.0"
    output_folder: "bin/"

    debug {
        mode: .DEBUG
        executable: "hello_debug"
    }
    release {
        mode: .RELEASE
        optimization: .SPEED
    }
}

```

Every declaration begins with `rain: "0.1.0"`, the rain version it was written
for. The compiler builds only its own version: it upgrades an older program's
files as it builds it (with `tools/rain-upgrade.rain`), and refuses one
written for a newer rain. A program with no declaration is taken as written
for rain 0.0.1, upgraded if it is, and given its line. The first preset is
built unless the command line picks another before the file: `preset=release`
(or `mode=release`, `os=linux`, or any preset setting; every matching preset is
built). A program that declares no presets has `debug` and `release`. One whose
declaration gives no name takes its file's, `hello` here (`-publish` needs a
name given, as what the program stores for its users is kept by it). The
executable is named for the program unless `executable:` overrides it (`.exe` is
added on Windows). Paths are resolved
relative to the entry file's folder, and the compiler creates missing folders.
Command-line flags override preset settings:

```powershell
.\bin\rain.exe preset=release -out:build/hello.exe hello.rain
```

Code inspects the current build through `#program` (every field is a
compile-time constant except `#program.notices`, which is static `[] Notice`
data):

- **Identity & paths:** `#program.name`, `#program.identifier` (`""` if unset),
  `#program.version`, `#program.executable`, `#program.output_folder`,
  `#program.build_folder`, `#program.assets_folder` (also read by
  `File.read_asset`), `#program.notices`.
- **Target & build mode:** `#program.os`, `#program.architecture`,
  `#program.cpu` (`Cpu_Feature` flags required by `cpu:`), `#program.mode`
  (`.DEBUG` / `.RELEASE`), `#program.preset` (of the generated `Build_Preset`
  enum, e.g. `#program.preset == .release`), `#program.optimization`,
  `#program.subsystem`.
- **Faults & memory reserves:** `#program.faults.<kind>` (e.g.
  `#program.faults.overflow`), `#program.small_reserve`,
  `#program.large_reserve`, `#program.arena_reserve`,
  `#program.global_reserve`, `#program.scratch_reserve`,
  `#program.reuse_limit`.

### `-release` vs `-publish`

- **`-release`** builds the first release preset into the build cache folder
  (never touching `output_folder`), keeping debug information so `-run
  -release`, `-profile -release`, `-bench -release`, and `-test -release` can
  measure release code without overwriting shipped files.
- **`-publish`** writes the release preset into `output_folder` along with its
  notices (`THIRD_PARTY_NOTICES.txt` if needed), any `#shared_library` files,
  bundled `assets/`, and a
  `NAME.rain_published` manifest recording the version and code hash (no debug info
  unless `-pdb` or `-rdi` is passed). On macOS, windowed programs
  (`subsystem: .WINDOWS`) are packaged as an ad hoc signed `.app` bundle
  (requiring `identifier:`; full signing when cross-compiling off-Mac requires a
  Mac's `codesign`); on Linux, a `.desktop` file and PNG icons are written; on
  Android, an `.apk` is built, and with `app_bundle: true` an `.aab` beside it,
  the bundle Google Play takes. Publishing different code under an already
  published version is an error — bump it first with `rain -bump:patch` (or
  `minor`, `major`).

Release mode omits asserts and stops reporting overflow and
narrowing faults (which still wrap or truncate), while keeping all other faults
(bounds, divide-by-zero, bad shifts, etc.) checked. Optimization is separate:
on Windows and Linux, `.NONE` uses rain's own native x64 backend, while
`.SPEED` compiles through LLVM's clang. macOS, Android, and Web always compile
through LLVM's clang (`-O0` for `.NONE`, optimized for `.SPEED`).

### Cross-platform targets

Use `-os:` on the command line, `os:` on a preset, or `systems: .WINDOWS |
.LINUX` on the declaration to restrict which platforms a program supports:

- **`-os:windows`:** builds Windows x64 binaries from Windows, Linux, or macOS
  with no Windows SDK needed (rain generates system and ucrt import libraries
  itself; only `msvcrt` requires the Windows SDK). Writes a `.pdb` (or `.rdi`
  with `-rdi`) in debug builds.
- **`-os:linux`:** builds Linux x64 ELF binaries (static with no C library by
  default; opt in with `OS_Linux(GLIBC: true)`), runnable under WSL on Windows.
  Debug info is DWARF embedded in the binary.
- **`-os:macos`:** builds Apple Silicon arm64 Mach-O binaries from macOS,
  Windows, or Linux (against stubs rain generates when off-Mac). Debug info is
  a `.dSYM` bundle where `dsymutil` is available.
- **`-os:android`:** builds arm64 APKs (windowed) or static console binaries
  using the Android NDK. `-run` installs and launches an APK via `adb`.
- **`-os:web`:** builds WebAssembly (`.wasm` + JS loader) via clang and
  `wasm-ld` for browsers (with WebGPU or software rendering). `-run` runs a
  console program with no browser, by rain's own runner (Node on a Mac).

### Other program settings

- `subsystem: .WINDOWS` — windowed app with no console (`.CONSOLE` is default). On Windows, a message `main` fails with is shown in a message box where there's no console, pipe or file to print it to.
- `icon: "app.ico"`, `assets: "assets/"`, `notices: "THIRD_PARTY_NOTICES.txt"`
  (default combined file; a `.txt` path writes one file, a folder writes one
  `<name>.txt` per notice, `""` writes none), `identifier:
  "com.example.app"`, `description:`, `publisher:`, `copyright:`,
  `dpi_awareness:`, `orientation: .LANDSCAPE` (or `.PORTRAIT`: an Android
  app's screen, from its start), `app_bundle: true` (`-publish` writes an
  Android app's `NAME.aab` for Google Play beside its `NAME.apk`).
  Windows debug builds add an amber spanner to each size in the specified
  icon. Release builds use the original images. To make a badged copy
  yourself, run `rain -run modules/Image_Files/badge.rain app.ico debug.ico`
  from the compiler folder. Add `overlay` to get just the spanner on a
  transparent background. Nephos installs the cloud with a green package
  for `.rain_published` and a blue chart for `.rain_usage`.
- `before_publish:` and `after_publish:` — `'rain` helper programs (paths
  relative to the entry file's folder) that `-publish` builds and runs before
  and after publishing (a failure stops the publish). `-publish` passes seven
  flags — `-preset:`, `-os:`, `-mode:`, `-output_folder:`, `-build_folder:`,
  `-executable:`, and `-version:` (all full paths/strings) — so a hook can
  parse them straight into a struct with `Arguments`.
- `faults: ⦃overflow: .DEFINED, bounds: log_bounds⦄` — per-kind fault levels
  or handlers.
- `small_reserve`, `large_reserve`, `arena_reserve` — virtual address space
  reserved in bytes for growing arrays (64 MB scratch / 2 GB other; 256 MB on
  Android; 32 MB / 64 MB on iOS) and arenas (16 GB; 1 GB on Android, 256 MB on
  iOS); `global_reserve` and
  `scratch_reserve` size the global arena and each thread's scratch arena on
  their own (`rain -usage:` says what a program's debug runs used of each). `reuse_limit` caps committed
  bytes kept for reuse (64 MB default; 0 keeps none).
- `memory_sites: true`, `record_usage: false` (skip writing `NAME.rain_usage`
  in debug builds), `dumps: .SMALL` / `.FULL` / `.NONE`, `hang_seconds:`.
- `cpu: .AVX2 | .BMI2` — extra processor features checked at startup.
- Capitalised constant overrides, e.g. `DEMO: true` or `Draw.RENDERER: .GL`
  (just like `-set:`).

Duplicate settings are errors, and only the entry file may declare the program.
See [tooling](tooling.md) for `-check:all`, diagnostics, and tests.
