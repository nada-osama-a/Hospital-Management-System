package patterns.state;

import model.AppointmentStatus;

public class NoShowState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.NO_SHOW;
    }
}
