package factory;

import exception.ValidationException;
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

        if (role == null) {
            throw new ValidationException("User role is required.");
        }

        Validator.requireText(id, "User ID");
        Validator.requireText(name, "Name");
        Validator.validateUsername(username);
        Validator.validatePassword(rawPassword);

        String passwordHash = PasswordUtil.hash(rawPassword);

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

        Validator.requireText(id, "User ID");
        Validator.requireText(name, "Name");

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