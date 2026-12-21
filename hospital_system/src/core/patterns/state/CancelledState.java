package patterns.state;

import model.Appointment.AppointmentStatus;

public class CancelledState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.CANCELLED;
    }
}
