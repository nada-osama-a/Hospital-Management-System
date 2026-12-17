package repository;

import model.Doctor;
import exception.FileStorageException;

public class DoctorRepository extends FileRepository<Doctor, String> {

    public DoctorRepository(String filePath)
            throws FileStorageException {

        super(filePath, Doctor::getId);
    }
}