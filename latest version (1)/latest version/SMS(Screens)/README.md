# SMS Screens

This is the combined project. Run it from this folder; the one launcher is `src/main/java/app/Main.java`.

## Project layout

- `src/main/java/app`: application launcher.
- `src/main/java/view/auth`, `view/student`, `view/committee`: login/registration, student, and committee screens.
- `src/main/java/controller/auth`, `controller/student`, `controller/committee`: controllers for those screens.
- `src/main/java/model/domain/student` and `model/domain/committee`: domain data for each group's screens.
- `src/main/java/model/repository/student` and `model/repository/committee`: data access for each group's screens.
- `src/main/java/model/database`: database connection helpers.
- `src/main/java/view/shared`: shared interface pieces.
- `src/main/resources`: application resources and SQL schema references.
- `lib`: JDBC drivers; `.bin`: compiled class output.
- `team-originals`: untouched submitted project copies for reference.

## Dashboard options

The student menu opens Eligibility, Submit Application, Track Application, and View Feedback. The committee menu opens Advertise Scholarship, Verify Student Applications, Schedule Interview, and Conduct Interview. Menus do not show options for screens that were not supplied.

The active login, student, and committee repositories use MySQL Connector/J and connect to the same `sms_db` database through `model.database.DatabaseConnection`. Use one local database server at a time (native MySQL or XAMPP's database service) on port `3306`. Import `src/main/resources/database/schema.sql` before running database-backed screens. The schema seeds shared category and program-level lookup tables; both student and committee forms load the identical program choices (`BS`, `MS`, `MPhil`, `Associate Degree`, `PhD`) from the same catalog. This local workspace defaults to the restricted `sms_app` MySQL account. Override its URL/user/password with `SMS_DB_URL`, `SMS_DB_USER`, `SMS_DB_PASSWORD` or the matching `sms.db.*` Java system properties when using another local database setup.

The committee's interview assessment form stores private assessment notes and separate optional student-facing remarks. Published remarks are saved through the `feedback` table and shown on the student's View Feedback screen; the application does not send email. Database constraints also reject duplicate student/scholarship applications, missing scholarship category/program references, out-of-range scores, and more than one award per student. Interview slot overlap is checked when the schedule is saved.

Students may submit at most one application per scholarship category. A student eligible for both categories may submit one Need-Based and one Merit-Based application. The normalized `student_category_submissions` relation enforces this in MySQL. For an existing database, apply `src/main/resources/database/migrations/2026-12-19_one_application_per_category.sql` once before running the updated application; the migration preserves existing application rows and backfills their category links.

Upload rules are consistent across student evidence screens: accept PDF or DOCX, prefer PDF for official/scanned evidence, and limit each file to 5 MB. An application may include up to 20 MB total. Scholarship posters accept PDF, JPG/JPEG, or PNG, up to 5 MB. The chooser and controller both enforce these checks.

`schema.sql` is the current source of truth. It uses `CREATE TABLE IF NOT EXISTS`; rerunning it does not migrate tables from an older schema. If `sms_db` was already created from a previous version, stop before importing and migrate or recreate it deliberately so existing data is not lost.

The teammate source files were copied into the matching category folders, and the student package/import references were updated to match their new locations. Their original folders remain unchanged in `team-originals`.
