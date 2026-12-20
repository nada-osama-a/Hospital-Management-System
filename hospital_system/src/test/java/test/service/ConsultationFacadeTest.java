package test.service;

import model.Administrator;
import model.Appointment;
import model.AppointmentStatus;
import model.Consultation;
import model.Doctor;
import model.MedicalTestRequest;
import model.Patient;
import model.PatientQueueStatus;
import model.Prescription;
import model.Receptionist;
import model.Role;
import model.TestStatus;
import model.User;
import model.VitalSigns;
import model.WorkSchedule;

import exception.HospitalException;
import exception.UnauthorizedAccessException;
import exception.ValidationException;

import service.AuthService;
import service.BillingService;
import service.ConsultationService;
import service.DoctorService;
import service.PatientQueueService;
import service.PharmacyService;
import service.UserService;

import factory.UserFactory;

import repository.AppointmentRepository;
import repository.ConsultationRepository;
import repository.DepartmentRepository;
import repository.PatientRepository;
import repository.PrescriptionRepository;
import repository.QueueEntryRepository;
import repository.UserRepository;

import patterns.facade.ConsultationFacade;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import util.PasswordUtil;

public class ConsultationFacadeTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean condition, String message) {
        if (condition) { passed++; System.out.println("  PASS: " + message); }
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private static void expectValidation(ThrowingRunnable action, String message) {
        try { action.run(); failed++; System.out.println("  FAIL: " + message + " (no exception)"); }
        catch (ValidationException e) { passed++; System.out.println("  PASS: " + message); }
        catch (Exception e) { failed++; System.out.println("  FAIL: " + message + " (wrong " + e.getClass().getSimpleName() + ")"); }
    }

    private static void expectUnauthorized(ThrowingRunnable action, String message) {
        try { action.run(); failed++; System.out.println("  FAIL: " + message + " (no exception)"); }
        catch (UnauthorizedAccessException e) { passed++; System.out.println("  PASS: " + message); }
        catch (Exception e) { failed++; System.out.println("  FAIL: " + message + " (wrong " + e.getClass().getSimpleName() + ")"); }
    }

    private static void expectHospital(ThrowingRunnable action, String message) {
        try { action.run(); failed++; System.out.println("  FAIL: " + message + " (no exception)"); }
        catch (HospitalException e) { passed++; System.out.println("  PASS: " + message); }
        catch (Exception e) { failed++; System.out.println("  FAIL: " + message + " (wrong " + e.getClass().getSimpleName() + ")"); }
    }

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }

    private UserRepository userRepository;
    private DepartmentRepository departmentRepository;
    private PatientRepository patientRepository;
    private AppointmentRepository appointmentRepository;
    private ConsultationRepository consultationRepository;
    private PrescriptionRepository prescriptionRepository;
    private QueueEntryRepository queueEntryRepository;

    private AuthService authService;
    private UserService userService;
    private DoctorService doctorService;
    private BillingService billingService;
    private PharmacyService pharmacyService;
    private PatientQueueService queueService;
    private ConsultationService consultationService;
    private ConsultationFacade facade;

    private User admin;
    private User doctorUser;

    public ConsultationFacadeTest() throws Exception {
        Path testDir = Files.createTempDirectory("facadetest");

        userRepository = new UserRepository(testDir.resolve("users.dat").toString());
        departmentRepository = new DepartmentRepository(testDir.resolve("departments.dat").toString());
        patientRepository = new PatientRepository(testDir.resolve("patients.dat").toString());
        appointmentRepository = new AppointmentRepository(testDir.resolve("appointments.dat").toString());
        consultationRepository = new ConsultationRepository(testDir.resolve("consultations.dat").toString());
        prescriptionRepository = new PrescriptionRepository(testDir.resolve("prescriptions.dat").toString());
        queueEntryRepository = new QueueEntryRepository(testDir.resolve("queue.dat").toString());

        authService = new AuthService(userRepository);
        UserFactory userFactory = new UserFactory();
        userService = new UserService(userRepository, userFactory, authService);
        doctorService = new DoctorService(userRepository, departmentRepository, authService);
        billingService = new BillingService();
        pharmacyService = new PharmacyService();

        queueService = new PatientQueueService(
                patientRepository, queueEntryRepository, doctorService, authService);

        consultationService = new ConsultationService(
                queueService, appointmentRepository, consultationRepository,
                prescriptionRepository, patientRepository, doctorService,
                pharmacyService, billingService, authService);

        facade = new ConsultationFacade(consultationService, queueService);

        admin = new Administrator("ADM1", "Admin", "admin", PasswordUtil.hash("pw"));

        Set<DayOfWeek> days = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        WorkSchedule schedule = new WorkSchedule(days, LocalTime.of(9, 0), LocalTime.of(17, 0));
        Doctor doctor = new Doctor("DOC1", "Dr. Smith", "drsmith",
                PasswordUtil.hash("pw"), "Cardiology", "D1", schedule, 120.0);
        doctorUser = doctor;

        userRepository.save(admin);
        userRepository.save(doctor);

        Receptionist receptionist = new Receptionist("REC1", "Receptionist", "rec",
                PasswordUtil.hash("pw"));
        userRepository.save(receptionist);

        departmentRepository.save(new model.Department("D1", "General Medicine", "Primary care"));

        patientRepository.save(new Patient("P1", "John Doe", "555-0001", "Male", null, null));

        pharmacyService.addMedication(new model.Medication(
                "M1", "Paracetamol", new java.math.BigDecimal("5.00"), 50, 10,
                java.time.LocalDate.of(2028, 1, 1)));
        pharmacyService.addMedication(new model.Medication(
                "M2", "Amoxicillin", new java.math.BigDecimal("12.00"), 5, 2,
                java.time.LocalDate.of(2027, 6, 1)));
    }

    public void run() throws Exception {
        System.out.println("ConsultationFacadeTest");

        testFullSuccessScenario();
        testInvalidInput();
        testPartialFailurePrescription();
        testGetPatientHistory();

        System.out.println("ConsultationFacadeTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    private void testFullSuccessScenario() throws Exception {
        System.out.println("  Full success scenario");

        LocalDateTime apptTime = LocalDateTime.of(2027, Month.JANUARY, 4, 10, 0);
        Appointment appt = consultationService.scheduleAppointment(
                admin, "P1", "DOC1", apptTime, "Checkup", 120.0);
        check(appt.getStatus() == AppointmentStatus.SCHEDULED, "appointment scheduled");

        model.QueueEntry entry = consultationService.checkIn(admin, appt.getId());
        check(entry.getStatus() == PatientQueueStatus.WAITING, "check-in waiting");

        model.QueueEntry called = consultationService.callNext(admin, "DOC1");
        check(called.getStatus() == PatientQueueStatus.IN_CONSULTATION, "called in consultation");

        Consultation consultation = facade.startConsultation(
                doctorUser, called.getId(), "Flu", "Fever and cough", 120.0);
        check(consultation.getDiagnosis().equals("Flu"), "startConsultation diagnosis");
        check(consultation.getPatientId().equals("P1"), "startConsultation patient");

        LocalDateTime vsTime = LocalDateTime.of(2027, Month.JANUARY, 4, 10, 30);
        facade.saveVitals(doctorUser, consultation.getId(),
                36.5, 120, 80, 72, 16, 98, 70.0, vsTime);
        Consultation reloaded = consultationService.findConsultationById(consultation.getId());
        check(reloaded.getVitalSigns() != null, "saveVitals stored");
        check(reloaded.getVitalSigns().getOxygenSaturation() == 98, "saveVitals oxygen");

        MedicalTestRequest tr = facade.requestTest(doctorUser, consultation.getId(),
                "Blood Test", "Fasting");
        check(tr.getStatus() == TestStatus.REQUESTED, "requestTest status requested");

        Prescription rx = facade.addPrescription(doctorUser, consultation.getId(),
                "M1", "Paracetamol", "500mg", "After meals", 2);
        check(rx.getQuantity() == 2, "addPrescription quantity");

        facade.completeVisit(doctorUser, called.getId());
        check(queueService.findEntryById(called.getId()).getStatus() == PatientQueueStatus.COMPLETED,
                "completeVisit entry completed");
        Appointment updated = consultationService.findAppointmentById(appt.getId());
        check(updated.getStatus() == AppointmentStatus.COMPLETED, "completeVisit appointment completed");

        List<Consultation> history = facade.getPatientHistory("P1");
        check(history.size() >= 1, "getPatientHistory has consultations");
    }

    private void testInvalidInput() throws Exception {
        System.out.println("  Invalid input");

        expectValidation(() -> facade.startConsultation(null, "E1", "Dx", "N", 10.0),
                "startConsultation null actor");
        expectValidation(() -> facade.startConsultation(doctorUser, "", "Dx", "N", 10.0),
                "startConsultation empty entryId");
        expectValidation(() -> facade.startConsultation(doctorUser, "NOPE", "Dx", "N", 10.0),
                "startConsultation non-existent entry");

        expectValidation(() -> facade.saveVitals(null, "C1", 36.5, 120, 80, 72, 16, 98, 70.0, LocalDateTime.now()),
                "saveVitals null actor");
        expectValidation(() -> facade.saveVitals(doctorUser, "", 36.5, 120, 80, 72, 16, 98, 70.0, LocalDateTime.now()),
                "saveVitals empty consultationId");
        expectValidation(() -> facade.saveVitals(doctorUser, "NOPE", 36.5, 120, 80, 72, 16, 98, 70.0, LocalDateTime.now()),
                "saveVitals non-existent consultation");

        expectValidation(() -> facade.requestTest(null, "C1", "X", null),
                "requestTest null actor");
        expectValidation(() -> facade.requestTest(doctorUser, "", "X", null),
                "requestTest empty consultationId");
        expectValidation(() -> facade.requestTest(doctorUser, "NOPE", "X", null),
                "requestTest non-existent consultation");

        expectUnauthorized(() -> facade.addPrescription(null, "C1", "M1", "M", "D", "I", 1),
                "addPrescription null actor");
        expectValidation(() -> facade.addPrescription(doctorUser, "", "M1", "M", "D", "I", 1),
                "addPrescription empty consultationId");
        expectValidation(() -> facade.addPrescription(doctorUser, "NOPE", "M1", "M", "D", "I", 1),
                "addPrescription non-existent consultation");

        expectValidation(() -> facade.completeVisit(null, "E1"),
                "completeVisit null actor");
        expectValidation(() -> facade.completeVisit(doctorUser, ""),
                "completeVisit empty entryId");
        expectValidation(() -> facade.completeVisit(doctorUser, "NOPE"),
                "completeVisit non-existent entry");

        expectValidation(() -> facade.getPatientHistory(""),
                "getPatientHistory empty patientId");
    }

    private void testPartialFailurePrescription() throws Exception {
        System.out.println("  Partial failure prescription");

        LocalDateTime apptTime = LocalDateTime.of(2027, Month.JANUARY, 5, 10, 0);
        Appointment appt = consultationService.scheduleAppointment(
                admin, "P1", "DOC1", apptTime, "Checkup2", 120.0);
        model.QueueEntry entry = consultationService.checkIn(admin, appt.getId());
        model.QueueEntry called = consultationService.callNext(admin, "DOC1");
        Consultation consultation = facade.startConsultation(
                doctorUser, called.getId(), "Flu", "Fever", 120.0);

        model.QueueEntry queueBefore = queueService.findEntryById(called.getId());
        Appointment apptBefore = consultationService.findAppointmentById(appt.getId());

        expectValidation(() -> facade.addPrescription(doctorUser, consultation.getId(),
                "M2", "Amoxicillin", "250mg", "Every 8h", 100),
                "addPrescription insufficient stock throws");

        model.QueueEntry queueAfter = queueService.findEntryById(called.getId());
        check(queueAfter.getStatus() == queueBefore.getStatus(),
                "queue status unchanged after failed prescription");
        check(queueAfter.getId().equals(queueBefore.getId()),
                "queue entry id unchanged after failed prescription");

        Appointment apptAfter = consultationService.findAppointmentById(appt.getId());
        check(apptAfter.getStatus() == apptBefore.getStatus(),
                "appointment status unchanged after failed prescription");
    }

    private void testGetPatientHistory() throws Exception {
        System.out.println("  Get patient history");

        List<Consultation> history = facade.getPatientHistory("P1");
        check(history.size() >= 2, "patient has multiple consultations");

        expectValidation(() -> facade.getPatientHistory(""),
                "getPatientHistory empty id throws");

        List<Consultation> emptyHistory = facade.getPatientHistory("NOPE");
        check(emptyHistory.isEmpty(), "getPatientHistory non-existent patient returns empty");
    }

    public static void main(String[] args) throws Exception {
        new ConsultationFacadeTest().run();
    }
}
