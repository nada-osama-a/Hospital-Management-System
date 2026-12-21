
package gui;

import model.*;
import model.Common.Department;
import model.Common.Gender;
import model.Common.WorkSchedule;
import model.Patient.Patient;
import model.Pharmacy.Medication;
import model.Staff.Doctor;
import model.user.Administrator;
import service.*;
import service.patient.PatientQueueService;
import service.system.DepartmentService;
import factory.UserFactory;
import repository.*;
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

            UserRepository userRepository =
                    new UserRepository(DATA_DIR + "/users.dat");

            DepartmentRepository departmentRepository =
                    new DepartmentRepository(DATA_DIR + "/departments.dat");

            PatientRepository patientRepository =
                    new PatientRepository(DATA_DIR + "/patients.dat");

            AppointmentRepository appointmentRepository =
                    new AppointmentRepository(DATA_DIR + "/appointments.dat");

            ConsultationRepository consultationRepository =
                    new ConsultationRepository(DATA_DIR + "/consultations.dat");

            PrescriptionRepository prescriptionRepository =
                    new PrescriptionRepository(DATA_DIR + "/prescriptions.dat");

            QueueEntryRepository queueEntryRepository =
                    new QueueEntryRepository(DATA_DIR + "/queue.dat");

            // ---------- Member 4 Repositories ----------

            MedicationRepository medicationRepository =
                    new MedicationRepository(DATA_DIR + "/medications.dat");

            InvoiceRepository invoiceRepository =
                    new InvoiceRepository(DATA_DIR + "/invoices.dat");

            PaymentRepository paymentRepository =
                    new PaymentRepository(DATA_DIR + "/payments.dat");


            // ---------- Factories / Utilities ----------

            UserFactory userFactory = new UserFactory();


            // ---------- Services ----------

            AuthService authService =
                    new AuthService(userRepository);

            UserService userService =
                    new UserService(
                            userRepository,
                            userFactory,
                            authService
                    );

            DoctorService doctorService =
                    new DoctorService(
                            userRepository,
                            departmentRepository,
                            authService
                    );

            // Pharmacy Service
            PharmacyService pharmacyService =
                    new PharmacyService(medicationRepository);

            // Billing Service
            BillingService billingService =
                    new BillingService(
                            invoiceRepository,
                            paymentRepository
                    );

            PatientQueueService patientQueueService =
                    new PatientQueueService(
                            patientRepository,
                            queueEntryRepository,
                            doctorService,
                            authService
                    );

            ConsultationService consultationService =
                    new ConsultationService(
                            patientQueueService,
                            appointmentRepository,
                            consultationRepository,
                            prescriptionRepository,
                            patientRepository,
                            doctorService,
                            billingService,
                            authService
                    );

            DepartmentService departmentService =
                    new DepartmentService(
                            departmentRepository,
                            userRepository,
                            authService
                    );


            // ---------- Seed Data ----------

            seed(
                    userRepository,
                    departmentRepository,
                    patientRepository,
                    pharmacyService
            );


            // ---------- UI ----------

            LoginFrame loginFrame = new LoginFrame(
                    authService,
                    loggedInUser -> new DashboardFrame(
                            loggedInUser,
                            userService,
                            doctorService,
                            departmentService,
                            userFactory,
                            patientQueueService,
                            consultationService,
                            pharmacyService
                    )
            );

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    null,
                    "Failed to start application: " + e.getMessage(),
                    "Startup Error",
                    JOptionPane.ERROR_MESSAGE
            );

            e.printStackTrace();
        }
    }


    // ---------- Seed Initial Data ----------

    private static void seed(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            PatientRepository patientRepository,
            PharmacyService pharmacyService
    ) throws Exception {

        // ---------- Administrator ----------

        if (userRepository.findById("ADM1").isEmpty()) {

            userRepository.save(new Administrator(
                    "ADM1",
                    "System Administrator",
                    "admin",
                    PasswordUtil.hash("admin1234")
            ));
        }


        // ---------- Department ----------

        if (departmentRepository.findById("D1").isEmpty()) {

            departmentRepository.save(new Department(
                    "D1",
                    "General Medicine",
                    "Primary care department"
            ));
        }


        // ---------- Doctor ----------

        Set<DayOfWeek> scheduleDays = EnumSet.of(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY
        );

        WorkSchedule schedule = new WorkSchedule(
                scheduleDays,
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        );

        if (userRepository.findById("DOC1").isEmpty()) {

            Doctor doctor = new Doctor(
                    "DOC1",
                    "Dr. Sarah Smith",
                    "drsmith",
                    PasswordUtil.hash("doctor1234"),
                    "Cardiology",
                    "D1",
                    schedule,
                    new BigDecimal("120.00")
            );

            userRepository.save(doctor);
        }


        // ---------- Patient ----------

        if (patientRepository.findById("P1").isEmpty()) {

            patientRepository.save(new Patient(
                    "P1",
                    "John Doe",
                    LocalDate.of(1990, 5, 15),
                    Gender.MALE,
                    "555-1234",
                    "123 Main St",
                    "Jane Doe: 555-5678"
            ));
        }


        // ---------- Medications ----------

        if (pharmacyService.findMedicationById("M1") == null) {

            pharmacyService.addMedication(new Medication(
                    "M1",
                    "Paracetamol",
                    new BigDecimal("5.00"),
                    50,
                    10,
                    LocalDate.of(2028, 1, 1)
            ));
        }

        if (pharmacyService.findMedicationById("M2") == null) {

            pharmacyService.addMedication(new Medication(
                    "M2",
                    "Amoxicillin",
                    new BigDecimal("12.00"),
                    30,
                    5,
                    LocalDate.of(2027, 6, 1)
            ));
        }
    }
}
