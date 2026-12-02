# Assignment Submission Portal

A Spring Boot REST API for managing students, assignments, and student file submissions.

## Requirements

- Java 21
- MySQL 8

Create the database before starting the application:

```sql
CREATE DATABASE assignment_portal;
```

Configure database credentials in the environment rather than in source code. In PowerShell:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/assignment_portal"
$env:DB_USERNAME = "your_mysql_username"
$env:DB_PASSWORD = "your_mysql_password"
```

Uploaded files are stored in `.\uploads` by default. Set `UPLOAD_DIR` to use another directory.

## Run

```powershell
.\mvnw.cmd spring-boot:run
```

Run the integration tests with:

```powershell
.\mvnw.cmd clean test
```

## Database migrations

Before creating submission tables, check the existing parent table definitions in MySQL Workbench:

```sql
USE assignment_portal;
SHOW CREATE TABLE students;
SHOW CREATE TABLE assignments;
```

Then run `src/main/resources/db/migration/phase4-submissions-mysql.sql`. It creates the `submissions` table with foreign keys to those existing tables and does not delete or alter their records.

## Submission API

All submission uploads use `multipart/form-data`. The `file` field accepts PDF, DOC, or DOCX files up to 10 MB.

- `POST /api/submissions` — create with `studentId`, `assignmentId`, and `file`
- `GET /api/submissions` — list submissions
- `GET /api/submissions/{id}` — get one submission
- `GET /api/submissions/student/{studentId}` — list a student's submissions
- `GET /api/submissions/assignment/{assignmentId}` — list an assignment's submissions
- `PUT /api/submissions/{id}` — replace the uploaded file
- `DELETE /api/submissions/{id}` — delete the submission and its stored file
