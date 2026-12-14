# 🏨 HostelHub – Smart Hostel Management System

HostelHub is a **Java 21 command-line hostel management application** developed as a second-year software engineering project. It provides a centralized system for managing student records, hostel rooms, room allocations, roommate coordination, complaints, and leave requests.

The application uses **MySQL for data storage, JDBC for database connectivity, and a terminal-based interface** for student and administrator operations.

## ✨ Features

### 1. Student Portal
- Student registration and login.
- Profile update and password change.
- Browse available rooms with hostel, room-type, and availability filters.
- Submit, cancel, and track room allocation requests.
- Vacate allocated rooms and request room changes.
- Submit complaints and track complaint status.
- Get HarmonyMatch roommate suggestions.
- Send and manage roommate requests.
- Apply for leave, view leave history, cancel pending requests, and record actual returns.

### 2. Admin Portal
- Secure first-administrator setup and login.
- Search, update, and deactivate student accounts.
- Assign student hostel eligibility.
- Create, update, and manage hostels and rooms.
- Review allocation requests and maintain allocation history.
- Manage complaints, responses, and status updates.
- Approve or reject room-change requests.
- Review, approve, and reject leave requests with remarks.
- Track approved and overdue leaves.
- Record student return dates.
- View dashboard statistics and reports.
- Access multithreading demonstrations.

### 3. Hostel Separation
- Supports `BOYS`, `GIRLS`, and `ANY` hostel eligibility policies.
- Checks student eligibility during room allocation and room-change operations.
- Applies eligibility rules to HarmonyMatch suggestions and roommate requests.
- Prevents incompatible hostel assignments through application-level validation.

### 4. HarmonyMatch – Roommate Compatibility

HarmonyMatch is a rule-based roommate matching system that compares five lifestyle preferences:

- Sleep schedule
- Study habits
- Wake-up time
- Cleanliness
- Noise preference

**Compatibility scoring:**
- Exact preference match: 100%.
- Adjacent preference: 50%.
- Opposite preference: 0%.

The system calculates normalized compatibility using configured preference weights and displays individual parameter scores along with an overall compatibility category.

Roommate requests support mutual acceptance:
- Sending a request records the sender's consent.
- The receiver must accept before the request becomes accepted.
- Database constraints and transactions prevent duplicate pending roommate pairs.
- Sending a roommate request does not automatically allocate a room.

### 5. Room Allocation and Transaction Management

- Allocation requests and decisions use JDBC transactions and `SELECT ... FOR UPDATE`.
- Database constraints prevent a student from holding multiple pending or approved allocations.
- Room capacity is rechecked while locking the corresponding room row.
- Room-change approval locks the student and requested room, validates capacity, updates the allocation, and records history in a transaction.
- Superseded pending room-change requests are rejected.

These operations help maintain data consistency when multiple users perform allocation-related operations.

### 6. Leave Management

- Students can apply for leave and view their leave history.
- Students can cancel pending leave requests.
- Administrators can approve or reject requests with remarks.
- Approved and overdue leaves can be tracked.
- Actual student return dates can be recorded.

### 7. Stream API Analytics

Implemented through `ReportService` using the Java Stream API.

Reports include:
- Hostel occupancy summaries.
- Students grouped by hostel.
- Complaints grouped by status.
- Leave and overdue leave analytics.

Java Stream operations used include:

`stream()`, `filter()`, `map()`, `sorted()`, `distinct()`, and `Collectors.groupingBy()`.

### 8. Generics and CSV File Handling

- Generic `Repository<T, ID>` interface implemented by `LeaveDao`.
- CSV student import with row validation and duplicate checking.
- CSV export for students, allocations, complaints, hostel occupancy, and leave records.
- Uses `BufferedReader`, `BufferedWriter`, and try-with-resources for file handling.

### 9. Multithreading and Concurrency

The application includes three concurrency demonstrations:

- **Synchronized capacity demonstration:** Two threads compete for the last available bed.
- **Producer-consumer queue:** A bounded queue uses `wait()` and `notifyAll()` for thread coordination.
- **ExecutorService demonstration:** Uses `Callable` and `Future` to execute tasks and retrieve results.

Real allocation operations additionally use database transactions and row-level locks to protect against concurrent operations from multiple application instances.

## 🛠️ Technology and Architecture

| Technology | Purpose |
|---|---|
| Java 21 | Core application development |
| MySQL 8 | Database management |
| JDBC | Database connectivity |
| MySQL Connector/J | MySQL driver |
| Maven | Build and dependency management |
| JUnit 5 | Unit testing |
| Java Collections | Data management |
| Java Stream API | Reports and analytics |
| Multithreading | Concurrent operations |

### Application Architecture

HostelHub follows a layered architecture:

`CLI → Service → DAO / Repository → JDBC → MySQL`

- **Model:** Contains domain records and application entities.
- **Config:** Loads database configuration and manages connections.
- **DAO:** Handles SQL queries and prepared-statement database operations.
- **Repository:** Provides a generic repository abstraction.
- **Service:** Contains business logic, validation, and HarmonyMatch scoring.
- **UI:** Provides student and administrator console menus.
- **Concurrency:** Contains synchronization and producer-consumer demonstrations.
- **Util:** Contains password hashing and CSV import/export utilities.

## 📋 Prerequisites

Make sure the following are installed:

- Java Development Kit (JDK) 21.
- MySQL 8.
- MySQL Workbench (recommended for database setup).
- MySQL Connector/J 9.5.0.
- VS Code, IntelliJ IDEA, or Eclipse.

Maven 3.9 or newer can be used for Maven-based builds and testing.

## ⚙️ Database Setup

### 1. Start MySQL

Start your MySQL Server and open MySQL Workbench.

### 2. Execute the Database Schema

Open and execute:

`database/schema.sql`

The schema script creates:
- `hostelhub_db` database.
- Required tables and relationships.
- Primary keys, foreign keys, indexes, and constraints.
- Sample hostel and room records.

The schema includes both database structure and sample data, so a separate seed file is not required.

**Important:** If you already have an older database containing records, take a backup and inspect the schema script before executing it. Do not assume that running the complete schema against an existing database will preserve all existing data.

### 3. Configure Database Credentials

Navigate to:

`src/main/resources/`

Copy:

`db.properties.example`

to:

`db.properties`

Configure your local MySQL credentials:

```properties
db.url=jdbc:mysql://localhost:3306/hostelhub_db?serverTimezone=UTC
db.user=root
db.password=YOUR_MYSQL_PASSWORD
```

Alternatively, configure these environment variables:

- `HOSTELHUB_DB_URL`
- `HOSTELHUB_DB_USER`
- `HOSTELHUB_DB_PASSWORD`

**Security note:** Never upload your actual `db.properties` file or database password to GitHub. Keep the local credentials file excluded through `.gitignore`.

### 4. Verify MySQL Connector/J

Ensure the MySQL Connector/J JAR is available inside the project:

`lib/mysql-connector-j-9.5.0.jar`

This library is required for JDBC connectivity.

## 🚀 Build and Run

### 1. Clone the Repository

```bash
git clone YOUR_GITHUB_REPOSITORY_URL
```

### 2. Open the Project

Open the extracted HostelHub project in VS Code, IntelliJ IDEA, or Eclipse.

For VS Code, open the integrated terminal in the project root directory.

### 3. Compile the Project

Ensure that the Java source files have been compiled into:

`target/classes`

If the project has not already been compiled, build it using your configured Java build setup before executing the application.

### 4. Set Up the First Administrator

After configuring MySQL and compiling the project, open the terminal in the project root directory.

Execute the following command in Windows PowerShell:

```powershell
java -cp "target/classes;lib/mysql-connector-j-9.5.0.jar" com.hostelhub.Main --setup-admin
```

This command launches the initial administrator setup process.

- An initial administrator account is created in the MySQL `admins` table.
- The setup process displays the initial administrator username and password.
- The password is stored using salted PBKDF2 hashing.
- Keep the generated credentials secure because they are required to access the Admin Portal.
- Run the setup only when an initial administrator needs to be created in that database.

**Important:**
- The administrator account is stored in the MySQL database, not in the GitHub repository.
- Each developer using a separate local database must create their own initial administrator.
- Running the setup again with an existing username does not reset its password.
- Never commit administrator credentials to GitHub.

### 5. Run the Application

After successful administrator setup, execute:

```powershell
java -cp "target/classes;lib/mysql-connector-j-9.5.0.jar" com.hostelhub.Main
```

The HostelHub main menu will appear in the terminal.

- Students can register and log in through the Student Portal.
- Administrators can log in using the credentials created during the initial setup.
- Allocation requests remain pending until an administrator reviews and approves them.

**Note:** The above commands use Windows PowerShell classpath syntax. They assume that compiled classes are available in `target/classes` and the MySQL Connector/J JAR is available at the specified location.

## 🧪 Testing

Run the JUnit tests using Maven:

```powershell
mvn test
```

The test suite covers:

- Domain rules and validation.
- HarmonyMatch scoring and compatibility categories.
- Password hashing.
- Hostel eligibility and leave validation.
- Stream API reports.
- CSV import/export.
- Synchronized room-capacity handling.
- Bounded producer-consumer queue behavior.

### Database Integration Tests

Database workflow integration tests are guarded by the environment variable `HOSTELHUB_RUN_DB_TESTS=true` to prevent accidental modifications to an ordinary database.

Run them against a dedicated test database:

```powershell
$env:HOSTELHUB_RUN_DB_TESTS = "true"
mvn test
```

Unset the environment variable after testing.

**Warning:** Integration tests create and remove test fixtures. Do not run them against production data.

## 📁 Project Structure

```text
HostelHub/
│
├── database/
│   └── schema.sql
│
├── lib/
│   └── mysql-connector-j-9.5.0.jar
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/hostelhub/
│   │   │       ├── Main.java
│   │   │       ├── config/
│   │   │       ├── model/
│   │   │       ├── repository/
│   │   │       ├── dao/
│   │   │       ├── service/
│   │   │       ├── ui/
│   │   │       ├── concurrency/
│   │   │       └── util/
│   │   │
│   │   └── resources/
│   │       └── db.properties.example
│   │
│   └── test/
│       └── java/
│           └── com/hostelhub/
│               └── JUnit test files
│
├── target/
│   └── classes/
│
├── .gitignore
├── pom.xml
└── README.md
```

## 📚 Learning Outcomes

This project provides practical experience with:

- Object-Oriented Programming.
- Java Collections Framework and Generics.
- JDBC and relational database management.
- SQL constraints, relationships, and transactions.
- Exception handling and validation.
- Java Stream API.
- Multithreading and synchronization.
- File handling and CSV processing.
- Maven project management.
- Unit testing with JUnit 5.
- Layered application architecture.

## 🔍 Verification Status

The project has undergone Java source compilation and standalone smoke testing in the development workspace.

The development process reported 19 passing unit tests using the available test setup.

Maven packaging and MySQL-backed integration tests still need to be verified in an environment with Maven 3.9+ and MySQL 8 running.

---

**HostelHub – Making Hostel Management Smarter and Simpler.**
