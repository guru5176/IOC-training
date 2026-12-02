package com.assignment.assignmentportal.service;

import com.assignment.assignmentportal.dto.SubmissionResponse;
import com.assignment.assignmentportal.entity.Student;
import com.assignment.assignmentportal.entity.Submission;
import com.assignment.assignmentportal.entity.SubmissionStatus;
import com.assignment.assignmentportal.exception.AssignmentNotFoundException;
import com.assignment.assignmentportal.exception.DuplicateSubmissionException;
import com.assignment.assignmentportal.exception.StudentNotFoundException;
import com.assignment.assignmentportal.exception.SubmissionNotFoundException;
import com.assignment.assignmentportal.model.Assignment;
import com.assignment.assignmentportal.repository.AssignmentRepository;
import com.assignment.assignmentportal.repository.StudentRepository;
import com.assignment.assignmentportal.repository.SubmissionRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final StudentRepository studentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionFileStorageService fileStorageService;

    public SubmissionService(
            SubmissionRepository submissionRepository,
            StudentRepository studentRepository,
            AssignmentRepository assignmentRepository,
            SubmissionFileStorageService fileStorageService) {
        this.submissionRepository = submissionRepository;
        this.studentRepository = studentRepository;
        this.assignmentRepository = assignmentRepository;
        this.fileStorageService = fileStorageService;
    }

    public SubmissionResponse createSubmission(Long studentId, Long assignmentId, MultipartFile file) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new StudentNotFoundException(studentId));
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new AssignmentNotFoundException(assignmentId));

        if (submissionRepository.existsByStudent_IdAndAssignment_Id(studentId, assignmentId)) {
            throw new DuplicateSubmissionException(studentId, assignmentId);
        }

        LocalDateTime submittedAt = LocalDateTime.now();
        SubmissionStatus status = statusFor(assignment, submittedAt);
        String storedFileName = fileStorageService.store(file);
        Submission submission = new Submission();
        submission.setStudent(student);
        submission.setAssignment(assignment);
        submission.setSubmissionDateTime(submittedAt);
        submission.setFileName(storedFileName);
        submission.setFilePath(storedFileName);
        submission.setStatus(status);

        return SubmissionResponse.from(saveWithFileCleanup(submission, storedFileName));
    }

    public List<SubmissionResponse> getAllSubmissions() {
        return submissionRepository.findAllByOrderBySubmissionDateTimeDesc().stream()
                .map(SubmissionResponse::from)
                .toList();
    }

    public SubmissionResponse getSubmissionById(Long id) {
        return SubmissionResponse.from(findSubmission(id));
    }

    public List<SubmissionResponse> getSubmissionsByStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new StudentNotFoundException(studentId);
        }
        return submissionRepository.findByStudent_IdOrderBySubmissionDateTimeDesc(studentId).stream()
                .map(SubmissionResponse::from)
                .toList();
    }

    public List<SubmissionResponse> getSubmissionsByAssignment(Long assignmentId) {
        if (!assignmentRepository.existsById(assignmentId)) {
            throw new AssignmentNotFoundException(assignmentId);
        }
        return submissionRepository.findByAssignment_IdOrderBySubmissionDateTimeDesc(assignmentId).stream()
                .map(SubmissionResponse::from)
                .toList();
    }

    public SubmissionResponse resubmit(Long id, MultipartFile file) {
        Submission existing = findSubmission(id);
        String previousFilePath = existing.getFilePath();
        LocalDateTime submittedAt = LocalDateTime.now();
        SubmissionStatus status = statusFor(existing.getAssignment(), submittedAt);
        String storedFileName = fileStorageService.store(file);

        existing.setFileName(storedFileName);
        existing.setFilePath(storedFileName);
        existing.setSubmissionDateTime(submittedAt);
        existing.setStatus(status);
        existing.setMarksObtained(null);
        existing.setFeedback(null);

        Submission saved = saveWithFileCleanup(existing, storedFileName);
        fileStorageService.delete(previousFilePath);
        return SubmissionResponse.from(saved);
    }

    public void deleteSubmission(Long id) {
        Submission submission = findSubmission(id);
        submissionRepository.delete(submission);
        submissionRepository.flush();
        fileStorageService.delete(submission.getFilePath());
    }

    private Submission findSubmission(Long id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new SubmissionNotFoundException(id));
    }

    private Submission saveWithFileCleanup(Submission submission, String storedFileName) {
        try {
            return submissionRepository.saveAndFlush(submission);
        } catch (DataIntegrityViolationException exception) {
            deleteNewFileAfterFailure(storedFileName, exception);
            throw new DuplicateSubmissionException(
                    submission.getStudent().getId(),
                    submission.getAssignment().getId());
        } catch (RuntimeException exception) {
            deleteNewFileAfterFailure(storedFileName, exception);
            throw exception;
        }
    }

    private void deleteNewFileAfterFailure(String storedFileName, RuntimeException originalException) {
        try {
            fileStorageService.delete(storedFileName);
        } catch (RuntimeException cleanupException) {
            originalException.addSuppressed(cleanupException);
        }
    }

    private SubmissionStatus statusFor(Assignment assignment, LocalDateTime submittedAt) {
        LocalDate deadline = assignment.getDeadline();
        return submittedAt.toLocalDate().isAfter(deadline)
                ? SubmissionStatus.LATE
                : SubmissionStatus.SUBMITTED;
    }
}
