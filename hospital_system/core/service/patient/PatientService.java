package service.patient;
import exception.HospitalException;
import exception.ValidationException;
import model.*;
import model.Appointment.Appointment;
import model.Patient.Patient;
import model.User.Role;
import model.User.User;
import patterns.decorator.*;
import repository.*;
import repository.appointment.AppointmentRepository;
import repository.patient.PatientRepository;
import service.AuthService;
import util.Validator;
import java.time.LocalDate;
import java.util.ArrayList;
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

    private boolean hasOpenAppointments(String patientId) {

        List<Appointment> appointments = appointmentRepository.findByPatientId(patientId);
        for (Appointment appointment : appointments) {
            if (appointment.isOpen()) {
                return true;
            }
        }
        return false;
    }

    public void addPatient(User actor, Patient patient)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        validatePatient(patient);

        if (patientRepository.findById(patient.getId()).isPresent()) {
            throw new ValidationException("Patient ID already exists.");
        }

        patientRepository.save(patient);
    }


    public void updatePatient(User actor, Patient patient)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        validatePatient(patient);

        findPatientById(patient.getId());

        patientRepository.update(patient);
    }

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

    public Patient findPatientById(String patientId)
            throws HospitalException {

        Validator.requireText(patientId, "Patient ID");

        return patientRepository.findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient not found."));
    }


    public List<Patient> getAllPatients()
            throws HospitalException {

        return patientRepository.findAll();
    }

    public List<Patient> getActivePatients()
            throws HospitalException {

        List<Patient> activePatients = new ArrayList<>();
        for (Patient patient : getAllPatients()) {
            if (patient != null && patient.isActive()) {
                activePatients.add(patient);
            }
        }
        return activePatients;
    }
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
