package model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import model.InvoiceStatus;

public class Invoice { // collects all charges and calculates the bill
    private int invoiceId;
    private String patientId;
    private List<InvoiceItem> items;

    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal total;
    private BigDecimal paidAmount;

    private InvoiceStatus status;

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

    public void addItem(InvoiceItem item) {
        if (item == null)
            throw new IllegalArgumentException("Item cannot be null.");

        items.add(item);
        calculateTotals();
    }

    private void calculateTotals() { 
        subtotal = BigDecimal.ZERO;

        for (InvoiceItem item : items) {
            subtotal = subtotal.add(item.getLineTotal());
        }

        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }

        total = subtotal.subtract(discount);
        updateStatus();

    }

    public void setDiscount(BigDecimal discount) {

        if (discount == null ||
                discount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Invalid discount.");
        }

        this.discount = discount;
        calculateTotals();
    }

    public void recordPayment(BigDecimal amount) { // updates how much a patient has paid toward an invoice

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment must be positive.");
        }

        BigDecimal remaining = getRemainingBalance();

        if (amount.compareTo(remaining) > 0) { // a patient can't pay more than what they owe
            throw new IllegalArgumentException(
                "Payment exceeds the remaining balance."
            );
        }

        paidAmount = paidAmount.add(amount);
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

    public List<InvoiceItem> getItems() {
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
