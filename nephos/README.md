# nephos

An editor for 'rain.

## Windows build

From the repository's folder, run `bin/rain.exe nephos/nephos.rain`, which
makes a debug build, `nephos/nephos.exe`; `bin/rain.exe -publish -pdb
nephos/nephos.rain` writes the release build into `bin/nephos.exe` (`-release`
alone builds it into rain's build folder, leaving `bin/` be). The program
declaration's `icon: "nephos.ico"` makes `nephos.ico` the executable's icon in
Explorer and its windows' icon. `icon.rain` embeds `nephos.ico`,
`rain_published.ico`, and `rain_usage.ico` with `#data` so `--install` can
write the file-type icons.

It draws with Vulkan 1.3. For a computer whose graphics haven't that, build it
to draw with Direct3D 11, `-set:Draw.RENDERER=.D3D11` after `-publish`:
`bin/rain.exe -run tools/install.rain` looks at this computer's graphics and
chooses (`-renderer:d3d11` or `-renderer:vulkan` says which).

`nephos/nephos.exe --install` (or the palette's `Preferences: Install nephos,
and Open .rain, .csv, .rain_published and .rain_usage Files With It`) copies
it, and its `.pdb`, to `%USERPROFILE%/nephos/nephos.exe`, the copy the MCP
server starts (`.mcp.json`'s `nephos`), so a build isn't stopped by one
running; one there that's running is moved aside. It also registers nephos to
open `.rain`, `.csv`, `.rain_published`, and `.rain_usage` files for this user
(`HKEY_CURRENT_USER\Software\Classes`), and adds a "Run 'rain" context-menu
entry on `.rain` files: a double-click shows the file in its project's window.
Where you'd chosen another program for `.rain`, Windows keeps that until you
pick nephos in Open With. Where you'd chosen one for `.csv`, the install opens
Windows' settings at nephos's page, to choose it there: Windows lets no program
make that choice for you.

The Claude app is an MSIX package, and Windows redirects what its processes
write to AppData and `HKEY_CURRENT_USER` to a copy of the app's own. So
nephos isn't installed in AppData, and `--install` automatically escapes the
MSIX package when launched from inside one so its registry writes reach the
real user hive. A window the MCP server starts is started by `nephos --start`,
which puts it outside the package, so it sees what a window you start sees.

## Linux build

On Linux, `rain preset=linux nephos/nephos.rain` makes a debug build,
`nephos/nephos`, and `rain preset=linux_release -publish
nephos/nephos.rain` (or `rain -run tools/install.rain`) the release build,
`bin/nephos`; on Windows, `bin/rain.exe` builds either too. It draws with
OpenGL 3.3, in an X11 window (XWayland's, under Wayland), so it needs the
system's libGL. Its fonts are its own, those of the web build.

`nephos --install` copies it to `~/.local/share/nephos/nephos`, which an
agent's MCP server runs, and gives it a `.desktop` file, an icon and the kinds of
file it opens: it's in the desktop's list of programs, and opens `.rain`,
`.rain_published` and `.rain_usage` files; for `.csv` files, choose it in the
file manager's Open With. There's no "Run 'rain" on a file's menu, but `nephos
--run FILE.rain` runs one in a terminal.

What Windows keeps in `%APPDATA%/nephos` (keys.json, style.json and the other
settings) is in `~/.config/nephos` (`$XDG_CONFIG_HOME/nephos`), and backups are
in nephos's cache folder, `~/.cache/Nephos/backups`. An agent's connection is
a Unix socket, in `/run/user/UID/nephos` (or `/tmp/nephos-UID`), which this user
alone can open. The checker is the `rain` in `bin/` in the project's folder or
one it's in, else checks.json's `compiler_path`, else the PATH's `rain`, else
`~/.local/bin/rain`. A picture's file is read by rain's own decoders, so not
WebP, TIFF, AVIF or HEIC.

There's a `macos` preset, which draws with Metal. It builds and is checked
with the others, but hasn't been run on a Mac yet, and `--install` isn't written
for one.

## Web build

`bin/rain.exe preset=web nephos/nephos.rain` builds nephos for a web page,
`build/nephos_web/nephos.js` and `nephos.wasm` (`bin/rain.exe
preset=web_release -publish nephos/nephos.rain` writes the optimized one into
`build/nephos_web_release/`). The page shows a public
GitHub repository, named by its address: `?arg=OWNER/NAME`, `?arg=OWNER/NAME@BRANCH`,
or a GitHub address, which can be a folder's (`/tree/BRANCH/...`) or a file's
(`/blob/BRANCH/PATH`, opened as the page starts). `bin/rain.exe preset=web
-run nephos/nephos.rain OWNER/NAME` serves it and opens it in the browser.

It's for reading: its files can't be edited or saved. It has the Files,
Search, Outline and References panels, but not Problems (it doesn't run the
compiler, or show the checker's errors, as the modules a repository imports
from elsewhere aren't there), Agent (nor the joined boxes one shows), Keyboard, Theme or Settings, and the
palette lists only what it can do (F1 opens it: a browser may keep
Ctrl+Shift+P for itself). A name double-clicked has its references listed, and
goes to its definition (a program block's `program` goes to its `main`, and a
constant it gives a value to that constant); Ctrl+clicked, it only goes there.
A search fetches each file it hasn't read yet (not pictures, fonts and the
like, or any over a megabyte), so a repository's first is slower than the
next. In the status bar, the repository's name and the file's path are links to
their pages on GitHub (the file's at the commit that's shown).

It starts with References under Files and Search, the editor beside them.
Each visitor's browser keeps the panels as they arrange them, how they set the
view (what view.json has: the text's size, the status bar's parts, which files
are shown) and their find options (find.json's: matching case, whole words,
regular expressions), in its local storage, the same for every repository;
"View: Reset Panels" puts the panels back.

A page has 4 GB of memory in all, so a program's names are catalogued from
its first 8 MB of source: past that they're coloured by their own file alone.

As the page starts it asks GitHub's API which commit the branch is at, and
for that commit's tree (two requests); each file is fetched from
raw.githubusercontent.com the first time it's read, and kept in the page's
own files (the origin's private file system), so it isn't fetched again.
GitHub allows 60 API requests an hour from an address without signing in,
which is 30 pages started, and 5,000 for each person signed in. The site's
page (onelivesleft_website's `scripts/update_nephos.rain` writes it) has the
visitor sign in with GitHub first, and leaves the token where nephos reads it
(`Nephos/github_token` in the page's local storage); "GitHub: Sign Out" in the
palette forgets it. It asks GitHub for no permissions, so it reads public
repositories alone. The page has to be served with the headers that
let it share memory between threads (`Cross-Origin-Opener-Policy:
same-origin`, `Cross-Origin-Embedder-Policy: require-corp`), as Raza's is.
It draws with WebGPU, and its fonts are its own, `fonts/`: Fira Code and
Open Sans, under the SIL Open Font Licence (`fonts/OFL.txt`,
`fonts/FiraCode-LICENSE.txt`), and DejaVu Sans for the symbols they lack
(`fonts/DejaVuSans-LICENSE.txt`).

## Using it

In review mode a click on code puts it in the Agent panel's message, in
place of what the last click put there; with Shift held it's added to it.

A file's saved when you save it (Ctrl+S, or Ctrl+K S for every file), not
by going to another: one with changes not saved has a ● by its name, and
closing the window, or opening another folder, asks what to do with them.
What's left unsaved is kept in `%TEMP%/nephos-backups` (Linux's
`~/.cache/Nephos/backups`), as is a version of
a file that something else wrote before you saved over it.

A 'rain file that parses is laid out as it's saved, as rain would lay it out
building it (STYLE.md's layout), in one step of undo; the Settings panel's
"'rain laid out as it's saved" turns that off.

It can be shown laid out as you like it: the Settings panel's Style rows (kept
in style.json) set the indent, where braces go (or hide them), `else`, and the
spaces inside brackets. Ready-Made Style goes between Standard, Compact, Airy,
Python-like and your own, which is kept as you try the others; a row changed in
one of them makes that yours. Jumps After an If puts each `return`, `break`, `continue` or
`fail:` an `if` controls after its `then`, or on the next line, whatever the
condition (Standard goes by that, as the file does). Its Line Up rows draw what's on lines
together in columns: fields' types and constants' values, a procedure's
assignments, fields' ids (`level: i64 #2`) and the comments after code, which
are on to start with, and case bodies, which aren't. The spaces between are only drawn, so
what's copied or saved has none of them. A line longer than Longest Line (120 to
start with) is drawn over several rows, split where its structure is: parameters
a row each (their types lined up with Line Up Declarations), other arguments as
many to a row as fit, a condition after each `and` and `or`. It's still one line
of the file, and of what's copied; Split Long Lines turns that off. Blank Lines
in Code can be Fewer (none round a `return` or another jump, or after a block)
or None, and Blanks Between is how many are shown between declarations, where
either's over several lines, from none to four. Those left out are only hidden:
the file keeps them, what's copied has them, and one the cursor's put on is
shown. Blanks Round Long Cases, on to start with, draws a blank row between
two `case`s (above the comment on the second) where either has its code below it
and the file has no blank line, and none between two that are on one line each;
Compact and Python-like go without.

A switch's cases can be level with its `if`, and their bodies on rows of their
own or lined up; an enum's members can have a row each, and a one-line block be
opened out over rows. Short Blocks Joined does the other way: a block of one
short line is drawn on its header's row, `if n > 1 { count += 1 }`, and Imports
Folded draws three or more `#import`s or `#include`s together as the first and
how many more. Put the cursor in either (or click what's drawn there) and it's
lines again, as it is while there's a problem in it. A long number's digits can
be grouped, a hex one's be small letters, a list's last comma left out, its
short items packed several to a line, spaces put before `(` and `:` or taken
from round `*`, `/` and `%`, and a section's heading drawn under a line across.

A change shows in the open files at once, undo goes on working through it, and
what's saved is still 'rain's own layout. "View: 'rain in My Style, or as Its
File Is" in the palette goes between the two. Lines keep the file's own numbers:
`12-13` is two of its lines shown on one, a line shown over several has its
number on the first alone, and a blank line left out is a number left out.

A `.csv` or `.tsv` file is a grid of cells. Its edit toggle (the pencil by its
name, or Shift+Space) goes to its text and back, and it's edited in both;
Ctrl+Shift+V does the same for any plain text file. Type over a cell, or F2 or a
double-click to edit what's there. Moving on from a cell puts in what's typed
and edits the next: Enter the row below, Shift+Enter above, Tab, Up and Down,
Left and Right past its text's ends, or a click; Escape stops, leaving the
cell it's in as it was. Alt+Enter is a new line in a cell. Select cells with Shift or the
mouse, or whole rows and columns by their numbers and letters; copying and
pasting goes to and from spreadsheets. The keys for lines are for rows:
Ctrl+Enter inserts one below, Ctrl+Shift+K deletes, Alt+Up and Alt+Down move,
Shift+Alt+Down copies, and the palette's `Edit: Sort Lines` commands sort by
the cursor's column. Its CSV commands insert and delete columns. The
find bar looks in each cell on its own, as what it says, never across two, and
what it replaces stays in its cell (a comma put in is in quotes). A column's edge drags, and
a double-click fits it to its cells. Word Wrap (Alt+Z) wraps the cells at their
columns' widths, each row as tall as its tallest. Saving writes only the cells you
changed anew: the rest of the file is as it was.

A cell that holds a picture's file as Base64 (or a `data:` URI) shows the
picture, its rows taller for it: drag the line under a row's number to size
them. Any other file's data it knows (a PDF's, a ZIP's) is shown as what it is
and how big. Paste a picture into a cell, or use the palette's `CSV: Put a
File's Data in the Cell (Base64)` and `CSV: Save the Cell's Data to a File`.

A picture's file (PNG, JPEG, GIF, BMP, ICO, QOI and, on Windows, WebP, TIFF,
AVIF and HEIC, where the system reads them) is shown as the picture: whole, no
bigger than it is, squares behind what can be seen through. A font's
(TrueType, OpenType, TrueType collections `.ttc`, WOFF; not WOFF2) is shown as
a page of it: its name, its
letters, a sentence at several sizes and its glyphs. A sound's (WAV, MP3,
Ogg Vorbis, FLAC) has a player: its button, or Space, plays it and pauses it; a
click on its waveform, a drag along it, or Left and Right move through it (Home
goes to its start); and a slider sets how loud it is. It stops when another file
is shown. Written again by something else, either is shown as it is now. An SVG
is its text.

An agent can show how something works as joined boxes (its `show_boxes`
tool): ask in the Agent panel, "how does a drag become damage?". Each
procedure the answer goes through is a box with the lines of it that matter, a
solid line from a call to what it calls, and a dashed one to what picks up
later what it's left. The agent gives only the files and the line numbers:
nephos reads the code. They're where the editor is, in two columns, or one
where it's narrow. A click on a line opens its file there (Alt+Left comes
back), and one on a … shows the lines cut. A box follows its code as the file
changes, and says so if the code itself is changed. They last until nephos
closes, and nothing's edited in them. `--boxes FILE.json` shows some as nephos
starts, from what the tool takes.

The find bar's options (case, whole words, regular expression) and the
Search panel's are kept, each its own, from one run to the next.

## Icons

`nephos.png` is the original painted artwork with transparency.
`nephos.ico` contains 32-bit images with alpha at 16, 20, 24, 32, 40,
48, 64, 96, 128, and 256 pixels. `rain_published.ico` and `rain_usage.ico`
are the file-type icons registered for `.rain_published` and `.rain_usage`
files.
