package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import model.*;

import java.io.Serializable;

public class Medication implements Serializable { // stores information about a medication in the hospital's inventory

    private static final long serialVersionUID = 1L;

    private String medicationId;
    private String name;
    private BigDecimal price;
    private int quantity;
    private int reorderLevel;
    private LocalDate expiryDate;

    public Medication(String medicationId, String name,
            BigDecimal price, int quantity,
            int reorderLevel, LocalDate expiryDate) {

        if (medicationId == null || medicationId.trim().isEmpty() || name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Invalid medication details.");

        if (price == null || price.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Price cannot be negative.");

        if (quantity < 0 || reorderLevel < 0)
            throw new IllegalArgumentException("Quantity cannot be negative.");

        this.medicationId = medicationId;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.reorderLevel = reorderLevel;
        this.expiryDate = expiryDate;
    }

    public StockStatus getStockStatus() {
        if (quantity == 0) {
            return StockStatus.OUT_OF_STOCK;
        } else if (quantity <= reorderLevel) {
            return StockStatus.LOW_STOCK;
        } else {
            return StockStatus.IN_STOCK;
        }
    }

    public String getMedicationId() {
        return medicationId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Name cannot be empty.");
        this.name = name;
    }

    public void setPrice(BigDecimal price) {
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Invalid price.");
        this.price = price;
    }

    public void addStock(int amount) {
        if (amount <= 0)
            throw new IllegalArgumentException("Amount to add must be positive.");
        quantity += amount;
    }

    public void deduct(int amount) {
        if (amount <= 0)
            throw new IllegalArgumentException("Amount to deduct must be positive.");
        if (amount > quantity)
            throw new IllegalArgumentException("Not enough stock.");
        quantity -= amount;
    }

    public void setReorderLevel(int reorderLevel) {
        if (reorderLevel < 0)
            throw new IllegalArgumentException("Invalid reorder level.");
        this.reorderLevel = reorderLevel;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public boolean isExpired() {
        return expiryDate != null && expiryDate.isBefore(LocalDate.now());
    }

}
