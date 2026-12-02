package com.airtribe.meditrack.test;

/**
 * Manual test runner (no JUnit, as required by the brief).
 * Run: java -cp target/classes com.airtribe.meditrack.test.TestRunner
 *
 * Owner: Ahtisham (Module B), with test cases contributed by both members.
 */
public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== MediTrack manual tests ===");
        // TODO: add test methods per module, e.g. testPatientDeepCopy(), testBillTax()
        System.out.printf("%nPassed: %d, Failed: %d%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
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
