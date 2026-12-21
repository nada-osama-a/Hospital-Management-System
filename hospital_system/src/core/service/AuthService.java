package service;

import exception.AuthenticationException;
import exception.UnauthorizedAccessException;
import model.User.Role;
import model.User.User;
import repository.user.UserRepository;
import util.PasswordUtil;

public class AuthService {

    private UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User login(String username, String password)
            throws AuthenticationException {

        if (username == null || username.trim().isEmpty() ||
                password == null || password.isEmpty()) {

            throw new AuthenticationException(
                    "Username and password are required."
            );
        }

        User user = userRepository.findByUsername(username);

        if (user == null) {
            throw new AuthenticationException(
                    "Invalid username or password."
            );
        }

        if (!user.isActive()) {
            throw new AuthenticationException(
                    "This account is deactivated."
            );
        }

        if (!PasswordUtil.matches(
                password,
                user.getPasswordHash())) {

            throw new AuthenticationException(
                    "Invalid username or password."
            );
        }

        return user;
    }

    public void requireRole(User user, Role... allowedRoles)
            throws UnauthorizedAccessException {

        if (user == null) {
            throw new UnauthorizedAccessException(
                    "You must login first."
            );
        }

        if (!user.isActive()) {
            throw new UnauthorizedAccessException(
                    "This account is inactive."
            );
        }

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