package patterns.state;

import java.util.EnumMap;
import java.util.Map;

import model.Appointment.AppointmentStatus;

// Gives the State object for a status.
// The states hold no data, so one shared instance of each is enough.
public class AppointmentStateFactory {

    private static final Map<AppointmentStatus, AppointmentState> STATES =
            new EnumMap<>(AppointmentStatus.class);

    static {
        STATES.put(AppointmentStatus.SCHEDULED, new ScheduledState());
        STATES.put(AppointmentStatus.CHECKED_IN, new CheckedInState());
        STATES.put(AppointmentStatus.IN_PROGRESS, new InProgressState());
        STATES.put(AppointmentStatus.COMPLETED, new CompletedState());
        STATES.put(AppointmentStatus.CANCELLED, new CancelledState());
        STATES.put(AppointmentStatus.NO_SHOW, new NoShowState());
    }

    public static AppointmentState getState(AppointmentStatus status) {
        return STATES.get(status);
    }
}
