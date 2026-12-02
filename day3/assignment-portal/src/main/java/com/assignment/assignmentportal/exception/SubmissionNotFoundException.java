package com.assignment.assignmentportal.exception;

public class SubmissionNotFoundException extends RuntimeException {

    public SubmissionNotFoundException(Long id) {
        super("Submission with ID " + id + " was not found");
    }
}
