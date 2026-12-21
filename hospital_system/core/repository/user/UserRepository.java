package repository.user;

import exception.FileStorageException;
import model.User.User;
import repository.core.FileRepository;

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