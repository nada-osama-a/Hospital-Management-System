package repository.staff;

import exception.FileStorageException;
import model.Staff.Doctor;
import repository.core.FileRepository;

public class DoctorRepository extends FileRepository<Doctor, String> {

    public DoctorRepository(String filePath)
            throws FileStorageException {

        super(filePath, Doctor::getId);
    }
}