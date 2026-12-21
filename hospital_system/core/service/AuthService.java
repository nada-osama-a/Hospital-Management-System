package service;

import exception.AuthenticationException;
import exception.UnauthorizedAccessException;
import model.user.Role;
import model.user.User;
import repository.user.UserRepository;
import util.PasswordUtil;

public class AuthService {

    private UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Login
    public User login(String username, String password)
            throws AuthenticationException {

        // Check empty inputs
        if (username == null || username.trim().isEmpty() ||
                password == null || password.isEmpty()) {

            throw new AuthenticationException(
                    "Username and password are required."
            );
        }

        // Find user by username
        User user = userRepository.findByUsername(username);

        // Check if user exists
        if (user == null) {
            throw new AuthenticationException(
                    "Invalid username or password."
            );
        }

        // Check if account is active
        if (!user.isActive()) {
            throw new AuthenticationException(
                    "This account is deactivated."
            );
        }

        // Verify password
        if (!PasswordUtil.matches(
                password,
                user.getPasswordHash())) {

            throw new AuthenticationException(
                    "Invalid username or password."
            );
        }

        return user;
    }

    // Check user permissions
    public void requireRole(User user, Role... allowedRoles)
            throws UnauthorizedAccessException {

        // Check if user is logged in
        if (user == null) {
            throw new UnauthorizedAccessException(
                    "You must login first."
            );
        }

        // Check if account is active
        if (!user.isActive()) {
            throw new UnauthorizedAccessException(
                    "This account is inactive."
            );
        }

        // Check user role
        for (Role role : allowedRoles) {

            if (user.getRole() == role) {
                return;
            }
        }

        throw new UnauthorizedAccessException(
                "You do not have permission to perform this action."
        );
    }
}