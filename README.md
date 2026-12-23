# Smart College Timetable Generator

A JavaFX desktop application that helps colleges build and manage weekly timetables using PostgreSQL. It schedules classes while checking professor workloads, room capacity and availability, section and batch clashes, teaching preferences, and lab requirements.

## What it does

- Manage professors, subjects, rooms, semesters, sections, batches, preferences, and manual teaching assignments.
- Generate and save timetables with a constraint-based scheduler and a readable report when scheduling cannot complete.
- View schedules by section, batch, professor, or room; review workload reports and export schedules to PDF or Excel.
- Set a shift for each semester and override it for an individual section. Odd/even semester shifts are only suggested defaults.
- Schedule theory and paired lab sessions, while enforcing professor workload limits of up to 14 hours per week.

## Scheduling rules

- The week runs Monday to Friday in 50-minute periods.
- One theory credit represents one 50-minute class per week. One lab credit represents one 100-minute (two-period) session per week.
- Normal morning hours are 9:00 AM–1:10 PM; normal evening hours are 1:10 PM–5:20 PM.
- Extension periods are considered only after the normal timetable search fails. Morning extensions may run from 1:10 PM to 2:50 PM. Evening extensions are placed before the evening shift, from 11:30 AM to 1:10 PM, so evening classes do not go past 5:20 PM.
- A professor or room cannot be scheduled for overlapping classes. Sections and batches also cannot have overlapping classes. Professor workloads are checked across the whole timetable.
- Lab sessions for a section's batches are scheduled as a paired block, in suitable lab rooms.
- When a theory subject has a matching lab in the same section, the scheduler strongly prefers the theory professor for that lab. A manual lab assignment overrides this preference.

## Prerequisites

| Requirement | Version / notes |
| --- | --- |
| Java JDK | JDK 25 or newer recommended. The project has Java 21 source compatibility and has been run with JDK 26. |
| Apache Maven | Maven 3.9 or newer; Maven 3.10.3 is used in the Windows examples below. |
| PostgreSQL | PostgreSQL 15 or newer, running locally or reachable from this computer. |
| Internet | Needed on the first Maven run so it can download dependencies. |
| pgAdmin 4 | Optional, but useful for creating the database and running SQL scripts. |

## Run on Windows

### 1. Create the PostgreSQL database

In pgAdmin, create a database named `smart_timetable`. The app can create its schema and tables after it connects, so the database user must have permission to create a schema. You can use another database name if you also change `db.url` in the configuration below.

### 2. Configure the database connection

Open PowerShell in the project folder (the folder containing `pom.xml`) and copy the example configuration:

```powershell
Copy-Item config\db.properties.example config\db.properties
notepad config\db.properties
```

Set the values to match your PostgreSQL installation:

```properties
db.url=jdbc:postgresql://localhost:5432/smart_timetable
db.user=postgres
db.password=YOUR_POSTGRES_PASSWORD
institution.name=Your College Name
```

Save the file. `config/db.properties` is intentionally excluded from Git because it contains your local database password. Keep `config/db.properties.example` in the repository with a placeholder password only.

### 3. Start the app

If Maven is available as `mvn` in your terminal, run:

```powershell
mvn clean javafx:run
```

If Maven is installed at `D:\apache-maven-3.10.3`, use its full path:

```powershell
& "D:\apache-maven-3.10.3\bin\mvn.cmd" clean javafx:run
```

Run the command from the folder containing `pom.xml`. The first run may take a little while while Maven downloads dependencies. When the database has no administrator account, the app asks you to create one. Sample data is not loaded automatically.

## Database setup details

The application creates the `smart_timetable_app` schema and its tables on startup if they do not exist. The SQL scripts are also available in `sql/`:

1. `01_create_schema.sql` creates the application schema.
2. `02_create_tables.sql` creates the tables.

In pgAdmin, select the `smart_timetable` database, open **Tools → Query Tool**, then open and run the scripts in order. The first two scripts are safe to run when the app has already created the schema and tables. The sample-data script inserts demo records and should be skipped for an empty production setup.

## First steps in the app

1. Create your administrator account when prompted.
2. Add professors, subjects, rooms, semesters, and sections.
3. Choose each semester's shift. Set or change the shift for a section on the Semesters & Sections screen when it differs from the semester default.
4. Add batches for sections with lab groups, then enter professor preferences and any manual teaching assignments.
5. Generate the timetable. Review the report and timetable views, then export PDF or Excel reports as needed.

## Build and tests

Build the app without launching it:

```powershell
mvn clean package
```

Run the automated tests:

```powershell
mvn test
```

Use the full Maven path in these commands if `mvn` is not on your PATH.

## Project structure

```text
config/                 Example database connection settings
sql/                    Schema, table, and optional demo-data scripts
src/main/java/          JavaFX screens, services, database access, scheduler, and exporters
src/main/resources/     App styles and database bootstrap scripts
src/test/java/          Automated tests
pom.xml                 Maven dependencies and build settings
```

## Troubleshooting

- **`mvn` is not recognized:** use the full path to `mvn.cmd`, or add Maven's `bin` folder to your Windows PATH.
- **PostgreSQL connection or password error:** check that the PostgreSQL service is running and verify `db.url`, `db.user`, and `db.password` in `config/db.properties`.
- **Database does not exist:** create the database named in `db.url` in pgAdmin first.
- **Permission denied while creating the schema:** connect with a PostgreSQL user that can create schemas in that database, or run the first two SQL scripts in pgAdmin using an authorized account.
- **JavaFX runtime components are missing:** launch with `mvn javafx:run` rather than running the JAR directly.
- **No timetable was found:** read the generator report. It distinguishes proven constraint conflicts from a search that reached its time or node limit. Review preferences, assignments, room availability/capacity, and professor workloads.

## Security notes

Do not commit `config/db.properties`, real database passwords, or real professor credentials. The repository's example settings use a placeholder password. Change any demo credentials before using sample data outside local testing.
