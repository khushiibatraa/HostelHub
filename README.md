# HostelHub

HostelHub is a Java 25 command-line hostel management application for a second-year software engineering project. Student and operational data is stored in MySQL through JDBC; the UI is a terminal menu.

## Features

- Student registration, login, profile update, password change, complaint submission/tracking, allocation request/cancellation/vacating, and room-change request tracking.
- Admin login with secure first-admin setup; student search/update/deactivation; hostel and room CRUD; allocation decisions/history; complaint status and response; room-change approval/rejection; dashboard statistics and reports.
- Room listings show capacity and occupancy and support hostel, room-type, and availability filters.
- HarmonyMatch rule-based scoring compares five lifestyle preferences. Exact matches score 100%, adjacent preferences 50%, and opposite preferences 0%; the weighted result is normalized over the configured 85% of applicable weights.
- Roommate suggestions show individual parameter scores and the normalized compatibility category. Sending a request records the sender's consent; the receiver must accept before its status becomes accepted. A database constraint and transaction prevent duplicate pending pairs. Requests do not allocate rooms.
- Allocation requests and decisions use JDBC transactions and `SELECT ... FOR UPDATE`. A unique generated database key ensures a student cannot hold multiple pending/approved allocations. Approval rechecks room capacity while locking its room row.
- Room-change approval locks the student and requested room, checks capacity, moves the existing allocation in one transaction, records history, and rejects superseded pending changes.
- A synchronized two-thread last-bed demonstration, a bounded producer-consumer queue using `wait()`/`notifyAll()`, and an ExecutorService/Callable/Future demonstration.
- JUnit tests for HarmonyMatch scoring, normalized compatibility categories, the synchronized capacity race, and the bounded queue.

## Technology and architecture

- Java 25, Maven, MySQL 8, JDBC, MySQL Connector/J, JUnit 5.
- CLI → service validation/business rules → DAO prepared statements → JDBC transactions → MySQL.
- `model` contains domain records; `config` loads database settings; `dao` owns SQL; `service` owns validation/scoring; `ui` owns console menus; `concurrency` contains the academic demonstrations; `util` contains password hashing.

## Prerequisites

- Java 25
- Maven 3.9 or newer
- MySQL 8

## Database setup

1. Start MySQL.
2. Run `database/schema.sql` using an account permitted to create a database and tables. It creates `hostelhub_db`, keys/constraints, sample hostels, and sample rooms.
3. Copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties` and set the local MySQL URL, username, and password. This local file is listed in `.gitignore`. Or set `HOSTELHUB_DB_URL`, `HOSTELHUB_DB_USER`, and `HOSTELHUB_DB_PASSWORD`.
4. Create the first administrator interactively:

```powershell
mvn clean package
mvn exec:java -Dexec.args="--setup-admin"
```

Choose an admin username and password with at least 12 characters. The password is PBKDF2 salted and is not hardcoded. Running setup again with an existing username does not reset it.

## Build and run

```powershell
mvn clean package
mvn exec:java -Dexec.mainClass="com.hostelhub.Main"
```

Register a student from **Student Portal**. In room listings, blank filters mean “all”; enter `y` for availability-only. Allocation requests remain pending until an admin approves them.

## Tests

```powershell
mvn test
```

The included JUnit tests exercise HarmonyMatch, password hashing, occupancy rules, and concurrency. Database workflow tests cover duplicate registration/login, allocation approval and capacity races, mutual roommate acceptance, complaint updates, and room changes. They are disabled by default to avoid writing into an ordinary database. After setting up a disposable MySQL database and `db.properties`, run:

```powershell
$env:HOSTELHUB_RUN_DB_TESTS = "true"
mvn test
```

Unset the variable after the test run. Integration tests create and remove fixtures in `hostelhub_db`; use a dedicated test database, not production data.

## Concurrency demonstrations

From the admin dashboard, choose **Multithreading demonstration** to start two `Runnable` threads together against one shared bed. Its synchronized method is the in-process critical section. Real allocation also uses database row locks and transaction rollback/commit, which protect against other JVM instances.

Choose **Producer-consumer / Executor demonstration** to process tasks through a bounded queue. The producer and consumer coordinate with `wait()` and `notifyAll()`. A report task is submitted to an `ExecutorService`; the program retrieves its `Future` result and shuts down the executor.

## Project tree

```text
database/schema.sql
src/main/java/com/hostelhub/Main.java
src/main/java/com/hostelhub/config/       JDBC configuration
src/main/java/com/hostelhub/model/        domain records
src/main/java/com/hostelhub/dao/          prepared-statement persistence
src/main/java/com/hostelhub/service/      validations and HarmonyMatch
src/main/java/com/hostelhub/ui/           CLI menus
src/main/java/com/hostelhub/concurrency/  synchronization examples
src/main/java/com/hostelhub/util/         password hashing
src/test/java/com/hostelhub/              JUnit tests
```

## Verification status

Java 25 production and test-source compilation succeeds. The default test suite passed 7 tests; 7 database integration tests were skipped because they are disabled by default and require a disposable MySQL database.
## Typical Application Workflow

HostelHub follows a simple workflow for students and administrators:

### Student Workflow
1. Register using personal and academic details.
2. Log in to access the student dashboard.
3. Browse available hostels and rooms.
4. Submit a room allocation request.
5. Track allocation status and manage room-related requests.
6. Use HarmonyMatch to explore compatible roommates.
7. Submit complaints and track their progress.

### Administrator Workflow
1. Log in using administrator credentials.
2. View dashboard statistics and reports.
3. Manage student records, hostels, and rooms.
4. Review and process room allocation requests.
5. Handle complaints and room-change requests.
6. Monitor hostel occupancy and room availability.

All operations follow the application's service and DAO architecture, with MySQL handling persistent data storage.