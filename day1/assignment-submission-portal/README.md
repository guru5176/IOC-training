# Assignment Submission Portal

A Spring Boot web application where students can browse assignments and submit
their work. Administrators can create assignments and review submissions.

## Requirements

- Java 21
- MySQL

## Configure and run

Set the following environment variables before starting the application:

- `DB_USERNAME` and `DB_PASSWORD` for a MySQL user that can create/use the
  `assignment_submission` database
- `ADMIN_SEED_PASSWORD` and `STUDENT_SEED_PASSWORD` for the initially seeded
  `admin` and `student` accounts

On PowerShell, for example:

```powershell
$env:DB_USERNAME = "your-mysql-user"
$env:DB_PASSWORD = "your-mysql-password"
$env:ADMIN_SEED_PASSWORD = "choose-an-admin-password"
$env:STUDENT_SEED_PASSWORD = "choose-a-student-password"
.\mvnw.cmd spring-boot:run
```

The database schema is updated automatically. Students can also register from
the login page.
