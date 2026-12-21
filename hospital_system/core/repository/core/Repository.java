package repository.core;

import exception.FileStorageException;
import java.util.List;
import java.util.Optional;

public interface Repository<T, ID> {

    void save(T object) throws FileStorageException;

    Optional<T> findById(ID id) throws FileStorageException;

    List<T> findAll() throws FileStorageException;

    void update(T object) throws FileStorageException;

    void delete(ID id) throws FileStorageException;
}