package service;
import exception.*;
import model.Appointment.Appointment;
import model.Common.WorkSchedule;
import model.Patient.Patient;
import model.Staff.Doctor;
import model.User.Role;
import model.User.User;
import repository.appointment.AppointmentRepository;
import service.patient.PatientService;
import util.Validator;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public class AppointmentService {

    private AppointmentRepository appointmentRepository;
    private PatientService patientService;
    private DoctorService doctorService;
    private AuthService authService;

    public AppointmentService(AppointmentRepository appointmentRepository,
            PatientService patientService,
            DoctorService doctorService,
            AuthService authService) {

        this.appointmentRepository = appointmentRepository;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.authService = authService;
    }

    private boolean isOnSlotBoundary(WorkSchedule schedule, LocalTime start) {

        long minutes = Duration.between(
                schedule.getStartTime(), start).toMinutes();

        return minutes % Appointment.SLOT_LENGTH.toMinutes() == 0
                && start.getSecond() == 0
                && start.getNano() == 0;
    }

    private boolean isInPast(LocalDate date, LocalTime time) {
        return LocalDateTime.of(date, time).isBefore(LocalDateTime.now());
    }

    private Appointment loadAppointment(String appointmentId)
            throws HospitalException {

        Validator.requireText(appointmentId, "Appointment ID");

        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() ->
                        new ValidationException("Appointment not found."));
    }

    public Appointment bookAppointment(User actor, String patientId,
            String doctorId, LocalDate date, LocalTime startTime,
            String reason)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        Validator.requireText(patientId, "Patient ID");
        Validator.requireText(doctorId, "Doctor ID");
        Validator.requireText(reason, "Reason");

        if (date == null || startTime == null) {
            throw new ValidationException("Date and time are required.");
        }

        Patient patient = patientService.findPatientById(patientId);

        if (!patient.isActive()) {
            throw new ValidationException("Patient is inactive.");
        }

        Doctor doctor = doctorService.findDoctorById(doctorId);

        if (!doctor.isActive()) {
            throw new ValidationException("Doctor is inactive.");
        }

        checkSlot(doctor, patientId, date, startTime, null);

        Appointment appointment = new Appointment(
                "APT-" + UUID.randomUUID().toString()
                        .substring(0, 8).toUpperCase(),
                patientId,
                doctorId,
                date,
                startTime,
                reason,
                doctor.getConsultationFee()
        );

        appointmentRepository.save(appointment);

        return appointment;
    }

    public void checkIn(User actor, String appointmentId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        Appointment appointment = loadAppointment(appointmentId);

        appointment.checkIn();

        appointmentRepository.update(appointment);
    }

    public void startAppointment(User actor, String appointmentId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR);

        Appointment appointment = loadAppointment(appointmentId);

        requireOwnAppointment(actor, appointment);

        appointment.start();

        appointmentRepository.update(appointment);
    }

    public void completeAppointment(User actor, String appointmentId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR);

        Appointment appointment = loadAppointment(appointmentId);

        requireOwnAppointment(actor, appointment);

        appointment.complete();

        appointmentRepository.update(appointment);
    }

    public void cancelAppointment(User actor, String appointmentId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        Appointment appointment = loadAppointment(appointmentId);

        appointment.cancel();

        appointmentRepository.update(appointment);
    }

    public void markNoShow(User actor, String appointmentId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);

        Appointment appointment = loadAppointment(appointmentId);

        appointment.markNoShow();

        appointmentRepository.update(appointment);
    }

    private void requireOwnAppointment(User actor, Appointment appointment)
            throws UnauthorizedAccessException {

        if (actor.getRole() == Role.DOCTOR
                && !actor.getId().equals(appointment.getDoctorId())) {

            throw new UnauthorizedAccessException(
                    "You can only manage your own appointments.");
        }
    }

    public Appointment findAppointmentById(String appointmentId)
            throws HospitalException {

        return loadAppointment(appointmentId);
    }

    public List<Appointment> getAllAppointments()
            throws HospitalException {

        return sorted(appointmentRepository.findAll());
    }

    public List<Appointment> getAppointmentsByPatient(String patientId)
            throws HospitalException {

        Validator.requireText(patientId, "Patient ID");

        return sorted(appointmentRepository.findByPatientId(patientId));
    }

    public List<Appointment> getAppointmentsByDoctor(String doctorId)
            throws HospitalException {

        Validator.requireText(doctorId, "Doctor ID");

        return sorted(appointmentRepository.findByDoctorId(doctorId));
    }

    public List<Appointment> getDoctorSchedule(String doctorId,
            LocalDate date)
            throws HospitalException {

        if (date == null) {
            throw new ValidationException("Date is required.");
        }

        List<Appointment> result = new ArrayList<>();
        for (Appointment appointment : getAppointmentsByDoctor(doctorId)) {
            if (appointment != null
                    && date.equals(appointment.getDate())
                    && appointment.occupiesSlot()) {
                result.add(appointment);
            }
        }
        return result;
    }

    public List<LocalTime> getAvailableSlots(String doctorId,
            LocalDate date)
            throws HospitalException {

        if (date == null) {
            throw new ValidationException("Date is required.");
        }

        Doctor doctor = doctorService.findDoctorById(doctorId);
        WorkSchedule schedule = doctor.getWorkSchedule();

        List<LocalTime> slots = new ArrayList<>();

        if (!doctor.isActive() || schedule == null
                || !schedule.isWorkingOn(date.getDayOfWeek())) {
            return slots;
        }

        List<Appointment> booked = getDoctorSchedule(doctorId, date);

        LocalTime time = schedule.getStartTime();

        while (Duration.between(time, schedule.getEndTime())
                .compareTo(Appointment.SLOT_LENGTH) >= 0) {

            final LocalTime slotStart = time;

            boolean taken = booked.stream().anyMatch(
                    appointment -> appointment.overlaps(date, slotStart));

            if (!taken && !isInPast(date, slotStart)) {
                slots.add(slotStart);
            }

            time = time.plus(Appointment.SLOT_LENGTH);
        }

        return slots;
    }

    private List<Appointment> sorted(List<Appointment> appointments) {

        return appointments.stream()
                .sorted(Comparator
                        .comparing(Appointment::getDate)
                        .thenComparing(Appointment::getStartTime))
                .collect(Collectors.toList());
    }

    private void checkSlot(Doctor doctor, String patientId, LocalDate date,
            LocalTime startTime, String ignoreId) throws HospitalException {
        String doctorId = doctor.getId();
        if (isInPast(date, startTime)) {
            throw new ValidationException(
                    "Cannot book an appointment in the past.");
        }

        if (!doctorService.canAttend(doctorId, date.getDayOfWeek(),
                startTime, Appointment.SLOT_LENGTH)) {

            throw new ValidationException(
                    "The doctor does not work at that day and time.");
        }

        if (!isOnSlotBoundary(doctor.getWorkSchedule(), startTime)) {
            throw new ValidationException(
                    "Appointments must start on a "
                    + Appointment.SLOT_LENGTH.toMinutes()
                    + "-minute slot, counted from "
                    + doctor.getWorkSchedule().getStartTime() + ".");
        }

        for (Appointment existing : appointmentRepository.findAll()) {

            if (!existing.occupiesSlot()
                    || !existing.overlaps(date, startTime)
                    || existing.getId().equals(ignoreId)) {
                continue;
            }

            if (existing.getDoctorId().equals(doctorId)) {
                throw new ValidationException(
                        "The doctor already has an appointment at that time.");
            }

            if (existing.getPatientId().equals(patientId)) {
                throw new ValidationException(
                        "The patient already has an appointment at that time.");
            }
        }
    }

    public void reschedule(User actor, String appointmentId,
            LocalDate date, LocalTime startTime) throws HospitalException {
        authService.requireRole(actor, Role.ADMIN, Role.RECEPTIONIST);
        if (date == null || startTime == null) {
            throw new ValidationException("Date and time are required.");
        }
        Appointment appointment = loadAppointment(appointmentId);
        Doctor doctor = doctorService.findDoctorById(appointment.getDoctorId());
        if (!doctor.isActive()) {
            throw new ValidationException("Doctor is inactive.");
        }
        checkSlot(doctor, appointment.getPatientId(), date, startTime, appointmentId);
        appointment.reschedule(date, startTime);
        appointmentRepository.update(appointment);
    }
}
