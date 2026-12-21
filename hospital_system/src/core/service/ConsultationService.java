package service;

import model.Billing.Invoice;
import patterns.composite.InvoiceComponent;
import exception.HospitalException;
import exception.UnauthorizedAccessException;
import exception.ValidationException;

import model.Appointment.Appointment;
import model.Appointment.AppointmentStatus;
import model.Billing.InvoiceItem;
import model.Clinical.Consultation;
import model.Clinical.MedicalTestRequest;
import model.Clinical.TestStatus;
import model.Patient.PatientQueueStatus;
import model.Patient.QueueEntry;
import model.Patient.VitalSigns;
import model.Pharmacy.Prescription;
import model.Staff.Doctor;
import model.Pharmacy.Medication;
import model.User.Role;
import model.User.User;
import repository.appointment.AppointmentRepository;
import repository.clinical.ConsultationRepository;
import repository.patient.PatientRepository;
import repository.pharmacy.PrescriptionRepository;
import service.patient.PatientQueueService;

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
    private final BillingService billingService;
    private final PharmacyService pharmacyService;
    private final AuthService authService;

    public ConsultationService(
            PatientQueueService queueService,
            AppointmentRepository appointmentRepository,
            ConsultationRepository consultationRepository,
            PrescriptionRepository prescriptionRepository,
            PatientRepository patientRepository,
            DoctorService doctorService,
            BillingService billingService,
            PharmacyService pharmacyService,
            AuthService authService) {

        if (queueService == null || appointmentRepository == null
                || consultationRepository == null || prescriptionRepository == null
                || patientRepository == null || doctorService == null
                || billingService == null || pharmacyService == null
                || authService == null) {
            throw new IllegalArgumentException("Consultation dependencies cannot be null.");
        }

        this.queueService = queueService;
        this.appointmentRepository = appointmentRepository;
        this.consultationRepository = consultationRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.billingService = billingService;
        this.pharmacyService = pharmacyService;
        this.authService = authService;
    }

    public Appointment scheduleAppointment(User actor, String patientId,
                                           String doctorId,
                                           LocalDateTime appointmentDateTime,
                                           String reason, BigDecimal consultationFee)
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
                appointmentDateTime.toLocalDate(),
                appointmentDateTime.toLocalTime(),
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

        try {
            queueService.linkAppointment(entry.getId(), appointment.getId());
            appointment.checkIn();
            appointmentRepository.update(appointment);
        } catch (Exception e) {
            try {
                queueService.cancelEntry(actor, entry.getId());
            } catch (Exception ignored) {
            }
            appointment.setStatus(AppointmentStatus.SCHEDULED);
            try {
                appointmentRepository.update(appointment);
            } catch (Exception ignored) {
            }
            if (e instanceof HospitalException) {
                throw (HospitalException) e;
            }
            throw new HospitalException("Failed to check in appointment: " + e.getMessage(), e);
        }

        return entry;
    }

    public synchronized QueueEntry callNext(User actor, String doctorId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        return queueService.callNext(actor, doctorId);
    }

    public synchronized Consultation conductConsultation(User actor, String entryId,
                                             String diagnosis, String notes,
                                             BigDecimal consultationFee)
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

        if (entry.getPatient() == null || entry.getPatient().getId() == null) {
            throw new ValidationException("Queue entry has no patient.");
        }
        if (entry.getDoctorId() == null || entry.getDoctorId().trim().isEmpty()) {
            throw new ValidationException("Queue entry has no doctor.");
        }

        String appointmentId = entry.getAppointmentId();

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

        if (appointmentId != null) {
            Appointment appointment = findAppointmentById(appointmentId);
            if (appointment.getStatus() == AppointmentStatus.CHECKED_IN) {
                appointment.start();
                try {
                    appointmentRepository.update(appointment);
                } catch (Exception e) {
                    appointment.setStatus(AppointmentStatus.CHECKED_IN);
                    throw new HospitalException(
                            "Failed to start appointment: " + e.getMessage(), e);
                }
            }
        }

        return consultation;
    }

public Prescription issuePrescription(User actor, String consultationId,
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

    if (pharmacyService.findMedicationById(medicationId) == null) {
        throw new ValidationException("Medication not found in the pharmacy.");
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
            consultation.removePrescription(prescription.getId());
                prescriptionRepository.delete(prescription.getId());
        } catch (Exception ignored) {
        }

        throw new HospitalException(
                "Failed to issue prescription: " + e.getMessage(), e);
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
            AppointmentStatus previous = appointment.getStatus();
            try {
                finishAppointment(appointment);
                appointmentRepository.update(appointment);
            } catch (Exception e) {
                appointment.setStatus(previous);
                if (e instanceof HospitalException) {
                    throw (HospitalException) e;
                }
                throw new HospitalException(
                        "Failed to update appointment: " + e.getMessage(), e);
            }
        }
    }

    private void finishAppointment(Appointment appointment) throws HospitalException {
        AppointmentStatus status = appointment.getStatus();
        if (status == AppointmentStatus.COMPLETED) {
            return;
        }
        if (status == AppointmentStatus.CANCELLED || status == AppointmentStatus.NO_SHOW) {
            throw new ValidationException("Appointment can no longer be completed.");
        }
        if (status == AppointmentStatus.SCHEDULED) {
            appointment.checkIn();
        }
        if (appointment.getStatus() == AppointmentStatus.CHECKED_IN) {
            appointment.start();
        }
        if (appointment.getStatus() == AppointmentStatus.IN_PROGRESS) {
            appointment.complete();
        }
    }

    public int generateInvoice(User actor, String consultationId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.ACCOUNTANT, Role.DOCTOR);

        Validator.requireText(consultationId, "Consultation ID");

        Consultation consultation = findConsultationById(consultationId);

        String feeLine = "Consultation fee (" + consultation.getId() + ")";
        for (Invoice existing : billingService.getAllInvoices()) {
            for (InvoiceComponent item : existing.getItems()) {
                if (item instanceof InvoiceItem
                        && feeLine.equals(((InvoiceItem) item).getDescription())) {
                    throw new ValidationException("This consultation is already billed on invoice #"
                            + existing.getInvoiceId() + ".");
                }
            }
        }
        java.util.List<InvoiceComponent> items = new ArrayList<>();
        items.add(new InvoiceItem(feeLine, 1, consultation.getConsultationFee()));
        for (Prescription issued : consultation.getPrescriptions()) {
            Prescription prescription = prescriptionRepository.findById(issued.getId()).orElse(issued);
            if (prescription.getStatus() == model.Pharmacy.PrescriptionStatus.REJECTED) {
                continue;
            }
            Medication medication = pharmacyService.findMedicationById(prescription.getMedicationId());
            if (medication == null) {
                throw new ValidationException(
                        "Cannot price medication " + prescription.getMedicationName() + ".");
            }
            items.add(new InvoiceItem("Medication: " + prescription.getMedicationName(),
                    prescription.getQuantity(), medication.getPrice()));
        }
        return billingService.createInvoice(consultation.getPatientId(), items).getInvoiceId();
    }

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
