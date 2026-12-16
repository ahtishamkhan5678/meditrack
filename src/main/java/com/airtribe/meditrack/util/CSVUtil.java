package com.airtribe.meditrack.util;

import com.airtribe.meditrack.constants.Constants;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Low-level CSV reading and writing for persistence (Bonus A).
 *
 * <p>Format rules (integration contract: "CSV"):
 * <ul>
 *   <li>UTF-8, first line is a header row, columns separated by {@link Constants#CSV_DELIMITER}.</li>
 *   <li>Rows are split with {@code String.split(",", -1)}; the {@code -1} keeps trailing empty
 *       columns. There is no quoting, so commas inside a value are replaced by ';' on write.</li>
 *   <li>A missing file is not an error: reading it returns an empty list.</li>
 *   <li>Blank lines are skipped. Rows with the wrong column count are skipped and reported.</li>
 * </ul>
 * Files are opened with try-with-resources so they are always closed, even on error.
 *
 * Owner: Vagdevi (Module A).
 */
public final class CSVUtil {

    /** Replacement for a delimiter found inside a value, since the format has no quoting. */
    private static final String DELIMITER_REPLACEMENT = ";";

    private CSVUtil() {
        // utility class: no instances
    }

    /**
     * Reads data rows (header excluded) from a CSV file.
     *
     * @param filePath        file to read
     * @param expectedColumns number of columns every row must have
     * @param problems        receives one message for each row that had to be skipped
     * @return parsed rows; empty if the file does not exist or is empty
     */
    public static List<String[]> readRows(String filePath, int expectedColumns, List<String> problems) {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            return Collections.emptyList();
        }
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // header row (skipped; may be null for an empty file)
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                String[] columns = line.split(Constants.CSV_DELIMITER, -1);
                if (columns.length != expectedColumns) {
                    problems.add(String.format("%s, line %d skipped: expected %d columns, found %d",
                            path.getFileName(), lineNumber, expectedColumns, columns.length));
                    continue;
                }
                for (int i = 0; i < columns.length; i++) {
                    columns[i] = columns[i].trim();
                }
                rows.add(columns);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + filePath, e);
        }
        return rows;
    }

    /**
     * Writes a header and rows to a CSV file, replacing any existing content.
     * Parent directories are created if needed.
     */
    public static void writeRows(String filePath, String[] header, List<String[]> rows) {
        Path path = Paths.get(filePath);
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                writer.write(joinRow(header));
                writer.newLine();
                for (String[] row : rows) {
                    writer.write(joinRow(row));
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + filePath, e);
        }
    }

    /** Joins values into one CSV line, neutralising delimiters and newlines inside values. */
    static String joinRow(String[] values) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                line.append(Constants.CSV_DELIMITER);
            }
            line.append(escape(values[i]));
        }
        return line.toString();
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace(Constants.CSV_DELIMITER, DELIMITER_REPLACEMENT)
                .replace("\r", " ")
                .replace("\n", " ");
    }
}
