package service;

import exception.HospitalException;
import exception.ValidationException;

import model.Appointment;
import model.Patient;
import model.Role;
import model.User;

import patterns.decorator.ActiveOnlyFilter;
import patterns.decorator.AllPatientsSearch;
import patterns.decorator.NameFilter;
import patterns.decorator.PatientSearch;
import patterns.decorator.PhoneFilter;

import repository.AppointmentRepository;
import repository.PatientRepository;

import util.Validator;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class PatientService {

    private PatientRepository patientRepository;
    private AppointmentRepository appointmentRepository;
    private AuthService authService;

    public PatientService(PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            AuthService authService) {

        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.authService = authService;
    }

    // Validate patient information
    private void validatePatient(Patient patient)
            throws HospitalException {

        if (patient == null) {
            throw new ValidationException("Patient cannot be null.");
        }

        Validator.requireText(patient.getId(), "Patient ID");
        Validator.requireText(patient.getName(), "Patient name");
        Validator.requireText(patient.getPhone(), "Phone number");

        if (patient.getDateOfBirth() == null) {
            throw new ValidationException("Date of birth is required.");
        }

        if (patient.getDateOfBirth().isAfter(LocalDate.now())) {
            throw new ValidationException(
                    "Date of birth cannot be in the future.");
        }

        if (patient.getGender() == null) {
            throw new ValidationException("Gender is required.");
        }

        if (!patient.getPhone().trim().matches("\\+?[0-9]{7,15}")) {
            throw new ValidationException(
                    "Phone number must contain 7-15 digits "
                    + "(a leading + is allowed).");
        }
    }

    // Check whether the patient still has unfinished appointments
    private boolean hasOpenAppointments(String patientId) {

        return appointmentRepository.findByPatientId(patientId)
                .stream()
                .anyMatch(Appointment::isOpen);
    }

    // Add new patient
    public void addPatient(User actor, Patient patient)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        validatePatient(patient);

        if (patientRepository.findById(patient.getId()).isPresent()) {
            throw new ValidationException("Patient ID already exists.");
        }

        patientRepository.save(patient);
    }

    // Update patient information
    public void updatePatient(User actor, Patient patient)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        validatePatient(patient);

        // Make sure patient exists
        findPatientById(patient.getId());

        patientRepository.update(patient);
    }

    // Deactivate patient
    public void deactivatePatient(User actor, String patientId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        Patient patient = findPatientById(patientId);

        if (hasOpenAppointments(patientId)) {
            throw new ValidationException(
                    "Cannot deactivate a patient who has unfinished appointments.");
        }

        patient.setActive(false);

        patientRepository.update(patient);
    }

    // Find patient by ID
    public Patient findPatientById(String patientId)
            throws HospitalException {

        Validator.requireText(patientId, "Patient ID");

        return patientRepository.findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient not found."));
    }

    // Get all patients
    public List<Patient> getAllPatients()
            throws HospitalException {

        return patientRepository.findAll();
    }

    // Get active patients
    public List<Patient> getActivePatients()
            throws HospitalException {

        return getAllPatients()
                .stream()
                .filter(Patient::isActive)
                .collect(Collectors.toList());
    }

    // Search patients. Empty filters are skipped; the rest are stacked
    // on top of each other (Decorator pattern).
    public List<Patient> searchPatients(String name, String phone,
            boolean activeOnly)
            throws HospitalException {

        PatientSearch search = new AllPatientsSearch(getAllPatients());

        if (name != null && !name.trim().isEmpty()) {
            search = new NameFilter(search, name);
        }

        if (phone != null && !phone.trim().isEmpty()) {
            search = new PhoneFilter(search, phone);
        }

        if (activeOnly) {
            search = new ActiveOnlyFilter(search);
        }

        return search.getResults();
    }
}
