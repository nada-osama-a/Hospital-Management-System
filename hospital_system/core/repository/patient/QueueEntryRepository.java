package repository.patient;

import exception.FileStorageException;
import model.Patient.QueueEntry;
import repository.core.FileRepository;

public class QueueEntryRepository extends FileRepository<QueueEntry, String> {

    public QueueEntryRepository(String filePath)
            throws FileStorageException {

        super(filePath, QueueEntry::getId);
    }
}
