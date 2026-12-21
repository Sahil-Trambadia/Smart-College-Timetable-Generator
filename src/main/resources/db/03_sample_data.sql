-- Smart College Timetable Generator - sample data (H3, I3, H4, I4)
-- Run AFTER 01_create_schema.sql and 02_create_tables.sql. Only touches schema smart_timetable_app.
-- Safe to run more than once (ON CONFLICT DO NOTHING).
-- Logins are listed in README.md (passwords are stored only as PBKDF2 hashes below).

BEGIN;

INSERT INTO smart_timetable_app.semester (semester_no, name, shift) VALUES (1, 'Semester 1', 'MORNING') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.semester (semester_no, name, shift) VALUES (2, 'Semester 2', 'EVENING') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.semester (semester_no, name, shift) VALUES (3, 'Semester 3', 'MORNING') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.semester (semester_no, name, shift) VALUES (4, 'Semester 4', 'EVENING') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.semester (semester_no, name, shift) VALUES (5, 'Semester 5', 'MORNING') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.semester (semester_no, name, shift) VALUES (6, 'Semester 6', 'EVENING') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.semester (semester_no, name, shift) VALUES (7, 'Semester 7', 'MORNING') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.semester (semester_no, name, shift) VALUES (8, 'Semester 8', 'EVENING') ON CONFLICT DO NOTHING;

INSERT INTO smart_timetable_app.administrator (id, username, full_name, password_hash) OVERRIDING SYSTEM VALUE VALUES (1, 'admin', 'System Administrator', 'pbkdf2$120000$KA711YNfPSeZjBU3/bXG8A==$zj7qx1SwSVZMKI7JfA5Q8ZCtloZvd7I567CbbPWsJRc=') ON CONFLICT DO NOTHING;

INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (1, 'P01', 'Dr. Ramesh Kulkarni', 'HOD', 'Computer Science and Engineering', DATE '2008-06-15', 'p01@college.edu', 'pbkdf2$120000$mBFJ5L1VN60kDjWn5mwpjA==$Jry+oyiZcwvWpRMG5TyImaXx12r8fnq/a19gs8yKd0k=', 12) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (2, 'P02', 'Dr. Anita Deshmukh', 'PROFESSOR', 'Computer Science and Engineering', DATE '2010-07-01', 'p02@college.edu', 'pbkdf2$120000$3Mv82Xuf8Cb4psDX9oyDlQ==$z2DdSoaRNfnVKxgKvhfVc89RRvh6jOI5ORaTJmB8glQ=', 12) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (3, 'P03', 'Dr. Suresh Iyer', 'PROFESSOR', 'Computer Science and Engineering', DATE '2012-08-10', 'p03@college.edu', 'pbkdf2$120000$l7+jxZrraVC+RnL4a2Plmg==$FQOqed3T9zAQDmSNbO6FbhtbrakXSJGzv7YUexOVmLU=', 10) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (4, 'P04', 'Dr. Meena Nair', 'ASSOCIATE_PROFESSOR', 'Computer Science and Engineering', DATE '2014-01-20', 'p04@college.edu', 'pbkdf2$120000$Y7X+Q1ZJKsDOsPhLm7/ZEQ==$ft42eM8ZQ0uYt99DMiMDU3r6S5NUNBp1xsgQwg9qqQc=', 10) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (5, 'P05', 'Mr. Vikram Singh', 'ASSOCIATE_PROFESSOR', 'Computer Science and Engineering', DATE '2016-07-05', 'p05@college.edu', 'pbkdf2$120000$ER509eyoIOhQS0tFean3Eg==$dFT0xIYWIz7tKSoGjDe9ssYnSbrBTFOSnz7/LQYfLrA=', 10) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (6, 'P06', 'Ms. Priya Sharma', 'ASSISTANT_PROFESSOR', 'Computer Science and Engineering', DATE '2018-08-01', 'p06@college.edu', 'pbkdf2$120000$LBkw+2j9KG2b4z9wmKlZNQ==$MT6AjUt+99XNOwEu79qafVxIUzDrTTsgSPqV6GJ2zjo=', 8) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (7, 'P07', 'Mr. Arjun Reddy', 'ASSISTANT_PROFESSOR', 'Computer Science and Engineering', DATE '2019-07-15', 'p07@college.edu', 'pbkdf2$120000$+F6Ns7fr2ydeSHOLVkL8fA==$dTMVjtG7DHSmgsfdHnsFmHaNNHzAFaC7uU6I6x7W7mY=', 8) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (8, 'P08', 'Ms. Kavya Menon', 'ASSISTANT_PROFESSOR', 'Computer Science and Engineering', DATE '2021-01-11', 'p08@college.edu', 'pbkdf2$120000$fhU7ev3dDEfpomuJFHEboQ==$zLE27h2wH9LAzGMxJkXaXuTgFsVhfcbkMYnQ+fucsHQ=', 8) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (9, 'P09', 'Mr. Rahul Verma', 'LECTURER', 'Computer Science and Engineering', DATE '2022-08-01', 'p09@college.edu', 'pbkdf2$120000$7X1ETkVRBuoHg6Ax/wNknQ==$DmyKKmCeqE9AUZq58F4HaMG/lMVxBpDFD/7GJntxG5Y=', 6) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor (id, code, name, designation, department, date_of_joining, email, password_hash, max_weekly_hours) OVERRIDING SYSTEM VALUE VALUES (10, 'P10', 'Ms. Sneha Patil', 'LECTURER', 'Computer Science and Engineering', DATE '2023-07-17', 'p10@college.edu', 'pbkdf2$120000$G33fSC0pMPd501EFRGge0Q==$GuVDH64SH2ymsGchbDSP5WTn1jjd7Im8t267ra0BflQ=', 6) ON CONFLICT DO NOTHING;

INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (1, 'CS301', 'Data Structures', 3, 4, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (2, 'CS302', 'Discrete Mathematics', 3, 3, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (3, 'CS303', 'Digital Logic Design', 3, 3, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (4, 'CS304', 'Object Oriented Programming', 3, 3, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (5, 'CSL301', 'Data Structures Lab', 3, 1, 'LAB') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (6, 'CSL302', 'OOP Lab', 3, 1, 'LAB') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (7, 'CS401', 'Operating Systems', 4, 4, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (8, 'CS402', 'Database Management Systems', 4, 3, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (9, 'CS403', 'Design and Analysis of Algorithms', 4, 3, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (10, 'CS404', 'Computer Networks', 4, 3, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (11, 'CSL401', 'Database Lab', 4, 1, 'LAB') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.subject (id, code, name, semester_no, credits, subject_type) OVERRIDING SYSTEM VALUE VALUES (12, 'CSL402', 'Operating Systems Lab', 4, 1, 'LAB') ON CONFLICT DO NOTHING;

INSERT INTO smart_timetable_app.room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (1, 'C-101', 'CLASSROOM', 60) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (2, 'C-102', 'CLASSROOM', 60) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (3, 'C-103', 'CLASSROOM', 60) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (4, 'C-104', 'CLASSROOM', 60) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (5, 'LAB-1', 'LABORATORY', 30) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (6, 'LAB-2', 'LABORATORY', 30) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (7, 'LAB-3', 'LABORATORY', 30) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.room (id, name, room_type, capacity) OVERRIDING SYSTEM VALUE VALUES (8, 'LAB-4', 'LABORATORY', 30) ON CONFLICT DO NOTHING;

INSERT INTO smart_timetable_app.section (id, name, semester_no, shift, batch_count) OVERRIDING SYSTEM VALUE VALUES (1, 'H3', 3, 'MORNING', 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.section (id, name, semester_no, shift, batch_count) OVERRIDING SYSTEM VALUE VALUES (2, 'I3', 3, 'MORNING', 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.section (id, name, semester_no, shift, batch_count) OVERRIDING SYSTEM VALUE VALUES (3, 'H4', 4, 'EVENING', 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.section (id, name, semester_no, shift, batch_count) OVERRIDING SYSTEM VALUE VALUES (4, 'I4', 4, 'EVENING', 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (1, 1, 1, 'H3 - Batch 1') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (2, 1, 2, 'H3 - Batch 2') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (3, 2, 1, 'I3 - Batch 1') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (4, 2, 2, 'I3 - Batch 2') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (5, 3, 1, 'H4 - Batch 1') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (6, 3, 2, 'H4 - Batch 2') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (7, 4, 1, 'I4 - Batch 1') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.batch (id, section_id, batch_number, name) OVERRIDING SYSTEM VALUE VALUES (8, 4, 2, 'I4 - Batch 2') ON CONFLICT DO NOTHING;

INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (1, 7, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (1, 9, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (1, 1, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (1, 12, 4) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (2, 8, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (2, 11, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (2, 7, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (2, 2, 4) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (3, 1, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (3, 5, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (3, 9, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (3, 3, 4) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (4, 2, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (4, 3, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (4, 8, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (4, 10, 4) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (5, 4, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (5, 6, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (5, 1, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (5, 5, 4) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (6, 5, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (6, 6, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (6, 4, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (6, 1, 4) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (7, 10, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (7, 12, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (7, 7, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (7, 9, 4) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (8, 11, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (8, 12, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (8, 8, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (8, 10, 4) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (9, 3, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (9, 2, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (9, 6, 3) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (10, 11, 1) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (10, 10, 2) ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.professor_preference (professor_id, subject_id, preference_rank) VALUES (10, 4, 3) ON CONFLICT DO NOTHING;

INSERT INTO smart_timetable_app.teaching_assignment (id, professor_id, subject_id, section_id, batch_id, assignment_type) OVERRIDING SYSTEM VALUE VALUES (1, 3, 1, 1, NULL, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.teaching_assignment (id, professor_id, subject_id, section_id, batch_id, assignment_type) OVERRIDING SYSTEM VALUE VALUES (2, 4, 2, 1, NULL, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.teaching_assignment (id, professor_id, subject_id, section_id, batch_id, assignment_type) OVERRIDING SYSTEM VALUE VALUES (3, 1, 7, 3, NULL, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.teaching_assignment (id, professor_id, subject_id, section_id, batch_id, assignment_type) OVERRIDING SYSTEM VALUE VALUES (4, 2, 8, 3, NULL, 'THEORY') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.teaching_assignment (id, professor_id, subject_id, section_id, batch_id, assignment_type) OVERRIDING SYSTEM VALUE VALUES (5, 6, 5, 1, 1, 'LAB') ON CONFLICT DO NOTHING;
INSERT INTO smart_timetable_app.teaching_assignment (id, professor_id, subject_id, section_id, batch_id, assignment_type) OVERRIDING SYSTEM VALUE VALUES (6, 5, 5, 1, 2, 'LAB') ON CONFLICT DO NOTHING;

-- Move the id counters past the sample ids so new rows added in the application never collide.
SELECT setval(pg_get_serial_sequence('smart_timetable_app.administrator', 'id'), (SELECT COALESCE(MAX(id), 1) FROM smart_timetable_app.administrator));
SELECT setval(pg_get_serial_sequence('smart_timetable_app.professor', 'id'), (SELECT COALESCE(MAX(id), 1) FROM smart_timetable_app.professor));
SELECT setval(pg_get_serial_sequence('smart_timetable_app.subject', 'id'), (SELECT COALESCE(MAX(id), 1) FROM smart_timetable_app.subject));
SELECT setval(pg_get_serial_sequence('smart_timetable_app.room', 'id'), (SELECT COALESCE(MAX(id), 1) FROM smart_timetable_app.room));
SELECT setval(pg_get_serial_sequence('smart_timetable_app.section', 'id'), (SELECT COALESCE(MAX(id), 1) FROM smart_timetable_app.section));
SELECT setval(pg_get_serial_sequence('smart_timetable_app.batch', 'id'), (SELECT COALESCE(MAX(id), 1) FROM smart_timetable_app.batch));
SELECT setval(pg_get_serial_sequence('smart_timetable_app.teaching_assignment', 'id'), (SELECT COALESCE(MAX(id), 1) FROM smart_timetable_app.teaching_assignment));

COMMIT;
