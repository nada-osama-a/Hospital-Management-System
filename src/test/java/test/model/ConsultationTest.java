package test.model;

import exception.ValidationException;

import model.Consultation;
import model.MedicalTestRequest;
import model.Prescription;
import model.TestStatus;
import model.VitalSigns;

import java.time.LocalDateTime;

public class ConsultationTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private static void expectValidation(Runnable action, String message) {
        try { action.run(); failed++; System.out.println("  FAIL: " + message + " (no exception)"); }
        catch (Exception e) { passed++; System.out.println("  PASS: " + message); }
    }

    private static void expectIllegal(Runnable action, String message) {
        try { action.run(); failed++; System.out.println("  FAIL: " + message + " (no exception)"); }
        catch (IllegalArgumentException e) { passed++; System.out.println("  PASS: " + message); }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("ConsultationTest");

        Consultation c = new Consultation("C1", "A1", "P1", "DOC1",
                "Flu", "Patient has fever and cough", 120.0);

        check(c.getId().equals("C1"), "getId");
        check(c.getAppointmentId().equals("A1"), "getAppointmentId");
        check(c.getPatientId().equals("P1"), "getPatientId");
        check(c.getDoctorId().equals("DOC1"), "getDoctorId");
        check(c.getDiagnosis().equals("Flu"), "getDiagnosis");
        check(c.getNotes().equals("Patient has fever and cough"), "getNotes");
        check(c.getConsultationFee() == 120.0, "getConsultationFee");
        check(c.getCreatedAt() != null, "createdAt set");
        check(c.getPrescriptions().isEmpty(), "no prescriptions initially");

        Prescription rx = new Prescription("RX1", "C1", "M1", "Paracetamol",
                "500mg", "After meals", 2);
        c.addPrescription(rx);
        check(c.getPrescriptions().size() == 1, "addPrescription size 1");
        check(c.getPrescriptions().get(0).getId().equals("RX1"), "addPrescription content");

        c.removePrescription("RX1");
        check(c.getPrescriptions().isEmpty(), "removePrescription empty");

        c.addPrescription(rx);
        c.addPrescription(new Prescription("RX2", "C1", "M2", "Amoxicillin",
                "250mg", "Every 8h", 3));
        check(c.getPrescriptions().size() == 2, "two prescriptions");
        // getPrescriptions returns a copy
        c.getPrescriptions().clear();
        check(c.getPrescriptions().size() == 2, "getPrescriptions returns copy");

        expectIllegal(() -> new Consultation("", "A1", "P1", "DOC1", "d", "n", 10.0), "empty id throws");
        expectIllegal(() -> new Consultation("C", "", "P1", "DOC1", "d", "n", 10.0), "empty appointment id throws");
        expectIllegal(() -> new Consultation("C", "A1", "", "DOC1", "d", "n", 10.0), "empty patient id throws");
        expectIllegal(() -> new Consultation("C", "A1", "P1", "", "d", "n", 10.0), "empty doctor id throws");
        expectIllegal(() -> new Consultation("C", "A1", "P1", "DOC1", "", "n", 10.0), "empty diagnosis throws");
        expectIllegal(() -> new Consultation("C", "A1", "P1", "DOC1", "d", "n", -10.0), "negative fee throws");

        try {
            c.addPrescription(null);
            failed++; System.out.println("  FAIL: addPrescription null throws");
        } catch (IllegalArgumentException e) {
            passed++; System.out.println("  PASS: addPrescription null throws");
        }

        Consultation c2 = new Consultation("C1", "A9", "P9", "D9", "x", "y", 1.0);
        check(c.equals(c2), "equals by id");
        check(c.hashCode() == c2.hashCode(), "hashCode by id");

        // VitalSigns nullable (loaded old data without vitals)
        check(c.getVitalSigns() == null, "consultation without vitals is null");
        LocalDateTime vsTime = LocalDateTime.now();
        VitalSigns vs = new VitalSigns(36.5, 120, 80, 72, 16, 98, 70.0, vsTime);
        c.setVitalSigns(vs);
        check(c.getVitalSigns() != null, "setVitalSigns stores vitals");
        check(c.getVitalSigns().getHeartRate() == 72, "getVitalSigns content");

        // MedicalTestRequests
        check(c.getMedicalTestRequests().isEmpty(), "no test requests initially");
        MedicalTestRequest tr = new MedicalTestRequest("T1", "C1", "Blood Test",
                null, TestStatus.REQUESTED, vsTime);
        c.addMedicalTestRequest(tr);
        check(c.getMedicalTestRequests().size() == 1, "addMedicalTestRequest size 1");
        c.removeMedicalTestRequest("T1");
        check(c.getMedicalTestRequests().isEmpty(), "removeMedicalTestRequest empty");
        c.addMedicalTestRequest(tr);
        c.getMedicalTestRequests().clear();
        check(c.getMedicalTestRequests().size() == 1, "getMedicalTestRequests returns copy");

        try {
            c.addMedicalTestRequest(null);
            failed++; System.out.println("  FAIL: addMedicalTestRequest null throws");
        } catch (IllegalArgumentException e) {
            passed++; System.out.println("  PASS: addMedicalTestRequest null throws");
        }

        System.out.println("ConsultationTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
