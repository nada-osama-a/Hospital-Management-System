package service;

import model.Medication;
import model.StockStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PharmacyService { // final because pharmacyService should keep using the same instance of
                               // medications and not create a new one every time we call it
    private final Map<String, Medication> medications = new HashMap<>();

    public void addMedication(Medication medication) {

        if (medication == null) {
            throw new IllegalArgumentException("Medication cannot be null.");
        }

        String id = medication.getMedicationId();

        if (medications.containsKey(id)) {
            throw new IllegalArgumentException("Medication ID already exists.");
        }

        medications.put(id, medication);
    }

    public void updateMedication(
            String id,
            BigDecimal price,
            int reorderLevel) {

        Medication medication = findMedicationById(id);

        if (medication == null) {
            throw new IllegalArgumentException("Medication not found.");
        }

        medication.setPrice(price);
        medication.setReorderLevel(reorderLevel);
    }

    public void removeMedication(String id) {
        if (!medications.containsKey(id)) {
            throw new IllegalArgumentException("Medication not found.");
        }

        medications.remove(id);
    }

    public List<Medication> getAllMedications() {
        return new ArrayList<>(medications.values());
    }

    public Medication findMedicationById(String id) {
        return medications.get(id);
    }

    public boolean checkStock(String id, int requestedQuantity) {

        if (requestedQuantity <= 0) {
            throw new IllegalArgumentException(
                    "Requested quantity must be positive.");
        }

        Medication medication = findMedicationById(id);

        if (medication == null) {
            throw new IllegalArgumentException("Medication not found.");
        }

        return medication.getQuantity() >= requestedQuantity;
    }

    public int dispenseMedication(
            String id,
            int requestedQuantity,
            boolean allowPartial) {

        if (requestedQuantity <= 0) {
            throw new IllegalArgumentException(
                    "Requested quantity must be positive.");
        }

        Medication medication = findMedicationById(id);

        if (medication == null) {
            throw new IllegalArgumentException("Medication not found.");
        }

        if (medication.isExpired()) {
            return 0; // expired stock cannot be dispensed
        }

        int availableQuantity = medication.getQuantity();

        // No stock available
        if (availableQuantity == 0) {
            return 0;
        }

        // Not enough stock and partial dispensing is not allowed
        if (availableQuantity < requestedQuantity && !allowPartial) {
            return 0;
        }

        // Calculate the actual quantity to dispense
        int dispensedQuantity = Math.min(
                requestedQuantity,
                availableQuantity);

        // Deduct the dispensed quantity from inventory
        medication.deduct(dispensedQuantity);

        return dispensedQuantity;
    }

    public List<Medication> getLowStockMedications() {

        List<Medication> lowStock = new ArrayList<>();

        for (Medication medication : medications.values()) {

            if (medication.getStockStatus() == StockStatus.LOW_STOCK) {
                lowStock.add(medication);
            }
        }

        return lowStock;
    }

    public List<Medication> getOutOfStockMedications() {

        List<Medication> outOfStock = new ArrayList<>();

        for (Medication medication : medications.values()) {

            if (medication.getStockStatus() == StockStatus.OUT_OF_STOCK) {
                outOfStock.add(medication);
            }
        }

        return outOfStock;
    }

}
