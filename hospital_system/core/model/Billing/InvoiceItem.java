package model.Billing;

import java.math.BigDecimal;
import patterns.composite.InvoiceComponent;

import java.io.Serializable;

public final class InvoiceItem implements InvoiceComponent, Serializable {

    private static final long serialVersionUID = 1L;

    private final String description;
    private final int quantity;
    private final BigDecimal unitPrice;

    public InvoiceItem(String description, int quantity,
                       BigDecimal unitPrice) {

        if (description == null || description.trim().isEmpty())
            throw new IllegalArgumentException(
                "Description cannot be null or empty.");

        if (quantity <= 0)
            throw new IllegalArgumentException(
                "Quantity must be positive.");

        if (unitPrice == null ||
            unitPrice.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Invalid unit price.");

        this.description = description;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    @Override
    public BigDecimal getTotal() {
        return getLineTotal();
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
}
