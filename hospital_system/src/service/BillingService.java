package service;

import model.Invoice;
import model.InvoiceItem;
import model.Payment;

import patterns.pricing.DiscountStrategy;
import util.InvoiceNumberGenerator;
import patterns.composite.InvoiceComponent;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BillingService {
    private final Map<Integer, Invoice> invoices = new HashMap<>();
    private final List<Payment> payments = new ArrayList<>();

    private final InvoiceNumberGenerator invoiceNumberGenerator = new InvoiceNumberGenerator();
    private int nextPaymentId = 1;

    public Invoice createInvoice(String patientId) {

        if (patientId == null || patientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient ID is required.");
        }

        int invoiceId = invoiceNumberGenerator.generateNextNumber();
        
        Invoice invoice = new Invoice(invoiceId, patientId);

        invoices.put(invoice.getInvoiceId(), invoice);

        return invoice;
    }

    public void addItemToInvoice(
            int invoiceId,
            InvoiceComponent item) {

        Invoice invoice = findInvoiceById(invoiceId);

        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found.");
        }

        if (item == null) {
            throw new IllegalArgumentException(
                    "Invoice item cannot be null.");
        }

        invoice.addItem(item);
    }

    public void applyDiscount(
            int invoiceId,
            DiscountStrategy discountStrategy) {

        Invoice invoice = findInvoiceById(invoiceId);

        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found.");
        }

        if (discountStrategy == null) {
            throw new IllegalArgumentException(
                    "Discount strategy cannot be null.");
        }

        if (invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException(
                    "Cannot change discount after receiving payment.");
        }

        BigDecimal discount = discountStrategy.calculateDiscount(invoice.getSubtotal());

        if (discount == null || discount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Invalid discount.");
        }

        invoice.setDiscountStrategy(discountStrategy);
    }

    public Payment recordPayment(
            int invoiceId,
            BigDecimal amount,
            String paymentMethod) {

        Invoice invoice = findInvoiceById(invoiceId);

        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found.");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be positive.");
        }

        // Create the payment record
        Payment payment = new Payment(
                nextPaymentId,
                invoiceId,
                amount,
                paymentMethod);

        // Update the invoice balance and status
        invoice.recordPayment(amount);

        // Save the payment in payment history
        payments.add(payment);
        nextPaymentId++;

        return payment;
    }

    public Invoice findInvoiceById(int invoiceId) {
        return invoices.get(invoiceId);
    }

    public List<Invoice> getAllInvoices() {
        return new ArrayList<>(invoices.values());
    }

    public List<Payment> getAllPayments() {
        return new ArrayList<>(payments);
    }

    public List<Payment> getPaymentHistory(int invoiceId) {

        if (!invoices.containsKey(invoiceId)) {
            throw new IllegalArgumentException("Invoice not found.");
        }

        List<Payment> history = new ArrayList<>();

        for (Payment payment : payments) {

            if (payment.getInvoiceId() == invoiceId) {
                history.add(payment);
            }
        }

        return history;
    }

    public BigDecimal getTotalRevenue() {

        BigDecimal revenue = BigDecimal.ZERO;

        for (Payment payment : payments) {
            revenue = revenue.add(payment.getAmount());
        }

        return revenue;
    }

    public int getTotalInvoiceCount() {
        return invoices.size();
    }
}
