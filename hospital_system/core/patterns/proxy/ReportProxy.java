package patterns.proxy;

import java.math.BigDecimal;
import java.util.List;

import model.Billing.Payment;
import model.Pharmacy.Medication;
import model.user.Role;
import exception.FileStorageException;

public class ReportProxy implements ReportAccess {

    private final ReportAccess reportService;
    private final Role userRole;

    public ReportProxy(ReportAccess reportService, Role userRole) {

        if (reportService == null)
            throw new IllegalArgumentException(
                "Report service cannot be null.");

        if (userRole == null)
            throw new IllegalArgumentException(
                "User role cannot be null.");

        this.reportService = reportService;
        this.userRole = userRole;
    }


    private void requireFinancialAccess() {
        requireRole("You are not authorized to view financial reports.",
                Role.ADMIN, Role.ACCOUNTANT);
    }

    private void requirePharmacyAccess() {
        requireRole("You are not authorized to view pharmacy reports.",
                Role.ADMIN, Role.PHARMACIST);
    }

    private void requireRole(String message, Role... allowedRoles) {

        for (Role allowed : allowedRoles) {
            if (userRole == allowed) {
                return;
            }
        }

        throw new SecurityException(message);
    }

    // ---- pharmacy reports ----

    @Override
    public int getTotalMedicationTypes() {
        requirePharmacyAccess();
        return reportService.getTotalMedicationTypes();
    }

    @Override
    public int getTotalInventoryUnits() {
        requirePharmacyAccess();
        return reportService.getTotalInventoryUnits();
    }

    @Override
    public int getLowStockCount() {
        requirePharmacyAccess();
        return reportService.getLowStockCount();
    }

    @Override
    public int getOutOfStockCount() {
        requirePharmacyAccess();
        return reportService.getOutOfStockCount();
    }

    @Override
    public List<Medication> getLowStockReport() {
        requirePharmacyAccess();
        return reportService.getLowStockReport();
    }

    @Override
    public List<Medication> getOutOfStockReport() {
        requirePharmacyAccess();
        return reportService.getOutOfStockReport();
    }

    // ---- financial reports ----

    @Override
    public int getTotalInvoiceCount() throws FileStorageException {
        requireFinancialAccess();
        return reportService.getTotalInvoiceCount();
    }

    @Override
    public BigDecimal getTotalRevenue() throws FileStorageException {
        requireFinancialAccess();
        return reportService.getTotalRevenue();
    }

    @Override
    public int getPaidInvoiceCount() throws FileStorageException {
        requireFinancialAccess();
        return reportService.getPaidInvoiceCount();
    }

    @Override
    public int getPartiallyPaidInvoiceCount() throws FileStorageException {
        requireFinancialAccess();
        return reportService.getPartiallyPaidInvoiceCount();
    }

    @Override
    public int getUnpaidInvoiceCount() throws FileStorageException {
        requireFinancialAccess();
        return reportService.getUnpaidInvoiceCount();
    }

    @Override
    public List<Payment> getPaymentReport() throws FileStorageException {
        requireFinancialAccess();
        return reportService.getPaymentReport();
    }

    @Override
    public List<Payment> getRecentPayments(int limit) throws FileStorageException {
        requireFinancialAccess();
        return reportService.getRecentPayments(limit);
    }
}