package test.service;

import model.Administrator;
import model.Doctor;
import model.Patient;
import model.PatientQueueStatus;
import model.PriorityLevel;
import model.QueueEntry;
import model.Role;
import model.User;
import model.WorkSchedule;

import exception.UnauthorizedAccessException;
import exception.ValidationException;

import service.AuthService;
import service.DoctorService;
import service.PatientQueueService;

import repository.DepartmentRepository;
import repository.PatientRepository;
import repository.QueueEntryRepository;
import repository.UserRepository;

import patterns.observer.QueueObserver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import util.PasswordUtil;

public class PatientQueueServiceTest implements QueueObserver {

    private int notifyCount = 0;

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private static void expectValidation(ThrowingRunnable action, String message) {
        try { action.run(); failed++; System.out.println("  FAIL: " + message + " (no exception)"); }
        catch (ValidationException e) { passed++; System.out.println("  PASS: " + message); }
        catch (Exception e) { failed++; System.out.println("  FAIL: " + message + " (wrong exception " + e.getClass().getSimpleName() + ")"); }
    }

    private static void expectUnauthorized(ThrowingRunnable action, String message) {
        try { action.run(); failed++; System.out.println("  FAIL: " + message + " (no exception)"); }
        catch (UnauthorizedAccessException e) { passed++; System.out.println("  PASS: " + message); }
        catch (Exception e) { failed++; System.out.println("  FAIL: " + message + " (wrong exception " + e.getClass().getSimpleName() + ")"); }
    }

    private UserRepository userRepository;
    private DepartmentRepository departmentRepository;
    private PatientRepository patientRepository;
    private QueueEntryRepository queueEntryRepository;
    private DoctorService doctorService;
    private AuthService authService;
    private PatientQueueService queueService;

    private User admin;
    private Doctor doctor;

    public PatientQueueServiceTest() throws Exception {
        Path testDir = Files.createTempDirectory("pqtest");

        userRepository = new UserRepository(testDir.resolve("users.dat").toString());
        departmentRepository = new DepartmentRepository(testDir.resolve("departments.dat").toString());
        patientRepository = new PatientRepository(testDir.resolve("patients.dat").toString());
        queueEntryRepository = new QueueEntryRepository(testDir.resolve("queue.dat").toString());

        authService = new AuthService(userRepository);
        doctorService = new DoctorService(userRepository, departmentRepository, authService);

        queueService = new PatientQueueService(
                patientRepository, queueEntryRepository, doctorService, authService);
        queueService.registerObserver(this);

        admin = new Administrator("ADM1", "Admin", "admin", PasswordUtil.hash("pw"));

        Set<DayOfWeek> days = EnumSet.of(DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY);
        WorkSchedule schedule = new WorkSchedule(days, LocalTime.of(9, 0), LocalTime.of(17, 0));
        doctor = new Doctor("DOC1", "Dr. Smith", "drsmith",
                PasswordUtil.hash("pw"), "Cardiology", "D1", schedule, 100.0);

        userRepository.save(admin);
        userRepository.save(doctor);
    }

    @Override
    public void onQueueUpdated(List<QueueEntry> queue) {
        notifyCount++;
    }

    public void run() throws Exception {
        System.out.println("PatientQueueServiceTest");

        notifyCount = 0;

        // Register + queue a new patient
        QueueEntry e1 = queueService.registerAndQueue(admin, "P1", "John Doe",
                "555-0001", "Male", "DOC1");
        check(e1.getStatus() == PatientQueueStatus.WAITING, "new entry WAITING");
        check(queueService.getWaitingCount("DOC1") == 1, "waiting count 1");
        check(notifyCount == 1, "observer notified on registerAndQueue");

        // Add a second (existing) patient to queue
        queueService.registerAndQueue(admin, "P2", "Jane Doe",
                "555-0002", "Female", "DOC1");
        check(queueService.getWaitingCount("DOC1") == 2, "waiting count 2 after adding P2");

        // Duplicate waiting prevented for the same patient/doctor
        expectValidation(() -> queueService.addToQueue(admin, "P1", "DOC1"),
                "duplicate waiting throws ValidationException");

        // Call next
        QueueEntry called = queueService.callNext(admin, "DOC1");
        check(called.getStatus() == PatientQueueStatus.IN_CONSULTATION, "called entry IN_CONSULTATION");
        check(queueService.getWaitingCount("DOC1") == 1, "waiting count 1 after call");

        // Complete
        queueService.completeEntry(admin, called.getId());
        check(queueService.findEntryById(called.getId()).getStatus() == PatientQueueStatus.COMPLETED,
                "completed entry COMPLETED");

        // Cancel
        QueueEntry toCancel = queueService.getWaitingQueue("DOC1").get(0);
        queueService.cancelEntry(admin, toCancel.getId());
        check(queueService.findEntryById(toCancel.getId()).getStatus() == PatientQueueStatus.CANCELLED,
                "cancelled entry CANCELLED");

        // No show (need a waiting entry first)
        queueService.registerAndQueue(admin, "P3", "Bob Smith", "555-0003", "M", "DOC1");
        QueueEntry ns = queueService.getWaitingQueue("DOC1").get(0);
        queueService.markNoShow(admin, ns.getId());
        check(queueService.findEntryById(ns.getId()).getStatus() == PatientQueueStatus.NO_SHOW,
                "no-show entry NO_SHOW");

        // findPatientById
        Patient p = queueService.findPatientById("P1");
        check(p != null && p.getName().equals("John Doe"), "findPatientById");

        // Auth: null actor
        expectUnauthorized(() -> queueService.addToQueue(null, "P1", "DOC1"),
                "null actor unauthorized");

        check(queueService.getAllPatients().size() >= 2, "patients persisted");

        // Token format and sequence
        queueService.registerAndQueue(admin, "P7", "Token Patient",
                "555-0007", "M", "DOC1");
        QueueEntry tkFirst = queueService.getWaitingQueue("DOC1").get(0);
        check(tkFirst.getTokenNumber() != null
                && tkFirst.getTokenNumber().matches("A-\\d{3}"),
                "token format A-001");

        // Priority ordering: URGENT before NORMAL
        queueService.registerAndQueue(admin, "P4", "Urgent Patient",
                "555-0004", "M", "DOC1", PriorityLevel.URGENT);
        queueService.registerAndQueue(admin, "P5", "Normal Patient",
                "555-0005", "F", "DOC1", PriorityLevel.NORMAL);
        QueueEntry calledHigh = queueService.callNext(admin, "DOC1");
        check(calledHigh.getPriority() == PriorityLevel.URGENT,
                "callNext picks URGENT first");

        // FIFO tie-break between same priority
        QueueEntry calledNormal = queueService.callNext(admin, "DOC1");
        check(calledNormal.getPriority() == PriorityLevel.NORMAL,
                "callNext picks NORMAL after URGENT");

        // Old overloads use NORMAL priority
        QueueEntry oldStyle = queueService.addToQueue(admin, "P1", "DOC1");
        check(oldStyle.getPriority() == PriorityLevel.NORMAL,
                "old addToQueue uses NORMAL");

        // Token sequence continues after reload
        PatientQueueService reloadedService = new PatientQueueService(
                patientRepository, queueEntryRepository, doctorService, authService);
        QueueEntry reloadedEntry = reloadedService.registerAndQueue(admin, "P6",
                "Reload Patient", "555-0006", "M", "DOC1");
        check(reloadedEntry.getTokenNumber() != null,
                "reload generates token");

        System.out.println("PatientQueueServiceTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    public static void main(String[] args) throws Exception {
        new PatientQueueServiceTest().run();
    }
}
