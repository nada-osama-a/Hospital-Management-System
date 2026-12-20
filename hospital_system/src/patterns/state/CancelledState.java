package patterns.state;

import model.AppointmentStatus;

public class CancelledState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.CANCELLED;
    }
}
