package service.patient;

import exception.HospitalException;
import exception.ValidationException;

import model.Common.Gender;
import model.Common.PriorityLevel;
import model.Patient.Patient;
import model.Patient.PatientQueueStatus;
import model.Patient.QueueEntry;
import model.User.Role;
import model.User.User;
import repository.patient.PatientRepository;
import repository.patient.QueueEntryRepository;
import service.AuthService;
import service.DoctorService;
import patterns.observer.QueueObserver;
import patterns.strategy.PriorityThenArrivalStrategy;
import patterns.strategy.QueueOrderingStrategy;
import util.Validator;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class PatientQueueService {

    private final PatientRepository patientRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final DoctorService doctorService;
    private final AuthService authService;

    private final List<QueueEntry> queue = new ArrayList<>();
    private final List<QueueObserver> observers = new ArrayList<>();
    private int nextTokenNumber = 1;
    private final QueueOrderingStrategy orderingStrategy;

    public PatientQueueService(PatientRepository patientRepository,
                               QueueEntryRepository queueEntryRepository,
                               DoctorService doctorService,
                               AuthService authService) {

        this(patientRepository, queueEntryRepository, doctorService, authService,
                new PriorityThenArrivalStrategy());
    }

    public PatientQueueService(PatientRepository patientRepository,
                               QueueEntryRepository queueEntryRepository,
                               DoctorService doctorService,
                               AuthService authService,
                               QueueOrderingStrategy orderingStrategy) {

        this.patientRepository = patientRepository;
        this.queueEntryRepository = queueEntryRepository;
        this.doctorService = doctorService;
        this.authService = authService;
        this.orderingStrategy = orderingStrategy;

        loadQueueFromPersistence();
    }

    // ---- Observer pattern (Subject) ----

    public void registerObserver(QueueObserver observer) {
        if (observer == null) {
            throw new IllegalArgumentException("Observer cannot be null.");
        }
        observers.add(observer);
    }

    public void removeObserver(QueueObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers() {
        List<QueueEntry> snapshot = new ArrayList<>(queue);
        for (QueueObserver observer : observers) {
            observer.onQueueUpdated(snapshot);
        }
    }

    private String generateToken() {
        String token = "A-" + String.format("%03d", nextTokenNumber);
        nextTokenNumber++;
        return token;
    }

    private int parseTokenNumber(String token) {
        if (token == null || !token.startsWith("A-")) {
            return 0;
        }
        try {
            return Integer.parseInt(token.substring(2));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void recalculateNextTokenNumber() {
        int max = 0;
        for (QueueEntry entry : queue) {
            int num = parseTokenNumber(entry.getTokenNumber());
            if (num > max) {
                max = num;
            }
        }
        nextTokenNumber = max + 1;
    }

    // ---- Queue operations ----

    public void loadQueueFromPersistence() {
        try {
            queue.clear();
            queue.addAll(queueEntryRepository.findAll());
            recalculateNextTokenNumber();
        } catch (Exception e) {
            queue.clear();
            nextTokenNumber = 1;
        }
    }

    public synchronized QueueEntry addToQueue(User actor, String patientId, String doctorId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(patientId, "Patient ID");
        Validator.requireText(doctorId, "Doctor ID");

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient not found."));

        if (!patient.isActive()) {
            throw new ValidationException("Patient is not active.");
        }

        doctorService.findDoctorById(doctorId); // validates doctor exists

        if (hasWaitingEntryFor(patientId, doctorId)) {
            throw new ValidationException(
                    "Patient is already waiting in this doctor's queue.");
        }

        QueueEntry entry = new QueueEntry(
                UUID.randomUUID().toString(),
                patient,
                doctorId,
                PriorityLevel.NORMAL,
                generateToken()
        );

        queue.add(entry);

        try {
            queueEntryRepository.save(entry);
        } catch (Exception e) {
            queue.remove(entry);
            throw new HospitalException("Failed to save queue entry: " + e.getMessage(), e);
        }

        notifyObservers();
        return entry;
    }

    public synchronized QueueEntry addToQueue(User actor, String patientId, String doctorId,
                                  PriorityLevel priority)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(patientId, "Patient ID");
        Validator.requireText(doctorId, "Doctor ID");

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient not found."));

        if (!patient.isActive()) {
            throw new ValidationException("Patient is not active.");
        }

        doctorService.findDoctorById(doctorId);

        if (hasWaitingEntryFor(patientId, doctorId)) {
            throw new ValidationException(
                    "Patient is already waiting in this doctor's queue.");
        }

        PriorityLevel effectivePriority = priority == null
                ? PriorityLevel.NORMAL : priority;

        QueueEntry entry = new QueueEntry(
                UUID.randomUUID().toString(),
                patient,
                doctorId,
                effectivePriority,
                generateToken()
        );

        queue.add(entry);

        try {
            queueEntryRepository.save(entry);
        } catch (Exception e) {
            queue.remove(entry);
            throw new HospitalException("Failed to save queue entry: " + e.getMessage(), e);
        }

        notifyObservers();
        return entry;
    }

    // Register a new patient and add them to the queue in one step
    public synchronized QueueEntry registerAndQueue(User actor, String patientId, String name,
                                       String phone, Gender gender,
                                       String doctorId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(patientId, "Patient ID");
        Validator.requireText(name, "Name");
        Validator.requireText(phone, "Phone");
        Validator.requireText(doctorId, "Doctor ID");

        if (patientRepository.findById(patientId).isPresent()) {
            throw new ValidationException("Patient ID already exists.");
        }

        doctorService.findDoctorById(doctorId);

        if (hasWaitingEntryFor(patientId, doctorId)) {
            throw new ValidationException(
                    "Patient is already waiting in this doctor's queue.");
        }

        Patient patient = new Patient(patientId, name, null, gender, phone, null, null);
        patientRepository.save(patient);

        QueueEntry entry = new QueueEntry(
                UUID.randomUUID().toString(),
                patient,
                doctorId,
                PriorityLevel.NORMAL,
                generateToken()
        );

        queue.add(entry);

        try {
            queueEntryRepository.save(entry);
        } catch (Exception e) {
            queue.remove(entry);
            try {
                patientRepository.delete(patientId);
            } catch (Exception ignored) {
            }
            throw new HospitalException("Failed to save queue entry: " + e.getMessage(), e);
        }

        notifyObservers();
        return entry;
    }

    public synchronized QueueEntry registerAndQueue(User actor, String patientId, String name,
                                       String phone, Gender gender,
                                       String doctorId, PriorityLevel priority)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(patientId, "Patient ID");
        Validator.requireText(name, "Name");
        Validator.requireText(phone, "Phone");
        Validator.requireText(doctorId, "Doctor ID");

        if (patientRepository.findById(patientId).isPresent()) {
            throw new ValidationException("Patient ID already exists.");
        }

        doctorService.findDoctorById(doctorId);

        if (hasWaitingEntryFor(patientId, doctorId)) {
            throw new ValidationException(
                    "Patient is already waiting in this doctor's queue.");
        }

        PriorityLevel effectivePriority = priority == null
                ? PriorityLevel.NORMAL : priority;

        Patient patient = new Patient(patientId, name, null, gender, phone, null, null);
        patientRepository.save(patient);

        QueueEntry entry = new QueueEntry(
                UUID.randomUUID().toString(),
                patient,
                doctorId,
                effectivePriority,
                generateToken()
        );

        queue.add(entry);

        try {
            queueEntryRepository.save(entry);
        } catch (Exception e) {
            queue.remove(entry);
            try {
                patientRepository.delete(patientId);
            } catch (Exception ignored) {
            }
            throw new HospitalException("Failed to save queue entry: " + e.getMessage(), e);
        }

        notifyObservers();
        return entry;
    }

    public synchronized QueueEntry callNext(User actor, String doctorId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(doctorId, "Doctor ID");

        doctorService.findDoctorById(doctorId);

        QueueEntry next = queue.stream()
                .filter(entry -> doctorId.equals(entry.getDoctorId()))
                .filter(QueueEntry::isWaiting)
                .sorted(orderingStrategy)
                .findFirst()
                .orElseThrow(() -> new ValidationException(
                        "No waiting patients in this doctor's queue."));

        next.setStatus(PatientQueueStatus.IN_CONSULTATION);
        next.setCalledAt(java.time.LocalDateTime.now());

        try {
            queueEntryRepository.update(next);
        } catch (Exception e) {
            next.setStatus(PatientQueueStatus.WAITING);
            next.setCalledAt(null);
            throw new HospitalException("Failed to call next patient: " + e.getMessage(), e);
        }

        notifyObservers();
        return next;
    }

    public synchronized void completeEntry(User actor, String entryId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(entryId, "Entry ID");

        QueueEntry entry = findEntryById(entryId);

        if (entry.isCompleted()) {
            throw new ValidationException("Queue entry is already completed.");
        }

        PatientQueueStatus previousStatus = entry.getStatus();
        java.time.LocalDateTime previousCompletedAt = entry.getCompletedAt();
        entry.setStatus(PatientQueueStatus.COMPLETED);
        entry.setCompletedAt(java.time.LocalDateTime.now());

        try {
            queueEntryRepository.update(entry);
        } catch (Exception e) {
            entry.setStatus(previousStatus);
            entry.setCompletedAt(previousCompletedAt);
            throw new HospitalException("Failed to complete entry: " + e.getMessage(), e);
        }

        notifyObservers();
    }

    public synchronized void cancelEntry(User actor, String entryId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(entryId, "Entry ID");

        QueueEntry entry = findEntryById(entryId);

        if (entry.isCompleted()) {
            throw new ValidationException("Queue entry is already completed.");
        }

        PatientQueueStatus previousStatus = entry.getStatus();
        java.time.LocalDateTime previousCompletedAt = entry.getCompletedAt();
        entry.setStatus(PatientQueueStatus.CANCELLED);
        entry.setCompletedAt(java.time.LocalDateTime.now());

        try {
            queueEntryRepository.update(entry);
        } catch (Exception e) {
            entry.setStatus(previousStatus);
            entry.setCompletedAt(previousCompletedAt);
            throw new HospitalException("Failed to cancel entry: " + e.getMessage(), e);
        }

        notifyObservers();
    }

    public synchronized void markNoShow(User actor, String entryId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN, Role.DOCTOR, Role.RECEPTIONIST);

        Validator.requireText(entryId, "Entry ID");

        QueueEntry entry = findEntryById(entryId);

        if (entry.isCompleted()) {
            throw new ValidationException("Queue entry is already completed.");
        }

        PatientQueueStatus previousStatus = entry.getStatus();
        java.time.LocalDateTime previousCompletedAt = entry.getCompletedAt();
        entry.setStatus(PatientQueueStatus.NO_SHOW);
        entry.setCompletedAt(java.time.LocalDateTime.now());

        try {
            queueEntryRepository.update(entry);
        } catch (Exception e) {
            entry.setStatus(previousStatus);
            entry.setCompletedAt(previousCompletedAt);
            throw new HospitalException("Failed to mark no-show: " + e.getMessage(), e);
        }

        notifyObservers();
    }

    public List<QueueEntry> getQueue(String doctorId) throws HospitalException {

        if (doctorId == null) {
            return new ArrayList<>(queue);
        }

        return queue.stream()
                .filter(entry -> doctorId.equals(entry.getDoctorId()))
                .collect(Collectors.toList());
    }

    public List<QueueEntry> getWaitingQueue(String doctorId) throws HospitalException {

        return queue.stream()
                .filter(entry -> doctorId == null
                        || doctorId.equals(entry.getDoctorId()))
                .filter(QueueEntry::isWaiting)
                .collect(Collectors.toList());
    }

    public int getWaitingCount(String doctorId) throws HospitalException {

        return getWaitingQueue(doctorId).size();
    }

    public int getWaitingCount() throws HospitalException {

        return (int) queue.stream()
                .filter(QueueEntry::isWaiting)
                .count();
    }

    public int getInConsultationCount() throws HospitalException {

        return (int) queue.stream()
                .filter(entry -> entry.getStatus() == PatientQueueStatus.IN_CONSULTATION)
                .count();
    }

    public int getCompletedTodayCount() throws HospitalException {

        LocalDateTime today = LocalDateTime.now();
        return (int) queue.stream()
                .filter(entry -> entry.getStatus() == PatientQueueStatus.COMPLETED)
                .filter(entry -> entry.getCompletedAt() != null
                        && entry.getCompletedAt().toLocalDate().equals(today.toLocalDate()))
                .count();
    }

    public double getAverageWaitMinutes() throws HospitalException {

        List<Long> waits = queue.stream()
                .filter(entry -> entry.getJoinedAt() != null && entry.getCalledAt() != null)
                .mapToLong(entry -> Duration.between(entry.getJoinedAt(), entry.getCalledAt()).toMinutes())
                .boxed()
                .collect(Collectors.toList());

        if (waits.isEmpty()) {
            return 0;
        }

        return waits.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    public List<QueueEntry> getWaitingEntriesForDoctor(String doctorId) throws HospitalException {

        return queue.stream()
                .filter(entry -> doctorId.equals(entry.getDoctorId()))
                .filter(QueueEntry::isWaiting)
                .sorted(orderingStrategy)
                .collect(Collectors.toList());
    }

    public synchronized void linkAppointment(String entryId, String appointmentId)
            throws HospitalException {

        QueueEntry entry = findEntryById(entryId);
        String previous = entry.getAppointmentId();
        entry.setAppointmentId(appointmentId);
        try {
            queueEntryRepository.update(entry);
        } catch (Exception e) {
            entry.setAppointmentId(previous);
            throw new HospitalException(
                    "Failed to link appointment: " + e.getMessage(), e);
        }
    }

    public QueueEntry findEntryById(String entryId) throws HospitalException {

        Validator.requireText(entryId, "Entry ID");

        return queue.stream()
                .filter(entry -> entryId.equals(entry.getId()))
                .findFirst()
                .orElseThrow(() -> new ValidationException("Queue entry not found."));
    }

    public Patient findPatientById(String patientId) throws HospitalException {

        Validator.requireText(patientId, "Patient ID");

        return patientRepository.findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient not found."));
    }

    public List<Patient> getAllPatients() throws HospitalException {

        return patientRepository.findAll();
    }

    private boolean hasWaitingEntryFor(String patientId, String doctorId) {

        return queue.stream()
                .anyMatch(entry ->
                        patientId.equals(entry.getPatient().getId())
                                && doctorId.equals(entry.getDoctorId())
                                && entry.isWaiting());
    }
}
