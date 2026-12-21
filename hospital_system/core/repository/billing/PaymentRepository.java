package repository.billing;

import exception.FileStorageException;
import model.Billing.Payment;
import repository.core.FileRepository;

public class PaymentRepository
        extends FileRepository<Payment, Integer> {

    public PaymentRepository(String filePath)
            throws FileStorageException {

        super(filePath, Payment::getPaymentId);
    }
}
