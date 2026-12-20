package test.model;

import model.Appointment;
import model.AppointmentStatus;

import java.time.LocalDateTime;
import java.time.Month;

public class AppointmentTest {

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
        System.out.println("AppointmentTest");

        LocalDateTime dt = LocalDateTime.of(2027, Month.MARCH, 5, 10, 30);
        Appointment a = new Appointment("A1", "P1", "DOC1", dt, "Checkup", 100.0);

        check(a.getId().equals("A1"), "getId");
        check(a.getPatientId().equals("P1"), "getPatientId");
        check(a.getDoctorId().equals("DOC1"), "getDoctorId");
        check(a.getAppointmentDateTime().equals(dt), "getAppointmentDateTime");
        check(a.getStatus() == AppointmentStatus.SCHEDULED, "default SCHEDULED");
        check(a.getReason().equals("Checkup"), "getReason");
        check(a.getConsultationFee() == 100.0, "getConsultationFee");
        check(a.isScheduled(), "isScheduled true");
        check(!a.isCompleted(), "isCompleted false");

        a.setStatus(AppointmentStatus.COMPLETED);
        check(a.isCompleted(), "isCompleted true after COMPLETED");
        check(!a.isScheduled(), "isScheduled false after COMPLETED");

        expectIllegal(() -> new Appointment("", "P1", "DOC1", dt, "r", 10.0), "empty id throws");
        expectIllegal(() -> new Appointment("A2", "", "DOC1", dt, "r", 10.0), "empty patient id throws");
        expectIllegal(() -> new Appointment("A2", "P1", "", dt, "r", 10.0), "empty doctor id throws");
        expectIllegal(() -> new Appointment("A2", "P1", "DOC1", null, "r", 10.0), "null datetime throws");
        expectIllegal(() -> new Appointment("A2", "P1", "DOC1", dt, "", 10.0), "empty reason throws");
        expectIllegal(() -> new Appointment("A2", "P1", "DOC1", dt, "r", -5.0), "negative fee throws");
        expectIllegal(() -> new Appointment("A2", "P1", "DOC1", dt, "r", Double.NaN), "NaN fee throws");

        Appointment a2 = new Appointment("A1", "P9", "D9", dt, "x", 1.0);
        check(a.equals(a2), "equals by id");
        check(a.hashCode() == a2.hashCode(), "hashCode by id");

        System.out.println("AppointmentTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
