# MediTrack — Clinic & Appointment Management System

A console application in core Java for running a small clinic: doctors, patients, appointments and billing. Built for the Airtribe Backend – Java Track, Module 10. No external libraries.

**Team:** Mohammad Ahtisham · Vagdevi

## Walkthrough video

A step-by-step demo of every main feature (1 min 27 s, captions, no sound). It plays here by itself:

![MediTrack step-by-step demo](docs/MediTrack_Demo.gif)

[Download the full-quality video (MP4)](docs/MediTrack_Demo.mp4?raw=true)

## Quick start

Needs **JDK 17+** and, optionally, Maven 3.9+. Full installation steps: [docs/Setup_Instructions.md](docs/Setup_Instructions.md).

```bash
git clone https://github.com/ahtishamkhan5678/meditrack.git
cd meditrack
mvn clean package
java -jar target/meditrack-1.0-SNAPSHOT.jar --demo
```

| Option | Effect |
|---|---|
| *(none)* | Start with no data |
| `--loadData` | Load the CSV files saved earlier in `data/` |
| `--demo` | Add sample doctors, patients and appointments |
| `--help` | Show the options |

The data folder and clinic name can be changed, for example `java -Dmeditrack.dataDir=/tmp/clinic -Dmeditrack.clinicName="City Clinic" -jar ...`.

Without Maven (macOS/Linux):

```bash
mkdir -p out && javac -d out $(find src/main/java -name "*.java")
java -cp out com.airtribe.meditrack.Main --demo
```

## A two-minute demo

Start with `--demo`, then:

1. **3 → 2**: view the appointments. **3 → 6 → `A1`**: confirm one and see the notification.
2. **4 → 1 → `A1` → 2 → 1**: create an emergency bill. **4 → 4 → `B1`**: mark it as paid.
3. **6**: analytics, including the revenue you just added.
4. **7 → `chest pain`**: get a doctor suggestion and free slots.
5. **8 → 1**: save. Exit, then start again with `--loadData`: everything is back.

### Sample output

Main menu, with background reminders for appointments in the next 24 hours:

![Main menu](docs/screenshots/app-running.png)

An emergency bill:

```
*** EMERGENCY - PRIORITY ***
---------------- MediTrack Bill ----------------
Bill ID       : B1 (Emergency)
Appointment   : A1
Patient       : Ravi Kumar
Doctor        : Dr. Asha Rao
Plan          : Standard
Consultation  :    1000.00
Emergency fee :     250.00
Tax (18%)     :     225.00
TOTAL         :    1475.00
Status        : UNPAID
------------------------------------------------
```

Analytics:

```
Average consultation fee: 950.00
Average fee by specialization:
  General Physician        500.00
  Cardiologist            1250.00
  Dermatologist            800.00
Appointments per doctor (cancelled excluded):
  Dr. Asha Rao (D1)              1
  Dr. Neha Iyer (D3)             1
Appointments by status: {PENDING=2}
Cancellation rate: 0%
Revenue from paid bills: 1475.00
```

## Features

- **Doctors and patients**: add, list (sorted), update, delete, medical history
- **Appointments**: create from suggested slots, view, confirm, cancel, complete; no double-booking
- **Billing**: three bill types, three billing plans, 18% tax, paid/unpaid
- **Search**: doctors by keyword or specialization; patients by ID, name, age or age range
- **Bonus A, persistence**: CSV save/load, `--loadData`, binary backup with Java serialization
- **Bonus B, design patterns**: Singleton (eager and lazy), Factory, Strategy, Template Method, Observer
- **Bonus C, smart assistant**: doctor suggestion from symptoms, free-slot suggestions
- **Bonus D, streams**: fees, appointments per doctor, cancellation rate, revenue

## Where each requirement is

| Topic | Look at |
|---|---|
| Encapsulation, central validation | `Person`, `Validator` |
| Inheritance, `super`, `this`, constructor chaining | `MedicalEntity` → `Person` → `Doctor` / `Patient`; `Bill` |
| Overloading | `PatientService.searchPatient`, `BillingService.generateBill` |
| Overriding, dynamic dispatch | `Bill`, `EmergencyBill`, `FollowUpBill`: `generateBill()` |
| Abstract class, interfaces with default methods | `MedicalEntity`; `Payable`, `Searchable`, `BillingStrategy` |
| Deep and shallow copy | `Patient.clone()`, `Appointment.clone()`, `Appointment.shallowCopy()` |
| Immutable class | `BillSummary` |
| Enums | `Specialization`, `AppointmentStatus`, `BillType`, `BillingPlan` |
| Static blocks | `AppConfig`, `IdGenerator`, `AIHelper` |
| Primitive types and casting | `MoneyUtil` |
| Generics, iterator, comparators, `equals`/`hashCode` | `DataStore<T>`, `Doctor.BY_FEE`, `MedicalEntity` |
| Custom exceptions, chaining | `InvalidDataException`, `AppointmentNotFoundException`, `Validator.parseInt` |
| try-with-resources, CSV, serialization | `CSVUtil`, `PersistenceService` |
| Threads, synchronization, `AtomicInteger`, `TimerTask` | `DataStore`, `AppointmentService`, `IdGenerator`, `ReminderService` |

## Tests

```bash
java -cp target/classes com.airtribe.meditrack.test.TestRunner
```

`TestRunner` is a manual runner without JUnit, as the brief asks. It has 169 checks, uses a temporary folder for files, and exits with code 1 if any check fails.

## Project structure

```
src/main/java/com/airtribe/meditrack/
├── Main.java      menu-driven console UI
├── constants/     Constants
├── entity/        MedicalEntity, Person, Doctor, Patient, Appointment, Bill, EmergencyBill,
│                  FollowUpBill, BillSummary and the enums
├── interfaces/    Searchable, Payable, BillingStrategy, AppointmentObserver
├── service/       DoctorService, PatientService, AppointmentService, BillingService, BillFactory,
│                  AnalyticsService, PersistenceService, ReminderService, ConsoleNotifier
├── util/          Validator, DateUtil, CSVUtil, IdGenerator, DataStore, AIHelper, AppConfig, MoneyUtil
├── exception/     AppointmentNotFoundException, InvalidDataException
└── test/          TestRunner
```

The brief calls the `interfaces` package `interface`, which is a reserved word in Java and does not compile.

## Documentation

- [Setup instructions](docs/Setup_Instructions.md)
- [JVM report](docs/JVM_Report.md)
- [Design decisions](docs/Design_Decisions.md)
- [UML class diagram](docs/UML_Class_Diagram.md)
- JavaDoc: open `docs/javadoc/index.html` in a browser after cloning. To regenerate it:
  `javadoc -quiet -Xdoclint:all,-missing -d docs/javadoc -sourcepath src/main/java -subpackages com.airtribe.meditrack`

## Branches

`main` is protected. Work happens on `ahtisham` and `vagdevi` and reaches `main` through pull requests.
