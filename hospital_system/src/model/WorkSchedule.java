package model;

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

        setWorkingDays(workingDays);
        setHours(startTime, endTime);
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
        return workingDays.contains(day);
    }

    public boolean isWithinWorkingHours(LocalTime time) {
        if (time == null) {
            return false;
        }

        return !time.isBefore(startTime)
                && time.isBefore(endTime);
    }

    public void setWorkingDays(Set<DayOfWeek> days) {

        if (days == null || days.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one working day must be selected.");
        }

        workingDays = new HashSet<>(days);
    }

    public void setHours(LocalTime start, LocalTime end) {

        if (start == null || end == null) {
            throw new IllegalArgumentException(
                    "Working hours cannot be null.");
        }

        if (!start.isBefore(end)) {
            throw new IllegalArgumentException(
                    "Start time must be before end time.");
        }

        startTime = start;
        endTime = end;
    }
}