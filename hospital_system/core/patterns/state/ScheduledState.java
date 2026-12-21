package patterns.state;

import exception.ValidationException;
import model.Appointment.AppointmentStatus;

public class ScheduledState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.SCHEDULED;
    }

    @Override
    public AppointmentStatus checkIn() throws ValidationException {
        return AppointmentStatus.CHECKED_IN;
    }

    @Override
    public AppointmentStatus cancel() throws ValidationException {
        return AppointmentStatus.CANCELLED;
    }

    @Override
    public AppointmentStatus markNoShow() throws ValidationException {
        return AppointmentStatus.NO_SHOW;
    }
}
