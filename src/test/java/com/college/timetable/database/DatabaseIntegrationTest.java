package com.college.timetable.database;

import com.college.timetable.model.ProblemData;
import com.college.timetable.model.TimetableEntry;
import com.college.timetable.scheduler.ConstraintValidator;
import com.college.timetable.scheduler.SchedulerConfig;
import com.college.timetable.service.AppContext;
import com.college.timetable.service.Session;
import com.college.timetable.service.TimetableService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Optional end-to-end test against YOUR real PostgreSQL database. It is skipped unless you set TIMETABLE_DB_TESTS=true,
 * because it creates the schema smart_timetable_app, loads the sample data and stores one timetable run.
 *
 *   $env:TIMETABLE_DB_TESTS = "true"; mvn test -Dtest=DatabaseIntegrationTest
 */
@EnabledIfEnvironmentVariable(named = "TIMETABLE_DB_TESTS", matches = "true")
class DatabaseIntegrationTest {
    @Test void schemaSampleDataLoginGenerateSaveAndReload() {
        AppContext ctx = new AppContext(DatabaseConfig.load());
        assertNull(ctx.connections.test(), "database must be reachable");
        ctx.schema.initialize();
        ctx.schema.initialize();                                  // idempotent
        ctx.schema.loadSampleData();
        ctx.schema.loadSampleData();                              // idempotent
        ProblemData data = ctx.data.loadProblemData();
        assertEquals(10, data.professors().size());
        assertEquals(4, data.sections().size());
        assertEquals(8, data.batches().size());

        Session admin = ctx.auth.login(SampleData.ADMIN_USERNAME, SampleData.ADMIN_PASSWORD);
        assertTrue(admin.admin());
        Session prof = ctx.auth.login("p01@college.edu", SampleData.PROFESSOR_PASSWORD);
        assertFalse(prof.admin());
        assertThrows(RuntimeException.class, () -> ctx.auth.login("admin", "wrong"));

        TimetableService.Generation g = ctx.timetables.generate(new SchedulerConfig().maxSeconds(30).optimizeSeconds(1), null);
        assertTrue(g.result().isSolved(), g.result().reportText());
        assertNotNull(g.runId());
        List<TimetableEntry> stored = ctx.timetables.entries(g.runId());
        assertEquals(g.result().entries().size(), stored.size());
        assertTrue(ConstraintValidator.validate(data, stored).isEmpty());
        ctx.timetables.deleteRun(g.runId());
    }
}
