package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

import repository.Identifiable;

public class Patient implements Serializable, Identifiable<String> {

    private static final long serialVersionUID = 1L;

    private String id;
    private String name;
    private String phone;
    private String gender;
    private LocalDate dateOfBirth;
    private String address;
    private boolean active;

    public Patient(String id, String name, String phone,
                   String gender, LocalDate dateOfBirth,
                   String address) {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient ID cannot be empty.");
        }

        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient name cannot be empty.");
        }

        if (phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient phone cannot be empty.");
        }

        this.id = id.trim();
        this.name = name.trim();
        this.phone = phone.trim();
        this.gender = gender;
        this.dateOfBirth = dateOfBirth;
        this.address = address;
        this.active = true;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Patient patient = (Patient) o;
        return Objects.equals(id, patient.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Patient[id=" + id + ", name=" + name + ", phone=" + phone + "]";
    }
}
