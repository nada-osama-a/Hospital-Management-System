package model.Common;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

public class WorkSchedule implements Serializable {

    private static final long serialVersionUID = 1L;

    private Set<DayOfWeek> workingDays;
    private LocalTime startTime;
    private LocalTime endTime;

    public WorkSchedule(Set<DayOfWeek> workingDays,
                        LocalTime startTime,
                        LocalTime endTime) {

        String error = validateDays(workingDays);
        if (error == null) error = validateHours(startTime, endTime);
        if (error != null) throw new IllegalArgumentException(error);

        this.workingDays = new HashSet<>(workingDays);
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Ordinary validation: returns an error message, or null if valid.
    // The GUI/service can call these first, so no try/catch is needed.
    public static String validateDays(Set<DayOfWeek> days) {
        if (days == null || days.isEmpty() || days.contains(null))
            return "Select at least one working day.";
        return null;
    }

    public static String validateHours(LocalTime start, LocalTime end) {
        if (start == null || end == null)
            return "Start time and end time are required.";
        if (!start.isBefore(end))
            return "Start time must be before end time.";
        return null;
    }

    public Set<DayOfWeek> getWorkingDays() {
        return new HashSet<>(workingDays);
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public boolean isWorkingOn(DayOfWeek day) {
        return workingDays.contains(day);   // null simply returns false
    }

    public boolean isWithinWorkingHours(LocalTime time) {
        return time != null
                && !time.isBefore(startTime)
                && time.isBefore(endTime);
    }

    public void setWorkingDays(Set<DayOfWeek> days) {
        String error = validateDays(days);
        if (error != null) throw new IllegalArgumentException(error);
        workingDays = new HashSet<>(days);
    }

    public void setHours(LocalTime start, LocalTime end) {
        String error = validateHours(start, end);
        if (error != null) throw new IllegalArgumentException(error);
        startTime = start;
        endTime = end;
    }
}