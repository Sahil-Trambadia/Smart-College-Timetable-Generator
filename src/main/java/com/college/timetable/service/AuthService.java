package com.college.timetable.service;

import com.college.timetable.exception.AuthenticationException;
import com.college.timetable.model.Professor;
import com.college.timetable.repository.AdminRepository;
import com.college.timetable.repository.ProfessorRepository;
import com.college.timetable.utility.PasswordHasher;

import java.util.Optional;

public final class AuthService {
    private final AdminRepository admins;
    private final ProfessorRepository professors;

    public AuthService(AdminRepository admins, ProfessorRepository professors) {
        this.admins = admins;
        this.professors = professors;
    }

    /** Administrators log in with their username, professors with their e-mail address. */
    public Session login(String identifier, String password) {
        if (identifier == null || identifier.isBlank() || password == null || password.isEmpty())
            throw new AuthenticationException("Enter your user name (or e-mail) and password.");
        String id = identifier.trim();
        Optional<AdminRepository.Admin> admin = admins.findByUsername(id);
        if (admin.isPresent() && PasswordHasher.verify(password, admin.get().passwordHash()))
            return Session.administrator(admin.get().fullName());
        Optional<Professor> prof = professors.findByEmail(id);
        if (prof.isPresent() && PasswordHasher.verify(password, prof.get().passwordHash()))
            return Session.ofProfessor(prof.get());
        throw new AuthenticationException("Invalid user name or password.");
    }

    /** Creates an administrator account (used on the very first start of an empty database). */
    public void createAdministrator(String username, String fullName, String password) {
        admins.insert(com.college.timetable.utility.Validators.required(username, "User name"),
                com.college.timetable.utility.Validators.required(fullName, "Full name"),
                PasswordHasher.hash(com.college.timetable.utility.Validators.password(password)));
    }

    public void changeProfessorPassword(Professor p, String oldPassword, String newPassword) {
        if (!PasswordHasher.verify(oldPassword, p.passwordHash())) throw new AuthenticationException("The current password is wrong.");
        professors.updatePassword(p.id(), PasswordHasher.hash(com.college.timetable.utility.Validators.password(newPassword)));
    }
}
