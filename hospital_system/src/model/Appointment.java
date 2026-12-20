package model;

import exception.ValidationException;
import patterns.state.AppointmentStateFactory;
import repository.Identifiable;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

import java.math.BigDecimal;

public class Appointment implements Serializable, Identifiable<String> {

    private static final long serialVersionUID = 1L;

    // Every appointment has the same fixed length
    public static final Duration SLOT_LENGTH = Duration.ofMinutes(30);

    private String id;
    private String patientId;
    private String doctorId;
    private LocalDate date;
    private LocalTime startTime;
    private String reason;

    // Doctor's fee at the time of booking (later fee changes do not affect it)
    private BigDecimal consultationFee;

    // Only the enum is stored on disk. The State object is looked up from it.
    private AppointmentStatus status;

    public Appointment(String id, String patientId, String doctorId,
                       LocalDate date, LocalTime startTime,
                       String reason, BigDecimal consultationFee) {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Appointment ID cannot be empty.");
        }

        if (patientId == null || patientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient ID is required.");
        }

        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID is required.");
        }

        if (date == null || startTime == null) {
            throw new IllegalArgumentException(
                    "Appointment date and time are required.");
        }

        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("Reason cannot be empty.");
        }

        if (consultationFee == null
                || consultationFee.signum() < 0) {
            throw new IllegalArgumentException(
                    "Consultation fee must be a valid positive amount.");
        }

        this.id = id.trim();
        this.patientId = patientId.trim();
        this.doctorId = doctorId.trim();
        this.date = date;
        this.startTime = startTime;
        this.reason = reason.trim();
        this.consultationFee = consultationFee;
        this.status = AppointmentStatus.SCHEDULED;
    }

    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getAppointmentDateTime() {
        return LocalDateTime.of(date, startTime);
    }
    
    

    public LocalTime getEndTime() {
        return startTime.plus(SLOT_LENGTH);
    }

    public String getReason() {
        return reason;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }
    public AppointmentStatus getStatus() {
        return status;
    }

    // Cancelled and no-show appointments free their time slot
    public boolean occupiesSlot() {
        return status != AppointmentStatus.CANCELLED
                && status != AppointmentStatus.NO_SHOW;
    }

    // Still waiting to be finished (not completed, cancelled or no-show)
    public boolean isOpen() {
        return status == AppointmentStatus.SCHEDULED
                || status == AppointmentStatus.CHECKED_IN
                || status == AppointmentStatus.IN_PROGRESS;
    }

    // Do the two appointments share any time on the same day?
    public boolean overlaps(LocalDate otherDate, LocalTime otherStart) {

        if (!date.equals(otherDate)) {
            return false;
        }

        LocalTime otherEnd = otherStart.plus(SLOT_LENGTH);

        return startTime.isBefore(otherEnd)
                && otherStart.isBefore(getEndTime());
    }

    // ===== State transitions (the current state decides what is allowed) =====

    public void checkIn() throws ValidationException {
        status = AppointmentStateFactory.getState(status).checkIn();
    }

    public void start() throws ValidationException {
        status = AppointmentStateFactory.getState(status).start();
    }

    public void complete() throws ValidationException {
        status = AppointmentStateFactory.getState(status).complete();
    }

    public void cancel() throws ValidationException {
        status = AppointmentStateFactory.getState(status).cancel();
    }

    public void markNoShow() throws ValidationException {
        status = AppointmentStateFactory.getState(status).markNoShow();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Appointment that = (Appointment) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Appointment[id=" + id + ", patientId=" + patientId
                + ", doctorId=" + doctorId + ", date=" + date
                + ", time=" + startTime + ", status=" + status + "]";
    }
}
