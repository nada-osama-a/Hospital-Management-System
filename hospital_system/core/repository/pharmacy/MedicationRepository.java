package repository.pharmacy;

import exception.FileStorageException;
import model.Pharmacy.Medication;
import repository.core.FileRepository;

public class MedicationRepository
        extends FileRepository<Medication, String> {

    public MedicationRepository(String filePath)
            throws FileStorageException {

        super(filePath, Medication::getMedicationId);
    }
}
