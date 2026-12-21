package service;

import exception.FileStorageException;
import model.Pharmacy.Medication;
import model.Pharmacy.StockStatus;
import repository.pharmacy.MedicationRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class PharmacyService {

    private final MedicationRepository medicationRepository;

    public PharmacyService(MedicationRepository medicationRepository) {
        if (medicationRepository == null)
            throw new IllegalArgumentException("Medication repository cannot be null.");
        this.medicationRepository = medicationRepository;
    }

    // ---------- inventory management ----------

    public void addMedication(Medication medication) throws FileStorageException {
        if (medication == null)
            throw new IllegalArgumentException("Medication cannot be null.");

        if (medicationRepository.findById(medication.getMedicationId()).isPresent())
            throw new IllegalArgumentException("Medication ID already exists.");

        medicationRepository.save(medication);
    }

    public void updateMedication(String id, BigDecimal price, int reorderLevel)
            throws FileStorageException {

        Medication medication = requireMedication(id); // a copy
        medication.setPrice(price);
        medication.setReorderLevel(reorderLevel);
        medicationRepository.update(medication); // without this, nothing is saved
    }

    // Needed by the "+ Add Stock" dialog
    public void addStock(String id, int amount) throws FileStorageException {
        Medication medication = requireMedication(id);
        medication.addStock(amount);
        medicationRepository.update(medication);
    }

    public void removeMedication(String id) throws FileStorageException {
        requireMedication(id);
        medicationRepository.delete(id);
    }

    // ---------- queries ----------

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

    // ---------- dispensing ----------

    public int dispenseMedication(String id, int requestedQuantity, boolean allowPartial)
            throws FileStorageException {

        if (requestedQuantity <= 0)
            throw new IllegalArgumentException("Requested quantity must be positive.");

        Medication medication = requireMedication(id); // a copy

        if (medication.isExpired())
            return 0;

        int available = medication.getQuantity();
        if (available == 0)
            return 0;
        if (available < requestedQuantity && !allowPartial)
            return 0;

        int dispensed = Math.min(requestedQuantity, available);

        medication.deduct(dispensed); // changes the copy only
        medicationRepository.update(medication); // if this fails, stock is unchanged

        return dispensed;
    }

    // ---------- helpers ----------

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
}