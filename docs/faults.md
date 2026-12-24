# Faults and assertions

[Guide index](README.md) · [Fail states](language.md#fail-states-and-faults)

Fail states describe expected outcomes handled at calls. Faults describe
invalid operations and assertions. Nonfatal fault handling is not exception
unwinding: if a handler returns, the operation uses its defined result.

## Defined results

| Kind | Trigger | Result if execution continues |
| --- | --- | --- |
| `overflow` | Integer arithmetic overflow | Two's-complement wrapping |
| `integer_divide_by_zero` | Integer division/remainder by zero | Zero |
| `float_divide_by_zero` | Float division/remainder by zero | IEEE infinity or NaN |
| `shift` | Negative or excessive shift | Zero, or sign fill for signed right shift |
| `float_to_int` | Out-of-range float or NaN | Saturation to min/max; NaN gives zero |
| `narrowing` | Out-of-range integer conversion, or finite f64 too large for f32 | Low integer bits, or signed infinity |
| `enum_value` | Undeclared enum value/bits | First member for closed enums; original bits for flags |
| `bounds` | Invalid index or slice | Default read, ignored write, null element address, clamped slice |

Negating a minimum signed integer and dividing it by -1 overflow. Its
remainder by -1 is zero without a fault. Ordinary float-to-integer fractional
truncation and representable rounding are not faults. A known-invalid
constant is a compile error rather than a runtime handler invocation.

## Handlers and build policies

A program's handlers are its declaration's: `faults` gives each kind a
level or a handler, a procedure taking a `Fault`, for the whole run and
every thread (code can't set them as it goes). The Runtime provides
`exit_on_fault`, `report_fault_once`, `report_fault_always`, and
`write_fault` for custom logging. A handler that never returns (it ends in
a call that exits, as `exit_on_fault` does) makes its kind's checks stop
the program there, with nothing after them, which is faster code.

`Fault_Handler` is a special case of the
[callback thread rules](memory.md#callbacks-on-threads): it is not marked
`#any_thread`. When a program starts threads, every procedure made a fault
handler is checked as code that may run on a worker, including the code it
calls. Without threads, a handler may count faults in an ordinary global.
With threads, use thread-local or appropriately synchronized state instead;
a further ordinary 'rain callback called by the handler must have an
`#any_thread` signature too.

<!-- rain-example: program -->
```rain
Overflows :: program {
    rain: "0.0.1"
    faults: ⟨overflow: report_fault_once⟩
}


main :: () {
    *value: i8 = 127
    value += 1
    assert(value == -128)
}
```

A handler receives a `Fault`: kind, operation, operand and target types,
operand bits, defined result, and source location. Assertions also carry
their expression, message, and available operand values. Handlers cannot
change the result. Re-entering a handler for the same kind on the same
thread skips the recursive call and uses the defined result.

| Policy | Behavior |
| --- | --- |
| `.CHECKED` | Detect the fault and call the Runtime's handler (`exit_on_fault`) |
| a handler's name | Detect the fault, call that handler, then use the defined result (unless it never returns) |
| `.DEFINED` | Produce the defined result without calling a handler |
| `.RAW` | Use raw backend behavior; does not promise the defined result |

Programs start with exiting handlers for every kind except float division
by zero and the fatal kinds, which have their own termination path, in
debug and release builds alike. Debug builds check every kind. Release
builds omit asserts and compile overflow and narrowing as defined, so those
two are never reported there; the other nonfatal kinds stay checked, so an
out-of-range index, an integer division by zero, a bad shift, an
out-of-range float conversion or an undeclared enum value stops a release
build with the same line as a debug one. A program that would rather
continue gives the kind a handler that returns (`report_fault_once`) or
makes it defined. Tests install exiting handlers except for float
division by zero, under any the program gives.

Configure policies in the program's declaration, `faults: ⟨overflow: .DEFINED,
bounds: log_bounds⟩`, or with `-faults:overflow=defined`; command-line levels
override the declaration's. Raw bounds requires `-unsafe`. Raw arithmetic can
trap; raw division by zero through LLVM is undefined.

### Per-thread hooks (`on_fault`, `on_dump_written`)

Modules that need to observe faults or crash dumps without replacing the
program's fault handlers register per-thread hooks (up to `Runtime.HOOKS_MOST`
per thread, deduplicated):

- `on_fault(hook)` (`Fault_Seen :: #signature (fault: Fault) #any_thread`) runs
  before the kind's handler (and before fatal faults terminate, except stack
  overflow) — used for example by `Record` to mark faults on its timeline.
- `on_dump_written(hook)` (`Dump_Written :: #signature (path: string)
  #any_thread`) runs after a crash, hang, or `dump_program` dump is written so
  a module can write companion diagnostics beside `path`.

## Fatal faults, asserts and unreachable

Out of memory, stack overflow, failed asserts and a reached `unreachable`
cannot resume. After a custom handler, they still terminate; they have no
configurable fault level, only a handler.

`unreachable`, or `unreachable "why"` (any string expression), says no way
through gets there: it satisfies the checks that a result is given on every
way through, and code after it is an error. Reached, the claim was wrong, a
bug: the `UNREACHABLE` fault, in release builds too.

In a procedure with fail states, `unreachable failed_state` (naming states
that cannot occur on that path) is checked by the compiler; a procedure whose
declared fail state can never be reached is an error.

`assert(condition, message)` evaluates the message only on failure. The
diagnostic includes the expression and suitable operand values; expressions
with impure calls are not evaluated again just to display them. Because
release builds remove the condition too, do not put required work in it.

`#assert(condition, message)` checks during compilation, including pure
procedure calls. It works at top level or in a procedure; a polymorphic
procedure checks it for each instantiated type. `#test(.BOUNDS)` tests an
expected fault; ordinary tests fail on unexpected faults.
