package gui;

import model.Administrator;
import model.Department;
import model.Doctor;
import model.Patient;
import model.WorkSchedule;

import service.AuthService;
import service.BillingService;
import service.ConsultationService;
import service.DepartmentService;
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

import util.PasswordUtil;

import javax.swing.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

public class HospitalApp {

    private static final String DATA_DIR = "data";

    public static void main(String[] args) {

        SwingUtilities.invokeLater(HospitalApp::launch);
    }

    private static void launch() {

        try {

            // ---------- Repositories ----------
            UserRepository userRepository = new UserRepository(
                    DATA_DIR + "/users.dat");
            DepartmentRepository departmentRepository = new DepartmentRepository(
                    DATA_DIR + "/departments.dat");
            PatientRepository patientRepository = new PatientRepository(
                    DATA_DIR + "/patients.dat");
            AppointmentRepository appointmentRepository = new AppointmentRepository(
                    DATA_DIR + "/appointments.dat");
            ConsultationRepository consultationRepository = new ConsultationRepository(
                    DATA_DIR + "/consultations.dat");
            PrescriptionRepository prescriptionRepository = new PrescriptionRepository(
                    DATA_DIR + "/prescriptions.dat");
            QueueEntryRepository queueEntryRepository = new QueueEntryRepository(
                    DATA_DIR + "/queue.dat");

            // ---------- Factories / utilities ----------
            UserFactory userFactory = new UserFactory();

            // ---------- Services ----------
            AuthService authService = new AuthService(userRepository);

            UserService userService = new UserService(
                    userRepository, userFactory, authService);

            DoctorService doctorService = new DoctorService(
                    userRepository, departmentRepository, authService);

            BillingService billingService = new BillingService();
            PharmacyService pharmacyService = new PharmacyService();

            PatientQueueService patientQueueService = new PatientQueueService(
                    patientRepository, queueEntryRepository,
                    doctorService, authService);

            ConsultationService consultationService = new ConsultationService(
                    patientQueueService,
                    appointmentRepository,
                    consultationRepository,
                    prescriptionRepository,
                    patientRepository,
                    doctorService,
                    pharmacyService,
                    billingService,
                    authService);

            DepartmentService departmentService = new DepartmentService(
                    departmentRepository, userRepository, authService);

            // ---------- Seed data (idempotent-ish) ----------
            seed(userRepository, departmentRepository, patientRepository,
                    pharmacyService);

            // ---------- UI ----------
            LoginFrame loginFrame = new LoginFrame(authService,
                    loggedInUser -> new DashboardFrame(
                            loggedInUser,
                            userService,
                            doctorService,
                            departmentService,
                            userFactory,
                            patientQueueService,
                            consultationService,
                            pharmacyService
                    ));

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Failed to start application: " + e.getMessage(),
                    "Startup Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private static void seed(UserRepository userRepository,
                             DepartmentRepository departmentRepository,
                             PatientRepository patientRepository,
                             PharmacyService pharmacyService) {

        try {
            if (!userRepository.findById("ADM1").isPresent()) {
                userRepository.save(new Administrator(
                        "ADM1", "System Administrator", "admin",
                        PasswordUtil.hash("admin1234")));
            }
        } catch (Exception ignored) {
        }

        try {
            if (!departmentRepository.findById("D1").isPresent()) {
                departmentRepository.save(new Department(
                        "D1", "General Medicine", "Primary care department"));
            }
        } catch (Exception ignored) {
        }

        Set<DayOfWeek> scheduleDays = EnumSet.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        WorkSchedule schedule = new WorkSchedule(
                scheduleDays, LocalTime.of(9, 0), LocalTime.of(17, 0));

        try {
            if (userRepository.findById("DOC1") == null) {
                Doctor doctor = new Doctor(
                        "DOC1", "Dr. Sarah Smith", "drsmith",
                        PasswordUtil.hash("doctor1234"),
                        "Cardiology", "D1", schedule, 120.0);
                userRepository.save(doctor);
            }
        } catch (Exception ignored) {
        }

        try {
            if (!patientRepository.findById("P1").isPresent()) {
                patientRepository.save(new Patient(
                        "P1", "John Doe", "555-0101", "Male", null, null));
            }
        } catch (Exception ignored) {
        }

        try {
            pharmacyService.addMedication(new model.Medication(
                    "M1", "Paracetamol",
                    new BigDecimal("5.00"), 50, 10,
                    LocalDate.of(2028, 1, 1)));
            pharmacyService.addMedication(new model.Medication(
                    "M2", "Amoxicillin",
                    new BigDecimal("12.00"), 30, 5,
                    LocalDate.of(2027, 6, 1)));
        } catch (Exception ignored) {
        }
    }
}
