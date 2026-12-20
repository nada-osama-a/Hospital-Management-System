package patterns.state;

import exception.ValidationException;
import model.AppointmentStatus;

public class CheckedInState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.CHECKED_IN;
    }

    @Override
    public AppointmentStatus start() throws ValidationException {
        return AppointmentStatus.IN_PROGRESS;
    }

    @Override
    public AppointmentStatus cancel() throws ValidationException {
        return AppointmentStatus.CANCELLED;
    }
}
