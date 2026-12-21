package patterns.state;

import model.Appointment.AppointmentStatus;

public class NoShowState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.NO_SHOW;
    }
}
