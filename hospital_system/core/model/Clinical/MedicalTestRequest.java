package model.Clinical;

import exception.ValidationException;
import repository.core.Identifiable;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

public class MedicalTestRequest implements Serializable, Identifiable<String> {

    private static final long serialVersionUID = 1L;

    private String id;
    private String consultationId;
    private String testName;
    private String notes;
    private TestStatus status;
    private LocalDateTime requestedAt;

    public MedicalTestRequest(String id, String consultationId, String testName,
                              String notes, TestStatus status,
                              LocalDateTime requestedAt)
            throws ValidationException {

        if (id == null || id.trim().isEmpty()) {
            throw new ValidationException("Test request ID cannot be empty.");
        }

        if (consultationId == null || consultationId.trim().isEmpty()) {
            throw new ValidationException("Consultation ID is required.");
        }

        if (testName == null || testName.trim().isEmpty()) {
            throw new ValidationException("Test name is required.");
        }

        if (status == null) {
            status = TestStatus.REQUESTED;
        }

        if (requestedAt == null) {
            requestedAt = LocalDateTime.now();
        }

        this.id = id.trim();
        this.consultationId = consultationId.trim();
        this.testName = testName.trim();
        this.notes = notes == null ? "" : notes.trim();
        this.status = status;
        this.requestedAt = requestedAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(String consultationId) {
        this.consultationId = consultationId;
    }

    public String getTestName() {
        return testName;
    }

    public void setTestName(String testName) {
        this.testName = testName;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public TestStatus getStatus() {
        return status;
    }

    public void setStatus(TestStatus status) {
        this.status = status;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MedicalTestRequest that = (MedicalTestRequest) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "MedicalTestRequest[id=" + id + ", testName=" + testName
                + ", status=" + status + "]";
    }
}
