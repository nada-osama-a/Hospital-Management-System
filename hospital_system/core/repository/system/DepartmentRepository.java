package repository.system;

import exception.FileStorageException;
import model.Common.Department;
import repository.core.FileRepository;

public class DepartmentRepository extends FileRepository<Department, String> {

    public DepartmentRepository(String filePath)
            throws FileStorageException {

        super(filePath, Department::getId);
    }
}