package repository;

import model.QueueEntry;
import exception.FileStorageException;

public class QueueEntryRepository extends FileRepository<QueueEntry, String> {

    public QueueEntryRepository(String filePath)
            throws FileStorageException {

        super(filePath, QueueEntry::getId);
    }
}
