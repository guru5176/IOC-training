package com.assignment.assignmentportal.exception;

public class AssignmentNotFoundException extends RuntimeException {

    public AssignmentNotFoundException(Long id) {
        super("Assignment with ID " + id + " was not found");
    }
}
