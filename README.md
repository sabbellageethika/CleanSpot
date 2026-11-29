# CleanSpot

CleanSpot is a Spring Boot web application for reporting and tracking cleanliness problems at public facilities. It uses Java 21, Spring MVC, Spring Data JPA, Thymeleaf, Spring Security, and MySQL.

## Run locally

1. Make sure MySQL is running and the `cleanspot_db` database exists. By default, CleanSpot connects to `jdbc:mysql://localhost:3306/cleanspot_db` as `root`. Override `DB_URL` and `DB_USERNAME` if needed, and supply `DB_PASSWORD` as a process environment variable. Credentials are not stored in `application.properties`.
2. Set the initial administrator email and enter a unique password (at least 12 characters) without echoing it to the terminal:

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
   Set-ProcessSecret "CLEANSPOT_ADMIN_PASSWORD" "Initial administrator password"
   Set-ProcessSecret "DB_PASSWORD" "MySQL password"
   ```

   Set `DB_USERNAME` as an environment variable too if it is not `root`. The app creates this administrator only when no administrator exists and the email is not already registered to a citizen. It BCrypt-hashes the password and never updates an existing administrator's password during startup. If admin variables are omitted, no administrator is created.
3. Start the application:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

4. Open `http://localhost:8080/login` and sign in with the email supplied as `CLEANSPOT_ADMIN_EMAIL` and the password entered above. Administrators use the same sign-in form as citizens and are directed to the admin dashboard. Clear the process-scoped secrets after startup or when the app stops:

   ```powershell
   Remove-Item Env:\CLEANSPOT_ADMIN_PASSWORD, Env:\DB_PASSWORD -ErrorAction SilentlyContinue
   ```

Hibernate updates the MySQL schema automatically with the configured `ddl-auto` setting. On MySQL startup, CleanSpot safely changes a legacy `facilities.type` enum or undersized column to `VARCHAR(30)` before inserting sample facilities; existing facility, citizen, and complaint records are preserved. Uploaded JPEG/PNG images are stored with complaint records in the database (maximum 5 MB).

## Application features

- Session-based sign-in with BCrypt-hashed passwords and separate citizen/admin roles. Citizens can access only their own complaints; `/admin/**` requires an administrator account.
- Responsive public landing page and searchable, category-filtered facility directory.
- Facilities are seeded with five sample public locations only when the facility table is empty.
- Complaint submission stores facility, precise location, description, priority, optional JPEG/PNG photo, unique tracking ID, and status history.
- Complaint status flow: Submitted, Assigned, In progress, and Resolved. Administrators can assign a staff/team name, update status, and optionally upload an after-cleaning photo.
- Citizens can track their own reports and rate a facility once a complaint is resolved.
- Facility cleanliness scores use live complaint status and rating data: start at 100, subtract 12 per submitted, 8 per assigned and 4 per in-progress complaint, then adjust by 3 points per average rating point above/below 3; clamp the score to 0–100.
- Admin dashboards, search/filter, citizen and feedback lists, and performance reports use saved database data.
- Facilities with existing complaint history are deactivated rather than physically deleted, preserving those complaint relationships.

For automated tests, the `test` profile uses an in-memory H2 database and does not connect to MySQL.

## Tests

```powershell
.\mvnw.cmd test
```