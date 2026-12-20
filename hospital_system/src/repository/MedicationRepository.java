package repository;

import exception.FileStorageException;
import model.Medication;

public class MedicationRepository
        extends FileRepository<Medication, String> {

    public MedicationRepository(String filePath)
            throws FileStorageException {

        super(filePath, Medication::getMedicationId);
    }
}
