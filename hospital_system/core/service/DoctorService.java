package service;

import exception.HospitalException;
import exception.ValidationException;
import model.Staff.Doctor;
import model.user.Role;
import model.user.User;
import model.Common.Department;
import model.Common.WorkSchedule;
import repository.system.DepartmentRepository;
import repository.user.UserRepository;
import util.Validator;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import java.time.Duration;
import java.math.BigDecimal;

public class DoctorService {

    private UserRepository userRepository;
    private DepartmentRepository departmentRepository;
    private AuthService authService;

    public DoctorService(UserRepository userRepository,
            DepartmentRepository departmentRepository,
            AuthService authService) {

        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.authService = authService;
    }

    // Validate doctor information
    private void validateDoctor(Doctor doctor)
            throws HospitalException {

        if (doctor == null) {
            throw new ValidationException("Doctor cannot be null.");
        }

        Validator.requireText(doctor.getId(), "Doctor ID");
        Validator.requireText(doctor.getName(), "Doctor name");
        Validator.requireText(doctor.getUsername(), "Username");
        Validator.requireText(doctor.getSpecialty(), "Specialty");
        Validator.requireText(doctor.getDepartmentId(), "Department ID");

        Validator.validateUsername(doctor.getUsername());
        Validator.validateSchedule(doctor.getWorkSchedule());
        Validator.validateFee(doctor.getConsultationFee());

        Department department = departmentRepository
                .findById(doctor.getDepartmentId())
                .orElseThrow(() -> new ValidationException("Department not found."));

        if (!department.isActive()) {
            throw new ValidationException(
                    "Cannot assign doctor to an inactive department.");
        }
    }

    // Add new doctor
    public void addDoctor(User actor, Doctor doctor)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        validateDoctor(doctor);

        if (userRepository.findById(doctor.getId()).isPresent()) {
            throw new ValidationException("Doctor ID already exists.");
        }

        if (userRepository.findByUsername(doctor.getUsername()) != null) {
            throw new ValidationException("Username already exists.");
        }

        userRepository.save(doctor);
    }

    // Update doctor information
    public void updateDoctor(User actor, Doctor doctor)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        validateDoctor(doctor);

        // Make sure doctor exists
        findDoctorById(doctor.getId());

        User existingUsername = userRepository.findByUsername(doctor.getUsername());

        if (existingUsername != null &&
                !existingUsername.getId().equals(doctor.getId())) {

            throw new ValidationException("Username already exists.");
        }

        userRepository.update(doctor);
    }

    // Deactivate doctor
    public void deactivateDoctor(User actor, String doctorId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        Doctor doctor = findDoctorById(doctorId);

        doctor.setActive(false);

        userRepository.update(doctor);
    }

    // Assign doctor to another department
    public void assignDepartment(User actor, String doctorId,
            String departmentId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        Validator.requireText(departmentId, "Department ID");

        Doctor doctor = findDoctorById(doctorId);

        Department department = departmentRepository
                .findById(departmentId)
                .orElseThrow(() -> new ValidationException("Department not found."));

        if (!department.isActive()) {
            throw new ValidationException("Department is inactive.");
        }

        doctor.setDepartmentId(departmentId);

        userRepository.update(doctor);
    }

    // Update doctor's working schedule
    public void updateSchedule(User actor, String doctorId,
            model.Common.WorkSchedule schedule)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        Doctor doctor = findDoctorById(doctorId);

        Validator.validateSchedule(schedule);

        doctor.setWorkSchedule(schedule);

        userRepository.update(doctor);
    }

    // Update consultation fee
    public void updateConsultationFee(User actor, String doctorId,
            BigDecimal fee)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        Doctor doctor = findDoctorById(doctorId);

        Validator.validateFee(fee);

        doctor.setConsultationFee(fee);

        userRepository.update(doctor);
    }

    // Can this doctor take an appointment of this length at this day/time?
    public boolean canAttend(String doctorId, DayOfWeek day,
        LocalTime start, Duration length)
        throws HospitalException {

    if (day == null || start == null ||
            length == null || length.isZero() || length.isNegative())
        return false;

    Doctor doctor = findDoctorById(doctorId);
    WorkSchedule schedule = doctor.getWorkSchedule();

    if (!doctor.isActive() || schedule == null)
        return false;

    return schedule.isWorkingOn(day)
            && schedule.isWithinWorkingHours(start)
            && length.compareTo(
                    Duration.between(start, schedule.getEndTime())) <= 0;
}

    // Find doctor by ID
    public Doctor findDoctorById(String doctorId)
            throws HospitalException {

        Validator.requireText(doctorId, "Doctor ID");

        User user = userRepository.findById(doctorId)
                .orElseThrow(() -> new ValidationException("Doctor not found."));

        if (!(user instanceof Doctor)) {
            throw new ValidationException(
                    "The specified user is not a doctor.");
        }

        return (Doctor) user;
    }

    // Get all doctors
    public List<Doctor> getAllDoctors()
            throws HospitalException {

        return userRepository.findAll()
                .stream()
                .filter(user -> user instanceof Doctor)
                .map(user -> (Doctor) user)
                .collect(Collectors.toList());
    }

    // Get active doctors
    public List<Doctor> getActiveDoctors()
            throws HospitalException {

        return getAllDoctors()
                .stream()
                .filter(Doctor::isActive)
                .collect(Collectors.toList());
    }

    // Get doctors by department
    public List<Doctor> getDoctorsByDepartment(String departmentId)
            throws HospitalException {

        Validator.requireText(departmentId, "Department ID");

        return getActiveDoctors()
                .stream()
                .filter(doctor -> departmentId.equals(doctor.getDepartmentId()))
                .collect(Collectors.toList());
    }

    // Check if doctor works on a specific day
    public boolean isWorkingOn(String doctorId, DayOfWeek day)
            throws HospitalException {

        if (day == null) {
            throw new ValidationException("Day cannot be null.");
        }

        Doctor doctor = findDoctorById(doctorId);

        if (doctor.getWorkSchedule() == null) {
            throw new ValidationException(
                    "Doctor has no working schedule.");
        }

        return doctor.getWorkSchedule().isWorkingOn(day);
    }

    // Check if a time is within doctor's working hours
    public boolean isAvailableDuringWorkingHours(
            String doctorId, LocalTime time)
            throws HospitalException {

        if (time == null) {
            throw new ValidationException("Time cannot be null.");
        }

        Doctor doctor = findDoctorById(doctorId);

        if (doctor.getWorkSchedule() == null) {
            throw new ValidationException(
                    "Doctor has no working schedule.");
        }

        return doctor.getWorkSchedule()
                .isWithinWorkingHours(time);
    }
}