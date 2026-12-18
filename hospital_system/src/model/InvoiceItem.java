package model;

import java.math.BigDecimal;

public class InvoiceItem { // represents one charge (medicine or service) on an invoice
    private String description;
    private int quantity;
    private BigDecimal unitPrice;

    public InvoiceItem(String description , int quantity , BigDecimal unitPrice) {

        if(description == null || description.trim().isEmpty())
            throw new IllegalArgumentException("Description cannot be null or empty.");

        if(quantity <= 0)
            throw new IllegalArgumentException("Quantity must be positive.");
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Invalid unit price.");

        this.description = description;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setDescription(String description) {
        if (description == null || description.trim().isEmpty())
            throw new IllegalArgumentException("Invalid description.");
        this.description = description;
    }

    public void setQuantity(int quantity) {
        if (quantity <= 0)
            throw new IllegalArgumentException("Quantity must be positive.");
        this.quantity = quantity;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Invalid price.");
        this.unitPrice = unitPrice;
    }



}