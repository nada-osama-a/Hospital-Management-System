package patterns.proxy;

import java.math.BigDecimal;
import java.util.List;

import model.Billing.Payment;
import model.Pharmacy.Medication;
import exception.FileStorageException;

public interface ReportAccess {

    // Pharmacy reports
    int getTotalMedicationTypes();

    int getTotalInventoryUnits();

    int getLowStockCount();

    int getOutOfStockCount();

    List<Medication> getLowStockReport();

    List<Medication> getOutOfStockReport();

    // Financial reports
    int getTotalInvoiceCount() throws FileStorageException;

    BigDecimal getTotalRevenue() throws FileStorageException;

    int getPaidInvoiceCount() throws FileStorageException;

    int getPartiallyPaidInvoiceCount() throws FileStorageException;

    int getUnpaidInvoiceCount() throws FileStorageException;

    List<Payment> getPaymentReport() throws FileStorageException;

    List<Payment> getRecentPayments(int limit) throws FileStorageException;
}