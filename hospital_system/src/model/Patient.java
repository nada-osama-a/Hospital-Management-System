package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

public class Patient implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String phone;
    private String address;
    private String emergencyContact;
    private boolean active;

    // Full constructor
    public Patient(String id, String name, LocalDate dateOfBirth,
                   Gender gender, String phone, String address,
                   String emergencyContact) {
        this.id = id;
        this.name = name;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.phone = phone;
        this.address = address;
        this.emergencyContact = emergencyContact;
        this.active = true;
    }

    // Minimal constructor (avoids passing nulls)
    public Patient(String id, String name, Gender gender, String phone) {
        this(id, name, null, gender, phone, "", "");
    }

    public int getAge() {
        if (dateOfBirth == null) {
            return -1; // or handle as "N/A" in GUI
        }
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    // Getters & Setters
    public String getId() { return id; }
    public String getName() { return name; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public Gender getGender() { return gender; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getEmergencyContact() { return emergencyContact; }
    public boolean isActive() { return active; }

    public void setName(String name) { this.name = name; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public void setGender(Gender gender) { this.gender = gender; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setAddress(String address) { this.address = address; }
    public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Patient)) return false;
        Patient patient = (Patient) o;
        return Objects.equals(id, patient.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return id + " - " + name;
    }
}