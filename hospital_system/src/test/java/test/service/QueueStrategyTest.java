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

import patterns.strategy.FifoStrategy;
import patterns.strategy.PriorityThenArrivalStrategy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import util.PasswordUtil;

public class QueueStrategyTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private UserRepository userRepository;
    private DepartmentRepository departmentRepository;
    private PatientRepository patientRepository;
    private QueueEntryRepository queueEntryRepository;
    private AuthService authService;
    private DoctorService doctorService;

    private User admin;
    private Doctor doctor;

    public QueueStrategyTest() throws Exception {
        Path testDir = Files.createTempDirectory("strategytest");

        userRepository = new UserRepository(testDir.resolve("users.dat").toString());
        departmentRepository = new DepartmentRepository(testDir.resolve("departments.dat").toString());
        patientRepository = new PatientRepository(testDir.resolve("patients.dat").toString());
        queueEntryRepository = new QueueEntryRepository(testDir.resolve("queue.dat").toString());

        authService = new AuthService(userRepository);
        doctorService = new DoctorService(userRepository, departmentRepository, authService);

        admin = new model.Administrator("ADM1", "Admin", "admin", PasswordUtil.hash("pw"));

        Set<DayOfWeek> days = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        WorkSchedule schedule = new WorkSchedule(days, LocalTime.of(9, 0), LocalTime.of(17, 0));
        doctor = new Doctor("DOC1", "Dr. Smith", "drsmith",
                PasswordUtil.hash("pw"), "Cardiology", "D1", schedule, 100.0);

        userRepository.save(admin);
        userRepository.save(doctor);
        departmentRepository.save(new model.Department("D1", "General Medicine", "Primary care"));
        patientRepository.save(new model.Patient("P1", "John Doe", "555-0001", "Male", null, null));
    }

    public void run() throws Exception {
        System.out.println("QueueStrategyTest");

        testPriorityThenArrivalStrategy();
        testFifoStrategy();
        testStrategySwitchingChangesCallNextOrder();

        System.out.println("QueueStrategyTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    private PatientQueueService newService(Path dir, boolean usePriority) throws Exception {
        UserRepository ur = new UserRepository(dir.resolve("users.dat").toString());
        DepartmentRepository dr = new DepartmentRepository(dir.resolve("departments.dat").toString());
        PatientRepository pr = new PatientRepository(dir.resolve("patients.dat").toString());
        QueueEntryRepository qr = new QueueEntryRepository(dir.resolve("queue.dat").toString());
        AuthService as = new AuthService(ur);
        DoctorService ds = new DoctorService(ur, dr, as);

        User ad = new model.Administrator("ADM1", "Admin", "admin", PasswordUtil.hash("pw"));
        Set<DayOfWeek> days = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        WorkSchedule schedule = new WorkSchedule(days, LocalTime.of(9, 0), LocalTime.of(17, 0));
        Doctor doc = new Doctor("DOC1", "Dr. Smith", "drsmith",
                PasswordUtil.hash("pw"), "Cardiology", "D1", schedule, 100.0);

        ur.save(ad);
        ur.save(doc);
        dr.save(new model.Department("D1", "General Medicine", "Primary care"));
        pr.save(new model.Patient("P1", "John Doe", "555-0001", "Male", null, null));
        pr.save(new model.Patient("P2", "Jane Doe", "555-0002", "Female", null, null));
        pr.save(new model.Patient("P3", "Bob Smith", "555-0003", "M", null, null));

        if (usePriority) {
            return new PatientQueueService(pr, qr, ds, as, new PriorityThenArrivalStrategy());
        } else {
            return new PatientQueueService(pr, qr, ds, as, new FifoStrategy());
        }
    }

    private void testPriorityThenArrivalStrategy() throws Exception {
        System.out.println("  PriorityThenArrivalStrategy");

        Path dir = Files.createTempDirectory("strat1");
        PatientQueueService svc = newService(dir, true);

        svc.addToQueue(admin, "P1", "DOC1", PriorityLevel.NORMAL);
        Thread.sleep(10);
        svc.addToQueue(admin, "P2", "DOC1", PriorityLevel.URGENT);
        Thread.sleep(10);
        svc.addToQueue(admin, "P3", "DOC1", PriorityLevel.HIGH);

        List<QueueEntry> waiting = svc.getWaitingEntriesForDoctor("DOC1");
        check(waiting.size() == 3, "3 waiting entries");
        check(waiting.get(0).getPriority() == PriorityLevel.URGENT, "URGENT first");
        check(waiting.get(1).getPriority() == PriorityLevel.HIGH, "HIGH second");
        check(waiting.get(2).getPriority() == PriorityLevel.NORMAL, "NORMAL third");
    }

    private void testFifoStrategy() throws Exception {
        System.out.println("  FifoStrategy");

        Path dir = Files.createTempDirectory("strat2");
        PatientQueueService svc = newService(dir, false);

        svc.addToQueue(admin, "P2", "DOC1", PriorityLevel.URGENT);
        Thread.sleep(10);
        svc.addToQueue(admin, "P1", "DOC1", PriorityLevel.NORMAL);
        Thread.sleep(10);
        svc.addToQueue(admin, "P3", "DOC1", PriorityLevel.HIGH);

        List<QueueEntry> waiting = svc.getWaitingEntriesForDoctor("DOC1");
        check(waiting.size() == 3, "3 waiting entries");
        check(waiting.get(0).getPatient().getId().equals("P2"), "P2 first (arrived first)");
        check(waiting.get(1).getPatient().getId().equals("P1"), "P1 second");
        check(waiting.get(2).getPatient().getId().equals("P3"), "P3 third");
    }

    private void testStrategySwitchingChangesCallNextOrder() throws Exception {
        System.out.println("  Strategy switching changes callNext order");

        Path dir1 = Files.createTempDirectory("strat3a");
        PatientQueueService svc1 = newService(dir1, true);

        svc1.addToQueue(admin, "P1", "DOC1", PriorityLevel.NORMAL);
        Thread.sleep(10);
        svc1.addToQueue(admin, "P2", "DOC1", PriorityLevel.URGENT);

        QueueEntry called1 = svc1.callNext(admin, "DOC1");
        check(called1.getPatient().getId().equals("P2"), "Priority: URGENT called first");

        Path dir2 = Files.createTempDirectory("strat3b");
        PatientQueueService svc2 = newService(dir2, false);

        svc2.addToQueue(admin, "P1", "DOC1", PriorityLevel.NORMAL);
        Thread.sleep(10);
        svc2.addToQueue(admin, "P2", "DOC1", PriorityLevel.URGENT);

        QueueEntry called2 = svc2.callNext(admin, "DOC1");
        check(called2.getPatient().getId().equals("P1"), "FIFO: first arrived called first");
    }

    public static void main(String[] args) throws Exception {
        new QueueStrategyTest().run();
    }
}
