package test.repository;

import model.Patient;

import exception.FileStorageException;

import repository.PatientRepository;

import java.nio.file.Files;
import java.nio.file.Path;

public class PatientRepositoryTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("PatientRepositoryTest");

        Path dir = Files.createTempDirectory("pqtest");
        String file = dir.resolve("patients.dat").toString();
        PatientRepository repo = new PatientRepository(file);

        Patient p1 = new Patient("P1", "John Doe", "555-0001", "Male", null, null);
        repo.save(p1);

        check(repo.findById("P1").isPresent(), "save + findById");
        check(repo.findById("P1").get().getName().equals("John Doe"), "findById content");

        {
            java.util.List<Patient> all = repo.findAll();
            check(all.size() == 1, "findAll size 1");
        }

        p1.setName("Jane Doe");
        repo.update(p1);
        check(repo.findById("P1").get().getName().equals("Jane Doe"), "update");

        try {
            repo.save(new Patient("P1", "Dup", "555", "M", null, null));
            failed++; System.out.println("  FAIL: duplicate save should throw");
        } catch (FileStorageException e) {
            passed++; System.out.println("  PASS: duplicate save throws FileStorageException");
        } catch (Exception e) {
            failed++; System.out.println("  FAIL: duplicate save wrong exception " + e.getClass().getSimpleName());
        }

        repo.delete("P1");
        check(!repo.findById("P1").isPresent(), "delete");
        check(repo.findAll().isEmpty(), "findAll empty after delete");

        try {
            repo.delete("MISSING");
            failed++; System.out.println("  FAIL: delete missing should throw");
        } catch (FileStorageException e) {
            passed++; System.out.println("  PASS: delete missing throws FileStorageException");
        } catch (Exception e) {
            failed++; System.out.println("  FAIL: delete missing wrong exception " + e.getClass().getSimpleName());
        }

        // Persistence across reload (new repository instance reading same file)
        repo.save(new Patient("P2", "Alice", "555-0002", "F", null, null));
        PatientRepository repo2 = new PatientRepository(file);
        check(repo2.findById("P2").isPresent(), "persistence across reload");

        // cleanup
        for (Path f : Files.list(dir).toArray(Path[]::new)) {
            Files.deleteIfExists(f);
        }
        Files.deleteIfExists(dir);

        System.out.println("PatientRepositoryTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
