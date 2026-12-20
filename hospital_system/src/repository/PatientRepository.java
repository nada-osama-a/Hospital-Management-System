package repository;

import model.Patient;
import exception.FileStorageException;

public class PatientRepository extends FileRepository<Patient, String> {

    public PatientRepository(String filePath)
            throws FileStorageException {

        super(filePath, Patient::getId);
    }
}
