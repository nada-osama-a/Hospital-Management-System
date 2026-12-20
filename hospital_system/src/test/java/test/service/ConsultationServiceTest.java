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
import model.QueueEntry;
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

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.nio.file.Files;
import java.nio.file.Path;

import util.PasswordUtil;

@FunctionalInterface
interface ThrowingRunnable {
    void run() throws Exception;
}

public class ConsultationServiceTest {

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

    private static class ThrowingConsultationRepository extends ConsultationRepository {
        ThrowingConsultationRepository(String filePath) throws Exception {
            super(filePath);
        }

        @Override
        public void update(Consultation object) {
            throw new RuntimeException("forced update failure");
        }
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

    private User admin;
    private User doctorUser;
    private User receptionist;
    private Doctor doctor;

    public ConsultationServiceTest() throws Exception {
        Path testDir = Files.createTempDirectory("cstest");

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

        admin = new Administrator("ADM1", "Admin", "admin", PasswordUtil.hash("pw"));

        Set<DayOfWeek> days = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        WorkSchedule schedule = new WorkSchedule(days, LocalTime.of(9, 0), LocalTime.of(17, 0));
        doctor = new Doctor("DOC1", "Dr. Smith", "drsmith",
                PasswordUtil.hash("pw"), "Cardiology", "D1", schedule, 120.0);
        doctorUser = doctor;

        userRepository.save(admin);
        userRepository.save(doctor);

        receptionist = new Receptionist("REC1", "Receptionist", "rec",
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
        System.out.println("ConsultationServiceTest");

        // 1. Schedule appointment (Monday 2027-01-04 10:00 within working hours)
        LocalDateTime apptTime = LocalDateTime.of(2027, Month.JANUARY, 4, 10, 0);
        Appointment appt = consultationService.scheduleAppointment(
                admin, "P1", "DOC1", apptTime, "Checkup", 120.0);
        check(appt.getStatus() == AppointmentStatus.SCHEDULED, "appointment SCHEDULED");
        check(appt.getPatientId().equals("P1"), "appointment patient");
        check(appt.getDoctorId().equals("DOC1"), "appointment doctor");

        // Outside working hours -> validation
        LocalDateTime late = LocalDateTime.of(2027, Month.JANUARY, 4, 20, 0);
        expectValidation(() -> consultationService.scheduleAppointment(
                admin, "P1", "DOC1", late, "Late", 50.0),
                "outside working hours throws");

        // 2. Check in
        QueueEntry entry = consultationService.checkIn(admin, appt.getId());
        check(entry.getStatus() == PatientQueueStatus.WAITING, "check-in WAITING");
        check(entry.getAppointmentId() != null && entry.getAppointmentId().equals(appt.getId()),
                "entry linked to appointment");

        // 3. Call next (doctor calls the waiting patient)
        QueueEntry called = consultationService.callNext(admin, "DOC1");
        check(called.getStatus() == PatientQueueStatus.IN_CONSULTATION, "called IN_CONSULTATION");

        // 4. Conduct consultation (doctor actor)
        Consultation consultation = consultationService.conductConsultation(
                doctorUser, called.getId(), "Flu", "Fever and cough", 120.0);
        check(consultation.getDiagnosis().equals("Flu"), "consultation diagnosis");
        check(consultation.getPatientId().equals("P1"), "consultation patient");
        check(consultation.getDoctorId().equals("DOC1"), "consultation doctor");

        // Non-doctor/non-admin cannot conduct
        expectUnauthorized(() -> consultationService.conductConsultation(
                receptionist, called.getId(), "x", "y", 10.0),
                "receptionist conduct unauthorized");

        // 5. Issue prescription (deducts stock)
        int before = pharmacyService.findMedicationById("M1").getQuantity();
        Prescription rx = consultationService.issuePrescription(
                doctorUser, consultation.getId(), "M1", "Paracetamol",
                "500mg", "After meals", 2);
        check(rx.getQuantity() == 2, "prescription quantity");
        int after = pharmacyService.findMedicationById("M1").getQuantity();
        check(after == before - 2, "stock deducted by 2");

        // Not enough stock
        expectValidation(() -> consultationService.issuePrescription(
                doctorUser, consultation.getId(), "M2", "Amoxicillin",
                "250mg", "Every 8h", 100),
                "insufficient stock throws");

        // 6. Complete consultation
        consultationService.completeConsultation(admin, called.getId());
        check(queueService.findEntryById(called.getId()).getStatus() == PatientQueueStatus.COMPLETED,
                "entry COMPLETED");
        Appointment updated = consultationService.findAppointmentById(appt.getId());
        check(updated.getStatus() == AppointmentStatus.COMPLETED, "appointment COMPLETED");

        // 7. Generate invoice
        int invoiceId = consultationService.generateInvoice(admin, consultation.getId());
        check(invoiceId > 0, "invoice generated id=" + invoiceId);

        // 8. Queries
        List<Appointment> doctorAppts = consultationService.getAppointmentsByDoctor("DOC1");
        check(doctorAppts.size() >= 1, "appointments by doctor");
        List<Consultation> doctorConsults = consultationService.getConsultationsByDoctor("DOC1");
        check(doctorConsults.size() >= 1, "consultations by doctor");
        List<Prescription> rxList = consultationService.getPrescriptionsByConsultation(consultation.getId());
        check(rxList.size() >= 1, "prescriptions by consultation");

        // Vital signs record
        LocalDateTime vsTime = LocalDateTime.of(2027, Month.JANUARY, 4, 10, 30);
        VitalSigns vs = new VitalSigns(36.5, 120, 80, 72, 16, 98, 70.0, vsTime);
        consultationService.recordVitalSigns(consultation.getId(), vs);
        Consultation reloaded = consultationService.findConsultationById(consultation.getId());
        check(reloaded.getVitalSigns() != null, "recordVitalSigns stored");
        check(reloaded.getVitalSigns().getOxygenSaturation() == 98,
                "recordVitalSigns oxygenSaturation");

        // Record vitals on non-existent consultation
        expectValidation(() -> consultationService.recordVitalSigns("NOPE", vs),
                "recordVitalSigns non-existent consultation throws");

        // Request test
        MedicalTestRequest tr = consultationService.requestTest(
                consultation.getId(), "Blood Test", "Fasting");
        check(tr.getStatus() == TestStatus.REQUESTED, "requestTest status REQUESTED");
        check(tr.getConsultationId().equals(consultation.getId()),
                "requestTest consultation link");
        Consultation reloaded2 = consultationService.findConsultationById(consultation.getId());
        check(reloaded2.getMedicalTestRequests().size() == 1, "requestTest stored");

        // Request test on non-existent consultation
        expectValidation(() -> consultationService.requestTest("NOPE", "X", null),
                "requestTest non-existent consultation throws");

        // Cancel test
        consultationService.cancelTest(tr.getId());
        Consultation reloaded3 = consultationService.findConsultationById(consultation.getId());
        check(reloaded3.getMedicalTestRequests().get(0).getStatus() == TestStatus.CANCELLED,
                "cancelTest status CANCELLED");

        // Cancel non-existent test
        expectValidation(() -> consultationService.cancelTest("NOPE"),
                "cancelTest non-existent test throws");

        runRollbackTests();

        System.out.println("ConsultationServiceTest results: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    private void runRollbackTests() throws Exception {
        System.out.println("  Rollback tests");
        Path rollbackDir = Files.createTempDirectory("rollbacktest");
        ConsultationRepository stubRepo = new ThrowingConsultationRepository(rollbackDir.resolve("consultations.dat").toString());

        ConsultationService rollbackService = new ConsultationService(
                queueService, appointmentRepository, stubRepo,
                prescriptionRepository, patientRepository, doctorService,
                pharmacyService, billingService, authService);

        LocalDateTime vsTime = LocalDateTime.now();
        VitalSigns vs = new VitalSigns(36.5, 120, 80, 72, 16, 98, 70.0, vsTime);

        Consultation rc = new Consultation("RC1", "RA1", "P1", "DOC1", "Dx", "Notes", 100.0);
        stubRepo.save(rc);
        expectHospital(() -> rollbackService.recordVitalSigns("RC1", vs), "recordVitalSigns throws HospitalException on update failure");
        check(rc.getVitalSigns() == null, "recordVitalSigns reverts vital signs in memory");

        Consultation rq = new Consultation("RQ1", "RA2", "P1", "DOC1", "Dx", "Notes", 100.0);
        stubRepo.save(rq);
        expectHospital(() -> rollbackService.requestTest("RQ1", "Blood Test", "Fasting"), "requestTest throws HospitalException on update failure");
        check(rq.getMedicalTestRequests().isEmpty(), "requestTest removes test request in memory");

        Consultation cn = new Consultation("CN1", "RA3", "P1", "DOC1", "Dx", "Notes", 100.0);
        MedicalTestRequest treq = new MedicalTestRequest("T-CN1", "CN1", "X-ray", "", TestStatus.REQUESTED, LocalDateTime.now());
        cn.addMedicalTestRequest(treq);
        stubRepo.save(cn);
        expectHospital(() -> rollbackService.cancelTest("T-CN1"), "cancelTest throws HospitalException on update failure");
        check(treq.getStatus() == TestStatus.REQUESTED, "cancelTest reverts test status in memory");
    }

    public static void main(String[] args) throws Exception {
        new ConsultationServiceTest().run();
    }
}
