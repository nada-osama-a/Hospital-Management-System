package repository.pharmacy;

import exception.FileStorageException;
import model.Pharmacy.Prescription;
import repository.core.FileRepository;

public class PrescriptionRepository extends FileRepository<Prescription, String> {

    public PrescriptionRepository(String filePath)
            throws FileStorageException {

        super(filePath, Prescription::getId);
    }
}
