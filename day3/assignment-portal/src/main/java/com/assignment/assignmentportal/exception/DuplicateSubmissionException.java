package com.assignment.assignmentportal.exception;

public class DuplicateSubmissionException extends RuntimeException {

    public DuplicateSubmissionException(Long studentId, Long assignmentId) {
        super("Student " + studentId + " already has a submission for assignment " + assignmentId
                + "; use PUT to resubmit");
    }
}
