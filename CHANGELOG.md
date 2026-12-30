# Changelog

## 0.1.0

Source revision: d333489adc9d663b95049664d4d0be8aeb4c53ba

- Feature: OpenGL on Android: GL and Draw's GL renderer draw through OpenGL ES 3, and shaders are written as its GLSL, .GLSL_ES_300
- Fix: Controller on Android knows its pads by the system's own list: a keyboard isn't one, one unplugged is gone, each has its name and kind, a press shorter than a frame is seen, and a D-pad of keys stays held as a stick moves
- Fix: An Android app's window has no hidden title bar, whose height Window's uncovered counted as covering its top
- Feature: app_bundle: true has -publish write an Android app's bundle for Google Play, NAME.aab, beside its APK; an app built on Windows finds its assets in folders of their own
- Fix: A test run in a page (-in_browser) reads its program's assets: File.read_asset found none there
- Feature: A backtick takes an assignment, `global names[id] = "«a» «b»", whose memory then goes in that arena, where it needed a block with only the assignment in it
- Fix: Font_Files' comparison with FreeType holds a glyph whose contours overlap to FreeType's at the same size, pixel by pixel
- Feature: Window's block_capture keeps a window out of screenshots, recordings and shared screens, on Windows, Android and macOS
- Fix: -query:catalog gives each parameter named _ its own type, and rain's own checker follows #fields_of into the structs a struct extends or holds as _
- Feature: Render_Graph.compile_ahead makes compute shaders' pipelines side by side on threads (Renderer_3D.create takes a program's own to start beside its), and Audio.open_ahead opens the sound's device while a program loads
- Fix: The compiler review's bugs: a crash in release builds, WebGPU shaders with no texture type, working code called unreachable, an overload that depended on an earlier call, checks on several threads that could miss or reorder errors, builds that differed each time or now and then broke, and web programs' constants refused
- Fix: Deflate's adler32, which checks every zlib stream read, takes about an eighth of the time it did
- Fix: An error naming a value an enum hasn't says where the enum is declared
- Fix: The compiler and its linker are faster (about four times on a big program)
- Fix: -check:all, and an editor's check, no longer say a fault handler can't use the main thread's globals because of a thread that only a module's procedure the program never calls would start
- Feature: File.move_to_trash moves a file or a folder to the system's trash (Windows' Recycle Bin, Linux's and macOS's trash), where its user can get it back; it never deletes for good what the trash can't take, but fails with unsupported
- Fix: Font_Files' comparison with FreeType passes on macOS's fonts: a fixed-width font's listed widths, which FreeType passes over, and distance fields FreeType draws inside out, each checked against its own picture
- Feature: Font_Files.subset: a font file of only some of a font's characters, for a program to carry
- Feature: Game_Services, one interface to Steam, Epic, Google Play and Game Center (sign-in, achievements, leaderboards, saved games and selling), or kept on the device with no store; a plain start and stop in each of the four; StoreKit, the App Store's in-app purchases; Google_Play.load_game's result, which didn't compile; and Game_Center's negative scores and error codes, which faulted
- Feature: Google_Play: things sold in an Android app by Google Play, Play Games' achievements, leaderboards and saved games, and asking for a rating; a module's own Java packed into the apps that import it
- Feature: The icons tool finds icons by what they mean or show, and draws them: rain -run tools/icons/icons.rain find go back -picture:found.png, from words written for every icon of Material Design Icons, Tabler, Lucide, Heroicons, Phosphor, Bootstrap and Material Symbols; draws a program's icons as each set has them (compare); and opens a window for the user to pick icons and variants in, printing what they picked (browse)
- Breaking change: A program names its icons Icon.HOME (Icon.MDI_HOME, from several sets) in place of icon(Mdi.HOME): icons/icons.rain has only the icons it names, not every name of each set. The icons tool's update says which are of the old form
- Fix: rain's own modules, tools and nephos index their tables by key and their pools by handle, in place of get, set and look_up
- Breaking change: Indexing a type of your own is three operators, operator[] to read an element, operator[]* to change it in place and operator[]= to assign it, in place of one operator[] that gave a pointer; a Table is indexed by its keys (counts[word] += 1) and a Pool by its handles
- Feature: iOS programs for real iPhones and iPads: -device builds one signed by your certificate and provisioning profile and, with -run, installs and runs it; -publish writes an .ipa; tools/ios/signing.rain has Xcode make what it's signed by; and the Runtime reserves only the address space a device has
- Feature: iPhone and iPad programs, -os:ios: an app built by Xcode's clang and signed for the Simulator, which -run starts, its window UIKit's; and Game_Center, Game Center's sign-in, achievements and leaderboards on iOS and macOS
- Feature: -profile of an iOS program, in the Simulator, its run ended as the app is left; and -seconds:n (or Ctrl+C) ends a macOS or iOS program's -profile with its report
- Feature: Live_Reload: a game whose code changes while it's played, chosen by its preset and an ordinary program by any other; a module can be given a type made from another module's (Record(State: Game), its Game holding a Draw.Image)
- Fix: bin/rain-macos is built from this release's source
- Fix: On macOS, an emoji made of several (a skin tone, a family, a profession, a keycap) is drawn as one: Text_Shape reads Apple's morx table, which also gives its fonts with no GSUB their ligatures and joined letters; and Video leaves no empty file for a video with no frames, and refuses one past 8192 pixels a side, which never finished
- Feature: nephos draws a blank row between two cases where either has its code below it, the file as it was, in the Standard and Airy styles: Blanks Round Long Cases, in the Settings panel's Style rows, turns it off
- Feature: nephos shows 'rain's blank lines as you like: fewer in code, or none, and from none to four between declarations, the file as it was
- Feature: nephos types a literal's ⦃ ⦄ by Alt+Shift+[ and ], a type's parameters' ⟨ ⟩ by Alt+, and Alt+., and a field's notes' ⌈ ⌋ by Alt+Shift+9 and 0
- Feature: nephos lines up fields' types, constants' values, assignments and the comments after code in columns, drawn so without a space more in the file; three rows of its Settings panel turn each off
- Fix: a field a struct has from one it extends has its declaration in -query:catalog and nephos: a double click goes to it, and it's offered after a dot; nephos also reads what a program's included files include
- Feature: nephos shows an if's return, break, continue or fail: after its then or on the next line, as you like, the file as it was (Rain_Lang.Style's jumps)
- Feature: nephos lines up struct fields' ids (level: i64 #2) in a column, in every ready-made style but Python-like: Line Up Fields' #ids, in the Settings panel's Style rows, turns it off
- Feature: nephos runs on Linux, drawing with OpenGL (preset linux, or tools/install.rain, which builds it there), and builds for macOS; OS_MacOS has Unix sockets, spawn_detached and real_path, OS_Linux real_path, both a file's user, and Window bring_to_front and is_maximized
- Feature: nephos draws a long line of 'rain over several rows, split at its parameters, arguments, conditions and statements, with no line break more in the file; two rows of its Settings panel set how long a line can be and turn it off
- Feature: nephos has View: Reset Theme to Default, which takes out the user's own colour rules (the Theme page's Undo brings them back)
- Fix: nephos no longer pushes a procedure's short names (x, y) away from their values to line up with a longer one, and a line drawn over several rows has its number on the first alone
- Feature: nephos lines up the types and defaults of a long signature's parameters, and a long literal's named fields, where it draws them a row each
- Feature: What a windowed program's main fails with is shown in a message box on Windows where its standard error goes nowhere, and the installer builds nephos to draw with Direct3D 11 where the computer has no Vulkan 1.3 (-renderer: chooses; Draw_Vulkan.is_supported says)
- Feature: nephos shows 'rain in more styles, the file as it was: a switch's cases level with it, their bodies lined up or on rows of their own, enums' members a row each, one-line blocks opened out, long numbers' digits grouped, sections' headings under a line across, short blocks joined on a row, imports folded, short items packed, last commas left out, hex in small letters, and spaces before ( and :, in { } and round products (Rain_Lang.Style's cases_indented, items_packed, last_commas, hex_lower, space_before_parentheses, space_before_colons, spaces_in_blocks and products_tight); with styles ready made to pick from, Compact, Airy and Python-like, the user's own kept
- Feature: nephos's Settings panel sets the style 'rain is shown in, seen in the open files at once with undo kept, a command shows files as they are instead, and lines have the file's own numbers in any style
- Feature: docs/new-project.md, what an agent does before writing a new program: read rain -query:modules whole, then the interfaces that might serve. Every module's line there says shortly what it's for, which a test and the release updater check; and rain -query:module Runtime gives its interface, not its whole file, and finds its names
- Fix: Font_Files' and Regex's locals named operator, which read as an operator's name, have names of their own
- Feature: Rain's player (tools/wasm/play.rain) plays web programs that draw by WebGPU, through Vulkan 1.3 (the module Web_Host_Vulkan); and a draw of the WebGPU module's given a comparison sampler no longer spoils the commands after it in a page
- Feature: Every program says the rain it's written for, a script too: program { rain: "0.1.0" }, a declaration with no name, is all it needs. Building one with no declaration adds the line, and upgrades it first if it's an older rain's; publishing one with no name is an error. And one program -run several times at once is built once
- Fix: A release has the tools that sign Android, iPhone and iPad apps, which the compiler says to run, and its guides say how, and link only to what's in it
- Breaking change: operator can't be a name (a local's, a parameter's, a field's): it only starts an operator's, operator+ ::, and a local or a parameter can't have a built-in type's name (i64, string). rain-upgrade leaves one that does: rename it by hand
- Fix: A web program can't reach outside its memory in rain's runner and player; a DLL keeps its program's fault handlers, and the exports its tests call, and its source can be checked; Linux gamepads' face buttons and lost events; any request method in the player
- Feature: Set, a hash set whose items keep the order they were added (seen.add(name), if seen.add_new(name), seen.contains(name)), in place of a Table of bools
- Fix: A program that imports Raylib is linked with the system's libraries raylib needs wherever the program is, as 0.0.1's was: the faster compiler since had left them out
- Fix: rain's own checker (modules/Rain_Lang) can check a program as macOS's, and the tests that expected older messages, or what macOS hasn't, are put right
- Fix: SVG reads masks and clip paths, which it passed over: an icon drawn through one was a filled square, or whole where it should be cut
- Fix: SVG reads <use>: a shape a file defines once and draws by its id was left out (Bootstrap's apple icon was blank)
- Fix: Laying out right-to-left text and emoji leaves no growing arrays in the caller's arena, where each took 4 MB of a web program's memory
- Fix: The check that tree-sitter-rain's grammar parses every file here passes over the programs kept in an older rain's syntax
- Breaking change: A struct's literal is written in ⦃ ⦄ and a type's parameters in ⟨ ⟩: Vector2⟨f32⟩⦃1, 2⦄, struct⟨T: Type⟩, Table⟨string, i64⟩, Thread⟨-> i64⟩ (each old form is an error with its fix, and rain-upgrade moves a program of them)
- Feature: rain-upgrade parses a program as the rain it's written for and writes it in today's: every file and module of its own, not only its main one, and its usage record's lines, so their history is kept
- Feature: OS_Web.in_player() says whether a web program is in rain's own player, whose window closes as it ends, not a browser's page
- Feature: tools/wasm/play.rain plays a windowed program built for the web in a window of its own, with no browser, on Windows and Linux (RAIN_BROWSER=player has -run -os:web use it), by Web_Host.start_program; Audio.generate makes stereo sound; and Http.make_request makes a request by any method
- Feature: Console programs and tests built for the web run with no browser and no Node on Windows and Linux: -run -os:web and -test -os:web use rain's own runner, tools/wasm/run.rain, by the new modules Wasm and Web_Host (a Mac still uses Node); and Console.read_line reads a web program's input outside a page
- Feature: The WGSL module reads a shader's WGSL, as rain writes it, and writes it as Vulkan's SPIR-V, for web programs' shaders to be drawn with no browser; and a vector shifted or masked by a number in a shader is written as WGSL that a browser takes, and as SPIR-V that Vulkan does
- Feature: Build a Windows DLL with -dll and expose #c procedures by name with #export, so a host can load and replace game code while running
- Fix: On Windows, a file whose name has half of a surrogate pair on its own opens by the path rain gives for it, from a folder's listing, a file dialog, a program's arguments, the environment or Storage (OS_Windows.text_of takes a view of units too)

## 0.0.1

- Initial release of the 'rain compiler binaries for Windows (x64) and Linux (x64).
- Runtime, standard library modules, module tests, `nephos` IDE source, `tools/install.rain`, and `tools/rain-upgrade.rain`.
- User guides, tutorials, checked examples, style guide, and agent reference (`AGENTS.md`).
