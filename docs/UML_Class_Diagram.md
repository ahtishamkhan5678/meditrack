# UML Class Diagram

GitHub draws these diagrams from the Mermaid source below.

## Domain model

```mermaid
classDiagram
    class MedicalEntity {
        <<abstract>>
        -String id
        -LocalDateTime createdAt
        +getSummary()* String
    }
    class Person {
        <<abstract>>
        -String name
        -int age
        -String phone
    }
    class Doctor {
        -Specialization specialization
        -double consultationFee
        +clone() Doctor
    }
    class Patient {
        -List~String~ medicalHistory
        +clone() Patient
    }
    class Appointment {
        -LocalDateTime appointmentTime
        -String reason
        -AppointmentStatus status
        +clone() Appointment
        +shallowCopy() Appointment
        +overlaps(LocalDateTime) boolean
    }
    class Bill {
        -double consultationFee
        -BillingPlan plan
        -boolean paid
        +calculateGrossAmount() double
        +generateBill() String
        #lineItems() String
    }
    class EmergencyBill {
        +getSurcharge() double
        +generateBill() String
    }
    class FollowUpBill {
        +generateBill() String
    }
    class BillSummary {
        <<immutable>>
        +from(Bill)$ BillSummary
    }
    class Searchable {
        <<interface>>
        +getSearchableText() String
        +matches(String) boolean
    }
    class Payable {
        <<interface>>
        +calculateBaseAmount() double
        +calculateTax() double
        +calculateTotal() double
        +generateBill() String
    }
    class BillingStrategy {
        <<interface>>
        +apply(double) double
        +isEligible(Patient) boolean
    }
    class BillingPlan {
        <<enumeration>>
        STANDARD
        SENIOR_CITIZEN
        INSURANCE
    }

    MedicalEntity <|-- Person
    MedicalEntity <|-- Appointment
    MedicalEntity <|-- Bill
    Person <|-- Doctor
    Person <|-- Patient
    Bill <|-- EmergencyBill
    Bill <|-- FollowUpBill
    Searchable <|.. Doctor
    Searchable <|.. Patient
    Payable <|.. Bill
    BillingStrategy <|.. BillingPlan
    Appointment --> Doctor
    Appointment --> Patient
    Bill --> Appointment
    Bill --> BillingPlan
    BillSummary ..> Bill
```

## Services

```mermaid
classDiagram
    class Main
    class DoctorService
    class PatientService
    class AppointmentService {
        +createAppointment() Appointment
        +cancelAppointment(String) Appointment
        +addObserver(AppointmentObserver)
    }
    class BillingService {
        +generateBill(Appointment) Bill
        +generateBill(Appointment, BillType, BillingPlan) Bill
    }
    class AnalyticsService
    class PersistenceService {
        +saveAll()
        +loadAll() List~String~
        +backup() Path
        +restore()
    }
    class ReminderService {
        +start(long)
        +sendDueReminders() int
    }
    class BillFactory {
        +createBill()$ Bill
    }
    class DataStore~T~ {
        +save(T)
        +findById(String) Optional~T~
        +iterator() Iterator~T~
    }
    class AppointmentObserver {
        <<interface>>
        +onAppointmentEvent(AppointmentEvent, Appointment)
    }
    class ConsoleNotifier
    class IdGenerator {
        <<singleton>>
        +getInstance()$ IdGenerator
    }
    class AppConfig {
        <<singleton>>
        +getInstance()$ AppConfig
    }
    class AIHelper
    class CSVUtil

    Main --> DoctorService
    Main --> PatientService
    Main --> AppointmentService
    Main --> BillingService
    Main --> AnalyticsService
    Main --> PersistenceService
    Main --> ReminderService
    Main --> AppConfig
    Main ..> AIHelper
    DoctorService --> DataStore~T~
    PatientService --> DataStore~T~
    AppointmentService --> DataStore~T~
    BillingService --> DataStore~T~
    PersistenceService --> DataStore~T~
    PersistenceService ..> CSVUtil
    PersistenceService ..> BillFactory
    BillingService ..> BillFactory
    DoctorService --> IdGenerator
    PatientService --> IdGenerator
    AppointmentService ..> IdGenerator
    BillingService ..> IdGenerator
    ReminderService --> AppointmentService
    AppointmentService o-- AppointmentObserver
    AppointmentObserver <|.. ConsoleNotifier
```
