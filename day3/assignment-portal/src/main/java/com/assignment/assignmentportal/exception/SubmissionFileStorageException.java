package com.assignment.assignmentportal.exception;

public class SubmissionFileStorageException extends RuntimeException {

    public SubmissionFileStorageException(String message, Throwable cause) {
        super(message, cause);
    }

    public SubmissionFileStorageException(String message) {
        super(message);
    }
}
