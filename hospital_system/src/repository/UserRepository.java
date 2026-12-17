package repository;

import model.User;
import exception.FileStorageException;

public class UserRepository extends FileRepository<User, String> {

    public UserRepository(String filePath)
            throws FileStorageException {

        super(filePath, User::getId);
    }

    // Find user using username
    public User findByUsername(String username) {

        if (username == null || username.trim().isEmpty()) {
            return null;
        }

        return findAll().stream()
                .filter(user -> user.getUsername() != null &&
                        user.getUsername().equalsIgnoreCase(username))
                .findFirst()
                .orElse(null);
    }
}