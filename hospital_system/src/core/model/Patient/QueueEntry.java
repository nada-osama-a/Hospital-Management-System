package model.Patient;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

import model.Common.PriorityLevel;
import repository.core.Identifiable;

public class QueueEntry implements Serializable, Identifiable<String> {

    private static final long serialVersionUID = 1L;

    private String id;
    private Patient patient;
    private String doctorId;
    private String appointmentId;
    private PatientQueueStatus status;
    private LocalDateTime joinedAt;
    private LocalDateTime calledAt;
    private LocalDateTime completedAt;
    private String notes;
    private PriorityLevel priority;
    private String tokenNumber;

    public QueueEntry(String id, Patient patient, String doctorId) {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Queue entry ID cannot be empty.");
        }

        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }

        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID cannot be empty.");
        }

        this.id = id.trim();
        this.patient = patient;
        this.doctorId = doctorId.trim();
        this.appointmentId = null;
        this.status = PatientQueueStatus.WAITING;
        this.joinedAt = LocalDateTime.now();
        this.notes = "";
        this.priority = PriorityLevel.NORMAL;
        this.tokenNumber = null;
    }

    public QueueEntry(String id, Patient patient, String doctorId,
            PriorityLevel priority, String tokenNumber) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Queue entry ID cannot be empty.");
        }
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }
        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID cannot be empty.");
        }
        this.id = id.trim();
        this.patient = patient;
        this.doctorId = doctorId.trim();
        this.appointmentId = null;
        this.priority = priority == null ? PriorityLevel.NORMAL : priority;
        this.tokenNumber = tokenNumber;
        this.status = PatientQueueStatus.WAITING;
        this.joinedAt = LocalDateTime.now();
        this.notes = "";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Patient getPatient() {
        return patient;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public PatientQueueStatus getStatus() {
        return status;
    }

    public void setStatus(PatientQueueStatus status) {
        this.status = status;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }

    public LocalDateTime getCalledAt() {
        return calledAt;
    }

    public void setCalledAt(LocalDateTime calledAt) {
        this.calledAt = calledAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public boolean isWaiting() {
        return status == PatientQueueStatus.WAITING;
    }

    public boolean isCompleted() {
        return status == PatientQueueStatus.COMPLETED
                || status == PatientQueueStatus.CANCELLED
                || status == PatientQueueStatus.NO_SHOW;
    }

    public PriorityLevel getPriority() {
        return priority;
    }

    public void setPriority(PriorityLevel priority) {
        this.priority = priority;
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public void setTokenNumber(String tokenNumber) {
        this.tokenNumber = tokenNumber;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        QueueEntry that = (QueueEntry) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "QueueEntry[id=" + id + ", patient=" + patient.getName()
                + ", doctorId=" + doctorId + ", status=" + status + "]";
    }
}
