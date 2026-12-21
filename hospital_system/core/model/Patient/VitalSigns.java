package model.Patient;

import exception.ValidationException;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

public class VitalSigns implements Serializable {

    private static final long serialVersionUID = 1L;

    private double temperature;
    private int systolicBP;
    private int diastolicBP;
    private int heartRate;
    private int respiratoryRate;
    private int oxygenSaturation;
    private double weight;
    private LocalDateTime recordedAt;

    public VitalSigns(double temperature, int systolicBP, int diastolicBP,
                      int heartRate, int respiratoryRate, int oxygenSaturation,
                      double weight, LocalDateTime recordedAt)
            throws ValidationException {

        if (temperature < 30.0 || temperature > 45.0) {
            throw new ValidationException("Temperature must be between 30 and 45.");
        }

        if (systolicBP < 70 || systolicBP > 250) {
            throw new ValidationException("Systolic BP must be between 70 and 250.");
        }

        if (diastolicBP < 40 || diastolicBP > 150) {
            throw new ValidationException("Diastolic BP must be between 40 and 150.");
        }

        if (heartRate <= 0 || heartRate > 220) {
            throw new ValidationException("Heart rate must be between 1 and 220.");
        }

        if (respiratoryRate < 5 || respiratoryRate > 60) {
            throw new ValidationException("Respiratory rate must be between 5 and 60.");
        }

        if (oxygenSaturation < 0 || oxygenSaturation > 100) {
            throw new ValidationException("Oxygen saturation must be between 0 and 100.");
        }

        if (weight <= 0 || weight > 300) {
            throw new ValidationException("Weight must be between 0 and 300.");
        }

        if (recordedAt == null) {
            throw new ValidationException("Recorded at cannot be null.");
        }

        this.temperature = temperature;
        this.systolicBP = systolicBP;
        this.diastolicBP = diastolicBP;
        this.heartRate = heartRate;
        this.respiratoryRate = respiratoryRate;
        this.oxygenSaturation = oxygenSaturation;
        this.weight = weight;
        this.recordedAt = recordedAt;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) throws ValidationException {
        if (temperature < 30.0 || temperature > 45.0) {
            throw new ValidationException("Temperature must be between 30 and 45.");
        }
        this.temperature = temperature;
    }

    public int getSystolicBP() {
        return systolicBP;
    }

    public void setSystolicBP(int systolicBP) throws ValidationException {
        if (systolicBP < 70 || systolicBP > 250) {
            throw new ValidationException("Systolic BP must be between 70 and 250.");
        }
        this.systolicBP = systolicBP;
    }

    public int getDiastolicBP() {
        return diastolicBP;
    }

    public void setDiastolicBP(int diastolicBP) throws ValidationException {
        if (diastolicBP < 40 || diastolicBP > 150) {
            throw new ValidationException("Diastolic BP must be between 40 and 150.");
        }
        this.diastolicBP = diastolicBP;
    }

    public int getHeartRate() {
        return heartRate;
    }

    public void setHeartRate(int heartRate) throws ValidationException {
        if (heartRate <= 0 || heartRate > 220) {
            throw new ValidationException("Heart rate must be between 1 and 220.");
        }
        this.heartRate = heartRate;
    }

    public int getRespiratoryRate() {
        return respiratoryRate;
    }

    public void setRespiratoryRate(int respiratoryRate) throws ValidationException {
        if (respiratoryRate < 5 || respiratoryRate > 60) {
            throw new ValidationException("Respiratory rate must be between 5 and 60.");
        }
        this.respiratoryRate = respiratoryRate;
    }

    public int getOxygenSaturation() {
        return oxygenSaturation;
    }

    public void setOxygenSaturation(int oxygenSaturation) throws ValidationException {
        if (oxygenSaturation < 0 || oxygenSaturation > 100) {
            throw new ValidationException("Oxygen saturation must be between 0 and 100.");
        }
        this.oxygenSaturation = oxygenSaturation;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) throws ValidationException {
        if (weight <= 0 || weight > 300) {
            throw new ValidationException("Weight must be between 0 and 300.");
        }
        this.weight = weight;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) throws ValidationException {
        if (recordedAt == null) {
            throw new ValidationException("Recorded at cannot be null.");
        }
        this.recordedAt = recordedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VitalSigns that = (VitalSigns) o;
        return Double.compare(that.temperature, temperature) == 0
                && systolicBP == that.systolicBP
                && diastolicBP == that.diastolicBP
                && heartRate == that.heartRate
                && respiratoryRate == that.respiratoryRate
                && oxygenSaturation == that.oxygenSaturation
                && Double.compare(that.weight, weight) == 0
                && Objects.equals(recordedAt, that.recordedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(temperature, systolicBP, diastolicBP, heartRate,
                respiratoryRate, oxygenSaturation, weight, recordedAt);
    }

    @Override
    public String toString() {
        return "VitalSigns[temperature=" + temperature
                + ", systolicBP=" + systolicBP
                + ", diastolicBP=" + diastolicBP
                + ", heartRate=" + heartRate
                + ", oxygenSaturation=" + oxygenSaturation
                + ", weight=" + weight + "]";
    }
}
