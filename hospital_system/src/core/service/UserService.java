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

    public User addUser(User actor,
                        Role role,
                        String id,
                        String name,
                        String username,
                        String password)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        if (role == null || role == Role.DOCTOR) {
            throw new ValidationException(
                    "Invalid role. Use DoctorService to create doctors."
            );
        }

        if (userRepository.findById(id).isPresent()) {
            throw new ValidationException(
                    "User ID already exists."
            );
        }

        if (userRepository.findByUsername(username) != null) {
            throw new ValidationException(
                    "Username already exists."
            );
        }

        User user = userFactory.createUser(
                role,
                id,
                name,
                username,
                password
        );

        userRepository.save(user);

        return user;
    }

    public void deactivateUser(User actor, String userId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        Validator.requireText(userId, "User ID");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException(
                        "User not found."
                ));

        if (actor.getId().equals(user.getId())) {
            throw new ValidationException(
                    "You cannot deactivate your own account."
            );
        }

        user.setActive(false);

        userRepository.update(user);
    }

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

    public User findUserById(String userId)
            throws HospitalException {

        Validator.requireText(userId, "User ID");

        return userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException(
                        "User not found."
                ));
    }

    public List<User> getAllUsers()
            throws HospitalException {

        return userRepository.findAll();
    }

    public List<User> getActiveUsers()
            throws HospitalException {

        return userRepository.findAll().stream()
                .filter(User::isActive)
                .collect(java.util.stream.Collectors.toList());
    }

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