package patterns.state;

import model.AppointmentStatus;

public class CompletedState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.COMPLETED;
    }
}
