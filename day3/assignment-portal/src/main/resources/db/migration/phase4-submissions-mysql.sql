USE assignment_portal;

-- Parent table and primary-key names match the existing JPA entity mappings:
-- Student -> students(id), Assignment -> assignments(id). This migration adds
-- only the new child table and never changes or deletes parent records.
-- Before applying to MySQL, verify the live definitions with:
-- SHOW CREATE TABLE students;
-- SHOW CREATE TABLE assignments;
CREATE TABLE IF NOT EXISTS submissions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    assignment_id BIGINT NOT NULL,
    submission_date_time DATETIME(6) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(255) NOT NULL,
    status VARCHAR(16) NOT NULL,
    marks_obtained INT NULL,
    feedback TEXT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_submissions_student_assignment UNIQUE (student_id, assignment_id),
    CONSTRAINT fk_submissions_student
        FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_submissions_assignment
        FOREIGN KEY (assignment_id) REFERENCES assignments (id)
) ENGINE=InnoDB;
