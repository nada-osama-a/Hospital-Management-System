package test.service;

import model.Doctor;
import model.PatientQueueStatus;
import model.PriorityLevel;
import model.QueueEntry;
import model.Role;
import model.User;
import model.WorkSchedule;

import service.AuthService;
import service.DoctorService;
import service.PatientQueueService;

import repository.DepartmentRepository;
import repository.PatientRepository;
import repository.QueueEntryRepository;
import repository.UserRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import util.PasswordUtil;

public class QueueConcurrencyTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private static int successCount = 0;
    private static int failureCount = 0;

    public static void main(String[] args) throws Exception {
        new QueueConcurrencyTest().run();
    }

    public void run() throws Exception {
        System.out.println("QueueConcurrencyTest");

        testConcurrentCheckInSamePatient();
        testConcurrentCallNextNoDuplicate();

        System.out.println("QueueConcurrencyTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    private PatientQueueService setupService() throws Exception {
        Path testDir = Files.createTempDirectory("concurrencytest");

        UserRepository userRepository = new UserRepository(testDir.resolve("users.dat").toString());
        DepartmentRepository departmentRepository = new DepartmentRepository(testDir.resolve("departments.dat").toString());
        PatientRepository patientRepository = new PatientRepository(testDir.resolve("patients.dat").toString());
        QueueEntryRepository queueEntryRepository = new QueueEntryRepository(testDir.resolve("queue.dat").toString());

        AuthService authService = new AuthService(userRepository);
        DoctorService doctorService = new DoctorService(userRepository, departmentRepository, authService);

        User admin = new model.Administrator("ADM1", "Admin", "admin", PasswordUtil.hash("pw"));

        Set<DayOfWeek> days = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        WorkSchedule schedule = new WorkSchedule(days, LocalTime.of(9, 0), LocalTime.of(17, 0));
        Doctor doctor = new Doctor("DOC1", "Dr. Smith", "drsmith",
                PasswordUtil.hash("pw"), "Cardiology", "D1", schedule, 100.0);

        userRepository.save(admin);
        userRepository.save(doctor);
        departmentRepository.save(new model.Department("D1", "General Medicine", "Primary care"));
        patientRepository.save(new model.Patient("P1", "John Doe", "555-0001", "Male", null, null));
        patientRepository.save(new model.Patient("P2", "Jane Doe", "555-0002", "Female", null, null));
        patientRepository.save(new model.Patient("P3", "Bob Smith", "555-0003", "M", null, null));

        return new PatientQueueService(patientRepository, queueEntryRepository, doctorService, authService);
    }

    private void testConcurrentCheckInSamePatient() throws Exception {
        System.out.println("  Concurrent check-in same patient");

        PatientQueueService svc = setupService();
        User admin = new model.Administrator("ADM1", "Admin", "admin", PasswordUtil.hash("pw"));

        int threadCount = 20;
        CountDownLatch latch = new CountDownLatch(threadCount);
        successCount = 0;
        failureCount = 0;

        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            Thread t = new Thread(() -> {
                try {
                    svc.addToQueue(admin, "P1", "DOC1");
                    successCount++;
                } catch (Exception e) {
                    failureCount++;
                } finally {
                    latch.countDown();
                }
            });
            threads.add(t);
        }

        for (Thread t : threads) t.start();
        latch.await();

        check(successCount == 1, "exactly one check-in succeeded (" + successCount + " success, " + failureCount + " failed)");
        check(failureCount == threadCount - 1, "all other check-ins failed (" + failureCount + " failures)");

        List<QueueEntry> waiting = svc.getWaitingQueue("DOC1");
        check(waiting.size() == 1, "only one entry in queue");
        check(waiting.get(0).getStatus() == PatientQueueStatus.WAITING, "entry is WAITING");
    }

    private void testConcurrentCallNextNoDuplicate() throws Exception {
        System.out.println("  Concurrent callNext no duplicate");

        PatientQueueService svc = setupService();
        User admin = new model.Administrator("ADM1", "Admin", "admin", PasswordUtil.hash("pw"));

        svc.addToQueue(admin, "P1", "DOC1", PriorityLevel.NORMAL);
        svc.addToQueue(admin, "P2", "DOC1", PriorityLevel.NORMAL);
        svc.addToQueue(admin, "P3", "DOC1", PriorityLevel.NORMAL);

        int threadCount = 10;
        CountDownLatch latch = new CountDownLatch(threadCount);
        List<String> calledEntryIds = new ArrayList<>();
        Object lock = new Object();

        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            Thread t = new Thread(() -> {
                try {
                    QueueEntry entry = svc.callNext(admin, "DOC1");
                    synchronized (lock) {
                        calledEntryIds.add(entry.getId());
                    }
                } catch (Exception e) {
                    // Expected: no more waiting patients
                } finally {
                    latch.countDown();
                }
            });
            threads.add(t);
        }

        for (Thread t : threads) t.start();
        latch.await();

        check(calledEntryIds.size() == 3, "exactly 3 entries called (" + calledEntryIds.size() + " called)");
        check(calledEntryIds.stream().distinct().count() == calledEntryIds.size(),
                "no duplicate entry called");
    }
}
