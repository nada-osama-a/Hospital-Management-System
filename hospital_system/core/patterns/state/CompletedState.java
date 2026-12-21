package patterns.state;

import model.Appointment.AppointmentStatus;

public class CompletedState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.COMPLETED;
    }
}
