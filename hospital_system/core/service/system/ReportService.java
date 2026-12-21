package service.system;

import model.Billing.Invoice;
import model.Billing.InvoiceStatus;
import model.Billing.Payment;
import model.Pharmacy.Medication;
import patterns.proxy.ReportAccess;
import service.BillingService;
import service.PharmacyService;
import exception.FileStorageException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ReportService implements ReportAccess{
   private final PharmacyService pharmacyService;
    private final BillingService billingService;

    public ReportService(
            PharmacyService pharmacyService,
            BillingService billingService) {

        this.pharmacyService = pharmacyService;
        this.billingService = billingService;
    } 

    public int getTotalMedicationTypes() {
        return pharmacyService.getAllMedications().size();
    }

    public int getTotalInventoryUnits() {

        int total = 0;

        for (Medication medication :
                pharmacyService.getAllMedications()) {

            total += medication.getQuantity();
        }

        return total;
    }

    public int getLowStockCount() {
        return pharmacyService.getLowStockMedications().size();
    }

    public int getOutOfStockCount() {
        return pharmacyService.getOutOfStockMedications().size();
    }

    public List<Medication> getLowStockReport() {
        return pharmacyService.getLowStockMedications();
    }

    public List<Medication> getOutOfStockReport() {
        return pharmacyService.getOutOfStockMedications();
    }

    public int getTotalInvoiceCount() throws FileStorageException {
    return billingService.getTotalInvoiceCount();
}
    public BigDecimal getTotalRevenue() throws FileStorageException {
    return billingService.getTotalRevenue();
}

    public int getPaidInvoiceCount() throws FileStorageException {

        int count = 0;

        for (Invoice invoice : billingService.getAllInvoices()) {

            if (invoice.getStatus() == InvoiceStatus.PAID) {
                count++;
            }
        }

        return count;
    }

    public int getPartiallyPaidInvoiceCount() throws FileStorageException {

        int count = 0;

        for (Invoice invoice : billingService.getAllInvoices()) {

            if (invoice.getStatus() == InvoiceStatus.PARTIALLY_PAID) {
                count++;
            }
        }

        return count;
    }

    public int getUnpaidInvoiceCount() throws FileStorageException {

        int count = 0;

        for (Invoice invoice : billingService.getAllInvoices()) {

            if (invoice.getStatus() == InvoiceStatus.UNPAID) {
                count++;
            }
        }

        return count;
    }

    public List<Payment> getPaymentReport() throws FileStorageException {
        return billingService.getAllPayments();
    }

    public List<Payment> getRecentPayments(int limit) throws FileStorageException {

        if (limit < 0) {
            throw new IllegalArgumentException(
                    "Limit cannot be negative.");
        }

        List<Payment> recentPayments =
                new ArrayList<>(billingService.getAllPayments());

        // Sort payments from newest to oldest
        recentPayments.sort(
                Comparator.comparing(Payment::getDate).reversed()
        );

        // Keep only the requested number
        if (recentPayments.size() > limit) {
            return new ArrayList<>(
                    recentPayments.subList(0, limit)
            );
        }

        return recentPayments;
    }
}
