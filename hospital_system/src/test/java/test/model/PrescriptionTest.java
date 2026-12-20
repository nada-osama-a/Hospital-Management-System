package test.model;

import model.Prescription;

import java.time.LocalDateTime;

public class PrescriptionTest {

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
        System.out.println("PrescriptionTest");

        LocalDateTime now = LocalDateTime.now();
        Prescription p = new Prescription("RX1", "C1", "M1", "Paracetamol",
                "500mg", "Take after meals", 2);

        check(p.getId().equals("RX1"), "getId");
        check(p.getConsultationId().equals("C1"), "getConsultationId");
        check(p.getMedicationId().equals("M1"), "getMedicationId");
        check(p.getMedicationName().equals("Paracetamol"), "getMedicationName");
        check(p.getDosage().equals("500mg"), "getDosage");
        check(p.getInstructions().equals("Take after meals"), "getInstructions");
        check(p.getQuantity() == 2, "getQuantity");
        check(p.getIssuedAt() != null, "issuedAt set");

        p.setDosage("250mg");
        check(p.getDosage().equals("250mg"), "setDosage");
        p.setQuantity(5);
        check(p.getQuantity() == 5, "setQuantity");

        expectIllegal(() -> new Prescription("", "C1", "M1", "n", "d", "i", 1), "empty id throws");
        expectIllegal(() -> new Prescription("RX", "", "M1", "n", "d", "i", 1), "empty consultation id throws");
        expectIllegal(() -> new Prescription("RX", "C1", "", "n", "d", "i", 1), "empty medication id throws");
        expectIllegal(() -> new Prescription("RX", "C1", "M1", "", "d", "i", 1), "empty name throws");
        expectIllegal(() -> new Prescription("RX", "C1", "M1", "n", "", "i", 1), "empty dosage throws");
        expectIllegal(() -> new Prescription("RX", "C1", "M1", "n", "d", "", 1), "empty instructions throws");
        expectIllegal(() -> new Prescription("RX", "C1", "M1", "n", "d", "i", 0), "zero quantity throws");
        expectIllegal(() -> new Prescription("RX", "C1", "M1", "n", "d", "i", -3), "negative quantity throws");

        Prescription p2 = new Prescription("RX1", "C9", "M9", "x", "d", "i", 1);
        check(p.equals(p2), "equals by id");
        check(p.hashCode() == p2.hashCode(), "hashCode by id");

        System.out.println("PrescriptionTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
