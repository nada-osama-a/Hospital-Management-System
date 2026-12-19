package patterns.proxy;

import java.math.BigDecimal;
import java.util.List;

import model.Medication;
import model.Payment;

public interface ReportAccess {

    // Pharmacy reports
    int getTotalMedicationTypes();

    int getTotalInventoryUnits();

    int getLowStockCount();

    int getOutOfStockCount();

    List<Medication> getLowStockReport();

    List<Medication> getOutOfStockReport();

    // Financial reports
    int getTotalInvoiceCount();

    BigDecimal getTotalRevenue();

    int getPaidInvoiceCount();

    int getPartiallyPaidInvoiceCount();

    int getUnpaidInvoiceCount();

    List<Payment> getPaymentReport();

    List<Payment> getRecentPayments(int limit);
}