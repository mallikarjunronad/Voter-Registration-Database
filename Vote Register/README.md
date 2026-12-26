# Voter Registration Database

**Domain:** Government and Public Services  
**Type:** College Mini Project (Plain Java 17+ + JDBC + MySQL 8 + Maven)

A clean, easy-to-explain console application split into separate **`backend/`** (JDBC, DAO, Model, Service, Config) and **`frontend/`** (`Scanner`-based Console Menu UI) Maven modules.

---

## Project Structure

```text
.
├── pom.xml                                # Root multi-module Maven config
├── schema.sql                             # Creates voter_db tables, FKs, indexes & 18+ triggers
├── sample_data.sql                        # Seeds 3 constituencies, 5 polling booths, 10 voters
├── backend/
│   ├── pom.xml                            # Depends on com.mysql:mysql-connector-j
│   └── src/main/
│       ├── resources/
│       │   └── db.properties              # JDBC URL, username, password
│       └── java/com/voterdb/
│           ├── config/
│           │   └── DBConnection.java      # Reads DB_URL/DB_USER/DB_PASSWORD or db.properties
│           ├── model/
│           │   ├── Constituency.java
│           │   ├── PollingBooth.java
│           │   └── Voter.java
│           ├── dao/
│           │   ├── ConstituencyDAO.java   # JDBC CRUD for constituencies
│           │   ├── PollingBoothDAO.java   # JDBC CRUD for polling_booths
│           │   └── VoterDAO.java          # JDBC CRUD, search, filters & SQL reports
│           ├── service/
│           │   └── VoterService.java      # Business rules (18+ age, booth capacity, FK errors)
│           └── util/
│               ├── InputValidator.java
│               └── ValidationException.java
└── frontend/
    ├── pom.xml                            # Depends on backend + exec-maven-plugin
    └── src/main/java/com/voterdb/ui/
        ├── MainMenu.java                  # Console menu entry point (Scanner)
        └── ConsoleHelper.java             # Safe input parsing & table formatting
```

---

## Database Schema (`voter_db`)

1. **`constituencies`**: `constituency_id` (PK), `name` (UNIQUE NOT NULL), `district`, `state`
2. **`polling_booths`**: `booth_id` (PK), `booth_name`, `location`, `constituency_id` (FK -> `constituencies`, **`ON DELETE RESTRICT`**), `capacity` (`CHECK > 0`)
3. **`voters`**: `voter_id` (PK), `voter_card_no` (UNIQUE NOT NULL), `full_name`, `dob`, `gender` (`ENUM`), `address`, `phone`, `constituency_id` (FK -> `constituencies`, **`ON DELETE RESTRICT`**), `booth_id` (FK -> `polling_booths`, **`ON DELETE SET NULL`**), `registered_on` (`DEFAULT (CURRENT_DATE)`), `status` (`ENUM('Active','Inactive') DEFAULT 'Active'`)

> **Why triggers for the 18+ check?**  
> MySQL 8 rejects non-deterministic functions like `CURDATE()` inside a `CHECK` constraint (`ERROR 3814`). Therefore, `schema.sql` enforces the 18+ rule dynamically with `BEFORE INSERT` and `BEFORE UPDATE` triggers (`trg_voters_age_check_insert` / `trg_voters_age_check_update`), **and** `InputValidator.validateAge18OrOlder(...)` validates it in Java before hitting the database.

---

## Setup Instructions

### 1. Load the Database in MySQL 8
Run in PowerShell (or execute both files in MySQL Workbench):

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < schema.sql
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < sample_data.sql
```
*(In PowerShell 5.1, if `<` redirection is blocked, use `Get-Content schema.sql | & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p` or run inside MySQL CLI with `source schema.sql;` and `source sample_data.sql;`.)*

### 2. Configure Database Credentials
Either edit [db.properties](backend/src/main/resources/db.properties):

```properties
db.url=jdbc:mysql://localhost:3306/voter_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=root
db.password=YOUR_MYSQL_PASSWORD
```

Or override with environment variables (takes priority over `db.properties`):

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/voter_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USER = "root"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
```

### 3. Build & Run (Option A: Instant CMD Scripts — No Maven Required)
This repo includes Windows Command Prompt scripts that automatically use your local `mysql-connector-j-9.1.0.jar` from `%USERPROFILE%\.m2`:

```cmd
setup_db.bat
run.bat
```

### 4. Build & Run (Option B: Maven)
> Note: Maven (`mvn`) was not detected in `PATH` on this machine. Install Apache Maven (3.9+) and add its `bin/` folder to `PATH`, then run:

```powershell
mvn clean install
mvn -pl frontend exec:java
```

---

## College Demo Checklist

1. **View Seeded Data:** Open *Main Menu -> 1/2/3 -> View All* to show 3 constituencies, 5 polling booths, and 10 voters.
2. **18+ Age Validation:** Try registering a voter with DOB `2012-01-01` -> rejected by Java validation (`ValidationException`). Try inserting directly in MySQL -> rejected by `trg_voters_age_check_insert`.
3. **Duplicate Card Number Protection:** Try registering `IND-KA-1001` again -> friendly validation message from `UNIQUE` constraint.
4. **`ON DELETE RESTRICT` Demo:** Try deleting Constituency ID `1` -> blocked cleanly because booths/voters still belong to it.
5. **`ON DELETE SET NULL` Demo:** Delete a Polling Booth (or add a temporary booth + voter first) -> then check *Voters -> 7. View Voters Without Assigned Booth* to see `booth_id = NULL` while the voter record stays intact.
6. **SQL Reports:** Open *Main Menu -> 4. Reports & Statistics* to show `GROUP BY` constituency totals, booth utilization vs capacity, gender breakdown, and active/inactive counts.
