package com.airtribe.meditrack.test;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillSummary;
import com.airtribe.meditrack.entity.BillType;
import com.airtribe.meditrack.entity.BillingPlan;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.EmergencyBill;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.entity.Specialization;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.Payable;
import com.airtribe.meditrack.service.AnalyticsService;
import com.airtribe.meditrack.service.AppointmentService;
import com.airtribe.meditrack.service.BillingService;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Manual test runner (no JUnit, as required by the brief).
 * Run: java -cp target/classes com.airtribe.meditrack.test.TestRunner
 */
public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== MediTrack manual tests ===");

        section("Doctor / Patient contract");
        testDoctorInheritance();
        testPatientDeepCopy();

        section("Appointment");
        testAppointmentDefaults();
        testAppointmentValidation();
        testAppointmentDeepVsShallowCopy();

        section("Bill");
        testBillTax();
        testEmergencyBillOverriding();
        testBillFeeIsCaptured();

        section("BillSummary (immutable)");
        testBillSummarySnapshot();
        testBillSummaryIsImmutable();

        section("BillingService");
        testBillingServiceGenerate();
        testBillingServiceRules();
        testBillingServicePayment();

        section("AppointmentService");
        testAppointmentServiceCreateAndView();
        testAppointmentServiceRules();
        testAppointmentServiceStatusFlow();

        section("Analytics (Streams & Lambdas)");
        testAnalyticsDoctors();
        testAnalyticsAppointments();

        System.out.printf("%nPassed: %d, Failed: %d%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------- helpers shared by tests ----------

    static Doctor sampleDoctor() {
        return new Doctor("D1", "Asha Rao", 45, "9876543210", Specialization.CARDIOLOGIST, 1000.0);
    }

    static Patient samplePatient() {
        Patient p = new Patient("P1", "Ravi Kumar", 30, "9123456780");
        p.addMedicalHistory("Asthma");
        return p;
    }

    // ---------- Doctor / Patient ----------

    static void testDoctorInheritance() {
        Doctor d = sampleDoctor();
        check("Doctor inherits name from Person", "Asha Rao".equals(d.getName()));
        check("Doctor inherits id from MedicalEntity", "D1".equals(d.getId()));
    }

    static void testPatientDeepCopy() {
        Patient original = samplePatient();
        Patient copy = original.clone();
        copy.addMedicalHistory("Diabetes");
        copy.setName("Changed");
        check("Patient clone is a different object", copy != original);
        check("Patient clone has its own history list", original.getMedicalHistory().size() == 1);
        check("Changing clone's name leaves original intact", "Ravi Kumar".equals(original.getName()));
    }

    // ---------- Appointment ----------

    static Appointment sampleAppointment() {
        return new Appointment("A1", sampleDoctor(), samplePatient(),
                LocalDateTime.now().plusDays(1), "Chest pain");
    }

    static void testAppointmentDefaults() {
        Appointment a = sampleAppointment();
        check("New appointment starts as PENDING", a.getStatus() == AppointmentStatus.PENDING);
        check("PENDING appointment is active", a.isActive());
        a.setStatus(AppointmentStatus.CANCELLED);
        check("CANCELLED appointment is not active", !a.isActive());
    }

    static void testAppointmentValidation() {
        check("Appointment without doctor is rejected", throwsInvalidData(() ->
                new Appointment("A2", null, samplePatient(), LocalDateTime.now(), "x")));
        check("Appointment without time is rejected", throwsInvalidData(() ->
                new Appointment("A3", sampleDoctor(), samplePatient(), null, "x")));
        check("Blank appointment ID is rejected", throwsInvalidData(() ->
                new Appointment(" ", sampleDoctor(), samplePatient(), LocalDateTime.now(), "x")));
    }

    static void testAppointmentDeepVsShallowCopy() {
        Appointment original = sampleAppointment();

        Appointment shallow = original.shallowCopy();
        check("Shallow copy shares the same Patient object", shallow.getPatient() == original.getPatient());

        Appointment deep = original.clone();
        check("Deep copy has its own Patient object", deep.getPatient() != original.getPatient());
        check("Deep copy has its own Doctor object", deep.getDoctor() != original.getDoctor());

        deep.getPatient().addMedicalHistory("Hypertension");
        deep.getDoctor().setConsultationFee(5000);
        deep.setStatus(AppointmentStatus.CONFIRMED);
        check("Changing deep copy's patient leaves original intact",
                original.getPatient().getMedicalHistory().size() == 1);
        check("Changing deep copy's doctor leaves original intact",
                original.getDoctor().getConsultationFee() == 1000.0);
        check("Changing deep copy's status leaves original intact",
                original.getStatus() == AppointmentStatus.PENDING);
        check("Deep copy keeps the same ID (equals)", deep.equals(original));
    }

    // ---------- Bill ----------

    static void testBillTax() {
        Bill bill = new Bill("B1", sampleAppointment()); // fee 1000, tax 18%
        check("Bill base amount = doctor's fee", approx(bill.calculateBaseAmount(), 1000.0));
        check("Bill tax = 18% of base", approx(bill.calculateTax(), 180.0));
        check("Bill total = base + tax", approx(bill.calculateTotal(), 1180.0));
        check("New bill is unpaid", !bill.isPaid());
        bill.markPaid();
        check("markPaid() marks the bill paid", bill.isPaid());
        check("Bill without appointment is rejected", throwsInvalidData(() -> new Bill("B2", null)));
    }

    static void testEmergencyBillOverriding() {
        // Declared type is Payable/Bill; the runtime type decides which method runs.
        Payable standard = new Bill("B3", sampleAppointment());
        Payable emergency = new EmergencyBill("B4", sampleAppointment());
        check("Emergency base = fee + 25% surcharge", approx(emergency.calculateBaseAmount(), 1250.0));
        check("Emergency total = 1250 + 18% tax", approx(emergency.calculateTotal(), 1475.0));
        check("Standard bill text has no surcharge line", !standard.generateBill().contains("Emergency fee"));
        check("Emergency bill text has surcharge line (dynamic dispatch)",
                emergency.generateBill().contains("Emergency fee"));
    }

    static void testBillFeeIsCaptured() {
        Appointment a = sampleAppointment();
        Bill bill = new Bill("B5", a);
        a.getDoctor().setConsultationFee(2000);
        check("Later fee change does not alter an existing bill", approx(bill.calculateBaseAmount(), 1000.0));
    }

    // ---------- BillSummary ----------

    static void testBillSummarySnapshot() {
        Bill bill = new Bill("B6", sampleAppointment());
        BillSummary summary = BillSummary.from(bill);
        check("Summary copies bill ID", "B6".equals(summary.getBillId()));
        check("Summary copies patient name", "Ravi Kumar".equals(summary.getPatientName()));
        check("Summary total matches bill total", approx(summary.getTotal(), 1180.0));
        check("Summary tax matches bill tax", approx(summary.getTax(), 180.0));

        bill.markPaid();
        check("Summary does not change when the bill changes later", !summary.isPaid());
        check("A new summary reflects the new state", BillSummary.from(bill).isPaid());
        check("Two summaries of the same state are equal",
                BillSummary.from(bill).equals(BillSummary.from(bill)));
    }

    static void testBillSummaryIsImmutable() {
        Class<BillSummary> c = BillSummary.class;
        check("BillSummary class is final", Modifier.isFinal(c.getModifiers()));

        boolean allFieldsPrivateFinal = true;
        for (Field f : c.getDeclaredFields()) {
            int m = f.getModifiers();
            if (!Modifier.isPrivate(m) || !Modifier.isFinal(m)) {
                allFieldsPrivateFinal = false;
            }
        }
        check("All BillSummary fields are private final", allFieldsPrivateFinal);

        boolean hasSetter = false;
        for (Method method : c.getDeclaredMethods()) {
            if (method.getName().startsWith("set")) {
                hasSetter = true;
            }
        }
        check("BillSummary has no setters", !hasSetter);
    }

    // ---------- BillingService ----------

    static void testBillingServiceGenerate() {
        BillingService billing = new BillingService();
        Appointment a = sampleAppointment();
        Bill bill = billing.generateBill(a);
        check("generateBill() returns a stored bill", billing.getBill(bill.getId()).isPresent());
        check("Bill is found by appointment ID", billing.getBillForAppointment("A1").isPresent());
        check("Generated bill applies tax", approx(bill.calculateTotal(), 1180.0));
        check("Bill IDs use the B prefix", bill.getId().startsWith("B"));

        Bill emergency = billing.generateBill(new Appointment("A9", sampleDoctor(), samplePatient(),
                LocalDateTime.now().plusDays(2), "Accident"), BillType.EMERGENCY, BillingPlan.STANDARD);
        check("Overloaded generateBill(..., true) creates an EmergencyBill", emergency instanceof EmergencyBill);
        check("Service lists both bills", billing.getAllBills().size() == 2);
        check("Service lists both summaries", billing.getAllBillSummaries().size() == 2);
    }

    static void testBillingServiceRules() {
        BillingService billing = new BillingService();
        Appointment a = sampleAppointment();
        billing.generateBill(a);
        check("Same appointment cannot be billed twice", throwsInvalidData(() -> billing.generateBill(a)));

        Appointment cancelled = new Appointment("A5", sampleDoctor(), samplePatient(),
                LocalDateTime.now().plusDays(1), "x");
        cancelled.setStatus(AppointmentStatus.CANCELLED);
        check("Cancelled appointment cannot be billed", throwsInvalidData(() -> billing.generateBill(cancelled)));
        check("Null appointment cannot be billed", throwsInvalidData(() -> billing.generateBill(null)));
        check("Unknown bill ID returns empty", billing.getBill("B999").isEmpty());
    }

    static void testBillingServicePayment() {
        BillingService billing = new BillingService();
        Bill bill = billing.generateBill(sampleAppointment());
        BillSummary before = billing.getBillSummary(bill.getId()).orElseThrow();
        billing.markPaid(bill.getId());
        check("markPaid() marks the stored bill paid", billing.getBill(bill.getId()).orElseThrow().isPaid());
        check("Earlier summary stays UNPAID (immutable snapshot)", !before.isPaid());
        check("Paying twice is rejected", throwsInvalidData(() -> billing.markPaid(bill.getId())));
        check("Paying an unknown bill is rejected", throwsInvalidData(() -> billing.markPaid("B999")));
    }

    // ---------- AppointmentService ----------

    static void testAppointmentServiceCreateAndView() {
        AppointmentService service = new AppointmentService();
        Doctor d = sampleDoctor();
        Patient p = samplePatient();
        Appointment a = service.createAppointment(d, p, LocalDateTime.now().plusDays(1), "Checkup");
        check("Created appointment gets an A-prefixed ID", a.getId().startsWith("A"));
        check("Created appointment is PENDING", a.getStatus() == AppointmentStatus.PENDING);
        try {
            check("getAppointment() finds it by ID", service.getAppointment(a.getId()) == a);
        } catch (AppointmentNotFoundException e) {
            check("getAppointment() finds it by ID", false);
        }
        check("Listed for its doctor", service.getAppointmentsForDoctor("D1").size() == 1);
        check("Listed for its patient", service.getAppointmentsForPatient("P1").size() == 1);
        check("Not listed for another doctor", service.getAppointmentsForDoctor("D2").isEmpty());

        boolean notFound = false;
        try {
            service.getAppointment("A999");
        } catch (AppointmentNotFoundException e) {
            notFound = true;
        }
        check("Unknown ID throws AppointmentNotFoundException", notFound);
    }

    static void testAppointmentServiceRules() {
        AppointmentService service = new AppointmentService();
        Doctor d = sampleDoctor();
        LocalDateTime slot = LocalDateTime.now().plusDays(1).withNano(0);
        service.createAppointment(d, samplePatient(), slot, "First");
        check("Doctor cannot be double-booked at the same time", throwsInvalidData(() ->
                service.createAppointment(d, new Patient("P2", "Meena", 40, "9000000002"), slot, "Second")));
        check("Past time is rejected", throwsInvalidData(() ->
                service.createAppointment(d, samplePatient(), LocalDateTime.now().minusHours(1), "Late")));
        check("Missing patient is rejected", throwsInvalidData(() ->
                service.createAppointment(d, null, LocalDateTime.now().plusDays(3), "x")));
    }

    static void testAppointmentServiceStatusFlow() {
        AppointmentService service = new AppointmentService();
        Doctor d = sampleDoctor();
        LocalDateTime slot = LocalDateTime.now().plusDays(1).withNano(0);
        try {
            Appointment a = service.createAppointment(d, samplePatient(), slot, "Flow");
            check("Completing a PENDING appointment is rejected",
                    throwsInvalidData(() -> completeQuietly(service, a.getId())));
            service.confirmAppointment(a.getId());
            check("confirm: PENDING -> CONFIRMED", a.getStatus() == AppointmentStatus.CONFIRMED);
            service.cancelAppointment(a.getId());
            check("cancel: CONFIRMED -> CANCELLED", a.getStatus() == AppointmentStatus.CANCELLED);
            check("Cancelling twice is rejected",
                    throwsInvalidData(() -> cancelQuietly(service, a.getId())));

            Appointment rebooked = service.createAppointment(d, samplePatient(), slot, "Rebook");
            check("Cancelled slot can be booked again", rebooked.getStatus() == AppointmentStatus.PENDING);
            service.confirmAppointment(rebooked.getId());
            service.completeAppointment(rebooked.getId());
            check("complete: CONFIRMED -> COMPLETED", rebooked.getStatus() == AppointmentStatus.COMPLETED);
            check("Completed appointment cannot be cancelled",
                    throwsInvalidData(() -> cancelQuietly(service, rebooked.getId())));
        } catch (AppointmentNotFoundException e) {
            check("Status flow ran without AppointmentNotFoundException", false);
        }
    }

    // ---------- Analytics ----------

    static List<Doctor> sampleDoctors() {
        return List.of(
                new Doctor("D1", "Asha Rao", 45, "9000000011", Specialization.CARDIOLOGIST, 1000),
                new Doctor("D2", "Vikram Shah", 50, "9000000012", Specialization.CARDIOLOGIST, 1500),
                new Doctor("D3", "Neha Iyer", 38, "9000000013", Specialization.DERMATOLOGIST, 800),
                new Doctor("D4", "Anil Mehta", 41, "9000000014", Specialization.PEDIATRICIAN, 700));
    }

    static void testAnalyticsDoctors() {
        AnalyticsService analytics = new AnalyticsService();
        List<Doctor> doctors = sampleDoctors();

        List<Doctor> cardio = analytics.filterDoctorsBySpecialization(doctors, Specialization.CARDIOLOGIST);
        check("Filter finds 2 cardiologists", cardio.size() == 2);
        check("Filtered doctors are sorted by name", "Asha Rao".equals(cardio.get(0).getName()));
        check("Filter with no match returns empty",
                analytics.filterDoctorsBySpecialization(doctors, Specialization.ENT).isEmpty());

        check("Average fee = (1000+1500+800+700)/4 = 1000", approx(analytics.averageConsultationFee(doctors), 1000.0));
        check("Average fee of no doctors = 0", approx(analytics.averageConsultationFee(List.of()), 0.0));

        Map<Specialization, Double> bySpec = analytics.averageFeeBySpecialization(doctors);
        check("Average cardiologist fee = 1250", approx(bySpec.get(Specialization.CARDIOLOGIST), 1250.0));
        check("Specializations without doctors are absent", !bySpec.containsKey(Specialization.ENT));
    }

    static void testAnalyticsAppointments() {
        AnalyticsService analytics = new AnalyticsService();
        List<Doctor> doctors = sampleDoctors();
        AppointmentService service = new AppointmentService();
        LocalDateTime base = LocalDateTime.now().plusDays(1).withNano(0);
        service.createAppointment(doctors.get(0), samplePatient(), base, "a");
        service.createAppointment(doctors.get(0), samplePatient(), base.plusHours(1), "b");
        service.createAppointment(doctors.get(2), samplePatient(), base, "c");
        Appointment cancelled = service.createAppointment(doctors.get(2), samplePatient(), base.plusHours(2), "d");
        try {
            service.cancelAppointment(cancelled.getId());
        } catch (AppointmentNotFoundException e) {
            check("Cancel during analytics setup", false);
        }

        Map<String, Long> perDoctor = analytics.appointmentsPerDoctor(service.getAllAppointments());
        check("Dr. Asha Rao has 2 appointments", perDoctor.get("Dr. Asha Rao (D1)") == 2L);
        check("Cancelled appointments are not counted", perDoctor.get("Dr. Neha Iyer (D3)") == 1L);
        check("Doctors without appointments are absent", perDoctor.size() == 2);

        Map<AppointmentStatus, Long> byStatus = analytics.appointmentsByStatus(service.getAllAppointments());
        check("3 PENDING appointments", byStatus.get(AppointmentStatus.PENDING) == 3L);
        check("1 CANCELLED appointment", byStatus.get(AppointmentStatus.CANCELLED) == 1L);
    }

    static void completeQuietly(AppointmentService s, String id) {
        try {
            s.completeAppointment(id);
        } catch (AppointmentNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    static void cancelQuietly(AppointmentService s, String id) {
        try {
            s.cancelAppointment(id);
        } catch (AppointmentNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    static boolean approx(double actual, double expected) {
        return Math.abs(actual - expected) < 0.001;
    }

    static boolean throwsInvalidData(Runnable action) {
        try {
            action.run();
            return false;
        } catch (InvalidDataException e) {
            return true;
        }
    }

    // ---------- framework ----------

    static void section(String title) {
        System.out.println("\n-- " + title + " --");
    }

    static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }
}
