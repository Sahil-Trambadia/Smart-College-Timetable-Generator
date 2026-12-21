package com.college.timetable.database;

import com.college.timetable.exception.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens JDBC connections to the existing database {@code smart_timetable}. Every connection uses
 * {@code currentSchema=smart_timetable_app}, so the application can never read or write tables in the public schema by accident.
 */
public final class ConnectionManager {
    private final DatabaseConfig config;

    public ConnectionManager(DatabaseConfig config) { this.config = config; }

    public DatabaseConfig config() { return config; }

    public Connection open() {
        Properties props = new Properties();
        props.setProperty("user", config.user());
        props.setProperty("password", config.password());
        props.setProperty("currentSchema", config.schema());
        props.setProperty("ApplicationName", "SmartTimetableGenerator");
        props.setProperty("connectTimeout", "8");
        try {
            return DriverManager.getConnection(config.url(), props);
        } catch (SQLException e) {
            throw new DatabaseException(explain(e), e);
        }
    }

    /** Quick connectivity test used for the status indicator. Returns null when OK, otherwise the problem text. */
    public String test() {
        try (Connection c = open()) {
            return c.isValid(3) ? null : "The database did not answer.";
        } catch (DatabaseException e) {
            return e.getMessage();
        } catch (SQLException e) {
            return e.getMessage();
        }
    }

    static String explain(SQLException e) {
        String state = e.getSQLState();
        String base = "Cannot connect to PostgreSQL (" + e.getMessage() + ").";
        if ("28P01".equals(state) || "28000".equals(state))
            return "Wrong PostgreSQL user name or password. Check config/db.properties (db.user / db.password). " + base;
        if ("3D000".equals(state))
            return "The database in the URL does not exist. It must be named smart_timetable. " + base;
        if (state != null && state.startsWith("08"))
            return "PostgreSQL is not reachable. Is the PostgreSQL service running on localhost:5432? " + base;
        return base;
    }
}
