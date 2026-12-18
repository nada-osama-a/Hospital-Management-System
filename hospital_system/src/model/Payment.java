package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment { // records eac payment made by the patient
    private int paymentId;
    private int invoiceId;
    private BigDecimal amount;
    private LocalDateTime date;
    private String paymentMethod;

    public Payment(int paymentId, int invoiceId,
                   BigDecimal amount, String paymentMethod) {

        if (paymentId <= 0 || invoiceId <= 0)
            throw new IllegalArgumentException("Invalid ID.");

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Payment must be positive.");

        if (paymentMethod == null || paymentMethod.trim().isEmpty())
            throw new IllegalArgumentException("Payment method is required.");

        this.paymentId = paymentId;
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.date = LocalDateTime.now();
    }

    public int getPaymentId() {
        return paymentId;
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.trim().isEmpty())
            throw new IllegalArgumentException("Invalid payment method.");
        this.paymentMethod = paymentMethod;
    }
}
