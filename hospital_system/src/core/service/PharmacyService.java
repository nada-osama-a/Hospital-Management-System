package service;

import exception.ValidationException;
import exception.FileStorageException;
import exception.HospitalException;
import model.Pharmacy.Medication;
import model.Pharmacy.Prescription;
import model.Pharmacy.PrescriptionStatus;
import model.Pharmacy.StockStatus;
import model.User.Role;
import model.User.User;
import repository.pharmacy.MedicationRepository;
import repository.pharmacy.PrescriptionRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class PharmacyService {

    private final MedicationRepository medicationRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final AuthService authService;

    public PharmacyService(MedicationRepository medicationRepository,
            PrescriptionRepository prescriptionRepository,
            AuthService authService) {
        if (medicationRepository == null || prescriptionRepository == null || authService == null) {
            throw new IllegalArgumentException("Pharmacy dependencies cannot be null.");
        }
        this.medicationRepository = medicationRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.authService = authService;
    }

    public void addMedication(Medication medication) throws FileStorageException {
        if (medication == null)
            throw new IllegalArgumentException("Medication cannot be null.");

        if (medicationRepository.findById(medication.getMedicationId()).isPresent())
            throw new IllegalArgumentException("Medication ID already exists.");

        medicationRepository.save(medication);
    }

    public void updateMedication(String id, BigDecimal price, int reorderLevel)
            throws FileStorageException {

        Medication medication = requireMedication(id);
        if (reorderLevel < 0) {
            throw new IllegalArgumentException("Invalid reorder level.");
        }
        medication.setPrice(price);
        medication.setReorderLevel(reorderLevel);
        medicationRepository.update(medication);
    }

    public void addStock(String id, int amount) throws FileStorageException {
        Medication medication = requireMedication(id);
        medication.addStock(amount);
        try {
            medicationRepository.update(medication);
        } catch (FileStorageException e) {
            medication.deduct(amount);
            throw e;
        }
    }

    public void addStock(User actor, String id, int amount) throws HospitalException {
        authService.requireRole(actor, Role.ADMIN, Role.PHARMACIST);
        addStock(id, amount);
    }

    public void removeMedication(String id) throws FileStorageException {
        requireMedication(id);
        medicationRepository.delete(id);
    }

    public List<Medication> getAllMedications() {
        return medicationRepository.findAll();
    }

    public Medication findMedicationById(String id) {
        return medicationRepository.findById(id).orElse(null);
    }

    public boolean checkStock(String id, int requestedQuantity) {
        if (requestedQuantity <= 0)
            throw new IllegalArgumentException("Requested quantity must be positive.");
        return requireMedication(id).getQuantity() >= requestedQuantity;
    }

    public List<Medication> getLowStockMedications() {
        return filterByStatus(StockStatus.LOW_STOCK);
    }

    public List<Medication> getOutOfStockMedications() {
        return filterByStatus(StockStatus.OUT_OF_STOCK);
    }

    public List<Prescription> getPendingPrescriptions() {
        List<Prescription> result = new ArrayList<>();
        for (Prescription prescription : prescriptionRepository.findAll()) {
            PrescriptionStatus status = prescription.getStatus();
            if (status == null
                    || status == PrescriptionStatus.PENDING
                    || status == PrescriptionStatus.PARTIALLY_DISPENSED) {
                result.add(prescription);
            }
        }
        return result;
    }

    public void dispense(User actor, String prescriptionId, int amount) throws HospitalException {
        authService.requireRole(actor, Role.ADMIN, Role.PHARMACIST);
        if (prescriptionId == null || prescriptionId.trim().isEmpty()) {
            throw new IllegalArgumentException("Prescription is required.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }

        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Prescription not found."));
        if (prescription.getStatus() == PrescriptionStatus.DISPENSED
                || prescription.getStatus() == PrescriptionStatus.REJECTED) {
            throw new IllegalStateException("This prescription can no longer be dispensed.");
        }
        if (amount > prescription.getRemainingQuantity()) {
            throw new IllegalArgumentException("Amount exceeds the remaining quantity.");
        }

        Medication medication = requireMedication(prescription.getMedicationId());
        if (medication.isExpired()) {
            throw new IllegalStateException("Medication is expired and cannot be dispensed.");
        }

        int dispensed = dispenseMedication(prescription.getMedicationId(), amount, false);
        if (dispensed != amount) {
            throw new IllegalStateException("Not enough stock to dispense that quantity.");
        }

        try {
            prescription.dispense(amount);
            prescriptionRepository.update(prescription);
        } catch (RuntimeException | FileStorageException e) {
            try {
                addStock(prescription.getMedicationId(), amount);
            } catch (Exception ignored) {
            }
            if (e instanceof FileStorageException) {
                throw (FileStorageException) e;
            }
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            throw new HospitalException("Could not record the dispense.", e);
        }
    }

    public int dispenseMedication(String id, int requestedQuantity, boolean allowPartial)
            throws FileStorageException {

        if (requestedQuantity <= 0)
            throw new IllegalArgumentException("Requested quantity must be positive.");

        Medication medication = requireMedication(id);

        if (medication.isExpired())
            return 0;

        int available = medication.getQuantity();
        if (available == 0)
            return 0;
        if (available < requestedQuantity && !allowPartial)
            return 0;

        int dispensed = Math.min(requestedQuantity, available);

        medication.deduct(dispensed);
        try {
            medicationRepository.update(medication);
        } catch (FileStorageException e) {
            medication.addStock(dispensed);
            throw e;
        }

        return dispensed;
    }

    private Medication requireMedication(String id) {
        return medicationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Medication not found."));
    }

    private List<Medication> filterByStatus(StockStatus status) {
        List<Medication> result = new ArrayList<>();
        for (Medication m : medicationRepository.findAll()) {
            if (m.getStockStatus() == status)
                result.add(m);
        }
        return result;
    }

    public void addMedication(User actor, Medication medication) throws HospitalException {
        authService.requireRole(actor, Role.ADMIN, Role.PHARMACIST);
        addMedication(medication);
    }

    public void reject(User actor, String prescriptionId) throws HospitalException {
        authService.requireRole(actor, Role.ADMIN, Role.PHARMACIST);
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new ValidationException("Prescription not found."));
        prescription.reject();
        prescriptionRepository.update(prescription);
    }
}
