package model.Pharmacy;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

import repository.core.Identifiable;

public class Prescription implements Serializable, Identifiable<String> {

    private static final long serialVersionUID = 1L;

    private String id;
    private String consultationId;
    private String medicationId;
    private String medicationName;

    private String dosage;
    private String instructions;

    private int quantity;
    private int dispensedQuantity;

    private PrescriptionStatus status;

    private LocalDateTime issuedAt;

    public Prescription(String id, String consultationId, String medicationId,
            String medicationName, String dosage, String instructions,
            int quantity) {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Prescription ID cannot be empty.");
        }

        if (consultationId == null || consultationId.trim().isEmpty()) {
            throw new IllegalArgumentException("Consultation ID is required.");
        }

        if (medicationId == null || medicationId.trim().isEmpty()) {
            throw new IllegalArgumentException("Medication ID is required.");
        }

        if (medicationName == null || medicationName.trim().isEmpty()) {
            throw new IllegalArgumentException("Medication name is required.");
        }

        if (dosage == null || dosage.trim().isEmpty()) {
            throw new IllegalArgumentException("Dosage is required.");
        }

        if (instructions == null || instructions.trim().isEmpty()) {
            throw new IllegalArgumentException("Instructions are required.");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }

        this.id = id.trim();
        this.consultationId = consultationId.trim();
        this.medicationId = medicationId.trim();
        this.medicationName = medicationName.trim();
        this.dosage = dosage.trim();
        this.instructions = instructions.trim();
        this.quantity = quantity;
        this.status = PrescriptionStatus.PENDING;
        this.dispensedQuantity = 0;
        this.issuedAt = LocalDateTime.now();
    }

    public int getRemainingQuantity() {
        return quantity - dispensedQuantity;
    }

    public void dispense(int amount) {
        if (amount <= 0 || amount > getRemainingQuantity()) {
            throw new IllegalArgumentException(
                    "Invalid dispensing quantity.");
        }

        dispensedQuantity += amount;

        if (dispensedQuantity == quantity) {
            status = PrescriptionStatus.DISPENSED;
        } else {
            status = PrescriptionStatus.PARTIALLY_DISPENSED;
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(String consultationId) {
        this.consultationId = consultationId;
    }

    public String getMedicationId() {
        return medicationId;
    }

    public void setMedicationId(String medicationId) {
        this.medicationId = medicationId;
    }

    public String getMedicationName() {
        return medicationName;
    }

    public void setMedicationName(String medicationName) {
        this.medicationName = medicationName;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getDispensedQuantity() {
        return dispensedQuantity;
    }

    public PrescriptionStatus getStatus() {
        return status;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Prescription that = (Prescription) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Prescription[id=" + id + ", medication=" + medicationName
                + ", dosage=" + dosage + ", quantity=" + quantity + "]";
    }

    public void reject() {
        if (status != PrescriptionStatus.PENDING) {
            throw new IllegalStateException("Only a pending prescription can be rejected.");
        }
        status = PrescriptionStatus.REJECTED;
    }
}
