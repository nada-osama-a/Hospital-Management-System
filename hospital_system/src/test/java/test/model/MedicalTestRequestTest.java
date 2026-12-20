package test.model;

import model.MedicalTestRequest;
import model.TestStatus;

import exception.ValidationException;

import java.time.LocalDateTime;

public class MedicalTestRequestTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private static void checkException(ThrowingRunnable action, String message) {
        try {
            action.run();
            failed++;
            System.out.println("  FAIL: " + message + " (no exception)");
        } catch (ValidationException e) {
            passed++;
            System.out.println("  PASS: " + message);
        } catch (Exception e) {
            failed++;
            System.out.println("  FAIL: " + message + " (wrong " + e.getClass().getSimpleName() + ")");
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("MedicalTestRequestTest");

        LocalDateTime now = LocalDateTime.now();
        MedicalTestRequest r = new MedicalTestRequest(
                "T1", "C1", "Blood Test", "Fasting", TestStatus.REQUESTED, now);

        check(r.getId().equals("T1"), "getId");
        check(r.getConsultationId().equals("C1"), "getConsultationId");
        check(r.getTestName().equals("Blood Test"), "getTestName");
        check(r.getNotes().equals("Fasting"), "getNotes");
        check(r.getStatus() == TestStatus.REQUESTED, "getStatus REQUESTED");
        check(r.getRequestedAt().equals(now), "getRequestedAt");

        r.setStatus(TestStatus.COMPLETED);
        check(r.getStatus() == TestStatus.COMPLETED, "setStatus COMPLETED");
        r.setNotes("Post meal");
        check(r.getNotes().equals("Post meal"), "setNotes");

        checkException(() -> new MedicalTestRequest("", "C1", "Test", null, null, now),
                "empty id throws");
        checkException(() -> new MedicalTestRequest("T2", "", "Test", null, null, now),
                "empty consultationId throws");
        checkException(() -> new MedicalTestRequest("T2", "C1", "", null, null, now),
                "empty testName throws");

        MedicalTestRequest r2 = new MedicalTestRequest("T1", "C9", "X", null, null, now);
        check(r.equals(r2), "equals by id");
        check(r.hashCode() == r2.hashCode(), "hashCode by id");

        System.out.println("MedicalTestRequestTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
