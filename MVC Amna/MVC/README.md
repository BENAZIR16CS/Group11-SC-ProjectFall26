# MVC Screens

This is a separate MVC project folder. It does not modify the original `Screens` folder.

## Folder layout

- `src/sms/common/` contains the shared theme, fixed screen dimensions, base View class, centered navbar, sidebar, date picker, and screen navigation.
- `src/sms/database/` contains the JDBC connection check and repositories that save and load screen records.
- `src/sms/domain/` contains project data classes used by more than one use case.
- `database/` contains the MariaDB schema; `lib/` contains the JDBC driver required to connect Java to XAMPP's MariaDB server.
- `src/sms/advertise/` contains the Advertise Scholarship View, Controller, and entry point.
- `src/sms/verify/` contains the Verify Applications View, Controller, and entry point.
- `src/sms/schedule/` contains the Schedule Interviews View, Controller, and entry point.
- `src/sms/conduct/` contains the Conduct Interviews View, Controller, and entry point.

Each View extends `SmsBaseScreenTemplate`, so screens inherit the same window setup, navbar, sidebar, spacing, and component helpers. The navbar and sidebar use different navy shades. Profile is not in the menu. The shared sidebar can navigate between Advertise, Verify, Schedule, and Conduct.

## MVC responsibilities

- A **View** builds the Swing UI, gathers field values, and displays inline messages.
- A **Controller** receives screen actions, calls domain checks, and coordinates saving.
- A **Domain** class stores project data and applies business rules, such as checking document decisions and allocating interview slots.
- A **Repository** reads and writes database records; it keeps database safeguards such as transaction handling and detecting rows that changed since they were loaded.
- Shared UI components and dimensions live in `sms.common`.

The verification screen loads applications and document filenames from MariaDB and requires a status for every listed document. Verification is allowed only when every document is marked Verified. Returning an application requires at least one document marked Needs Correction and a reviewer note. The application lifecycle is stored on `applications`; the committee decision and reason are saved as a `feedback` row. Validation messages are inline; only the final Verify action asks for confirmation.

Advertisements, application/document reviews, interview schedules, and interview assessments are read from and saved to MariaDB through repositories. Interview status belongs only to `interviews`, and does not overwrite the application's lifecycle status. Application CGPA, family income, monthly bills, sibling count, and orphan choice are application-time snapshots. File fields store a path; the project does not copy uploaded files into the database. The student application-entry screen and authentication/session are not part of this MVC set yet, so the committee screens show database rows only and may be empty until those records exist. Committee IDs are left `NULL` temporarily because the current screens have no signed-in user/session value to save; authentication should supply them later.

The schedule screen takes a date, start/end times, and an optional break. Confirm allocates fixed 15-minute slots to verified applications in order. Change unlocks the window fields, and Save writes the allocation to MariaDB with an inline confirmation.

The conduct screen lists database-backed scheduled interviews. Ending the meeting opens the assessment form. Scores are limited to 0–10, notes cannot contain only digits, absent applicants receive zero scores, and the roster displays the calculated average and saved status. Selection notices remain a demo summary; no email is sent.

## Database setup and run

The local XAMPP database is `sms_db`. Its tables have been created; an empty set of rows is expected until applications are added. For a fresh teammate database, import [`database/sms_schema.sql`](database/sms_schema.sql) from phpMyAdmin. The schema does not delete rows, and `CREATE TABLE IF NOT EXISTS` will not alter a table that was created from an older schema draft. The optional [`database/demo_data.sql`](database/demo_data.sql) provides fictional records for local workflow practice.

`DatabaseConnection` defaults to `jdbc:mariadb://localhost:3306/sms_db`, user `root`, and an empty password. Use `SMS_DB_URL`, `SMS_DB_USER`, and `SMS_DB_PASSWORD` environment variables if your local connection differs. The database name can differ per teammate without changing source code.

The MariaDB Connector/J driver is included in `lib/`. MariaDB documents Connector/J as its JDBC driver and supports adding the JAR to the Java classpath. [MariaDB Connector/J guide](https://mariadb.com/docs/connectors/connectors-quickstart-guides/mariadb-connector-j-guide)

From the `MVC Screens` folder, compile and check the database connection:

```sh
javac -cp "lib/mariadb-java-client-3.5.7.jar" -d out $(find src -name '*.java')
java -cp "out:lib/mariadb-java-client-3.5.7.jar" sms.database.DatabaseSetupCheck
```

Then start one use case with the same classpath, for example:

```sh
java -cp "out:lib/mariadb-java-client-3.5.7.jar" sms.advertise.Main
```

## Start the other screens

After compiling once with the JDBC classpath above, replace the main class to start a different use case:

```sh
java -cp "out:lib/mariadb-java-client-3.5.7.jar" sms.verify.Main
java -cp "out:lib/mariadb-java-client-3.5.7.jar" sms.schedule.Main
java -cp "out:lib/mariadb-java-client-3.5.7.jar" sms.conduct.Main
```
