package service;

import exception.HospitalException;
import exception.UnauthorizedAccessException;
import exception.ValidationException;

import model.Appointment;
import model.AppointmentStatus;
import model.Consultation;
import model.InvoiceItem;
import model.MedicalTestRequest;
import model.Patient;
import model.PatientQueueStatus;
import model.Prescription;
import model.QueueEntry;
import model.Role;
import model.TestStatus;
import model.User;
import model.VitalSigns;
import model.Doctor;

import repository.AppointmentRepository;
import repository.ConsultationRepository;
import repository.PatientRepository;
import repository.PrescriptionRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import util.Validator;

public class ConsultationService {

    private final PatientQueueService queueService;
    private final AppointmentRepository appointmentRepository;
    private final ConsultationRepository consultationRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PharmacyService pharmacyService;
    private final BillingService billingService;
    private final AuthService authService;

    public ConsultationService(
            PatientQueueService queueService,
            AppointmentRepository appointmentRepository,
            ConsultationRepository consultationRepository,
            PrescriptionRepository prescriptionRepository,
            PatientRepository patientRepository,
            DoctorService doctorService,
            PharmacyService pharmacyService,
            BillingService billingService,
            AuthService authService) {

        this.queueService = queueService;
        this.appointmentRepository = appointmentRepository;
        this.consultationRepository = consultationRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.pharmacyService = pharmacyService;
        this.billingService = billingService;
        this.authService = authService;
    }

    // ---- Facade: schedule an appointment ----

    public Appointment scheduleAppointment(User actor, String patientId,
                                           String doctorId,
                                           LocalDateTime appointmentDateTime,
                                           String reason, double consultationFee)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(patientId, "Patient ID");
        Validator.requireText(doctorId, "Doctor ID");

        if (appointmentDateTime == null) {
            throw new ValidationException("Appointment date/time is required.");
        }

        Validator.requireText(reason, "Reason");

        patientRepository.findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient not found."));

        Doctor doctor = doctorService.findDoctorById(doctorId);

        if (!doctor.isActive()) {
            throw new ValidationException("Doctor is not active.");
        }

        if (!doctorService.canAttend(doctorId,
                appointmentDateTime.getDayOfWeek(),
                appointmentDateTime.toLocalTime(),
                Duration.ofMinutes(30))) {

            throw new ValidationException(
                    "Doctor is not available at the selected date/time.");
        }

        Appointment appointment = new Appointment(
                UUID.randomUUID().toString(),
                patientId,
                doctorId,
                appointmentDateTime,
                reason,
                consultationFee
        );

        try {
            appointmentRepository.save(appointment);
        } catch (Exception e) {
            throw new HospitalException(
                    "Failed to save appointment: " + e.getMessage(), e);
        }

        return appointment;
    }

    // ---- Facade: check a patient in (add to live queue) ----

    public synchronized QueueEntry checkIn(User actor, String appointmentId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(appointmentId, "Appointment ID");

        Appointment appointment = findAppointmentById(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new ValidationException(
                    "Appointment is not in scheduled status.");
        }

        patientRepository.findById(appointment.getPatientId())
                .orElseThrow(() -> new ValidationException("Patient not found."));

        QueueEntry entry = queueService.addToQueue(
                actor, appointment.getPatientId(), appointment.getDoctorId());

        entry.setAppointmentId(appointment.getId());

        return entry;
    }

    // ---- Facade: call the next patient from a doctor's queue ----

    public synchronized QueueEntry callNext(User actor, String doctorId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        return queueService.callNext(actor, doctorId);
    }

    // ---- Facade: conduct a consultation ----

    public synchronized Consultation conductConsultation(User actor, String entryId,
                                             String diagnosis, String notes,
                                             double consultationFee)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR);

        Validator.requireText(entryId, "Entry ID");
        Validator.requireText(diagnosis, "Diagnosis");

        QueueEntry entry = queueService.findEntryById(entryId);

        if (entry.getStatus() != PatientQueueStatus.IN_CONSULTATION) {
            throw new ValidationException(
                    "Patient is not currently in consultation.");
        }

        if (entry.getDoctorId() != null
                && !entry.getDoctorId().equals(actor.getId())
                && actor.getRole() != Role.ADMIN) {

            throw new UnauthorizedAccessException(
                    "You are not the assigned doctor for this patient.");
        }

        String appointmentId = entry.getAppointmentId();
        if (appointmentId == null) {
            throw new ValidationException(
                    "No appointment linked to this queue entry.");
        }

        Consultation consultation = new Consultation(
                UUID.randomUUID().toString(),
                appointmentId,
                entry.getPatient().getId(),
                entry.getDoctorId(),
                diagnosis,
                notes,
                consultationFee
        );

        try {
            consultationRepository.save(consultation);
        } catch (Exception e) {
            throw new HospitalException(
                    "Failed to save consultation: " + e.getMessage(), e);
        }

        return consultation;
    }

    // ---- Facade: issue a prescription (deducts pharmacy stock) ----

    public synchronized Prescription issuePrescription(User actor, String consultationId,
                                           String medicationId,
                                           String medicationName,
                                           String dosage, String instructions,
                                           int quantity)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR);

        Validator.requireText(consultationId, "Consultation ID");
        Validator.requireText(medicationId, "Medication ID");
        Validator.requireText(medicationName, "Medication name");
        Validator.requireText(dosage, "Dosage");
        Validator.requireText(instructions, "Instructions");

        Consultation consultation = findConsultationById(consultationId);

        if (!consultation.getDoctorId().equals(actor.getId())
                && actor.getRole() != Role.ADMIN) {

            throw new UnauthorizedAccessException(
                    "You are not the doctor of this consultation.");
        }

        Prescription prescription = new Prescription(
                UUID.randomUUID().toString(),
                consultationId,
                medicationId,
                medicationName,
                dosage,
                instructions,
                quantity
        );

        try {
            prescriptionRepository.save(prescription);
            consultation.addPrescription(prescription);
            consultationRepository.update(consultation);
        } catch (Exception e) {
            try {
                prescriptionRepository.delete(prescription.getId());
            } catch (Exception ignored) {
            }
            throw new HospitalException(
                    "Failed to issue prescription: " + e.getMessage(), e);
        }

        // Deduct the prescribed quantity from pharmacy stock
        int dispensed;
        try {
            dispensed = pharmacyService.dispenseMedication(
                    medicationId, quantity, false);
        } catch (Exception e) {
            throw new HospitalException(
                    "Prescription issued but stock could not be deducted: "
                            + e.getMessage(), e);
        }

        if (dispensed < quantity) {
            throw new ValidationException(
                    "Not enough stock available for medication " + medicationId);
        }

        return prescription;
    }

    public synchronized void recordVitalSigns(String consultationId, VitalSigns vitalSigns)
            throws HospitalException {

        Validator.requireText(consultationId, "Consultation ID");

        if (vitalSigns == null) {
            throw new ValidationException("Vital signs cannot be null.");
        }

        Consultation consultation = findConsultationById(consultationId);

        consultation.setVitalSigns(vitalSigns);

        try {
            consultationRepository.update(consultation);
        } catch (Exception e) {
            consultation.setVitalSigns(null);
            throw new HospitalException(
                    "Failed to record vital signs: " + e.getMessage(), e);
        }
    }

    public synchronized MedicalTestRequest requestTest(String consultationId, String testName,
                                           String notes)
            throws HospitalException {

        Validator.requireText(consultationId, "Consultation ID");
        Validator.requireText(testName, "Test name");

        Consultation consultation = findConsultationById(consultationId);

        MedicalTestRequest request = new MedicalTestRequest(
                UUID.randomUUID().toString(),
                consultationId,
                testName,
                notes,
                TestStatus.REQUESTED,
                LocalDateTime.now()
        );

        consultation.addMedicalTestRequest(request);

        try {
            consultationRepository.update(consultation);
        } catch (Exception e) {
            consultation.removeMedicalTestRequest(request.getId());
            throw new HospitalException(
                    "Failed to request test: " + e.getMessage(), e);
        }

        return request;
    }

    public synchronized void cancelTest(String testId) throws HospitalException {

        Validator.requireText(testId, "Test ID");

        Consultation target = null;
        MedicalTestRequest targetRequest = null;
        for (Consultation c : consultationRepository.findAll()) {
            for (MedicalTestRequest r : c.getMedicalTestRequests()) {
                if (r.getId().equals(testId)) {
                    target = c;
                    targetRequest = r;
                    break;
                }
            }
            if (target != null) {
                break;
            }
        }

        if (target == null) {
            throw new ValidationException("Test request not found.");
        }

        TestStatus previous = targetRequest.getStatus();
        targetRequest.setStatus(TestStatus.CANCELLED);

        try {
            consultationRepository.update(target);
        } catch (Exception e) {
            targetRequest.setStatus(previous);
            throw new HospitalException(
                    "Failed to cancel test: " + e.getMessage(), e);
        }
    }

    // ---- Facade: complete the consultation (queue + appointment) ----

    public synchronized void completeConsultation(User actor, String entryId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(entryId, "Entry ID");

        QueueEntry entry = queueService.findEntryById(entryId);

        if (entry.getStatus() != PatientQueueStatus.IN_CONSULTATION) {
            throw new ValidationException(
                    "Patient is not currently in consultation.");
        }

        queueService.completeEntry(actor, entryId);

        String appointmentId = entry.getAppointmentId();
        if (appointmentId != null) {
            Appointment appointment = findAppointmentById(appointmentId);
            appointment.setStatus(AppointmentStatus.COMPLETED);
            try {
                appointmentRepository.update(appointment);
            } catch (Exception e) {
                throw new HospitalException(
                        "Failed to update appointment: " + e.getMessage(), e);
            }
        }
    }

    // ---- Facade: generate an invoice for a consultation ----

    public int generateInvoice(User actor, String consultationId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.ACCOUNTANT, Role.DOCTOR);

        Validator.requireText(consultationId, "Consultation ID");

        Consultation consultation = findConsultationById(consultationId);

        int invoiceId = billingService.createInvoice(
                consultation.getPatientId()).getInvoiceId();

        billingService.addItemToInvoice(
                invoiceId,
                new InvoiceItem(
                        "Consultation fee (" + consultation.getId() + ")",
                        1,
                        BigDecimal.valueOf(consultation.getConsultationFee())));

        for (Prescription prescription : consultation.getPrescriptions()) {
            billingService.addItemToInvoice(
                    invoiceId,
                    new InvoiceItem(
                            "Medication: " + prescription.getMedicationName(),
                            prescription.getQuantity(),
                            BigDecimal.ZERO));
        }

        return invoiceId;
    }

    // ---- Read-only queries ----

    public List<Appointment> getAppointmentsByPatient(String patientId)
            throws HospitalException {

        Validator.requireText(patientId, "Patient ID");

        return appointmentRepository.findAll().stream()
                .filter(appointment -> patientId.equals(appointment.getPatientId()))
                .collect(Collectors.toList());
    }

    public List<Appointment> getAppointmentsByDoctor(String doctorId)
            throws HospitalException {

        Validator.requireText(doctorId, "Doctor ID");

        return appointmentRepository.findAll().stream()
                .filter(appointment -> doctorId.equals(appointment.getDoctorId()))
                .collect(Collectors.toList());
    }

    public List<Appointment> getAllAppointments() throws HospitalException {

        return new ArrayList<>(appointmentRepository.findAll());
    }

    public List<Consultation> getConsultationsByDoctor(String doctorId)
            throws HospitalException {

        Validator.requireText(doctorId, "Doctor ID");

        return consultationRepository.findAll().stream()
                .filter(consultation -> doctorId.equals(consultation.getDoctorId()))
                .collect(Collectors.toList());
    }

    public List<Consultation> getConsultationsByPatient(String patientId)
            throws HospitalException {

        Validator.requireText(patientId, "Patient ID");

        return consultationRepository.findAll().stream()
                .filter(consultation -> patientId.equals(consultation.getPatientId()))
                .collect(Collectors.toList());
    }

    public List<Prescription> getPrescriptionsByConsultation(String consultationId)
            throws HospitalException {

        Validator.requireText(consultationId, "Consultation ID");

        return prescriptionRepository.findAll().stream()
                .filter(prescription -> consultationId.equals(prescription.getConsultationId()))
                .collect(Collectors.toList());
    }

    public Appointment findAppointmentById(String appointmentId)
            throws HospitalException {

        Validator.requireText(appointmentId, "Appointment ID");

        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("Appointment not found."));
    }

    public Consultation findConsultationById(String consultationId)
            throws HospitalException {

        Validator.requireText(consultationId, "Consultation ID");

        return consultationRepository.findById(consultationId)
                .orElseThrow(() -> new ValidationException("Consultation not found."));
    }

    public Prescription findPrescriptionById(String prescriptionId)
            throws HospitalException {

        Validator.requireText(prescriptionId, "Prescription ID");

        return prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new ValidationException("Prescription not found."));
    }

    public Doctor getDoctor(String doctorId) throws HospitalException {
        return doctorService.findDoctorById(doctorId);
    }
}
