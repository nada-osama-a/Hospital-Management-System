package repository;

import model.Consultation;
import exception.FileStorageException;

public class ConsultationRepository extends FileRepository<Consultation, String> {

    public ConsultationRepository(String filePath)
            throws FileStorageException {

        super(filePath, Consultation::getId);
    }
}
