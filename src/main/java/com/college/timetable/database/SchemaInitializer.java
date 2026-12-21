package com.college.timetable.database;

import com.college.timetable.exception.DatabaseException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Creates the schema and tables (idempotent) and can load the sample data. Everything runs in one transaction. */
public final class SchemaInitializer {
    private final ConnectionManager connections;

    public SchemaInitializer(ConnectionManager connections) { this.connections = connections; }

    public void initialize() { runScripts("/db/01_create_schema.sql", "/db/02_create_tables.sql"); }

    /** Loads the H3/H4/I3/I4 sample data. Existing rows with the same ids/codes are left untouched. */
    public void loadSampleData() { runScripts("/db/03_sample_data.sql"); }

    private void runScripts(String... resources) {
        try (Connection c = connections.open()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                for (String res : resources)
                    for (String sql : statements(read(res))) st.execute(sql);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw Jdbc.translate(e);
            }
        } catch (SQLException e) {
            throw Jdbc.translate(e);
        }
    }

    static List<String> statements(String script) {
        StringBuilder clean = new StringBuilder();
        for (String line : script.split("\\R")) {
            String t = line.strip();
            if (t.startsWith("--") || t.equalsIgnoreCase("BEGIN;") || t.equalsIgnoreCase("COMMIT;")) continue;
            clean.append(line).append('\n');
        }
        List<String> out = new ArrayList<>();
        for (String s : clean.toString().split(";")) if (!s.isBlank()) out.add(s.strip());
        return out;
    }

    private static String read(String resource) {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream(resource)) {
            if (in == null) throw new DatabaseException("Missing resource " + resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DatabaseException("Cannot read " + resource, e);
        }
    }
}
