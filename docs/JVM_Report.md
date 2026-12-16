# JVM Report

How the Java Virtual Machine runs MediTrack. The measurements come from this project on JDK 24.0.1 (HotSpot), macOS on Apple silicon; exact numbers will differ on other machines.

## Overview

```mermaid
flowchart LR
    SRC["Bill.java"] -->|javac| BC["Bill.class<br/>(bytecode)"]
    BC --> CL["Class Loader"]
    CL --> MEM["Runtime Data Areas<br/>Heap, Stack, Method Area, PC Register"]
    MEM <--> EE["Execution Engine<br/>Interpreter, JIT, Garbage Collector"]
    EE --> OS["Operating system and CPU"]
```

## 1. Class Loader

The class loader finds `.class` files and brings them into memory. Classes are loaded **lazily**, when first needed. Running `java -Xlog:class+load ... Main --help` loads `Main` but not `DoctorService`, because printing the help text never uses it.

**Three phases**

1. **Loading**: read the bytecode and create a `Class` object.
2. **Linking**
   - *Verify*: check that the bytecode is valid and safe.
   - *Prepare*: allocate static fields and set them to default values (`0`, `null`).
   - *Resolve*: replace symbolic references with direct ones.
3. **Initialization**: run static initializers and `static { }` blocks, once, in source order.

MediTrack relies on the third phase. `AppConfig` creates its singleton in a static block, and the JVM guarantees that a class is initialized exactly once even when several threads need it, so no locking is required.

**Three built-in loaders**

| Loader | Loads | Checked with |
|---|---|---|
| Bootstrap | Core classes (`java.base`) | `String.class.getClassLoader()` → `null` (it is native code) |
| Platform | Other JDK modules | `java.sql.Date` → `PlatformClassLoader` |
| Application | Our class path | `Bill` → `AppClassLoader` |

**Parent delegation**: a loader asks its parent first and only looks itself if the parent finds nothing. This stops a class on our class path from replacing a core class such as `java.lang.String`.

## 2. Runtime Data Areas

| Area | Shared or per thread | Holds | Error when exhausted |
|---|---|---|---|
| Heap | Shared | Objects and arrays | `OutOfMemoryError: Java heap space` |
| Method Area | Shared | Class structure, static variables, constant pool | `OutOfMemoryError: Metaspace` |
| Stack | Per thread | One frame per method call | `StackOverflowError` |
| PC Register | Per thread | Address of the current instruction | – |

### Heap

Every `new Doctor(...)` is created on the heap. It is split into a **young generation** (new objects) and an **old generation** (objects that survived several collections), because most objects die young. In MediTrack the strings built while printing a menu die immediately, while the doctors held by `DataStore` live until the program ends.

The heap also explains **deep and shallow copies**. `Appointment.shallowCopy()` copies only the references, so both appointments point to the same `Patient` object on the heap. `Appointment.clone()` creates a second `Patient`.

### Stack

Each thread has its own stack. A method call pushes a frame with its local variables, operand stack and return address; returning pops it. In

```java
Doctor doctor = new Doctor("D1", "Asha Rao", 45, "9876543210", Specialization.CARDIOLOGIST, 1000);
```

the variable `doctor` is a reference in the stack frame, and the object is on the heap. Stacks are private to a thread, so local variables need no synchronization. The heap is shared, which is why `DataStore` is synchronized: the menu thread and the reminder thread both use it.

### Method Area

Holds per-class data: field and method definitions, bytecode, the runtime constant pool and static variables. HotSpot implements it as **Metaspace**, in native memory outside the heap (since Java 8; it was PermGen before). Strictly, HotSpot keeps the *values* of static fields in the `Class` object on the heap, but the specification describes them as part of the method area.

### PC Register

Each thread has a program counter holding the address of the bytecode instruction it is running, so it can continue at the right place after the CPU switches threads. It is undefined while a native method runs.

(The specification also defines a per-thread **native method stack** for native code.)

## 3. Execution Engine

The execution engine runs the bytecode. Its parts are:

- **Interpreter**: reads and executes one instruction at a time.
- **JIT compiler**: turns frequently used methods into native machine code.
- **Garbage collector**: frees heap objects that can no longer be reached from *GC roots* (local variables on stacks, static fields, and so on). The default on this machine is **G1**, which splits the heap into regions and collects those with the most garbage first.

This is what the engine receives. The source in `MoneyUtil.round()`:

```java
long paise = Math.round(amount * 100);
return paise / 100.0;
```

becomes (from `javap -c`):

```
 0: dload_0                      // push amount
 1: ldc2_w        100.0d         // push 100.0
 4: dmul                         // multiply
 5: invokestatic  Math.round     // returns a long
 8: lstore_2                     // store in paise
 9: lload_2                      // push paise
10: l2d                          // widen long to double: the implicit cast
11: ldc2_w        100.0d
14: ddiv                         // divide as doubles
15: dreturn
```

The JVM is a **stack machine**: instructions take their operands from the operand stack rather than from named registers.

## 4. JIT Compiler vs Interpreter

| | Interpreter | JIT compiler |
|---|---|---|
| Works on | One instruction at a time | Whole methods |
| Start-up | Immediate | Costs time and memory to compile |
| Speed of repeated code | Slow | Close to native C/C++ |
| Optimizes using runtime data | No | Yes (inlining, escape analysis, …) |
| Used for | Code that runs rarely | "Hot" code |

HotSpot uses both (**tiered compilation**). Code starts in the interpreter, which counts calls and loop iterations. Hot methods are compiled quickly by **C1** (levels 1–3) and the hottest are recompiled with heavy optimization by **C2** (level 4). If an assumption made by C2 turns out to be wrong, the JVM *deoptimizes*: it returns to the interpreter.

**Measured here**: 50 million calls of `MoneyUtil.round()`, three runs each.

| Mode | Time |
|---|---|
| Default (interpreter + JIT) | 37, 37, 37 ms |
| Interpreter only (`-Xint`) | 4091, 4093, 4067 ms |

The JIT was about **110 times faster**. This is a best case: one tiny method in a tight loop, which C2 can inline completely.

`-XX:+PrintCompilation` shows the method moving up the tiers (first column: milliseconds since start; third: level):

```
16   12   2   com.airtribe.meditrack.util.MoneyUtil::round (16 bytes)
25   14   4   com.airtribe.meditrack.util.MoneyUtil::round (16 bytes)
25   12   2   com.airtribe.meditrack.util.MoneyUtil::round (16 bytes)   made not entrant
```

It was compiled at level 2 after 16 ms and at level 4 after 25 ms, when the level 2 version was retired ("made not entrant").

For MediTrack the JIT hardly matters in practice: a console menu spends its time waiting for the user.

## 5. "Write Once, Run Anywhere"

`javac` does not produce machine code for one processor. It produces **bytecode**, which is the same everywhere. Each platform has its own JVM that translates this bytecode into its own machine code. So the bytecode is portable; the JVM is not.

Every class file starts with the number `CAFEBABE` followed by the version of the format:

```
00000000: cafe babe 0000 003d
```

`0x3d` is 61, the class-file version of Java 17. MediTrack is built with `maven.compiler.release=17` on JDK 24, so the same JAR runs on any JVM from version 17 upwards. An older JVM refuses it with `UnsupportedClassVersionError`.

**Limits.** The bytecode is portable, but a program can still depend on its platform through file separators, default character sets or native libraries. MediTrack avoids the first two by using `java.nio.file.Path` for files and naming `UTF_8` explicitly when reading and writing CSV.

## References

- *The Java Virtual Machine Specification*, chapters 2 (structure) and 5 (loading, linking and initializing): <https://docs.oracle.com/javase/specs/>
- HotSpot Virtual Machine Garbage Collection Tuning Guide: <https://docs.oracle.com/en/java/javase/17/gctuning/>
