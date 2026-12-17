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

        this.workingDays = new HashSet<>(workingDays);
        this.startTime = startTime;
        this.endTime = endTime;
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
        return !time.isBefore(startTime)
                && time.isBefore(endTime);
    }

    public void setWorkingDays(Set<DayOfWeek> days) {
        workingDays = new HashSet<>(days);
    }

    public void setHours(LocalTime start, LocalTime end) {
        startTime = start;
        endTime = end;
    }
}