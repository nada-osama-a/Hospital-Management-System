package repository.core;

import exception.FileStorageException;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;

public class FileRepository<T, ID> implements Repository<T, ID> {

    private Path file;
    private Path backupFile;

    private Function<T, ID> idGetter;

    private Map<ID, T> records = new LinkedHashMap<>();

    public FileRepository(String filePath, Function<T, ID> idGetter)
            throws FileStorageException {

        this.file = Paths.get(filePath);
        this.backupFile = Paths.get(filePath + ".bak");
        this.idGetter = idGetter;

        loadFromDisk();
    }

    @SuppressWarnings("unchecked")
    private Map<ID, T> readFile(Path path)
            throws IOException, ClassNotFoundException {

        try (ObjectInputStream input = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(path)))) {

            Object data = input.readObject();

            if (!(data instanceof Map)) {
                throw new IOException("Invalid repository data.");
            }

            return (Map<ID, T>) data;
        }
    }

    private void loadFromDisk() throws FileStorageException {

        if (Files.exists(file)) {

            try {
                records.putAll(readFile(file));
                return;

            } catch (IOException | ClassNotFoundException |
                     ClassCastException e) {

            }
        }

        if (Files.exists(backupFile)) {

            try {
                records.clear();
                records.putAll(readFile(backupFile));

                Files.copy(
                        backupFile,
                        file,
                        StandardCopyOption.REPLACE_EXISTING
                );

                return;

            } catch (IOException | ClassNotFoundException |
                     ClassCastException e) {

                throw new FileStorageException(
                        "Both primary and backup files could not be loaded.",
                        e
                );
            }
        }

        if (Files.exists(file)) {
            throw new FileStorageException(
                    "Repository file is corrupted and no valid backup exists."
            );
        }
    }

    private void persist() throws FileStorageException {

        Path parent = file.toAbsolutePath().getParent();

        Path temp = null;

        try {

            Path directory = parent == null ? Paths.get(".") : parent;
            Files.createDirectories(directory);

            temp = Files.createTempFile(
                    directory,
                    file.getFileName().toString(),
                    ".tmp"
            );

            try (ObjectOutputStream output = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temp)))) {

                output.writeObject(records);
                output.flush();
            }

            if (Files.exists(file)) {

                Files.copy(
                        file,
                        backupFile,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            try {

                Files.move(
                        temp,
                        file,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );

            } catch (AtomicMoveNotSupportedException e) {

                Files.move(
                        temp,
                        file,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } catch (IOException e) {

            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                }
            }

            throw new FileStorageException(
                    "Could not save repository file.",
                    e
            );
        }
    }

    @Override
    public synchronized void save(T object)
            throws FileStorageException {

        if (object == null) {
            throw new FileStorageException("Object cannot be null.");
        }

        ID id = idGetter.apply(object);

        if (id == null) {
            throw new FileStorageException("Object ID cannot be null.");
        }

        if (records.containsKey(id)) {
            throw new FileStorageException(
                    "An object with this ID already exists."
            );
        }

        records.put(id, object);

        try {
            persist();

        } catch (FileStorageException e) {

            records.remove(id);
            throw e;
        }
    }

    @Override
    public synchronized Optional<T> findById(ID id) {

        return Optional.ofNullable(records.get(id));
    }

    @Override
    public synchronized List<T> findAll() {

        return new ArrayList<>(records.values());
    }

    @Override
    public synchronized void update(T object)
            throws FileStorageException {

        if (object == null) {
            throw new FileStorageException("Object cannot be null.");
        }

        ID id = idGetter.apply(object);

        if (id == null || !records.containsKey(id)) {
            throw new FileStorageException(
                    "Cannot update: record was not found."
            );
        }

        T old = records.put(id, object);

        try {
            persist();

        } catch (FileStorageException e) {

            records.put(id, old);
            try {
                Map<ID, T> stored = readFile(file);
                records.clear();
                records.putAll(stored);
            } catch (IOException | ClassNotFoundException reloadFailure) {
                e.addSuppressed(reloadFailure);
            }
            throw e;
        }
    }

    @Override
    public synchronized void delete(ID id)
            throws FileStorageException {

        T old = records.remove(id);

        if (old == null) {
            throw new FileStorageException(
                    "Cannot delete: record was not found."
            );
        }

        try {
            persist();

        } catch (FileStorageException e) {

            records.put(id, old);
            throw e;
        }
    }
}