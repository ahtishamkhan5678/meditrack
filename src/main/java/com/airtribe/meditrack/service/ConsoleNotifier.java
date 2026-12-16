package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentEvent;
import com.airtribe.meditrack.interfaces.AppointmentObserver;
import com.airtribe.meditrack.util.DateUtil;

/** Observer that prints appointment notifications to the console. */
public class ConsoleNotifier implements AppointmentObserver {

    @Override
    public void onAppointmentEvent(AppointmentEvent event, Appointment appointment) {
        System.out.printf("[%s] %s: %s with Dr. %s on %s%n",
                event == AppointmentEvent.REMINDER ? "REMINDER" : "NOTIFICATION",
                event == AppointmentEvent.REMINDER ? "Upcoming " + appointment.getId()
                        : "Appointment " + appointment.getId() + " " + event.name().toLowerCase(),
                appointment.getPatient().getName(),
                appointment.getDoctor().getName(),
                DateUtil.format(appointment.getAppointmentTime()));
    }
}
