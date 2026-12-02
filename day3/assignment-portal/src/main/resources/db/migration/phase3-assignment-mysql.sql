-- Preserve the previous schema's values while making its obsolete required columns optional.
USE assignment_portal;

ALTER TABLE assignments
    MODIFY COLUMN maximum_marks INT NULL,
    MODIFY COLUMN deadline DATE NULL;
