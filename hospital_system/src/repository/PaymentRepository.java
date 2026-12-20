package repository;

import exception.FileStorageException;
import model.Payment;

public class PaymentRepository
        extends FileRepository<Payment, Integer> {

    public PaymentRepository(String filePath)
            throws FileStorageException {

        super(filePath, Payment::getPaymentId);
    }
}
