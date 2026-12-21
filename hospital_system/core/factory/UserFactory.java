package factory;

import exception.ValidationException;
import model.*;
import model.Common.WorkSchedule;
import model.Staff.Accountant;
import model.Staff.Doctor;
import model.Staff.Pharmacist;
import model.Staff.Receptionist;
import model.User.Administrator;
import model.User.Role;
import model.User.User;
import util.PasswordUtil;
import util.Validator;
import java.math.BigDecimal;

public class UserFactory {

    public User createUser(Role role, String id, String name,
            String username, String rawPassword)
            throws ValidationException {

        // Check that the role is valid
        if (role == null) {
            throw new ValidationException("User role is required.");
        }

        // Validate common user information
        Validator.requireText(id, "User ID");
        Validator.requireText(name, "Name");
        Validator.validateUsername(username);
        Validator.validatePassword(rawPassword);

        // Hash password before storing it
        String passwordHash = PasswordUtil.hash(rawPassword);

        // Create the correct user type
        switch (role) {

            case ADMIN:
                return new Administrator(
                        id, name, username, passwordHash);

            case RECEPTIONIST:
                return new Receptionist(
                        id, name, username, passwordHash);

            case PHARMACIST:
                return new Pharmacist(
                        id, name, username, passwordHash);

            case ACCOUNTANT:
                return new Accountant(
                        id, name, username, passwordHash);

            case DOCTOR:
                throw new ValidationException(
                        "Use createDoctor() to create a doctor.");

            default:
                throw new ValidationException(
                        "Unsupported user role.");
        }
    }

    public Doctor createDoctor(String id, String name,
            String username, String rawPassword,
            String specialty, String departmentId,
            WorkSchedule schedule, BigDecimal fee)
            throws ValidationException {

        // Validate common information
        Validator.requireText(id, "User ID");
        Validator.requireText(name, "Name");

        // Validate doctor-specific information
        Validator.requireText(specialty, "Specialty");
        Validator.requireText(departmentId, "Department");

        Validator.validateUsername(username);
        Validator.validatePassword(rawPassword);
        Validator.validateSchedule(schedule);
        Validator.validateFee(fee);

        return new Doctor(
                id,
                name,
                username,
                PasswordUtil.hash(rawPassword),
                specialty,
                departmentId,
                schedule,
                fee);
    }
}