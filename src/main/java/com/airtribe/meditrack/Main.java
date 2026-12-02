package com.airtribe.meditrack;

import com.airtribe.meditrack.constants.Constants;

import java.util.Arrays;

/**
 * Entry point: menu-driven console UI for MediTrack.
 * Usage: java -jar target/meditrack-1.0-SNAPSHOT.jar [--loadData]
 *
 * Owner: Ahtisham (Module B — integration).
 */
public class Main {

    public static void main(String[] args) {
        boolean loadData = Arrays.asList(args).contains(Constants.LOAD_DATA_FLAG);

        System.out.println("=== MediTrack — Clinic & Appointment Management ===");
        if (loadData) {
            System.out.println("(--loadData) Persisted data loading will be wired in once CSVUtil is ready.");
        }
        // TODO: menu loop (patients, doctors, appointments, billing, search, analytics, exit)
    }
}
