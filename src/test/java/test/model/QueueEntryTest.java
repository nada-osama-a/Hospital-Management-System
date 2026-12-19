package test.model;

import model.Patient;
import model.PatientQueueStatus;
import model.PriorityLevel;
import model.QueueEntry;

import java.time.LocalDateTime;

public class QueueEntryTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private static void expectIllegal(Runnable action, String message) {
        try { action.run(); failed++; System.out.println("  FAIL: " + message + " (no exception)"); }
        catch (IllegalArgumentException e) { passed++; System.out.println("  PASS: " + message); }
    }

    public static void main(String[] args) {
        System.out.println("QueueEntryTest");

        Patient patient = new Patient("P1", "John Doe", "555-0101", "Male", null, null);
        QueueEntry entry = new QueueEntry("Q1", patient, "DOC1");

        check(entry.getId().equals("Q1"), "getId");
        check(entry.getPatient().getId().equals("P1"), "getPatient");
        check(entry.getDoctorId().equals("DOC1"), "getDoctorId");
        check(entry.getStatus() == PatientQueueStatus.WAITING, "default status WAITING");
        check(entry.isWaiting(), "isWaiting true");
        check(!entry.isCompleted(), "isCompleted false");
        check(entry.getJoinedAt() != null, "joinedAt set");

        entry.setStatus(PatientQueueStatus.IN_CONSULTATION);
        check(entry.getStatus() == PatientQueueStatus.IN_CONSULTATION, "setStatus IN_CONSULTATION");
        check(!entry.isWaiting(), "isWaiting false after consult");
        check(!entry.isCompleted(), "isCompleted false during consult");

        entry.setStatus(PatientQueueStatus.COMPLETED);
        check(entry.isCompleted(), "isCompleted true after COMPLETED");

        entry.setStatus(PatientQueueStatus.CANCELLED);
        check(entry.isCompleted(), "isCompleted true after CANCELLED");

        entry.setStatus(PatientQueueStatus.NO_SHOW);
        check(entry.isCompleted(), "isCompleted true after NO_SHOW");

        expectIllegal(() -> new QueueEntry("", patient, "DOC1"), "empty entry id throws");
        expectIllegal(() -> new QueueEntry("Q2", null, "DOC1"), "null patient throws");
        expectIllegal(() -> new QueueEntry("Q2", patient, ""), "empty doctor id throws");

        QueueEntry entry2 = new QueueEntry("Q1", patient, "DOC2");
        check(entry.equals(entry2), "equals by id");
        check(entry.hashCode() == entry2.hashCode(), "hashCode by id");

        // Priority and tokenNumber
        QueueEntry entry3 = new QueueEntry("Q3", patient, "DOC1",
                PriorityLevel.URGENT, "A-010");
        check(entry3.getPriority() == PriorityLevel.URGENT, "getPriority URGENT");
        check(entry3.getTokenNumber().equals("A-010"), "getTokenNumber");
        entry3.setPriority(PriorityLevel.HIGH);
        check(entry3.getPriority() == PriorityLevel.HIGH, "setPriority HIGH");
        entry3.setTokenNumber("A-099");
        check(entry3.getTokenNumber().equals("A-099"), "setTokenNumber");

        // Default priority is NORMAL
        check(entry.getPriority() == PriorityLevel.NORMAL, "default priority NORMAL");
        check(entry.getTokenNumber() == null, "default tokenNumber null");

        System.out.println("QueueEntryTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
