package repository;

import exception.FileStorageException;
import model.Invoice;

public class InvoiceRepository
        extends FileRepository<Invoice, Integer> {

    public InvoiceRepository(String filePath)
            throws FileStorageException {

        super(filePath, Invoice::getInvoiceId);
    }
}
