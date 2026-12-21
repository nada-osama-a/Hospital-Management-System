package patterns.state;

import exception.ValidationException;
import model.Appointment.AppointmentStatus;

// By default every action is rejected.
// Each concrete state only overrides the actions it allows.
public abstract class AbstractAppointmentState
        implements AppointmentState {

    private void reject(String action) throws ValidationException {

        throw new ValidationException(
                "Cannot " + action + " an appointment that is "
                        + getStatus() + "."
        );
    }

    @Override
    public AppointmentStatus checkIn() throws ValidationException {
        reject("check in");
        return null;
    }

    @Override
    public AppointmentStatus start() throws ValidationException {
        reject("start");
        return null;
    }

    @Override
    public AppointmentStatus complete() throws ValidationException {
        reject("complete");
        return null;
    }

    @Override
    public AppointmentStatus cancel() throws ValidationException {
        reject("cancel");
        return null;
    }

    @Override
    public AppointmentStatus markNoShow() throws ValidationException {
        reject("mark as no-show");
        return null;
    }
}
