package com.assignment.assignmentportal.repository;

import com.assignment.assignmentportal.entity.Submission;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    @Override
    @EntityGraph(attributePaths = {"student", "assignment"})
    Optional<Submission> findById(Long id);

    boolean existsByStudent_IdAndAssignment_Id(Long studentId, Long assignmentId);

    List<Submission> findAllByOrderBySubmissionDateTimeDesc();

    List<Submission> findByStudent_IdOrderBySubmissionDateTimeDesc(Long studentId);

    List<Submission> findByAssignment_IdOrderBySubmissionDateTimeDesc(Long assignmentId);
}
