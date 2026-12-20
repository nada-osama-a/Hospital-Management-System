package test.model;

import model.Patient;

import java.time.LocalDate;
import java.time.Month;

public class PatientTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) {
            passed++;
            System.out.println("  PASS: " + message);
        } else {
            failed++;
            System.out.println("  FAIL: " + message);
        }
    }

    private static void expectIllegal(Runnable action, String message) {
        try {
            action.run();
            failed++;
            System.out.println("  FAIL: " + message + " (no exception)");
        } catch (IllegalArgumentException e) {
            passed++;
            System.out.println("  PASS: " + message);
        }
    }

    public static void main(String[] args) {

        System.out.println("PatientTest");

            Patient p = new Patient("P1", "John Doe", "555-0101", "Male",
                    LocalDate.of(1980, Month.JANUARY, 15), "123 Main St");
        check(p.getId().equals("P1"), "getId");
        check(p.getName().equals("John Doe"), "getName");
        check(p.getPhone().equals("555-0101"), "getPhone");
        check(p.getGender().equals("Male"), "getGender");
        check(p.getDateOfBirth().equals(LocalDate.of(1980, Month.JANUARY, 15)), "getDateOfBirth");
        check(p.getAddress().equals("123 Main St"), "getAddress");
        check(p.isActive(), "isActive default true");

        p.setName("Jane Doe");
        check(p.getName().equals("Jane Doe"), "setName");
        p.setActive(false);
        check(!p.isActive(), "setActive false");

        expectIllegal(() -> new Patient("", "Name", "phone", "M", null, null),
                "empty patient id throws");
        expectIllegal(() -> new Patient("P2", "", "phone", "M", null, null),
                "empty patient name throws");
        expectIllegal(() -> new Patient("P2", "Name", "", "M", null, null),
                "empty patient phone throws");

        System.out.println("PatientTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }
}
