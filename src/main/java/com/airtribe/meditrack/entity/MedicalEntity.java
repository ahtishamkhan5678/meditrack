package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.util.Validator;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Abstract base for every domain object (Person, Appointment, Bill).
 * Holds the common identity/audit behaviour; subclasses supply getSummary().
 * Serializable so the whole clinic can be written to a binary backup.
 */
public abstract class MedicalEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final LocalDateTime createdAt;

    protected MedicalEntity(String id) {
        this(id, LocalDateTime.now());
    }

    /** For entities restored from storage, which keep their original creation time. */
    protected MedicalEntity(String id, LocalDateTime createdAt) {
        this.id = Validator.validateId(id);
        this.createdAt = Validator.requireNonNull(createdAt, "Creation time");
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** One-line, human-readable description used by the console UI. */
    public abstract String getSummary();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return id.equals(((MedicalEntity) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }

    @Override
    public String toString() {
        return getSummary();
    }
}
