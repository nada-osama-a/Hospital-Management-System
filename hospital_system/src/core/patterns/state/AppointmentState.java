package patterns.state;

import exception.ValidationException;
import model.Appointment.AppointmentStatus;

public interface AppointmentState {

    AppointmentStatus getStatus();

    AppointmentStatus checkIn() throws ValidationException;

    AppointmentStatus start() throws ValidationException;

    AppointmentStatus complete() throws ValidationException;

    AppointmentStatus cancel() throws ValidationException;

    AppointmentStatus markNoShow() throws ValidationException;
}
