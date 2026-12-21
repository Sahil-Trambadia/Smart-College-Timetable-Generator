package com.college.timetable.service;

import com.college.timetable.database.*;
import com.college.timetable.repository.*;

/** Wires repositories and services together (no static global state; the UI receives one AppContext). */
public final class AppContext {
    public final DatabaseConfig config;
    public final ConnectionManager connections;
    public final SchemaInitializer schema;
    public final AuthService auth;
    public final MasterDataService data;
    public final TimetableService timetables;

    public AppContext(DatabaseConfig config) {
        this.config = config;
        this.connections = new ConnectionManager(config);
        Jdbc jdbc = new Jdbc(connections);
        this.schema = new SchemaInitializer(connections);
        ProfessorRepository professors = new ProfessorRepository(jdbc);
        AdminRepository admins = new AdminRepository(jdbc);
        this.auth = new AuthService(admins, professors);
        this.data = new MasterDataService(professors, new SubjectRepository(jdbc), new RoomRepository(jdbc), new SemesterRepository(jdbc),
                new SectionRepository(jdbc), new PreferenceRepository(jdbc), new AssignmentRepository(jdbc));
        this.timetables = new TimetableService(data, new TimetableRepository(jdbc));
        this.adminRepository = admins;
    }

    private final AdminRepository adminRepository;

    /** True when the schema exists but has no administrator yet (first run). */
    public boolean isEmptyDatabase() { return adminRepository.count() == 0; }
}
