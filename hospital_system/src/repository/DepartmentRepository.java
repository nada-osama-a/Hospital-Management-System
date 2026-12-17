package repository;

import model.Department;
import exception.FileStorageException;

public class DepartmentRepository extends FileRepository<Department, String> {

    public DepartmentRepository(String filePath)
            throws FileStorageException {

        super(filePath, Department::getId);
    }
}