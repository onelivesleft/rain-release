# Vulkan

`#import Vulkan` binds Vulkan 1.4, generated from Khronos's Vulkan-Headers
**v1.4.368** registry. It includes all core commands and types through 1.4,
`VK_KHR_surface`, `VK_KHR_swapchain`, the Win32, Xlib, Wayland, Android, and
Metal surface extensions, portability enumeration, `VK_EXT_debug_utils`,
`VK_KHR_acceleration_structure`, `VK_KHR_ray_query`,
`VK_KHR_deferred_host_operations`, `VK_EXT_mesh_shader`, `VK_KHR_present_id`,
and `VK_KHR_present_wait` (plus promoted `VK_KHR_synchronization2` blocks
depending on them). It does not bind every vendor extension or Vulkan SC.

Windows needs an installed `vulkan-1.dll`; Linux needs `libvulkan.so.1` and
glibc; Android apps link `libvulkan.so` (`Vulkan.loaded()` is `false` in
Android console programs). The module uses the system's loader, not an SDK
installation. The small Windows import library is supplied in `lib/vulkan.lib`.

macOS has no Vulkan of its own: it runs on MoltenVK, Vulkan over Metal
(`brew install molten-vk vulkan-loader`). Its loader is found as the
program runs, not linked: `libvulkan.1.dylib` beside the program, then the
system's library paths, then Homebrew's (`/opt/homebrew/lib`,
`/usr/local/lib`), and failing those, MoltenVK's `libMoltenVK.dylib`
itself in the same places. `Vulkan.loaded()` says whether one was found
(`load_global` gives a dispatch of nulls if not). MoltenVK is a
*portability* driver, which the loader lists only to an instance that
asks: give an instance `Vulkan.INSTANCE_EXTENSIONS` and
`Vulkan.INSTANCE_FLAGS`, and a device `Vulkan.DEVICE_EXTENSIONS`, which
are what each system needs (none, elsewhere):

```
info := Vulkan.make_instance_create_info(flags: Vulkan.INSTANCE_FLAGS, application_info: ^application,
                                         enabled_extension_names: Vulkan.INSTANCE_EXTENSIONS)
```

Start with [examples/devices.rain](examples/devices.rain):

```
bin/rain.exe -run modules/Vulkan/examples/devices.rain
```

It enumerates physical devices, creates a logical device and transfer
buffer, queries memory requirements, and destroys the objects. It requests
Vulkan 1.0 so it also works on older drivers. Binding 1.4 does not require
every driver to support 1.4: query `enumerate_instance_version`, inspect the
physical device's API version and feature structures, and enable the
features and extensions you use.

## Triangle example

[examples/triangle.rain](examples/triangle.rain) draws the same colored
triangle as the GL and D3D11 examples. It uses Vulkan 1.3 dynamic rendering
and requires a device with that feature and swapchain presentation support.
It handles resizing and minimization; Escape closes the window.

```
bin/rain.exe -run modules/Vulkan/examples/triangle.rain
```

Add `--smoke` after the filename to draw 120 frames, resize halfway through,
and exit. It makes its window's surface with `create_window_surface`, the
same call on Windows, Linux and macOS (a CAMetalLayer on the window's
view, through `VK_EXT_metal_surface`), and its create-infos with the `make_`
builders.

Its shader is written in 'rain, in the example (`Triangle :: shader {
... }`), and `Triangle(.SPIRV)` is its SPIR-V, written by rain while
compiling, so building and running it needs no shader compiler. A
shader's code makes what a pipeline takes: `create_shader_modules(code)`
(and `create_compute_module` / `create_mesh_modules`), `vertex_input_for(code)`
(the vertex input's binding and attributes), `descriptor_bindings_for(code,
set: 0)` (each descriptor set's layout, `0..MAX_SETS - 1`),
`descriptor_set_count_for(code)`, and `push_constant_range_for(code)`. Rain's clip space has y
up, Vulkan's down, and rain's SPIR-V turns y over so the image is upright:
so a triangle anticlockwise in rain's clip space is anticlockwise as
Vulkan reckons it (on the screen), and a pipeline that culls keeps
`front_face` `.COUNTER_CLOCKWISE` for GL's anticlockwise front.

## Calling conventions

Commands come in three dispatches, each a struct of addresses:
`load_global()` gives a `Global_Dispatch` (instance creation and global
enumeration), `load_instance(instance)` an `Instance_Dispatch` (the
instance's commands and its physical devices'), and `load_device(instance,
device)` a `Device_Dispatch` (the device's commands and its queues' and
command buffers', through `vkGetDeviceProcAddr`). A command is called on
its dispatch. Single-object `create_*` and `allocate_*` commands also have
`#with` forms (`with buffer := device_api.create_buffer(info)`), and helpers
such as `memory_type_of`, `create_bound_buffer`, and `Headless` (`create_headless`,
`upload`, `download`) simplify common memory and offscreen setup. One whose first parameter is the instance or the device takes
it from the dispatch: `device_api.create_buffer(info)`,
`instance_api.destroy_instance()`. One that takes a physical device, a
queue or a command buffer is given it: `device_api.cmd_draw(commands, 3, 1,
0, 0)`. Discard a dispatch when its instance or device is destroyed.

A command the loader or driver didn't give is null in its dispatch, and
calling it is the `UNREACHABLE` fault, in a release build too, as a call
through null would be. A program that may run without one (an extension it
didn't enable, a newer version's) checks it first: `if
device_api.vkCmdBeginRendering != null`.

Names follow the GL and D3D11 bindings: `vkCreateBuffer` becomes
`create_buffer`, `VkBufferCreateInfo` becomes `Buffer_Create_Info`,
`VkExtent2D` `Extent_2D`, `VkSurfaceKHR` `Surface_KHR`, and fields use
snake_case without pointer prefixes. Enum members drop the type's name,
vendor suffix and `_BIT` (`.TRANSFER_SRC`, `.R8G8B8A8_UNORM`, `.FIFO` of
`Present_Mode_KHR`, `.SHADER_READ` of `Access_Flag_Bits2`); a member of
another vendor than its type keeps its own (`.SUBOPTIMAL_KHR`), and names
that would start with a digit start with `VALUE_`. An open enum's other
values are `UNDECLARED`, not GL's and D3D11's `OTHER`, since some of
Vulkan's have a member of that name (`Physical_Device_Type.OTHER`). An
enum alias whose name differs once its prefix and vendor are gone is
another name for its value (`Stencil_Face_Flag_Bits.STENCIL_FRONT_AND_BACK`
beside `.FACE_FRONT_AND_BACK`). A
parameter that would be named `api_version` or `return` ends in `_value`.
A struct's fixed array of C's text (a physical device's `device_name`, a
`[256] u8`) is a string by `Vulkan.fixed_text(properties.device_name)`, to
its 0.
`s_type` defaults to the correct discriminator. Structs retain C layout and pointer fields, including
`next`, so feature and extension chains work. `Bool32` fields keep their
32-bit ABI: a `Bool32` is a distinct `u32` whose `operator?` makes it a
condition (`if features.dynamic_rendering`, `bool'x`), given `TRUE` or
`FALSE` (`clipped: Vulkan.TRUE`); scalar boolean procedure
parameters/results use `bool`.

A struct whose arrays and strings C points at has a builder, named for it:
`make_instance_create_info(enabled_extension_names: names)`,
`make_submit_info(wait_semaphores_value: waits, command_buffers: commands)`.
Each array is a view and each string a string; the builder sets the counts
from the views (a count several share is that of those given, so a write
of only `buffer_info` counts its buffers; each given must be of it, or
it's an assert; one whose array C can go without, as a binding's
`descriptor_count` with no `immutable_samplers` or dynamic viewports'
`viewport_count`, is a parameter too, the last), copies each string with C's 0 in the current
arena, and points at each view's elements where they are, so they must
last as long as the struct is used (a local array, not a `⟦...⟧` written in
the call). Every other field is a parameter with its default (`⟨⟩`), so a
call names only what it sets. (A parameter named as a command is, as
`wait_semaphores` is, ends in `_value`.)

A window's surface: `instance_api.create_window_surface(w.handle)`, on an
instance made with `SURFACE_EXTENSIONS` (this system's surface extensions —
two on Windows/macOS/Android/X11 Linux, three on Linux when Wayland is also
enabled). On Linux X11 it's made on an Xlib connection of the module's own,
opened the first time and kept (Window speaks X11 itself, with no Xlib
connection to share); under `Window(BACKEND: .WAYLAND)` it uses Wayland's
surface, and on Android `VK_KHR_android_surface`.

Counted pointers become views and counts come from those views. An empty
enumeration view queries the count; fill a sized writable view on the next
call and retry on `.INCOMPLETE`. Allocation outputs whose count comes from
an info struct are writable views checked against that count. Const required
struct pointers become values; writable structs take `*` parameters so
their initialized `s_type` and `next` chains survive. Optional struct
pointers remain pointers, and allocators default to null. Optional input
strings use `""` for null (for example, an extension query's layer name).

Scalar outputs become results. A command whose success codes (vk.xml's
`successcodes`) include more than `VK_SUCCESS` also returns its `VkResult`
as `status`: `.TIMEOUT`, `.NOT_READY`, `.INCOMPLETE`, `.SUBOPTIMAL_KHR`
(each such command's comment lists its own). Any other result is named for
what the command gets (`get_buffer_device_address` gives
`buffer_device_address`; a presentation-support query `supported`).
Negative results fail with `[vk_error: Result]`. Loading an address does
not enable an extension or feature. Callback types
(`Debug_Utils_Messenger_Callback_EXT`) are `#any_thread`: Vulkan calls one
on whichever thread made the call that causes it.
The allocation, synchronization, object lifetime and valid-usage rules
remain Vulkan's; these wrappers do not provide a renderer or allocator.

C's unions are structs whose members share bytes (`#overlay`): a
`Clear_Color_Value`'s `float32`, `int32` and `uint32`, a `Clear_Value`'s
`color` and `depth_stencil`, written by the member meant, `⟨color:
⟨float32: ⟦0.1, 0.2, 0.3, 1⟧⟩⟩` or `⟨depth_stencil: ⟨depth: 1⟩⟩`, and C
bit-fields use `struct #bits(u32)` (as in `Acceleration_Structure_Instance_KHR`).
Debug-utils bindings provide typed callbacks, messenger creation, object names
and command/queue labels.

Validation is as GL's and D3D11's debug builds have it, but asked for: where
`has_validation_layer(globals)` says Khronos's layer is installed, enable
`VALIDATION_LAYER` and `EXT_DEBUG_UTILS_EXTENSION_NAME` at instance
creation, then `instance_api.validation_messenger()`, whose callback makes
each error the layer reports an assert in the call that caused it. The
triangle example does so in a debug build.
