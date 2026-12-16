package com.airtribe.meditrack.service;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentEvent;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Sends one reminder for each active appointment that starts soon.
 * A {@link TimerTask} checks periodically on a background daemon thread, so it never
 * stops the program from exiting.
 */
public class ReminderService {

    private final AppointmentService appointmentService;
    /** IDs already reminded; only touched inside synchronized sendDueReminders(). */
    private final Set<String> reminded = new HashSet<>();
    private Timer timer;

    public ReminderService(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    /** Starts checking now and then every {@code intervalMillis}. Does nothing if already running. */
    public synchronized void start(long intervalMillis) {
        if (timer != null) {
            return;
        }
        timer = new Timer("appointment-reminders", true);
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                try {
                    sendDueReminders();
                } catch (RuntimeException e) {
                    // An exception escaping run() would silently stop the timer for good.
                    System.err.println("Reminder check failed: " + e.getMessage());
                }
            }
        }, 0, intervalMillis);
    }

    public synchronized void stop() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    /** @return how many reminders were sent by this check */
    public synchronized int sendDueReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime limit = now.plusHours(Constants.REMINDER_LEAD_HOURS);
        int sent = 0;
        for (Appointment a : appointmentService.getAllAppointments()) {
            boolean due = a.isActive() && a.getAppointmentTime().isAfter(now)
                    && !a.getAppointmentTime().isAfter(limit);
            if (due && reminded.add(a.getId())) {
                appointmentService.notifyObservers(AppointmentEvent.REMINDER, a);
                sent++;
            }
        }
        return sent;
    }
}
