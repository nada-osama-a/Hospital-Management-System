package service;

import exception.HospitalException;
import exception.ValidationException;
import repository.user.UserRepository;
import factory.UserFactory;
import model.User.Role;
import model.User.User;
import util.Validator;

import java.util.List;

public class UserService {

    private UserRepository userRepository;
    private UserFactory userFactory;
    private AuthService authService;

    public UserService(UserRepository userRepository,
                       UserFactory userFactory,
                       AuthService authService) {

        this.userRepository = userRepository;
        this.userFactory = userFactory;
        this.authService = authService;
    }

    // Add a new user
    public User addUser(User actor,
                        Role role,
                        String id,
                        String name,
                        String username,
                        String password)
            throws HospitalException {

        // Only Admin can create users
        authService.requireRole(actor, Role.ADMIN);

        // Doctor has a separate creation method
        if (role == null || role == Role.DOCTOR) {
            throw new ValidationException(
                    "Invalid role. Use DoctorService to create doctors."
            );
        }

        // Check duplicate ID
        if (userRepository.findById(id).isPresent()) {
            throw new ValidationException(
                    "User ID already exists."
            );
        }

        // Check duplicate username
        if (userRepository.findByUsername(username) != null) {
            throw new ValidationException(
                    "Username already exists."
            );
        }

        // Create user using Factory Pattern
        User user = userFactory.createUser(
                role,
                id,
                name,
                username,
                password
        );

        // Save user
        userRepository.save(user);

        return user;
    }

    // Deactivate user account
    public void deactivateUser(User actor, String userId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        Validator.requireText(userId, "User ID");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException(
                        "User not found."
                ));

        // Prevent Admin from deactivating himself
        if (actor.getId().equals(user.getId())) {
            throw new ValidationException(
                    "You cannot deactivate your own account."
            );
        }

        user.setActive(false);

        userRepository.update(user);
    }

    // Activate user account
    public void activateUser(User actor, String userId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        Validator.requireText(userId, "User ID");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException(
                        "User not found."
                ));

        user.setActive(true);

        userRepository.update(user);
    }

    // Find user by ID
    public User findUserById(String userId)
            throws HospitalException {

        Validator.requireText(userId, "User ID");

        return userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException(
                        "User not found."
                ));
    }

    // Get all users
    public List<User> getAllUsers()
            throws HospitalException {

        return userRepository.findAll();
    }

    // Get active users only
    public List<User> getActiveUsers()
            throws HospitalException {

        return userRepository.findAll().stream()
                .filter(User::isActive)
                .collect(java.util.stream.Collectors.toList());
    }

    // Get users by role
    public List<User> getUsersByRole(Role role)
            throws HospitalException {

        if (role == null) {
            throw new ValidationException(
                    "User role is required."
            );
        }

        return userRepository.findAll().stream()
                .filter(user -> user.getRole() == role)
                .collect(java.util.stream.Collectors.toList());
    }
}