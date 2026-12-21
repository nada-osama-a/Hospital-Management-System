package repository.system;

import exception.FileStorageException;
import repository.core.Repository;

import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LoggingRepository<T, ID>
        implements Repository<T, ID> {

    private Repository<T, ID> repository;

    private static final Logger logger = Logger.getLogger(LoggingRepository.class.getName());

    public LoggingRepository(Repository<T, ID> repository) {

        if (repository == null) {
            throw new IllegalArgumentException(
                    "Repository cannot be null.");
        }

        this.repository = repository;
    }

    @Override
    public void save(T object) throws FileStorageException {

        try {

            repository.save(object);

            logger.info("Record saved successfully.");

        } catch (FileStorageException e) {

            logger.log(Level.SEVERE, "Failed to save record.", e);

            throw e;
        }
    }

    @Override
    public Optional<T> findById(ID id)
            throws FileStorageException {

        try {

            Optional<T> result = repository.findById(id);

            logger.info("Find by ID operation completed.");

            return result;

        } catch (FileStorageException e) {

            logger.log(Level.SEVERE, "Find by ID failed.", e);

            throw e;
        }
    }

    @Override
    public List<T> findAll() throws FileStorageException {

        try {

            List<T> result = repository.findAll();

            logger.info("Find all operation completed.");

            return result;

        } catch (FileStorageException e) {

            logger.log(Level.SEVERE, "Find all failed.", e);

            throw e;
        }
    }

    @Override
    public void update(T object) throws FileStorageException {

        try {

            repository.update(object);

            logger.info("Record updated successfully.");

        } catch (FileStorageException e) {

            logger.log(Level.SEVERE, "Failed to update record.", e);

            throw e;
        }
    }

    @Override
    public void delete(ID id) throws FileStorageException {

        try {

            repository.delete(id);

            logger.info("Record deleted successfully.");

        } catch (FileStorageException e) {

            logger.log(Level.SEVERE, "Failed to delete record.", e);

            throw e;
        }
    }
}