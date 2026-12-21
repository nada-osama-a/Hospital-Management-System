package patterns.state;

import exception.ValidationException;
import model.Appointment.AppointmentStatus;

// State pattern: each method returns the NEXT status,
// or throws if the action is not allowed in the current state.
public interface AppointmentState {

    AppointmentStatus getStatus();

    AppointmentStatus checkIn() throws ValidationException;

    AppointmentStatus start() throws ValidationException;

    AppointmentStatus complete() throws ValidationException;

    AppointmentStatus cancel() throws ValidationException;

    AppointmentStatus markNoShow() throws ValidationException;
}
