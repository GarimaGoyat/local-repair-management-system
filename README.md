# Local Repair and Service Management System

A Java desktop application for customers to find local repair providers, submit service requests, and track bookings. Providers can process their requests, while administrators manage providers, categories, customers, bookings, and reports.

## Features

- Role-based sign-in for customers, service providers, and administrators.
- Customer and service provider self-registration using the existing PBKDF2 password-hashing flow.
- Search providers by category or keyword and check availability for a selected appointment time.
- Create bookings with provider-defined durations; weekly schedules, blocked dates, and active bookings are checked.
- Customer booking history, cancellation of pending requests, and text receipt generation.
- Provider request list, accept/reject actions, work status updates, earnings totals, and profile editing.
- Administrator dashboard, customer/provider/category management, all-bookings view, revenue summaries, and CSV export.
- MySQL persistence through JDBC DAOs and `PreparedStatement`.
- Application log, CSV report export, text receipts, and serialized receipt snapshots.
- JavaFX FXML screens and a shared blue-and-white stylesheet.

## Technology

- Java 21
- Maven
- JavaFX 21
- MySQL 8 and MySQL Connector/J
- JDBC, DAO pattern, and JUnit 5

## Requirements

1. Install a 64-bit JDK 21 and make sure `java -version` reports version 21.
2. Install Maven and confirm `mvn -version` uses the JDK 21 installation.
3. Install and start MySQL 8 locally (default host and port: `127.0.0.1:3306`).
4. Use a graphical Windows desktop session to launch the JavaFX application.

## Database setup

1. Open `database/database.sql` in MySQL Workbench.
2. Execute the script. It creates `local_repair_db`, the tables and constraints, five categories, a demo customer, a demo provider, and an administrator.
3. If this database was created before provider scheduling was added, execute `database/availability-migration.sql` once in MySQL Workbench. It adds provider durations, weekly availability, unavailable dates, and the booking lookup index without replacing existing data.
4. Keep `config/database.properties` unchanged and create `config/database.local.properties` for your local password:

   ```properties
   DB_PASSWORD=your_mysql_password
   ```

   The local override is ignored by Git and merged over the shared settings at startup. Do not add quotes around the password. Start the application from the project directory so the configuration files are found.

The schema uses restrictive foreign keys for user/provider/category records so deleting a referenced entity cannot remove booking history. A category can only be removed through the application when it has no providers or bookings.

## Run on Windows

Open PowerShell in the project directory and run:

```powershell
mvn clean javafx:run
```

To compile and run the unit tests:

```powershell
mvn clean test
```

## Demo accounts

These accounts are inserted by `database/database.sql`:

| Role | Email | Password |
|---|---|---|
| Administrator | `admin@localrepair.com` | `Admin@123` |
| Customer | `customer@localrepair.com` | `Customer@123` |
| Service Provider | `provider@localrepair.com` | `Provider@123` |

Change demo credentials before using the database for anything beyond a local demonstration. Passwords in the database are PBKDF2 hashes; the values above are the initial demo login passwords.

New customer or service provider accounts can be created from the sign-in screen. Provider registration collects the selected category, experience, price, and appointment duration, then opens the provider dashboard. Providers can configure weekly working hours and block specific dates from the Availability page. Administrators can also add and manage providers. Administrator accounts are seeded and are not available through public registration.

## Project layout

```text
database/
    database.sql
    availability-migration.sql
config/
    database.properties
src/main/java/com/localrepair/
    Main.java
    config/             Database configuration and connection
    dao/                JDBC data-access classes
    exception/          Application, validation, and database exceptions
    model/              User, provider, booking, category, and status models
    service/             Authentication, booking workflow, rules, and admin operations
    session/             Current signed-in user
    ui/                  JavaFX navigation and screen controllers
    util/                Validation, hashing, files, logging, and formatting
src/main/resources/
    config/              Fallback database properties
    css/                 JavaFX stylesheet
    fxml/                Login, registration, and dashboard layouts
src/test/java/            Business-rule, statistics, and password utility tests
logs/                     Runtime application log
reports/                  Generated CSV booking reports and receipts
```

## Booking status rules

```text
PENDING -> ACCEPTED -> IN_PROGRESS -> COMPLETED
PENDING -> REJECTED
PENDING -> CANCELLED
```

Only the assigned provider can process provider actions, and a customer can cancel only their own pending booking. Status writes compare against the expected current state to avoid overwriting a concurrent update.

## Testing and known limits

`mvn clean test` exercises booking-state rules, booking statistics/earnings, password hashing, and the seeded account hashes. These tests do not require a live MySQL server. The database-dependent screens and complete GUI workflow require MySQL configured as above; verify those workflows against your local database after setup. Public registration supports customers and service providers; the initial administrator is seeded by the SQL script, and public administrator registration is intentionally disabled.
