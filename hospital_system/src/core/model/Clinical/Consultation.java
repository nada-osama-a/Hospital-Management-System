package model.Clinical;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import model.Patient.VitalSigns;

import java.math.BigDecimal;

import model.Pharmacy.*;
import repository.core.Identifiable;

public class Consultation implements Serializable, Identifiable<String> {

    private static final long serialVersionUID = 1L;

    private String id;
    private String appointmentId;
    private String patientId;
    private String doctorId;

    private String diagnosis;
    private String notes;

    private BigDecimal consultationFee;

    private VitalSigns vitalSigns;

    private List<Prescription> prescriptions;

    private List<MedicalTestRequest> medicalTestRequests;

    private LocalDateTime createdAt;

    public Consultation(String id, String appointmentId, String patientId,
            String doctorId, String diagnosis, String notes,
            BigDecimal consultationFee) {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Consultation ID cannot be empty.");
        }

        if (appointmentId != null) {
            appointmentId = appointmentId.trim();
            if (appointmentId.isEmpty()) {
                throw new IllegalArgumentException("Appointment ID is required.");
            }
        }

        if (patientId == null || patientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient ID is required.");
        }

        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID is required.");
        }

        if (diagnosis == null || diagnosis.trim().isEmpty()) {
            throw new IllegalArgumentException("Diagnosis cannot be empty.");
        }

        if (notes == null) {
            notes = "";
        }

        if (consultationFee == null || consultationFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Consultation fee must be a valid positive amount.");
        }

        this.id = id.trim();
        this.appointmentId = appointmentId;
        this.patientId = patientId.trim();
        this.doctorId = doctorId.trim();
        this.diagnosis = diagnosis.trim();
        this.notes = notes.trim();
        this.consultationFee = consultationFee;
        this.prescriptions = new ArrayList<>();
        this.medicalTestRequests = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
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

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.consultationFee = consultationFee;
    }

    public List<Prescription> getPrescriptions() {
        return new ArrayList<>(prescriptions);
    }

    public void addPrescription(Prescription prescription) {
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription cannot be null.");
        }
        prescriptions.add(prescription);
    }

    public void removePrescription(String prescriptionId) {
        prescriptions.removeIf(p -> p.getId().equals(prescriptionId));
    }

    public VitalSigns getVitalSigns() {
        return vitalSigns;
    }

    public void setVitalSigns(VitalSigns vitalSigns) {
        this.vitalSigns = vitalSigns;
    }

    public List<MedicalTestRequest> getMedicalTestRequests() {
        return new ArrayList<>(medicalTestRequests);
    }

    public void addMedicalTestRequest(MedicalTestRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Test request cannot be null.");
        }
        medicalTestRequests.add(request);
    }

    public void removeMedicalTestRequest(String requestId) {
        medicalTestRequests.removeIf(r -> r.getId().equals(requestId));
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Consultation that = (Consultation) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Consultation[id=" + id + ", appointmentId=" + appointmentId
                + ", patientId=" + patientId + ", doctorId=" + doctorId + "]";
    }
}
