package com.airtribe.meditrack.interfaces;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentEvent;

/** Observer pattern: implement this to be told when an appointment changes or is due. */
@FunctionalInterface
public interface AppointmentObserver {

    void onAppointmentEvent(AppointmentEvent event, Appointment appointment);
}
