package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

import repository.Identifiable;

public class Appointment implements Serializable, Identifiable<String> {

    private static final long serialVersionUID = 1L;

    private String id;
    private String patientId;
    private String doctorId;
    private LocalDateTime appointmentDateTime;
    private AppointmentStatus status;
    private String reason;
    private double consultationFee;

    public Appointment(String id, String patientId, String doctorId,
                       LocalDateTime appointmentDateTime, String reason,
                       double consultationFee) {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Appointment ID cannot be empty.");
        }

        if (patientId == null || patientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient ID is required.");
        }

        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID is required.");
        }

        if (appointmentDateTime == null) {
            throw new IllegalArgumentException("Appointment date/time is required.");
        }

        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("Reason cannot be empty.");
        }

        if (Double.isNaN(consultationFee) || Double.isInfinite(consultationFee)
                || consultationFee < 0) {
            throw new IllegalArgumentException("Consultation fee must be valid.");
        }

        this.id = id.trim();
        this.patientId = patientId.trim();
        this.doctorId = doctorId.trim();
        this.appointmentDateTime = appointmentDateTime;
        this.status = AppointmentStatus.SCHEDULED;
        this.reason = reason.trim();
        this.consultationFee = consultationFee;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public LocalDateTime getAppointmentDateTime() {
        return appointmentDateTime;
    }

    public void setAppointmentDateTime(LocalDateTime appointmentDateTime) {
        this.appointmentDateTime = appointmentDateTime;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(double consultationFee) {
        this.consultationFee = consultationFee;
    }

    public boolean isScheduled() {
        return status == AppointmentStatus.SCHEDULED;
    }

    public boolean isCompleted() {
        return status == AppointmentStatus.COMPLETED;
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
                + ", doctorId=" + doctorId + ", status=" + status + "]";
    }
}
