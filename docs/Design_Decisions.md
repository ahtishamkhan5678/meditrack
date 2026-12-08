# Design Decisions

Decisions taken during Phase 0 (contract freeze). Final version to be completed before submission.

1. **Base package `com.airtribe.meditrack`** — exactly as required by the brief.
2. **`interfaces` instead of `interface`** — `interface` is a reserved Java keyword, so `package ...interface;` cannot compile.
3. **Enums and `MedicalEntity` live in `entity`** — the brief lists no separate package for them, so they sit with the domain model.
4. **`MedicalEntity` is the abstract root** of `Person`, `Appointment` and `Bill`: shared ID, creation time, `equals`/`hashCode` on ID, and an abstract `getSummary()`.
5. **Tax lives in `Constants.TAX_RATE` (18%)** and is applied through `Payable`'s default `calculateTax()` / `calculateTotal()`.
6. **Exceptions:** `InvalidDataException` is unchecked (bad input, caught at the UI); `AppointmentNotFoundException` is checked (callers must handle a missing appointment). Both offer cause-chaining constructors.
7. **`DataStore<T extends MedicalEntity>`** is backed by a `LinkedHashMap` for O(1) lookup by ID and a stable listing order.
8. **Java 17 bytecode** (`maven.compiler.release=17`) so graders on any JDK 17+ can run it.
9. **Bonus choice:** B (Design Patterns) and D (Streams & Lambdas). Bonus A (File I/O) was dropped; `CSVUtil` stays as a placeholder because the brief lists it in `util`.
