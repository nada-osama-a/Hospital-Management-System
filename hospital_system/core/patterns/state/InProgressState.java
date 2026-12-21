package patterns.state;

import exception.ValidationException;
import model.Appointment.AppointmentStatus;

public class InProgressState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.IN_PROGRESS;
    }

    @Override
    public AppointmentStatus complete() throws ValidationException {
        return AppointmentStatus.COMPLETED;
    }
}
