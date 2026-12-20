package repository;

import model.Appointment;
import exception.FileStorageException;

import java.util.List;
import java.util.stream.Collectors;

public class AppointmentRepository
        extends FileRepository<Appointment, String> {

    public AppointmentRepository(String filePath)
            throws FileStorageException {

        super(filePath, Appointment::getId);
    }

    public List<Appointment> findByDoctorId(String doctorId) {

        return findAll().stream()
                .filter(appointment ->
                        appointment.getDoctorId().equals(doctorId))
                .collect(Collectors.toList());
    }

    public List<Appointment> findByPatientId(String patientId) {

        return findAll().stream()
                .filter(appointment ->
                        appointment.getPatientId().equals(patientId))
                .collect(Collectors.toList());
    }
}
