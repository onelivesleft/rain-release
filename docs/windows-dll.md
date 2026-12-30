# Windows DLLs

Build a library with `rain -dll -out:sample.dll sample.rain`. By default
the output uses the program's name and a .dll extension. Use ordinary,
uniquely named top-level procedures with a body and C's calling convention.
A library needs at least one export and needs no main.

<!-- rain-example: declarations -->
```rain
sum :: (x: i32, y: i32 -> i32) #c #export { return x + y }
```

Check it as any program, `rain -check:all sample.rain`: with an export and no
main, it's checked as a library, for Windows alone. Where the source has a main
too, add `-dll` to check it as one. The program's own `faults:` handlers are the
library's, set by `rain_start`.

Load the absolute path with `OS_Windows.load_library`. Resolve the exported
names with `procedure_address` and check the addresses before calling them.

1. Call `rain_start` once after loading. Both Runtime exports take no
   arguments and return nothing. They run explicitly outside the loader lock.
2. Call the exports using their exact signatures. Keep a library's arenas,
   callbacks and owned resources within its lifetime.
3. Stop its workers, detach callbacks and release external handles. Call
   `rain_stop` on the thread that called `rain_start`, then `free_library`.

For a game reloaded as it's played, use the [Live_Reload module](../modules/Live_Reload/Live_Reload.rain),
which does all this: one source, an ordinary program by any preset but the one with
`Live_Reload.LIVE: true`. [Its example](../modules/Live_Reload/examples/catch.rain).

For live updates of your own, build to a second filename. Check the new API version
and decode the saved state before retiring the working library. A buffer
owned by the host and numbered fields encoded by Data_Files let a new
build restore state even when fields move. Never retain function pointers,
strings or slices into a library after unloading it.
