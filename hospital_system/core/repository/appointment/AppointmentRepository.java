package repository.appointment;

import exception.FileStorageException;
import model.Appointment.Appointment;
import repository.core.FileRepository;

import java.util.ArrayList;
import java.util.List;

public class AppointmentRepository
        extends FileRepository<Appointment, String> {

    public AppointmentRepository(String filePath)
            throws FileStorageException {

        super(filePath, appointment -> appointment.getId());
    }

    public List<Appointment> findByDoctorId(String doctorId) {

        List<Appointment> result = new ArrayList<>();
        for (Appointment appointment : findAll()) {
        if (appointment.getDoctorId().equals(doctorId)) {
                result.add(appointment);
                }
        }
        return result;
    }

    public List<Appointment> findByPatientId(String patientId) {

        List<Appointment> result = new ArrayList<>();
        for (Appointment appointment : findAll()) {
            if (appointment.getPatientId().equals(patientId)) {
                result.add(appointment);
            }
        }
        return result;
    }
}
