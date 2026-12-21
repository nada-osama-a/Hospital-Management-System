package repository.patient;

import exception.FileStorageException;
import model.Patient.Patient;
import repository.core.FileRepository;

public class PatientRepository extends FileRepository<Patient, String> {

    public PatientRepository(String filePath)
            throws FileStorageException {

        super(filePath, patient -> patient.getId());
    }
}
