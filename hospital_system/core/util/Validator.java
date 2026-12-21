package util;

import exception.ValidationException;
import model.Common.WorkSchedule;

import java.math.BigDecimal;

public class Validator {

    // Check that a string is not null or empty
    public static void requireText(String value, String fieldName)
            throws ValidationException {

        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(
                    fieldName + " cannot be empty."
            );
        }
    }

    // Validate username format
    public static void validateUsername(String username)
            throws ValidationException {

        requireText(username, "Username");

        if (!username.matches("[A-Za-z0-9._-]{3,30}")) {
            throw new ValidationException(
                    "Username must be 3-30 characters and contain only letters, numbers, dots, underscores or hyphens."
            );
        }
    }

    // Validate password length
    public static void validatePassword(String password)
            throws ValidationException {

        if (password == null || password.length() < 8) {
            throw new ValidationException(
                    "Password must contain at least 8 characters."
            );
        }
    }

    // Validate consultation fee
    public static void validateFee(BigDecimal fee)
            throws ValidationException {

        if (fee == null || fee.signum() < 0) {
            throw new ValidationException(
                    "Fee must be a valid positive amount or zero."
            );
        }
    }

    // Validate doctor's working schedule
    public static void validateSchedule(WorkSchedule schedule)
            throws ValidationException {

        if (schedule == null) {
            throw new ValidationException(
                    "Work schedule cannot be null."
            );
        }

        if (schedule.getWorkingDays() == null ||
                schedule.getWorkingDays().isEmpty()) {

            throw new ValidationException(
                    "Doctor must have at least one working day."
            );
        }

        if (schedule.getStartTime() == null ||
                schedule.getEndTime() == null) {

            throw new ValidationException(
                    "Working hours cannot be null."
            );
        }

        if (!schedule.getStartTime().isBefore(schedule.getEndTime())) {
            throw new ValidationException(
                    "Start time must be before end time."
            );
        }
    }
}