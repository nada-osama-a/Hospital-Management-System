package repository;

import model.Prescription;
import exception.FileStorageException;

public class PrescriptionRepository extends FileRepository<Prescription, String> {

    public PrescriptionRepository(String filePath)
            throws FileStorageException {

        super(filePath, Prescription::getId);
    }
}
