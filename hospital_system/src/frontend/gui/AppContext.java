package gui;

import factory.UserFactory;
import model.Common.Department;
import model.Common.Gender;
import model.Common.WorkSchedule;
import model.Patient.Patient;
import model.Pharmacy.Medication;
import model.User.Role;
import repository.appointment.AppointmentRepository;
import repository.billing.InvoiceRepository;
import repository.billing.PaymentRepository;
import repository.clinical.ConsultationRepository;
import repository.patient.PatientRepository;
import repository.patient.QueueEntryRepository;
import repository.pharmacy.MedicationRepository;
import repository.pharmacy.PrescriptionRepository;
import repository.system.DepartmentRepository;
import repository.user.UserRepository;
import service.*;
import service.patient.PatientQueueService;
import service.patient.PatientService;
import service.system.DepartmentService;
import service.system.ReportService;

import javax.swing.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;

final class AppContext {

    private static final String DATA_DIR = "data";

    private static DashboardFrame.Services services;

    static DashboardFrame.Services services() {
        if (services == null) {
            services = create();
        }
        return services;
    }

    private static DashboardFrame.Services create() {
        try {
            UserRepository users = new UserRepository(DATA_DIR + "/users.dat");
            DepartmentRepository departments = new DepartmentRepository(DATA_DIR + "/departments.dat");
            PatientRepository patients = new PatientRepository(DATA_DIR + "/patients.dat");
            AppointmentRepository appointments = new AppointmentRepository(DATA_DIR + "/appointments.dat");
            ConsultationRepository consultations = new ConsultationRepository(DATA_DIR + "/consultations.dat");
            PrescriptionRepository prescriptions = new PrescriptionRepository(DATA_DIR + "/prescriptions.dat");
            QueueEntryRepository queueEntries = new QueueEntryRepository(DATA_DIR + "/queue.dat");
            MedicationRepository medications = new MedicationRepository(DATA_DIR + "/medications.dat");
            InvoiceRepository invoices = new InvoiceRepository(DATA_DIR + "/invoices.dat");
            PaymentRepository payments = new PaymentRepository(DATA_DIR + "/payments.dat");

            UserFactory factory = new UserFactory();
            AuthService auth = new AuthService(users);
            DoctorService doctorService = new DoctorService(users, departments, auth);
            PatientService patientService = new PatientService(patients, appointments, auth);
            PharmacyService pharmacy = new PharmacyService(medications, prescriptions, auth);
            BillingService billing = new BillingService(invoices, payments);
            PatientQueueService queue = new PatientQueueService(patients, queueEntries, doctorService, auth);

            DashboardFrame.Services created = new DashboardFrame.Services(
                    auth,
                    new UserService(users, factory, auth),
                    factory,
                    doctorService,
                    new DepartmentService(departments, users, auth),
                    patientService,
                    new AppointmentService(appointments, patientService, doctorService, auth),
                    queue,
                    new ConsultationService(queue, appointments, consultations, prescriptions,
                            patients, doctorService, billing, pharmacy, auth),
                    pharmacy,
                    billing,
                    new ReportService(pharmacy, billing));

            seed(users, departments, patients, pharmacy, factory);
            return created;
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Failed to start application: " + e.getMessage(),
                    "Startup Error", JOptionPane.ERROR_MESSAGE);
            throw new IllegalStateException(e);
        }
    }

    private static void seed(UserRepository users, DepartmentRepository departments,
            PatientRepository patients, PharmacyService pharmacy, UserFactory factory)
            throws Exception {
        String[][] accounts = {
            {"ADM1", "System Administrator", "admin", "admin1234", "ADMIN"},
            {"REC1", "Front Desk", "reception", "reception1234", "RECEPTIONIST"},
            {"PHA1", "Pharmacist", "pharmacist", "pharmacy1234", "PHARMACIST"},
            {"ACC1", "Accountant", "accountant", "account1234", "ACCOUNTANT"}
        };
        for (String[] a : accounts) {
            if (users.findById(a[0]).isEmpty() && users.findByUsername(a[2]) == null) {
                users.save(factory.createUser(Role.valueOf(a[4]), a[0], a[1], a[2], a[3]));
            }
        }
        if (departments.findById("D1").isEmpty()) {
            departments.save(new Department("D1", "General Medicine", "Primary care department"));
        }
        if (users.findById("DOC1").isEmpty() && users.findByUsername("drsmith") == null) {
            WorkSchedule schedule = new WorkSchedule(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                    LocalTime.of(9, 0), LocalTime.of(17, 0));
            users.save(factory.createDoctor("DOC1", "Dr. Sarah Smith", "drsmith", "doctor1234",
                    "General Medicine", "D1", schedule, new BigDecimal("120.00")));
        }
        if (patients.findById("P1").isEmpty()) {
            patients.save(new Patient("P1", "John Doe", LocalDate.of(1990, 5, 15), Gender.MALE,
                    "5551234567", "123 Main St", "Jane Doe: 5555678901"));
        }
        if (pharmacy.findMedicationById("M1") == null) {
            pharmacy.addMedication(new Medication("M1", "Paracetamol", new BigDecimal("5.00"),
                    50, 10, LocalDate.now().plusYears(2)));
        }
        if (pharmacy.findMedicationById("M2") == null) {
            pharmacy.addMedication(new Medication("M2", "Amoxicillin", new BigDecimal("12.00"),
                    30, 5, LocalDate.now().plusYears(1)));
        }
    }
}
