# CleanSpot

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/Database-MySQL-4479A1?logo=mysql&logoColor=white)
![Tests](https://img.shields.io/badge/Tests-H2%20%7C%20JUnit-6C5CE7)

**Cleaner public spaces start with reports people can follow.**

CleanSpot is a full-stack, server-rendered application for reporting and resolving cleanliness issues at public facilities. Citizens submit a report and track its progress; administrators coordinate facility teams, manage public locations, and monitor outcomes from one workspace.

## At a glance

- **Two role-based workspaces:** citizens manage their own reports and administrators coordinate operations.
- **An end-to-end complaint workflow:** submissions have a unique tracking code, priority, facility, optional photo, and status history.
- **Facility discovery:** search by name or location, filter by category, and view a live cleanliness score.
- **Operational visibility:** dashboards summarize complaint status, monthly submissions, facilities, citizens, and feedback.
- **Built for local development:** MySQL for the application and an isolated in-memory H2 database for automated tests.


## Screenshots


Screenshots below were captured from a local CleanSpot run. The dashboards use temporary demonstration records created during the local session.

| Community landing page | Searchable facility directory |
| --- | --- |
| ![CleanSpot landing page](docs/screenshots/landing-page.png) | ![Facility directory with category filters and cleanliness scores](docs/screenshots/facility-directory.png) |

| Citizen report dashboard | Administrator operations dashboard |
| --- | --- |
| ![Citizen dashboard showing reports and their status](docs/screenshots/citizen-dashboard.png) | ![Admin dashboard with complaint metrics and trends](docs/screenshots/admin-dashboard.png) |

## How it works

1. **Find a facility.** Browse the public directory or narrow it by name, location, or category.
2. **Submit a report.** Choose a facility, describe the issue, identify a specific area, set a priority, and optionally attach a JPEG or PNG photo.
3. **Coordinate the response.** Administrators review and filter reports, assign staff, add internal notes, and update status.
4. **Follow the outcome.** Citizens see status history and resolution details for their own reports.
5. **Share feedback.** Once a complaint is resolved, its citizen can leave one 1-to-5-star rating and optional comments.

Supported complaint statuses are **Submitted**, **Assigned**, **In progress**, and **Resolved**.

## Features

### Citizen experience

- Public landing page and responsive facility directory.
- Secure citizen registration and sign-in.
- Guided, validated complaint form with priority, specific location, and optional photo.
- Personal dashboard with report counts, status summaries, unique tracking IDs, and status history.
- Complaint detail pages and feedback after resolution.
- Access is restricted to the signed-in citizen's own complaints and feedback.

### Administrator workspace

- Overview cards, six-month submission/resolution trends, and status workload charts.
- Search and filter complaints by tracking code, citizen, description, status, priority, or facility.
- Assign reports to active staff; update status; optionally attach an after-cleaning photo.
- Add internal remarks that are visible only to administrators.
- Manage facilities and staff; review citizen accounts and submitted feedback.
- View operational reports and facility cleanliness scores.
- Deactivate facilities with complaint history instead of deleting records that are still referenced.

## Technical overview

```mermaid
flowchart LR
    Citizen[Citizen browser] -->|Thymeleaf pages and forms| Web[Spring MVC controllers]
    Admin[Administrator browser] -->|Session-authenticated requests| Web
    Web --> Services[Application services]
    Services --> Repositories[Spring Data JPA repositories]
    Repositories --> MySQL[(MySQL)]
    Services --> Files[Validated complaint photos]
    Tests[JUnit tests] --> H2[(In-memory H2)]
```

| Area | Implementation |
| --- | --- |
| Language and runtime | Java 21 |
| Web application | Spring Boot, Spring MVC, Thymeleaf |
| Persistence | Spring Data JPA, Hibernate, MySQL Connector/J |
| Security | Spring Security, session-based sign-in, role checks, BCrypt password hashing |
| Validation | Jakarta Bean Validation and server-side form validation |
| UI | Thymeleaf templates, Bootstrap 5, responsive application styles |
| Automated tests | JUnit and Spring Boot test support with H2 |
| Container | Multi-stage Docker build; Java 21 runtime runs as a non-root user |

### Architecture and data

Controllers handle web requests and delegate business rules to services. Services validate and coordinate workflows; repositories persist users, facilities, complaints, status history, staff assignments, internal remarks, and facility feedback through JPA.

The application provisions five example facilities **only when the facility table is empty**. Hibernate uses `ddl-auto=update` for the normal application configuration. Uploaded complaint and after-cleaning photos are validated as JPEG or PNG and stored with complaint data; each upload is limited to 5 MB.

Facility cleanliness scores are calculated from current records:

- Start at 100.
- Subtract 12 points for each submitted complaint, 8 for each assigned complaint, and 4 for each in-progress complaint.
- Adjust by 3 points for each average feedback-rating point above or below 3.
- Clamp the result to the range 0-100 and round to a whole number.

Resolved complaints do not incur a complaint-status penalty. Facilities with existing complaints are deactivated rather than physically deleted.

## Run locally

### Prerequisites

- JDK 21 or newer.
- MySQL available locally or remotely.
- Git (to clone the repository).

From PowerShell:

```powershell
git clone https://github.com/sabbellageethika/CleanSpot.git
Set-Location CleanSpot
```

### Configure MySQL

The default connection targets `localhost:3306/cleanspot_db`, with username `root`. The JDBC URL can create the database when the configured MySQL user has permission; otherwise, create it first:

```sql
CREATE DATABASE cleanspot_db;
```

Set the initial administrator credentials and MySQL password in the current PowerShell process. The password prompts do not echo the entered values:

```powershell
function Set-ProcessSecret {
    param([string]$Name, [string]$Prompt)
    $secret = Read-Host $Prompt -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    try {
        [Environment]::SetEnvironmentVariable(
            $Name,
            [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer),
            "Process")
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    }
}

$env:CLEANSPOT_ADMIN_EMAIL = "admin@cleanspot.local"
$env:DB_USERNAME = "root"
Set-ProcessSecret "CLEANSPOT_ADMIN_PASSWORD" "Initial administrator password"
Set-ProcessSecret "DB_PASSWORD" "MySQL password"
```

The initial administrator password must be at least 12 characters. CleanSpot creates an administrator only when both admin variables are set, no administrator already exists, and the email is not registered to a citizen. Existing administrator passwords are never reset at startup. There are no built-in default admin credentials.

### Start the application

```powershell
.\mvnw.cmd spring-boot:run
```

Open **<http://localhost:8080>**. Citizens can register from the sign-in page; sign in with the provisioned administrator email to open the admin workspace.

Stop the application with `Ctrl+C`. Clear process-scoped secrets when finished:

```powershell
Remove-Item Env:\CLEANSPOT_ADMIN_PASSWORD, Env:\DB_PASSWORD -ErrorAction SilentlyContinue
```

### Configuration reference

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/cleanspot_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true` | MySQL JDBC URL |
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | Empty | MySQL password |
| `CLEANSPOT_ADMIN_EMAIL` | Empty | Optional initial administrator email |
| `CLEANSPOT_ADMIN_PASSWORD` | Empty | Optional initial administrator password; at least 12 characters |
| `PORT` | `8080` | HTTP port |

`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` can override the datasource settings. The application also supports the corresponding `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, and `MYSQLPASSWORD` variables for hosted MySQL environments.

## Tests and build

Run the test suite:

```powershell
.\mvnw.cmd test
```

Tests use the `test` profile and an in-memory H2 database; no MySQL server is needed for the test suite.

Build the executable JAR:

```powershell
.\mvnw.cmd clean package
```

Build the provided container image:

```powershell
docker build -t cleanspot .
```

The container expects a reachable MySQL database and the same datasource/admin environment variables described above. It listens on port 8080 by default and runs as a non-root user.

## Repository layout

```text
src/
├── main/
│   ├── java/com/cleanspot/
│   │   ├── config/       # Security, administrator and facility initialization
│   │   ├── controller/   # Public, citizen and admin web endpoints
│   │   ├── entity/       # JPA domain model and complaint statuses
│   │   ├── repository/   # Spring Data JPA persistence
│   │   ├── service/      # Complaint, facility, feedback and staff workflows
│   │   └── web/          # Form objects, view models and web helpers
│   └── resources/
│       ├── templates/    # Thymeleaf pages
│       ├── static/css/   # Application styling
│       └── application*.properties
├── test/                 # Application tests
└── docs/screenshots/     # README showcase screenshots
```

## Security notes

- Passwords are BCrypt-hashed; credentials are supplied through process environment variables rather than committed configuration.
- Spring Security protects `/admin/**` with the administrator role and citizen dashboard/report endpoints with the citizen role.
- Citizens can only access their own complaint and feedback records.
- Complaint images are restricted to JPEG/PNG, validated by content, and limited to 5 MB.
- Configure a strong, unique administrator password and use a least-privilege MySQL account outside local development.
