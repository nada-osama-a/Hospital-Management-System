package model.Staff;

import java.math.BigDecimal;

import model.Common.WorkSchedule;
import model.User.Role;
import model.User.User;

public class Doctor extends User {

    private static final long serialVersionUID = 1L;

    private String specialty;
    private String departmentId;
    private WorkSchedule workSchedule;
    private BigDecimal consultationFee;

    public Doctor(String id, String name, String username,
            String passwordHash, String specialty,
            String departmentId, WorkSchedule workSchedule,
            BigDecimal consultationFee) {

        super(id, name, username, passwordHash, Role.DOCTOR);

        this.specialty = specialty;
        this.departmentId = departmentId;
        this.workSchedule = workSchedule;
        this.consultationFee = consultationFee;
    }

    public String getSpecialty() {
        return specialty;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public WorkSchedule getWorkSchedule() {
        return workSchedule;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public void setDepartmentId(String departmentId) {
        this.departmentId = departmentId;
    }

    public void setWorkSchedule(WorkSchedule workSchedule) {
        this.workSchedule = workSchedule;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.consultationFee = consultationFee;
    }
    
    @Override
    public String toString() {
        return getName() + " (ID: " + getId() + ")";
    }
}