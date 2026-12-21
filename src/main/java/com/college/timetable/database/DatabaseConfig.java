package com.college.timetable.database;

import com.college.timetable.exception.DatabaseException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Database settings. Nothing is hard-coded. Lookup order (first found wins, per setting):
 * <ol>
 *   <li>Environment variables TIMETABLE_DB_URL, TIMETABLE_DB_USER, TIMETABLE_DB_PASSWORD</li>
 *   <li>File config/db.properties in the project folder (or the path in env TIMETABLE_CONFIG)</li>
 *   <li>Built-in defaults for URL and user only (the password has NO default)</li>
 * </ol>
 */
public record DatabaseConfig(String url, String user, String password, String schema, String institutionName) {

    public static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/smart_timetable";
    public static final String SCHEMA = "smart_timetable_app";

    public static DatabaseConfig load() {
        Properties props = new Properties();
        Path file = Path.of(firstNonBlank(System.getenv("TIMETABLE_CONFIG"), "config/db.properties"));
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                throw new DatabaseException("Cannot read the configuration file " + file.toAbsolutePath() + ": " + e.getMessage(), e);
            }
        }
        String url = firstNonBlank(System.getenv("TIMETABLE_DB_URL"), props.getProperty("db.url"), DEFAULT_URL);
        String user = firstNonBlank(System.getenv("TIMETABLE_DB_USER"), props.getProperty("db.user"), "postgres");
        String password = firstNonBlank(System.getenv("TIMETABLE_DB_PASSWORD"), props.getProperty("db.password"), "");
        String institution = firstNonBlank(props.getProperty("institution.name"), "Smart College of Engineering");
        return new DatabaseConfig(url, user, password, SCHEMA, institution);
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) if (v != null && !v.isBlank()) return v.trim();
        return "";
    }

    public boolean hasPassword() { return password != null && !password.isEmpty(); }

    /** Database name extracted from the JDBC URL, with URL parameters omitted. */
    public String databaseName() {
        String cleanUrl = url == null ? "" : url;
        int query = cleanUrl.indexOf('?');
        if (query >= 0) cleanUrl = cleanUrl.substring(0, query);
        int slash = cleanUrl.lastIndexOf('/');
        return slash >= 0 && slash + 1 < cleanUrl.length() ? cleanUrl.substring(slash + 1) : cleanUrl;
    }
}
