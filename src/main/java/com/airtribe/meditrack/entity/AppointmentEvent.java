package com.airtribe.meditrack.entity;

/** Things that can happen to an appointment and that observers are told about. */
public enum AppointmentEvent {
    CREATED,
    CONFIRMED,
    CANCELLED,
    COMPLETED,
    REMINDER
}
