# Database setup

The shared database name is `sms_db`. The SQL script creates the normalized tables for the current scholarship workflows. It uses MariaDB syntax supported by the XAMPP server in this project.

## Import the schema

1. Start **MySQL Database** in the XAMPP control panel.
2. Open `http://localhost/phpmyadmin` and select `sms_db` in the left panel.
3. Open the **Import** tab, choose `sms_schema.sql` from this folder, then choose **Import** at the bottom.
4. The Structure tab should list the tables. The script does not erase existing records.

To try the whole committee workflow before the student application screen is available, optionally import `demo_data.sql` after the schema. It adds fictional `Submitted` applications with application-level academic/financial snapshots and unreviewed sample document paths; it does not create usable login credentials or mark interviews as completed. Skip this file when using real project data.

## Update an existing database

If `sms_db` was created from the earlier project schema, importing `sms_schema.sql` again will not modify its existing tables. First export a backup in phpMyAdmin, then test `migrations/2026-12-09_merge_updated_schema.sql` against a separate copy of the database. This one-time migration moves CGPA, household income, and orphan status to application snapshots, copies old reviewer notes into `feedback`, separates application lifecycle status from interview status, and removes the old duplicate columns. Do not run it twice or on a fresh database. Check the resulting tables and records before applying it to the database you use for the screens.

For a new teammate database, import only `sms_schema.sql`; it already contains the merged target structure.

## JDBC connection values

`sms.common.DatabaseConnection` reads these settings in this order: Java system property, environment variable, then default.

| Setting | Environment variable | Default |
| --- | --- | --- |
| `sms.db.url` | `SMS_DB_URL` | `jdbc:mariadb://localhost:3306/sms_db` |
| `sms.db.user` | `SMS_DB_USER` | `root` |
| `sms.db.password` | `SMS_DB_PASSWORD` | empty (XAMPP default) |

If a teammate names their local database differently, create/select that database before importing the schema and set `SMS_DB_URL` to its name; the Java code does not need editing. For example: `jdbc:mariadb://localhost:3306/another_db`.

## JDBC driver

Java needs the MariaDB JDBC driver on its classpath. The `mariadb-java-client-3.5.7.jar` driver is included in `MVC Screens/lib/`; it is separate from XAMPP's MariaDB server.

```sh
mkdir -p lib
javac -cp "lib/mariadb-java-client-3.5.7.jar" -d out $(find src -name '*.java')
java -cp "out:lib/mariadb-java-client-3.5.7.jar" sms.advertise.Main
```

The existing advertisement, verification, scheduling, and conduct controllers now use repository classes to read and write MariaDB records. The next project phase can connect the student application-entry and authentication flows so committee records arrive through the full user interface.
