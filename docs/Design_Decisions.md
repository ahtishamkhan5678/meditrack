# Design Decisions

The class diagram is in [UML_Class_Diagram.md](UML_Class_Diagram.md).

## Structure

1. **`interfaces` instead of `interface`.** The brief names the package `interface`, but that is a reserved word, so `package ...interface;` does not compile.
2. **`MedicalEntity` is the root of everything that is stored**: `Person`, `Appointment` and `Bill`. It holds the ID, creation time and `equals`/`hashCode`, so `DataStore<T extends MedicalEntity>` works for all of them.
3. **Services hold the rules; `Main` only reads and prints.** This is what allows `TestRunner` to check the rules without a console. Two checks that need more than one service (deleting someone who has appointments, cancelling a billed appointment) are in `Main`.
4. **Stores are passed into the services** from `Main`, so `PersistenceService` can save and load the same data.

## Object-oriented design

5. **Invalid objects cannot be created.** Constructors and setters go through `Validator`. Updates validate every value before changing the first one, so a rejected update changes nothing.
6. **`searchPatient` by name takes a second `boolean partialMatch` parameter.** Searching by ID and by name would both be `searchPatient(String)`, and Java cannot overload on the return type.
7. **`Bill.generateBill()` is a template method.** It fixes the layout and calls `getType()` and `lineItems()`, which the subclasses override. `EmergencyBill` and `FollowUpBill` also override `generateBill()` itself to add a banner or a note.
8. **`Appointment.clone()` clones the doctor and patient too.** `shallowCopy()` exists only to show the difference.
9. **`BillSummary` is immutable**: a final class with final fields of immutable types and no setters, so it is safe to share between threads.
10. **`InvalidDataException` is unchecked and `AppointmentNotFoundException` is checked.** Bad input can occur anywhere and is handled once, by the menu. A missing appointment is an expected result the caller must deal with.

## Billing

11. **Type and plan are separate.** The *type* (Factory: consultation, emergency, follow-up) decides the gross charge. The *plan* (Strategy: standard, senior citizen, insurance) decides the discount. Three of each give nine combinations without nine classes.
12. **The strategies are enum constants** (`BillingPlan implements BillingStrategy`). Each is a few lines with no state, and an enum can be listed in the menu and written to CSV directly.
13. **A bill keeps the doctor's fee from the moment it was created**, so changing a fee never changes old bills.
14. **Money is a `double` rounded to two decimals** at each step. Production software should use `BigDecimal`; `double` keeps the primitive types and casting visible, which the brief asks for.
15. The rates (18% tax, 25% emergency surcharge, and so on) are our own choices. They are all in `Constants`.

## Patterns and concurrency

16. **Singleton, two ways.** `AppConfig` is *eager* (created in a static block). `IdGenerator` is *lazy* (double-checked locking on a `volatile` field).
17. **Observer.** `AppointmentService` notifies observers of each change. `ConsoleNotifier` prints them.
18. **Reminders** run in a `TimerTask` on a daemon thread, so they never keep the program alive. Each appointment is reminded once per session.
19. **Thread safety.** The reminder thread reads while the menu thread writes, so `DataStore` is synchronized and returns snapshots. Booking is synchronized as a whole, so checking a slot and taking it is one step.

## Persistence

20. **CSV is the main format; Java serialization is the backup.** CSV can be read and corrected by hand. The binary file keeps everything exactly, including commas.
21. **CSV values cannot contain commas.** The brief asks for `String.split(",")`, which does not support quoting, so a comma inside a value is saved as `;` (and a `|` inside a medical-history entry as `/`).
22. **Bad rows are skipped and reported** instead of stopping the load. Before overwriting files that were not fully loaded, the program asks first.
23. **Restoring a backup accepts only MediTrack and JDK classes** (`ObjectInputFilter`), because deserializing unknown classes is a known security risk.

## Smart assistant

24. **`AIHelper` is rule-based**: it matches keywords, as the brief describes. It is not medical advice, and the program says so.

## Bonus features

The brief asks for two; all four are implemented.

| Bonus | Where |
|---|---|
| A. File I/O and persistence | `CSVUtil`, `PersistenceService`, `--loadData` |
| B. Design patterns | `AppConfig`, `IdGenerator`, `BillFactory`, `BillingPlan`, `AppointmentObserver`, `ConsoleNotifier` |
| C. AI feature | `AIHelper` |
| D. Streams and lambdas | `AnalyticsService` |

## Known limits

- One user and one process: two copies of the program saving to the same folder overwrite each other.
- Clinic hours apply to suggested slots only; a time typed by hand may be outside them.
- Double-booking is checked for doctors, not for patients.
