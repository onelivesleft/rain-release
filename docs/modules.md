# Modules and standard library

[Guide index](README.md) · Next: [Tooling](tooling.md)

## Find an API

The compiler lists the modules, a line each with what it's for (or those whose
description holds a word), and prints one's public declarations and
documentation:

```powershell
.\bin\rain.exe -query:modules
.\bin\rain.exe -query:modules png
.\bin\rain.exe -query:module String
.\bin\rain.exe -query:module String.split
.\bin\rain.exe -query:module Draw program.rain
.\bin\rain.exe -query:module Runtime
```

Use those signatures when writing a call: they include argument types,
defaults, results, and every fail state. Passing `program.rain` shows the
module as that program imports it (with its module parameters). The source
interface, the `Name :: module { ... }` block at the top of
`modules/Name/Name.rain`, is also readable directly.

### Core, text, and data

| Module | Main purpose |
| --- | --- |
| Runtime (auto-imported) | Arenas, arrays, pools, threads, channels, published values, faults, `copy_bytes`, `wait_on_address`, `memory_held` |
| Console | `echo`, `write`, `read_line` (usable on any thread) |
| Arguments | Declarative CLI option structs (via field notes `⌈help: ...⌋`), subcommands, and `--help` generation |
| String | Searching, splitting, replacing, number parsing, `Builder`, `Array_String`, `Alternating_Buffer` |
| Unicode | UTF-8/UTF-16/UTF-32 encodings, Unicode character categories, UAX #9 bidi, UTS #51 emoji sequences |
| Regex | Linear-time regular expressions (RE2 core), compile-time checked constants |
| Array | Named sorts (`merge_sort`, `pdq_sort`, `radix_sort`, `insertion_sort`, `select_nth`, `sorted_order`), binary heap (`heap_push`, `heap_pop`), binary search, `copied`, `deep_copy`, deduplication |
| Table | Hash tables with insertion-order iteration (`counts[word] += 1`, `place_or_add`, `hash_combine`) |
| Set | Hash sets, each item once in the order added (`seen.add(name)`, `seen.contains(name)`, `if seen.add_new(name)`) |
| File | Whole-file I/O, `map_file`, `read_asset`, `watch_folder`, `move_to_trash`, directories, paths, metadata |
| Storage, Secrets | Cross-platform key-value persistence (`Storage`: Windows registry, Linux/macOS files, web localStorage) and OS-encrypted credential storage (`Secrets`: Credential Manager, Keychain, Secret Service) |
| System | Running programs (`run`, `run_with` with `environment:`/`timeout:`/`output_limit:`, `start`), environment variables, `cache_folder`, `find_program`, known folders |
| Json | JSON parsing (`parse_json`), `for value, name: object` (`Json.each`), lookup, and writing |
| Csv | Tables as text: CSV, TSV, semicolons, pipes and databases' backslashed TSV, read as a struct a row (`parse_csv(text, Person)`) or as text (`parse_rows`), and written |
| Data_Files | A program's own data in `.rdat` files (saves, state, caches): fields kept by their ids (`level: i64 #2`), so every version of the program reads every other's files |
| GLTF | 3D models: a glTF 2.0 `.glb` read and checked, its meshes' numbers decoded, its scene placed, and what's wrong, missing or not read said |
| Xml | XML reading, into a struct of the program's own (`parse_xml(text, Library)`) or its elements, and traversal |
| Time | `Duration`, `Instant`, `since_launch`, `Timestamp`, UTC/local dates, ISO 8601 parsing and formatting |
| Locale, Translation | System locale, formatting conventions, and string translation tables |
| Math | Numeric ops, `#swizzles` vectors (`Vector2`–`Vector4`) and matrices with scalar-first ops and transforms |
| Statistics | Streaming moments and variance, merging, fixed bins and in-place quantiles. [Frame timings from CSV](../modules/Statistics/examples/timings.rain) |
| Image_Analysis | Linear image errors, clipping and luminance histograms for packed and float pixels. [Compare two frames and magnify the largest error](../modules/Image_Analysis/examples/compare.rain) |
| Random | Seeded PRNG (`xoshiro256**`) and OS cryptographic randomness |
| Wide, x64, Intrinsics, Atomics | Fixed-size SIMD/layout arrays (`#swizzles` lanes), explicit x64 SSE/AVX2/AES intrinsics (`x64`), CPU intrinsics, and low-level atomics |
| Bytes | Numbers in bytes, little-endian and big-endian (`load_u32_le`, `load_u16_be`), and a `Reader` of a message's fields |
| Base64, Deflate, Zip | Base64, deflate/zlib/gzip (`inflate_gzip`), CRC-32/Adler-32, reading ZIP archives |
| Cryptography, Hash | SHA-256/384, HMAC, HKDF, AES-256 (GCM/CTR), X25519, Ed25519, ECDSA, RSA verification, fast non-crypto hashes |
| Mail | Sending mail by SMTP over TLS: text, HTML, attachments, any language |
| Network, Tls, Http, Ssh, Peer | TCP client/server sockets, TLS 1.3 + X.509, HTTP/HTTPS client + server + CGI (Windows, Linux, macOS, Android, Web), SSH + SFTP, WebRTC data channels (`Peer`) |
| Wasm, Web_Host | WebAssembly run as x64 machine code, 32-bit and 64-bit memories, SIMD and threads (`Wasm`); a console program rain built for the web run with no browser or Node, or a windowed one played, its window, sound and files another program's to show (`Web_Host`; `rain -run -os:web`, `-test -os:web` and `tools/wasm/play.rain` use it). Windows and Linux |
| Web_Host_Vulkan | WebGPU for a web program played by `Web_Host`, through Vulkan 1.3: Draw's WebGPU renderer, Compute's and the WebGPU module draw by it in a window or with none |
| WGSL | A shader's WGSL, as rain writes it, read and written as Vulkan's SPIR-V (`WGSL.to_spirv`), its bindings and workgroup said; an error with its line for what it doesn't know |

### Graphics, UI, media, and tools

| Module | Main purpose |
| --- | --- |
| Controller, Input | Gamepads on every system (`Controller`); a game's controls bound to keys, mouse buttons and gamepads alike, in layers (`Input`) |
| Window, Loading_Screen | Cross-platform windows (Windows, Linux X11/Wayland, macOS Cocoa, Android, Web), input, touches, precision touchpad, clipboard, file dialogs, `open_link`, tray/menus; borderless translucent splash surface (`Loading_Screen`) |
| Draw, Frame_Capture | 2D/shader drawing across Vulkan, D3D11, GL (OpenGL ES on Android), Metal, WebGPU, Software, and GDI renderers: rotated/tinted images, scaled & off-thread text, `ink_box`, gradients, light layers, `gpu_frame`, `read_pixels`; per-frame draw capture (`Frame_Capture`) for `rain -capture` |
| Color | `RGBA` (`#swizzles`), hex parsing/formatting, HSV, blending |
| Shader, Compute, Software_Pipeline | Shaders written in 'rain targeting GLSL 3.3/4.3, HLSL 5.0, SPIR-V, MSL, WGSL, and CPU; cross-backend GPU compute (`Compute`) |
| UI | Immediate-mode UI (RTL, touch, `Line_Edit`, `picture`/`picture_button`, `panel(id:)`, `draw_floating`, `slider(quiet:)`, `unfocus`, `Widget.clip`, `tweak_overlay`) |
| Audio, Audio_Files | Real-time audio output & spatial emitters (Windows, Linux, macOS, Android, Web); WAV/FLAC/OGG/MP3 decoding, WAV writing & tone synthesis |
| Speech | Windows' text to speech (SAPI 5): the voices installed, a voice and rate chosen, a line spoken into a sound or a WAV file |
| Camera, Video, Video_Files | Live camera capture (Windows Media Foundation, Linux V4L2, macOS AVFoundation, Android camera2) and writing video: MP4s by the system's encoder (Windows, macOS) or Video_Files' own H.264 and AAC, in 'rain (Linux, Android, web; its bytes the same anywhere) |
| Image_Files, SVG, Icons, QR | PNG (RGB & alpha), JPEG, GIF, BMP, QOI, ICO (`image_size`, `resample_part`, `premultiply_all`), SVG rendering, Iconify icon sets (`ink_middle`; found by meaning: `tools/icons/icons.rain find`; picked by the user in a window: `browse`), QR codes |
| Atlas | Deterministic padded multi-page rectangle packing with optional 90-degree rotation and bleed-free mip isolation. [Storefront signs and a contact sheet](../modules/Atlas/examples/storefront_signs.rain) |
| Distance_Field | Squared and signed Euclidean distances and nearest sample indices on strided masks, with [shoreline and colour extension examples](../modules/Distance_Field/examples/shore.rain) |
| Font_Files, Text_Shape, Typefaces, Raster | Font loading and drawing, text shaping, both all in 'rain, colour emoji, glyph caching, outline/shadow rasterization |
| Patterns, Particles | Procedural shaders (stars, flames, water, chrome, noise) and particle systems |
| GL, Vulkan, D3D11, DXGI, D3D, Metal, WebGPU, Raylib | Direct graphics API bindings (including `DXGI` `Adapter3` GPU memory/budget queries) |
| Record, Steam, Epic | Deterministic event recording/replay; Steamworks and Epic Online Services (EOS) integration |
| Live_Reload | A game whose code changes while it's played (Windows): written once, an ordinary program by any preset but one with `Live_Reload.LIVE: true`, which rebuilds it as its files are saved and keeps its window and state. [A game](../modules/Live_Reload/examples/catch.rain) |
| Game_Services | One interface to Steam, Epic, Google Play and Game Center, chosen by a preset: the player's sign-in, achievements, leaderboards, saved games and things sold in the game, and all of it kept on the device where there's no store. [A clicker](../modules/Game_Services/examples/clicker.rain) |
| Google_Play | On Android, things sold in the app (Play Billing), Play Games' sign-in, achievements, leaderboards and saved games, and asking for a rating. [A shop](../modules/Google_Play/examples/shop.rain) |
| Game_Center | On iOS, iPadOS and macOS, Game Center's sign-in, achievements and leaderboards, and its own screens over the game (GameKit's). [Medals](../modules/Game_Center/examples/medals.rain) |
| StoreKit | On iOS, iPadOS and macOS, things sold in the app by the App Store: prices, buying, and restoring what's been bought. [A shop](../modules/StoreKit/examples/shop.rain) |
| Go, KataGo | Go rules/board engine and KataGo neural-net evaluation |
| Rain_Lang | Compiler-compatible lexer, parser, style/canonical formatter, and AST/catalog tools |
| OS_Windows, OS_Linux, OS_MacOS, OS_Android, OS_Web, Cocoa, X11, Wayland, DBus, WIC, Media_Foundation, Core_Audio, COM_Types | Platform-specific system bindings |

### A 3D engine

Modules that make a 3D game's frame and world, after Unreal Engine 5's
designs, on Render_Graph's frames and Compute's GPU (most run on the CPU too,
for tests).

| Module | Main purpose |
| --- | --- |
| Renderer_3D, Render_Graph, Scene_GPU, Model_Scene | A deferred 3D frame, as one frame graph of passes (culled, its memory aliased, its barriers made; Vulkan and CPU backends), with linear `out_scene` output and diagnostic `Inspection` views of lighting and visibility; the scene's data and GPU models as the rendering modules share them |
| Materials | GGX metallic-roughness shading and split-sum environment lighting, on the CPU and in shaders; Substrate's slabs and a deferred lighting pass; the glass beads of road paint (`BEADS: true`) |
| Virtual_Geometry, Virtual_Shadows, Virtual_Texture, Page_Cache | Nanite-style clustered geometry, virtual shadow maps, streaming and runtime virtual textures, and the page cache they share |
| Mesh | CPU indexed triangle mesh inspection (`inspect`, `adjacency`), provenance-preserving corner splitting (`split_corners`), affine transforms (`transform`) and UV-derivative tangents (`make_tangents`). [Print & asset inspector](../modules/Mesh/examples/print_inspect.rain) |
| Global_Illumination, Denoise, Stochastic_Lighting, Atmosphere, Volumes | Lumen-style dynamic GI and reflections, ray-traced lighting denoiser, many lights sampled stochastically, sky and clouds, sparse volumes (smoke, fire, fog) |
| Reflection_Probes | A street captured once as cubes about fixed places, relit each frame and mirrored by the cars that pass, for paint and glass with no rays |
| Post, Temporal | Exposure metering and adaptation, bloom and a filmic grade; temporal history reconstruction and upscaling |
| LWC, Bvh, Physics | Large world coordinates (f64 cells), bounding volume trees, rigid bodies with scene queries and vehicles |
| World_Partition, PCG | Streaming a world's cells and layers by distance; deterministic, cell-local procedural scatter |
| Entities | Archetype chunks of component arrays and processors scheduled in dependency order |
| Animation | Skeleton evaluation, motion matching (pose search), inertial blending and compute skinning |
| Audio_Graph | A sample-accurate synthesizer graph rendered into Audio's clips |
| Replication | Per-observer delta streams of a game's objects, bit-packed for the network |

### Backends, chosen by a parameter

A program imports `Draw`, `Compute` or `Render_Graph`, and says which of these
it runs on (`#import Draw(RENDERER: .VULKAN)`), rather than importing one.

| Module | Main purpose |
| --- | --- |
| Draw_Software, Draw_GDI, Draw_GL, Draw_Vulkan, Draw_D3D11, Draw_Metal, Draw_WebGPU | Draw's renderers |
| Draw_Renderer, Draw_Batch | The interface a renderer of Draw's has, and what the GPU's share |
| Compute_Software, Compute_GL, Compute_Vulkan, Compute_D3D11, Compute_Metal, Compute_WebGPU, Compute_Backend | Compute's backends, and the interface one has |
| Render_Graph_Software, Render_Graph_Vulkan, Render_Graph_Backend | Render_Graph's backends, and the interface one has |

This is a navigation list, not an exhaustive API reference. Ask the compiler with `rain -query:module Name` for exact interfaces.

## Imports and your own modules

`#include "helpers.rain"` adds a file to the same module. Its path is relative
to the loading file. `#import String` imports a separate module, and its
names are written with the module's name: `String.split(text, ",")`,
`File.Entry`, `Math.PI`. Another name can be given:

<!-- rain-example: declarations -->
```rain
M :: #import Math
```

Then use `M.sqrt(...)`. A call written with a dot, `text.split(",")`, finds
its procedure in every imported module, so it needs no module name; nor do
operators. `#global` names are bare everywhere: the whole Runtime
(`Arena`, `scratch`, `add`, `Pool`, `thread`), Console's `echo`, `write` and
`read_line`, and the main types `Table`, `Regex` and `Window`. A bare name
that exactly one imported module declares is an error, with a certain fix
that adds the module's name.

An imported module lives in a folder named for it, with a matching main
file: `modules/Vector/Vector.rain`. That file starts with its block,
`Vector :: module { ... }`, holding the public declarations, without
procedure bodies; private declarations, bodies, and loads follow it:

<!-- rain-example: module-Vector -->
```rain
// modules/Vector/Vector.rain
Vector :: module {
    Vector2 :: struct { x: f32; y: f32 }
    length_squared :: (v: Vector2 -> f32) #pure
}


length_squared :: (v: Vector2 -> f32) {
    return v.x * v.x + v.y * v.y
}
```

Inside the module (and its tests file) its own names are bare. Imports used
by the public interface go in the block; implementation imports go after it
(the compiler holds the module's file to this).
Imported names are not re-exported. The entry program has no block.

The compiler searches the entry file's `modules/`, then each `-modules:`
directory in order, then the standard `modules/` beside the compiler's
folder. The whole program is checked and compiled together; modules do not
produce independently linked 'rain libraries.

Modules can declare parameters in their block's header — booleans, enums,
numbers, types, or constant arrays:

```text
// modules/Ring/Ring.rain
Ring :: module(CAPACITY: i64 = 64, Item: Type = i64) {
    Buffer :: struct { items: [CAPACITY] Item; count: i64 }
}
```

Importers configure them with `#import Ring(CAPACITY: 128, Item: f32)` (by name
or position), read a parameter as `Ring.CAPACITY`, or bind an independent
configured copy with `Fast_Ring :: #import Ring(CAPACITY: 1024)`. All explicit
settings for one unaliased module in a program must agree; imports omitting a
parameter use the value supplied elsewhere or its default (a parameter without
a default must be supplied). Command-line `-set:Module.PARAM=value` or preset
overrides (`Draw.RENDERER: .GL`) override module parameters too. Imports can be
cyclic because the whole program is compiled together.

## Text and collections

<!-- rain-example: program -->
```rain
#import Console
#import String
#import Table

main :: () {
    *counts: Table⟨string, i64⟩
    for word: String.split("rain sun rain", " ") {
        counts[word] += 1
    }

    for count, word: counts {
        echo("«word»: «count»")
    }
}
```

`split` is a `#for` procedure: a loop consumes its yields directly; used
as a value, `parts := text.split(",")` collects them into an array.
Tables iterate values first and keys second, in insertion order. A custom
key whose equality is not byte equality needs a corresponding `hash`
procedure (`hash` is `#extensible`, so it's written bare); use
`Table.hash_combine` to combine the hashes of its fields.

Build text with `String.Builder` (or `*out: [..] u8`, `out.append(text)`,
then `string'out`). `String.Array_String⟨N⟩` holds a short fixed-capacity
string inline in a struct with no arena allocation. An `Alternating_Buffer`
holds two buffers that a chain of text changes alternates between: `text =
buffers.replace(text, "&lt;", "<")`. Its procedures return strings viewing
those buffers; a result lasts until the change after next, so copy any text
you need to retain before reuse.

String searches report `absent` when nothing is found, rather than -1.
`trim`, slices, and split results view their input; operations making new
text, such as `copy`, `replace`, and `join`, allocate in the current arena.
Use `split_any` for a set of separators and `line_split` for lines, including
input with CRLF line endings. The ban on CR in source files does not prevent
programs from reading such data.

Array has no single `sort`: a program names the one it wants. `merge_sort`
is stable (equal items retain their order), `pdq_sort` is unstable and in
place, `radix_sort` sorts integers and enums in linear time,
`insertion_sort` suits a few items or nearly sorted ones, and `select_nth`
places one item. Each operates on writable views (`names.merge_sort()`, or
`Array.merge_sort(names)`), by `<`, a `before` procedure or a `key:`.
`sorted_order` gives the order as indexes without moving the items.
`heap_push` and `heap_pop` maintain a binary heap (priority queue) in a `[..]`
array, ordered by `<` or a `before` procedure (`heap[0]` is always first).
`find_in_sorted` returns the first equal position, or fails with `absent`
carrying the insertion position. `insert_in_sorted` puts a new item after
existing equals; `deduplicate` removes adjacent equals, so sort first when
removing all duplicates. `copied` makes a shallow copy of any view into the
current arena (sharing referenced strings/views), while `deep_copy` recursively
copies strings, views, and `[..]` arrays inside a `[..]` list.

A table is indexed by its keys. Assigning (`ages["ann"] = 31`, `counts[word] +=
1`) adds a missing key, starting from the value type's default. Reading fails
with `absent`: `if age := ages["ann"] { ... } else if absent { ... }`. To change
a value only if it's there, `if *age: in ages["ann"] is not absent { age += 1 }`.

Table's `get` returns a copy, as reading by index does. `place` and `place_or_add` return a pointer
to its stored value, valid until the keys change: adding or removing a key
can rebuild the table. Growing-array address stability does not make a
table value's place stable across all table operations.

To keep only whether something's there, use a `Set`, not a table of bools:

<!-- rain-example: program -->
```rain
#import Console
#import Set

main :: () {
    *seen: Set⟨string⟩
    for name: [] string⟦"ann", "bob", "ann"⟧ {
        if seen.add_new(name) then echo("hello, «name»")
    }

    echo("«seen.count» met, «if seen.contains("bob") then "bob too" else "not bob"»")
}
```

`add` puts an item in, `add_new` does and says whether it's new, `remove`
fails with `absent` if it isn't there, and a loop goes over the items in the
order they were added. Its items need what a table's keys do.

## Files and processes

<!-- rain-example: program -->
```rain
#import Console
#import File

main :: (args: [] string) [usage: string, failed: string] {
    if args.count != 2 then fail: usage = "usage: read_file PATH"

    if contents := File.read_file(args[1]) is absent {
        fail: failed = "File does not exist"
    }
    else if os_error {
        fail: failed = "Could not read file: «os_error»"
    }

    write(contents)
}
```

File contents are allocated in the current arena. Relative paths are
relative to the running program's working directory. `File.write_file`
replaces contents; `File.append_file` appends. `File.map_file` memory-maps a
file read-only, and `File.read_asset` reads a file from the program's declared
`assets:` folder across desktop, Android APK, and Web builds. `File.files_in`,
`File.all_files`, and `File.file_info` return `File.Entry`s with names,
paths, sizes, and modification times. `File.watch_folder` watches a folder:
`watch.changes()` gives the paths changed since it was last asked, and
`watch.wait_changes()` waits for some (`modules/File/examples/watch.rain`).
Use `File.join_path`, `path.file_name()`, and `path.extension()` for paths.

`File.delete_file` deletes for good. `File.move_to_trash` moves a file or a
folder to the system's trash (Windows' Recycle Bin) instead, where its user can
get it back. It fails with `unsupported`, leaving it where it was, where there's
no trash that can take it: a network's drive, a thing too big for Windows' bin,
Android, and the web.

`System.run("git", "status")` returns exit code, standard output, and
standard error; launching can fail with `absent` or `os_error`.
`System.run_with(⦃folder: "src", input: text, environment: changes, timeout:
60⦄, "program", args..)` adds working-directory, input, environment changes
(`Environment_Change` entries set or removed for that child alone), timeout,
and `output_limit` control, returning `timed_out` and `cut` as well.
`System.start` launches a background process without waiting,
`System.cache_folder()` returns the program's OS cache directory, and
`System.find_program` locates an executable on `PATH`.

## JSON, regular expressions, and time

`Json.parse_json(text)` fails with `bad_json`. `value.member("name")` fails
with `absent`. A `Json.Json_Value` is a union (`none`, `boolean`, `number`,
`text`, `list`, `object`): after `if value is text`, the variant binding
`text` is the string. Iterate an object's members directly with `for value,
name: object` (`Json.each`). `Json.write_json(out, value, 2)` writes indented
JSON into a byte buffer.

Numbers are preserved as their original text, avoiding rounding or loss of
digits; convert them with String's `to_i64` or `to_f64` when numeric work is
needed. Parsing copies text and decoded escapes into the current arena.
`Json_Error` provides `at`, a byte offset, and `why`.

<!-- rain-example: program -->
```rain
#import Console
#import Json
#import String

main :: () [failed: string] {
    if value := Json.parse_json(#"{"minutes":25,"goal":30}"#) is bad_json
        fail: failed = "JSON at byte «bad_json.at»: «bad_json.why»"

    if value is object {
        for member, name: object {
            if member is number {
                if n := number.to_i64() is invalid or too_big
                    fail: failed = "«name» must fit i64"

                echo("«name»: «n»")
            }
        }
    }
}
```

Tables (CSV, TSV and their like) are Csv's. A struct is read from each row,
its fields by the names in the first; `parse_rows` gives every cell's text
instead, for a table whose columns aren't known. Both take a dialect,
`Csv.TABS` for TSV, or `Csv.guess_dialect(text)`. Where the first row isn't the
columns' names, `Csv.parse_csv(text, Person, ⦃header: .NONE⦄)` takes the struct's
fields as the columns, in order, every cell of its field's type. Json's
`parse_json(text, T)`, Xml's `parse_xml(text, T)` and Http's `parse_form(query, T)`
read a struct the same way, each failing with `mismatch`, which says where and
why:

<!-- rain-example: program -->
```rain
#import Console
#import Csv

Person :: struct {
    name: string ⌈csv: "Full Name"⌋
    age: i64
}

main :: () [failed: string] {
    text := "Full Name,age\n\"Smith, Ann\",31\n"
    if people := Csv.parse_csv(text, Person) is bad_csv {
        fail: failed = "line «bad_csv.line»: «bad_csv.why»"
    }
    else if mismatch {
        fail: failed = mismatch
    }

    for p: people { echo("«p.name» is «p.age»") }
    write(Csv.to_csv(people, Csv.TABS))
}
```

3D models (`.glb`, glTF 2.0) are GLTF's. The bytes needn't be trusted: a file
that's wrong, needs what isn't read, or is past a limit is refused, saying
which part and why, and what's read with something missing says so in its
`findings`, and its numbers' faults in `audit`'s:

<!-- rain-example: program -->
```rain
#import Console
#import File
#import GLTF

main :: (args: [] string) [failed: string] {
    if contents := File.read_file(args[1]) is absent or os_error
        fail: failed = "there's no «args[1]»"

    if doc := GLTF.read_glb([] u8'contents) is bad_file {
        fail: failed = GLTF.describe(bad_file)
    }
    else if unsupported {
        fail: failed = GLTF.describe(unsupported)
    }
    else if limit {
        fail: failed = GLTF.describe(limit)
    }

    for placed: GLTF.all_instances(doc) {
        for p: doc.meshes[placed.mesh].primitives { echo("«GLTF.node_path(doc, placed.node)»: «p.vertices» vertices") }
    }

    for f: doc.findings { echo("«f.kind» «f.path»: «f.why»") }
}
```

Regex patterns can be compiled as constants:

<!-- rain-example: declarations -->
```rain
#import Regex

NUMBER :: Regex.regex(#"-?\d+"#)
```

Use `text.first_match(NUMBER)`, `text.matches(NUMBER)`, `match_at`, or
`whole_match`; matching takes the text first. The type, `Regex`, is
`#global`, but the procedure `regex` isn't, so it's `Regex.regex`. A
runtime `Regex.regex(text)` call must handle `bad_pattern`. The syntax follows
RE2's supported core; backreferences and lookaround are rejected. Match
positions are byte offsets.

Matching procedures fail with `absent`; `matches` simply yields no items
when nothing matches. `Found` exposes the whole match and captures, including
whether each group participated. Replacement text supports `$1`, `${name}`,
and `$$`. `\d`, `\w`, `\s`, and `\b` are ASCII; `.` and character classes
read UTF-8 code points, and `(?i)` uses Unicode simple case folding.

Use `Time.instant()` and `Time.since(start)` for elapsed time: a
`Time.Duration`, which prints as "1.25 s". `Time.since_launch()` is the
time since the program launched, and its `in_seconds()` an `f64` clock. Use
`Time.now()` for dates: a `Time.Timestamp`, read as a calendar's `Date` and
`Time_Of_Day` by `t.utc()` or `t.local()`, written by `format`, and read from
ISO 8601 by `Time.parse_timestamp`.

## A program's own data

JSON is for what other programs read. A program's own files (a game's
saves, a tool's state) are Data_Files': each field to keep has an id of its
own after its type, and the file keeps the ids, not the names, so a field can
be renamed, added (with the next id) or taken out (its id then in the
struct's `#retired(...)`), and old and new versions read each other's files.
The number after `struct` is the highest id its fields have had, which rain
writes. An enum or union it saves is `#stable`, which keeps its values in
order.

<!-- rain-example: program -->
```rain
#import Console
#import Data_Files

Save :: struct #2 {
    name: string #1
    level: i64 #2
}

main :: () [failed: string] {
    bytes := Data_Files.encode(Save⦃"Ann", 3⦄)
    if save := Data_Files.decode(bytes, Save) is bad_data or mismatch
        fail: failed = "it couldn't be read"

    echo("«save.name» is on level «save.level»")
}
```

`write_file` and `read_file` do the same with a file, failing with
`absent` or `os_error` too.

## Compression, archives, and networking

Deflate reads raw deflate, zlib, and gzip streams with `inflate`,
`inflate_zlib`, and `inflate_gzip`, reporting `bad_data` for malformed input.
`deflate` and `deflate_zlib` produce compressed bytes in the current arena;
`crc32` and `adler32` compute checksums.

<!-- rain-example: program -->
```rain
#import Deflate

main :: () [bad_data] {
    original: [5] u8 = ⟦1, 2, 3, 4, 5⟧
    compressed := Deflate.deflate_zlib(original)
    if restored := Deflate.inflate_zlib(compressed) is bad_data
        fail: bad_data

    assert(restored == original[:])
}
```

Zip reads `.zip`, `.nupkg`, `.docx`, and other ZIP-based files without
extracting the whole archive. `entries` lists its directory; `find_entry`
looks up an exact archive path with `/` separators; `read_entry` returns
the entry's bytes and checks its size and CRC-32. Stored, deflated, and
ZIP64 entries are supported. Writing archives and reading encrypted entries
are not supported.

<!-- rain-example: program -->
```rain
#import Console
#import File
#import Zip

main :: (args: [] string) [failed: string] {
    if args.count != 3 then fail: failed = "usage: zip_read ARCHIVE ENTRY"

    if archive := File.read_file(args[1]) is {
        case absent: fail: failed = "Archive does not exist"
        case os_error: fail: failed = "Could not read archive: «os_error»"
    }

    if entry := Zip.find_entry([] u8'archive, args[2]) is {
        case absent: fail: failed = "Entry does not exist"
        case bad_zip: fail: failed = "Invalid archive directory"
    }

    if bytes := Zip.read_entry([] u8'archive, entry) is {
        case bad_zip: fail: failed = "Invalid entry data or checksum"
        case unsupported: fail: failed = "Unsupported or encrypted entry: «unsupported»"
    }

    write(string'bytes)
}
```

For networking:

- **`Network`** opens TCP connections (`Network.connect`), listens and accepts
  (`Network.listen`, `accept`), gives up on an end that's stopped answering
  (`timeout:`, `set_timeout`), and works across Windows, Linux, and macOS.
- **`Tls`** implements a pure-'rain TLS 1.3 client with X.509 certificate
  verification, powering HTTPS on Linux and Android alongside Windows WinHTTP,
  macOS NSURLSession, and Web `fetch`.
- **`Http`** provides HTTP/HTTPS requests (`get`, `post`, downloads with
  progress) across all five targets, plus a server side (`Http.serve`) and CGI
  support.
- **`Ssh`** provides an SSH client with SFTP file transfer (`aes256-ctr`,
  `hmac-sha2-256-etm`).
- **`Mail`** sends mail through an account's own server (`Mail.send`, SMTP
  over TLS on port 465, signed in by an app password), with HTML,
  attachments and text in any language.
- **`Peer`** wraps WebRTC data channels for browser-to-browser messaging in
  `-os:web` programs.

## Graphics, UI, shaders, and platform services

- **`Window` & `Draw`:** Create windows and draw 2D geometry, shaders,
  rotated/tinted images (`draw_image` with `angle:` and `tint:`), scaled text
  (`draw_text` with `scale:`, plus off-thread `request_text` / `make_text` /
  `keep_text` and `ink_box`), gradients, and light layers. Choose a renderer
  via `#import Draw(RENDERER: .VULKAN)` (`.D3D11`, `.GL`, `.METAL`, `.WEBGPU`,
  `.SOFTWARE`, or `.GDI`).
- **`Shader` & `Compute`:** Write shaders directly in 'rain (`Shader` stages
  compiling to `.GLSL_330`, `.GLSL_430`, `.GLSL_ES_300`, `.HLSL_5_0`, `.SPIRV`, `.MSL`,
  `.WGSL`, or `.CPU` via `Software_Pipeline`), and dispatch GPU compute shaders
  portably through `Compute`.
- **`UI`:** Immediate-mode panels (`panel(id:)`), buttons, bare picture
  buttons, quiet sliders, `Line_Edit`, scroll areas, `Widget.clip`, RTL
  layout, touch gestures, `unfocus`, and `draw(floating: false)` /
  `draw_floating` for layered custom drawing.
- **Direct graphics APIs:** `GL` (OpenGL core 3.3–4.6 on Windows, Linux,
  macOS), `Vulkan` (Windows, Linux, macOS/MoltenVK, Android), `D3D11` /
  `DXGI` / `D3D` (Windows), `Metal` (macOS), and `WebGPU` (Web).
- **Fonts & images:** `Font_Files`, `Text_Shape`, `Typefaces`, `Image_Files`
  (PNG with RGB/RGBA, JPEG, QOI), `SVG`, and `Icons` (`ink_middle`).
- **Platform modules:** `OS_Windows`, `OS_Linux`, `OS_MacOS`, `OS_Android`,
  `OS_Web`, `Cocoa`, `X11`, `Wayland`, and `DBus`. Guard platform-only code
  with `#if #program.os == .LINUX` (or `#if POSIX`, `#if LINUX_KERNEL`).

## Tools that read 'rain source

`Rain_Lang` exposes the compiler's lexical, parsing, and layout rules as a
library:

```powershell
.\bin\rain.exe -query:module Rain_Lang
```

- `Rain_Lang.lex(source)` returns a `Lexed` with `tokens` and `errors`
  (1-based lines and code-point columns, byte `start`/`end` offsets, and
  unverified candidate `fix` edits).
- `Rain_Lang.parse(source)` parses into a `Parsed` syntax tree matching the
  compiler's `-ast` output (`children`, `extra_of`, `write_ast`).
- `layout_of`, `text_of`, `reformat`, and `canonical(source)` convert between
  custom styles and `STYLE.md`'s canonical layout (matching `rain -canonical`).
- Style diagnostics match the compiler's `STYLE.md` checks. See
  [the module interface](../modules/Rain_Lang/Rain_Lang.rain).
