package repository.billing;

import exception.FileStorageException;
import model.Billing.Invoice;
import repository.core.FileRepository;

public class InvoiceRepository
        extends FileRepository<Invoice, Integer> {

    public InvoiceRepository(String filePath)
            throws FileStorageException {

        super(filePath, Invoice::getInvoiceId);
    }
}
