package repository;

import model.Appointment;
import exception.FileStorageException;

public class AppointmentRepository extends FileRepository<Appointment, String> {

    public AppointmentRepository(String filePath)
            throws FileStorageException {

        super(filePath, Appointment::getId);
    }
}
