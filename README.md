# MediTrack — Clinic & Appointment Management System

Core Java console application for managing doctors, patients, appointments and billing.
Airtribe Backend – Java Track, Module 10 project.

**Team:** Mohammad Ahtisham · Vagdevi

> Status: Phase 0 skeleton — package structure and shared contracts are in place; features are being built on feature branches.

## Requirements

- JDK 17 or newer (developed on JDK 24, compiled with `--release 17`)
- Maven 3.9+ (optional — plain `javac` also works, see below)

Setup steps with screenshots: [docs/Setup_Instructions.md](docs/Setup_Instructions.md)

## Build & run

```bash
# Maven
mvn clean package
java -jar target/meditrack-1.0-SNAPSHOT.jar            # start with empty data
java -jar target/meditrack-1.0-SNAPSHOT.jar --loadData # load saved CSV data

# Without Maven
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
java -cp out com.airtribe.meditrack.Main --loadData

# Manual tests
java -cp target/classes com.airtribe.meditrack.test.TestRunner
```

## Package structure

```
com.airtribe.meditrack
├── Main.java          menu-driven console UI
├── entity/            MedicalEntity (abstract), Person, Doctor, Patient, Appointment,
│                      Bill, BillSummary (immutable), Specialization, AppointmentStatus (enums)
├── service/           DoctorService, PatientService, AppointmentService, BillingService
├── util/              Validator, DateUtil, CSVUtil, IdGenerator, DataStore<T>
├── exception/         AppointmentNotFoundException, InvalidDataException
├── interfaces/        Searchable, Payable
├── constants/         Constants (tax rate, file paths)
└── test/              TestRunner (manual tests)
```

## Features

| Area | Status |
|---|---|
| Environment setup & JVM report | ⏳ |
| Core OOP (encapsulation, inheritance, polymorphism, abstraction) | ⏳ |
| Advanced OOP (deep copy, immutable BillSummary, enums, static blocks) | ⏳ |
| CRUD patients & doctors, appointments, billing with tax, search, menu | ⏳ |
| Bonus A — File I/O & persistence (CSV, `--loadData`) | ⏳ |
| Bonus D — Streams & lambdas analytics | ⏳ |

## Documentation

- [docs/Setup_Instructions.md](docs/Setup_Instructions.md)
- [docs/JVM_Report.md](docs/JVM_Report.md)
- [docs/Design_Decisions.md](docs/Design_Decisions.md)

## Collaboration

- `main` — protected; changes land only via reviewed pull requests
- `feature/people-core` — Vagdevi: Person/Doctor/Patient, utilities, Doctor/Patient services, CSV persistence, setup & JVM docs
- `feature/appointments-billing` — Ahtisham: Appointment, Bill/BillSummary, Appointment/Billing services, analytics, Main, TestRunner
