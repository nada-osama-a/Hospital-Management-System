package model.Billing;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import patterns.composite.InvoiceComponent;
import patterns.pricing.DiscountStrategy;
import patterns.pricing.NoDiscount;

import java.io.Serializable;

public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;

    private int invoiceId;
    private String patientId;

    private List<InvoiceComponent> items;

    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal total;
    private BigDecimal paidAmount;

    private InvoiceStatus status;

    private DiscountStrategy discountStrategy = new NoDiscount();

    public Invoice(int invoiceId, String patientId) {

        if (invoiceId <= 0)
            throw new IllegalArgumentException("Invalid invoice ID.");

        if (patientId == null || patientId.trim().isEmpty())
            throw new IllegalArgumentException("Invalid patient ID.");

        this.invoiceId = invoiceId;
        this.patientId = patientId;

        this.items = new ArrayList<>();

        this.subtotal = BigDecimal.ZERO;
        this.discount = BigDecimal.ZERO;
        this.total = BigDecimal.ZERO;
        this.paidAmount = BigDecimal.ZERO;

        this.status = InvoiceStatus.UNPAID;
    }

    // Accepts an individual item or a group
    public void addItem(InvoiceComponent item) {

        if (item == null)
            throw new IllegalArgumentException("Item cannot be null.");

        if (paidAmount.compareTo(BigDecimal.ZERO) > 0)
            throw new IllegalStateException(
                "Cannot modify invoice after receiving payment.");

        items.add(item);

        try {
            calculateTotals(discountStrategy);
        } catch (RuntimeException e) {
            // Undo the add so the invoice never keeps an item
            // that its totals do not include
            items.remove(items.size() - 1);
            throw e;
        }
    }

    // Computes everything first and changes the invoice only at the end,
    // so a failure part-way leaves the old values untouched
    private void calculateTotals(DiscountStrategy strategy) {

        BigDecimal newSubtotal = BigDecimal.ZERO;

        for (InvoiceComponent item : items) {
            newSubtotal = newSubtotal.add(item.getTotal());
        }

        BigDecimal newDiscount = strategy.calculateDiscount(newSubtotal);

        if (newDiscount == null ||
                newDiscount.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Invalid discount.");

        // Discount cannot exceed subtotal
        newDiscount = newDiscount.min(newSubtotal);

        subtotal = newSubtotal;
        discount = newDiscount;
        total = newSubtotal.subtract(newDiscount);

        updateStatus();
    }

    public void setDiscountStrategy(DiscountStrategy strategy) {

        if (strategy == null)
            throw new IllegalArgumentException(
                "Discount strategy cannot be null.");

        if (paidAmount.compareTo(BigDecimal.ZERO) > 0)
            throw new IllegalStateException(
                "Cannot change discount after receiving payment.");

        calculateTotals(strategy);       // throws before anything changes
        this.discountStrategy = strategy; // only stored once it worked
    }

    public void recordPayment(BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Payment must be positive.");

        BigDecimal remaining = getRemainingBalance();

        if (amount.compareTo(remaining) > 0)
            throw new IllegalArgumentException(
                "Payment exceeds the remaining balance.");

        paidAmount = paidAmount.add(amount);

        updateStatus();
    }

    public void undoPayment(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment must be positive.");
        }
        paidAmount = paidAmount.subtract(amount);
        if (paidAmount.compareTo(BigDecimal.ZERO) < 0) {
            paidAmount = BigDecimal.ZERO;
        }
        updateStatus();
    }

    private void updateStatus() {

        if (paidAmount.compareTo(BigDecimal.ZERO) == 0) {
            status = InvoiceStatus.UNPAID;

        } else if (paidAmount.compareTo(total) < 0) {
            status = InvoiceStatus.PARTIALLY_PAID;

        } else {
            status = InvoiceStatus.PAID;
        }
    }

    public BigDecimal getRemainingBalance() {
        return total.subtract(paidAmount);
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public String getPatientId() {
        return patientId;
    }

    public List<InvoiceComponent> getItems() {
        return new ArrayList<>(items);
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public InvoiceStatus getStatus() {
        return status;
    }
}