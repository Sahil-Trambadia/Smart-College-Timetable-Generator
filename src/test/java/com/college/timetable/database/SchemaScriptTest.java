package com.college.timetable.database;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Static checks of the SQL scripts: they must only touch schema smart_timetable_app. */
class SchemaScriptTest {
    private static String read(String name) throws IOException {
        try (InputStream in = SchemaScriptTest.class.getResourceAsStream("/db/" + name)) {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test void scriptsNeverModifyOrReferenceThePublicSchema() throws IOException {
        for (String f : List.of("01_create_schema.sql", "02_create_tables.sql", "03_sample_data.sql")) {
            String sql = read(f).toLowerCase();
            assertFalse(sql.contains("public."), f);
            assertFalse(sql.contains("drop "), f);
            assertFalse(sql.contains("truncate"), f);
            assertFalse(sql.contains("alter table public"), f);
        }
    }

    @Test void everyTableIsCreatedInsideTheApplicationSchema() throws IOException {
        for (String line : read("02_create_tables.sql").split("\\R")) {
            String l = line.trim().toUpperCase();
            if (l.startsWith("CREATE TABLE")) assertTrue(l.contains("SMART_TIMETABLE_APP."), line);
        }
        assertTrue(read("01_create_schema.sql").contains("CREATE SCHEMA IF NOT EXISTS smart_timetable_app"));
    }

    @Test void tablesHaveKeysAndConstraints() throws IOException {
        String sql = read("02_create_tables.sql");
        assertTrue(sql.contains("PRIMARY KEY"));
        assertTrue(sql.contains("REFERENCES"));
        assertTrue(sql.contains("UNIQUE"));
        assertTrue(sql.contains("max_weekly_hours BETWEEN 1 AND 14") || sql.contains("BETWEEN 1 AND 14"));
    }

    @Test void scriptIsSplitIntoExecutableStatements() throws IOException {
        List<String> statements = SchemaInitializer.statements(read("02_create_tables.sql"));
        assertTrue(statements.size() >= 12);
        for (String s : statements) assertTrue(s.toUpperCase().startsWith("CREATE"), s);
        List<String> sample = SchemaInitializer.statements(read("03_sample_data.sql"));
        assertTrue(sample.stream().noneMatch(s -> s.equalsIgnoreCase("BEGIN") || s.equalsIgnoreCase("COMMIT")));
    }
}
