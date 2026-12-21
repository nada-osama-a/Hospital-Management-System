package service.system;

import exception.HospitalException;
import exception.ValidationException;
import model.Common.Department;
import model.Staff.Doctor;
import model.User.Role;
import model.User.User;
import repository.system.DepartmentRepository;
import repository.user.UserRepository;
import service.AuthService;
import util.Validator;

import java.util.List;
import java.util.stream.Collectors;

public class DepartmentService {

    private DepartmentRepository departmentRepository;
    private UserRepository userRepository;
    private AuthService authService;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            AuthService authService) {

        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.authService = authService;
    }

    // Check department information
    private void validateDepartment(Department department)
            throws HospitalException {

        if (department == null) {
            throw new ValidationException("Department cannot be null.");
        }

        Validator.requireText(department.getId(), "Department ID");
        Validator.requireText(department.getName(), "Department name");
    }

    // Check if another department has the same name
    private boolean departmentNameExists(
            String name, String excludedId) {

        return departmentRepository.findAll()
                .stream()
                .anyMatch(department ->
                        department.getName() != null &&
                        department.getName().equalsIgnoreCase(name) &&
                        !department.getId().equals(excludedId));
    }

    // Check whether active doctors are assigned to this department
    private boolean hasActiveDoctors(String departmentId) {

        return userRepository.findAll()
                .stream()
                .filter(user -> user instanceof Doctor)
                .map(user -> (Doctor) user)
                .anyMatch(doctor ->
                        doctor.isActive() &&
                        departmentId.equals(doctor.getDepartmentId()));
    }

    // Add department
    public void addDepartment(
            User actor, Department department)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        validateDepartment(department);

        if (departmentRepository.findById(
                department.getId()).isPresent()) {

            throw new ValidationException(
                    "Department ID already exists.");
        }

        if (departmentNameExists(department.getName(), null)) {
            throw new ValidationException(
                    "Department name already exists.");
        }

        departmentRepository.save(department);
    }

    // Update department
    public void updateDepartment(
            User actor, Department department)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        validateDepartment(department);

        Department existing = departmentRepository
                .findById(department.getId())
                .orElseThrow(() ->
                        new ValidationException(
                                "Department not found."));

        if (departmentNameExists(
                department.getName(), department.getId())) {

            throw new ValidationException(
                    "Another department has this name.");
        }

        if (!department.isActive() &&
                hasActiveDoctors(department.getId())) {

            throw new ValidationException(
                    "Cannot deactivate department while active doctors are assigned.");
        }

        departmentRepository.update(department);
    }

    // Deactivate department
    public void deactivateDepartment(
            User actor, String departmentId)
            throws HospitalException {

        authService.requireRole(actor, Role.ADMIN);

        Validator.requireText(departmentId, "Department ID");

        Department department = departmentRepository
                .findById(departmentId)
                .orElseThrow(() ->
                        new ValidationException(
                                "Department not found."));

        if (hasActiveDoctors(departmentId)) {
            throw new ValidationException(
                    "Cannot deactivate department while active doctors are assigned.");
        }

        department.setActive(false);

        departmentRepository.update(department);
    }

    // Find department by ID
    public Department findById(String departmentId)
            throws HospitalException {

        Validator.requireText(departmentId, "Department ID");

        return departmentRepository.findById(departmentId)
                .orElseThrow(() ->
                        new ValidationException(
                                "Department not found."));
    }

    // Get all departments
    public List<Department> getAllDepartments()
            throws HospitalException {

        return departmentRepository.findAll();
    }

    // Get active departments
    public List<Department> getActiveDepartments()
            throws HospitalException {

        return departmentRepository.findAll()
                .stream()
                .filter(Department::isActive)
                .collect(Collectors.toList());
    }
}