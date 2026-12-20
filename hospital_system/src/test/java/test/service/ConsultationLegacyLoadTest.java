package test.service;

import model.Consultation;
import repository.ConsultationRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class ConsultationLegacyLoadTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("legacytest");
        Path file = dir.resolve("consultations.dat");

        ConsultationRepository repo = new ConsultationRepository(file.toString());
        Consultation legacy = new Consultation("C-OLD", "A-OLD", "P-OLD", "D-OLD", "Diagnosis", "Notes", 100.0);
        repo.save(legacy);

        ConsultationRepository loadedRepo = new ConsultationRepository(file.toString());
        Optional<Consultation> found = loadedRepo.findById("C-OLD");
        check(found.isPresent(), "legacy consultation found after reload");
        Consultation loaded = found.orElseThrow(() -> new AssertionError("consultation not found"));
        check(loaded.getVitalSigns() == null, "legacy vitalSigns is null");
        check(loaded.getMedicalTestRequests().isEmpty(), "legacy test list empty");

        System.out.println("ConsultationLegacyLoadTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
