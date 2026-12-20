package test.model;

import model.VitalSigns;

import exception.ValidationException;

import java.time.LocalDateTime;

public class VitalSignsTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private static LocalDateTime now() {
        return LocalDateTime.now();
    }

    public static void main(String[] args) throws Exception {
        System.out.println("VitalSignsTest");

        LocalDateTime vsTime = LocalDateTime.now();
        VitalSigns v = new VitalSigns(36.5, 120, 80, 72, 16, 98, 70.0, vsTime);

        check(v.getTemperature() == 36.5, "getTemperature");
        check(v.getSystolicBP() == 120, "getSystolicBP");
        check(v.getDiastolicBP() == 80, "getDiastolicBP");
        check(v.getHeartRate() == 72, "getHeartRate");
        check(v.getRespiratoryRate() == 16, "getRespiratoryRate");
        check(v.getOxygenSaturation() == 98, "getOxygenSaturation");
        check(v.getWeight() == 70.0, "getWeight");
        check(v.getRecordedAt() != null, "getRecordedAt not null");

        VitalSigns v0 = new VitalSigns(36.5, 120, 80, 72, 16, 0, 70.0, now());
        check(v0.getOxygenSaturation() == 0, "oxygenSaturation 0 valid");
        VitalSigns v100 = new VitalSigns(36.5, 120, 80, 72, 16, 100, 70.0, now());
        check(v100.getOxygenSaturation() == 100, "oxygenSaturation 100 valid");

        VitalSigns vhr1 = new VitalSigns(36.5, 120, 80, 1, 16, 98, 70.0, now());
        check(vhr1.getHeartRate() == 1, "heartRate 1 valid");
        VitalSigns vhr220 = new VitalSigns(36.5, 120, 80, 220, 16, 98, 70.0, now());
        check(vhr220.getHeartRate() == 220, "heartRate 220 valid");

        checkException(() -> new VitalSigns(36.5, 120, 80, 72, 16, -1, 70.0, now()),
                "oxygenSaturation -1 throws");
        checkException(() -> new VitalSigns(36.5, 120, 80, 72, 16, 101, 70.0, now()),
                "oxygenSaturation 101 throws");
        checkException(() -> new VitalSigns(36.5, 120, 80, 0, 16, 98, 70.0, now()),
                "heartRate 0 throws");
        checkException(() -> new VitalSigns(36.5, 120, 80, 221, 16, 98, 70.0, now()),
                "heartRate 221 throws");
        checkException(() -> new VitalSigns(29.0, 120, 80, 72, 16, 98, 70.0, now()),
                "temperature 29 throws");
        checkException(() -> new VitalSigns(46.0, 120, 80, 72, 16, 98, 70.0, now()),
                "temperature 46 throws");
        checkException(() -> new VitalSigns(36.5, 120, 80, 72, 16, 98, 70.0, null),
                "null recordedAt throws");

        VitalSigns v2 = new VitalSigns(36.5, 120, 80, 72, 16, 98, 70.0, vsTime);
        check(v.equals(v2), "equals same values");
        check(v.hashCode() == v2.hashCode(), "hashCode same values");
        VitalSigns v3 = new VitalSigns(37.0, 120, 80, 72, 16, 98, 70.0, now());
        check(!v.equals(v3), "equals different temperature");

        v.setOxygenSaturation(95);
        check(v.getOxygenSaturation() == 95, "setOxygenSaturation");
        checkException(() -> v.setHeartRate(0), "setHeartRate 0 throws");
        checkException(() -> v.setOxygenSaturation(150), "setOxygenSaturation 150 throws");

        System.out.println("VitalSignsTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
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

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
