# Starting a project

[Guide index](README.md) · Next: [Getting started](getting-started.md)

For an agent (or a person) starting a program in 'rain. Do these in order, and
write no code before step 5: 'rain comes with about 150 modules, and most of
what a new program needs is in one already. An agent that doesn't look writes
it again, or reaches for another language.

`rain` here is the compiler: `bin/rain.exe` on Windows, in 'rain's own folder,
unless it's on the PATH.

## 1. Settle what the program is

From what the user asked: what it does, which systems it's for, whether it has a
window or a command line, what it keeps between runs, and how people will get
it. Settle too what it could lose for them (files it deletes or writes over), and
how they'd get it back. Ask the user only what you can't tell, and what would
change which modules you choose.

## 2. Read the list of every module

```sh
rain -query:modules
```

It's a line a module, with what each is for. Read all of it, once, from start
to end. Don't search it for a word instead (`rain -query:modules png`): a search
finds only what you thought to look for, and the list is there for what you
didn't. If your tools cut long output short, read the rest from wherever they
kept it, or send the output to a file and read that: a list with its middle
missing isn't the list.

As you read, note each module that might serve any part of the program,
including the parts nobody has mentioned yet: its settings, its saved files, its
errors' messages, its sounds, its icons, its text in other languages, its tests.

## 3. Read the interface of each one you noted

```sh
rain -query:module Storage
```

That's the comment that says how the module is used, and its `module` block:
every declaration a program can use, with its comment. It's all you need, so
don't open the module's source files. Read it all, not only the procedure you
came for: the opening comment first, then the declarations.

- **Read what you noted, not all of them.** The list is about 25 KB; every
  interface together is 4 MB.
- **One query at a time, if your tools cut long output short.** Many interfaces
  are 20 to 60 KB. Read the rest of each from where it was kept before you ask
  for the next, which may be written over it.
- **A big one, a name at a time.** The bindings of a whole library or system
  (`Vulkan`, `D3D11`, `GL`, `WIC`, `Steam`, `Epic`, `Raylib`, the `OS_` modules)
  run to hundreds of kilobytes: read the opening comment, then ask for a name,
  `rain -query:module Vulkan.create_buffer`. When there's none, it lists the
  names that hold the word. It looks at names only, not comments, so try
  several words before you say something isn't there.
- **`Runtime` is in every program**, with no `#import`: arenas, growing arrays,
  pools, thread groups and channels. [Memory](memory.md) is how they're used,
  and has what's part of the language itself, `thread(...)` and `join`. Read it
  whatever the program is, then ask for the Runtime's by name
  (`Runtime.Pool`).
- **Where two would do, take the higher**, unless it lacks something you need:
  `Draw` before `GL`, `Http` before `Network`, `Camera` before
  `Media_Foundation`, `File` before `OS_Windows`. The higher one works on every
  system it says, and the lower is what it's made with. A backend
  (`Draw_Vulkan`, `Compute_D3D11`) isn't imported: a parameter chooses it,
  `#import Draw(RENDERER: .VULKAN)`.
- **Check its systems.** A module that's for one system alone says so in its
  comment.
- **Look for its examples**, whole programs that use it: list the folder
  `modules/Name/examples/` in 'rain's own folder, which many have.

## 4. Say what you'll use

Tell the user, in a few lines, the modules you've chosen and what each is for,
and anything the program needs that no module does. A module that's missing is
worth saying, not working round: offer to write it, in 'rain, in the project's own
`modules/` folder (or in 'rain itself, where the user works on 'rain too).

Then go on, unless something's missing that changes what the program can be or
what it could lose for them: wait for their answer to that.

Some modules need something fetched, or the user's agreement, first (`Steam`,
`Epic`, `Google_Play`, `Icons`, `Mail`): their comments say what. Ask before
fetching anything.

## 5. Make the project

```text
my_app/
  AGENTS.md              # below
  .gitattributes         # * text=auto eol=lf
  .gitignore             # build/
  src/
    main.rain            # the program's declaration, its #imports, and main
    main.tests.rain      # its tests: found by -test, never #included
    modules/             # modules of its own, if it has any
  assets/                # what it reads as it runs (File.read_asset)
```

The first thing in `main.rain` is the program's declaration, with the version of
'rain it's written for: [getting started](getting-started.md#program-build-settings-and-presets)
has one to copy. Give it `output_folder: "../build/"`, so what a build makes
stays out of the source, and `systems:` if it isn't for all of them.

Read [STYLE.md](../STYLE.md) and [AGENTS.md](../AGENTS.md) before writing the
rest. The compiler holds code to the first, and the second says how to build,
test, query and debug.

Then build the smallest program that uses the main modules together (a window
with something drawn in it, a file read and its answer printed), and run it
before writing more.

`rain` keeps a record of how much memory a debug build used, `main.rain_usage`
beside `main.rain`: commit it with the code.

## 6. Write the project's AGENTS.md

It's what the next agent reads, which won't have read the list. Start from this,
filled in, and keep it true as the project changes:

````markdown
# Working on My App

What it is, who it's for, and the systems it runs on, in a few lines.

It's written in 'rain. RAIN_FOLDER/AGENTS.md says how to build, test and debug
'rain programs, and RAIN_FOLDER/STYLE.md how the code is written.

## Only 'rain

Everything here is written in 'rain, the throwaway too: a script to read a file,
convert one or count something is a `.rain` file in `build/`, run with
`rain -run file.rain`. Don't switch to Python, Node or another language because
it has a library for something: look for a module first, and if there's none,
say which is missing.

## Modules

Chosen from the whole of `rain -query:modules`:

- `Draw`, `Window`: the window and everything in it.
- `Data_Files`: saved games.

Looked at and not used: `Storage` (a save is too big for it).
No module does: matchmaking.

Before writing something a program in general might need, or starting on a part
unlike what's here, read that list again: it's a line a module.

## Building and testing

```sh
rain -run src/main.rain        # build it and run it
rain -test:src/main.rain       # its tests
rain -check:all src/main.rain  # every preset and system, before finishing
rain -publish src/main.rain    # what's given to people
```
````
