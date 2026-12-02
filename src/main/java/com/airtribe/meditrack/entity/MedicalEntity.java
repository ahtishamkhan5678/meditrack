package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.exception.InvalidDataException;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Abstract base for every domain object (Person, Appointment, Bill).
 * Holds the common identity/audit behaviour; subclasses supply getSummary().
 */
public abstract class MedicalEntity {

    private final String id;
    private final LocalDateTime createdAt;

    protected MedicalEntity(String id) {
        if (id == null || id.isBlank()) {
            throw new InvalidDataException("ID must not be blank");
        }
        this.id = id;
        this.createdAt = LocalDateTime.now();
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
