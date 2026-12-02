package com.airtribe.meditrack.test;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.entity.Specialization;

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
