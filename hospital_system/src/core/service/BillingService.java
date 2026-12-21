
package service;

import model.Billing.Invoice;
import model.Billing.InvoiceStatus;
import model.Billing.Payment;
import patterns.pricing.DiscountStrategy;
import patterns.composite.InvoiceComponent;
import repository.billing.InvoiceRepository;
import repository.billing.PaymentRepository;
import util.InvoiceNumberGenerator;
import exception.FileStorageException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    private final InvoiceNumberGenerator invoiceNumberGenerator;

    private int nextPaymentId;

    public BillingService(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository)
            throws FileStorageException {

        if (invoiceRepository == null || paymentRepository == null) {
            throw new IllegalArgumentException(
                    "Repositories cannot be null.");
        }

        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;

        int maxInvoiceId = 0;

        for (Invoice invoice : invoiceRepository.findAll()) {
            if (invoice.getInvoiceId() > maxInvoiceId) {
                maxInvoiceId = invoice.getInvoiceId();
            }
        }

        this.invoiceNumberGenerator = new InvoiceNumberGenerator(maxInvoiceId + 1);

        int maxPaymentId = 0;

        for (Payment payment : paymentRepository.findAll()) {
            if (payment.getPaymentId() > maxPaymentId) {
                maxPaymentId = payment.getPaymentId();
            }
        }

        this.nextPaymentId = maxPaymentId + 1;
    }

    public Invoice createInvoice(String patientId)
            throws FileStorageException {

        if (patientId == null || patientId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Patient ID is required.");
        }

        int invoiceId = invoiceNumberGenerator.generateNextNumber();

        Invoice invoice = new Invoice(invoiceId, patientId);

        invoiceRepository.save(invoice);

        return invoice;
    }

    public void addItemToInvoice(
            int invoiceId,
            InvoiceComponent item)
            throws FileStorageException {

        Invoice invoice = findInvoiceById(invoiceId);

        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found.");
        }

        if (item == null) {
            throw new IllegalArgumentException(
                    "Invoice item cannot be null.");
        }

        invoice.addItem(item);

        invoiceRepository.update(invoice);
    }

    public void applyDiscount(
            int invoiceId,
            DiscountStrategy discountStrategy)
            throws FileStorageException {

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

        invoice.setDiscountStrategy(discountStrategy);

        invoiceRepository.update(invoice);
    }

    public Payment recordPayment(int invoiceId, BigDecimal amount, String method)
            throws FileStorageException {

        String error = validatePayment(invoiceId, amount);
        if (error != null)
            throw new IllegalArgumentException(error);

        Invoice invoice = findInvoiceById(invoiceId);
        Payment payment = new Payment(nextPaymentId, invoiceId, amount, method);

        invoice.recordPayment(amount);
        try {
            paymentRepository.save(payment);
        } catch (FileStorageException e) {
            invoice.undoPayment(amount);
            throw e;
        }

        try {
            invoiceRepository.update(invoice);
        } catch (FileStorageException e) {
            try {
                paymentRepository.delete(payment.getPaymentId());
            } catch (FileStorageException ignored) {
            }
            invoice.undoPayment(amount);
            throw e;
        }

        nextPaymentId++;
        return payment;
    }

    public String validatePayment(int invoiceId, BigDecimal amount) throws FileStorageException {
        Invoice inv = findInvoiceById(invoiceId);
        if (inv == null)
            return "Invoice not found.";
        if (amount == null || amount.signum() <= 0)
            return "Payment must be positive.";
        if (inv.getStatus() == InvoiceStatus.PAID)
            return "Invoice is already paid.";
        if (amount.compareTo(inv.getRemainingBalance()) > 0)
            return "Payment exceeds the remaining balance.";
        return null;
    }

    public Invoice findInvoiceById(int invoiceId) throws FileStorageException {
        return invoiceRepository.findById(invoiceId).orElse(null);
    }

    public List<Invoice> getAllInvoices()
            throws FileStorageException {

        return invoiceRepository.findAll();
    }

    public List<Payment> getAllPayments()
            throws FileStorageException {

        return paymentRepository.findAll();
    }

    public List<Payment> getPaymentHistory(int invoiceId)
            throws FileStorageException {

        if (findInvoiceById(invoiceId) == null) {
            throw new IllegalArgumentException("Invoice not found.");
        }

        List<Payment> history = new ArrayList<>();

        for (Payment payment : paymentRepository.findAll()) {

            if (payment.getInvoiceId() == invoiceId) {
                history.add(payment);
            }
        }

        return history;
    }

    public BigDecimal getTotalRevenue()
            throws FileStorageException {

        BigDecimal revenue = BigDecimal.ZERO;

        for (Payment payment : paymentRepository.findAll()) {
            revenue = revenue.add(payment.getAmount());
        }

        return revenue;
    }

    public int getTotalInvoiceCount()
            throws FileStorageException {

        return invoiceRepository.findAll().size();
    }

    public Invoice createInvoice(String patientId, java.util.List<InvoiceComponent> items)
            throws FileStorageException {
        Invoice invoice = new Invoice(invoiceNumberGenerator.generateNextNumber(), patientId);
        for (InvoiceComponent item : items) {
            invoice.addItem(item);
        }
        invoiceRepository.save(invoice);
        return invoice;
    }
}
