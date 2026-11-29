# NVP LEDGER

**Know your money. Own your decisions.**

NVP LEDGER is a personal finance and budget tracking web application. It lets signed-in users organise income and expenses, manage monthly category budgets, and review their financial activity in one place.

## Project overview

The application is a Java 17 and Spring Boot web application backed by Microsoft SQL Server. Spring MVC serves the HTML pages and JSON APIs; the browser interface uses HTML, CSS and vanilla JavaScript from Spring Boot's static resource directory.

The production interface uses the NVP LEDGER Deep Emerald visual identity. A separate `emerald-preview` page is an isolated design prototype and is not the production application.

## Features

- Public product landing page, registration and login.
- Session-based authentication and account-scoped data access.
- Dashboard with monthly income, expenses, net cash flow and budget remaining.
- Income-versus-expense chart with monthly, weekly and yearly views.
- Create, view, edit, filter and delete transactions.
- Create, view, edit and delete income or expense categories.
- Manage monthly budgets for expense categories and view spending progress and alert status.
- Persistent notifications and account notification preferences.
- Account profile, password and date-format preferences.
- Role-protected, read-only administrator account directory with totals, search, role filtering and pagination.
- Responsive layouts for desktop, tablet and mobile screens.

The dashboard's budget remaining value is the selected month's budget limits minus budget spending. It is not a bank account balance.

## Technology stack

| Area | Technology |
| --- | --- |
| Language | Java 17 |
| Backend | Spring Boot 4.1.2, Spring MVC |
| Persistence | Spring Data JPA and Hibernate |
| Database | Microsoft SQL Server and Microsoft JDBC Driver |
| Security | Spring Security, session authentication, CSRF protection, BCrypt password hashing |
| Frontend | HTML5, CSS3 and vanilla JavaScript served as Spring static resources |
| Tests | JUnit 5, Mockito and Spring Boot test support |
| Build | Maven Wrapper |

Bootstrap is listed in the original project plan, but the current `pom.xml` and production pages do not include a Bootstrap dependency. The interface is implemented with the project's own CSS. Manrope and Inter are requested from Google Fonts, with local font fallbacks in the stylesheets.

## Architecture

The backend follows a controller, service, repository and entity/DTO structure:

1. Controllers expose JSON REST endpoints and obtain identity from Spring Security's authenticated principal.
2. Services apply validation and business rules, including ownership checks.
3. Spring Data repositories perform database reads, writes and dashboard aggregation.
4. JPA entities map to SQL Server tables; request and response DTOs define the API boundary.
5. Spring Security protects application pages and APIs, and serves the static frontend from the same origin.

The frontend keeps page markup, styling and behavior separate. Shared authentication/CSRF handling is in `auth-api.js`; page-specific behavior is in `auth-pages.js`, `app.js`, `management.js`, `notifications.js`, `admin.js` and `site.js`.

## Database design

- **Database:** `NVPLedgerDB`
- **Core tables:** `Users`, `Categories`, `Transactions`, `Budgets`
- **Additional table:** `Notifications`, added by migration 06

Each user can own multiple categories, transactions, budgets and notifications. Transactions and budgets reference both a user and a category. Composite foreign keys ensure that the referenced category belongs to the same user as the financial record. The schema also constrains roles, category and transaction types, positive amounts, valid budget months, and unique email and budget-period identities. A separate script adds per-user category-name uniqueness.

The authenticated account, rather than a client-supplied user ID, is the ownership authority in the API. Backend owner-scoped repository operations and database foreign keys work together to isolate user data.

## Project structure

```text
.
|-- database/                         SQL Server setup, migrations and demo seed
|-- documentation/
|   |-- screenshots/                  Verified application screenshots
|   |-- Wireframes/                   Screen layouts
|   |-- Database-ERD.md               Database design reference
|   `-- Project-Plan.md                Project plan
|-- src/main/java/com/nvp/ledger/
|   |-- config/                        Security and password configuration
|   |-- controller/                    REST and account controllers
|   |-- dto/                           Validated requests and response records
|   |-- exception/                     Application errors and API handling
|   |-- model/                         JPA entities and enums
|   |-- repository/                    Spring Data repositories
|   `-- service/                       Business logic
|-- src/main/resources/
|   |-- application.properties         SQL Server connection and Hibernate settings
|   `-- static/                        Production pages, assets, CSS and JavaScript
|       `-- emerald-preview/           Isolated design prototype
|-- src/test/java/com/nvp/ledger/       Unit and integration tests
|-- mvnw, mvnw.cmd                     Maven Wrapper launchers
`-- pom.xml                            Maven build and dependencies
```

Production pages in `static/` include `index.html`, `login.html`, `register.html`, `app.html`, `transactions.html`, `budgets.html`, `categories.html`, `settings.html` and the ADMIN-only `admin.html`.

## Prerequisites

- JDK 17.
- Microsoft SQL Server reachable by the application. The checked-in application configuration currently targets `localhost:1433` and `NVPLedgerDB`.
- SQL Server Management Studio (SSMS) or another SQL Server client for the database scripts. The application login script uses SQLCMD variable syntax.
- PowerShell on Windows. Maven is not required separately because the repository includes `mvnw.cmd`.

## Installation and setup

### 1. Clone the repository

Clone the repository and open the cloned directory in PowerShell:

```powershell
git clone https://github.com/nvphahla/nvp-ledger.git
Set-Location .\nvp-ledger
```

### 2. Create and prepare SQL Server database

For a **new development/demo database**, run the following scripts in SSMS, in this order:

1. `database/01-create-database.sql` — creates `NVPLedgerDB` (one-time; it is not a reset script).
2. `database/NVPLedgerDB-CreateSchema.sql` — creates the core tables and constraints (one-time on an empty database).
3. `database/category-unique-name.sql` — adds the per-user category-name unique constraint.
4. `database/06-add-settings-notifications.sql` — adds account preferences, budget alert status and the Notifications table. Run before configuring table permissions or seeding.
5. `database/04-create-app-login.sql` — creates the SQL Server application login and database user. Run once, in SQLCMD mode, with the required SQLCMD variable supplied from a secure local input. Do not save a password in a script or commit it.
6. `database/05-configure-app-user.sql` — grants the application database user the narrow table permissions it needs. Requires the base tables and migration 06.
7. `database/08-seed-demo-data.sql` — optional demo data, run only in a designated development/demo database, under an authorized setup login. It creates two USER demo accounts and their separate November 2026 categories, transactions and budgets; it preserves existing accounts and requires the preceding schema, category constraint and migration.

The database creation, base schema and login-creation scripts are setup steps, not general-purpose rerunnable migrations. Do not run them against a database that already contains project or personal data. The category uniqueness, migration 06, permission and demo-seed scripts include guards/repeat-safety logic, but still review their comments and target database before use.

Other scripts are not part of the normal setup sequence:

- `database/02-verify-sql-server-connection.sql`, `database/03-verify-database-login.sql` and `database/VerifySchema.sql` are verification scripts.
- `database/09-cleanup-test-data.sql` is a destructive, state-specific cleanup script for a controlled local testing database. It verifies specific account IDs, identities and record counts before deleting data. It is not part of normal installation and must not be run against production or unrelated databases.

The initial ERD and project plan describe an earlier proposed design (including a different proposed database name). For setup, the current schema scripts and `application.properties` are authoritative: they use `NVPLedgerDB` and include the Notifications migration.

### 3. Configure the application connection

`src/main/resources/application.properties` uses:

- SQL Server URL: `jdbc:sqlserver://localhost:1433;databaseName=NVPLedgerDB;encrypt=true;trustServerCertificate=true`
- Database user: `nvp_ledger_app`
- Password environment variable: `NVP_LEDGER_DB_PASSWORD`
- Hibernate schema management: disabled (`ddl-auto=none`)

Set `NVP_LEDGER_DB_PASSWORD` in the local PowerShell process before starting the app. Substitute the password locally; do not put it in README, `application.properties`, source control, or a shared terminal transcript.

```powershell
$env:NVP_LEDGER_DB_PASSWORD = '<your local SQL Server application-login password>'
```

The default configuration trusts the SQL Server certificate for local development. For HTTPS production deployments, activate the `prod` profile and set `NVP_LEDGER_DB_HOST` and `NVP_LEDGER_DB_PASSWORD` (and optionally `NVP_LEDGER_DB_PORT`, `NVP_LEDGER_DB_NAME` and `NVP_LEDGER_DB_USERNAME`). The production profile sets `trustServerCertificate=false` so the SQL Server certificate is validated. Configure the server certificate and hostname to match the selected database host. No database schema is automatically created or migrated when the application starts.

For example, configure the production profile in the current PowerShell session before running the app:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'prod'
$env:NVP_LEDGER_DB_HOST = 'your-sql-server-host'
$env:NVP_LEDGER_DB_PASSWORD = '<your local SQL Server application-login password>'
```

The `prod` profile also sets the session cookie `Secure` flag. Local HTTP uses `Secure=false`; cookies remain `HttpOnly` and use `SameSite=Lax` in both profiles.

### 4. Build, test and run

From the repository root in PowerShell:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Open [http://localhost:8080/](http://localhost:8080/) for the public landing page. The database must be available, the schema/migration must be installed, and the environment variable must be set for the application to connect.

To run only the tests:

```powershell
.\mvnw.cmd test
```

## Authentication and security

- Registration is `POST /api/auth/register`. New accounts receive the `USER` role and are not automatically signed in.
- Login is handled by Spring Security at `POST /api/auth/login` using form-urlencoded `email` and `password` parameters. Successful and failed attempts receive JSON responses.
- Logout is `POST /api/auth/logout`; it invalidates the session and clears the session cookie.
- Authentication uses a server-side session. The frontend and APIs are same-origin, and browser requests preserve the session cookie.
- CSRF protection remains enabled. The frontend obtains a token from `GET /api/auth/csrf` and supplies it for state-changing requests.
- Successful password changes expire the signed-in user's registered sessions after the database transaction commits. The settings page then returns the user to login.
- A Content Security Policy limits scripts and API connections to the same origin and permits the existing Google Fonts hosts. Inline style attributes are allowed for the public landing page's static visual values; inline scripts remain blocked.
- Passwords are encoded with Spring Security's `BCryptPasswordEncoder`; hashes, not plaintext passwords, are stored.
- Database roles are `USER` and `ADMIN`. Registration cannot assign ADMIN. The admin page and `/api/admin/**` routes require ADMIN authorization.
- Financial and account operations resolve the signed-in user on the server. A user ID supplied by a client is not accepted as ownership authority.
- Admin account summaries do not include password hashes or financial records. The admin directory is read-only; it does not change roles or delete accounts.

## Application usage

### Dashboard

The authenticated overview shows the selected month's income, expenses, net cash flow and budget remaining, an income/expenses chart, budget progress and up to three recent transactions. Chart views are monthly (daily buckets), weekly (Monday through Sunday) and yearly (monthly buckets); the selected summary month remains distinct from the chart grouping. Add Transaction creates a transaction and refreshes the dashboard data.

### Transactions

The Transactions page supports listing, adding, editing, deleting and filtering the signed-in user's income and expense entries. Filters include date range, category and amount bounds. Transaction categories must belong to the account and match the transaction type.

### Categories

Users can create, view, rename and delete their own income and expense categories. Categories already referenced by financial records are subject to database referential-integrity constraints.

### Budgets

Users can create, view, update and delete monthly budgets for expense categories. Budget spending and remaining amounts are calculated for the selected period. Alert states are NORMAL below 80%, WARNING from 80% to below 100%, and EXCEEDED at 100% or higher.

### Settings

The Settings page supports viewing/updating account profile information, changing the password, and updating supported notification and date-format preferences.

### Notifications and administration

The notification panel displays the signed-in user's inbox and supports marking an item or all items as read. An ADMIN can open the account directory to review safe account summaries, search/filter accounts and move through pages. Ordinary USER accounts are denied access by backend authorization.

## Demo data

`database/08-seed-demo-data.sql` is an optional, repeat-safe SQL Server seed for a designated demo database. It seeds two separate USER accounts with separately owned categories, income/expense transactions and November 2026 monthly budgets. Its transaction and budget collision checks reject conflicting records rather than overwriting them. It does not create a demo ADMIN; use an existing authorized ADMIN account to demonstrate the administrator area.

The script contains BCrypt hashes generated with the application's password encoder, not plaintext passwords. Local demo sign-in details belong in `database/demo-credentials.local.txt`, which `.gitignore` excludes. That private file is not part of a normal clone and must be obtained through the project's authorized local setup process. Do not add its contents to source control or this README. The seed script has already been executed successfully in the development database.

## Testing

Run the complete suite with:

```powershell
.\mvnw.cmd test
```

The test source includes Mockito/JUnit service tests for accounts, categories, transactions, budgets, dashboard calculations and notifications, plus Spring Boot tests for application startup, dashboard/security behavior and an admin-user repository integration case. The Spring Boot integration tests use the configured SQL Server connection, so SQL Server, the expected schema/migration and the database password environment variable must be available for the complete suite. A successful unit-test-only run does not replace browser or database verification.

The repository does not include a dedicated JavaScript test runner. The frontend is plain JavaScript and can be syntax-checked with a locally installed JavaScript runtime when needed; that runtime is not a project build dependency.

## Screenshots

The following screenshots show the production application with demonstration data:

### Dashboard

![Dashboard overview with monthly financial summary and chart](documentation/screenshots/dashboard.png)

### Dashboard insights

![Dashboard chart and budget overview](documentation/screenshots/dashboard-insights.png)

### Transactions

![Transactions list with filters and sample records](documentation/screenshots/transactions.png)

### Budgets

![Monthly budgets with spending progress and alert status](documentation/screenshots/budgets.png)

### Categories

![Income and expense categories](documentation/screenshots/categories.png)

### Settings

![Account, password and preference settings](documentation/screenshots/settings.png)

### Admin management

![Admin account directory with role totals and search controls](documentation/screenshots/admin-management.png)

## Known limitations and future improvements

- Login-attempt throttling is not implemented. A process-local limiter would reset on restart and would not coordinate multiple application instances; use a shared rate limiter or deployment gateway before public multi-instance deployment.
- Duplicate registration currently returns a conflict response for an email that is already in use, which can reveal account existence. A neutral registration flow should be designed together with email verification or account recovery so it does not falsely imply that an account was created.
- Production cookie flags and SQL Server certificate validation are configured by the `prod` profile, but production HTTPS and certificate behavior still need deployment verification.
- The current production pages do not include a separate Reports/Insights screen or the proposed spending-by-category chart described in the early wireframes.
- The administrator feature is a read-only registered-account directory, not the broader usage-statistics dashboard proposed in planning documentation.
- Google Fonts require network access; the CSS fallback fonts remain available if they cannot load.
- The seed script is for demo setup only and depends on a separate, private local credential handoff for signing into the seeded accounts.
- The project plan and wireframes are early design documents and include proposals that are not all part of the current implementation. Use the source code and current database scripts as the implementation reference.

Potential future work, after core requirements are accepted, includes a standalone reports/insights experience and additional automated frontend interaction tests.

## Project information

- **Project:** NVP LEDGER — Personal Budget and Finance Management System
- **Project type:** Individual software development project
- **Development window:** Four weeks, as recorded in the project plan
- **Repository build coordinates:** `com.nvp:nvp-ledger:0.0.1-SNAPSHOT`
