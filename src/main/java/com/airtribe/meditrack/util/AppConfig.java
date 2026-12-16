package com.airtribe.meditrack.util;

import com.airtribe.meditrack.constants.Constants;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Application-wide configuration.
 *
 * <p><b>Eager singleton:</b> the only instance is built in a static block when the class loads;
 * the JVM guarantees that happens exactly once, so no locking is needed. Compare with
 * {@link IdGenerator}, which is a <b>lazy</b> singleton created on first use.
 *
 * <p>Values can be overridden on the command line, for example
 * {@code java -Dmeditrack.dataDir=/tmp/clinic -jar meditrack.jar}.
 */
public final class AppConfig {

    private static final AppConfig INSTANCE;

    static {
        String clinicName = System.getProperty("meditrack.clinicName", "MediTrack Clinic");
        String dataDir = System.getProperty("meditrack.dataDir", Constants.DATA_DIR);
        INSTANCE = new AppConfig(clinicName, Paths.get(dataDir));
    }

    private final String clinicName;
    private final Path dataDirectory;

    private AppConfig(String clinicName, Path dataDirectory) {
        this.clinicName = clinicName;
        this.dataDirectory = dataDirectory;
    }

    public static AppConfig getInstance() {
        return INSTANCE;
    }

    public String getClinicName() {
        return clinicName;
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }
}
