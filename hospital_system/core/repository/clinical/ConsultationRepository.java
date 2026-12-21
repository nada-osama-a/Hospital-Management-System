package repository.clinical;

import exception.FileStorageException;
import model.Clinical.Consultation;
import repository.core.FileRepository;

public class ConsultationRepository extends FileRepository<Consultation, String> {

    public ConsultationRepository(String filePath)
            throws FileStorageException {

        super(filePath, Consultation::getId);
    }
}
