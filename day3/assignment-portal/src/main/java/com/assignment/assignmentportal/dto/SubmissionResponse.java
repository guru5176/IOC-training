package com.assignment.assignmentportal.dto;

import com.assignment.assignmentportal.entity.Submission;
import com.assignment.assignmentportal.entity.SubmissionStatus;

import java.time.LocalDateTime;

public record SubmissionResponse(
        Long id,
        Long studentId,
        Long assignmentId,
        LocalDateTime submissionDateTime,
        String fileName,
        SubmissionStatus status,
        Integer marksObtained,
        String feedback,
        LocalDateTime createdAt) {

    public static SubmissionResponse from(Submission submission) {
        return new SubmissionResponse(
                submission.getId(),
                submission.getStudent().getId(),
                submission.getAssignment().getId(),
                submission.getSubmissionDateTime(),
                submission.getFileName(),
                submission.getStatus(),
                submission.getMarksObtained(),
                submission.getFeedback(),
                submission.getCreatedAt());
    }
}
